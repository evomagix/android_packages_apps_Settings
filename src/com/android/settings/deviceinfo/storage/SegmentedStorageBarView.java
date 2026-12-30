/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.storage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Modern iOS / HyperOS-inspired rounded multi-segment storage usage bar.
 */
public class SegmentedStorageBarView extends View {

    public static final class Segment {
        public final float fraction;
        public final int color;

        public Segment(float fraction, int color) {
            this.fraction = Math.max(0f, Math.min(1f, fraction));
            this.color = color;
        }
    }

    private final Paint mTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mSegPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mTrackRect = new RectF();
    private final RectF mSegRect = new RectF();
    private final Path mClipPath = new Path();
    private final List<Segment> mSegments = new ArrayList<>();
    private final float mDensity;
    private int mTrackColor = 0x22808080;

    public SegmentedStorageBarView(Context context) {
        this(context, null);
    }

    public SegmentedStorageBarView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SegmentedStorageBarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mDensity = context.getResources().getDisplayMetrics().density;
        mTrackPaint.setStyle(Paint.Style.FILL);
        mSegPaint.setStyle(Paint.Style.FILL);
    }

    public void setTrackColor(int color) {
        mTrackColor = color;
        mTrackPaint.setColor(color);
        invalidate();
    }

    public void setSegments(@NonNull List<Segment> segments) {
        mSegments.clear();
        for (Segment s : segments) {
            if (s.fraction > 0.002f) {
                mSegments.add(s);
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        final float w = getWidth();
        final float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        final float radius = h * 0.5f;
        mTrackRect.set(0f, 0f, w, h);
        mTrackPaint.setColor(mTrackColor);
        canvas.drawRoundRect(mTrackRect, radius, radius, mTrackPaint);

        if (mSegments.isEmpty()) return;

        mClipPath.reset();
        mClipPath.addRoundRect(mTrackRect, radius, radius, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(mClipPath);

        final float gap = 2.5f * mDensity;
        final float minSegW = 6f * mDensity;
        final float segRadius = 4f * mDensity;
        float x = 0f;
        final int count = mSegments.size();
        for (int i = 0; i < count && x < w; i++) {
            final Segment seg = mSegments.get(i);
            float segW = Math.max(minSegW, w * seg.fraction);
            if (x + segW > w) {
                segW = w - x;
            }
            final float drawW = (i < count - 1) ? Math.max(2f * mDensity, segW - gap) : segW;
            mSegRect.set(x, 0f, x + drawW, h);
            mSegPaint.setColor(seg.color);
            canvas.drawRoundRect(mSegRect, segRadius, segRadius, mSegPaint);
            x += segW;
        }
        canvas.restoreToCount(save);
    }
}
