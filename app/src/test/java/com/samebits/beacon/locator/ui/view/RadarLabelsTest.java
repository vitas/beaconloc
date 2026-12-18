package com.samebits.beacon.locator.ui.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.RectF;

import com.samebits.beacon.locator.ui.view.RadarLabels.Label;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Labels are 80 by 30 here, and the dots they belong to 10 by 10. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RadarLabelsTest {

    private final RadarLabels labels = new RadarLabels(new RectF(0, 0, 400, 400), 8);

    @Test
    public void label_goesBelowItsDot() {
        Label label = new Label();

        assertTrue(place(label, 200, 200));

        assertEquals(new RectF(160, 208, 240, 238), label.area);
    }

    @Test
    public void label_staysOnTheScreen() {
        float[][] dots = {{0, 200}, {400, 200}, {200, 0}, {200, 400}, {0, 0}, {400, 400}};
        for (float[] dot : dots) {
            Label label = new Label();
            RadarLabels alone = new RadarLabels(new RectF(0, 0, 400, 400), 8);

            assertTrue(alone.place(label, dot[0], dot[1], 80, 30));

            assertTrue("" + label.area, new RectF(0, 0, 400, 400).contains(label.area));
        }
    }

    @Test
    public void labels_goAroundEachOtherAndTheDots() {
        float[][] dots = {{200, 200}, {230, 206}, {170, 212}, {205, 260}};
        Label[] placed = new Label[dots.length];
        for (float[] dot : dots) {
            labels.block(around(dot));
        }

        for (int i = 0; i < dots.length; i++) {
            placed[i] = new Label();
            assertTrue("Label " + i, place(placed[i], dots[i][0], dots[i][1]));
        }

        for (Label one : placed) {
            for (Label other : placed) {
                assertFalse(one != other && RectF.intersects(one.area, other.area));
            }
            for (float[] dot : dots) {
                assertFalse(RectF.intersects(one.area, around(dot)));
            }
        }
    }

    @Test
    public void label_withoutRoom_isLeftOut() {
        labels.block(new RectF(0, 0, 400, 400));

        assertFalse(place(new Label(), 200, 200));
    }

    /** Otherwise it would jump back and forth each time a distance changes a little. */
    @Test
    public void label_staysOnItsSideUntilThatIsTaken() {
        Label label = new Label();
        RectF below = new RectF(150, 205, 250, 240);
        labels.block(below);
        place(label, 200, 200);
        assertEquals("Above", 192, label.area.bottom, 0);

        RadarLabels next = new RadarLabels(new RectF(0, 0, 400, 400), 8);
        next.place(label, 200, 200, 80, 30);
        assertEquals("Still above, with room below", 192, label.area.bottom, 0);

        next = new RadarLabels(new RectF(0, 0, 400, 400), 8);
        next.block(new RectF(150, 160, 250, 195));
        next.place(label, 200, 200, 80, 30);
        assertEquals("Back below", 208, label.area.top, 0);
    }

    private boolean place(Label label, float x, float y) {
        return labels.place(label, x, y, 80, 30);
    }

    private static RectF around(float[] dot) {
        return new RectF(dot[0] - 5, dot[1] - 5, dot[0] + 5, dot[1] + 5);
    }
}
