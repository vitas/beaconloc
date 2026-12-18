package com.samebits.beacon.locator.ui.fragment;

import static com.samebits.beacon.locator.testutil.TestApp.idle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.DetectedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;
import com.samebits.beacon.locator.ui.activity.MainNavigationActivity;
import com.samebits.beacon.locator.ui.adapter.BeaconAdapter;

import org.altbeacon.beacon.Beacon;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowCountDownTimer;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;

/** The Scan screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp")
public class DetectedBeaconsFragmentTest {

    private ActivityController<MainNavigationActivity> controller;

    @Before
    public void openScan() {
        TestApp.allowScanning();
        controller = Robolectric.buildActivity(MainNavigationActivity.class).setup();
        idle();
    }

    @After
    public void closeApp() {
        controller.close();
    }

    @Test
    public void beforeScanning_explainsWhatToDo() {
        assertEquals("Find beacons nearby", emptyTitle());
        assertEquals(View.GONE, progress().getVisibility());
    }

    @Test
    public void whileScanning_saysItIsLooking() {
        scanButton().performClick();
        idle();

        assertEquals("Looking for beacons", emptyTitle());
        assertEquals(View.VISIBLE, progress().getVisibility());
    }

    @Test
    public void whenNothingTurnsUp_stopsAndSaysSo() {
        scanButton().performClick();
        idle();
        assertTrue(timeout().hasStarted());

        timeout().invokeFinish();
        idle();

        assertEquals("No beacons found", emptyTitle());
        assertEquals(View.GONE, progress().getVisibility());
        assertEquals("Scan", scanButton().getText().toString());
    }

    @Test
    public void onceSomethingIsFound_scanningGoesOnWithoutATimeout() {
        scanButton().performClick();
        found(TestApp.iBeacon("Front door", 101, 0.4));

        assertFalse(timeout().hasStarted());
        assertEquals(View.GONE, emptyView().getVisibility());
        assertEquals("Stop", scanButton().getText().toString());
    }

    @Test
    public void hint_tellsWhatToDoWithTheResults() {
        assertEquals(View.GONE, hint().getVisibility());

        found(TestApp.iBeacon("Front door", 101, 0.4));

        assertEquals(View.VISIBLE, hint().getVisibility());
        assertEquals("Tap a beacon to manage it", hint().getText().toString());
    }

    @Test
    public void card_leadsWithNameAndDistance() {
        found(TestApp.iBeacon("Front door", 101, 0.4));

        assertEquals("Front door", text(card(0), R.id.beacon_name));
        assertEquals("0.40 m", text(card(0), R.id.beacon_distance));
        assertEquals("iBeacon", text(card(0), R.id.beacon_type));
        assertEquals("Immediate", text(card(0), R.id.beacon_proximity));
        assertEquals("-4 dBm", text(card(0), R.id.beacon_rssi));
        assertEquals("-59 dBm", text(card(0), R.id.beacon_tx));
    }

    @Test
    public void card_ofABeaconWithoutAName_showsItsAddress() {
        found(TestApp.iBeacon(null, 101, 0.4));

        assertEquals("AA:BB:CC:DD:EE:65", text(card(0), R.id.beacon_name));
    }

    @Test
    public void card_ofABeaconThatWentQuiet_saysWhenItWasHeard() {
        found(TestApp.iBeacon("Front door", 101, 0.4));
        ((DetectedBeacon) adapter().getItem(0)).setTimeLastSeen(System.currentTimeMillis() - 20_000);

        adapter().notifyDataSetChanged();
        idle();

        assertEquals("20 seconds ago", text(card(0), R.id.beacon_proximity));
    }

    @Test
    public void nearestBeacon_comesFirst() {
        found(TestApp.iBeacon("Far", 1, 8), TestApp.iBeacon("Close", 2, 0.4));

        assertEquals("Close", text(card(0), R.id.beacon_name));
        assertEquals("Far", text(card(1), R.id.beacon_name));
    }

    @Test
    public void newScan_startsWithAnEmptyList() {
        found(TestApp.iBeacon("Front door", 101, 0.4));

        scanButton().performClick();
        idle();

        assertEquals("Looking for beacons", emptyTitle());
    }

    @Test
    public void tappingACard_managesThatBeacon() {
        Beacon beacon = TestApp.iBeacon("Front door", 101, 0.4);
        found(beacon);

        card(0).performClick();
        idle();

        assertTrue(TestApp.data().isBeaconExists(new DetectedBeacon(beacon).getId()));
        assertEquals("Manage", String.valueOf(controller.get().getTitle()));
    }

    @Test
    public void longPress_opensAMenuAndIsNotAlsoATap() {
        Beacon beacon = TestApp.iBeacon("Front door", 101, 0.4);
        found(beacon);

        assertTrue("The long press must be used up", card(0).performLongClick());

        assertEquals(Collections.singletonList("Manage"), TestApp.popupMenuTitles());
        assertFalse(TestApp.data().isBeaconExists(new DetectedBeacon(beacon).getId()));
    }

    /** Results arrive about once a second, so most long presses see at least one update. */
    @Test
    public void longPress_survivesAnUpdateWhileTheFingerIsDown() {
        Beacon beacon = TestApp.iBeacon("Front door", 101, 0.4);
        found(beacon);

        touch(card(0), MotionEvent.ACTION_DOWN);
        found(beacon);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));

        assertEquals(Collections.singletonList("Manage"), TestApp.popupMenuTitles());
    }

    @Test
    public void tap_survivesAnUpdateWhileTheFingerIsDown() {
        Beacon beacon = TestApp.iBeacon("Front door", 101, 0.4);
        found(beacon);

        touch(card(0), MotionEvent.ACTION_DOWN);
        found(beacon);
        touch(card(0), MotionEvent.ACTION_UP);
        idle();

        assertEquals("Manage", String.valueOf(controller.get().getTitle()));
    }

    @Test
    public void tappingACard_bringsThatBeaconIntoViewOnManage() {
        for (int i = 0; i < 20; i++) {
            TestApp.store(TestApp.iBeacon("Known " + i, i, 1));
        }
        found(TestApp.iBeacon("Front door", 101, 0.4));

        card(0).performClick();
        idle();

        RecyclerView managed = controller.get().findViewById(R.id.recycler_beacons);
        RecyclerView.ViewHolder last = managed.findViewHolderForAdapterPosition(20);
        assertNotNull("The new beacon is below the visible part of the list", last);
        assertEquals("Front door", text(last.itemView, R.id.beacon_name));
    }

    private void found(Beacon... beacons) {
        fragment().updateBeaconList(Arrays.asList(beacons));
        idle();
    }

    private void touch(View view, int action) {
        int[] corner = new int[2];
        view.getLocationInWindow(corner);
        long now = SystemClock.uptimeMillis();
        MotionEvent event = MotionEvent.obtain(now, now, action,
                corner[0] + view.getWidth() / 2f, corner[1] + view.getHeight() / 2f, 0);
        controller.get().getWindow().getDecorView().dispatchTouchEvent(event);
        event.recycle();
    }

    private DetectedBeaconsFragment fragment() {
        return (DetectedBeaconsFragment) controller.get().getSupportFragmentManager()
                .findFragmentById(R.id.content_frame);
    }

    private BeaconAdapter<?> adapter() {
        return (BeaconAdapter<?>) list().getAdapter();
    }

    private ShadowCountDownTimer timeout() {
        return shadowOf(fragment().mTimer);
    }

    private TextView hint() {
        return controller.get().findViewById(R.id.scan_hint);
    }

    private View emptyView() {
        return controller.get().findViewById(R.id.empty_view);
    }

    private String emptyTitle() {
        assertEquals(View.VISIBLE, emptyView().getVisibility());
        return text(emptyView(), R.id.empty_title);
    }

    private View progress() {
        return controller.get().findViewById(R.id.progress_indicator);
    }

    private TextView scanButton() {
        return controller.get().findViewById(R.id.scan_button);
    }

    private RecyclerView list() {
        return controller.get().findViewById(R.id.recycler_detected_beacons);
    }

    private View card(int position) {
        return list().findViewHolderForAdapterPosition(position).itemView;
    }

    private static String text(View parent, int id) {
        return ((TextView) parent.findViewById(id)).getText().toString();
    }
}
