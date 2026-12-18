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

package com.samebits.beacon.locator.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.databinding.DataBindingUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.databinding.ItemTrackedBeaconBinding;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.ui.fragment.TrackedBeaconsFragment;
import com.samebits.beacon.locator.viewModel.TrackedBeaconViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by vitas on 09/12/2015.
 */
public class TrackedBeaconAdapter extends BeaconAdapter<TrackedBeaconAdapter.BindingHolder> {

    public TrackedBeaconAdapter(TrackedBeaconsFragment fragment, OnBeaconMenuListener menuListener) {
        super(fragment, menuListener);
    }

    @Override
    public BindingHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemTrackedBeaconBinding beaconBinding = DataBindingUtil.inflate(
                LayoutInflater.from(parent.getContext()),
                R.layout.item_tracked_beacon,
                parent,
                false);
        return new BindingHolder(beaconBinding, new ActionBeaconAdapter((TrackedBeaconsFragment) mFragment));
    }

    @Override
    public void onBindViewHolder(BindingHolder holder, int position) {
        ItemTrackedBeaconBinding beaconBinding = holder.binding;
        TrackedBeacon beacon = (TrackedBeacon) getItem(position);

        holder.actions.setItems(beacon.getActions());
        beaconBinding.beaconMenu.setOnClickListener(v -> openMenu(beacon, v));
        openMenuOnLongPress(beaconBinding.cardView, beacon, beaconBinding.beaconMenu);
        beaconBinding.setViewModel(new TrackedBeaconViewModel(mFragment, beacon));
        beaconBinding.executePendingBindings();
    }

    /** Shows exactly these beacons, in this order. */
    public void setBeacons(List<TrackedBeacon> beacons) {
        mBeacons.clear();
        for (TrackedBeacon beacon : beacons) {
            mBeacons.put(beacon.getId(), beacon);
        }
        notifyDataSetChanged();
    }

    /** The beacon's place in the list, -1 if it is not there. */
    public int getPosition(String beaconId) {
        return new ArrayList<>(mBeacons.keySet()).indexOf(beaconId);
    }

    public static class BindingHolder extends RecyclerView.ViewHolder {
        private final ItemTrackedBeaconBinding binding;
        private final ActionBeaconAdapter actions;

        public BindingHolder(ItemTrackedBeaconBinding binding, ActionBeaconAdapter actions) {
            super(binding.cardView);
            this.binding = binding;
            this.actions = actions;
            binding.recyclerActions.setAdapter(actions);
        }
    }

}
