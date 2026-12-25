package com.android.settings.sound;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.widget.LayoutPreference;
import com.mist.freeflow.ElixirPastelPalette;

/**
 * 3-way segmented Ringer Mode pill selector (Ring / Vibrate / Mute) for Sound & vibration.
 */
public class RingerModeSelectorPreferenceController extends BasePreferenceController
        implements LifecycleEventObserver {

    private final AudioManager mAudioManager;
    private LayoutPreference mPreference;
    private boolean mRegistered;

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateUi();
        }
    };

    public RingerModeSelectorPreferenceController(Context context, String key) {
        super(context, key);
        mAudioManager = context.getSystemService(AudioManager.class);
    }

    @Override
    public int getAvailabilityStatus() {
        return mAudioManager != null ? AVAILABLE_UNSEARCHABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        if (mPreference == null) return;

        View btnRing = mPreference.findViewById(R.id.sound_ringer_btn_ring);
        View btnVibrate = mPreference.findViewById(R.id.sound_ringer_btn_vibrate);
        View btnMute = mPreference.findViewById(R.id.sound_ringer_btn_mute);

        if (btnRing != null) {
            btnRing.setOnClickListener(v -> setRingerMode(AudioManager.RINGER_MODE_NORMAL));
        }
        if (btnVibrate != null) {
            btnVibrate.setOnClickListener(v -> setRingerMode(AudioManager.RINGER_MODE_VIBRATE));
        }
        if (btnMute != null) {
            btnMute.setOnClickListener(v -> setRingerMode(AudioManager.RINGER_MODE_SILENT));
        }
        updateUi();
    }

    private void setRingerMode(int mode) {
        if (mAudioManager != null) {
            mAudioManager.setRingerModeInternal(mode);
            updateUi();
        }
    }

    @Override
    public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
        if (event == Lifecycle.Event.ON_RESUME) {
            if (!mRegistered) {
                mContext.registerReceiver(
                        mReceiver,
                        new IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION),
                        Context.RECEIVER_NOT_EXPORTED);
                mRegistered = true;
            }
            updateUi();
        } else if (event == Lifecycle.Event.ON_PAUSE) {
            if (mRegistered) {
                try {
                    mContext.unregisterReceiver(mReceiver);
                } catch (IllegalArgumentException ignored) {
                }
                mRegistered = false;
            }
        }
    }

    private void updateUi() {
        if (mPreference == null || mAudioManager == null) return;
        final ElixirPastelPalette p = ElixirPastelPalette.from(mContext);
        final float rFull = ElixirPastelPalette.dpf(mContext, 99f);
        final int mode = mAudioManager.getRingerModeInternal();

        ImageView introIcon = mPreference.findViewById(R.id.sound_intro_icon);
        if (introIcon != null) introIcon.setColorFilter(p.textSecondary);
        TextView introText = mPreference.findViewById(R.id.sound_intro_text);
        if (introText != null) introText.setTextColor(p.textSecondary);

        View container = mPreference.findViewById(R.id.sound_ringer_segmented_container);
        if (container != null) {
            GradientDrawable bg = ElixirPastelPalette.roundedRect(p.card, rFull);
            bg.setStroke(ElixirPastelPalette.dp(mContext, 1f), p.outline);
            container.setBackground(bg);
        }

        styleSegment(R.id.sound_ringer_btn_ring, R.id.sound_ringer_icon_ring,
                R.id.sound_ringer_label_ring, mode == AudioManager.RINGER_MODE_NORMAL, p, rFull);
        styleSegment(R.id.sound_ringer_btn_vibrate, R.id.sound_ringer_icon_vibrate,
                R.id.sound_ringer_label_vibrate, mode == AudioManager.RINGER_MODE_VIBRATE, p, rFull);
        styleSegment(R.id.sound_ringer_btn_mute, R.id.sound_ringer_icon_mute,
                R.id.sound_ringer_label_mute, mode == AudioManager.RINGER_MODE_SILENT, p, rFull);
    }

    private void styleSegment(
            int btnId, int iconId, int labelId, boolean active,
            ElixirPastelPalette p, float rFull) {
        View btn = mPreference.findViewById(btnId);
        ImageView icon = mPreference.findViewById(iconId);
        TextView label = mPreference.findViewById(labelId);
        if (btn != null) {
            if (active) {
                GradientDrawable pillBg = ElixirPastelPalette.roundedRect(p.pill, rFull);
                pillBg.setStroke(ElixirPastelPalette.dp(mContext, 1.5f), p.accent);
                btn.setBackground(pillBg);
            } else {
                btn.setBackground(null);
            }
        }
        int fg = active ? p.pillText : p.textSecondary;
        if (icon != null) icon.setColorFilter(fg);
        if (label != null) {
            label.setTextColor(fg);
            label.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }
    }
}
