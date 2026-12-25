package com.mist.freeflow;

import android.app.settings.SettingsEnums;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.custom.CustomEnhancements;
import com.android.settings.homepage.SettingsHomepageActivity;
import com.android.settings.homepage.TopLevelSettings;
import com.android.settings.overlay.FeatureFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Project Elixir Pastel-inspired Settings Home controller:
 * - Warm pastel or dynamic Monet soft-pastel background & cards
 * - Custom Settings pill banner with scalloped cookie chevron badge
 * - Grouped M3 Expressive cards with right-aligned circular pastel icon badges
 * - Floating bottom pill search bar
 */
public final class ElixirHome implements LifecycleEventObserver {

    private static final String KEY_CUSTOM_ENHANCEMENTS = "top_level_custom_enhancements";

    private final SettingsHomepageActivity mActivity;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mRefresh = this::refresh;

    private View mRoot;
    private View mScrollContent;
    private LinearLayout mListContainer;
    private View mSearchPill;
    private TopLevelSettings mFragment;
    private RecyclerView.Adapter<?> mObservedAdapter;

    private int mTopInset;
    private int mBottomInset;

    private final RecyclerView.AdapterDataObserver mAdapterObserver =
            new RecyclerView.AdapterDataObserver() {
                @Override
                public void onChanged() {
                    scheduleRefresh();
                }

                @Override
                public void onItemRangeChanged(int start, int count) {
                    scheduleRefresh();
                }

                @Override
                public void onItemRangeInserted(int start, int count) {
                    scheduleRefresh();
                }

                @Override
                public void onItemRangeRemoved(int start, int count) {
                    scheduleRefresh();
                }
            };

