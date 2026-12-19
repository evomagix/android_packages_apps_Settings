/*
 * SPDX-FileCopyrightText: CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom;

import android.app.ActivityManager;
import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.content.Context;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import org.json.JSONObject;

public class PlayIntegritySettings extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_ENABLED = "custom_pif_enabled";
    private static final String KEY_JSON = "custom_pif_json";
    private static final String KEY_STATUS = "custom_pif_status";
    private static final String KEY_RESTART_GMS = "custom_pif_restart_gms";

    private SwitchPreferenceCompat mEnabledPref;
    private EditTextPreference mJsonPref;
    private Preference mStatusPref;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.play_integrity_settings);

        final ContentResolver cr = getContentResolver();

        mEnabledPref = findPreference(KEY_ENABLED);
        if (mEnabledPref != null) {
            boolean enabled = Settings.Secure.getIntForUser(
                    cr, "custom_pif_enabled", 1, UserHandle.USER_CURRENT) == 1;
            mEnabledPref.setChecked(enabled);
            mEnabledPref.setOnPreferenceChangeListener(this);
        }

        mJsonPref = findPreference(KEY_JSON);
        if (mJsonPref != null) {
            String curJson = Settings.Secure.getStringForUser(
                    cr, "spoof_pif_config", UserHandle.USER_CURRENT);
            if (TextUtils.isEmpty(curJson)) {
                curJson = Settings.Secure.getStringForUser(
                        cr, "custom_pif_json", UserHandle.USER_CURRENT);
            }
            mJsonPref.setText(curJson != null ? curJson : "");
            mJsonPref.setOnPreferenceChangeListener(this);
        }

        mStatusPref = findPreference(KEY_STATUS);
        updateStatusSummary();

        Preference restartGmsPref = findPreference(KEY_RESTART_GMS);
        if (restartGmsPref != null) {
            restartGmsPref.setOnPreferenceClickListener(p -> {
                restartGms();
                return true;
            });
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final ContentResolver cr = getContentResolver();
        final String key = preference.getKey();

        if (KEY_ENABLED.equals(key)) {
            boolean enabled = (Boolean) newValue;
            Settings.Secure.putIntForUser(
                    cr, "custom_pif_enabled", enabled ? 1 : 0, UserHandle.USER_CURRENT);
            String saved = Settings.Secure.getStringForUser(
                    cr, "custom_pif_json", UserHandle.USER_CURRENT);
            Settings.Secure.putStringForUser(
                    cr, "spoof_pif_config", enabled ? (saved != null ? saved : "") : "", UserHandle.USER_CURRENT);
            restartGms();
            return true;
        } else if (KEY_JSON.equals(key)) {
            String raw = ((String) newValue).trim();
            if (TextUtils.isEmpty(raw)) {
                Settings.Secure.putStringForUser(
                        cr, "custom_pif_json", "", UserHandle.USER_CURRENT);
                Settings.Secure.putStringForUser(
                        cr, "spoof_pif_config", "", UserHandle.USER_CURRENT);
                updateStatusSummary();
                restartGms();
                return true;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                if (!obj.has("FINGERPRINT") && !obj.has("fingerprint")) {
                    Toast.makeText(getContext(), R.string.pif_invalid_json, Toast.LENGTH_SHORT).show();
                    return false;
                }
                Settings.Secure.putStringForUser(
                        cr, "custom_pif_json", obj.toString(), UserHandle.USER_CURRENT);
                boolean enabled = Settings.Secure.getIntForUser(
                        cr, "custom_pif_enabled", 1, UserHandle.USER_CURRENT) == 1;
                if (enabled) {
                    Settings.Secure.putStringForUser(
                            cr, "spoof_pif_config", obj.toString(), UserHandle.USER_CURRENT);
                }
                updateStatusSummary();
                restartGms();
                return true;
            } catch (Exception e) {
                Toast.makeText(getContext(), R.string.pif_invalid_json, Toast.LENGTH_SHORT).show();
                return false;
            }
        }
        return false;
    }

    private void updateStatusSummary() {
        if (mStatusPref == null) return;
        String curJson = Settings.Secure.getStringForUser(
                getContentResolver(), "spoof_pif_config", UserHandle.USER_CURRENT);
        if (TextUtils.isEmpty(curJson)) {
            mStatusPref.setSummary(R.string.pif_status_empty);
            return;
        }
        try {
            JSONObject obj = new JSONObject(curJson);
            String model = obj.optString("MODEL", obj.optString("model", "Unknown"));
            String fp = obj.optString("FINGERPRINT", obj.optString("fingerprint", ""));
            String patch = obj.optString("SECURITY_PATCH", obj.optString("security_patch", ""));
            mStatusPref.setSummary(model + " (" + patch + ")\n" + fp);
        } catch (Exception e) {
            mStatusPref.setSummary(R.string.pif_invalid_json);
        }
    }

    private void restartGms() {
        try {
            ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                am.forceStopPackage("com.google.android.gms");
                am.forceStopPackage("com.android.vending");
            }
            Toast.makeText(getContext(), R.string.pif_gms_restarted, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) { }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
