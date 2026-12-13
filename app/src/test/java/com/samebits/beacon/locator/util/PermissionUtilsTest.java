package com.samebits.beacon.locator.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.PendingIntent;
import android.os.Build;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class PermissionUtilsTest {

    @Test
    public void requiredScanPermissions_api28_requiresFineLocationOnly() {
        String[] perms = PermissionUtils.requiredScanPermissions(Build.VERSION_CODES.P);
        assertArrayEquals(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, perms);
    }

    @Test
    public void requiredScanPermissions_api31_requiresFineLocationBluetoothScanAndConnect() {
        List<String> perms = Arrays.asList(PermissionUtils.requiredScanPermissions(Build.VERSION_CODES.S));
        assertTrue(perms.contains(Manifest.permission.ACCESS_FINE_LOCATION));
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH_SCAN));
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH_CONNECT));
        assertEquals(3, perms.size());
    }

    @Test
    public void requiredNotificationPermissions_api32_isEmpty() {
        String[] perms = PermissionUtils.requiredNotificationPermissions(Build.VERSION_CODES.S_V2);
        assertEquals(0, perms.length);
    }

    @Test
    public void requiredNotificationPermissions_api33And36_requiresPostNotifications() {
        assertArrayEquals(
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                PermissionUtils.requiredNotificationPermissions(Build.VERSION_CODES.TIRAMISU)
        );
        assertArrayEquals(
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                PermissionUtils.requiredNotificationPermissions(36)
        );
    }

    @Test
    public void allRequiredRuntimePermissions_neverIncludesBackgroundLocation() {
        List<String> api36Perms = Arrays.asList(PermissionUtils.allRequiredRuntimePermissions(36));
        assertFalse(api36Perms.contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION));
        assertTrue(api36Perms.contains(Manifest.permission.ACCESS_FINE_LOCATION));
        assertTrue(api36Perms.contains(Manifest.permission.BLUETOOTH_SCAN));
        assertTrue(api36Perms.contains(Manifest.permission.BLUETOOTH_CONNECT));
        assertTrue(api36Perms.contains(Manifest.permission.POST_NOTIFICATIONS));
    }

    @Test
    public void pendingIntentFlags_addsImmutableFlag() {
        int flags = PermissionUtils.pendingIntentImmutableFlags(PendingIntent.FLAG_UPDATE_CURRENT, Build.VERSION_CODES.M);
        assertEquals(PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE, flags);
    }

    @Test
    public void pendingIntentFlags_addsMutableFlagOnApi31Plus() {
        int flags = PermissionUtils.pendingIntentMutableFlags(PendingIntent.FLAG_UPDATE_CURRENT, Build.VERSION_CODES.S);
        assertEquals(PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE, flags);
    }
}
