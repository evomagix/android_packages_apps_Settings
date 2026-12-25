package com.android.settings.display;

import android.app.UiModeManager;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.TextView;

import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.display.darkmode.DarkModeSettingsFragment;
import com.android.settingslib.widget.LayoutPreference;
import com.mist.freeflow.ElixirPastelPalette;

/**
 * Hero Light/Dark visual theme picker card with "Dark theme options" CTA pill button.
 */
public class DisplayThemeHeroController extends BasePreferenceController {

    private final UiModeManager mUiModeManager;
    private LayoutPreference mPreference;

    public DisplayThemeHeroController(Context context, String key) {
        super(context, key);
        mUiModeManager = context.getSystemService(UiModeManager.class);
    }

    @Override
    public int getAvailabilityStatus() {
        return mUiModeManager != null ? AVAILABLE_UNSEARCHABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        if (mPreference == null) return;

        View lightCol = mPreference.findViewById(R.id.display_theme_light_col);
        View darkCol = mPreference.findViewById(R.id.display_theme_dark_col);
        View optionsBtn = mPreference.findViewById(R.id.display_dark_theme_options_btn);

        if (lightCol != null) {
            lightCol.setOnClickListener(v -> {
                if (mUiModeManager != null) {
                    mUiModeManager.setNightModeActivated(false);
                }
            });
        }
        if (darkCol != null) {
            darkCol.setOnClickListener(v -> {
                if (mUiModeManager != null) {
                    mUiModeManager.setNightModeActivated(true);
                }
            });
        }
        if (optionsBtn != null) {
            optionsBtn.setOnClickListener(v ->
                    new SubSettingLauncher(mContext)
                            .setDestination(DarkModeSettingsFragment.class.getName())
                            .setTitleRes(R.string.dark_ui_mode)
                            .setSourceMetricsCategory(SettingsEnums.DISPLAY)
                            .launch());
        }
        updateUi();
    }

    private void updateUi() {
        if (mPreference == null) return;
        final ElixirPastelPalette p = ElixirPastelPalette.from(mContext);
        final boolean isDark = (mContext.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final float r28 = ElixirPastelPalette.dpf(mContext, 28f);
        final float r22 = ElixirPastelPalette.dpf(mContext, 22f);
        final float rFull = ElixirPastelPalette.dpf(mContext, 99f);
        final int activeStroke = ElixirPastelPalette.dp(mContext, 2.5f);
        final int idleStroke = ElixirPastelPalette.dp(mContext, 1f);

        View card = mPreference.findViewById(R.id.display_theme_hero_card);
        if (card != null) card.setBackground(ElixirPastelPalette.roundedRect(p.card, r28));

        TextView title = mPreference.findViewById(R.id.display_theme_card_title);
        if (title != null) title.setTextColor(p.textPrimary);

        View lightPrev = mPreference.findViewById(R.id.display_theme_light_preview);
        if (lightPrev != null) {
            GradientDrawable bg = ElixirPastelPalette.roundedRect(0xFFFFFCF7, r22);
            bg.setStroke(!isDark ? activeStroke : idleStroke, !isDark ? p.accent : p.outline);
            lightPrev.setBackground(bg);
        }

        View darkPrev = mPreference.findViewById(R.id.display_theme_dark_preview);
        if (darkPrev != null) {
            GradientDrawable bg = ElixirPastelPalette.roundedRect(0xFF141312, r22);
            bg.setStroke(isDark ? activeStroke : idleStroke, isDark ? p.accent : p.outline);
            darkPrev.setBackground(bg);
        }

        stylePreviewDot(R.id.display_preview_light_dot, p.accent, rFull);
        stylePreviewDot(R.id.display_preview_light_chip1, p.pill, rFull);
        stylePreviewDot(R.id.display_preview_light_pill2, p.accent, rFull);

        stylePreviewDot(R.id.display_preview_dark_dot, 0xFFB08442, rFull);
        stylePreviewDot(R.id.display_preview_dark_chip1, 0xFF3E3A34, rFull);
        stylePreviewDot(R.id.display_preview_dark_pill2, 0xFFB08442, rFull);

        styleRadio(R.id.display_theme_light_radio, R.id.display_theme_light_label, !isDark, p, rFull);
        styleRadio(R.id.display_theme_dark_radio, R.id.display_theme_dark_label, isDark, p, rFull);

        TextView optionsBtn = mPreference.findViewById(R.id.display_dark_theme_options_btn);
        if (optionsBtn != null) {
            optionsBtn.setBackground(ElixirPastelPalette.roundedRect(p.pill, rFull));
            optionsBtn.setTextColor(p.pillText);
        }
    }

    private void stylePreviewDot(int id, int color, float rFull) {
        View v = mPreference.findViewById(id);
        if (v != null) v.setBackground(ElixirPastelPalette.roundedRect(color, rFull));
    }

    private void styleRadio(int dotId, int labelId, boolean selected,
            ElixirPastelPalette p, float rFull) {
        View dot = mPreference.findViewById(dotId);
        TextView lbl = mPreference.findViewById(labelId);
        if (dot != null) {
            GradientDrawable d = ElixirPastelPalette.roundedRect(
                    selected ? p.accent : 0x00000000, rFull);
            d.setStroke(ElixirPastelPalette.dp(mContext, 1.5f), selected ? p.accent : p.outline);
            dot.setBackground(d);
        }
        if (lbl != null) {
            lbl.setTextColor(selected ? p.textPrimary : p.textSecondary);
            lbl.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        }
    }
}
