package com.mist.freeflow;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.widget.BannerMessagePreference;
import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.LayoutPreference;
import com.android.settingslib.widget.TopIntroPreference;
import com.android.settingslib.widget.UsageProgressBarPreference;

import java.util.Locale;

/**
 * Global Settings icon style engine.
 * Controlled by Settings.System.custom_settings_vivid_icons:
 *   0 = Stock (native icons without container)
 *   1 = Circle (CustomOS vibrant colored circles with white glyphs)
 *   2 = Square (14dp Bento Hub Monet tonal rounded squares)
 *   3 = Pastel (Project Elixir / dynamic Monet pastel circles)
 */
public final class VividSettingsIcons {

    public static final String SETTING_KEY = "custom_settings_vivid_icons";

    public static final int STYLE_STOCK = 0;
    public static final int STYLE_CIRCLE_VIVID = 1;
    public static final int STYLE_ROUNDED_SQUARE = 2;
    public static final int STYLE_CIRCLE_PASTEL = 3;

    private static final int COLOR_BLUE    = 0xFF1A73E8;
    private static final int COLOR_ORANGE  = 0xFFFB8C00;
    private static final int COLOR_MAGENTA = 0xFFE91E63;
    private static final int COLOR_AMBER   = 0xFFF9AB00;
    private static final int COLOR_GREEN   = 0xFF34A853;
    private static final int COLOR_PURPLE  = 0xFF9334E6;
    private static final int COLOR_CYAN    = 0xFF00ACC1;
    private static final int COLOR_RED     = 0xFFEA4335;

    private static final int[] PALETTE = new int[] {
            COLOR_BLUE, COLOR_ORANGE, COLOR_MAGENTA, COLOR_AMBER,
            COLOR_GREEN, COLOR_PURPLE, COLOR_CYAN, COLOR_RED
    };

    private VividSettingsIcons() {
    }

    public static int getStyle(@Nullable Context context) {
        if (context == null) return STYLE_STOCK;
        int val = Settings.System.getIntForUser(
                context.getContentResolver(),
                SETTING_KEY,
                STYLE_STOCK,
                UserHandle.USER_CURRENT);
        if (val < STYLE_STOCK || val > STYLE_CIRCLE_PASTEL) {
            return STYLE_STOCK;
        }
        return val;
    }

    public static boolean isEnabled(@Nullable Context context) {
        return getStyle(context) != STYLE_STOCK;
    }

    @ColorInt
    public static int colorForPreference(@Nullable String key, int fallbackIndex) {
        if (key != null) {
            String k = key.toLowerCase(Locale.ROOT);
            if (k.contains("network") || k.contains("wifi") || k.contains("bluetooth")
                    || k.contains("connected") || k.contains("sim") || k.contains("vpn")
                    || k.contains("monet") || k.contains("theme") || k.contains("wallpaper")) {
                return COLOR_BLUE;
            }
            if (k.contains("display") || k.contains("bright") || k.contains("lock")
                    || k.contains("screen") || k.contains("doze") || k.contains("night")) {
                return COLOR_ORANGE;
            }
            if (k.contains("sound") || k.contains("volume") || k.contains("vibrat")
                    || k.contains("audio") || k.contains("ring") || k.contains("gesture")
                    || k.contains("status") || k.contains("qs") || k.contains("quick")) {
                return COLOR_MAGENTA;
            }
            if (k.contains("notif") || k.contains("battery") || k.contains("power")
                    || k.contains("charg") || k.contains("zen") || k.contains("mode")) {
                return COLOR_AMBER;
            }
            if (k.contains("app") || k.contains("storage") || k.contains("google")
                    || k.contains("wellbeing") || k.contains("game") || k.contains("backup")) {
                return COLOR_GREEN;
            }
            if (k.contains("security") || k.contains("privacy") || k.contains("account")
                    || k.contains("location") || k.contains("password") || k.contains("biometric")
                    || k.contains("fingerprint") || k.contains("trust")) {
                return COLOR_PURPLE;
            }
            if (k.contains("accessib") || k.contains("system") || k.contains("language")
                    || k.contains("date") || k.contains("update") || k.contains("developer")) {
                return COLOR_CYAN;
            }
            if (k.contains("safety") || k.contains("emerg") || k.contains("about")
                    || k.contains("device_info") || k.contains("misc") || k.contains("reset")) {
                return COLOR_RED;
            }
            return PALETTE[Math.abs(k.hashCode()) % PALETTE.length];
        }
        return PALETTE[Math.abs(fallbackIndex) % PALETTE.length];
    }

