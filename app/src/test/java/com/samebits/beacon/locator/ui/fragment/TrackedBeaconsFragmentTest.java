package com.samebits.beacon.locator.ui.fragment;

import static com.samebits.beacon.locator.testutil.TestApp.idle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Intent;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.ActionBeacon.ActionType;
import com.samebits.beacon.locator.model.ActionBeacon.EventType;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;
import com.samebits.beacon.locator.ui.activity.BeaconActionActivity;
import com.samebits.beacon.locator.ui.activity.MainNavigationActivity;
import com.samebits.beacon.locator.util.Constants;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

/** The Manage screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp")
public class TrackedBeaconsFragmentTest {

    private ActivityController<MainNavigationActivity> controller;

    @Before
    public void setUp() {
        TestApp.allowScanning();
    }

    @After
    public void tearDown() {
        controller.close();
    }

    @Test
    public void card_leadsWithNameTypeAndLastSeen() {
        TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));

        openManage();

        assertEquals("Front door", text(card(0), R.id.beacon_name));
        assertEquals("iBeacon, last seen just now", text(card(0), R.id.beacon_last_seen));
        assertEquals("UUID e2c56db5-dffb-48d2-b060-d0f5a71096e0\nMajor 1, Minor 101",
                text(card(0), R.id.beacon_identifiers));
    }

    @Test
    public void card_lastSeen_readsAsASentence() {
        long hour = DateUtils.HOUR_IN_MILLIS;
        storeLastSeen("Today", 1, System.currentTimeMillis() - 3 * hour);
        storeLastSeen("Yesterday", 2, System.currentTimeMillis() - 24 * hour);
        storeLastSeen("Long ago", 3, new GregorianCalendar(2020, Calendar.MARCH, 5).getTimeInMillis());
        storeLastSeen("Clock was changed", 4, System.currentTimeMillis() + 3 * hour);

        openManage();

        assertEquals("iBeacon, last seen 3 hours ago", text(card(0), R.id.beacon_last_seen));
        assertEquals("iBeacon, last seen yesterday", text(card(1), R.id.beacon_last_seen));
        assertEquals("iBeacon, last seen Mar 5, 2020", text(card(2), R.id.beacon_last_seen));
        assertEquals("iBeacon, last seen just now", text(card(3), R.id.beacon_last_seen));
    }

    @Test
    public void card_ofAnEddystoneUidBeacon_namesNamespaceAndInstance() {
        TestApp.store(TestApp.eddystoneUid());

        openManage();

        assertEquals("Namespace 0xf7826da6bc5b71e0893e\nInstance 0x4b6f6b6f3031",
                text(card(0), R.id.beacon_identifiers));
    }

    @Test
    public void card_ofAnEddystoneUrlBeacon_showsItsUrl() {
        TestApp.store(TestApp.eddystoneUrl("https://example.com"));

        openManage();

        assertEquals("URL https://example.com", text(card(0), R.id.beacon_identifiers));
    }

    @Test
    public void actionRow_saysWhenItRunsAndWhatItDoes() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        TestApp.storeAction(beacon, "Welcome home", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);

        openManage();

        assertEquals("Welcome home", text(actionRow(0, 0), R.id.action_name));
        assertEquals("Enters region: Call URL in background", text(actionRow(0, 0), R.id.action_summary));
    }

    @Test
    public void actionRow_mentionsItsNotification() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        ActionBeacon both = TestApp.storeAction(beacon, "Both", EventType.EVENT_LEAVES_REGION, ActionType.ACTION_URL);
        both.getNotification().setIsEnabled(true);
        TestApp.data().updateBeaconAction(both);
        ActionBeacon notifyOnly = TestApp.storeAction(beacon, "Notify only", EventType.EVENT_NEAR_YOU, ActionType.ACTION_NONE);
        notifyOnly.getNotification().setIsEnabled(true);
        TestApp.data().updateBeaconAction(notifyOnly);
        TestApp.storeAction(beacon, "Nothing", EventType.EVENT_NEAR_YOU, ActionType.ACTION_NONE);

        openManage();

        assertEquals("Leaves region: Call URL in background, Notification", text(actionRow(0, 0), R.id.action_summary));
        assertEquals("Near you: Notification", text(actionRow(0, 1), R.id.action_summary));
        assertEquals("Near you: None", text(actionRow(0, 2), R.id.action_summary));
    }

    @Test
    public void emptyList_pointsToScan() {
        openManage();

        View emptyView = activity().findViewById(R.id.empty_view);
        assertEquals(View.VISIBLE, emptyView.getVisibility());
        assertEquals("No beacons yet", text(emptyView, R.id.empty_title));

        activity().findViewById(R.id.empty_action).performClick();
        idle();

        assertEquals("Scan", String.valueOf(activity().getTitle()));
    }

    @Test
    public void menuButton_offersToAddAnActionOrDeleteTheBeacon() {
        TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        openManage();

        card(0).findViewById(R.id.beacon_menu).performClick();

        assertEquals(Arrays.asList("Add action", "Delete beacon"), TestApp.popupMenuTitles());
    }

    @Test
    public void longPress_opensTheSameMenuAndIsNotAlsoATap() {
        TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        openManage();

        assertTrue("The long press must be used up", card(0).performLongClick());

        assertEquals(Arrays.asList("Add action", "Delete beacon"), TestApp.popupMenuTitles());
    }

    @Test
    public void deletingABeacon_canBeUndone() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        TestApp.storeAction(beacon, "Welcome home", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        TestApp.store(TestApp.iBeacon("Garage", 102, 1.2));
        openManage();

        card(0).findViewById(R.id.beacon_menu).performClick();
        TestApp.choosePopupMenuItem("Delete beacon");

        assertFalse(TestApp.data().isBeaconExists(beacon.getId()));
        assertEquals("Garage", text(card(0), R.id.beacon_name));
        assertEquals("Front door deleted", snackbarText());

        undo();

        assertEquals("Front door", text(card(0), R.id.beacon_name));
        assertEquals("Welcome home", text(actionRow(0, 0), R.id.action_name));
        assertEquals("Garage", text(card(1), R.id.beacon_name));
        assertEquals(1, TestApp.data().getBeacon(beacon.getId()).getActions().size());
    }

    @Test
    public void deletingTheOnlyBeacon_showsTheEmptyMessageUntilUndone() {
        TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        openManage();

        card(0).findViewById(R.id.beacon_menu).performClick();
        TestApp.choosePopupMenuItem("Delete beacon");
        assertEquals(View.VISIBLE, activity().findViewById(R.id.empty_view).getVisibility());

        undo();
        assertEquals(View.GONE, activity().findViewById(R.id.empty_view).getVisibility());
    }

    @Test
    public void deletingAnAction_canBeUndone() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        ActionBeacon first = TestApp.storeAction(beacon, "First", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        TestApp.storeAction(beacon, "Second", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        openManage();

        actionRow(0, 0).findViewById(R.id.action_delete).performClick();
        idle();

        assertEquals("Second", text(actionRow(0, 0), R.id.action_name));
        assertEquals("First deleted", snackbarText());

        undo();

        assertEquals("First", text(actionRow(0, 0), R.id.action_name));
        assertEquals(first.getId(), TestApp.data().getBeacon(beacon.getId()).getActions().get(0).getId());
    }

    @Test
    public void deletingAndUndoing_updatesBackgroundScanning() {
        PreferenceManager.getDefaultSharedPreferences(TestApp.get()).edit()
                .putBoolean("scan_background_switch", true).commit();
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        ActionBeacon action = TestApp.storeAction(beacon, "Welcome home", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        TestApp.data().enableBeaconAction(action.getId(), true);
        TestApp.get().syncForegroundScanningState(true);
        openManage();
        assertTrue("Precondition: an enabled action is watched", TestApp.get().isForegroundScanningActive());

        card(0).findViewById(R.id.beacon_menu).performClick();
        TestApp.choosePopupMenuItem("Delete beacon");
        assertFalse(TestApp.get().isForegroundScanningActive());

        undo();
        assertTrue(TestApp.get().isForegroundScanningActive());
    }

    @Test
    public void leavingManage_endsTheOfferToUndo() {
        TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        openManage();
        card(0).findViewById(R.id.beacon_menu).performClick();
        TestApp.choosePopupMenuItem("Delete beacon");
        assertNotNull(snackbarText());

        tabs().setSelectedItemId(R.id.nav_scan_around);
        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));

        assertNull(snackbarText());
    }

    @Test
    public void addingAnAction_opensItForEditing() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        openManage();

        card(0).findViewById(R.id.add_action).performClick();
        idle();

        List<ActionBeacon> actions = TestApp.data().getBeacon(beacon.getId()).getActions();
        assertEquals(1, actions.size());
        assertFalse("A new action must not run before it is set up", actions.get(0).isEnabled());
        Intent editor = shadowOf(activity()).getNextStartedActivity();
        assertEquals(BeaconActionActivity.class.getName(), editor.getComponent().getClassName());
        ActionBeacon edited = editor.getParcelableExtra(Constants.ARG_ACTION_BEACON);
        assertEquals(actions.get(0).getId(), edited.getId());
    }

    @Test
    public void addingAnAction_endsTheOfferToUndo() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        TestApp.storeAction(beacon, "First", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        openManage();
        actionRow(0, 0).findViewById(R.id.action_delete).performClick();
        idle();

        // The new action may take over the deleted one's id, so undoing could not bring it back.
        card(0).findViewById(R.id.add_action).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));

        assertNull(snackbarText());
    }

    @Test
    public void actionSwitch_turnsTheActionOnAndOff() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        TestApp.storeAction(beacon, "Welcome home", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        openManage();
        CompoundButton enabled = actionRow(0, 0).findViewById(R.id.action_enabled);
        assertFalse(enabled.isChecked());

        enabled.performClick();
        assertTrue(enabled.isChecked());
        assertTrue(TestApp.data().getBeacon(beacon.getId()).getActions().get(0).isEnabled());

        enabled.performClick();
        assertFalse(enabled.isChecked());
        assertFalse(TestApp.data().getBeacon(beacon.getId()).getActions().get(0).isEnabled());
    }

    /** The editor hands back everything it was given, so an old state would undo the switch. */
    @Test
    public void editorOpenedAfterSwitching_getsTheNewState() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        TestApp.storeAction(beacon, "Welcome home", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        openManage();

        actionRow(0, 0).findViewById(R.id.action_enabled).performClick();
        actionRow(0, 0).findViewById(R.id.action_row).performClick();

        ActionBeacon edited = shadowOf(activity()).getNextStartedActivity()
                .getParcelableExtra(Constants.ARG_ACTION_BEACON);
        assertTrue(edited.isEnabled());
    }

    @Test
    public void editedAction_isSavedAndShown() {
        TrackedBeacon beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
        TestApp.storeAction(beacon, "Old name", EventType.EVENT_ENTERS_REGION, ActionType.ACTION_URL);
        openManage();
        actionRow(0, 0).findViewById(R.id.action_row).performClick();
        Intent editor = shadowOf(activity()).getNextStartedActivity();
        ActionBeacon edited = editor.getParcelableExtra(Constants.ARG_ACTION_BEACON);
        edited.setName("New name");

        shadowOf(activity()).receiveResult(editor, Activity.RESULT_OK,
                new Intent().putExtra(Constants.ARG_ACTION_BEACON, edited));
        idle();

        assertEquals("New name", text(actionRow(0, 0), R.id.action_name));
        assertEquals("New name", TestApp.data().getBeacon(beacon.getId()).getActions().get(0).getName());
    }

    private static void storeLastSeen(String name, int minor, long time) {
        TrackedBeacon beacon = TestApp.trackedBeacon(name, minor);
        beacon.setTimeLastSeen(time);
        TestApp.data().createBeacon(beacon);
    }

    private void openManage() {
        controller = Robolectric.buildActivity(MainNavigationActivity.class).setup();
        tabs().setSelectedItemId(R.id.nav_tracked_list);
        idle();
    }

    private MainNavigationActivity activity() {
        return controller.get();
    }

    private BottomNavigationView tabs() {
        return activity().findViewById(R.id.bottom_navigation);
    }

    private View card(int position) {
        RecyclerView list = activity().findViewById(R.id.recycler_beacons);
        list.scrollToPosition(position);
        idle();
        return list.findViewHolderForAdapterPosition(position).itemView;
    }

    private View actionRow(int beaconPosition, int position) {
        RecyclerView list = card(beaconPosition).findViewById(R.id.recycler_actions);
        return list.findViewHolderForAdapterPosition(position).itemView;
    }

    private static String text(View parent, int id) {
        return ((TextView) parent.findViewById(id)).getText().toString();
    }

    private String snackbarText() {
        TextView text = activity().findViewById(com.google.android.material.R.id.snackbar_text);
        return text == null ? null : text.getText().toString();
    }

    private void undo() {
        activity().findViewById(com.google.android.material.R.id.snackbar_action).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
    }
}
