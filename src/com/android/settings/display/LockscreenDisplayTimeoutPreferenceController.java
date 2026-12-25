package com.android.settings.display;

import android.content.Context;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

public class LockscreenDisplayTimeoutPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final int DEFAULT_TIMEOUT_MS = 10000;

    public LockscreenDisplayTimeoutPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        if (!(preference instanceof ListPreference listPref)) {
            return;
        }
        int value = Settings.System.getIntForUser(
                mContext.getContentResolver(),
                Settings.System.LOCKSCREEN_DISPLAY_TIMEOUT,
                DEFAULT_TIMEOUT_MS,
                UserHandle.USER_CURRENT);
        if (value <= 0) {
            value = DEFAULT_TIMEOUT_MS;
        }
        listPref.setValue(String.valueOf(value));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        try {
            int value = Integer.parseInt((String) newValue);
            Settings.System.putIntForUser(
                    mContext.getContentResolver(),
                    Settings.System.LOCKSCREEN_DISPLAY_TIMEOUT,
                    value,
                    UserHandle.USER_CURRENT);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
