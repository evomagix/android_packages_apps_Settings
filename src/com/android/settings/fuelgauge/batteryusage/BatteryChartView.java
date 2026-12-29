/*
 * Copyright (C) 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.settings.fuelgauge.batteryusage;

import static com.android.settings.Utils.formatPercentage;
import static com.android.settings.fuelgauge.batteryusage.BatteryChartViewModel.AxisLabelPosition.BETWEEN_TRAPEZOIDS;
import static com.android.settings.fuelgauge.batteryusage.BatteryChartViewModel.SELECTED_INDEX_ALL;
import static com.android.settings.fuelgauge.batteryusage.BatteryChartViewModel.SELECTED_INDEX_INVALID;
import static com.android.settingslib.fuelgauge.BatteryStatus.BATTERY_LEVEL_UNKNOWN;

import static java.lang.Math.abs;
import static java.lang.Math.round;
import static java.util.Objects.requireNonNull;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.CornerPathEffect;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.ArraySet;
import android.util.AttributeSet;
import android.util.Log;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.core.graphics.ColorUtils;

import com.android.settings.R;
import com.android.settingslib.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** A widget component to draw chart graph. */
public class BatteryChartView extends AppCompatImageView implements View.OnClickListener {
    private static final String TAG = "BatteryChartView";

    private static final int DIVIDER_COLOR = Color.parseColor("#CDCCC5");
    private static final int HORIZONTAL_DIVIDER_COUNT = 5;

    /** A callback listener for selected group index is updated. */
    public interface OnSelectListener {
        /** The callback function for selected group index is updated. */
        void onSelect(int trapezoidIndex);
    }

    private final String[] mPercentages = getPercentages();
    private final Rect mIndent = new Rect();
    private final Rect[] mPercentageBounds = new Rect[] {new Rect(), new Rect(), new Rect()};
    private final List<Rect> mAxisLabelsBounds = new ArrayList<>();
    private final Set<Integer> mLabelDrawnIndexes = new ArraySet<>();
    private final int mLayoutDirection =
            getContext().getResources().getConfiguration().getLayoutDirection();

    private BatteryChartViewModel mViewModel;
    private int mHoveredIndex = SELECTED_INDEX_INVALID;
    private int mDividerWidth;
    private int mDividerHeight;
    private float mTrapezoidVOffset;
    private float mTrapezoidHOffset;
    private int mTrapezoidColor;
    private int mTrapezoidSolidColor;
    private int mTrapezoidHoverColor;
    private int mDefaultTextColor;
    private int mTextPadding;
    private int mTransomIconSize;
    private int mTransomTop;
    private int mTransomViewHeight;
    private int mTransomLineDefaultColor;
    private int mTransomLineSelectedColor;
    private float mTransomPadding;
    private Drawable mTransomIcon;
    private Paint mTransomLinePaint;
    private Paint mTransomSelectedSlotPaint;
    private Paint mDividerPaint;
    private Paint mTrapezoidPaint;
    private Paint mTextPaint;
    // Modern curve & pill rendering paints
    private Paint mGridLinePaint;
    private Paint mMinorGridLinePaint;
    private Paint mCurveStrokePaint;
    private Paint mCurveGlowPaint;
    private Paint mAreaFillPaint;
    private Paint mSlotHighlightPaint;
    private Paint mDotFillPaint;
    private Paint mDotHaloPaint;
    private Paint mBadgeBgPaint;
    private Paint mBadgeTextPaint;
    private int mChargingColor;
    private int mLowBatteryColor;
    private int mSurfaceBgColor;
    private int mGridColor;
    private boolean mIsDarkMode;
    private float mDensity;
    private AccessibilityNodeProvider mAccessibilityNodeProvider;
    private BatteryChartView.OnSelectListener mOnSelectListener;

    @VisibleForTesting TrapezoidSlot[] mTrapezoidSlots;
    // Records the location to calculate selected index.
    @VisibleForTesting float mTouchUpEventX = Float.MIN_VALUE;

    public BatteryChartView(Context context) {
        super(context, null);
    }

