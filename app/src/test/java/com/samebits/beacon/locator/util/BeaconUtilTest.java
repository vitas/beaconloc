package com.samebits.beacon.locator.util;

import static org.junit.Assert.assertEquals;

import com.samebits.beacon.locator.model.DetectedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BeaconUtilTest {

    @Test
    public void getDisplayName_isTheNameOrElseTheAddress() {
        assertEquals("Front door", displayName("Front door"));
        assertEquals("AA:BB:CC:DD:EE:65", displayName(null));
        assertEquals("AA:BB:CC:DD:EE:65", displayName(""));
    }

    private static String displayName(String name) {
        return BeaconUtil.getDisplayName(new DetectedBeacon(TestApp.iBeacon(name, 101, 1)));
    }
}
