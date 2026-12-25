package com.android.settings.display;

import android.content.Context;
import android.database.ContentObserver;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.display.BrightnessUtils;
import com.android.settingslib.widget.LayoutPreference;
import com.mist.freeflow.ElixirPastelPalette;

/**
 * Inline Display Brightness capsule slider + circular Auto-Brightness toggle button.
 */
public class DisplayBrightnessCardController extends BasePreferenceController
        implements LifecycleEventObserver {

    private final DisplayManager mDisplayManager;
    private LayoutPreference mPreference;
    private boolean mTracking;
    private boolean mObserving;

    private final ContentObserver mObserver = new ContentObserver(
            new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            if (!mTracking) {
                updateUi();
            }
        }
    };

    public DisplayBrightnessCardController(Context context, String key) {
        super(context, key);
        mDisplayManager = context.getSystemService(DisplayManager.class);
    }

    @Override
    public int getAvailabilityStatus() {
        return mDisplayManager != null ? AVAILABLE_UNSEARCHABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        if (mPreference == null) return;

        SeekBar seekBar = mPreference.findViewById(R.id.display_brightness_seekbar);
        if (seekBar != null) {
            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                    updateFillAndPercent(progress);
                    if (fromUser && mDisplayManager != null) {
                        float linear = percentToLinear(progress);
                        mDisplayManager.setTemporaryBrightness(
                                mContext.getDisplayId(), linear);
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar sb) {
                    mTracking = true;
                }

                @Override
                public void onStopTrackingTouch(SeekBar sb) {
                    mTracking = false;
                    if (mDisplayManager != null) {
                        float linear = percentToLinear(sb.getProgress());
                        mDisplayManager.setBrightness(mContext.getDisplayId(), linear);
                    }
                }
            });
        }

        View autoBtn = mPreference.findViewById(R.id.display_brightness_auto_btn);
        if (autoBtn != null) {
            autoBtn.setOnClickListener(v -> {
                boolean isAuto = Settings.System.getInt(
                        mContext.getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                        == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
                Settings.System.putInt(
                        mContext.getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        isAuto
                                ? Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                                : Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC);
                updateUi();
            });
        }
        updateUi();
    }

    @Override
    public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
        if (event == Lifecycle.Event.ON_RESUME) {
            if (!mObserving) {
                mContext.getContentResolver().registerContentObserver(
                        Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
                        false, mObserver);
                mContext.getContentResolver().registerContentObserver(
                        Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
                        false, mObserver);
                mObserving = true;
            }
            updateUi();
        } else if (event == Lifecycle.Event.ON_PAUSE) {
            if (mObserving) {
                mContext.getContentResolver().unregisterContentObserver(mObserver);
                mObserving = false;
            }
        }
    }

    private float percentToLinear(int percent) {
        int gammaVal = Math.round((percent / 100f) * BrightnessUtils.GAMMA_SPACE_MAX);
        return BrightnessUtils.convertGammaToLinearFloat(gammaVal, 0.0f, 1.0f);
    }

    private int currentBrightnessPercent() {
        if (mDisplayManager != null) {
            float linear = mDisplayManager.getBrightness(mContext.getDisplayId());
            if (!Float.isNaN(linear) && linear >= 0f) {
                int gamma = BrightnessUtils.convertLinearToGammaFloat(linear, 0.0f, 1.0f);
                return Math.max(0, Math.min(100,
                        Math.round((gamma * 100f) / BrightnessUtils.GAMMA_SPACE_MAX)));
            }
        }
        int raw = Settings.System.getInt(
                mContext.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
        return Math.max(0, Math.min(100, Math.round((raw * 100f) / 255f)));
    }

    private void updateUi() {
        if (mPreference == null) return;
        final ElixirPastelPalette p = ElixirPastelPalette.from(mContext);
        final float r24 = ElixirPastelPalette.dpf(mContext, 24f);
        final float rFull = ElixirPastelPalette.dpf(mContext, 99f);

        View card = mPreference.findViewById(R.id.display_brightness_card);
        if (card != null) card.setBackground(ElixirPastelPalette.roundedRect(p.card, r24));

        ImageView icon = mPreference.findViewById(R.id.display_brightness_icon);
        if (icon != null) icon.setColorFilter(p.accent);

        TextView label = mPreference.findViewById(R.id.display_brightness_label);
        if (label != null) label.setTextColor(p.textPrimary);

        TextView pctTv = mPreference.findViewById(R.id.display_brightness_percent);
        if (pctTv != null) pctTv.setTextColor(p.textSecondary);

        View track = mPreference.findViewById(R.id.display_brightness_track);
        View fill = mPreference.findViewById(R.id.display_brightness_fill);
        if (track != null) {
            GradientDrawable trackBg = ElixirPastelPalette.roundedRect(p.cardSubtle, rFull);
            trackBg.setStroke(ElixirPastelPalette.dp(mContext, 1.5f), p.accent);
            track.setBackground(trackBg);
        }
        if (fill != null) {
            fill.setBackground(ElixirPastelPalette.roundedRect(p.accent, rFull));
        }

        boolean isAuto = Settings.System.getInt(
                mContext.getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;

        ImageView autoBtn = mPreference.findViewById(R.id.display_brightness_auto_btn);
        if (autoBtn != null) {
            autoBtn.setBackground(ElixirPastelPalette.roundedRect(
                    isAuto ? p.pill : p.cardSubtle, rFull));
            autoBtn.setColorFilter(isAuto ? p.pillText : p.textSecondary);
        }

        int pct = currentBrightnessPercent();
        SeekBar seekBar = mPreference.findViewById(R.id.display_brightness_seekbar);
        if (seekBar != null && !mTracking) {
            seekBar.setProgress(pct);
        }
        updateFillAndPercent(pct);
    }

    private void updateFillAndPercent(int pct) {
        if (mPreference == null) return;
        TextView pctTv = mPreference.findViewById(R.id.display_brightness_percent);
        if (pctTv != null) pctTv.setText(pct + "%");

        View track = mPreference.findViewById(R.id.display_brightness_track);
        View fill = mPreference.findViewById(R.id.display_brightness_fill);
        if (track == null || fill == null) return;
        final Runnable sizeFill = () -> {
            int avail = track.getWidth() - track.getPaddingStart() - track.getPaddingEnd();
            if (avail > 0) {
                ViewGroup.LayoutParams lp = fill.getLayoutParams();
                lp.width = Math.round(avail * (pct / 100f));
                fill.setLayoutParams(lp);
            }
        };
        if (track.getWidth() > 0) {
            sizeFill.run();
        } else {
            track.post(sizeFill);
        }
    }
}
