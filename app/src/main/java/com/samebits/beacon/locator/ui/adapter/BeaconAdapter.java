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

import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import com.samebits.beacon.locator.model.IManagedBeacon;
import com.samebits.beacon.locator.ui.fragment.BeaconFragment;
import com.samebits.beacon.locator.util.BeaconUtil;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Created by vitas on 09/12/2015.
 */

public abstract class BeaconAdapter<VH extends RecyclerView.ViewHolder> extends RecyclerView.Adapter<VH> {

    protected Map<String, IManagedBeacon> mBeacons = new LinkedHashMap<>();
    protected final BeaconFragment mFragment;
    private final OnBeaconMenuListener mMenuListener;
    private final Map<String, Long> mItemIds = new HashMap<>();

    /**
     * Each beacon keeps its own item id and so its card view. Without that, every update would
     * replace all cards and cancel the tap or long press that is going on.
     */
    protected BeaconAdapter(BeaconFragment fragment, OnBeaconMenuListener menuListener) {
        mFragment = fragment;
        mMenuListener = menuListener;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        String beaconId = getItem(position).getId();
        Long itemId = mItemIds.get(beaconId);
        if (itemId == null) {
            itemId = (long) mItemIds.size();
            mItemIds.put(beaconId, itemId);
        }
        return itemId;
    }

    public void sort(final int sortMode) {
        this.mBeacons = BeaconUtil.sortBecons(mBeacons, sortMode);
    }

    @Override
    public int getItemCount() {
        return mBeacons.size();
    }

    public IManagedBeacon getItem(int position) {
        int i = 0;
        for (IManagedBeacon beacon : mBeacons.values()) {
            if (i == position) {
                return beacon;
            }
            i += 1;
        }
        return null;
    }

    public void removeAll() {
        this.mBeacons.clear();
        notifyDataSetChanged();
    }

    /** Opens the beacon's menu on a long press, which must not count as a tap as well. */
    protected void openMenuOnLongPress(View card, IManagedBeacon beacon, View anchor) {
        card.setOnLongClickListener(v -> {
            openMenu(beacon, anchor);
            return true;
        });
    }

    protected void openMenu(IManagedBeacon beacon, View anchor) {
        mMenuListener.onBeaconMenu(beacon, anchor);
    }

    public interface OnBeaconMenuListener {
        void onBeaconMenu(IManagedBeacon beacon, View anchor);
    }
}
