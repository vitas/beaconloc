package com.samebits.beacon.locator.receiver;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.location.LocationManager;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.util.Constants;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLocationManager;
import org.robolectric.shadows.ShadowNotificationManager;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LocationReceiverTest {

    private Application app;
    private LocationReceiver receiver;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        app.getSystemService(Context.LOCATION_SERVICE);
        receiver = new LocationReceiver();
    }

    @Test
    public void onReceive_withoutLocationPermission_returnsImmediatelyWithoutBlocking() {
        shadowOf(app).denyPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        );

        long startMs = System.currentTimeMillis();
        receiver.onReceive(app, new Intent(Constants.GET_CURRENT_LOCATION));
        long elapsedMs = System.currentTimeMillis() - startMs;

        assertTrue("LocationReceiver should not block main thread, took " + elapsedMs + "ms", elapsedMs < 1000);
    }

    @Test
    public void onReceive_withRecentLastKnownLocation_postsMapNotification() {
        shadowOf(app).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
        );

        LocationManager lm = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
        ShadowLocationManager shadowLm = shadowOf(lm);
        Location loc = new Location(LocationManager.GPS_PROVIDER);
        loc.setLatitude(52.52);
        loc.setLongitude(13.405);
        loc.setTime(System.currentTimeMillis());
        shadowLm.setLastKnownLocation(LocationManager.GPS_PROVIDER, loc);

        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager shadowNm = shadowOf(nm);
        nm.cancelAll();

        receiver.onReceive(app, new Intent(Constants.GET_CURRENT_LOCATION));

        List<Notification> notifications = shadowNm.getAllNotifications();
        assertFalse("Expected map location notification", notifications.isEmpty());
        assertNotNull(notifications.get(0).contentIntent);
    }

    @Test
    public void onReceive_withNoLastKnownLocation_doesNotSleep5Seconds() {
        shadowOf(app).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
        );

        long startMs = System.currentTimeMillis();
        receiver.onReceive(app, new Intent(Constants.GET_CURRENT_LOCATION));
        long elapsedMs = System.currentTimeMillis() - startMs;

        assertTrue("LocationReceiver must never call Thread.sleep(5000), took " + elapsedMs + "ms", elapsedMs < 4000);
    }
}
