/*
 * SPDX-FileCopyrightText: CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom;

import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.graphics.Color;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import com.android.settings.widget.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class MonetSettings extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_STYLE = "custom_monet_style";
    private static final String KEY_ACCENT_ENABLED = "custom_monet_accent_enabled";
    private static final String KEY_ACCENT_PRESET = "custom_monet_accent_preset";
    private static final String KEY_ACCENT_HEX = "custom_monet_accent_hex";
    private static final String KEY_CHROMA = "custom_monet_chroma_factor";
    private static final String KEY_LUMINANCE = "custom_monet_luminance_factor";
    private static final String KEY_TINT_BG = "custom_monet_tint_background";
    private static final String KEY_AMOLED = "custom_monet_amoled_black";
    private static final String KEY_RESET = "custom_monet_reset";

    private static final int DEFAULT_ACCENT_COLOR = 0xFF1B6EF3;

    private ListPreference mStylePref;
    private SwitchPreferenceCompat mAccentEnabledPref;
    private ListPreference mAccentPresetPref;
    private EditTextPreference mAccentHexPref;
    private SeekBarPreference mChromaPref;
    private SeekBarPreference mLuminancePref;
    private SwitchPreferenceCompat mTintBgPref;
    private SwitchPreferenceCompat mAmoledPref;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.monet_settings);

        final ContentResolver cr = getContentResolver();

        mStylePref = findPreference(KEY_STYLE);
        if (mStylePref != null) {
            String curStyle = Settings.Secure.getStringForUser(
                    cr, "custom_monet_style", UserHandle.USER_CURRENT);
            if (TextUtils.isEmpty(curStyle)) {
                curStyle = "AUTO";
            }
            mStylePref.setValue(curStyle);
            mStylePref.setSummary(mStylePref.getEntry());
            mStylePref.setOnPreferenceChangeListener(this);
        }

        mAccentEnabledPref = findPreference(KEY_ACCENT_ENABLED);
        boolean accentEnabled = Settings.Secure.getIntForUser(
                cr, "custom_monet_accent_enabled", 0, UserHandle.USER_CURRENT) == 1;
        if (mAccentEnabledPref != null) {
            mAccentEnabledPref.setChecked(accentEnabled);
            mAccentEnabledPref.setOnPreferenceChangeListener(this);
        }

        int curColor = Settings.Secure.getIntForUser(
                cr, "custom_monet_accent_color", DEFAULT_ACCENT_COLOR, UserHandle.USER_CURRENT);
        String hexStr = String.format("#%06X", (0xFFFFFF & curColor));

        mAccentPresetPref = findPreference(KEY_ACCENT_PRESET);
        if (mAccentPresetPref != null) {
            mAccentPresetPref.setValue(hexStr);
            CharSequence entry = mAccentPresetPref.getEntry();
            mAccentPresetPref.setSummary(entry != null ? entry : hexStr);
            mAccentPresetPref.setOnPreferenceChangeListener(this);
        }

        mAccentHexPref = findPreference(KEY_ACCENT_HEX);
        if (mAccentHexPref != null) {
            mAccentHexPref.setText(hexStr);
            mAccentHexPref.setSummary(hexStr);
            mAccentHexPref.setOnPreferenceChangeListener(this);
        }

        mChromaPref = findPreference(KEY_CHROMA);
        if (mChromaPref != null) {
            int chroma = Settings.Secure.getIntForUser(
                    cr, "custom_monet_chroma_factor", 100, UserHandle.USER_CURRENT);
            mChromaPref.setProgress(chroma);
            mChromaPref.setContinuousUpdates(true);
            mChromaPref.setSummary(chroma + "%");
            mChromaPref.setOnPreferenceChangeListener(this);
        }

        mLuminancePref = findPreference(KEY_LUMINANCE);
        if (mLuminancePref != null) {
            int luminance = Settings.Secure.getIntForUser(
                    cr, "custom_monet_luminance_factor", 100, UserHandle.USER_CURRENT);
            mLuminancePref.setProgress(luminance);
            mLuminancePref.setContinuousUpdates(true);
            mLuminancePref.setSummary(luminance + "%");
            mLuminancePref.setOnPreferenceChangeListener(this);
        }

        mTintBgPref = findPreference(KEY_TINT_BG);
        if (mTintBgPref != null) {
            boolean tintBg = Settings.Secure.getIntForUser(
                    cr, "custom_monet_tint_background", 1, UserHandle.USER_CURRENT) == 1;
            mTintBgPref.setChecked(tintBg);
            mTintBgPref.setOnPreferenceChangeListener(this);
        }

        mAmoledPref = findPreference(KEY_AMOLED);
        if (mAmoledPref != null) {
            boolean amoled = Settings.Secure.getIntForUser(
                    cr, "custom_monet_amoled_black", 0, UserHandle.USER_CURRENT) == 1;
            mAmoledPref.setChecked(amoled);
            mAmoledPref.setOnPreferenceChangeListener(this);
        }

        Preference resetPref = findPreference(KEY_RESET);
        if (resetPref != null) {
            resetPref.setOnPreferenceClickListener(p -> {
                resetDefaults();
                return true;
            });
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final ContentResolver cr = getContentResolver();
        final String key = preference.getKey();

        if (KEY_STYLE.equals(key)) {
            String val = (String) newValue;
            Settings.Secure.putStringForUser(
                    cr, "custom_monet_style", val, UserHandle.USER_CURRENT);
            int idx = mStylePref.findIndexOfValue(val);
            if (idx >= 0) {
                mStylePref.setSummary(mStylePref.getEntries()[idx]);
            }
            return true;
        } else if (KEY_ACCENT_ENABLED.equals(key)) {
            boolean enabled = (Boolean) newValue;
            Settings.Secure.putIntForUser(
                    cr, "custom_monet_accent_enabled", enabled ? 1 : 0, UserHandle.USER_CURRENT);
            return true;
        } else if (KEY_ACCENT_PRESET.equals(key)) {
            String hex = (String) newValue;
            try {
                int color = Color.parseColor(hex);
                Settings.Secure.putIntForUser(
                        cr, "custom_monet_accent_color", color, UserHandle.USER_CURRENT);
                int idx = mAccentPresetPref.findIndexOfValue(hex);
                mAccentPresetPref.setSummary(idx >= 0 ? mAccentPresetPref.getEntries()[idx] : hex);
                if (mAccentHexPref != null) {
                    mAccentHexPref.setText(hex);
                    mAccentHexPref.setSummary(hex);
                }
                return true;
            } catch (IllegalArgumentException e) {
                return false;
            }
        } else if (KEY_ACCENT_HEX.equals(key)) {
            String raw = ((String) newValue).trim();
            if (!raw.startsWith("#")) {
                raw = "#" + raw;
            }
            try {
                int color = Color.parseColor(raw);
                String normalized = String.format("#%06X", (0xFFFFFF & color));
                Settings.Secure.putIntForUser(
                        cr, "custom_monet_accent_color", color, UserHandle.USER_CURRENT);
                mAccentHexPref.setSummary(normalized);
                if (mAccentPresetPref != null) {
                    mAccentPresetPref.setValue(normalized);
                    mAccentPresetPref.setSummary(normalized);
                }
                return true;
            } catch (IllegalArgumentException e) {
                Toast.makeText(getContext(), R.string.monet_invalid_hex, Toast.LENGTH_SHORT).show();
                return false;
            }
        } else if (KEY_CHROMA.equals(key)) {
            int val = (Integer) newValue;
            Settings.Secure.putIntForUser(
                    cr, "custom_monet_chroma_factor", val, UserHandle.USER_CURRENT);
            mChromaPref.setSummary(val + "%");
            return true;
        } else if (KEY_LUMINANCE.equals(key)) {
            int val = (Integer) newValue;
            Settings.Secure.putIntForUser(
                    cr, "custom_monet_luminance_factor", val, UserHandle.USER_CURRENT);
            mLuminancePref.setSummary(val + "%");
            return true;
        } else if (KEY_TINT_BG.equals(key)) {
            boolean tint = (Boolean) newValue;
            Settings.Secure.putIntForUser(
                    cr, "custom_monet_tint_background", tint ? 1 : 0, UserHandle.USER_CURRENT);
            return true;
        } else if (KEY_AMOLED.equals(key)) {
            boolean amoled = (Boolean) newValue;
            int val = amoled ? 1 : 0;
            Settings.Secure.putIntForUser(
                    cr, "custom_monet_amoled_black", val, UserHandle.USER_CURRENT);
            Settings.Secure.putIntForUser(
                    cr, "custom_amoled_black", val, UserHandle.USER_CURRENT);
            return true;
        }
        return false;
    }

    private void resetDefaults() {
        final ContentResolver cr = getContentResolver();
        Settings.Secure.putStringForUser(cr, "custom_monet_style", "AUTO", UserHandle.USER_CURRENT);
        Settings.Secure.putIntForUser(cr, "custom_monet_accent_enabled", 0, UserHandle.USER_CURRENT);
        Settings.Secure.putIntForUser(cr, "custom_monet_accent_color", DEFAULT_ACCENT_COLOR, UserHandle.USER_CURRENT);
        Settings.Secure.putIntForUser(cr, "custom_monet_chroma_factor", 100, UserHandle.USER_CURRENT);
        Settings.Secure.putIntForUser(cr, "custom_monet_luminance_factor", 100, UserHandle.USER_CURRENT);
        Settings.Secure.putIntForUser(cr, "custom_monet_tint_background", 1, UserHandle.USER_CURRENT);
        Settings.Secure.putIntForUser(cr, "custom_monet_amoled_black", 0, UserHandle.USER_CURRENT);
        Settings.Secure.putIntForUser(cr, "custom_amoled_black", 0, UserHandle.USER_CURRENT);

        if (mStylePref != null) {
            mStylePref.setValue("AUTO");
            mStylePref.setSummary(mStylePref.getEntry());
        }
        if (mAccentEnabledPref != null) mAccentEnabledPref.setChecked(false);
        String defaultHex = "#1B6EF3";
        if (mAccentPresetPref != null) {
            mAccentPresetPref.setValue(defaultHex);
            mAccentPresetPref.setSummary(mAccentPresetPref.getEntry());
        }
        if (mAccentHexPref != null) {
            mAccentHexPref.setText(defaultHex);
            mAccentHexPref.setSummary(defaultHex);
        }
        if (mChromaPref != null) { mChromaPref.setProgress(100); mChromaPref.setSummary("100%"); }
        if (mLuminancePref != null) { mLuminancePref.setProgress(100); mLuminancePref.setSummary("100%"); }
        if (mTintBgPref != null) mTintBgPref.setChecked(true);
        if (mAmoledPref != null) mAmoledPref.setChecked(false);

        Toast.makeText(getContext(), R.string.monet_reset_done, Toast.LENGTH_SHORT).show();
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
