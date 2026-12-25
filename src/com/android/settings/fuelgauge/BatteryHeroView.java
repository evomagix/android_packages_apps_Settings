package com.android.settings.fuelgauge;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import com.mist.freeflow.ElixirPastelPalette;

/**
 * Tall vertical animated liquid battery graphic with rounded shell, top terminal cap,
 * subtle wave surface and floating bubbles inside — styled to match the Expressive Hero card.
 */
public class BatteryHeroView extends View {

    private final Paint mShellStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mShellFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mCapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLiquidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF mOuterRect = new RectF();
    private final RectF mInnerRect = new RectF();
    private final RectF mCapRect = new RectF();
    private final Path mInnerClipPath = new Path();
    private final Path mWavePath = new Path();

    private int mLevel = 100;
    private boolean mCharging = false;
    private float mPhase = 0f;
    @Nullable private ValueAnimator mAnimator;

    public BatteryHeroView(Context context) {
        this(context, null);
    }

    public BatteryHeroView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BatteryHeroView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mShellStrokePaint.setStyle(Paint.Style.STROKE);
        mShellFillPaint.setStyle(Paint.Style.FILL);
        mCapPaint.setStyle(Paint.Style.FILL);
        mLiquidPaint.setStyle(Paint.Style.FILL);
        mBubblePaint.setStyle(Paint.Style.FILL);
        applyPalette();
    }

    public void applyPalette() {
        ElixirPastelPalette p = ElixirPastelPalette.from(getContext());
        mShellStrokePaint.setColor(p.outline);
        mShellFillPaint.setColor(p.card);
        mCapPaint.setColor(ElixirPastelPalette.withAlpha(p.textSecondary, 0.72f));
        mLiquidPaint.setColor(p.accent);
        mBubblePaint.setColor(ElixirPastelPalette.withAlpha(p.onAccent, 0.28f));
        invalidate();
    }

    public void setBatteryState(int level, boolean charging) {
        mLevel = Math.max(0, Math.min(100, level));
        mCharging = charging;
        applyPalette();
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (ValueAnimator.areAnimatorsEnabled() && mAnimator == null) {
            mAnimator = ValueAnimator.ofFloat(0f, 1f);
            mAnimator.setDuration(4200L);
            mAnimator.setRepeatCount(ValueAnimator.INFINITE);
            mAnimator.setInterpolator(new LinearInterpolator());
            mAnimator.addUpdateListener(a -> {
                mPhase = (float) a.getAnimatedValue();
                invalidate();
            });
            mAnimator.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        float density = getResources().getDisplayMetrics().density;
        float capH = 7f * density;
        float capGap = 4f * density;
        float capW = w * 0.42f;
        float strokeW = 2f * density;
        float inset = 5f * density;

        // Top terminal cap
        mCapRect.set((w - capW) * 0.5f, 0f, (w + capW) * 0.5f, capH);
        canvas.drawRoundRect(mCapRect, capH * 0.5f, capH * 0.5f, mCapPaint);

        // Outer shell
        float bodyTop = capH + capGap;
        float outerRadius = Math.min(w * 0.26f, 26f * density);
        mOuterRect.set(strokeW, bodyTop + strokeW, w - strokeW, h - strokeW);
        mShellStrokePaint.setStrokeWidth(strokeW);
        canvas.drawRoundRect(mOuterRect, outerRadius, outerRadius, mShellFillPaint);
        canvas.drawRoundRect(mOuterRect, outerRadius, outerRadius, mShellStrokePaint);

        // Inner liquid clip rect
        mInnerRect.set(
                mOuterRect.left + inset,
                mOuterRect.top + inset,
                mOuterRect.right - inset,
                mOuterRect.bottom - inset);
        float innerRadius = Math.max(8f * density, outerRadius - inset);

        mInnerClipPath.reset();
        mInnerClipPath.addRoundRect(mInnerRect, innerRadius, innerRadius, Path.Direction.CW);

        int save = canvas.save();
        canvas.clipPath(mInnerClipPath);

        float frac = mLevel / 100f;
        float fillTop = mInnerRect.bottom - mInnerRect.height() * frac;

        if (mLevel >= 99) {
            canvas.drawRect(mInnerRect, mLiquidPaint);
        } else if (mLevel > 0) {
            mWavePath.reset();
            float amp = (mCharging ? 4.5f : 2.5f) * density;
            float angleOffset = (float) (mPhase * Math.PI * 2.0);
            mWavePath.moveTo(mInnerRect.left, mInnerRect.bottom);
            mWavePath.lineTo(mInnerRect.left, fillTop);
            int steps = 20;
            for (int i = 0; i <= steps; i++) {
                float ratio = (float) i / steps;
                float x = mInnerRect.left + ratio * mInnerRect.width();
                float y = fillTop + (float) Math.sin(ratio * Math.PI * 2.0 + angleOffset) * amp;
                mWavePath.lineTo(x, y);
            }
            mWavePath.lineTo(mInnerRect.right, mInnerRect.bottom);
            mWavePath.close();
            canvas.drawPath(mWavePath, mLiquidPaint);
        }

        // Subtle floating bubbles inside liquid
        if (mLevel >= 12) {
            float liquidH = mInnerRect.bottom - fillTop;
            float[][] bubbles = {
                    {0.46f, 0.25f, 3.2f},
                    {0.27f, 0.58f, 2.6f},
                    {0.72f, 0.86f, 2.9f}
            };
            for (int i = 0; i < bubbles.length; i++) {
                float bx = mInnerRect.left + mInnerRect.width() * bubbles[i][0];
                float baseY = bubbles[i][1];
                float travel = mCharging ? ((baseY - mPhase + 1f) % 1f) : baseY;
                float by = fillTop + liquidH * (0.14f + 0.78f * travel);
                float br = bubbles[i][2] * density;
                canvas.drawCircle(bx, by, br, mBubblePaint);
            }
        }

        canvas.restoreToCount(save);
    }
}
