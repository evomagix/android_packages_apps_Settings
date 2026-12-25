package com.mist.freeflow;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.TypedValue;

import androidx.annotation.ColorInt;

/**
 * Unified Project Elixir Pastel & Monet Soft Pastel palette used across
 * ElixirHome and the redesigned Battery, Storage, Sound and Display screens.
 */
public final class ElixirPastelPalette {

    /** 1 = Project Elixir warm pastel tones (default), 0 = Dynamic Monet soft pastel. */
    public static final String SETTING_PASTEL_WARM = "custom_elixir_pastel_warm";

    public final boolean isDark;
    public final boolean isWarmPastel;

    @ColorInt public final int bg;
    @ColorInt public final int card;
    @ColorInt public final int cardSubtle;
    @ColorInt public final int pill;
    @ColorInt public final int pillText;
    @ColorInt public final int pillAlt1;
    @ColorInt public final int pillAlt2;
    @ColorInt public final int accent;
    @ColorInt public final int onAccent;
    @ColorInt public final int accentTrack;
    @ColorInt public final int textPrimary;
    @ColorInt public final int textSecondary;
    @ColorInt public final int outline;
    @ColorInt public final int contourLine;

    private ElixirPastelPalette(
            boolean isDark,
            boolean isWarmPastel,
            int bg,
            int card,
            int cardSubtle,
            int pill,
            int pillText,
            int pillAlt1,
            int pillAlt2,
            int accent,
            int onAccent,
            int accentTrack,
            int textPrimary,
            int textSecondary,
            int outline,
            int contourLine) {
        this.isDark = isDark;
        this.isWarmPastel = isWarmPastel;
        this.bg = bg;
        this.card = card;
        this.cardSubtle = cardSubtle;
        this.pill = pill;
        this.pillText = pillText;
        this.pillAlt1 = pillAlt1;
        this.pillAlt2 = pillAlt2;
        this.accent = accent;
        this.onAccent = onAccent;
        this.accentTrack = accentTrack;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.outline = outline;
        this.contourLine = contourLine;
    }

    public static boolean isWarmPastelEnabled(Context context) {
        return Settings.System.getIntForUser(
                context.getContentResolver(),
                SETTING_PASTEL_WARM,
                1,
                UserHandle.USER_CURRENT) != 0;
    }

