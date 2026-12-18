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

import android.os.Bundle;
import android.os.CountDownTimer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.IManagedBeacon;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.ui.adapter.DetectedBeaconAdapter;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.PreferencesUtil;

import org.altbeacon.beacon.Beacon;

import java.util.Collection;


/**
 * Created by vitas on 9/11/15.
 */
public class DetectedBeaconsFragment extends ScanFragment {

    //40 sec timeout for scanning
    static final int SCAN_TIMEOUT = 40000;
    protected CountDownTimer mTimer;
    RecyclerView mListBeacons;
    View mProgressBar;
    View mHint;
    EmptyView mEmptyView;
    private DetectedBeaconAdapter mBeaconsAdapter;
    private boolean mNothingFound;

    public static DetectedBeaconsFragment newInstance() {
        DetectedBeaconsFragment beaconsFragment = new DetectedBeaconsFragment();
        return beaconsFragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mBeaconsAdapter = new DetectedBeaconAdapter(this, this::openMenu);
        setRetainInstance(true);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View fragmentView = inflater.inflate(R.layout.fragment_scan_beacons, container, false);
        mListBeacons = fragmentView.findViewById(R.id.recycler_detected_beacons);
        mProgressBar = fragmentView.findViewById(R.id.progress_indicator);
        mHint = fragmentView.findViewById(R.id.scan_hint);
        mEmptyView = new EmptyView(fragmentView.findViewById(R.id.empty_view));

        mListBeacons.setLayoutManager(new LinearLayoutManager(getActivity()));
        mListBeacons.setAdapter(mBeaconsAdapter);

        setupTimer();
        updateViews();

        return fragmentView;
    }

    @Override
    public void onDestroyView() {
        mTimer.cancel();
        super.onDestroyView();
    }

    private void setupTimer() {
        mTimer = new CountDownTimer(SCAN_TIMEOUT, PreferencesUtil.getManualScanTimeout(getApplicationContext())) {
            public void onFinish() {
                mNothingFound = true;
                stopScan();
            }

            public void onTick(long tick) {
            }
        };
    }

    @Override
    protected void clearResults() {
        mNothingFound = false;
        mBeaconsAdapter.removeAll();
    }

    @Override
    protected void onScanStateChanged() {
        super.onScanStateChanged();
        if (isScanning && mBeaconsAdapter.getItemCount() == 0) {
            mTimer.start();
        } else {
            mTimer.cancel();
        }
        updateViews();
    }

    private void updateViews() {
        boolean hasResults = mBeaconsAdapter.getItemCount() > 0;
        mProgressBar.setVisibility(isScanning ? View.VISIBLE : View.GONE);
        mHint.setVisibility(hasResults ? View.VISIBLE : View.GONE);

        if (hasResults) {
            mEmptyView.hide();
        } else if (isScanning) {
            mEmptyView.show(R.string.empty_scan_searching_title, R.string.empty_scan_searching_text);
        } else if (mNothingFound) {
            mEmptyView.show(R.string.empty_scan_nothing_title, R.string.empty_scan_nothing_text);
        } else {
            mEmptyView.show(R.string.empty_scan_idle_title, R.string.empty_scan_idle_text);
        }
    }

    @Override
    public void updateBeaconList(final Collection<Beacon> beacons, final org.altbeacon.beacon.Region region) {
        if (getActivity() != null) {
            //update list, even nothing, we want update last seen time on detected beacons
            getActivity().runOnUiThread(new Runnable() {
                public void run() {
                    if(getActivity() == null)
                        return;

                    mBeaconsAdapter.notifyDataSetChanged();
                    Log.d(Constants.TAG, "called on region " + region.toString());
                }
            });
        }
    }

    @Override
    public void updateBeaconList(final Collection<Beacon> beacons) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(new Runnable() {
                public void run() {
                    if(getActivity() == null)
                        return;

                    mBeaconsAdapter.insertBeacons(beacons);
                    mBeaconsAdapter.sort(PreferencesUtil.getScanBeaconSort(getApplicationContext()));
                    mTimer.cancel();
                    updateViews();
                }
            });
        }
    }

    private void openMenu(IManagedBeacon beacon, View anchor) {
        showMenu(R.menu.menu_detected_list, anchor, item -> {
            if (item.getItemId() == R.id.action_manage_add) {
                selectBeacon(new TrackedBeacon(beacon));
                return true;
            }
            return false;
        });
    }

}