    public BatteryChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initializeColors(context);
        // Registers the click event listener.
        setOnClickListener(this);
        setClickable(false);
        requestLayout();
    }

    /** Sets the data model of this view. */
    public void setViewModel(BatteryChartViewModel viewModel) {
        if (viewModel == null) {
            mViewModel = null;
            invalidate();
            return;
        }

        Log.d(
                TAG,
                String.format(
                        "setViewModel(): size: %d, selectedIndex: %d, getHighlightSlotIndex: %d",
                        viewModel.size(),
                        viewModel.selectedIndex(),
                        viewModel.getHighlightSlotIndex()));
        mViewModel = viewModel;
        initializeAxisLabelsBounds();
        initializeTrapezoidSlots(viewModel.size() - 1);
        setClickable(hasAnyValidTrapezoid(viewModel));
        requestLayout();
    }

    /** Sets the callback to monitor the selected group index. */
    public void setOnSelectListener(BatteryChartView.OnSelectListener listener) {
        mOnSelectListener = listener;
    }

    /** Sets the companion {@link TextView} for percentage information. */
    public void setCompanionTextView(TextView textView) {
        if (textView != null) {
            // Pre-draws the view first to load style atttributions into paint.
            textView.draw(new Canvas());
            mTextPaint = textView.getPaint();
            mDefaultTextColor = mTextPaint.getColor();
        } else {
            mTextPaint = null;
        }
        requestLayout();
    }

    @Override
    public void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        // Measures text bounds and updates indent configuration.
        if (mTextPaint != null) {
            mTextPaint.setTextAlign(Paint.Align.LEFT);
            for (int index = 0; index < mPercentages.length; index++) {
                mTextPaint.getTextBounds(
                        mPercentages[index],
                        0,
                        mPercentages[index].length(),
                        mPercentageBounds[index]);
            }
            // Updates the indent configurations.
            mIndent.top = mPercentageBounds[0].height() + mTransomViewHeight;
            final int textWidth = mPercentageBounds[0].width() + mTextPadding;
            if (isRTL()) {
                mIndent.left = textWidth;
            } else {
                mIndent.right = textWidth;
            }

            if (mViewModel != null) {
                int maxTop = 0;
                for (int index = 0; index < mViewModel.size(); index++) {
                    final String text = mViewModel.getText(index);
                    mTextPaint.getTextBounds(text, 0, text.length(), mAxisLabelsBounds.get(index));
                    maxTop = Math.max(maxTop, -mAxisLabelsBounds.get(index).top);
                }
                mIndent.bottom = maxTop + round(mTextPadding * 2f);
            }
            Log.d(TAG, "setIndent:" + mPercentageBounds[0]);
        } else {
            mIndent.set(0, 0, 0, 0);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        // Before mLevels initialized, the count of trapezoids is unknown. Only draws the
        // horizontal percentages and dividers.
        drawHorizontalDividers(canvas);
        if (mViewModel == null) {
            return;
        }
        drawVerticalDividers(canvas);
        drawTrapezoids(canvas);
        drawTransomLine(canvas);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Caches the location to calculate selected trapezoid index.
        final int action = event.getAction();
        switch (action) {
            case MotionEvent.ACTION_UP:
                mTouchUpEventX = event.getX();
                break;
            case MotionEvent.ACTION_CANCEL:
                mTouchUpEventX = Float.MIN_VALUE; // reset
                break;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean onHoverEvent(MotionEvent event) {
        final int action = event.getAction();
        switch (action) {
            case MotionEvent.ACTION_HOVER_ENTER:
            case MotionEvent.ACTION_HOVER_MOVE:
                final int trapezoidIndex = getTrapezoidIndex(event.getX());
                if (mHoveredIndex != trapezoidIndex) {
                    mHoveredIndex = trapezoidIndex;
                    invalidate();
                    sendAccessibilityEventForHover(AccessibilityEvent.TYPE_VIEW_HOVER_ENTER);
                }
                // Ignore the super.onHoverEvent() because the hovered trapezoid has already been
                // sent here.
                return true;
            case MotionEvent.ACTION_HOVER_EXIT:
                if (mHoveredIndex != SELECTED_INDEX_INVALID) {
                    sendAccessibilityEventForHover(AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
                    mHoveredIndex = SELECTED_INDEX_INVALID; // reset
                    invalidate();
                }
                // Ignore the super.onHoverEvent() because the hovered trapezoid has already been
                // sent here.
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public void onHoverChanged(boolean hovered) {
        super.onHoverChanged(hovered);
        if (!hovered) {
            mHoveredIndex = SELECTED_INDEX_INVALID; // reset
            invalidate();
        }
    }

    @Override
    public void onClick(View view) {
        if (mTouchUpEventX == Float.MIN_VALUE) {
            Log.w(TAG, "invalid motion event for onClick() callback");
            return;
        }
        onTrapezoidClicked(view, getTrapezoidIndex(mTouchUpEventX));
    }

    @Override
    public AccessibilityNodeProvider getAccessibilityNodeProvider() {
        if (mViewModel == null) {
            return super.getAccessibilityNodeProvider();
        }
        if (mAccessibilityNodeProvider == null) {
            mAccessibilityNodeProvider = new BatteryChartAccessibilityNodeProvider();
        }
        return mAccessibilityNodeProvider;
    }

    private void onTrapezoidClicked(View view, int index) {
        // Ignores the click event if the level is zero.
        if (!isValidToDraw(mViewModel, index)) {
            return;
        }
        if (mOnSelectListener != null) {
            // Selects all if users click the same trapezoid item two times.
            mOnSelectListener.onSelect(
                    index == mViewModel.selectedIndex() ? SELECTED_INDEX_ALL : index);
        }
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
    }

    private boolean sendAccessibilityEvent(int virtualDescendantId, int eventType) {
        ViewParent parent = getParent();
        if (parent == null || !AccessibilityManager.getInstance(mContext).isEnabled()) {
            return false;
        }
        AccessibilityEvent accessibilityEvent = new AccessibilityEvent(eventType);
        accessibilityEvent.setSource(this, virtualDescendantId);
        accessibilityEvent.setEnabled(true);
        accessibilityEvent.setClassName(getAccessibilityClassName());
        accessibilityEvent.setPackageName(getContext().getPackageName());
        return parent.requestSendAccessibilityEvent(this, accessibilityEvent);
    }

    private void sendAccessibilityEventForHover(int eventType) {
        if (isTrapezoidIndexValid(mViewModel, mHoveredIndex)) {
            sendAccessibilityEvent(mHoveredIndex, eventType);
        }
    }

    private void initializeTrapezoidSlots(int count) {
        mTrapezoidSlots = new TrapezoidSlot[count];
        for (int index = 0; index < mTrapezoidSlots.length; index++) {
            mTrapezoidSlots[index] = new TrapezoidSlot();
        }
    }

    private void initializeColors(Context context) {
        setBackgroundColor(Color.TRANSPARENT);
        final Resources resources = getContext().getResources();
        mDensity = resources.getDisplayMetrics().density;
        mIsDarkMode =
                (resources.getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES;
        mTrapezoidSolidColor = Utils.getColorAccentDefaultColor(context);
        mTrapezoidColor = ColorUtils.setAlphaComponent(mTrapezoidSolidColor, mIsDarkMode ? 76 : 64);
        mTrapezoidHoverColor =
                context.getColor(com.android.internal.R.color.materialColorSecondaryContainer);
        mChargingColor = Color.parseColor(mIsDarkMode ? "#4ADE80" : "#16A34A");
        mLowBatteryColor = Color.parseColor(mIsDarkMode ? "#F87171" : "#DC2626");
        mSurfaceBgColor =
                Utils.getColorAttrDefaultColor(context, android.R.attr.colorBackground);
        final int onSurface =
                Utils.getColorAttrDefaultColor(context, android.R.attr.textColorSecondary);
        mGridColor = ColorUtils.setAlphaComponent(onSurface, mIsDarkMode ? 44 : 34);

        // Initializes the divider line paint.
        mDividerWidth = resources.getDimensionPixelSize(R.dimen.chartview_divider_width);
        mDividerHeight = resources.getDimensionPixelSize(R.dimen.chartview_divider_height);
        mDividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mDividerPaint.setColor(mGridColor);
        mDividerPaint.setStyle(Paint.Style.STROKE);
        mDividerPaint.setStrokeWidth(Math.max(1f, dp(1f)));
        mDividerPaint.setStrokeCap(Paint.Cap.ROUND);

        // Modern dashed horizontal guide lines.
        mGridLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mGridLinePaint.setColor(mGridColor);
        mGridLinePaint.setStyle(Paint.Style.STROKE);
        mGridLinePaint.setStrokeWidth(Math.max(1f, dp(1f)));
        mGridLinePaint.setPathEffect(new DashPathEffect(new float[] {dp(4f), dp(4f)}, 0f));

        mMinorGridLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mMinorGridLinePaint.setColor(ColorUtils.setAlphaComponent(onSurface, mIsDarkMode ? 22 : 16));
        mMinorGridLinePaint.setStyle(Paint.Style.STROKE);
        mMinorGridLinePaint.setStrokeWidth(Math.max(1f, dp(0.75f)));
        mMinorGridLinePaint.setPathEffect(new DashPathEffect(new float[] {dp(2f), dp(5f)}, 0f));

        // Initializes the bar/trapezoid paint (used for modern daily pill bars).
        mTrapezoidHOffset = resources.getDimension(R.dimen.chartview_trapezoid_margin_start);
        mTrapezoidVOffset = resources.getDimension(R.dimen.chartview_trapezoid_margin_bottom);
        mTrapezoidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mTrapezoidPaint.setColor(mTrapezoidSolidColor);
        mTrapezoidPaint.setStyle(Paint.Style.FILL);

        // Modern smooth spline curve & glow paints.
        mCurveStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mCurveStrokePaint.setStyle(Paint.Style.STROKE);
        mCurveStrokePaint.setStrokeWidth(dp(2.8f));
        mCurveStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        mCurveStrokePaint.setStrokeJoin(Paint.Join.ROUND);

        mCurveGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mCurveGlowPaint.setStyle(Paint.Style.STROKE);
        mCurveGlowPaint.setStrokeWidth(dp(7.5f));
        mCurveGlowPaint.setStrokeCap(Paint.Cap.ROUND);
        mCurveGlowPaint.setStrokeJoin(Paint.Join.ROUND);

        mAreaFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mAreaFillPaint.setStyle(Paint.Style.FILL);

        mSlotHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mSlotHighlightPaint.setStyle(Paint.Style.FILL);

        mDotFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mDotFillPaint.setStyle(Paint.Style.FILL);

        mDotHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mDotHaloPaint.setStyle(Paint.Style.FILL);

        mBadgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBadgeBgPaint.setStyle(Paint.Style.FILL);

        mBadgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBadgeTextPaint.setTextSize(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_SP, 11f, resources.getDisplayMetrics()));
        mBadgeTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        mBadgeTextPaint.setTextAlign(Paint.Align.CENTER);

        // Initializes for drawing text information.
        mTextPadding = resources.getDimensionPixelSize(R.dimen.chartview_text_padding);
        // Initializes the padding top for drawing text information.
        mTransomViewHeight =
                resources.getDimensionPixelSize(R.dimen.chartview_transom_layout_height);
    }

    private float dp(float value) {
        return value * (mDensity > 0f ? mDensity : 1f);
    }

    private void initializeTransomPaint() {
        if (mTransomLinePaint != null
                && mTransomSelectedSlotPaint != null
                && mTransomIcon != null) {
            return;
        }
        // Initializes the transom line paint.
        final Resources resources = getContext().getResources();
        final int transomLineWidth =
                resources.getDimensionPixelSize(R.dimen.chartview_transom_width);
        final int transomRadius = resources.getDimensionPixelSize(R.dimen.chartview_transom_radius);
        mTransomPadding = transomRadius * .5f;
        mTransomTop = resources.getDimensionPixelSize(R.dimen.chartview_transom_padding_top);
        mTransomLineDefaultColor = Utils.getDisabled(mContext, DIVIDER_COLOR);
        mTransomLineSelectedColor =
                resources.getColor(
                        com.android.settingslib.widget.preference.banner.R.color
                                .settingslib_banner_button_background_medium);
        final int slotHighlightColor = Utils.getDisabled(mContext, mTransomLineSelectedColor);
        mTransomIconSize = resources.getDimensionPixelSize(R.dimen.chartview_transom_icon_size);
        mTransomLinePaint = new Paint();
        mTransomLinePaint.setAntiAlias(true);
        mTransomLinePaint.setStyle(Paint.Style.STROKE);
        mTransomLinePaint.setStrokeWidth(transomLineWidth);
        mTransomLinePaint.setStrokeCap(Paint.Cap.ROUND);
        mTransomLinePaint.setPathEffect(new CornerPathEffect(transomRadius));
        mTransomSelectedSlotPaint = new Paint();
        mTransomSelectedSlotPaint.setAntiAlias(true);
        mTransomSelectedSlotPaint.setColor(slotHighlightColor);
        mTransomSelectedSlotPaint.setStyle(Paint.Style.FILL);
        // Get the companion icon beside transom line
        mTransomIcon = getResources().getDrawable(R.drawable.ic_battery_tips_warning_icon);
    }

    private void drawHorizontalDividers(Canvas canvas) {
        final int width = getWidth() - abs(mIndent.width());
        final int height = getHeight() - mIndent.top - mIndent.bottom;
        final float topOffsetY = mIndent.top + mDividerWidth * .5f;
        final float bottomOffsetY = mIndent.top + (height - mDividerHeight - mDividerWidth * .5f);
        final float availableSpace = bottomOffsetY - topOffsetY;

        final float dividerOffsetUnit = availableSpace / (float) (HORIZONTAL_DIVIDER_COUNT - 1);

        // Draws clean modern dashed horizontal guide lines (major at 100/50/0%, minor at 75/25%).
        for (int index = 0; index < HORIZONTAL_DIVIDER_COUNT; index++) {
            final float offsetY = topOffsetY + dividerOffsetUnit * index;
            final boolean isMajor = (index % 2 == 0);
            if (index == HORIZONTAL_DIVIDER_COUNT - 1) {
                // Solid crisp baseline at 0%
                mDividerPaint.setColor(mGridColor);
                canvas.drawLine(mIndent.left, offsetY, mIndent.left + width, offsetY, mDividerPaint);
            } else {
                canvas.drawLine(
                        mIndent.left,
                        offsetY,
                        mIndent.left + width,
                        offsetY,
                        isMajor ? mGridLinePaint : mMinorGridLinePaint);
            }

            // Draws percentage text only for 100% / 50% / 0%
            if (isMajor) {
                drawPercentage(canvas, /* index= */ (index + 1) / 2, offsetY);
            }
        }
    }

    private void drawPercentage(Canvas canvas, int index, float offsetY) {
        if (mTextPaint != null) {
            mTextPaint.setTextAlign(isRTL() ? Paint.Align.RIGHT : Paint.Align.LEFT);
            mTextPaint.setColor(ColorUtils.setAlphaComponent(mDefaultTextColor, 185));
            canvas.drawText(
                    mPercentages[index],
                    isRTL()
                            ? mIndent.left - mTextPadding
                            : getWidth() - mIndent.width() + mTextPadding,
                    offsetY + mPercentageBounds[index].height() * .5f,
                    mTextPaint);
        }
    }

    private void drawVerticalDividers(Canvas canvas) {
        final int width = getWidth() - abs(mIndent.width());
        final int dividerCount = mTrapezoidSlots.length + 1;
        final float dividerSpace = dividerCount * mDividerWidth;
        final float unitWidth = (width - dividerSpace) / (float) mTrapezoidSlots.length;
        final float bottomY = getHeight() - mIndent.bottom;
        final float startY = bottomY - mDividerHeight;
        final float trapezoidSlotOffset = mTrapezoidHOffset + mDividerWidth * .5f;
        // Draws the axis label slot information.
        if (mViewModel != null) {
            final float baselineY = getHeight() - mTextPadding;
            Rect[] axisLabelDisplayAreas;
            switch (mViewModel.axisLabelPosition()) {
                case CENTER_OF_TRAPEZOIDS:
                    axisLabelDisplayAreas =
                            getAxisLabelDisplayAreas(
                                    /* size= */ mViewModel.size() - 1,
                                    /* baselineX= */ mIndent.left + mDividerWidth + unitWidth * .5f,
                                    /* offsetX= */ mDividerWidth + unitWidth,
                                    baselineY,
                                    /* shiftFirstAndLast= */ false);
                    break;
                case BETWEEN_TRAPEZOIDS:
                default:
                    axisLabelDisplayAreas =
                            getAxisLabelDisplayAreas(
                                    /* size= */ mViewModel.size(),
                                    /* baselineX= */ mIndent.left + mDividerWidth * .5f,
                                    /* offsetX= */ mDividerWidth + unitWidth,
                                    baselineY,
                                    /* shiftFirstAndLast= */ true);
                    break;
            }
            drawAxisLabels(canvas, axisLabelDisplayAreas, baselineY);
        }
        // Draws subtle modern axis tick marks and updates slot bounds.
        float startX = mDividerWidth * .5f + mIndent.left;
        for (int index = 0; index < dividerCount; index++) {
            final boolean hasLabel =
                    mViewModel.axisLabelPosition() == BETWEEN_TRAPEZOIDS
                            && mLabelDrawnIndexes.contains(index);
            if (hasLabel) {
                mDividerPaint.setColor(ColorUtils.setAlphaComponent(mTrapezoidSolidColor, 180));
                canvas.drawLine(startX, startY + dp(1f), startX, bottomY + dp(1.5f), mDividerPaint);
            } else {
                mDividerPaint.setColor(mGridColor);
                canvas.drawLine(startX, startY + dp(1.5f), startX, bottomY, mDividerPaint);
            }
            final float nextX = startX + mDividerWidth + unitWidth;
            // Updates the trapezoid slots for drawing.
            if (index < mTrapezoidSlots.length) {
                final int trapezoidIndex = isRTL() ? mTrapezoidSlots.length - index - 1 : index;
                mTrapezoidSlots[trapezoidIndex].mLeft = round(startX + trapezoidSlotOffset);
                mTrapezoidSlots[trapezoidIndex].mRight = round(nextX - trapezoidSlotOffset);
            }
            startX = nextX;
        }
    }

    /** Gets all the axis label texts displaying area positions if they are shown. */
    private Rect[] getAxisLabelDisplayAreas(
            final int size,
            final float baselineX,
            final float offsetX,
            final float baselineY,
            final boolean shiftFirstAndLast) {
        final Rect[] result = new Rect[size];
        for (int index = 0; index < result.length; index++) {
            final float width = mAxisLabelsBounds.get(index).width();
            float middle = baselineX + index * offsetX;
            if (shiftFirstAndLast) {
                if (index == 0) {
                    middle += width * .5f;
                }
                if (index == size - 1) {
                    middle -= width * .5f;
                }
            }
            final float left = middle - width * .5f;
            final float right = left + width;
            final float top = baselineY + mAxisLabelsBounds.get(index).top;
            final float bottom = top + mAxisLabelsBounds.get(index).height();
            result[index] = new Rect(round(left), round(top), round(right), round(bottom));
        }
        return result;
    }

    private void drawAxisLabels(Canvas canvas, final Rect[] displayAreas, final float baselineY) {
        final int lastIndex = displayAreas.length - 1;
        mLabelDrawnIndexes.clear();
        // Suppose first and last labels are always able to draw.
        drawAxisLabelText(canvas, 0, displayAreas[0], baselineY);
        mLabelDrawnIndexes.add(0);
        drawAxisLabelText(canvas, lastIndex, displayAreas[lastIndex], baselineY);
        mLabelDrawnIndexes.add(lastIndex);
        drawAxisLabelsBetweenStartIndexAndEndIndex(canvas, displayAreas, 0, lastIndex, baselineY);
    }

    /**
     * Recursively draws axis labels between the start index and the end index. If the inner number
     * can be exactly divided into 2 parts, check and draw the middle index label and then
     * recursively draw the 2 parts. Otherwise, divide into 3 parts. Check and draw the middle two
     * labels and then recursively draw the 3 parts. If there are any overlaps, skip drawing and go
     * back to the uplevel of the recursion.
     */
    private void drawAxisLabelsBetweenStartIndexAndEndIndex(
            Canvas canvas,
            final Rect[] displayAreas,
            final int startIndex,
            final int endIndex,
            final float baselineY) {
        if (endIndex - startIndex <= 1) {
            return;
        }
        if ((endIndex - startIndex) % 2 == 0) {
            int middleIndex = (startIndex + endIndex) / 2;
            if (hasOverlap(displayAreas, startIndex, middleIndex)
                    || hasOverlap(displayAreas, middleIndex, endIndex)) {
                return;
            }
            drawAxisLabelText(canvas, middleIndex, displayAreas[middleIndex], baselineY);
            mLabelDrawnIndexes.add(middleIndex);
            drawAxisLabelsBetweenStartIndexAndEndIndex(
                    canvas, displayAreas, startIndex, middleIndex, baselineY);
            drawAxisLabelsBetweenStartIndexAndEndIndex(
                    canvas, displayAreas, middleIndex, endIndex, baselineY);
        } else {
            int middleIndex1 = startIndex + round((endIndex - startIndex) / 3f);
            int middleIndex2 = startIndex + round((endIndex - startIndex) * 2 / 3f);
            if (hasOverlap(displayAreas, startIndex, middleIndex1)
                    || hasOverlap(displayAreas, middleIndex1, middleIndex2)
                    || hasOverlap(displayAreas, middleIndex2, endIndex)) {
                return;
            }
            drawAxisLabelText(canvas, middleIndex1, displayAreas[middleIndex1], baselineY);
            mLabelDrawnIndexes.add(middleIndex1);
            drawAxisLabelText(canvas, middleIndex2, displayAreas[middleIndex2], baselineY);
            mLabelDrawnIndexes.add(middleIndex2);
            drawAxisLabelsBetweenStartIndexAndEndIndex(
                    canvas, displayAreas, startIndex, middleIndex1, baselineY);
            drawAxisLabelsBetweenStartIndexAndEndIndex(
                    canvas, displayAreas, middleIndex1, middleIndex2, baselineY);
            drawAxisLabelsBetweenStartIndexAndEndIndex(
                    canvas, displayAreas, middleIndex2, endIndex, baselineY);
        }
    }

    private boolean hasOverlap(
            final Rect[] displayAreas, final int leftIndex, final int rightIndex) {
        return displayAreas[leftIndex].right + mTextPadding * 2.3f > displayAreas[rightIndex].left;
    }

    private boolean isRTL() {
        return mLayoutDirection == View.LAYOUT_DIRECTION_RTL;
    }

    private void drawAxisLabelText(
            Canvas canvas, int index, final Rect displayArea, final float baselineY) {
        final int selected = mViewModel != null ? mViewModel.selectedIndex() : SELECTED_INDEX_ALL;
        final boolean isHighlighted =
                selected != SELECTED_INDEX_ALL
                        && (index == selected
                                || (mViewModel.axisLabelPosition() == BETWEEN_TRAPEZOIDS
                                        && index == selected + 1));
        mTextPaint.setColor(
                isHighlighted
                        ? mTrapezoidSolidColor
                        : ColorUtils.setAlphaComponent(mDefaultTextColor, 200));
        mTextPaint.setTextAlign(Paint.Align.CENTER);
        // Reverse the sort of axis labels for RTL
        if (isRTL()) {
            index =
                    mViewModel.axisLabelPosition() == BETWEEN_TRAPEZOIDS
                            ? mViewModel.size() - index - 1 // for hourly
                            : mViewModel.size() - index - 2; // for daily
        }
        canvas.drawText(mViewModel.getText(index), displayArea.centerX(), baselineY, mTextPaint);
        mLabelDrawnIndexes.add(index);
    }

    private void drawTrapezoids(Canvas canvas) {
        if (mViewModel == null || mTrapezoidSlots == null || mTrapezoidSlots.length == 0) {
            return;
        }
        final float chartBottom =
                getHeight() - mIndent.bottom - mDividerHeight - mDividerWidth - mTrapezoidVOffset;
        final float chartTop = mIndent.top + mDividerWidth * .5f + mTrapezoidVOffset;
        final float availableSpace = Math.max(1f, chartBottom - chartTop);
        final float unitHeight = availableSpace / 100f;

        if (mViewModel.axisLabelPosition() == BatteryChartViewModel.AxisLabelPosition.CENTER_OF_TRAPEZOIDS) {
            drawModernDailyBars(canvas, chartTop, chartBottom, unitHeight);
        } else {
            drawModernBatteryCurve(canvas, chartTop, chartBottom, unitHeight);
        }
    }

    /** Modern pill-rounded gradient bars for the discrete Daily selector chart. */
    private void drawModernDailyBars(
            Canvas canvas, float chartTop, float chartBottom, float unitHeight) {
        final int selected = mViewModel.selectedIndex();
        final float cornerRadius = dp(10f);
        final RectF barRect = new RectF();
        final Path clipPath = new Path();
        final float[] topRadii =
                new float[] {
                    cornerRadius, cornerRadius,
                    cornerRadius, cornerRadius,
                    dp(3f), dp(3f),
                    dp(3f), dp(3f)
                };

        for (int index = 0; index < mTrapezoidSlots.length; index++) {
            if (!isValidToDraw(mViewModel, index)) {
                continue;
            }
            final int levelStart = requireNonNull(mViewModel.getLevel(index));
            final int levelEnd = requireNonNull(mViewModel.getLevel(index + 1));
            final float avgLevel = Math.max(4f, (levelStart + levelEnd) * 0.5f);
            final float barTop = Math.max(chartTop, chartBottom - avgLevel * unitHeight);
            final float inset = Math.min(dp(4f), (mTrapezoidSlots[index].mRight - mTrapezoidSlots[index].mLeft) * 0.16f);
            final float left = mTrapezoidSlots[index].mLeft + inset;
            final float right = mTrapezoidSlots[index].mRight - inset;
            if (right <= left) {
                continue;
            }

            final boolean isSelected = selected == SELECTED_INDEX_ALL || selected == index;
            final boolean isHover = mHoveredIndex == index && isValidToDraw(mViewModel, mHoveredIndex);
            final int baseColor = isHover ? mTrapezoidHoverColor : mTrapezoidSolidColor;
            final int topAlpha = isSelected ? 245 : (mIsDarkMode ? 78 : 66);
            final int botAlpha = isSelected ? (mIsDarkMode ? 120 : 140) : (mIsDarkMode ? 28 : 24);

            mTrapezoidPaint.setShader(
                    new LinearGradient(
                            0f,
                            barTop,
                            0f,
                            chartBottom,
                            ColorUtils.setAlphaComponent(baseColor, topAlpha),
                            ColorUtils.setAlphaComponent(baseColor, botAlpha),
                            Shader.TileMode.CLAMP));

            barRect.set(left, barTop, right, chartBottom);
            clipPath.reset();
            clipPath.addRoundRect(barRect, topRadii, Path.Direction.CW);
            canvas.drawPath(clipPath, mTrapezoidPaint);

            if (selected == index) {
                mCurveStrokePaint.setColor(mTrapezoidSolidColor);
                mCurveStrokePaint.setStrokeWidth(dp(1.8f));
                canvas.drawPath(clipPath, mCurveStrokePaint);
                mCurveStrokePaint.setStrokeWidth(dp(2.8f));
            }
        }
        mTrapezoidPaint.setShader(null);
    }

    /** Modern smooth monotone cubic spline curve with gradient fill, charging tint, and callout pill. */
    private void drawModernBatteryCurve(
            Canvas canvas, float chartTop, float chartBottom, float unitHeight) {
        final int pointCount = mViewModel.size();
        if (pointCount < 2) {
            return;
        }
        final float[] xs = new float[pointCount];
        final float[] ys = new float[pointCount];
        final int[] levels = new int[pointCount];
        final boolean[] valid = new boolean[pointCount];

        for (int i = 0; i < pointCount; i++) {
            final int lvl = mViewModel.getLevel(i);
            levels[i] = lvl;
            valid[i] = (lvl != BATTERY_LEVEL_UNKNOWN);
            if (i == 0) {
                xs[i] = isRTL() ? mTrapezoidSlots[0].mRight : mTrapezoidSlots[0].mLeft;
            } else if (i == pointCount - 1) {
                xs[i] = isRTL()
                        ? mTrapezoidSlots[pointCount - 2].mLeft
                        : mTrapezoidSlots[pointCount - 2].mRight;
            } else {
                xs[i] = isRTL()
                        ? (mTrapezoidSlots[i - 1].mLeft + mTrapezoidSlots[i].mRight) * 0.5f
                        : (mTrapezoidSlots[i - 1].mRight + mTrapezoidSlots[i].mLeft) * 0.5f;
            }
            ys[i] = valid[i]
                    ? Math.max(chartTop, Math.min(chartBottom, chartBottom - lvl * unitHeight))
                    : chartBottom;
        }

        final int selected = mViewModel.selectedIndex();
        final boolean hasSelection =
                selected != SELECTED_INDEX_ALL && isValidToDraw(mViewModel, selected);

        // 1. Draw soft frosted highlight column for hovered or selected slot.
        final int activeSlot =
                hasSelection
                        ? selected
                        : (isValidToDraw(mViewModel, mHoveredIndex)
                                ? mHoveredIndex
                                : SELECTED_INDEX_INVALID);
        if (activeSlot != SELECTED_INDEX_INVALID) {
            final float slotLeft = mTrapezoidSlots[activeSlot].mLeft;
            final float slotRight = mTrapezoidSlots[activeSlot].mRight;
            final boolean isChargingSlot = levels[activeSlot + 1] > levels[activeSlot];
            final int accent = isChargingSlot ? mChargingColor : mTrapezoidSolidColor;
            mSlotHighlightPaint.setShader(
                    new LinearGradient(
                            0f,
                            chartTop,
                            0f,
                            chartBottom,
                            ColorUtils.setAlphaComponent(accent, mIsDarkMode ? 48 : 34),
                            ColorUtils.setAlphaComponent(accent, mIsDarkMode ? 10 : 8),
                            Shader.TileMode.CLAMP));
            canvas.drawRoundRect(
                    slotLeft,
                    chartTop,
                    slotRight,
                    chartBottom,
                    dp(10f),
                    dp(10f),
                    mSlotHighlightPaint);
            mSlotHighlightPaint.setShader(null);
        }

        // Compute monotone Hermite slopes for smooth non-overshooting cubic curves.
        final float[] tangents = new float[pointCount];
        for (int i = 0; i < pointCount; i++) {
            if (!valid[i]) continue;
            final boolean hasPrev = i > 0 && valid[i - 1];
            final boolean hasNext = i < pointCount - 1 && valid[i + 1];
            if (hasPrev && hasNext) {
                final float dx1 = xs[i] - xs[i - 1];
                final float dx2 = xs[i + 1] - xs[i];
                if (abs(dx1) < 0.001f || abs(dx2) < 0.001f) {
                    tangents[i] = 0f;
                } else {
                    final float m1 = (ys[i] - ys[i - 1]) / dx1;
                    final float m2 = (ys[i + 1] - ys[i]) / dx2;
                    tangents[i] = (m1 * m2 <= 0f) ? 0f : (m1 + m2) * 0.5f;
                }
            } else if (hasNext) {
                final float dx = xs[i + 1] - xs[i];
                tangents[i] = abs(dx) > 0.001f ? (ys[i + 1] - ys[i]) / dx : 0f;
            } else if (hasPrev) {
                final float dx = xs[i] - xs[i - 1];
                tangents[i] = abs(dx) > 0.001f ? (ys[i] - ys[i - 1]) / dx : 0f;
            }
        }

        final Path segmentPath = new Path();
        final Path areaPath = new Path();

        // 2. Draw vertical gradient area fill + smooth cubic curve per interval.
        int lastValidIndex = -1;
        for (int i = 0; i < pointCount - 1; i++) {
            if (!valid[i] || !valid[i + 1]) {
                continue;
            }
            lastValidIndex = i + 1;
            final float x0 = xs[i];
            final float y0 = ys[i];
            final float x1 = xs[i + 1];
            final float y1 = ys[i + 1];
            final float dx = (x1 - x0) / 3f;
            final float cy0 = Math.max(chartTop, Math.min(chartBottom, y0 + tangents[i] * dx));
            final float cy1 = Math.max(chartTop, Math.min(chartBottom, y1 - tangents[i + 1] * dx));

            final boolean isCharging = levels[i + 1] > levels[i];
            final boolean isLow = levels[i] <= 20 && levels[i + 1] <= 20 && !isCharging;
            final int segColor =
                    isCharging
                            ? mChargingColor
                            : (isLow ? mLowBatteryColor : mTrapezoidSolidColor);
            final boolean isEmphasized = !hasSelection || selected == i;

            segmentPath.reset();
            segmentPath.moveTo(x0, y0);
            segmentPath.cubicTo(x0 + dx, cy0, x1 - dx, cy1, x1, y1);

            areaPath.reset();
            areaPath.moveTo(x0, chartBottom);
            areaPath.lineTo(x0, y0);
            areaPath.cubicTo(x0 + dx, cy0, x1 - dx, cy1, x1, y1);
            areaPath.lineTo(x1, chartBottom);
            areaPath.close();

            final int areaTopAlpha = isEmphasized ? (mIsDarkMode ? 92 : 76) : (mIsDarkMode ? 26 : 20);
            final int areaBotAlpha = isEmphasized ? 6 : 2;
            mAreaFillPaint.setShader(
                    new LinearGradient(
                            0f,
                            Math.min(y0, y1),
                            0f,
                            chartBottom,
                            ColorUtils.setAlphaComponent(segColor, areaTopAlpha),
                            ColorUtils.setAlphaComponent(segColor, areaBotAlpha),
                            Shader.TileMode.CLAMP));
            canvas.drawPath(areaPath, mAreaFillPaint);

            if (isEmphasized) {
                mCurveGlowPaint.setColor(
                        ColorUtils.setAlphaComponent(segColor, mIsDarkMode ? 58 : 42));
                canvas.drawPath(segmentPath, mCurveGlowPaint);
            }

            mCurveStrokePaint.setColor(
                    ColorUtils.setAlphaComponent(segColor, isEmphasized ? 255 : 85));
            mCurveStrokePaint.setStrokeWidth(dp(isEmphasized ? 3.0f : 2.2f));
            canvas.drawPath(segmentPath, mCurveStrokePaint);
        }
        mAreaFillPaint.setShader(null);
        mCurveStrokePaint.setStrokeWidth(dp(2.8f));

        // 3. Draw glowing endpoint markers and floating percentage badge for the selected slot,
        // or a sleek live accent dot at the latest point when viewing all slots.
        if (hasSelection) {
            final boolean isCharging = levels[selected + 1] > levels[selected];
            final boolean isLow = levels[selected] <= 20 && levels[selected + 1] <= 20 && !isCharging;
            final int accent =
                    isCharging
                            ? mChargingColor
                            : (isLow ? mLowBatteryColor : mTrapezoidSolidColor);
            drawAccentNode(canvas, xs[selected], ys[selected], accent, dp(4.2f));
            drawAccentNode(canvas, xs[selected + 1], ys[selected + 1], accent, dp(4.2f));

            final String badgeText =
                    (isCharging ? "\u26A1 " : "")
                            + levels[selected]
                            + "% \u2192 "
                            + levels[selected + 1]
                            + "%";
            final float midX = (xs[selected] + xs[selected + 1]) * 0.5f;
            final float peakY = Math.min(ys[selected], ys[selected + 1]);
            drawLevelBadge(canvas, midX, peakY, badgeText, accent, chartTop);
        } else if (lastValidIndex >= 0) {
            final boolean isChargingEnd =
                    lastValidIndex > 0
                            && valid[lastValidIndex - 1]
                            && levels[lastValidIndex] > levels[lastValidIndex - 1];
            final boolean isLowEnd = levels[lastValidIndex] <= 20 && !isChargingEnd;
            final int accent =
                    isChargingEnd
                            ? mChargingColor
                            : (isLowEnd ? mLowBatteryColor : mTrapezoidSolidColor);
            drawAccentNode(canvas, xs[lastValidIndex], ys[lastValidIndex], accent, dp(4.8f));
        }
    }

    private void drawAccentNode(Canvas canvas, float cx, float cy, int color, float radius) {
        mDotHaloPaint.setColor(ColorUtils.setAlphaComponent(color, mIsDarkMode ? 72 : 56));
        canvas.drawCircle(cx, cy, radius * 2.1f, mDotHaloPaint);
        mDotFillPaint.setColor(color);
        canvas.drawCircle(cx, cy, radius, mDotFillPaint);
        mDotFillPaint.setColor(mSurfaceBgColor);
        canvas.drawCircle(cx, cy, radius * 0.48f, mDotFillPaint);
    }

    private void drawLevelBadge(
            Canvas canvas, float centerX, float anchorY, String text, int bgColor, float chartTop) {
        final float padH = dp(8f);
        final float padV = dp(4f);
        final float textWidth = mBadgeTextPaint.measureText(text);
        final Paint.FontMetrics fm = mBadgeTextPaint.getFontMetrics();
        final float textHeight = fm.descent - fm.ascent;
        final float pillW = textWidth + padH * 2f;
        final float pillH = textHeight + padV * 2f;

        final float minX = mIndent.left + pillW * 0.5f + dp(2f);
        final float maxX = getWidth() - mIndent.right - pillW * 0.5f - dp(2f);
        final float clampedX = Math.max(minX, Math.min(maxX, centerX));
        final float desiredTop = anchorY - pillH - dp(10f);
        final float top = Math.max(chartTop + dp(2f), desiredTop);
        final float left = clampedX - pillW * 0.5f;

        mBadgeBgPaint.setColor(bgColor);
        canvas.drawRoundRect(left, top, left + pillW, top + pillH, pillH * 0.5f, pillH * 0.5f, mBadgeBgPaint);

        final int fgColor =
                ColorUtils.calculateLuminance(bgColor) > 0.45 ? Color.BLACK : Color.WHITE;
        mBadgeTextPaint.setColor(fgColor);
        final float baseline = top + padV - fm.ascent;
        canvas.drawText(text, clampedX, baseline, mBadgeTextPaint);
    }

    private boolean isHighlightSlotValid() {
        return mViewModel != null && mViewModel.getHighlightSlotIndex() != SELECTED_INDEX_INVALID;
    }

    private void drawTransomLine(Canvas canvas) {
        if (!isHighlightSlotValid()) {
            return;
        }
        initializeTransomPaint();
        // Draw the whole transom line and a warning icon
        mTransomLinePaint.setColor(mTransomLineDefaultColor);
        final int width = getWidth() - abs(mIndent.width());
        final float transomOffset = mTrapezoidHOffset + mDividerWidth * .5f + mTransomPadding;
        final float trapezoidBottom =
                getHeight() - mIndent.bottom - mDividerHeight - mDividerWidth - mTrapezoidVOffset;
        canvas.drawLine(
                mIndent.left + transomOffset,
                mTransomTop,
                mIndent.left + width - transomOffset,
                mTransomTop,
                mTransomLinePaint);
        drawTransomIcon(canvas);
        // Draw selected segment of transom line and a highlight slot
        mTransomLinePaint.setColor(mTransomLineSelectedColor);
        final int index = mViewModel.getHighlightSlotIndex();
        final float startX = mTrapezoidSlots[index].mLeft;
        final float endX = mTrapezoidSlots[index].mRight;
        canvas.drawLine(
                startX + mTransomPadding,
                mTransomTop,
                endX - mTransomPadding,
                mTransomTop,
                mTransomLinePaint);
        canvas.drawRect(startX, mTransomTop, endX, trapezoidBottom, mTransomSelectedSlotPaint);
    }

    private void drawTransomIcon(Canvas canvas) {
        if (mTransomIcon == null) {
            return;
        }
        final int left =
                isRTL()
                        ? mIndent.left - mTextPadding - mTransomIconSize
                        : getWidth() - abs(mIndent.width()) + mTextPadding;
        mTransomIcon.setBounds(
                left,
                mTransomTop - mTransomIconSize / 2,
                left + mTransomIconSize,
                mTransomTop + mTransomIconSize / 2);
        mTransomIcon.draw(canvas);
    }

    // Searches the corresponding trapezoid index from x location.
    private int getTrapezoidIndex(float x) {
        if (mTrapezoidSlots == null) {
            return SELECTED_INDEX_INVALID;
        }
        for (int index = 0; index < mTrapezoidSlots.length; index++) {
            final TrapezoidSlot slot = mTrapezoidSlots[index];
            if (x >= slot.mLeft - mTrapezoidHOffset && x <= slot.mRight + mTrapezoidHOffset) {
                return index;
            }
        }
        return SELECTED_INDEX_INVALID;
    }

    private void initializeAxisLabelsBounds() {
        mAxisLabelsBounds.clear();
        for (int i = 0; i < mViewModel.size(); i++) {
            mAxisLabelsBounds.add(new Rect());
        }
    }

    private static boolean isTrapezoidValid(
            @NonNull BatteryChartViewModel viewModel, int trapezoidIndex) {
        return viewModel.getLevel(trapezoidIndex) != BATTERY_LEVEL_UNKNOWN
                && viewModel.getLevel(trapezoidIndex + 1) != BATTERY_LEVEL_UNKNOWN;
    }

    private static boolean isTrapezoidIndexValid(
            @NonNull BatteryChartViewModel viewModel, int trapezoidIndex) {
        return viewModel != null && trapezoidIndex >= 0 && trapezoidIndex < viewModel.size() - 1;
    }

    private static boolean isValidToDraw(BatteryChartViewModel viewModel, int trapezoidIndex) {
        return isTrapezoidIndexValid(viewModel, trapezoidIndex)
                && isTrapezoidValid(viewModel, trapezoidIndex);
    }

    private static boolean hasAnyValidTrapezoid(@NonNull BatteryChartViewModel viewModel) {
        // Sets the chart is clickable if there is at least one valid item in it.
        for (int trapezoidIndex = 0; trapezoidIndex < viewModel.size() - 1; trapezoidIndex++) {
            if (isTrapezoidValid(viewModel, trapezoidIndex)) {
                return true;
            }
        }
        return false;
    }

    private static String[] getPercentages() {
        return new String[] {
            formatPercentage(/* percentage= */ 100, /* round= */ true),
            formatPercentage(/* percentage= */ 50, /* round= */ true),
            formatPercentage(/* percentage= */ 0, /* round= */ true)
        };
    }

    private class BatteryChartAccessibilityNodeProvider extends AccessibilityNodeProvider {
        private static final int UNDEFINED = Integer.MIN_VALUE;

        private int mAccessibilityFocusNodeViewId = UNDEFINED;

        @Override
        public AccessibilityNodeInfo createAccessibilityNodeInfo(int virtualViewId) {
            if (virtualViewId == AccessibilityNodeProvider.HOST_VIEW_ID) {
                final AccessibilityNodeInfo hostInfo =
                        new AccessibilityNodeInfo(BatteryChartView.this);
                for (int index = 0; index < mViewModel.size() - 1; index++) {
                    hostInfo.addChild(BatteryChartView.this, index);
                }
                return hostInfo;
            }
            final int index = virtualViewId;
            if (!isTrapezoidIndexValid(mViewModel, index)) {
                Log.w(TAG, "Invalid virtual view id:" + index);
                return null;
            }
            final AccessibilityNodeInfo childInfo =
                    new AccessibilityNodeInfo(BatteryChartView.this, index);
            final String slotTimeInfo = mViewModel.getContentDescription(index);
            final String batteryLevelInfo = mViewModel.getSlotBatteryLevelText(index);
            onInitializeAccessibilityNodeInfo(childInfo);
            childInfo.setClickable(isValidToDraw(mViewModel, index));
            childInfo.setText(slotTimeInfo);
            childInfo.setContentDescription(
                    mContext.getString(
                            R.string.battery_usage_status_time_info_and_battery_level,
                            mContext.getString(
                                    mViewModel.selectedIndex() == virtualViewId
                                            ? R.string.battery_chart_slot_status_selected
                                            : R.string.battery_chart_slot_status_unselected),
                            slotTimeInfo,
                            batteryLevelInfo));
            childInfo.setAccessibilityFocused(virtualViewId == mAccessibilityFocusNodeViewId);

            final Rect bounds = new Rect();
            getBoundsOnScreen(bounds, true);
            final int hostLeft = bounds.left;
            bounds.left = round(hostLeft + mTrapezoidSlots[index].mLeft);
            bounds.right = round(hostLeft + mTrapezoidSlots[index].mRight);
            childInfo.setBoundsInScreen(bounds);
            return childInfo;
        }

        @Override
        public boolean performAction(int virtualViewId, int action, @Nullable Bundle arguments) {
            if (virtualViewId == AccessibilityNodeProvider.HOST_VIEW_ID) {
                return performAccessibilityAction(action, arguments);
            }
            switch (action) {
                case AccessibilityNodeInfo.ACTION_CLICK:
                    onTrapezoidClicked(BatteryChartView.this, virtualViewId);
                    return true;

                case AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS:
                    mAccessibilityFocusNodeViewId = virtualViewId;
                    return sendAccessibilityEvent(
                            virtualViewId, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);

                case AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS:
                    if (mAccessibilityFocusNodeViewId == virtualViewId) {
                        mAccessibilityFocusNodeViewId = UNDEFINED;
                    }
                    return sendAccessibilityEvent(
                            virtualViewId,
                            AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);

                default:
                    return performAccessibilityAction(action, arguments);
            }
        }
    }

    // A container class for each trapezoid left and right location.
    @VisibleForTesting
    static final class TrapezoidSlot {
        public float mLeft;
        public float mRight;

        @Override
        public String toString() {
            return String.format(Locale.US, "TrapezoidSlot[%f,%f]", mLeft, mRight);
        }
    }
}
