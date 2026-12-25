package com.android.settings.deviceinfo.storage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.mist.freeflow.ElixirPastelPalette;

import java.util.ArrayList;
import java.util.List;

/**
 * Vertical multi-color rounded segmented stacked bar shown beside the Storage category list.
 */
public class StorageStackedBarView extends View {

    public static final class Segment {
        public final float weight;
        public final int color;

        public Segment(float weight, int color) {
            this.weight = Math.max(0f, weight);
            this.color = color;
        }
    }

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mRect = new RectF();
    private final List<Segment> mSegments = new ArrayList<>();

    public StorageStackedBarView(Context context) {
        this(context, null);
    }

    public StorageStackedBarView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public StorageStackedBarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mPaint.setStyle(Paint.Style.FILL);
    }

    public void setSegments(List<Segment> segments) {
        mSegments.clear();
        if (segments != null) {
            mSegments.addAll(segments);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        float density = getResources().getDisplayMetrics().density;
        float gap = 3.5f * density;
        float minSegH = 6f * density;
        float radius = w * 0.5f;

        if (mSegments.isEmpty()) {
            ElixirPastelPalette p = ElixirPastelPalette.from(getContext());
            mPaint.setColor(p.accentTrack);
            mRect.set(0f, 0f, w, h);
            canvas.drawRoundRect(mRect, radius, radius, mPaint);
            return;
        }

        List<Segment> visible = new ArrayList<>();
        float totalWeight = 0f;
        for (Segment s : mSegments) {
            if (s.weight > 0f) {
                visible.add(s);
                totalWeight += s.weight;
            }
        }
        if (visible.isEmpty() || totalWeight <= 0f) {
            ElixirPastelPalette p = ElixirPastelPalette.from(getContext());
            mPaint.setColor(p.accentTrack);
            mRect.set(0f, 0f, w, h);
            canvas.drawRoundRect(mRect, radius, radius, mPaint);
            return;
        }

        float totalGaps = gap * Math.max(0, visible.size() - 1);
        float availH = Math.max(1f, h - totalGaps);
        float[] heights = new float[visible.size()];
        float sumH = 0f;
        for (int i = 0; i < visible.size(); i++) {
            float raw = availH * (visible.get(i).weight / totalWeight);
            heights[i] = Math.max(minSegH, raw);
            sumH += heights[i];
        }
        float scale = sumH > availH ? (availH / sumH) : 1f;

        float top = 0f;
        for (int i = 0; i < visible.size(); i++) {
            float segH = heights[i] * scale;
            float segRadius = Math.min(radius, segH * 0.5f);
            mPaint.setColor(visible.get(i).color);
            mRect.set(0f, top, w, Math.min(h, top + segH));
            canvas.drawRoundRect(mRect, segRadius, segRadius, mPaint);
            top += segH + gap;
        }
    }
}
