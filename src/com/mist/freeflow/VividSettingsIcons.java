package com.mist.freeflow;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.Utils;
import com.android.settingslib.widget.AdaptiveIconShapeDrawable;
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
        if (holder.findViewById(R.id.homepage_icon_container) != null) {
            applyHomepageContainer(holder, pref, position);
            return;
        }
        if (shouldSkipPreference(pref)) return;

        ImageView iconView = (ImageView) holder.findViewById(android.R.id.icon);
        if (iconView == null || iconView.getVisibility() != View.VISIBLE) return;
        Drawable current = iconView.getDrawable();
        if (current == null) return;

        Context context = pref.getContext();
        int style = getStyle(context);

        Drawable raw = current;
        StyledIconDrawable existingStyled = null;
        if (current instanceof StyledIconDrawable styled) {
            existingStyled = styled;
            raw = styled.getOriginalDrawable();
        }

        if (style == STYLE_STOCK) {
            if (existingStyled != null) {
                iconView.setImageDrawable(raw);
            }
            return;
        }

        if (raw == null || raw instanceof AdaptiveIconDrawable || raw instanceof BitmapDrawable) {
            return;
        }

        Drawable glyph = unwrapAdaptiveForeground(raw, context);
        if (glyph == null || glyph instanceof AdaptiveIconDrawable || glyph instanceof BitmapDrawable) {
            return;
        }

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

        if (existingStyled != null && existingStyled.matches(style, bg, fg)) {
            return;
        }

        iconView.clearColorFilter();
        iconView.setImageDrawable(
                new StyledIconDrawable(context, raw, glyph, style, bg, fg, roundedSquare));
    }

    /**
     * Styles a Classic HomepagePreference icon container (R.id.homepage_icon_container)
     * according to the globally selected icon style (0=Stock, 1=Circle, 2=Square, 3=Pastel).
     */
    public static void applyHomepageContainer(
            @NonNull PreferenceViewHolder holder,
            @Nullable Preference pref,
            int position) {
        View container = holder.findViewById(R.id.homepage_icon_container);
        if (container == null || pref == null) return;
        Context ctx = container.getContext();
        String key = pref.getKey();
        int idx = position >= 0 ? position : (key != null ? Math.abs(key.hashCode()) : 0);
        int style = getStyle(ctx);

        View iconObj = holder.findViewById(android.R.id.icon);
        if (!(iconObj instanceof ImageView imageView)) return;

        Drawable current = imageView.getDrawable();
        if (current instanceof StyledIconDrawable styled) {
            current = styled.getOriginalDrawable();
        }
        if (isPhotoOrAvatarIcon(current)) {
            Drawable photo = unwrapPhotoDrawable(current, ctx);
            container.setBackground(null);
            container.setBackgroundTintList(null);
            imageView.clearColorFilter();
            imageView.setImageTintList(null);
            if (photo != null) {
                photo.setTintList(null);
                photo.clearColorFilter();
                imageView.setImageDrawable(photo);
            }
            return;
        }
        Drawable glyph = unwrapAdaptiveForeground(current, ctx);
        if (glyph != null && glyph != imageView.getDrawable()) {
            imageView.setImageDrawable(glyph);
        }

        final float rFull = ElixirPastelPalette.dpf(ctx, 99f);
        final float rSquare = ElixirPastelPalette.dpf(ctx, 14f);

        int fg;
        if (style == STYLE_STOCK) {
            container.setBackground(null);
            container.setBackgroundTintList(null);
            fg = Utils.getColorAttrDefaultColor(ctx, android.R.attr.colorControlNormal);
        } else if (style == STYLE_ROUNDED_SQUARE) {
            int[] pair = monetSquareColors(ctx, key, idx);
            container.setBackgroundTintList(null);
            container.setBackground(ElixirPastelPalette.roundedRect(pair[0], rSquare));
            fg = pair[1];
        } else if (style == STYLE_CIRCLE_PASTEL) {
            ElixirPastelPalette p = ElixirPastelPalette.from(ctx);
            container.setBackgroundTintList(null);
            container.setBackground(ElixirPastelPalette.roundedRect(p.badgeColorForIndex(idx), rFull));
            fg = p.pillText;
        } else {
            container.setBackgroundTintList(null);
            container.setBackground(ElixirPastelPalette.roundedRect(colorForPreference(key, idx), rFull));
            fg = Color.WHITE;
        }

        imageView.clearColorFilter();
        imageView.setImageTintMode(PorterDuff.Mode.SRC_IN);
        imageView.setImageTintList(ColorStateList.valueOf(fg));
    }

    /**
     * Creates an icon view for FreeFlowHome cards that respects the global icon style.
     */
    @NonNull
    public static View createFreeFlowIcon(
            @NonNull Context context,
            @Nullable Drawable icon,
            @Nullable String key,
            int index,
            int sizePx,
            boolean expressive,
            @ColorInt int fallbackBg,
            @ColorInt int fallbackFg) {
        final int style = getStyle(context);
        if (isPhotoOrAvatarIcon(icon)) {
            Drawable photo = unwrapPhotoDrawable(icon, context);
            if (photo != null) {
                ImageView iv = new ImageView(context);
                iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                photo.setTintList(null);
                photo.clearColorFilter();
                iv.setImageDrawable(photo);
                iv.setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        outline.setOval(0, 0, view.getWidth(), view.getHeight());
                    }
                });
                iv.setClipToOutline(true);
                return iv;
            }
        }
        if (style == STYLE_STOCK) {
            return Ui.circleIcon(context, icon, sizePx, expressive, fallbackBg, fallbackFg);
        }

        ImageView iv = new ImageView(context);
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Drawable glyph = unwrapAdaptiveForeground(icon, context);

        final float rFull = ElixirPastelPalette.dpf(context, 99f);
        final float rSquare = ElixirPastelPalette.dpf(context, 14f);
        int bg;
        int fg;
        float radius;
        if (style == STYLE_ROUNDED_SQUARE) {
            int[] pair = monetSquareColors(context, key, index);
            bg = pair[0];
            fg = pair[1];
            radius = rSquare;
        } else if (style == STYLE_CIRCLE_PASTEL) {
            ElixirPastelPalette p = ElixirPastelPalette.from(context);
            bg = p.badgeColorForIndex(index);
            fg = p.pillText;
            radius = rFull;
        } else {
            bg = colorForPreference(key, index);
            fg = Color.WHITE;
            radius = rFull;
        }

        iv.setBackground(ElixirPastelPalette.roundedRect(bg, radius));
        if (glyph != null) {
            glyph.setTintMode(PorterDuff.Mode.SRC_IN);
            glyph.setTint(fg);
            iv.setImageDrawable(glyph);
            iv.setImageTintMode(PorterDuff.Mode.SRC_IN);
            iv.setImageTintList(ColorStateList.valueOf(fg));
        }
        int pad = Math.round(sizePx * 0.24f);
        iv.setPadding(pad, pad, pad, pad);
        return iv;
    }

    @Nullable
    public static Drawable unwrapAdaptiveForeground(@Nullable Drawable drawable, @NonNull Context ctx) {
        Drawable current = drawable;
        for (int depth = 0; depth < 6 && current != null; depth++) {
            if (current instanceof StyledIconDrawable styled) {
                current = styled.getOriginalDrawable();
                continue;
            }
            if (current instanceof AdaptiveIconDrawable aid) {
                Drawable mono = aid.getMonochrome();
                Drawable fg = mono != null ? mono : aid.getForeground();
                if (fg != null) {
                    current = fg;
                    continue;
                }
            } else if (current instanceof LayerDrawable ld) {
                int count = ld.getNumberOfLayers();
                if (count >= 2) {
                    Drawable bgLayer = ld.getDrawable(0);
                    if (bgLayer instanceof AdaptiveIconShapeDrawable
                            || bgLayer instanceof ShapeDrawable
                            || bgLayer instanceof GradientDrawable
                            || bgLayer instanceof ColorDrawable) {
                        current = ld.getDrawable(count - 1);
                        continue;
                    }
                }
                if (count == 1) {
                    current = ld.getDrawable(0);
                    continue;
                }
            } else if (current instanceof DrawableWrapper wrapper && wrapper.getDrawable() != null) {
                current = wrapper.getDrawable();
                continue;
            }
            break;
        }
        if (current != null) {
            Drawable.ConstantState cs = current.getConstantState();
            Drawable copy = (cs != null
                    ? cs.newDrawable(ctx.getResources(), ctx.getTheme())
                    : current).mutate();
            copy.setTintList(null);
            copy.clearColorFilter();
            return copy;
        }
        return null;
    }

    /** Returns true when the drawable is a photographic/bitmap avatar that must never be tinted. */
    public static boolean isPhotoOrAvatarIcon(@Nullable Drawable icon) {
        Drawable cur = icon;
        for (int depth = 0; depth < 4 && cur != null; depth++) {
            if (cur instanceof BitmapDrawable) {
                return true;
            }
            String cls = cur.getClass().getSimpleName();
            if (cls.contains("CircleFramed") || cls.contains("RoundedBitmap")
                    || cls.contains("UserIcon") || cls.contains("Avatar")) {
                return true;
            }
            if (cur instanceof AdaptiveIconDrawable aid && aid.getForeground() != null) {
                cur = aid.getForeground();
                continue;
            }
            if (cur instanceof LayerDrawable ld && ld.getNumberOfLayers() >= 1) {
                cur = ld.getDrawable(ld.getNumberOfLayers() - 1);
                continue;
            }
            if (cur instanceof DrawableWrapper wrapper && wrapper.getDrawable() != null) {
                cur = wrapper.getDrawable();
                continue;
            }
            break;
        }
        return false;
    }

    @Nullable
    private static Drawable unwrapPhotoDrawable(@Nullable Drawable icon, @NonNull Context ctx) {
        Drawable cur = icon;
        for (int depth = 0; depth < 4 && cur != null; depth++) {
            if (cur instanceof BitmapDrawable) {
                break;
            }
            String cls = cur.getClass().getSimpleName();
            if (cls.contains("CircleFramed") || cls.contains("RoundedBitmap")
                    || cls.contains("UserIcon") || cls.contains("Avatar")) {
                break;
            }
            if (cur instanceof AdaptiveIconDrawable aid && aid.getForeground() != null) {
                cur = aid.getForeground();
                continue;
            }
            if (cur instanceof LayerDrawable ld && ld.getNumberOfLayers() >= 1) {
                cur = ld.getDrawable(ld.getNumberOfLayers() - 1);
                continue;
            }
            if (cur instanceof DrawableWrapper wrapper && wrapper.getDrawable() != null) {
                cur = wrapper.getDrawable();
                continue;
            }
            break;
        }
        if (cur == null) return null;
        Drawable.ConstantState cs = cur.getConstantState();
        Drawable copy = (cs != null ? cs.newDrawable(ctx.getResources()) : cur).mutate();
        copy.setTintList(null);
        copy.clearColorFilter();
        return copy;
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
        if (isPhotoOrAvatarIcon(icon)) {
            Drawable photo = unwrapPhotoDrawable(icon, context);
            if (photo != null) {
                badge.setBackground(null);
                iv.setLayoutParams(new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.clearColorFilter();
                iv.setImageTintList(null);
                iv.setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        outline.setOval(0, 0, view.getWidth(), view.getHeight());
                    }
                });
                iv.setClipToOutline(true);
                iv.setImageDrawable(photo);
                return;
            }
        }

        final int style = getStyle(context);
        final float rFull = ElixirPastelPalette.dpf(context, 99f);
        final float rSquare = ElixirPastelPalette.dpf(context, 14f);
        final int iconPx = ElixirPastelPalette.dp(context, style == STYLE_STOCK ? 24f : 22f);

        iv.setClipToOutline(false);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.clearColorFilter();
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

        iv.setImageTintMode(PorterDuff.Mode.SRC_IN);
        iv.setImageTintList(ColorStateList.valueOf(fg));
        if (icon != null) {
            Drawable copy = unwrapAdaptiveForeground(icon, context);
            if (copy != null) {
                copy.setTintMode(PorterDuff.Mode.SRC_IN);
                copy.setTint(fg);
                iv.setImageDrawable(copy);
            }
        } else {
            iv.setImageResource(R.drawable.ic_chevron_right_24dp);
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
        private final Drawable mOriginal;
        private final Drawable mInner;
        private final int mStyle;
        private final int mBgColor;
        private final int mFgColor;
        private final int mSizePx;
        private final int mIconPx;
        private final float mCornerRadiusPx;
        private final boolean mRoundedSquare;

        public StyledIconDrawable(
                Context context,
                Drawable original,
                Drawable inner,
                int style,
                @ColorInt int bgColor,
                @ColorInt int fgColor,
                boolean roundedSquare) {
            mOriginal = original;
            mStyle = style;
            mBgColor = bgColor;
            mFgColor = fgColor;
            mBgPaint.setColor(bgColor);
            mBgPaint.setStyle(Paint.Style.FILL);
            mSizePx = ElixirPastelPalette.dp(context, 40f);
            mIconPx = ElixirPastelPalette.dp(context, 20f);
            mCornerRadiusPx = ElixirPastelPalette.dpf(context, 14f);
            mRoundedSquare = roundedSquare;
            Drawable copy = inner.getConstantState() != null
                    ? inner.getConstantState().newDrawable(
                            context.getResources(), context.getTheme()).mutate()
                    : inner.mutate();
            copy.setTintMode(PorterDuff.Mode.SRC_IN);
            copy.setTint(fgColor);
            mInner = copy;
        }

        @NonNull
        public Drawable getOriginalDrawable() {
            return mOriginal;
        }

        public boolean matches(int style, @ColorInt int bgColor, @ColorInt int fgColor) {
            return mStyle == style && mBgColor == bgColor && mFgColor == fgColor;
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
