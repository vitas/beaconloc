package com.samebits.beacon.locator.ui.fragment;

import static com.samebits.beacon.locator.testutil.TestApp.idle;

import static org.junit.Assert.assertEquals;

import android.view.View;
import android.widget.TextView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.testutil.TestApp;
import com.samebits.beacon.locator.ui.activity.MainNavigationActivity;

import org.altbeacon.beacon.Beacon;
import org.altbeacon.beacon.Region;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;

/** The Radar screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp")
public class ScanRadarFragmentTest {

    private ActivityController<MainNavigationActivity> controller;

    @Before
    public void openRadar() {
        TestApp.allowScanning();
        controller = Robolectric.buildActivity(MainNavigationActivity.class).setup();
        ((BottomNavigationView) controller.get().findViewById(R.id.bottom_navigation))
                .setSelectedItemId(R.id.nav_scan_radar);
        idle();
    }

    @After
    public void closeApp() {
        controller.close();
    }

    @Test
    public void hint_followsWhatIsGoingOn() {
        assertEquals("Tap Scan to see how far away beacons are", hint());

        scanButton().performClick();
        idle();
        assertEquals("Looking for beacons", hint());

        found(TestApp.iBeacon("Front door", 101, 0.4));
        // A no-break space: where the hint wraps, "not direction" stays on one line.
        assertEquals("Shows distance, not\u00A0direction", hint());
    }

    @Test
    public void radar_canBeReadOut_nearestFirst() {
        found(TestApp.iBeacon("Garage", 102, 4.2), TestApp.iBeacon(null, 103, 9), TestApp.iBeacon("Front door", 101, 0.4));

        assertEquals("Front door, 0.40 m away\nGarage, 4.20 m away\nAA:BB:CC:DD:EE:67, 9.00 m away",
                radarDescription());
    }

    @Test
    public void stoppingTheScan_keepsTheBeacons() {
        scanButton().performClick();
        found(TestApp.iBeacon("Front door", 101, 0.4));

        scanButton().performClick();
        idle();

        assertEquals("Front door, 0.40 m away", radarDescription());
    }

    @Test
    public void newScan_startsWithAnEmptyRadar() {
        found(TestApp.iBeacon("Front door", 101, 0.4));

        scanButton().performClick();
        idle();

        assertEquals("", radarDescription());
        assertEquals("Looking for beacons", hint());
    }

    /** The app also watches the regions of managed beacons in the background. */
    @Test
    public void resultsForAnotherRegion_areIgnored() {
        Region watched = new Region("Watched", null, null, null);
        radarFragment().didRangeBeaconsInRegion(
                Collections.singletonList(TestApp.iBeacon("Front door", 101, 0.4)), watched);
        idle();

        assertEquals("", radarDescription());
    }

    @Test
    public void rotating_keepsTheBeacons() {
        found(TestApp.iBeacon("Front door", 101, 0.4));

        controller.recreate();
        idle();

        assertEquals("Front door, 0.40 m away", radarDescription());
    }

    private void found(Beacon... beacons) {
        radarFragment().updateBeaconList(Arrays.asList(beacons));
        idle();
    }

    private ScanFragment radarFragment() {
        return (ScanFragment) controller.get().getSupportFragmentManager()
                .findFragmentById(R.id.content_frame);
    }

    private View scanButton() {
        return controller.get().findViewById(R.id.scan_button);
    }

    private String hint() {
        return ((TextView) controller.get().findViewById(R.id.radar_hint)).getText().toString();
    }

    private String radarDescription() {
        CharSequence description = controller.get().findViewById(R.id.radar).getContentDescription();
        return description == null ? "" : description.toString();
    }
}
