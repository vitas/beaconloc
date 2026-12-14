package com.samebits.beacon.locator.model;

import static org.junit.Assert.assertEquals;

import org.altbeacon.beacon.Beacon;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Regression tests for GitHub issue #32: AltBeacon is detected as iBeacon.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DetectedBeaconTypeTest {

    private static DetectedBeacon beaconWithTypeCode(int typeCode) {
        Beacon beacon = new Beacon.Builder()
                .setId1("2f234454-cf6d-4a0f-adf2-f4911ba9ffa6")
                .setId2("1")
                .setId3("2")
                .setBeaconTypeCode(typeCode)
                .setTxPower(-59)
                .setRssi(-70)
                .build();
        return new DetectedBeacon(beacon);
    }

    @Test
    public void altBeaconTypeCode_isReportedAsAltBeacon() {
        assertEquals(IManagedBeacon.BeaconType.ALTBEACON, beaconWithTypeCode(0xbeac).getBeaconType());
    }

    @Test
    public void iBeaconTypeCode_isReportedAsIBeacon() {
        assertEquals(IManagedBeacon.BeaconType.IBEACON, beaconWithTypeCode(0x0215).getBeaconType());
    }

    @Test
    public void appleManufacturerIBeaconTypeCode_isReportedAsIBeacon() {
        assertEquals(IManagedBeacon.BeaconType.IBEACON, beaconWithTypeCode(0x4c000215).getBeaconType());
    }

    @Test
    public void eddystoneTypeCodes_areStillReportedAsEddystone() {
        assertEquals(IManagedBeacon.BeaconType.EDDYSTONE_UID, beaconWithTypeCode(0x00).getBeaconType());
        assertEquals(IManagedBeacon.BeaconType.EDDYSTONE_URL, beaconWithTypeCode(0x10).getBeaconType());
        assertEquals(IManagedBeacon.BeaconType.EDDYSTONE_TLM, beaconWithTypeCode(0x20).getBeaconType());
    }
}
