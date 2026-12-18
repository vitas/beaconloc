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
import com.samebits.beacon.locator.databinding.ItemActionBeaconBinding;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.ui.fragment.TrackedBeaconsFragment;
import com.samebits.beacon.locator.viewModel.ActionBeaconViewModel;

import java.util.Collections;
import java.util.List;

/**
 * Created by vitas on 19/10/15.
 */
public class ActionBeaconAdapter extends RecyclerView.Adapter<ActionBeaconAdapter.BindingHolder> {
    private List<ActionBeacon> mItemsList = Collections.emptyList();
    private final TrackedBeaconsFragment mFragment;

    public ActionBeaconAdapter(TrackedBeaconsFragment fragment) {
        mFragment = fragment;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return mItemsList.get(position).getId();
    }

    @Override
    public BindingHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemActionBeaconBinding beaconBinding = DataBindingUtil.inflate(
                LayoutInflater.from(parent.getContext()),
                R.layout.item_action_beacon,
                parent,
                false);
        return new BindingHolder(beaconBinding);
    }

    @Override
    public void onBindViewHolder(BindingHolder holder, int position) {
        ItemActionBeaconBinding itemBinding = holder.binding;
        itemBinding.setViewModel(new ActionBeaconViewModel(mFragment, mItemsList.get(position)));
        itemBinding.executePendingBindings();
    }

    @Override
    public int getItemCount() {
        return mItemsList.size();
    }

    public void setItems(List<ActionBeacon> itemsList) {
        this.mItemsList = itemsList;
        notifyDataSetChanged();
    }

    public static class BindingHolder extends RecyclerView.ViewHolder {
        private final ItemActionBeaconBinding binding;

        public BindingHolder(ItemActionBeaconBinding binding) {
            super(binding.contentView);
            this.binding = binding;
        }
    }

}
