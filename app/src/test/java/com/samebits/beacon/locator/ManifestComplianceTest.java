package com.samebits.beacon.locator;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ManifestComplianceTest {

    @Test
    public void mergedManifest_hasRequiredAndroid16PermissionsAndNoRestrictedPermissions() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        PackageInfo info = context.getPackageManager().getPackageInfo(
                context.getPackageName(),
                PackageManager.GET_PERMISSIONS
        );
        assertNotNull(info.requestedPermissions);
        List<String> perms = Arrays.asList(info.requestedPermissions);

        assertTrue("Missing BLUETOOTH_SCAN", perms.contains(Manifest.permission.BLUETOOTH_SCAN));
        assertTrue("Missing BLUETOOTH_CONNECT", perms.contains(Manifest.permission.BLUETOOTH_CONNECT));
        assertTrue("Missing ACCESS_FINE_LOCATION", perms.contains(Manifest.permission.ACCESS_FINE_LOCATION));
        assertTrue("Missing POST_NOTIFICATIONS", perms.contains(Manifest.permission.POST_NOTIFICATIONS));

        if (BuildConfig.ALLOW_FOREGROUND_SERVICE) {
            assertTrue("Missing FOREGROUND_SERVICE in full flavor", perms.contains(Manifest.permission.FOREGROUND_SERVICE));
            assertTrue("Missing FOREGROUND_SERVICE_LOCATION in full flavor", perms.contains(Manifest.permission.FOREGROUND_SERVICE_LOCATION));
        } else {
            assertFalse("Must NOT declare FOREGROUND_SERVICE in play flavor", perms.contains(Manifest.permission.FOREGROUND_SERVICE));
            assertFalse("Must NOT declare FOREGROUND_SERVICE_LOCATION in play flavor", perms.contains(Manifest.permission.FOREGROUND_SERVICE_LOCATION));
        }

        assertFalse("Must NOT declare ACCESS_BACKGROUND_LOCATION", perms.contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION));
        assertFalse("Must NOT declare SYSTEM_ALERT_WINDOW", perms.contains(Manifest.permission.SYSTEM_ALERT_WINDOW));
    }

    @Test
    public void mergedManifest_beaconServiceRetainsLocationForegroundServiceType() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        PackageInfo info = context.getPackageManager().getPackageInfo(
                context.getPackageName(),
                PackageManager.GET_SERVICES
        );
        assertNotNull(info.services);
        ServiceInfo beaconService = null;
        for (ServiceInfo service : info.services) {
            if ("org.altbeacon.beacon.service.BeaconService".equals(service.name)) {
                beaconService = service;
                break;
            }
        }
        assertNotNull("BeaconService must be present in merged manifest", beaconService);
        assertFalse("BeaconService must not be exported", beaconService.exported);
        if (BuildConfig.ALLOW_FOREGROUND_SERVICE) {
            assertTrue(
                    "BeaconService must include FOREGROUND_SERVICE_TYPE_LOCATION in full flavor",
                    (beaconService.getForegroundServiceType() & ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) != 0
            );
        } else {
            assertTrue(
                    "BeaconService must NOT declare FOREGROUND_SERVICE_TYPE_LOCATION in play flavor",
                    (beaconService.getForegroundServiceType() & ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) == 0
            );
        }
    }

    @Test
    public void mergedManifest_componentExportFlagsAreStrict() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        PackageInfo info = context.getPackageManager().getPackageInfo(
                context.getPackageName(),
                PackageManager.GET_ACTIVITIES | PackageManager.GET_RECEIVERS
        );

        boolean foundMain = false;
        for (ActivityInfo activity : info.activities) {
            if (activity.name.endsWith(".MainNavigationActivity")) {
                foundMain = true;
                assertTrue("MainNavigationActivity must be exported", activity.exported);
            } else if (activity.name.startsWith("com.samebits.beacon.locator.")) {
                assertFalse("Internal activity should not be exported: " + activity.name, activity.exported);
            }
        }
        assertTrue("MainNavigationActivity not found", foundMain);

        for (ActivityInfo receiver : info.receivers) {
            if (receiver.name.startsWith("com.samebits.beacon.locator.")) {
                assertFalse("Internal receiver should not be exported: " + receiver.name, receiver.exported);
                assertFalse(
                        "LocalBroadcastManager-only receiver should not be declared in manifest: " + receiver.name,
                        receiver.name.endsWith(".BeaconRegionReceiver")
                                || receiver.name.endsWith(".BeaconAlertReceiver")
                                || receiver.name.endsWith(".LocationReceiver")
                );
            }
        }
    }

    @Test
    public void sourceManifest_declaresQueriesForLauncherAppsAndTasker() throws Exception {
        java.io.File manifestFile = new java.io.File("src/main/AndroidManifest.xml");
        if (!manifestFile.exists()) {
            manifestFile = new java.io.File("app/src/main/AndroidManifest.xml");
        }
        String xml = new String(java.nio.file.Files.readAllBytes(manifestFile.toPath()), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue("Manifest must declare <queries>", xml.contains("<queries>"));
        assertTrue("Queries must include ACTION_MAIN", xml.contains("android.intent.action.MAIN"));
        assertTrue("Queries must include CATEGORY_LAUNCHER", xml.contains("android.intent.category.LAUNCHER"));
        assertTrue("Queries must include Tasker package", xml.contains("net.dinglisch.android.tasker"));
    }
}
