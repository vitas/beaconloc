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

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.AttrRes;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.color.MaterialColors;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.util.BeaconUtil;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shows how far away beacons are. The phone is in the centre, and each ring is the end of a
 * proximity zone. While scanning, a pulse runs outwards and beacons light up as it passes them.
 */
public class RadarScanView extends View {

    private static final int PULSE_DURATION = 2800;
    private static final int FADED_ALPHA = 110;

    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mNamePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mDistancePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    private final int mPageColor;
    private final int mBrightColor;
    private final int mRingColor;
    private final int mPulseColor;
    private final int mBeaconColor;
    private final int mTextColor;
    private final int mSecondaryTextColor;

    /** What each ring is labelled with. */
    private final String[] mRingDistances = new String[RadarPlot.RINGS.length];

    private final ValueAnimator mPulse = ValueAnimator.ofFloat(0, 1);
    /** The farthest beacon comes first. */
    private List<Dot> mDots = new ArrayList<>();
    private final RectF mArc = new RectF();

    private float mCenterX;
    private float mCenterY;
    private float mRadius;
    private RadarLabels mLabels;

    /** A beacon the way it is drawn. */
    private static class Dot {
        RadarPlot.Blip blip;
        String name;
        String distance;
        /** Follows the beacon's distance smoothly, from 0 to 1 for the edge. */
        float scale = -1;
        float x;
        float y;
        boolean labelled;
        final RadarLabels.Label label = new RadarLabels.Label();
    }

    public RadarScanView(Context context, AttributeSet attrs) {
        super(context, attrs);

        mPageColor = color(com.google.android.material.R.attr.colorSurfaceContainer);
        mBrightColor = color(com.google.android.material.R.attr.colorSurfaceBright);
        mRingColor = color(com.google.android.material.R.attr.colorOutlineVariant);
        mPulseColor = color(com.google.android.material.R.attr.colorPrimaryContainer);
        mBeaconColor = color(androidx.appcompat.R.attr.colorPrimary);
        mTextColor = color(com.google.android.material.R.attr.colorOnSurface);
        mSecondaryTextColor = color(com.google.android.material.R.attr.colorOnSurfaceVariant);

        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeCap(Paint.Cap.ROUND);
        mNamePaint.setTextSize(size(TypedValue.COMPLEX_UNIT_SP, 14));
        mNamePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mNamePaint.setTextAlign(Paint.Align.CENTER);
        mDistancePaint.setTextSize(size(TypedValue.COMPLEX_UNIT_SP, 12));
        mDistancePaint.setFontFeatureSettings("tnum");
        mDistancePaint.setTextAlign(Paint.Align.CENTER);

        NumberFormat format = NumberFormat.getInstance();
        for (int i = 0; i < mRingDistances.length; i++) {
            mRingDistances[i] = getResources().getString(R.string.mv_value_metres,
                    format.format(RadarPlot.RINGS[i]));
        }

        mPulse.setDuration(PULSE_DURATION);
        mPulse.setRepeatCount(ValueAnimator.INFINITE);
        mPulse.setInterpolator(new DecelerateInterpolator(1.4f));
        mPulse.addUpdateListener(animation -> invalidate());
    }

    private int color(@AttrRes int attribute) {
        return MaterialColors.getColor(this, attribute);
    }

    private float dp(float value) {
        return size(TypedValue.COMPLEX_UNIT_DIP, value);
    }

    private float size(int unit, float value) {
        return TypedValue.applyDimension(unit, value, getResources().getDisplayMetrics());
    }

    public void setScanning(boolean scanning) {
        if (scanning && !mPulse.isStarted()) {
            mPulse.start();
        } else if (!scanning) {
            mPulse.cancel();
        }
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        mPulse.cancel();
        super.onDetachedFromWindow();
    }

