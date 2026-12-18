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
import androidx.annotation.MenuRes;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

import com.samebits.beacon.locator.BuildConfig;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.TrackedBeacon;


/**
 * Created by vitas on 8/12/15.
 */
public class BeaconFragment extends Fragment {

    protected boolean isDebug() {
        return BuildConfig.DEBUG;
    }
    private OnTrackedBeaconSelectedListener mBeaconSelectedListener;

    public interface OnTrackedBeaconSelectedListener {
        void onBeaconSelected(TrackedBeacon beacon);
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);

        try {
            mBeaconSelectedListener = (OnTrackedBeaconSelectedListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString()
                    + " must implement OnTrackedBeaconSelectedListener");
        }
    }


    /** The message that fills the screen while its list is empty. */
    protected static class EmptyView {

        private final View view;
        private final TextView title;
        private final TextView text;

        EmptyView(View view) {
            this.view = view;
            title = view.findViewById(R.id.empty_title);
            text = view.findViewById(R.id.empty_text);
        }

        void show(@StringRes int titleId, @StringRes int textId) {
            title.setText(titleId);
            text.setText(textId);
            view.setVisibility(View.VISIBLE);
        }

        void hide() {
            view.setVisibility(View.GONE);
        }
    }

    /** Opens a popup menu at the anchor. */
    protected void showMenu(@MenuRes int menuId, View anchor, PopupMenu.OnMenuItemClickListener onItem) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor, Gravity.END);
        menu.inflate(menuId);
        menu.setOnMenuItemClickListener(onItem);
        menu.show();
    }

    public void selectBeacon(TrackedBeacon trackedBeacon) {
        if (mBeaconSelectedListener != null) {
            mBeaconSelectedListener.onBeaconSelected(trackedBeacon);
        }
    }

}