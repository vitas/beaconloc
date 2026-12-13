package com.samebits.beacon.locator.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.TrackedBeacon;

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
}
