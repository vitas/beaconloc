package com.samebits.beacon.locator.ui.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Looper;
import android.view.ContextThemeWrapper;
import android.view.View;

import com.google.android.material.color.MaterialColors;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.DetectedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RadarScanViewTest {

    private static final long NOW = 1_000_000;
    private static final Duration FRAME = Duration.ofMillis(16);

    private final RadarPlot plot = new RadarPlot();
    private RadarScanView radar;

    @Before
    public void setUp() {
        radar = newRadar();
        // Otherwise Robolectric plays a whole animation at once.
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(FRAME);
    }

    @After
    public void tearDown() {
        radar.setScanning(false);
        setAnimationScale(1);
    }

    @Test
    public void farBeaconsWithLongNames_stayOnTheScreen() {
        Bitmap empty = draw();
        show("A beacon with quite a long name", 80, 80, 80, 80, 80, 80, 80, 80);

        assertFalse("The beacons are drawn", empty.sameAs(draw()));
        assertEdgeIsEmpty(draw());
        resize(radar, 600, 180);
        assertEdgeIsEmpty(draw());
    }

    @Test
    public void quietBeacon_isDrawnAndReadOutDifferently() {
        show("Front door", 2);
        assertTrue("Dot", has(androidx.appcompat.R.attr.colorPrimary, draw()));
        assertTrue("Name", has(com.google.android.material.R.attr.colorOnSurface, draw()));
        assertEquals("Front door, 2.00 m away", radar.getContentDescription());

        plot.update(Collections.emptyList(), NOW + 6_000);
        radar.show(plot.getBlips());

        assertFalse("Dot", has(androidx.appcompat.R.attr.colorPrimary, draw()));
        assertFalse("Name", has(com.google.android.material.R.attr.colorOnSurface, draw()));
        assertEquals("Front door, was 2.00 m away", radar.getContentDescription());
    }

    @Test
    public void pulse_runsWhileScanning() {
        Bitmap still = draw();
        waitABit();
        assertTrue("Nothing moves before scanning", still.sameAs(draw()));

        radar.setScanning(true);
        waitABit();
        Bitmap pulsing = draw();
        waitABit();
        assertFalse("The pulse moves while scanning", pulsing.sameAs(draw()));

        radar.setScanning(false);
        assertTrue("The pulse is gone after scanning", still.sameAs(draw()));
    }

    @Test
    public void pulse_staysOffWhenAnimationsAreDisabled() {
        setAnimationScale(0);
        Bitmap still = draw();

        radar.setScanning(true);
        waitABit();

        assertTrue(still.sameAs(draw()));
    }

    @Test
    public void movingBeacon_glidesToItsNewPlaceWhileScanning() {
        RadarScanView thereAlready = newRadar();
        show("Front door", 14);
        draw();
        radar.setScanning(true);
        thereAlready.setScanning(true);
        waitABit();

        show("Front door", 1);
        thereAlready.show(plot.getBlips());

        assertFalse("On its way", draw().sameAs(draw(thereAlready)));
        for (int frame = 0; frame < 100; frame++) {
            draw();
        }
        assertTrue("Arrived", draw().sameAs(draw(thereAlready)));
        thereAlready.setScanning(false);
    }

    private void show(String name, double... distances) {
        List<DetectedBeacon> beacons = new ArrayList<>();
        for (int i = 0; i < distances.length; i++) {
            beacons.add(new DetectedBeacon(TestApp.iBeacon(name, i, distances[i])));
        }
        plot.update(beacons, NOW);
        radar.show(plot.getBlips());
    }

    private static RadarScanView newRadar() {
        RadarScanView view = new RadarScanView(
                new ContextThemeWrapper(TestApp.get(), R.style.AppTheme), null);
        view.setPadding(16, 16, 16, 16);
        resize(view, 400, 600);
        return view;
    }

    private static void resize(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, width, height);
    }

    private Bitmap draw() {
        return draw(radar);
    }

    private static Bitmap draw(View view) {
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }

    /** Whether something is drawn in this colour of the theme. */
    private boolean has(int colorAttribute, Bitmap bitmap) {
        int color = MaterialColors.getColor(radar, colorAttribute);
        for (int x = 0; x < bitmap.getWidth(); x++) {
            for (int y = 0; y < bitmap.getHeight(); y++) {
                if (bitmap.getPixel(x, y) == color) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void waitABit() {
        for (int frame = 0; frame < 40; frame++) {
            shadowOf(Looper.getMainLooper()).idleFor(FRAME);
        }
    }

    private static void assertEdgeIsEmpty(Bitmap bitmap) {
        int right = bitmap.getWidth() - 1;
        int bottom = bitmap.getHeight() - 1;
        for (int x = 0; x <= right; x++) {
            assertEquals("Something is cut off at the top", 0, Color.alpha(bitmap.getPixel(x, 0)));
            assertEquals("Something is cut off at the bottom", 0, Color.alpha(bitmap.getPixel(x, bottom)));
        }
        for (int y = 0; y <= bottom; y++) {
            assertEquals("Something is cut off on the left", 0, Color.alpha(bitmap.getPixel(0, y)));
            assertEquals("Something is cut off on the right", 0, Color.alpha(bitmap.getPixel(right, y)));
        }
    }

    private static void setAnimationScale(float scale) {
        ReflectionHelpers.callStaticMethod(ValueAnimator.class, "setDurationScale",
                ClassParameter.from(float.class, scale));
    }
}
