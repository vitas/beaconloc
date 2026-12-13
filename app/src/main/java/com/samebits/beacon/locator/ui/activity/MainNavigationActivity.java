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
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import android.util.Log;
import android.view.MenuItem;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.LinearInterpolator;

import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.ui.fragment.BeaconFragment;
import com.samebits.beacon.locator.ui.fragment.DetectedBeaconsFragment;
import com.samebits.beacon.locator.ui.fragment.ScanFragment;
import com.samebits.beacon.locator.ui.fragment.ScanRadarFragment;
import com.samebits.beacon.locator.ui.fragment.TrackedBeaconsFragment;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.DialogBuilder;
import com.samebits.beacon.locator.util.PermissionUtils;
import com.samebits.beacon.locator.util.WhiteListUtils;

import org.altbeacon.beacon.BeaconManager;

public class MainNavigationActivity extends BaseActivity
        implements NavigationView.OnNavigationItemSelectedListener, BeaconFragment.OnTrackedBeaconSelectedListener {

    public static final int PERMISSION_REQUEST_COARSE_LOCATION = 1;

    FloatingActionButton fab;
    DrawerLayout drawer;
    Toolbar toolbar;
    NavigationView navigationView;

    BeaconManager mBeaconManager;

    TrackedBeacon mSelectedBeacon;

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

    void navAction() {

        Fragment currentFragment = getFragmentInstance(R.id.content_frame);
        if (currentFragment != null) {
            String tag = currentFragment.getTag();
            switch (tag) {
                case Constants.TAG_FRAGMENT_SCAN_LIST:
                case Constants.TAG_FRAGMENT_SCAN_RADAR:
                    ((ScanFragment) currentFragment).scanStartStopAction();
                    break;
                case Constants.TAG_FRAGMENT_TRACKED_BEACON_LIST:
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_navigation);
        fab = findViewById(R.id.fab);
        drawer = findViewById(R.id.drawer_layout);
        toolbar = findViewById(R.id.toolbar);
        navigationView = findViewById(R.id.nav_view);
        fab.setOnClickListener(v -> navAction());

        setupToolbar();
        setupPredictiveBack();

        navigationView.setNavigationItemSelectedListener(this);

        mBeaconManager = BeaconLocatorApp.from(this).getComponent().beaconManager();

        boolean requestedPermissions = checkPermissions();
        verifyBluetooth();

        if (!requestedPermissions && PermissionUtils.hasScanPermissions(this)) {
            WhiteListUtils.startAutoStartActivity(this);
        }

        readExtras();

        if (null == savedInstanceState) {
            if (mSelectedBeacon != null) {
                launchTrackedListView();
            } else {
                launchScanBeaconView();
            }
        }

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    protected void readExtras() {
        Intent intent = getIntent();
        if (intent.getExtras() != null) {
            mSelectedBeacon = intent.getExtras().getParcelable(Constants.ARG_BEACON);
        }
    }

    private void setupToolbar() {

        setSupportActionBar(toolbar);

        final ActionBar ab = getSupportActionBar();
        if (ab != null) {
            ab.setDisplayHomeAsUpEnabled(true);
        }

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar,
                R.string.nav_drawer_open,
                R.string.nav_drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();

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

    private void setupPredictiveBack() {
        final OnBackPressedCallback drawerBackCallback = new OnBackPressedCallback(
                drawer.isDrawerOpen(GravityCompat.START)
        ) {
            @Override
            public void handleOnBackPressed() {
                drawer.closeDrawer(GravityCompat.START);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, drawerBackCallback);
        drawer.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(false);
            }

            @Override
            public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {
                drawerBackCallback.setEnabled(slideOffset > 0f);
            }
        });
        drawer.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                drawerBackCallback.setEnabled(drawer.isDrawerOpen(GravityCompat.START))
        );
    }


    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        // Handle navigation ui item clicks here.
        int id = item.getItemId();

        if (id == R.id.nav_scan_radar) {
            launchRadarScanView();
        } else if (id == R.id.nav_scan_around) {
            launchScanBeaconView();
        } else if (id == R.id.nav_settings) {
            launchSettingsActivity();
        } else if (id == R.id.nav_tracked_list) {
            launchTrackedListView();
        }

        drawer.closeDrawer(GravityCompat.START);
        return true;
    }


    private void createOrResumeFragment(String fragmentTag) {
        androidx.fragment.app.FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction ft = fragmentManager.beginTransaction();
        boolean fragmentPopped = false;

        Fragment fragment = fragmentManager.findFragmentByTag(fragmentTag);

        if (fragmentManager.getBackStackEntryCount() > 0){
            fragmentPopped = fragmentManager.popBackStackImmediate(fragmentTag, 0);
        }

        if(!fragmentPopped && fragment == null){
            //Create an new instance if it is null and add it to stack
            switch(fragmentTag) {
                case Constants.TAG_FRAGMENT_SCAN_LIST:
                    fragment = DetectedBeaconsFragment.newInstance();
                    break;
                case Constants.TAG_FRAGMENT_SCAN_RADAR:
                    fragment = ScanRadarFragment.newInstance();
                    break;
                case Constants.TAG_FRAGMENT_TRACKED_BEACON_LIST:
                    fragment = TrackedBeaconsFragment.newInstance();
                    if (mSelectedBeacon != null) {
                        Bundle bundles = new Bundle();
                        bundles.putParcelable(Constants.ARG_BEACON, mSelectedBeacon);
                        fragment.setArguments(bundles);
                    }
                    break;
            }
            ft.addToBackStack(fragmentTag);
        }
        ft.replace(R.id.content_frame, fragment, fragmentTag);

        ft.commit();

        fragmentManager.executePendingTransactions();

    }

    private void addScanBeaconFragment() {
        createOrResumeFragment(Constants.TAG_FRAGMENT_SCAN_LIST);
    }

    private void addRadarScanFragment() {
        createOrResumeFragment(Constants.TAG_FRAGMENT_SCAN_RADAR);
    }

    private void addTrackedListFragment() {
        createOrResumeFragment(Constants.TAG_FRAGMENT_TRACKED_BEACON_LIST);
    }

    public void hideFab() {
        fab.clearAnimation();
        Animation animation = AnimationUtils.loadAnimation(this, R.anim.hide_fab);
        fab.startAnimation(animation);

        CoordinatorLayout.LayoutParams params =
                (CoordinatorLayout.LayoutParams) fab.getLayoutParams();
        FloatingActionButton.Behavior behavior =
                (FloatingActionButton.Behavior) params.getBehavior();

        if (behavior != null) {
            behavior.setAutoHideEnabled(false);
        }

        fab.hide();
    }

    public void swappingFabUp() {
        fab.clearAnimation();
        Animation animation = AnimationUtils.loadAnimation(this, R.anim.pop_up);
        fab.startAnimation(animation);
        fab.show();
        CoordinatorLayout.LayoutParams params =
                (CoordinatorLayout.LayoutParams) fab.getLayoutParams();
        FloatingActionButton.Behavior behavior =
                (FloatingActionButton.Behavior) params.getBehavior();

        if (behavior != null) {
            behavior.setAutoHideEnabled(true);
        }
    }


    public void swappingFloatingScanIcon(boolean isScanning) {
        if (isScanning) {
            Animation mAnimation = new AlphaAnimation(1, 0);
            mAnimation.setDuration(200);
            mAnimation.setInterpolator(new LinearInterpolator());
            mAnimation.setRepeatCount(Animation.INFINITE);
            mAnimation.setRepeatMode(Animation.REVERSE);
            fab.startAnimation(mAnimation);
        } else {
            fab.clearAnimation();
        }
    }

    public void swappingFloatingIcon() {
        Fragment currentFragment = getFragmentInstance(R.id.content_frame);
        String tag = currentFragment.getTag();
        switch (tag) {
            case Constants.TAG_FRAGMENT_SCAN_LIST:
            case Constants.TAG_FRAGMENT_SCAN_RADAR:
                swappingFabUp();
                break;
            default:
                hideFab();
        }
    }

    private void launchScanBeaconView() {
        addScanBeaconFragment();
    }

    private void launchRadarScanView() {
        addRadarScanFragment();
    }

    private void launchTrackedListView() {
        addTrackedListFragment();
    }

    @Override
    public void onBeaconSelected(TrackedBeacon beacon) {
        mSelectedBeacon = beacon;
        launchTrackedListView();
    }
}