    /** Returns {bgColor, fgColor} matching Custom Settings Bento Hub Monet containers. */
    public static int[] monetSquareColors(
            @NonNull Context context, @Nullable String key, int fallbackIndex) {
        boolean dark = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int bucket = key != null ? Math.abs(key.hashCode()) % 3 : Math.abs(fallbackIndex) % 3;
        switch (bucket) {
            case 0:
                return dark
                        ? new int[] {
                                context.getColor(android.R.color.system_accent1_700),
                                context.getColor(android.R.color.system_accent1_100)
                        }
                        : new int[] {
                                context.getColor(android.R.color.system_accent1_100),
                                context.getColor(android.R.color.system_accent1_800)
                        };
            case 1:
                return dark
                        ? new int[] {
                                context.getColor(android.R.color.system_accent2_700),
                                context.getColor(android.R.color.system_accent2_100)
                        }
                        : new int[] {
                                context.getColor(android.R.color.system_accent2_100),
                                context.getColor(android.R.color.system_accent2_800)
                        };
            default:
                return dark
                        ? new int[] {
                                context.getColor(android.R.color.system_accent3_700),
                                context.getColor(android.R.color.system_accent3_100)
                        }
                        : new int[] {
                                context.getColor(android.R.color.system_accent3_100),
                                context.getColor(android.R.color.system_accent3_800)
                        };
        }
    }

    public static void apply(
            @NonNull PreferenceViewHolder holder,
            @Nullable Preference pref,
            int position) {
        if (pref == null) return;
        Context context = pref.getContext();
        int style = getStyle(context);
        if (style == STYLE_STOCK) return;
        if (shouldSkipPreference(pref)) return;

        ImageView iconView = (ImageView) holder.findViewById(android.R.id.icon);
        if (iconView == null || iconView.getVisibility() != android.view.View.VISIBLE) return;
        Drawable current = iconView.getDrawable();
        if (current == null || current instanceof StyledIconDrawable) return;
        if (current instanceof AdaptiveIconDrawable || current instanceof BitmapDrawable) return;

        int bg;
        int fg;
        boolean roundedSquare = false;
        if (style == STYLE_ROUNDED_SQUARE) {
            int[] pair = monetSquareColors(context, pref.getKey(), position);
            bg = pair[0];
            fg = pair[1];
            roundedSquare = true;
        } else if (style == STYLE_CIRCLE_PASTEL) {
            ElixirPastelPalette p = ElixirPastelPalette.from(context);
            bg = p.badgeColorForIndex(position);
            fg = p.pillText;
        } else {
            bg = colorForPreference(pref.getKey(), position);
            fg = Color.WHITE;
        }

        iconView.setImageTintList(null);
        iconView.clearColorFilter();
        iconView.setImageDrawable(
                new StyledIconDrawable(context, current, bg, fg, roundedSquare));
    }

    /**
     * Styles a home-screen icon badge container (used by CustomOsHome and ElixirHome)
     * according to the globally selected icon style (0=Stock, 1=Circle, 2=Square, 3=Pastel).
     */
    public static void applyBadge(
            @NonNull Context context,
            @NonNull FrameLayout badge,
            @NonNull ImageView iv,
            @Nullable Drawable icon,
            @Nullable String key,
            int index,
            @NonNull ElixirPastelPalette pastel,
            @ColorInt int stockTint) {
        final int style = getStyle(context);
        final float rFull = ElixirPastelPalette.dpf(context, 99f);
        final float rSquare = ElixirPastelPalette.dpf(context, 14f);
        final int iconPx = ElixirPastelPalette.dp(context, style == STYLE_STOCK ? 24f : 22f);

        iv.setLayoutParams(new FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER));

