/*
 * Copyright (C) 2018 The Android Open Source Project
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

package com.android.settings.deviceinfo.aboutphone;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.deviceinfo.DeviceNamePreferenceController;
import com.mist.utils.MistAboutPhoneFragment;

public class TopLevelAboutDevicePreferenceController extends BasePreferenceController {

    public static final String ABOUT_STYLE_KEY = "custom_about_phone_style";
    public static final int ABOUT_STYLE_CLASSIC = 0;
    public static final int ABOUT_STYLE_FREEFLOW = 1;

    public TopLevelAboutDevicePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    public static boolean isFreeFlowAboutEnabled(Context context) {
        return Settings.System.getIntForUser(
                context.getContentResolver(),
                ABOUT_STYLE_KEY,
                ABOUT_STYLE_FREEFLOW,
                UserHandle.USER_CURRENT) == ABOUT_STYLE_FREEFLOW;
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        final DeviceNamePreferenceController deviceNamePreferenceController =
                new DeviceNamePreferenceController(mContext, "unused_key");
        return deviceNamePreferenceController.getSummary();
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (TextUtils.equals(preference.getKey(), getPreferenceKey())
                && isFreeFlowAboutEnabled(mContext)) {
            new SubSettingLauncher(mContext)
                    .setDestination(MistAboutPhoneFragment.class.getName())
                    .setTitleRes(R.string.about_settings)
                    .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                    .launch();
            return true;
        }
        return super.handlePreferenceTreeClick(preference);
    }
}
