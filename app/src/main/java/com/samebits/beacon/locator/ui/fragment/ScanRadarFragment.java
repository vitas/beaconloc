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
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.DetectedBeacon;
import com.samebits.beacon.locator.ui.view.RadarPlot;
import com.samebits.beacon.locator.ui.view.RadarScanView;

import org.altbeacon.beacon.Beacon;
import org.altbeacon.beacon.Region;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;


public class ScanRadarFragment extends ScanFragment {

    private final RadarPlot mPlot = new RadarPlot();
    private RadarScanView mRadar;
    private TextView mHint;

    public static ScanRadarFragment newInstance() {
        return new ScanRadarFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRetainInstance(true);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View fragmentView = inflater.inflate(R.layout.fragment_scan_radar, container, false);
        mRadar = fragmentView.findViewById(R.id.radar);
        mHint = fragmentView.findViewById(R.id.radar_hint);
        updateViews();

        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mBeaconManager.isBound(this)) mBeaconManager.setBackgroundMode(false);
    }

    @Override
    protected void clearResults() {
        mPlot.clear();
    }

    @Override
    protected void onScanStateChanged() {
        super.onScanStateChanged();
        updateViews();
    }

    private void updateViews() {
        List<RadarPlot.Blip> blips = mPlot.getBlips();
        mRadar.show(blips);
        mRadar.setScanning(isScanning);

        if (!blips.isEmpty()) {
            mHint.setText(R.string.radar_hint);
        } else if (isScanning) {
            mHint.setText(R.string.empty_scan_searching_title);
        } else {
            mHint.setText(R.string.radar_idle);
        }
    }

    @Override
    public void updateBeaconList(final Collection<Beacon> beacons) {
        long now = System.currentTimeMillis();
        List<DetectedBeacon> heard = new ArrayList<>();
        for (Beacon beacon : beacons) {
            DetectedBeacon detected = new DetectedBeacon(beacon);
            detected.setTimeLastSeen(now);
            heard.add(detected);
        }
        updatePlot(heard, now);
    }

    @Override
    public void updateBeaconList(final Collection<Beacon> beacons, final Region region) {
        // Nothing was heard. Beacons that stay quiet fade.
        updatePlot(Collections.emptyList(), System.currentTimeMillis());
    }

    private void updatePlot(final Collection<DetectedBeacon> heard, final long now) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (getActivity() != null) {
                    mPlot.update(heard, now);
                    updateViews();
                }
            });
        }
    }
}