    private final FragmentManager.FragmentLifecycleCallbacks mFragmentCallbacks =
            new FragmentManager.FragmentLifecycleCallbacks() {
                @Override
                public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                    if (f == mFragment) {
                        scheduleRefresh();
                    }
                }
            };

    public ElixirHome(SettingsHomepageActivity activity) {
        mActivity = activity;
    }

    public TopLevelSettings getMainFragment() {
        return mFragment;
    }

    public void init(boolean firstLaunch) {
        mRoot = mActivity.findViewById(R.id.settings_homepage_container);
        mScrollContent = mActivity.findViewById(R.id.elixir_scroll_content);
        mListContainer = mActivity.findViewById(R.id.elixir_list_container);
        mSearchPill = mActivity.findViewById(R.id.elixir_search_pill);

        View banner = mActivity.findViewById(R.id.elixir_custom_banner);
        if (banner != null) {
            banner.setOnClickListener(v ->
                    new SubSettingLauncher(mActivity)
                            .setDestination(CustomEnhancements.class.getName())
                            .setTitleRes(R.string.custom_enhancements_title)
                            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                            .launch());
        }

        if (mSearchPill != null) {
            FeatureFactory.getFeatureFactory()
                    .getSearchFeatureProvider()
                    .initSearchToolbar(mActivity, mSearchPill, SettingsEnums.SETTINGS_HOMEPAGE);
        }

        applyChromePalette();
        attachFragment();
        mActivity.getLifecycle().addObserver(this);
        scheduleRefresh();
    }

    public void onInsets(int top, int bottom) {
        mTopInset = top;
        mBottomInset = bottom;
        if (mScrollContent != null) {
            int padH = ElixirPastelPalette.dp(mActivity, 18f);
            int padTop = top + ElixirPastelPalette.dp(mActivity, 20f);
            int padBottom = bottom + ElixirPastelPalette.dp(mActivity, 108f);
            mScrollContent.setPadding(padH, padTop, padH, padBottom);
        }
        if (mSearchPill != null) {
            ViewGroup.MarginLayoutParams lp =
                    (ViewGroup.MarginLayoutParams) mSearchPill.getLayoutParams();
            lp.bottomMargin = bottom + ElixirPastelPalette.dp(mActivity, 18f);
            mSearchPill.setLayoutParams(lp);
        }
    }

    private void attachFragment() {
        FragmentManager fm = mActivity.getSupportFragmentManager();
        fm.registerFragmentLifecycleCallbacks(mFragmentCallbacks, false);
        Fragment f = fm.findFragmentById(R.id.elixir_all_settings_container);
        if (f instanceof TopLevelSettings) {
            mFragment = (TopLevelSettings) f;
        } else {
            mFragment = new TopLevelSettings();
            fm.beginTransaction().replace(R.id.elixir_all_settings_container, mFragment).commit();
        }
    }

    private void observeAdapter() {
        RecyclerView list = mFragment != null ? mFragment.getListView() : null;
        RecyclerView.Adapter<?> adapter = list != null ? list.getAdapter() : null;
        if (adapter == mObservedAdapter) return;
        unobserveAdapter();
        if (adapter != null) {
            adapter.registerAdapterDataObserver(mAdapterObserver);
            mObservedAdapter = adapter;
        }
    }

    private void unobserveAdapter() {
        if (mObservedAdapter != null) {
            try {
                mObservedAdapter.unregisterAdapterDataObserver(mAdapterObserver);
            } catch (IllegalStateException ignored) {
            }
            mObservedAdapter = null;
        }
    }

    @Override
    public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
        if (event == Lifecycle.Event.ON_RESUME) {
            applyChromePalette();
            scheduleRefresh();
        } else if (event == Lifecycle.Event.ON_DESTROY) {
            mHandler.removeCallbacksAndMessages(null);
            unobserveAdapter();
            mActivity.getSupportFragmentManager()
                    .unregisterFragmentLifecycleCallbacks(mFragmentCallbacks);
        }
    }

    private void applyChromePalette() {
        final ElixirPastelPalette p = ElixirPastelPalette.from(mActivity);
        final float rFull = ElixirPastelPalette.dpf(mActivity, 99f);

        if (mRoot != null) {
            mRoot.setBackgroundColor(p.bg);
        }
        TextView title = mActivity.findViewById(R.id.elixir_title);
        if (title != null) title.setTextColor(p.textPrimary);

        TextView welcome = mActivity.findViewById(R.id.elixir_welcome);
        if (welcome != null) welcome.setTextColor(p.textSecondary);

        View banner = mActivity.findViewById(R.id.elixir_custom_banner);
        if (banner != null) {
            banner.setBackground(ElixirPastelPalette.roundedRect(p.pill, rFull));
        }
        TextView bannerTitle = mActivity.findViewById(R.id.elixir_custom_banner_title);
        if (bannerTitle != null) bannerTitle.setTextColor(p.pillText);
        TextView bannerTagline = mActivity.findViewById(R.id.elixir_custom_banner_tagline);
        if (bannerTagline != null) bannerTagline.setTextColor(p.textSecondary);

        ImageView cookieBg = mActivity.findViewById(R.id.elixir_custom_cookie_bg);
        if (cookieBg != null) cookieBg.setColorFilter(p.accent);
        ImageView cookieChevron = mActivity.findViewById(R.id.elixir_custom_cookie_chevron);
        if (cookieChevron != null) cookieChevron.setColorFilter(p.onAccent);

        if (mSearchPill != null) {
            GradientDrawable searchBg = ElixirPastelPalette.roundedRect(p.pill, rFull);
            searchBg.setStroke(ElixirPastelPalette.dp(mActivity, 1.2f), p.accent);
            mSearchPill.setBackground(searchBg);
        }
        ImageView searchIcon = mActivity.findViewById(R.id.elixir_search_icon);
        if (searchIcon != null) {
            searchIcon.setBackground(ElixirPastelPalette.roundedRect(p.accent, rFull));
            searchIcon.setColorFilter(p.onAccent);
        }
        TextView searchHint = mActivity.findViewById(R.id.elixir_search_hint);
        if (searchHint != null) searchHint.setTextColor(p.pillText);
    }

    private void scheduleRefresh() {
        mHandler.removeCallbacks(mRefresh);
        mHandler.post(mRefresh);
    }

    private void refresh() {
        if (mListContainer == null || mFragment == null || !mFragment.isAdded()
                || mFragment.getPreferenceManager() == null) {
            return;
        }
        PreferenceScreen screen = mFragment.getPreferenceScreen();
        if (screen == null) return;
        observeAdapter();

        List<List<Preference>> groups = collectGroups(screen);
        final ElixirPastelPalette p = ElixirPastelPalette.from(mActivity);
        final float outerR = ElixirPastelPalette.dpf(mActivity, 26f);
        final float innerR = ElixirPastelPalette.dpf(mActivity, 6f);
        final float rFull = ElixirPastelPalette.dpf(mActivity, 99f);
        final int itemGap = ElixirPastelPalette.dp(mActivity, 3f);
        final int groupGap = ElixirPastelPalette.dp(mActivity, 14f);
        final int padH = ElixirPastelPalette.dp(mActivity, 20f);
        final int padV = ElixirPastelPalette.dp(mActivity, 16f);
        final int badgeSize = ElixirPastelPalette.dp(mActivity, 44f);
        final int iconSize = ElixirPastelPalette.dp(mActivity, 22f);

        mListContainer.removeAllViews();
        int globalIndex = 0;

        for (int g = 0; g < groups.size(); g++) {
            List<Preference> items = groups.get(g);
            for (int i = 0; i < items.size(); i++) {
                Preference pref = items.get(i);
                boolean first = (i == 0);
                boolean last = (i == items.size() - 1);

                LinearLayout row = new LinearLayout(mActivity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(padH, padV, ElixirPastelPalette.dp(mActivity, 16f), padV);
                row.setClickable(true);
                row.setFocusable(true);
                row.setBackground(ElixirPastelPalette.groupedCardBg(
                        p.card,
                        first ? outerR : innerR,
                        last ? outerR : innerR));

                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.bottomMargin = last ? groupGap : itemGap;
                row.setLayoutParams(rowLp);

                // Left text column (Title + Summary)
                LinearLayout textCol = new LinearLayout(mActivity);
                textCol.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                colLp.setMarginEnd(ElixirPastelPalette.dp(mActivity, 14f));
                textCol.setLayoutParams(colLp);

                TextView titleTv = new TextView(mActivity);
                titleTv.setText(pref.getTitle());
                titleTv.setTextSize(17f);
                titleTv.setTypeface(null, Typeface.BOLD);
                titleTv.setTextColor(p.textPrimary);
                titleTv.setMaxLines(1);
                titleTv.setEllipsize(TextUtils.TruncateAt.END);
                textCol.addView(titleTv);

                CharSequence summary = pref.getSummary();
                if (!TextUtils.isEmpty(summary)) {
                    TextView sumTv = new TextView(mActivity);
                    sumTv.setText(summary);
                    sumTv.setTextSize(13f);
                    sumTv.setTextColor(p.textSecondary);
                    sumTv.setMaxLines(1);
                    sumTv.setEllipsize(TextUtils.TruncateAt.END);
                    LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    sLp.topMargin = ElixirPastelPalette.dp(mActivity, 3f);
                    sumTv.setLayoutParams(sLp);
                    textCol.addView(sumTv);
                }
                row.addView(textCol);

                // Right circular icon badge (vibrant colored if global vivid icons toggle is ON, else Elixir pastel)
                boolean vividIcons = VividSettingsIcons.isEnabled(mActivity);
                int badgeBg = vividIcons
                        ? VividSettingsIcons.colorForPreference(pref.getKey(), globalIndex)
                        : p.badgeColorForIndex(globalIndex);
                int badgeIconFg = vividIcons ? android.graphics.Color.WHITE : p.pillText;

                FrameLayout badge = new FrameLayout(mActivity);
                badge.setLayoutParams(new LinearLayout.LayoutParams(badgeSize, badgeSize));
                badge.setBackground(ElixirPastelPalette.roundedRect(badgeBg, rFull));

                ImageView iv = new ImageView(mActivity);
                FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams(
                        iconSize, iconSize, Gravity.CENTER);
                iv.setLayoutParams(ivLp);
                Drawable icon = pref.getIcon();
                if (icon != null) {
                    Drawable copy = icon.getConstantState() != null
                            ? icon.getConstantState().newDrawable().mutate()
                            : icon.mutate();
                    copy.setTint(badgeIconFg);
                    iv.setImageDrawable(copy);
                } else {
                    iv.setImageResource(R.drawable.ic_chevron_right_24dp);
                    iv.setColorFilter(badgeIconFg);
                }
                badge.addView(iv);
                row.addView(badge);

                row.setOnClickListener(v -> pref.performClick());
                mListContainer.addView(row);
                globalIndex++;
            }
        }
    }

    private List<List<Preference>> collectGroups(PreferenceScreen screen) {
        List<List<Preference>> groups = new ArrayList<>();
        List<Preference> ungrouped = new ArrayList<>();

        for (int i = 0; i < screen.getPreferenceCount(); i++) {
            Preference p = screen.getPreference(i);
            if (!p.isVisible()) continue;
            if (p instanceof PreferenceGroup group) {
                if (!ungrouped.isEmpty()) {
                    groups.add(new ArrayList<>(ungrouped));
                    ungrouped.clear();
                }
                List<Preference> bucket = new ArrayList<>();
                collectVisibleLeaves(group, bucket);
                if (!bucket.isEmpty()) {
                    groups.add(bucket);
                }
            } else if (includePreference(p)) {
                ungrouped.add(p);
            }
        }
        if (!ungrouped.isEmpty()) {
            groups.add(ungrouped);
        }
        return groups;
    }

    private void collectVisibleLeaves(PreferenceGroup group, List<Preference> out) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference child = group.getPreference(i);
            if (!child.isVisible()) continue;
            if (child instanceof PreferenceGroup sub) {
                collectVisibleLeaves(sub, out);
            } else if (includePreference(child)) {
                out.add(child);
            }
        }
    }

    private boolean includePreference(Preference p) {
        if (TextUtils.isEmpty(p.getTitle())) return false;
        String key = p.getKey();
        if (KEY_CUSTOM_ENHANCEMENTS.equals(key)) return false;
        if (key != null && key.contains("custom_enhancements")) return false;
        return true;
    }
}
