package com.samebits.beacon.locator.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DbStoreServiceTest {

    @Test
    public void getEnabledBeaconActionsByEvent_filtersByEnabledEventTypeAndBeaconId() {
        DbStoreService db = new DbStoreService(ApplicationProvider.getApplicationContext());

        TrackedBeacon beacon = new TrackedBeacon();
        beacon.setId("beacon-db-1");
        beacon.setUUID("2f234454-cf6d-4a0f-adf2-f4911ba9ffa6");
        beacon.setMajor("10");
        beacon.setMinor("20");
        beacon.setBluetoothName("TestBeacon");
        beacon.setBluetoothAddress("AA:BB:CC:DD:EE:FF");
        beacon.setType(0);
        assertTrue(db.createBeacon(beacon));

        ActionBeacon enterAction = new ActionBeacon("beacon-db-1", "Enter Rule");
        enterAction.setEventType(ActionBeacon.EventType.EVENT_ENTERS_REGION);
        enterAction.setIsEnabled(true);
        assertTrue(db.createBeaconAction(enterAction));

        ActionBeacon leaveAction = new ActionBeacon("beacon-db-1", "Leave Rule");
        leaveAction.setEventType(ActionBeacon.EventType.EVENT_LEAVES_REGION);
        leaveAction.setIsEnabled(true);
        assertTrue(db.createBeaconAction(leaveAction));

        ActionBeacon disabledEnter = new ActionBeacon("beacon-db-1", "Disabled Enter");
        disabledEnter.setEventType(ActionBeacon.EventType.EVENT_ENTERS_REGION);
        disabledEnter.setIsEnabled(false);
        assertTrue(db.createBeaconAction(disabledEnter));

        List<ActionBeacon> enterResults = db.getEnabledBeaconActionsByEvent(
                ActionBeacon.EventType.EVENT_ENTERS_REGION.getValue(),
                "beacon-db-1"
        );
        assertEquals(1, enterResults.size());
        assertEquals("Enter Rule", enterResults.get(0).getName());

        List<ActionBeacon> leaveResults = db.getEnabledBeaconActionsByEvent(
                ActionBeacon.EventType.EVENT_LEAVES_REGION.getValue(),
                "beacon-db-1"
        );
        assertEquals(1, leaveResults.size());
        assertEquals("Leave Rule", leaveResults.get(0).getName());
    }

    @Test
    public void createBeaconAction_keepsTheIdOfAnActionThatHadOne() {
        DbStoreService db = new DbStoreService(ApplicationProvider.getApplicationContext());
        TrackedBeacon beacon = TestApp.trackedBeacon("Front door", 101);
        db.createBeacon(beacon);
        db.createBeaconAction(new ActionBeacon(beacon.getId(), "First"));
        db.createBeaconAction(new ActionBeacon(beacon.getId(), "Second"));
        db.createBeaconAction(new ActionBeacon(beacon.getId(), "Third"));
        ActionBeacon second = db.getBeaconActions(beacon.getId()).get(1);
        db.deleteBeaconAction(second.getId());

        assertTrue(db.createBeaconAction(second));

        List<ActionBeacon> actions = db.getBeaconActions(beacon.getId());
        assertEquals(3, actions.size());
        assertEquals("Second", actions.get(1).getName());
        assertEquals(second.getId(), actions.get(1).getId());
    }

    @Test
    public void restoreBeacon_bringsItBackInItsPlaceWithEverythingItHad() {
        DbStoreService db = new DbStoreService(ApplicationProvider.getApplicationContext());
        TrackedBeacon first = TestApp.trackedBeacon("Front door", 101);
        first.setTimeLastSeen(1234567890L);
        db.createBeacon(first);
        db.createBeacon(TestApp.trackedBeacon("Garage", 102));
        db.createBeaconAction(new ActionBeacon(first.getId(), "Plain"));
        ActionBeacon detailed = new ActionBeacon(first.getId(), "Detailed");
        detailed.setEventType(ActionBeacon.EventType.EVENT_NEAR_YOU);
        detailed.setActionType(ActionBeacon.ActionType.ACTION_URL);
        detailed.setActionParam("https://example.com");
        detailed.setIsEnabled(true);
        detailed.getNotification().setIsEnabled(true);
        detailed.getNotification().setMessage("Hello");
        detailed.getNotification().setRingtone("content://ringtone/1");
        detailed.getNotification().setIsVibrate(true);
        db.createBeaconAction(detailed);

        TrackedBeacon deleted = db.getBeacon(first.getId());
        long rowId = db.getBeaconRowId(first.getId());
        db.deleteBeacon(first.getId(), true);
        assertTrue(db.restoreBeacon(deleted, rowId));

        List<TrackedBeacon> beacons = db.getBeacons();
        assertEquals(2, beacons.size());
        TrackedBeacon restored = beacons.get(0);
        assertEquals("Front door", restored.getBluetoothName());
        assertEquals(1234567890L, restored.getTimeLastSeen());
        assertEquals(2, restored.getActions().size());
        ActionBeacon action = restored.getActions().get(1);
        assertEquals(detailed.getId(), action.getId());
        assertEquals("Detailed", action.getName());
        assertEquals(ActionBeacon.EventType.EVENT_NEAR_YOU, action.getEventType());
        assertEquals(ActionBeacon.ActionType.ACTION_URL, action.getActionType());
        assertEquals("https://example.com", action.getActionParam());
        assertTrue(action.isEnabled());
        assertTrue(action.getNotification().isEnabled());
        assertEquals("Hello", action.getNotification().getMessage());
        assertEquals("content://ringtone/1", action.getNotification().getRingtone());
        assertTrue(action.getNotification().isVibrate());
    }
}
