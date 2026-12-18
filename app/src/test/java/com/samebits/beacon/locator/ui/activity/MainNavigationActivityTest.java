package com.samebits.beacon.locator.ui.activity;

import static com.samebits.beacon.locator.testutil.TestApp.idle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;
import com.samebits.beacon.locator.ui.fragment.ScanFragment;
import com.samebits.beacon.locator.ui.fragment.TrackedBeaconsFragment;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainNavigationActivityTest {

    private ActivityController<MainNavigationActivity> controller;

    @Before
    public void openApp() {
        TestApp.allowScanning();
        controller = Robolectric.buildActivity(MainNavigationActivity.class).setup();
        idle();
    }

    @After
    public void closeApp() {
        controller.close();
    }

    @Test
    public void start_opensTheScanTab() {
        assertEquals("Scan", title());
    }

    @Test
    public void mainScreen_hasOneToolbarWithTheOverflowMenu() {
        assertEquals(1, countToolbars(activity().getWindow().getDecorView()));
        assertNotNull(toolbar().getMenu().findItem(R.id.action_help));
    }

    @Test
    public void selectingATab_showsItsNameInTheTitle() {
        selectTab(R.id.nav_scan_radar);
        assertEquals("Radar", title());

        selectTab(R.id.nav_tracked_list);
        assertEquals("Manage", title());
    }

    @Test
    public void back_onAnotherTab_returnsToScan() {
        selectTab(R.id.nav_scan_radar);
        selectTab(R.id.nav_tracked_list);

        pressBack();

        assertEquals("Scan", title());
        assertFalse(activity().isFinishing());
    }

    @Test
    public void back_onTheScanTab_leavesTheApp() {
        // Android hides a root activity instead of finishing it, which Robolectric can't show.
        shadowOf(activity()).setIsTaskRoot(false);
        selectTab(R.id.nav_tracked_list);

        pressBack();
        pressBack();

        assertTrue(activity().isFinishing());
    }

    @Test
    public void scanButton_isOnlyOfferedOnTheScanningTabs() {
        assertEquals(View.VISIBLE, scanButton().getVisibility());

        selectTab(R.id.nav_tracked_list);
        assertEquals(View.GONE, scanButton().getVisibility());

        selectTab(R.id.nav_scan_radar);
        assertEquals(View.VISIBLE, scanButton().getVisibility());
    }

    @Test
    public void rotation_keepsTheSelectedTab() {
        selectTab(R.id.nav_tracked_list);

        rotate();

        assertEquals("Manage", title());
        assertEquals(R.id.nav_tracked_list, tabs().getSelectedItemId());
        assertEquals(View.GONE, scanButton().getVisibility());
    }

    @Test
    public void scanButton_saysStopWhileScanning() {
        assertEquals("Scan", scanButton().getText().toString());

        scanButton().performClick();
        idle();
        assertEquals("Stop", scanButton().getText().toString());

        scanButton().performClick();
        idle();
        assertEquals("Scan", scanButton().getText().toString());
    }

    @Test
    public void leavingATab_stopsItsScan() {
        scanButton().performClick();
        selectTab(R.id.nav_scan_radar);

        assertEquals("Scan", scanButton().getText().toString());
    }

    @Test
    public void rotation_continuesTheScan() {
        scanButton().performClick();

        rotate();

        assertEquals("Stop", scanButton().getText().toString());
    }

    @Test
    public void scanTappedBeforeTheServiceIsReady_startsOnceItConnects() {
        ScanFragment scan = (ScanFragment) currentFragment();
        TestApp.get().unregisterUiConsumer(scan);
        scanButton().performClick();
        assertEquals("Scan", scanButton().getText().toString());

        TestApp.get().registerUiConsumer(scan);
        idle();

        assertEquals("Stop", scanButton().getText().toString());
    }

    @Test
    public void scanResults_surviveATabSwitch() {
        ((ScanFragment) currentFragment()).updateBeaconList(
                Collections.singletonList(TestApp.iBeacon("Front door", 101, 1.2)));
        idle();

        selectTab(R.id.nav_scan_radar);
        selectTab(R.id.nav_scan_around);

        RecyclerView list = activity().findViewById(R.id.recycler_detected_beacons);
        assertEquals(1, list.getAdapter().getItemCount());
    }

    @Test
    public void selectedBeacon_isStoredAndShownInManage() {
        TrackedBeacon beacon = TestApp.trackedBeacon("Front door", 101);

        activity().onBeaconSelected(beacon);
        idle();

        assertTrue(TestApp.data().isBeaconExists(beacon.getId()));
        assertEquals("Manage", title());
        RecyclerView list = activity().findViewById(R.id.recycler_beacons);
        assertEquals(1, list.getAdapter().getItemCount());
    }

    @Test
    public void selectedBeaconThatWasDeleted_isNotCreatedAgain() {
        TrackedBeacon beacon = TestApp.trackedBeacon("Front door", 101);
        activity().onBeaconSelected(beacon);
        idle();
        ((TrackedBeaconsFragment) currentFragment()).removeBeacon(beacon.getId());

        selectTab(R.id.nav_scan_around);
        selectTab(R.id.nav_tracked_list);

        assertFalse(TestApp.data().isBeaconExists(beacon.getId()));
    }

    /** A wide screen gets wider margins, and the title moves in with the page. */
    @Test
    @Config(qualifiers = "w914dp-h411dp-land")
    public void wideScreen_titleLinesUpWithThePage() {
        selectTab(R.id.nav_scan_radar);
        TextView hint = activity().findViewById(R.id.radar_hint);
        assertEquals("Radar", left(titleText()), left(hint) + hint.getPaddingStart());

        activity().onBeaconSelected(TestApp.trackedBeacon("Front door", 101));
        idle();
        View card = ((RecyclerView) activity().findViewById(R.id.recycler_beacons)).getChildAt(0);
        assertEquals("Manage", left(titleText()), left(card));
    }

    private static int left(View view) {
        int[] place = new int[2];
        view.getLocationInWindow(place);
        return place[0];
    }

    private TextView titleText() {
        for (int i = 0; i < toolbar().getChildCount(); i++) {
            View child = toolbar().getChildAt(i);
            if (child instanceof TextView && title().contentEquals(((TextView) child).getText())) {
                return (TextView) child;
            }
        }
        throw new AssertionError("No title " + title());
    }

    private MainNavigationActivity activity() {
        return controller.get();
    }

    private Object currentFragment() {
        return activity().getSupportFragmentManager().findFragmentById(R.id.content_frame);
    }

    private Toolbar toolbar() {
        return activity().findViewById(R.id.toolbar);
    }

    private String title() {
        return String.valueOf(toolbar().getTitle());
    }

    private TextView scanButton() {
        return activity().findViewById(R.id.scan_button);
    }

    private BottomNavigationView tabs() {
        return activity().findViewById(R.id.bottom_navigation);
    }

    private void selectTab(int itemId) {
        tabs().setSelectedItemId(itemId);
        idle();
    }

    private void pressBack() {
        activity().getOnBackPressedDispatcher().onBackPressed();
        idle();
    }

    private void rotate() {
        controller.recreate();
        idle();
    }

    private static int countToolbars(View view) {
        int count = view instanceof Toolbar ? 1 : 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                count += countToolbars(group.getChildAt(i));
            }
        }
        return count;
    }
}
