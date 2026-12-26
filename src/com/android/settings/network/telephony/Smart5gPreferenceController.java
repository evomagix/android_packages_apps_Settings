/*
 * Copyright (C) 2023 ArrowOS
 * Copyright (C) 2026 CustomOS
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

package com.android.settings.network.telephony;

import static android.provider.Settings.System.SMART_5G;

import android.content.Context;
import android.os.UserHandle;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;

/**
 * Preference controller for the per-SIM Smart 5G toggle in Mobile Network Settings.
 */
public class Smart5gPreferenceController extends TelephonyTogglePreferenceController {

    private static final long NETWORK_TYPE_BITMASK_NR = TelephonyManager.NETWORK_TYPE_BITMASK_NR;

    private TelephonyManager mTelephonyManager;

    public Smart5gPreferenceController(Context context, String key) {
        super(context, key);
    }

    public Smart5gPreferenceController init(int subId) {
        mSubId = subId;
        mTelephonyManager = mContext.getSystemService(TelephonyManager.class);
        if (mTelephonyManager != null && SubscriptionManager.isValidSubscriptionId(mSubId)) {
            mTelephonyManager = mTelephonyManager.createForSubscriptionId(mSubId);
        }
        return this;
    }

    @Override
    public int getAvailabilityStatus(int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        final TelephonyManager tm = mTelephonyManager != null
                ? mTelephonyManager
                : mContext.getSystemService(TelephonyManager.class);
        if (tm == null) {
            return UNSUPPORTED_ON_DEVICE;
        }
        final long supported = tm.createForSubscriptionId(subId).getSupportedRadioAccessFamily();
        return (supported & NETWORK_TYPE_BITMASK_NR) != 0
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        final int globalDefault = Settings.System.getIntForUser(
                mContext.getContentResolver(), SMART_5G, 0, UserHandle.USER_CURRENT);
        return Settings.System.getIntForUser(
                mContext.getContentResolver(), SMART_5G + mSubId, globalDefault,
                UserHandle.USER_CURRENT) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.System.putIntForUser(
                mContext.getContentResolver(), SMART_5G + mSubId, isChecked ? 1 : 0,
                UserHandle.USER_CURRENT);
    }
}