    /** Shows these beacons, of which the farthest one comes first. */
    public void show(List<RadarPlot.Blip> blips) {
        Map<String, Dot> known = new HashMap<>();
        for (Dot dot : mDots) {
            known.put(dot.blip.id, dot);
        }
        List<Dot> dots = new ArrayList<>();
        List<String> descriptions = new ArrayList<>();

        for (RadarPlot.Blip blip : blips) {
            Dot dot = known.containsKey(blip.id) ? known.get(blip.id) : new Dot();
            String name = BeaconUtil.getDisplayName(blip.beacon);
            dot.blip = blip;
            dot.name = TextUtils.ellipsize(name, mNamePaint, mNamePaint.getTextSize() * 10,
                    TextUtils.TruncateAt.END).toString();
            dot.distance = getResources().getString(R.string.mv_value_metres,
                    BeaconUtil.getRoundedDistanceString(blip.beacon.getDistance()));
            dots.add(dot);
            descriptions.add(getResources().getString(
                    blip.faded ? R.string.radar_beacon_quiet : R.string.radar_beacon, name, dot.distance));
        }
        mDots = dots;
        Collections.reverse(descriptions);
        setContentDescription(TextUtils.join("\n", descriptions));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        int insideWidth = width - getPaddingLeft() - getPaddingRight();
        int insideHeight = height - getPaddingTop() - getPaddingBottom();
        mCenterX = getPaddingLeft() + insideWidth / 2f;
        mCenterY = getPaddingTop() + insideHeight / 2f;
        mRadius = Math.max(0, Math.min(insideWidth, insideHeight) / 2f - dp(1));
        mLabels = new RadarLabels(new RectF(dp(4), getPaddingTop(), width - dp(4), height - getPaddingBottom()),
                dp(9));
        if (mRadius > 0) {
            mPulsePaint.setShader(new RadialGradient(0, 0, mRadius,
                    new int[]{ColorUtils.setAlphaComponent(mPulseColor, 0), mPulseColor},
                    new float[]{0.55f, 1}, Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mRadius <= 0) {
            return;
        }
        boolean pulsing = mPulse.isRunning();
        float pulse = pulsing ? (float) mPulse.getAnimatedValue() : 0;

        drawZones(canvas);
        if (pulsing) {
            drawPulse(canvas, pulse);
        }
        mFill.setColor(mPulseColor);
        canvas.drawCircle(mCenterX, mCenterY, dp(8), mFill);

        mLabels.clear();
        mLabels.block(around(mCenterX, mCenterY, dp(10)));
        drawRingDistances(canvas, mLabels);
        placeDots(mLabels, pulsing);
        for (Dot dot : mDots) {
            drawDot(canvas, dot, pulse);
        }
        for (Dot dot : mDots) {
            if (dot.labelled) {
                drawLabel(canvas, dot);
            }
        }
    }

    /** The closer a zone is, the brighter. */
    private void drawZones(Canvas canvas) {
        int count = RadarPlot.RINGS.length;
        mLine.setColor(mRingColor);
        mLine.setStrokeWidth(dp(1));
        for (int i = count - 1; i >= 0; i--) {
            float radius = mRadius * RadarPlot.scale(RadarPlot.RINGS[i]);
            mFill.setColor(ColorUtils.blendARGB(mPageColor, mBrightColor, (count - i) / (float) count));
            canvas.drawCircle(mCenterX, mCenterY, radius, mFill);
            canvas.drawCircle(mCenterX, mCenterY, radius, mLine);
        }
    }

    private void drawPulse(Canvas canvas, float pulse) {
        mPulsePaint.setAlpha(Math.round(120 * (1 - pulse)));
        canvas.save();
        canvas.translate(mCenterX, mCenterY);
        canvas.scale(pulse, pulse);
        canvas.drawCircle(0, 0, mRadius, mPulsePaint);
        canvas.restore();
    }

    /** Writes the distance of each ring at its lowest point. */
    private void drawRingDistances(Canvas canvas, RadarLabels labels) {
        mDistancePaint.setColor(mSecondaryTextColor);
        for (int i = 0; i < mRingDistances.length; i++) {
            String text = mRingDistances[i];
            float bottom = mCenterY + mRadius * RadarPlot.scale(RadarPlot.RINGS[i]) - dp(3);
            float top = bottom - mDistancePaint.getFontSpacing();
            float halfWidth = mDistancePaint.measureText(text) / 2 + dp(4);

            canvas.drawText(text, mCenterX, bottom - mDistancePaint.descent(), mDistancePaint);
            labels.block(new RectF(mCenterX - halfWidth, top, mCenterX + halfWidth, bottom));
        }
    }

    private void placeDots(RadarLabels labels, boolean moving) {
        float closest = Math.min(1, dp(26) / mRadius);
        for (Dot dot : mDots) {
            float target = Math.max(closest, RadarPlot.scale(dot.blip.beacon.getDistance()));
            dot.scale = moving && dot.scale >= 0 ? dot.scale + (target - dot.scale) * 0.12f : target;
            double angle = Math.toRadians(dot.blip.angle);
            dot.x = mCenterX + (float) Math.cos(angle) * mRadius * dot.scale;
            dot.y = mCenterY + (float) Math.sin(angle) * mRadius * dot.scale;
            labels.block(around(dot.x, dot.y, dp(7)));
        }
        // The nearest beacon picks its place first. Far ones go without when it gets crowded.
        for (int i = mDots.size() - 1; i >= 0; i--) {
            Dot dot = mDots.get(i);
            float width = Math.max(mNamePaint.measureText(dot.name), mDistancePaint.measureText(dot.distance));
            float height = mNamePaint.getFontSpacing() + mDistancePaint.getFontSpacing();
            dot.labelled = labels.place(dot.label, dot.x, dot.y, width + dp(8), height);
        }
    }

    private static RectF around(float x, float y, float size) {
        return new RectF(x - size, y - size, x + size, y + size);
    }

    /** The arc says that the beacon is somewhere on this circle. */
    private void drawDot(Canvas canvas, Dot dot, float pulse) {
        boolean faded = dot.blip.faded;
        int color = faded ? ColorUtils.setAlphaComponent(mSecondaryTextColor, FADED_ALPHA) : mBeaconColor;

        mArc.set(around(mCenterX, mCenterY, mRadius * dot.scale));
        mLine.setStrokeWidth(dp(2));
        mLine.setColor(ColorUtils.setAlphaComponent(color, faded ? 60 : 90));
        canvas.drawArc(mArc, dot.blip.angle - 28, 56, false, mLine);

        float sincePulse = (pulse - dot.scale) / 0.2f;
        if (!faded && sincePulse > 0 && sincePulse < 1) {
            mFill.setColor(ColorUtils.setAlphaComponent(mPulseColor, Math.round(110 * (1 - sincePulse))));
            canvas.drawCircle(dot.x, dot.y, dp(7) + dp(12) * sincePulse, mFill);
        }
        mFill.setColor(color);
        canvas.drawCircle(dot.x, dot.y, dp(6), mFill);
    }

    private void drawLabel(Canvas canvas, Dot dot) {
        RectF area = dot.label.area;
        mFill.setColor(ColorUtils.setAlphaComponent(mBrightColor, 200));
        canvas.drawRoundRect(area, dp(4), dp(4), mFill);

        int alpha = dot.blip.faded ? FADED_ALPHA : 255;
        float nameBottom = area.top + mNamePaint.getFontSpacing();
        mNamePaint.setColor(ColorUtils.setAlphaComponent(mTextColor, alpha));
        canvas.drawText(dot.name, area.centerX(), nameBottom - mNamePaint.descent(), mNamePaint);
        mDistancePaint.setColor(ColorUtils.setAlphaComponent(mSecondaryTextColor, alpha));
        canvas.drawText(dot.distance, area.centerX(), area.bottom - mDistancePaint.descent(), mDistancePaint);
    }
}
