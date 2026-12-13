package com.samebits.beacon.locator.util;

public final class ForegroundScanPolicy {

    public enum Decision {
        START_OR_KEEP_FGS,
        KEEP_ONLY_IF_RUNNING,
        STOP_FGS
    }

    private ForegroundScanPolicy() {
    }

    public static Decision decide(
            boolean backgroundScanPref,
            boolean hasScanPermissions,
            int enabledRegionsCount,
            boolean canStartFgsNow
    ) {
        if (!backgroundScanPref || !hasScanPermissions || enabledRegionsCount <= 0) {
            return Decision.STOP_FGS;
        }
        return canStartFgsNow ? Decision.START_OR_KEEP_FGS : Decision.KEEP_ONLY_IF_RUNNING;
    }
}
