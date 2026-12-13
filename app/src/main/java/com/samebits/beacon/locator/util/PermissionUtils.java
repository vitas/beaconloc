package com.samebits.beacon.locator.util;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PermissionUtils {

    private PermissionUtils() {
    }

    @NonNull
    public static String[] requiredScanPermissions(int sdkInt) {
        if (sdkInt >= Build.VERSION_CODES.S) {
            return new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
            };
        }
        return new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION
        };
    }

    @NonNull
    public static String[] requiredNotificationPermissions(int sdkInt) {
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            return new String[]{Manifest.permission.POST_NOTIFICATIONS};
        }
        return new String[0];
    }

    @NonNull
    public static String[] allRequiredRuntimePermissions(int sdkInt) {
        List<String> permissions = new ArrayList<>(Arrays.asList(requiredScanPermissions(sdkInt)));
        permissions.addAll(Arrays.asList(requiredNotificationPermissions(sdkInt)));
        return permissions.toArray(new String[0]);
    }

    @NonNull
    public static String[] missingScanPermissions(@NonNull Context context) {
        List<String> missing = new ArrayList<>();
        for (String permission : requiredScanPermissions(Build.VERSION.SDK_INT)) {
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission);
            }
        }
        return missing.toArray(new String[0]);
    }

    @NonNull
    public static String[] missingRuntimePermissions(@NonNull Context context) {
        List<String> missing = new ArrayList<>();
        for (String permission : allRequiredRuntimePermissions(Build.VERSION.SDK_INT)) {
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission);
            }
        }
        return missing.toArray(new String[0]);
    }

    public static boolean hasScanPermissions(@NonNull Context context) {
        for (String permission : requiredScanPermissions(Build.VERSION.SDK_INT)) {
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    public static boolean hasBluetoothConnectPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean hasNotificationPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static int pendingIntentImmutableFlags(int baseFlags) {
        return pendingIntentImmutableFlags(baseFlags, Build.VERSION.SDK_INT);
    }

    public static int pendingIntentImmutableFlags(int baseFlags, int sdkInt) {
        if (sdkInt >= Build.VERSION_CODES.M) {
            return baseFlags | PendingIntent.FLAG_IMMUTABLE;
        }
        return baseFlags;
    }

    public static int pendingIntentMutableFlags(int baseFlags) {
        return pendingIntentMutableFlags(baseFlags, Build.VERSION.SDK_INT);
    }

    public static int pendingIntentMutableFlags(int baseFlags, int sdkInt) {
        if (sdkInt >= Build.VERSION_CODES.S) {
            return baseFlags | PendingIntent.FLAG_MUTABLE;
        }
        return baseFlags;
    }
}
