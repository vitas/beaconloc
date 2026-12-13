package com.samebits.beacon.locator.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ForegroundScanPolicyTest {

    @Test
    public void decide_withoutPermissions_returnsStop() {
        assertEquals(
                ForegroundScanPolicy.Decision.STOP_FGS,
                ForegroundScanPolicy.decide(true, false, 2, true)
        );
    }

    @Test
    public void decide_withZeroEnabledRegions_returnsStop() {
        assertEquals(
                ForegroundScanPolicy.Decision.STOP_FGS,
                ForegroundScanPolicy.decide(true, true, 0, true)
        );
    }

    @Test
    public void decide_withBackgroundScanDisabled_returnsStop() {
        assertEquals(
                ForegroundScanPolicy.Decision.STOP_FGS,
                ForegroundScanPolicy.decide(false, true, 2, true)
        );
    }

    @Test
    public void decide_allConditionsMetInForeground_returnsStartOrKeep() {
        assertEquals(
                ForegroundScanPolicy.Decision.START_OR_KEEP_FGS,
                ForegroundScanPolicy.decide(true, true, 1, true)
        );
    }

    @Test
    public void decide_allConditionsMetInBackground_returnsKeepOnlyIfRunning() {
        assertEquals(
                ForegroundScanPolicy.Decision.KEEP_ONLY_IF_RUNNING,
                ForegroundScanPolicy.decide(true, true, 1, false)
        );
    }
}
