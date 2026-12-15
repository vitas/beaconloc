package com.samebits.beacon.locator;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Looper;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.data.DataManager;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.receiver.StopScanReceiver;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.PreferencesUtil;

import org.altbeacon.beacon.BeaconConsumer;
import org.altbeacon.beacon.BeaconManager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ForegroundServiceLifecycleIntegrationTest {

    private BeaconLocatorApp app;
    private BeaconManager beaconManager;
    private DataManager dataManager;

    private final BeaconConsumer uiConsumer = new BeaconConsumer() {
        @Override
        public void onBeaconServiceConnect() {
        }

        @Override
        public Context getApplicationContext() {
            return app;
        }

        @Override
        public void unbindService(ServiceConnection serviceConnection) {
            try {
                app.unbindService(serviceConnection);
            } catch (IllegalArgumentException ignored) {
            }
        }

        @Override
        public boolean bindService(Intent intent, ServiceConnection serviceConnection, int i) {
            return app.bindService(intent, serviceConnection, i);
        }
    };

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        shadowOf(app.getPackageManager()).setSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE, true);
        beaconManager = app.getComponent().beaconManager();
        dataManager = app.getComponent().dataManager();
        PreferencesUtil.clear(app);
        shadowOf(app).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.POST_NOTIFICATIONS
        );

        String beaconId = "2f234454-cf6d-4a0f-adf2-f4911ba9ffa6;1;2";
        TrackedBeacon beacon = new TrackedBeacon();
        beacon.setId(beaconId);
        beacon.setUUID("2f234454-cf6d-4a0f-adf2-f4911ba9ffa6");
        beacon.setMajor("1");
        beacon.setMinor("2");
        beacon.setBluetoothName("TestBeacon");
        beacon.setBluetoothAddress("AA:BB:CC:DD:EE:FF");
        beacon.setType(0);
        dataManager.createBeacon(beacon);

        ActionBeacon action = new ActionBeacon(beaconId, "Test Rule");
        action.setIsEnabled(true);
        dataManager.createBeaconAction(action);
    }

    @After
    public void tearDown() {
        app.unregisterUiConsumer(uiConsumer);
        app.stopForegroundScanningAndDisable();
    }

    @Test
    public void fgsStartsEvenWhenUiConsumerIsBound() {
        app.registerUiConsumer(uiConsumer);
        assertTrue("Precondition: UI consumer should be bound", beaconManager.isBound(uiConsumer));

        app.syncForegroundScanningState(true);

        assertTrue("Scanning must be active", app.isForegroundScanningActive());
        if (BuildConfig.ALLOW_FOREGROUND_SERVICE) {
            assertNotNull(
                    "AltBeacon foreground service notification must be configured in full flavor",
                    beaconManager.getForegroundServiceNotification()
            );
        } else {
            assertNull(
                    "Foreground service notification must NOT be configured in play flavor",
                    beaconManager.getForegroundServiceNotification()
            );
        }
        assertTrue("UI consumer should remain registered after sync", app.isUiConsumerRegistered(uiConsumer));
    }

    @Test
    public void stopScanReceiver_stopsFgsAndClearsNotificationWhenUiConsumerUnboundOnStop() {
        app.registerUiConsumer(uiConsumer);
        app.syncForegroundScanningState(true);
        assertTrue(app.isForegroundScanningActive());
        if (BuildConfig.ALLOW_FOREGROUND_SERVICE) {
            assertNotNull(beaconManager.getForegroundServiceNotification());
        } else {
            assertNull(beaconManager.getForegroundServiceNotification());
        }

        // App moves to background -> ScanFragment.onStop() unregisters UI consumer
        app.unregisterUiConsumer(uiConsumer);

        StopScanReceiver receiver = new StopScanReceiver();
        receiver.onReceive(app, new Intent(Constants.ACTION_STOP_FOREGROUND_SCAN));

        assertFalse(PreferencesUtil.isBackgroundScan(app));
        assertFalse(app.isForegroundScanningActive());
        assertNull(
                "Foreground service notification must be cleared when Stop is tapped",
                beaconManager.getForegroundServiceNotification()
        );
    }
}
