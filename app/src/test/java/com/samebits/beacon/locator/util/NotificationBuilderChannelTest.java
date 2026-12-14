package com.samebits.beacon.locator.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Regression tests for GitHub issue #21: notifications always vibrate.
 * Android 8+ ignores vibration changes on an existing channel, so silent and
 * vibrating notifications must use separate channels.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class NotificationBuilderChannelTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    private NotificationManager manager() {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    @Test
    public void silentAndVibratingNotifications_useDifferentChannels() {
        Notification vibrating = new NotificationBuilder(context)
                .createNotification("Beacon", null, true, null).getBuilder().build();
        Notification silent = new NotificationBuilder(context)
                .createNotification("Beacon", null, false, null).getBuilder().build();

        assertNotEquals(vibrating.getChannelId(), silent.getChannelId());
    }

    @Test
    public void silentChannel_hasVibrationDisabled_evenAfterVibratingNotification() {
        new NotificationBuilder(context).createNotification("Beacon", null, true, null);
        Notification silent = new NotificationBuilder(context)
                .createNotification("Beacon", null, false, null).getBuilder().build();

        NotificationChannel channel = manager().getNotificationChannel(silent.getChannelId());
        assertNotNull(channel);
        assertFalse(channel.shouldVibrate());
        assertEquals(0, silent.defaults & Notification.DEFAULT_VIBRATE);
    }

    @Test
    public void vibratingChannel_hasVibrationEnabled_evenAfterSilentNotification() {
        new NotificationBuilder(context).createNotification("Beacon", null, false, null);
        Notification vibrating = new NotificationBuilder(context)
                .createNotification("Beacon", null, true, null).getBuilder().build();

        NotificationChannel channel = manager().getNotificationChannel(vibrating.getChannelId());
        assertNotNull(channel);
        assertTrue(channel.shouldVibrate());
    }
}