    public static ElixirPastelPalette from(Context context) {
        boolean dark = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        boolean warm = isWarmPastelEnabled(context);

        if (warm) {
            if (!dark) {
                return new ElixirPastelPalette(
                        false, true,
                        0xFFF7EFE3, // bg: warm cream pastel
                        0xFFFFFCF7, // card: crisp soft white
                        0xFFF9F1E4, // cardSubtle: warm subtle inner card
                        0xFFF7DCB0, // pill: warm amber pastel pill
                        0xFF422C0A, // pillText
                        0xFFF2DEC2, // pillAlt1: sand peach icon circle
                        0xFFF7D7CA, // pillAlt2: soft rose pastel icon circle
                        0xFF835B23, // accent: rich warm amber-bronze
                        0xFFFFFFFF, // onAccent
                        0xFFF6DFB8, // accentTrack
                        0xFF231B12, // textPrimary
                        0xFF6B5C4B, // textSecondary
                        0xFFE5D2B5, // outline
                        0x18835B23  // contourLine
                );
            } else {
                return new ElixirPastelPalette(
                        true, true,
                        0xFF16130F, // bg: deep warm charcoal
                        0xFF221D17, // card: elevated warm dark card
                        0xFF2C251D, // cardSubtle
                        0xFF543F20, // pill: muted warm amber dark pill
                        0xFFFCE2BA, // pillText
                        0xFF433626, // pillAlt1
                        0xFF4D3430, // pillAlt2
                        0xFFE6BA7A, // accent: luminous pastel gold
                        0xFF2A1C05, // onAccent
                        0xFF3A2F20, // accentTrack
                        0xFFF5ECE2, // textPrimary
                        0xFFC0B09D, // textSecondary
                        0xFF4D3F2E, // outline
                        0x20E6BA7A  // contourLine
                );
            }
        }

        // Dynamic Monet Soft Pastel mode
        int a1_100 = context.getColor(android.R.color.system_accent1_100);
        int a1_200 = context.getColor(android.R.color.system_accent1_200);
        int a1_600 = context.getColor(android.R.color.system_accent1_600);
        int a1_700 = context.getColor(android.R.color.system_accent1_700);
        int a1_800 = context.getColor(android.R.color.system_accent1_800);
        int a2_100 = context.getColor(android.R.color.system_accent2_100);
        int a2_700 = context.getColor(android.R.color.system_accent2_700);
        int a3_100 = context.getColor(android.R.color.system_accent3_100);
        int a3_700 = context.getColor(android.R.color.system_accent3_700);
        int n1_50  = context.getColor(android.R.color.system_neutral1_50);
        int n1_100 = context.getColor(android.R.color.system_neutral1_100);
        int n1_800 = context.getColor(android.R.color.system_neutral1_800);
        int n1_900 = context.getColor(android.R.color.system_neutral1_900);

        if (!dark) {
            int bg = blend(n1_50, a1_100, 0.25f);
            int card = Color.WHITE;
            int cardSubtle = blend(Color.WHITE, a1_100, 0.35f);
            int pill = blend(a1_100, a1_200, 0.35f);
            return new ElixirPastelPalette(
                    false, false,
                    bg, card, cardSubtle,
                    pill, a1_800,
                    blend(a2_100, Color.WHITE, 0.15f),
                    blend(a3_100, Color.WHITE, 0.15f),
                    a1_600, Color.WHITE,
                    a1_100,
                    0xFF1C1B1F, 0xFF5D5B63,
                    blend(a1_200, n1_100, 0.4f),
                    withAlpha(a1_600, 0.10f)
            );
        } else {
            int bg = blend(n1_900, a1_800, 0.14f);
            int card = blend(n1_800, a1_800, 0.12f);
            int cardSubtle = blend(card, a1_700, 0.22f);
            return new ElixirPastelPalette(
                    true, false,
                    bg, card, cardSubtle,
                    a1_700, a1_100,
                    a2_700, a3_700,
                    a1_200, a1_800,
                    blend(card, a1_700, 0.45f),
                    0xFFF2EFF4, 0xFFC5C0CB,
                    blend(a1_700, n1_800, 0.5f),
                    withAlpha(a1_200, 0.12f)
            );
        }
    }

    public int badgeColorForIndex(int index) {
        switch (Math.abs(index) % 3) {
            case 0: return pillAlt1;
            case 1: return pill;
            default: return pillAlt2;
        }
    }

    public static int dp(Context context, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics()));
    }

    public static float dpf(Context context, float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }

    public static GradientDrawable roundedRect(int fillColor, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable groupedCardBg(
            int fillColor, float topRadiusPx, float bottomRadiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setCornerRadii(new float[] {
                topRadiusPx, topRadiusPx, topRadiusPx, topRadiusPx,
                bottomRadiusPx, bottomRadiusPx, bottomRadiusPx, bottomRadiusPx
        });
        return d;
    }

    public static int blend(@ColorInt int a, @ColorInt int b, float ratio) {
        float inv = 1f - ratio;
        int r = Math.round(Color.red(a) * inv + Color.red(b) * ratio);
        int g = Math.round(Color.green(a) * inv + Color.green(b) * ratio);
        int bl = Math.round(Color.blue(a) * inv + Color.blue(b) * ratio);
        return Color.rgb(r, g, bl);
    }

    public static int withAlpha(@ColorInt int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(255 * alpha)));
        return (color & 0x00FFFFFF) | (a << 24);
    }
}
