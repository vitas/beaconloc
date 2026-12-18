/*
 *
 *  Copyright (c) 2015 SameBits UG. All rights reserved.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.samebits.beacon.locator.ui.activity;


import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.IdRes;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.data.DataManager;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.ui.fragment.BeaconFragment;
import com.samebits.beacon.locator.ui.fragment.DetectedBeaconsFragment;
import com.samebits.beacon.locator.ui.fragment.ScanFragment;
import com.samebits.beacon.locator.ui.fragment.ScanRadarFragment;
import com.samebits.beacon.locator.ui.fragment.TrackedBeaconsFragment;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.DialogBuilder;
import com.samebits.beacon.locator.util.EdgeToEdgeHelper;
import com.samebits.beacon.locator.util.PermissionUtils;
import com.samebits.beacon.locator.util.WhiteListUtils;

import org.altbeacon.beacon.BeaconManager;

public class MainNavigationActivity extends BaseActivity
        implements BeaconFragment.OnTrackedBeaconSelectedListener {

    public static final int PERMISSION_REQUEST_COARSE_LOCATION = 1;

    private BottomNavigationView mTabs;
    private ExtendedFloatingActionButton mScanButton;

    BeaconManager mBeaconManager;

    private final OnBackPressedCallback mBackToScan = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            openScan();
        }
    };

    private final ActivityResultLauncher<String[]> mPermissionsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                if (PermissionUtils.hasScanPermissions(this)) {
                    Log.d(Constants.TAG, "Required scan permissions granted");
                    verifyBluetooth();
                    BeaconLocatorApp.from(this).syncForegroundScanningState(true);
                    WhiteListUtils.startAutoStartActivity(this);
                } else {
                    final Dialog permFailedDialog = DialogBuilder.createSimpleOkErrorDialog(
                            this,
                            getString(R.string.dialog_error_functionality_limited),
                            getString(R.string.error_message_location_access_not_granted)
                    );
                    permFailedDialog.show();
                }
            });

    public static Intent getStartIntent(Context context) {
        return new Intent(context, MainNavigationActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_navigation);
        EdgeToEdgeHelper.applyTopAndSideInsets(findViewById(R.id.main_root));
        setSupportActionBar(findViewById(R.id.toolbar));

        mScanButton = findViewById(R.id.scan_button);
        mScanButton.setOnClickListener(v -> startOrStopScan());

        mTabs = findViewById(R.id.bottom_navigation);
        mTabs.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        getOnBackPressedDispatcher().addCallback(this, mBackToScan);

        mBeaconManager = BeaconLocatorApp.from(this).getComponent().beaconManager();

        boolean requestedPermissions = checkPermissions();
        verifyBluetooth();

        if (!requestedPermissions && PermissionUtils.hasScanPermissions(this)) {
            WhiteListUtils.startAutoStartActivity(this);
        }

        if (savedInstanceState != null) {
            updateBars(tabOf(getFragmentInstance(R.id.content_frame)));
        } else {
            TrackedBeacon beacon = getIntent().getParcelableExtra(Constants.ARG_BEACON);
            if (beacon != null) {
                onBeaconSelected(beacon);
            } else {
                showTab(R.id.nav_scan_around);
            }
        }
    }

    private boolean checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            String[] missingScan = PermissionUtils.missingScanPermissions(this);
            if (missingScan.length > 0) {
                String[] allMissing = PermissionUtils.missingRuntimePermissions(this);
                final Dialog permDialog = DialogBuilder.createSimpleOkErrorDialog(
                        this,
                        getString(R.string.dialog_error_need_location_access),
                        getString(R.string.error_message_location_access_need_tobe_granted)
                );
                permDialog.setOnDismissListener(dialog -> mPermissionsLauncher.launch(allMissing));
                permDialog.show();
                return true;
            }
        }
        return false;
    }

    private void verifyBluetooth() {
        if (!PermissionUtils.hasBluetoothConnectPermission(this)) {
            return;
        }
        try {
            if (!mBeaconManager.checkAvailability()) {
                final Dialog bleDialog = DialogBuilder.createSimpleOkErrorDialog(
                        this,
                        getString(R.string.dialog_error_ble_not_enabled),
                        getString(R.string.error_message_please_enable_bluetooth)
                );
                bleDialog.show();
            }
        } catch (SecurityException e) {
            Log.w(Constants.TAG, "Missing Bluetooth permission when checking availability", e);
        } catch (RuntimeException e) {
            final Dialog bleDialog = DialogBuilder.createSimpleOkErrorDialog(
                    this,
                    getString(R.string.dialog_error_ble_not_supported),
                    getString(R.string.error_message_bluetooth_le_not_supported)
            );
            bleDialog.show();
        }
    }

    /**
     * Detaching keeps a screen's state, such as scan results, and still runs its onStop, which
     * ends a running scan.
     */
    private void showTab(@IdRes int tabId) {
        FragmentManager fragments = getSupportFragmentManager();
        Fragment current = getFragmentInstance(R.id.content_frame);
        Fragment next = fragments.findFragmentByTag(tagOf(tabId));

        if (next == null || next != current) {
            FragmentTransaction transaction = fragments.beginTransaction();
            if (current != null) {
                transaction.detach(current);
            }
            if (next == null) {
                transaction.add(R.id.content_frame, createFragment(tabId), tagOf(tabId));
            } else {
                transaction.attach(next);
            }
            transaction.commitNow();
        }
        updateBars(tabId);
    }

    private static Fragment createFragment(@IdRes int tabId) {
        if (tabId == R.id.nav_scan_radar) {
            return ScanRadarFragment.newInstance();
        }
        if (tabId == R.id.nav_tracked_list) {
            return TrackedBeaconsFragment.newInstance();
        }
        return DetectedBeaconsFragment.newInstance();
    }

    private static String tagOf(@IdRes int tabId) {
        if (tabId == R.id.nav_scan_radar) {
            return Constants.TAG_FRAGMENT_SCAN_RADAR;
        }
        if (tabId == R.id.nav_tracked_list) {
            return Constants.TAG_FRAGMENT_TRACKED_BEACON_LIST;
        }
        return Constants.TAG_FRAGMENT_SCAN_LIST;
    }

    @IdRes
    private static int tabOf(Fragment fragment) {
        if (fragment instanceof ScanRadarFragment) {
            return R.id.nav_scan_radar;
        }
        if (fragment instanceof TrackedBeaconsFragment) {
            return R.id.nav_tracked_list;
        }
        return R.id.nav_scan_around;
    }

    private void updateBars(@IdRes int tabId) {
        setTitle(mTabs.getMenu().findItem(tabId).getTitle());
        mScanButton.setVisibility(tabId == R.id.nav_tracked_list ? View.GONE : View.VISIBLE);
        updateScanButton();
        mBackToScan.setEnabled(tabId != R.id.nav_scan_around);
    }

    /** Called by the scan screens, so that the button always shows what the scan really does. */
    public void updateScanButton() {
        Fragment current = getFragmentInstance(R.id.content_frame);
        boolean scanning = current instanceof ScanFragment && ((ScanFragment) current).isScanning();
        mScanButton.setText(scanning ? R.string.action_stop_scan : R.string.action_scan_around);
        mScanButton.setIconResource(scanning ? R.drawable.ic_stop : R.drawable.ic_scan);
    }

    private void startOrStopScan() {
        Fragment current = getFragmentInstance(R.id.content_frame);
        if (current instanceof ScanFragment) {
            ((ScanFragment) current).scanStartStopAction();
        }
    }

    public void openScan() {
        mTabs.setSelectedItemId(R.id.nav_scan_around);
    }

    @Override
    public void onBeaconSelected(TrackedBeacon beacon) {
        DataManager data = BeaconLocatorApp.from(this).getComponent().dataManager();
        if (data.isBeaconExists(beacon.getId())) {
            data.updateBeacon(beacon);
        } else {
            data.createBeacon(beacon);
        }
        mTabs.setSelectedItemId(R.id.nav_tracked_list);
        ((TrackedBeaconsFragment) getFragmentInstance(R.id.content_frame)).scrollToBeacon(beacon.getId());
    }
}
