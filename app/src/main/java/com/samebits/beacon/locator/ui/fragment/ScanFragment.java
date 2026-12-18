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

package com.samebits.beacon.locator.ui.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.RemoteException;
import android.util.Log;

import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.ui.activity.MainNavigationActivity;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.PreferencesUtil;

import org.altbeacon.beacon.Beacon;
import org.altbeacon.beacon.BeaconConsumer;
import org.altbeacon.beacon.BeaconManager;
import org.altbeacon.beacon.RangeNotifier;
import org.altbeacon.beacon.Region;

import java.util.Collection;


/**
 * Created by vitas on 8/11/15.
 */
public abstract class ScanFragment extends BeaconFragment implements BeaconConsumer, RangeNotifier {

    final static String STATE_SCANNING = "STATE_SCANNING";

    protected Region mRegion;
    protected boolean isReadyForScan;
    protected boolean isScanning;
    protected BeaconManager mBeaconManager;
    /** A scan was asked for, or cut short, while the beacon service was not connected. */
    protected boolean needContinueScan;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mBeaconManager = BeaconLocatorApp.from(getActivity()).getComponent().beaconManager();
        mRegion = new Region(PreferencesUtil.getDefaultRegionName(getApplicationContext()), null, null, null);

        if (savedInstanceState != null) {
            needContinueScan = savedInstanceState.getBoolean(STATE_SCANNING);
        }

    }

    @Override
    public void onStart() {
        super.onStart();
        if (getActivity() != null) {
            BeaconLocatorApp.from(getActivity()).registerUiConsumer(this);
            mBeaconManager.addRangeNotifier(this);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        boolean rotatedWhileScanning = isScanning && requireActivity().isChangingConfigurations();
        stopScan();
        needContinueScan = rotatedWhileScanning;
        mBeaconManager.removeRangeNotifier(this);
        if (getActivity() != null) {
            BeaconLocatorApp.from(getActivity()).unregisterUiConsumer(this);
        }
    }

    public boolean isScanning() {
        return isScanning;
    }

    /** The scan button was pressed. */
    public void scanStartStopAction() {
        if (isScanning) {
            stopScan();
        } else {
            clearResults();
            startScan();
        }
    }

    public void startScan() {
        if (!isCanScan() || !mBeaconManager.isBound(this)) {
            needContinueScan = true;
            return;
        }
        try {
            mBeaconManager.startRangingBeaconsInRegion(mRegion);
            isScanning = true;
        } catch (RemoteException e) {
            Log.d(Constants.TAG, "Start scan beacon problem", e);
        }
        onScanStateChanged();
    }

    public void stopScan() {
        needContinueScan = false;
        try {
            if (mBeaconManager.isBound(this)) {
                mBeaconManager.stopRangingBeaconsInRegion(mRegion);
            }
            isScanning = false;
        } catch (RemoteException e) {
            Log.d(Constants.TAG, "Stop scan beacon problem", e);
        }
        onScanStateChanged();
    }

    /** Called whenever scanning has started or stopped, whatever the reason. */
    protected void onScanStateChanged() {
        if (getActivity() instanceof MainNavigationActivity) {
            ((MainNavigationActivity) getActivity()).updateScanButton();
        }
    }

    protected abstract void clearResults();

    public abstract void updateBeaconList(final Collection<Beacon> beacons);

    public abstract void updateBeaconList(final Collection<Beacon> beacons, final Region region);

    protected boolean isCanScan() {
        return isReadyForScan;
    }

    @Override
    public void onBeaconServiceConnect() {
        boolean resume = needContinueScan || isScanning;
        isReadyForScan = true;
        isScanning = false;
        needContinueScan = false;

        if (resume) {
            startScan();
        } else {
            onScanStateChanged();
        }
    }

    @Override
    public void didRangeBeaconsInRegion(final Collection<Beacon> beacons, final Region region) {
        if (beacons != null) {
            if (beacons.size() > 0 && region != null && region.equals(mRegion)) {
                updateBeaconList(beacons);
            } else {
                updateBeaconList(beacons, region);
            }
        }
    }

    @Override
    public Context getApplicationContext() {
        return getActivity().getApplication();
    }

    @Override
    public void unbindService(ServiceConnection serviceConnection) {
        Log.d(Constants.TAG, "scan fragment unbound from beacon service");
        if (mBeaconManager.isBound(this)) {
            getActivity().unbindService(serviceConnection);
        }
        isReadyForScan = false;
        if (isScanning) {
            // The app reconnects the service when its background scanning changes.
            isScanning = false;
            needContinueScan = true;
            onScanStateChanged();
        }
    }

    @Override
    public boolean bindService(Intent intent, ServiceConnection serviceConnection, int i) {
        Log.d(Constants.TAG, "scan fragment bound to beacon service");
        return getActivity().bindService(intent, serviceConnection, i);
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_SCANNING, isScanning || needContinueScan);
    }
}