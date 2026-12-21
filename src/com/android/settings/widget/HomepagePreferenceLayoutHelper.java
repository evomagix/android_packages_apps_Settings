/*
 * Copyright (C) 2022 The Android Open Source Project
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

package com.android.settings.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settings.flags.Flags;
import com.android.settingslib.widget.AdaptiveIconShapeDrawable;
import com.android.settingslib.widget.SettingsThemeHelper;

/** Helper for homepage preference to manage layout. */
public class HomepagePreferenceLayoutHelper {

    private final Preference mPreference;
    private View mIcon;
    private View mText;
    private View mAlertFrame;
    private View mAlertUnnumbered;
    private View mAlertNumberedFrame;
    private TextView mAlertNumberText;
    private boolean mIconVisible = true;
    private int mIconPaddingStart = -1;
    private int mTextPaddingStart = -1;
    private int mAlertValue = -1;

    /** The interface for managing preference layouts on homepage */
    public interface HomepagePreferenceLayout {
        /** Returns a {@link HomepagePreferenceLayoutHelper}  */
        HomepagePreferenceLayoutHelper getHelper();
    }

    public HomepagePreferenceLayoutHelper(Preference preference) {
        mPreference = preference;
        preference.setLayoutResource(
                SettingsThemeHelper.isExpressiveTheme(preference.getContext())
                        ? R.layout.homepage_preference_expressive
                        : R.layout.homepage_preference);
    }

    /** Sets whether the icon should be visible */
    public void setIconVisible(boolean visible) {
        mIconVisible = visible;
        if (mIcon != null) {
            mIcon.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    /** Sets the icon padding start */
    public void setIconPaddingStart(int paddingStart) {
        mIconPaddingStart = paddingStart;
        if (mIcon != null && paddingStart >= 0) {
            mIcon.setPaddingRelative(paddingStart, mIcon.getPaddingTop(), mIcon.getPaddingEnd(),
                    mIcon.getPaddingBottom());
        }
    }

    /** Sets the text padding start */
    public void setTextPaddingStart(int paddingStart) {
        mTextPaddingStart = paddingStart;
        if (mText != null && paddingStart >= 0) {
            mText.setPaddingRelative(paddingStart, mText.getPaddingTop(), mText.getPaddingEnd(),
                    mText.getPaddingBottom());
        }
    }

    /** Sets the alert value and view */
    public void setAlert(int value) {
        if (Flags.homepageTileAlert()) {
            mAlertValue = value;
            if (mAlertFrame != null && mAlertUnnumbered != null
                    && mAlertNumberedFrame != null && mAlertNumberText != null) {
                mAlertFrame.setVisibility((value > 0) ? View.VISIBLE : View.GONE);
                // only display number if it's single digit, more than 1
                if (value == 1 || value > 9) {
                    mAlertNumberedFrame.setVisibility(View.GONE);
                    mAlertUnnumbered.setVisibility(View.VISIBLE);
                    mAlertFrame.setContentDescription(mAlertFrame.getResources()
                            .getString(R.string.homepage_unnumbered_alert_description));
                } else if (value > 1) {
                    mAlertUnnumbered.setVisibility(View.GONE);
                    mAlertNumberedFrame.setVisibility(View.VISIBLE);
                    mAlertNumberText.setVisibility(View.VISIBLE);
                    mAlertNumberText.setText(String.valueOf(value));
                    mAlertFrame.setContentDescription(mAlertFrame.getResources()
                            .getString(R.string.homepage_numbered_alert_description, value));
                }
            }
        }
    }

    void onBindViewHolder(PreferenceViewHolder holder) {
        mIcon = holder.findViewById(R.id.icon_frame);
        mText = holder.findViewById(R.id.text_frame);
        mAlertFrame = holder.findViewById(R.id.alert_frame);
        mAlertUnnumbered = holder.findViewById(R.id.alert_unnumbered);
        mAlertNumberedFrame = holder.findViewById(R.id.alert_numbered_frame);
        mAlertNumberText = (TextView) holder.findViewById(R.id.alert_number_fg);
        setIconVisible(mIconVisible);
        setIconPaddingStart(mIconPaddingStart);
        setTextPaddingStart(mTextPaddingStart);
        setAlert(mAlertValue);
        applyExpressiveIconTint(holder);
    }

    private void applyExpressiveIconTint(PreferenceViewHolder holder) {
        View container = holder.findViewById(R.id.homepage_icon_container);
        if (container == null || mPreference == null) {
            return;
        }
        String key = mPreference.getKey();
        if (key == null) {
            key = "";
        }
        Context ctx = container.getContext();
        int bgColorRes;
        int fgColorRes;
        switch (key) {
            case "top_level_custom":
            case "top_level_network":
            case "top_level_connected_devices":
            case "top_level_system":
            case "top_level_about_device":
                bgColorRes = com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorPrimaryContainer;
                fgColorRes = com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorOnPrimaryContainer;
                break;
            case "top_level_apps":
            case "top_level_notifications":
            case "top_level_sound":
            case "top_level_priority_modes":
            case "top_level_communal":
            case "top_level_display":
            case "top_level_wallpaper":
                bgColorRes = com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorTertiaryContainer;
                fgColorRes = com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorOnTertiaryContainer;
                break;
            default:
                bgColorRes = com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorSecondaryContainer;
                fgColorRes = com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorOnSecondaryContainer;
                break;
        }
        container.setBackgroundTintList(ColorStateList.valueOf(ctx.getColor(bgColorRes)));
        View iconView = holder.findViewById(android.R.id.icon);
        if (iconView instanceof ImageView imageView) {
            Drawable drawable = imageView.getDrawable();
            if (drawable instanceof LayerDrawable layerDrawable
                    && layerDrawable.getNumberOfLayers() >= 2
                    && layerDrawable.getDrawable(0) instanceof AdaptiveIconShapeDrawable) {
                Drawable fg = layerDrawable.getDrawable(1);
                if (fg instanceof DrawableWrapper wrapper && wrapper.getDrawable() != null) {
                    fg = wrapper.getDrawable();
                }
                if (fg != null) {
                    Drawable.ConstantState cs = fg.getConstantState();
                    Drawable unwrapped = (cs != null
                            ? cs.newDrawable(ctx.getResources())
                            : fg).mutate();
                    unwrapped.setTintList(null);
                    imageView.setImageDrawable(unwrapped);
                }
            }
            imageView.setImageTintList(ColorStateList.valueOf(ctx.getColor(fgColorRes)));
        }
    }
}
