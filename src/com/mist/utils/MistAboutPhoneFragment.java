/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.mist.utils;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.deviceinfo.aboutphone.MyDeviceInfoFragment;

public class MistAboutPhoneFragment extends DashboardFragment {

    private static final String TAG = "MistAboutPhoneFragment";
    private static final String KEY_MY_DEVICE_INFO = "mist_my_device_info";

    @Override
    public @Nullable String getPreferenceScreenBindingKey(@NonNull Context context) {
        return null;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.mist_about_phone;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DEVICEINFO;
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (KEY_MY_DEVICE_INFO.equals(preference.getKey())) {
            Bundle args = new Bundle();
            args.putBoolean(MyDeviceInfoFragment.EXTRA_HIDE_CUSTOM_HERO, true);
            new SubSettingLauncher(requireContext())
                    .setDestination(MyDeviceInfoFragment.class.getName())
                    .setArguments(args)
                    .setTitleRes(R.string.mist_my_device_info)
                    .setSourceMetricsCategory(getMetricsCategory())
                    .launch();
            return true;
        }
        return super.onPreferenceTreeClick(preference);
    }
}
