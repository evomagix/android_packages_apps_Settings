package com.mist.freeflow;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;
import android.provider.Settings;
import android.widget.ImageView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;

import com.android.settingslib.widget.BannerMessagePreference;
import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.LayoutPreference;
import com.android.settingslib.widget.TopIntroPreference;
import com.android.settingslib.widget.UsageProgressBarPreference;

import java.util.Locale;

/**
 * Global toggleable vivid circular icon renderer matching the CustomOS FreeFlow hub aesthetic.
 * Controlled by Settings.System.custom_settings_vivid_icons (0 = off, 1 = on).
 */
public final class VividSettingsIcons {

    public static final String SETTING_KEY = "custom_settings_vivid_icons";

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

    public static boolean isEnabled(Context context) {
        if (context == null) return false;
        return Settings.System.getIntForUser(
                context.getContentResolver(),
                SETTING_KEY,
                0,
                UserHandle.USER_CURRENT) != 0;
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

    public static void apply(
            @NonNull PreferenceViewHolder holder,
            @Nullable Preference pref,
            int position) {
        if (pref == null) return;
        Context context = pref.getContext();
        if (!isEnabled(context)) return;
        if (shouldSkipPreference(pref)) return;

        ImageView iconView = (ImageView) holder.findViewById(android.R.id.icon);
        if (iconView == null || iconView.getVisibility() != android.view.View.VISIBLE) return;
        Drawable current = iconView.getDrawable();
        if (current == null || current instanceof VividCircleDrawable) return;
        if (current instanceof AdaptiveIconDrawable || current instanceof BitmapDrawable) return;

        int bg = colorForPreference(pref.getKey(), position);
        iconView.setImageTintList(null);
        iconView.clearColorFilter();
        iconView.setImageDrawable(new VividCircleDrawable(context, current, bg));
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

    /** 40dp vibrant circular badge with a crisp 20dp white vector icon centered inside. */
    public static final class VividCircleDrawable extends Drawable {

        private final Paint mCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Drawable mInner;
        private final int mSizePx;
        private final int mIconPx;

        public VividCircleDrawable(Context context, Drawable inner, @ColorInt int bgColor) {
            mCirclePaint.setColor(bgColor);
            mCirclePaint.setStyle(Paint.Style.FILL);
            mSizePx = ElixirPastelPalette.dp(context, 40f);
            mIconPx = ElixirPastelPalette.dp(context, 20f);
            Drawable copy = inner.getConstantState() != null
                    ? inner.getConstantState().newDrawable().mutate()
                    : inner.mutate();
            copy.setTint(Color.WHITE);
            mInner = copy;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float cx = b.exactCenterX();
            float cy = b.exactCenterY();
            float r = Math.min(b.width(), b.height()) * 0.5f;
            canvas.drawCircle(cx, cy, r, mCirclePaint);

            int half = Math.round(Math.min(mIconPx, r * 1.05f) * 0.5f);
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
            mCirclePaint.setAlpha(alpha);
            mInner.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            // Keep vivid circle & white glyph untouched by theme tints.
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
