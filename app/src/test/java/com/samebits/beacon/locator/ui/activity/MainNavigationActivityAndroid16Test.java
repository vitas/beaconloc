package com.samebits.beacon.locator.ui.activity;

import static org.junit.Assert.assertEquals;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.util.PermissionUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainNavigationActivityAndroid16Test {

    @Test
    public void missingScanPermissions_isEmptyWhenScanGrantedEvenIfPostNotificationsDenied() {
        Application app = ApplicationProvider.getApplicationContext();
        shadowOf(app).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
        );
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);

        assertEquals(0, PermissionUtils.missingScanPermissions(app).length);
    }
}
