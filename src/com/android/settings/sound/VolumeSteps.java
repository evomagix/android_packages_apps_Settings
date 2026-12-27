/*
 * Copyright (C) 2024 Yet Another AOSP Project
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

package com.android.settings.sound;

import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.os.Bundle;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settingslib.widget.SliderPreference;

/**
 * Volume steps settings under sound.
 */
public class VolumeSteps extends SettingsPreferenceFragment implements
        Preference.OnPreferenceChangeListener {

    private static final String TAG = "VolumeSteps";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        addPreferencesFromResource(R.xml.volume_steps_settings);

        ContentResolver resolver = getActivity().getContentResolver();
        PreferenceScreen screen = getPreferenceScreen();
        final int count = screen.getPreferenceCount();
        for (int i = 0; i < count; i++) {
            Preference pref = screen.getPreference(i);
            if (!(pref instanceof SliderPreference)) {
                continue;
            }
            String key = pref.getKey();
            final int def = Settings.System.getInt(resolver, "default_" + key, 15);
            final int value = Settings.System.getInt(resolver, key, def);
            SliderPreference sbPref = (SliderPreference) pref;
            final int clamped = Math.max(sbPref.getMin(), Math.min(sbPref.getMax(), value));
            sbPref.setValue(clamped);
            sbPref.setShowSliderValue(true);
            sbPref.setUpdatesContinuously(true);
            sbPref.setSummary(String.valueOf(clamped));
            sbPref.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!(preference instanceof SliderPreference)) {
            return false;
        }
        int val = (Integer) newValue;
        Settings.System.putInt(getActivity().getContentResolver(),
                preference.getKey(), val);
        preference.setSummary(String.valueOf(val));
        return true;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SOUND;
    }
}
