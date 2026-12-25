/*
 * Copyright (C) 2024 TheParasiteProject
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
package com.android.settings.custom.privacy;

import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.MainSwitchPreference;

@SearchIndexable
public class ClipboardAutoClearFragment extends SettingsPreferenceFragment {

    private static final String KEY_ENABLED = "clipboard_auto_clear_enabled";
    private static final String KEY_TIMEOUT = "clipboard_auto_clear_timeout";
    private static final long DEFAULT_TIMEOUT_MS = 3600000L;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.clipboard_auto_clear_settings);

        final ContentResolver cr = getContext().getContentResolver();
        final MainSwitchPreference enabledPref = findPreference(KEY_ENABLED);
        final ListPreference timeoutPref = findPreference(KEY_TIMEOUT);

        final boolean enabled = Settings.Secure.getIntForUser(
                cr, Settings.Secure.CLIPBOARD_AUTO_CLEAR_ENABLED, 1, UserHandle.USER_CURRENT) != 0;
        if (enabledPref != null) {
            enabledPref.setChecked(enabled);
            enabledPref.setOnPreferenceChangeListener((Preference p, Object val) -> {
                boolean isChecked = (Boolean) val;
                Settings.Secure.putIntForUser(
                        cr, Settings.Secure.CLIPBOARD_AUTO_CLEAR_ENABLED,
                        isChecked ? 1 : 0, UserHandle.USER_CURRENT);
                if (timeoutPref != null) {
                    timeoutPref.setEnabled(isChecked);
                }
                return true;
            });
        }

        if (timeoutPref != null) {
            long timeout = Settings.Secure.getLongForUser(
                    cr, Settings.Secure.CLIPBOARD_AUTO_CLEAR_TIMEOUT,
                    DEFAULT_TIMEOUT_MS, UserHandle.USER_CURRENT);
            timeoutPref.setValue(String.valueOf(timeout));
            timeoutPref.setEnabled(enabled);
            timeoutPref.setOnPreferenceChangeListener((Preference p, Object val) -> {
                try {
                    long ms = Long.parseLong((String) val);
                    Settings.Secure.putLongForUser(
                            cr, Settings.Secure.CLIPBOARD_AUTO_CLEAR_TIMEOUT,
                            ms, UserHandle.USER_CURRENT);
                    return true;
                } catch (NumberFormatException e) {
                    return false;
                }
            });
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PRIVACY;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.clipboard_auto_clear_settings);
}
