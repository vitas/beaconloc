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

package com.samebits.beacon.locator.ui.view;

import android.graphics.RectF;

import java.util.ArrayList;
import java.util.List;

/** Finds room for the labels on the radar, each next to its dot and clear of everything else. */
class RadarLabels {

    /** Where a label can go, seen from its dot, in order of preference. */
    private static final int[][] SIDES = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

    private final RectF mBounds;
    private final float mGap;
    private final List<RectF> mTaken = new ArrayList<>();

    static class Label {
        final RectF area = new RectF();
        /** Kept as long as there is room, so that the label does not jump around. */
        private int[] mSide = SIDES[0];
    }

    /** @param gap how far labels are from the middle of their dots */
    RadarLabels(RectF bounds, float gap) {
        mBounds = bounds;
        mGap = gap;
    }

    /** Frees all room, for the next frame. */
    void clear() {
        mTaken.clear();
    }

    /** Keeps labels away from this area. */
    void block(RectF area) {
        mTaken.add(area);
    }

    /** Puts a label next to the dot at x, y. Returns false when there is no room for it. */
    boolean place(Label label, float x, float y, float width, float height) {
        if (fits(label, label.mSide, x, y, width, height)) {
            return true;
        }
        for (int[] side : SIDES) {
            if (fits(label, side, x, y, width, height)) {
                label.mSide = side;
                return true;
            }
        }
        return false;
    }

    private boolean fits(Label label, int[] side, float x, float y, float width, float height) {
        float left = x - width / 2 + side[0] * (mGap + width / 2);
        float top = y - height / 2 + side[1] * (mGap + height / 2);
        left = Math.max(mBounds.left, Math.min(left, mBounds.right - width));
        top = Math.max(mBounds.top, Math.min(top, mBounds.bottom - height));
        label.area.set(left, top, left + width, top + height);

        for (RectF taken : mTaken) {
            if (RectF.intersects(label.area, taken)) {
                return false;
            }
        }
        mTaken.add(label.area);
        return true;
    }
}
