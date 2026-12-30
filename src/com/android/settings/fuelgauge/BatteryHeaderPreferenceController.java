/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.settings.fuelgauge;

import static com.android.settings.fuelgauge.BatteryBroadcastReceiver.BatteryUpdateType.BATTERY_NOT_PRESENT;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.Locale;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.PreferenceControllerMixin;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.fuelgauge.batteryusage.PowerUsageAdvanced;
import com.android.settingslib.Utils;
import com.android.settingslib.widget.LayoutPreference;
import com.mist.freeflow.ElixirPastelPalette;

/** Controller that drives the Expressive Hero Battery Header card. */
public class BatteryHeaderPreferenceController extends BasePreferenceController
        implements PreferenceControllerMixin, LifecycleEventObserver {

    @Nullable @VisibleForTesting BatteryBroadcastReceiver mBatteryBroadcastReceiver;
    @Nullable private LayoutPreference mHeroPreference;
    @Nullable private CharSequence mLiveSubtitle;

    public BatteryHeaderPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public void onStateChanged(@NonNull LifecycleOwner lifecycleOwner,
            @NonNull Lifecycle.Event event) {
        switch (event) {
            case ON_CREATE:
                mBatteryBroadcastReceiver = new BatteryBroadcastReceiver(mContext);
                mBatteryBroadcastReceiver.setBatteryChangedListener(
                        type -> {
                            if (type != BATTERY_NOT_PRESENT) {
                                quickUpdateHeaderPreference();
                            }
                        });
                break;
            case ON_START:
                if (mBatteryBroadcastReceiver != null) {
                    mBatteryBroadcastReceiver.register();
                }
                quickUpdateHeaderPreference();
                break;
            case ON_STOP:
                if (mBatteryBroadcastReceiver != null) {
                    mBatteryBroadcastReceiver.unRegister();
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mHeroPreference = screen.findPreference(getPreferenceKey());
        if (mHeroPreference == null) return;

        if (com.android.settings.Utils.isBatteryPresent(mContext)) {
            quickUpdateHeaderPreference();
        } else {
            mHeroPreference.setVisible(false);
        }
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE_UNSEARCHABLE;
    }

    public void updateHeroSubtitle(@Nullable CharSequence subtitle) {
        mLiveSubtitle = subtitle;
        quickUpdateHeaderPreference();
    }

    /** Updates the Expressive Hero battery card with live level, status & palette. */
    public void quickUpdateHeaderPreference() {
        if (mHeroPreference == null) {
            return;
        }

        Intent batteryBroadcast =
                com.android.settingslib.fuelgauge.BatteryUtils.getBatteryIntent(mContext);
        final int batteryLevel = Utils.getBatteryLevel(batteryBroadcast);
        final int status = batteryBroadcast != null
                ? batteryBroadcast.getIntExtra(
                        BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                : BatteryManager.BATTERY_STATUS_UNKNOWN;
        final boolean isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING;
        final boolean isFull = status == BatteryManager.BATTERY_STATUS_FULL
                || (batteryLevel >= 100 && isCharging);

        final ElixirPastelPalette p = ElixirPastelPalette.from(mContext);
        final float r28 = ElixirPastelPalette.dpf(mContext, 28f);
        final float r20 = ElixirPastelPalette.dpf(mContext, 20f);
        final float rFull = ElixirPastelPalette.dpf(mContext, 99f);

        View card = mHeroPreference.findViewById(R.id.battery_hero_card);
        if (card != null) {
            card.setBackground(new ContourCardDrawable(p.card, p.contourLine, r28));
        }

        BatteryHeroView graphic = mHeroPreference.findViewById(R.id.battery_hero_graphic);
        if (graphic != null) {
            graphic.setBatteryState(batteryLevel, isCharging || isFull);
        }

        TextView pill = mHeroPreference.findViewById(R.id.battery_hero_status_pill);
        if (pill != null) {
            int pillRes = isFull ? R.string.battery_hero_full_pill
                    : isCharging ? R.string.battery_hero_charging_pill
                    : R.string.battery_hero_discharging_pill;
            pill.setText(mContext.getString(pillRes, batteryLevel));
            pill.setTextColor(p.pillText);
            pill.setBackground(ElixirPastelPalette.roundedRect(p.pill, rFull));
        }

        TextView headline = mHeroPreference.findViewById(R.id.battery_hero_headline);
        if (headline != null) {
            headline.setText(isFull
                    ? mContext.getString(R.string.battery_hero_full_headline)
                    : com.android.settings.Utils.formatPercentage(batteryLevel));
            headline.setTextColor(p.textPrimary);
        }

        TextView subtitle = mHeroPreference.findViewById(R.id.battery_hero_subtitle);
        if (subtitle != null) {
            CharSequence subText = isFull
                    ? mContext.getString(R.string.battery_hero_ready_to_unplug)
                    : (!TextUtils.isEmpty(mLiveSubtitle)
                            ? mLiveSubtitle
                            : Utils.getBatteryStatus(mContext, batteryBroadcast, false));
            subtitle.setText(subText);
            subtitle.setTextColor(p.textSecondary);
        }

        // Live hardware telemetry pills: temperature, instant power/current, and Bypass Charging badge
        final boolean isDark = (mContext.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;

        TextView tempPill = mHeroPreference.findViewById(R.id.battery_hero_temp_pill);
        if (tempPill != null) {
            int tempTenths = batteryBroadcast != null
                    ? batteryBroadcast.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) : -1;
            if (tempTenths > 0) {
                float tempC = tempTenths / 10f;
                tempPill.setVisibility(View.VISIBLE);
                tempPill.setText(String.format(Locale.getDefault(), "%.1f°C", tempC));
                boolean warm = tempC >= 40f;
                int bgColor = warm
                        ? (isDark ? Color.parseColor("#4D2B12") : Color.parseColor("#FEF3C7"))
                        : p.cardSubtle;
                int fgColor = warm
                        ? (isDark ? Color.parseColor("#FBBF24") : Color.parseColor("#B45309"))
                        : p.textPrimary;
                GradientDrawable bg = ElixirPastelPalette.roundedRect(bgColor, rFull);
                bg.setStroke(ElixirPastelPalette.dp(mContext, 1f), p.outline);
                tempPill.setBackground(bg);
                tempPill.setTextColor(fgColor);
            } else {
                tempPill.setVisibility(View.GONE);
            }
        }

        TextView powerPill = mHeroPreference.findViewById(R.id.battery_hero_power_pill);
        if (powerPill != null) {
            BatteryManager bm = mContext.getSystemService(BatteryManager.class);
            int currentUa = bm != null
                    ? bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) : 0;
            int voltageMv = batteryBroadcast != null
                    ? batteryBroadcast.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) : 0;
            if (currentUa != 0 && currentUa != Integer.MIN_VALUE) {
                int absMa = Math.abs(currentUa) >= 10_000
                        ? Math.abs(currentUa) / 1000
                        : Math.abs(currentUa);
                String label;
                if (isCharging && voltageMv > 0) {
                    float watts = (absMa * (voltageMv / 1000f)) / 1000f;
                    label = String.format(Locale.getDefault(), "+%.1f W", watts);
                } else {
                    label = (isCharging ? "+" : "-") + absMa + " mA";
                }
                powerPill.setVisibility(View.VISIBLE);
                powerPill.setText(label);
                GradientDrawable bg = ElixirPastelPalette.roundedRect(p.cardSubtle, rFull);
                bg.setStroke(ElixirPastelPalette.dp(mContext, 1f), p.outline);
                powerPill.setBackground(bg);
                powerPill.setTextColor(p.textPrimary);
            } else {
                powerPill.setVisibility(View.GONE);
            }
        }

        TextView bypassPill = mHeroPreference.findViewById(R.id.battery_hero_bypass_pill);
        if (bypassPill != null) {
            boolean bypassOn = Settings.Secure.getIntForUser(
                    mContext.getContentResolver(), "custom_bypass_charging", 0,
                    UserHandle.USER_CURRENT) == 1
                    || Settings.Secure.getIntForUser(
                            mContext.getContentResolver(), "custom_bypass_charging_game_active", 0,
                            UserHandle.USER_CURRENT) == 1;
            if (bypassOn) {
                bypassPill.setVisibility(View.VISIBLE);
                bypassPill.setText("\u26A1 Bypass");
                int emeraldBg = isDark ? Color.parseColor("#14532D") : Color.parseColor("#DCFCE7");
                int emeraldFg = isDark ? Color.parseColor("#4ADE80") : Color.parseColor("#15803D");
                bypassPill.setBackground(ElixirPastelPalette.roundedRect(emeraldBg, rFull));
                bypassPill.setTextColor(emeraldFg);
            } else {
                bypassPill.setVisibility(View.GONE);
            }
        }

        View usageCard = mHeroPreference.findViewById(R.id.battery_hero_usage_card);
        if (usageCard != null) {
            GradientDrawable usageBg = ElixirPastelPalette.roundedRect(p.cardSubtle, r20);
            usageBg.setStroke(ElixirPastelPalette.dp(mContext, 1f), p.outline);
            usageCard.setBackground(usageBg);
            usageCard.setOnClickListener(v ->
                    new SubSettingLauncher(mContext)
                            .setDestination(PowerUsageAdvanced.class.getName())
                            .setTitleRes(R.string.advanced_battery_preference_title)
                            .setSourceMetricsCategory(
                                    SettingsEnums.FUELGAUGE_POWER_USAGE_SUMMARY_V2)
                            .launch());
        }

        TextView usageTitle = mHeroPreference.findViewById(R.id.battery_hero_usage_title);
        if (usageTitle != null) usageTitle.setTextColor(p.textPrimary);

        TextView usageSummary = mHeroPreference.findViewById(R.id.battery_hero_usage_summary);
        if (usageSummary != null) usageSummary.setTextColor(p.textSecondary);

        ImageView usageChevron = mHeroPreference.findViewById(R.id.battery_hero_usage_chevron);
        if (usageChevron != null) {
            usageChevron.setBackground(ElixirPastelPalette.roundedRect(p.pill, rFull));
            usageChevron.setColorFilter(p.pillText);
        }
    }

    /** Rounded card background with subtle topographic contour curves. */
    private static final class ContourCardDrawable extends Drawable {
        private final Paint mBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mBoundsF = new RectF();
        private final Path mClip = new Path();
        private final Path mCurve = new Path();
        private final float mRadius;

        ContourCardDrawable(int bgColor, int lineColor, float radiusPx) {
            mRadius = radiusPx;
            mBgPaint.setColor(bgColor);
            mLinePaint.setColor(lineColor);
            mLinePaint.setStyle(Paint.Style.STROKE);
            mLinePaint.setStrokeWidth(3f);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            mBoundsF.set(b);
            mClip.reset();
            mClip.addRoundRect(mBoundsF, mRadius, mRadius, Path.Direction.CW);
            int save = canvas.save();
            canvas.clipPath(mClip);
            canvas.drawRect(mBoundsF, mBgPaint);

            float w = mBoundsF.width();
            float h = mBoundsF.height();
            // Subtle topographic arcs matching the hero card
            mCurve.reset();
            mCurve.moveTo(w * 0.45f, -h * 0.1f);
            mCurve.cubicTo(w * 0.40f, h * 0.35f, w * 0.72f, h * 0.25f, w * 1.05f, h * 0.58f);
            canvas.drawPath(mCurve, mLinePaint);

            mCurve.reset();
            mCurve.moveTo(w * 0.72f, -h * 0.08f);
            mCurve.cubicTo(w * 0.68f, h * 0.22f, w * 0.88f, h * 0.35f, w * 1.05f, h * 0.28f);
            canvas.drawPath(mCurve, mLinePaint);

            mCurve.reset();
            mCurve.moveTo(w * 0.32f, h * 1.05f);
            mCurve.cubicTo(w * 0.52f, h * 0.78f, w * 0.78f, h * 0.84f, w * 1.05f, h * 0.68f);
            canvas.drawPath(mCurve, mLinePaint);

            canvas.restoreToCount(save);
        }

        @Override
        public void setAlpha(int alpha) {
            mBgPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            mBgPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