        int fg;
        if (style == STYLE_STOCK) {
            badge.setBackground(null);
            fg = stockTint;
        } else if (style == STYLE_ROUNDED_SQUARE) {
            int[] pair = monetSquareColors(context, key, index);
            badge.setBackground(ElixirPastelPalette.roundedRect(pair[0], rSquare));
            fg = pair[1];
        } else if (style == STYLE_CIRCLE_PASTEL) {
            badge.setBackground(ElixirPastelPalette.roundedRect(
                    pastel.badgeColorForIndex(index), rFull));
            fg = pastel.pillText;
        } else {
            badge.setBackground(ElixirPastelPalette.roundedRect(
                    colorForPreference(key, index), rFull));
            fg = Color.WHITE;
        }

        if (icon != null) {
            Drawable copy = icon.getConstantState() != null
                    ? icon.getConstantState().newDrawable().mutate()
                    : icon.mutate();
            copy.setTint(fg);
            iv.setImageDrawable(copy);
        } else {
            iv.setImageResource(R.drawable.ic_chevron_right_24dp);
            iv.setColorFilter(fg);
        }
    }

    private static boolean shouldSkipPreference(Preference pref) {
        if (pref instanceof PreferenceCategory
                || pref instanceof LayoutPreference
                || pref instanceof FooterPreference
                || pref instanceof TopIntroPreference
                || pref instanceof BannerMessagePreference
                || pref instanceof UsageProgressBarPreference) {
            return true;
        }
        String cls = pref.getClass().getSimpleName();
        return cls.contains("AppPreference")
                || cls.contains("UserPreference")
                || cls.contains("VolumeSlider")
                || cls.contains("Header");
    }

    /** 40dp circular or 14dp rounded-square badge with a crisp 20dp centered vector glyph. */
    public static final class StyledIconDrawable extends Drawable {

        private final Paint mBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRectF = new RectF();
        private final Drawable mInner;
        private final int mSizePx;
        private final int mIconPx;
        private final float mCornerRadiusPx;
        private final boolean mRoundedSquare;

        public StyledIconDrawable(
                Context context,
                Drawable inner,
                @ColorInt int bgColor,
                @ColorInt int fgColor,
                boolean roundedSquare) {
            mBgPaint.setColor(bgColor);
            mBgPaint.setStyle(Paint.Style.FILL);
            mSizePx = ElixirPastelPalette.dp(context, 40f);
            mIconPx = ElixirPastelPalette.dp(context, 20f);
            mCornerRadiusPx = ElixirPastelPalette.dpf(context, 14f);
            mRoundedSquare = roundedSquare;
            Drawable copy = inner.getConstantState() != null
                    ? inner.getConstantState().newDrawable().mutate()
                    : inner.mutate();
            copy.setTint(fgColor);
            mInner = copy;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float cx = b.exactCenterX();
            float cy = b.exactCenterY();
            float minDim = Math.min(b.width(), b.height());
            if (mRoundedSquare) {
                float halfBox = minDim * 0.5f;
                mRectF.set(cx - halfBox, cy - halfBox, cx + halfBox, cy + halfBox);
                float corner = Math.min(mCornerRadiusPx, minDim * 0.35f);
                canvas.drawRoundRect(mRectF, corner, corner, mBgPaint);
            } else {
                canvas.drawCircle(cx, cy, minDim * 0.5f, mBgPaint);
            }

            int half = Math.round(Math.min(mIconPx, minDim * 0.525f) * 0.5f);
            mInner.setBounds(
                    Math.round(cx) - half,
                    Math.round(cy) - half,
                    Math.round(cx) + half,
                    Math.round(cy) + half);
            mInner.draw(canvas);
        }

        @Override
        public int getIntrinsicWidth() {
            return mSizePx;
        }

        @Override
        public int getIntrinsicHeight() {
            return mSizePx;
        }

        @Override
        public void setAlpha(int alpha) {
            mBgPaint.setAlpha(alpha);
            mInner.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            // Preserve styled container & glyph contrast.
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
