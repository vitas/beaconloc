package com.samebits.beacon.locator.util;

import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Android draws small icons from their transparency alone, so a filled square shows as a blob. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NotificationIconTest {

    private static final int SIZE = 96;

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void actionNotification_smallIconIsASilhouette() {
        assertSilhouette(new NotificationBuilder(context)
                .createNotification("Beacon", null, false, null).getBuilder().build());
    }

    @Test
    public void scanningNotification_smallIconIsASilhouette() {
        assertSilhouette(new NotificationBuilder(context)
                .createNotificationService("Scanning", null).getBuilder().build());
    }

    private void assertSilhouette(Notification notification) {
        Drawable icon = notification.getSmallIcon().loadDrawable(context);
        Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        icon.setBounds(0, 0, SIZE, SIZE);
        icon.draw(new Canvas(bitmap));

        int opaque = 0;
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 127) {
                    opaque++;
                }
            }
        }
        double coverage = (double) opaque / (SIZE * SIZE);
        assertTrue("Icon covers " + coverage + " of its box", coverage > 0.05 && coverage < 0.5);
    }
}
