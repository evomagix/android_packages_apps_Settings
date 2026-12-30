package com.mist.freeflow;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.settings.SettingsEnums;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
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
import android.content.Intent;
import com.android.settings.homepage.SettingsHomepageActivity;
import com.android.settings.homepage.TopLevelSettings;
import com.android.settings.overlay.FeatureFactory;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * 4th Settings Home Style ("CustomOS"):
 * Mirrors the CustomOS FreeFlow Hub aesthetic — rotating scalloped cookie hero card
 * at top (opens Custom Settings) + crisp list with vibrant circular colored icons on the left.
 */
public final class CustomOsHome implements LifecycleEventObserver {

    private static final String KEY_CUSTOM_ENHANCEMENTS = "top_level_custom_enhancements";

    private static WeakReference<CustomOsHome> sActiveInstance;

    public static void notifyAccountTileUpdated() {
        WeakReference<CustomOsHome> ref = sActiveInstance;
        CustomOsHome home = ref != null ? ref.get() : null;
        if (home != null && !home.mActivity.isDestroyed()) {
            home.scheduleRefresh();
        }
    }

    private final SettingsHomepageActivity mActivity;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mRefresh = this::refresh;

    private View mRoot;
    private View mScrollContent;
    private LinearLayout mListContainer;
    private TopLevelSettings mFragment;
    private RecyclerView.Adapter<?> mObservedAdapter;
    private ObjectAnimator mCookieAnimator;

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
                        mHandler.postDelayed(mRefresh, 400);
                        mHandler.postDelayed(mRefresh, 1200);
                        mHandler.postDelayed(mRefresh, 2500);
                    }
                }
            };

    public CustomOsHome(SettingsHomepageActivity activity) {
        mActivity = activity;
    }

    public TopLevelSettings getMainFragment() {
        return mFragment;
    }

    public void init(boolean firstLaunch) {
        sActiveInstance = new WeakReference<>(this);
        mRoot = mActivity.findViewById(R.id.settings_homepage_container);
        mScrollContent = mActivity.findViewById(R.id.customos_scroll_content);
        mListContainer = mActivity.findViewById(R.id.customos_list_container);

        View heroCard = mActivity.findViewById(R.id.customos_hero_card);
        if (heroCard != null) {
            heroCard.setOnClickListener(v -> {
                try {
                    mActivity.startActivity(new Intent("org.custom.settings.CUSTOM_ENHANCEMENTS")
                            .setPackage("com.customos.settings"));
                } catch (Exception ignored) {
                }
            });
        }

        View searchBtn = mActivity.findViewById(R.id.customos_home_search_btn);
        if (searchBtn != null) {
            FeatureFactory.getFeatureFactory()
                    .getSearchFeatureProvider()
                    .initSearchToolbar(mActivity, searchBtn, SettingsEnums.SETTINGS_HOMEPAGE);
        }

        View cookie = mActivity.findViewById(R.id.customos_hero_cookie);
        if (cookie != null && ValueAnimator.areAnimatorsEnabled()) {
            mCookieAnimator = ObjectAnimator.ofFloat(cookie, View.ROTATION, 0f, 360f);
            mCookieAnimator.setDuration(28000L);
            mCookieAnimator.setRepeatCount(ValueAnimator.INFINITE);
            mCookieAnimator.setInterpolator(new LinearInterpolator());
            mCookieAnimator.start();
        }

        applyChrome();
        attachFragment();
        mActivity.getLifecycle().addObserver(this);
        scheduleRefresh();
    }

    public void onInsets(int top, int bottom) {
        View scroll = mActivity.findViewById(R.id.customos_scroll);
        if (scroll != null) {
            scroll.setPadding(0, top, 0, 0);
        }
        if (mScrollContent != null) {
            int padH = ElixirPastelPalette.dp(mActivity, 18f);
            int padTop = ElixirPastelPalette.dp(mActivity, 16f);
            int padBottom = bottom + ElixirPastelPalette.dp(mActivity, 32f);
            mScrollContent.setPadding(padH, padTop, padH, padBottom);
        }
    }

    private void attachFragment() {
        FragmentManager fm = mActivity.getSupportFragmentManager();
        fm.registerFragmentLifecycleCallbacks(mFragmentCallbacks, false);
        Fragment f = fm.findFragmentById(R.id.customos_all_settings_container);
        if (f instanceof TopLevelSettings) {
            mFragment = (TopLevelSettings) f;
        } else {
            mFragment = new TopLevelSettings();
            fm.beginTransaction()
                    .replace(R.id.customos_all_settings_container, mFragment)
                    .commit();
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
            applyChrome();
            scheduleRefresh();
            if (mCookieAnimator != null && mCookieAnimator.isPaused()) {
                mCookieAnimator.resume();
            }
        } else if (event == Lifecycle.Event.ON_PAUSE) {
            if (mCookieAnimator != null && mCookieAnimator.isRunning()) {
                mCookieAnimator.pause();
            }
        } else if (event == Lifecycle.Event.ON_DESTROY) {
            if (sActiveInstance != null && sActiveInstance.get() == this) {
                sActiveInstance = null;
            }
            mHandler.removeCallbacksAndMessages(null);
            if (mCookieAnimator != null) {
                mCookieAnimator.cancel();
                mCookieAnimator = null;
            }
            unobserveAdapter();
            mActivity.getSupportFragmentManager()
                    .unregisterFragmentLifecycleCallbacks(mFragmentCallbacks);
        }
    }

    private void applyChrome() {
        final boolean dark = (mActivity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final int a1_100 = mActivity.getColor(android.R.color.system_accent1_100);
        final int a1_700 = mActivity.getColor(android.R.color.system_accent1_700);
        final int a2_200 = mActivity.getColor(android.R.color.system_accent2_200);
        final int a2_800 = mActivity.getColor(android.R.color.system_accent2_800);
        final int n1_50  = mActivity.getColor(android.R.color.system_neutral1_50);
        final int n1_900 = mActivity.getColor(android.R.color.system_neutral1_900);

        final int bg = dark ? 0xFF121212 : n1_50;
        final int heroBg = dark
                ? ElixirPastelPalette.blend(0xFF4A3D3C, a2_800, 0.35f)
                : ElixirPastelPalette.blend(a1_100, Color.WHITE, 0.35f);
        final int heroFg = dark ? 0xFFF5ECEB : 0xFF23191A;
        final int heroSub = dark ? 0xFFCDBFB9 : 0xFF5D4D4A;
        final int cookieTint = dark
                ? ElixirPastelPalette.blend(a2_200, Color.WHITE, 0.20f)
                : a1_700;
        final int emblemTint = dark ? 0xFF4A3D3C : Color.WHITE;

        final float r28 = ElixirPastelPalette.dpf(mActivity, 28f);
        final float rFull = ElixirPastelPalette.dpf(mActivity, 99f);

        if (mRoot != null) mRoot.setBackgroundColor(bg);

        TextView title = mActivity.findViewById(R.id.customos_home_title);
        if (title != null) title.setTextColor(dark ? Color.WHITE : 0xFF1C1B1F);

        ImageView searchBtn = mActivity.findViewById(R.id.customos_home_search_btn);
        if (searchBtn != null) {
            searchBtn.setBackground(ElixirPastelPalette.roundedRect(
                    dark ? 0xFF232325 : 0xFFEAE7EE, rFull));
            searchBtn.setColorFilter(dark ? Color.WHITE : 0xFF1C1B1F);
        }

        View heroCard = mActivity.findViewById(R.id.customos_hero_card);
        if (heroCard != null) heroCard.setBackground(ElixirPastelPalette.roundedRect(heroBg, r28));

        TextView kicker = mActivity.findViewById(R.id.customos_hero_kicker);
        if (kicker != null) kicker.setTextColor(heroSub);
        TextView brand = mActivity.findViewById(R.id.customos_hero_brand);
        if (brand != null) brand.setTextColor(heroFg);
        TextView sub = mActivity.findViewById(R.id.customos_hero_sub);
        if (sub != null) sub.setTextColor(heroSub);

        ImageView cookie = mActivity.findViewById(R.id.customos_hero_cookie);
        if (cookie != null) cookie.setColorFilter(cookieTint);
        ImageView emblem = mActivity.findViewById(R.id.customos_hero_emblem);
        if (emblem != null) emblem.setColorFilter(emblemTint);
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

        final boolean dark = (mActivity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final ElixirPastelPalette pastel = ElixirPastelPalette.from(mActivity);
        final int cardBg = dark ? 0xFF1E1E20 : Color.WHITE;
        final int titleColor = dark ? 0xFFF3F3F5 : 0xFF1C1B1F;
        final int subColor = dark ? 0xFFB0B0B6 : 0xFF5F5D64;

        final float outerR = ElixirPastelPalette.dpf(mActivity, 24f);
        final float innerR = ElixirPastelPalette.dpf(mActivity, 6f);
        final int itemGap = ElixirPastelPalette.dp(mActivity, 3f);
        final int groupGap = ElixirPastelPalette.dp(mActivity, 14f);
        final int padH = ElixirPastelPalette.dp(mActivity, 16f);
        final int padV = ElixirPastelPalette.dp(mActivity, 15f);
        final int badgeSize = ElixirPastelPalette.dp(mActivity, 44f);

        List<List<Preference>> groups = collectGroups(screen);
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
                row.setPadding(padH, padV, padH, padV);
                row.setClickable(true);
                row.setFocusable(true);
                row.setBackground(ElixirPastelPalette.groupedCardBg(
                        cardBg,
                        first ? outerR : innerR,
                        last ? outerR : innerR));

                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.bottomMargin = last ? groupGap : itemGap;
                row.setLayoutParams(rowLp);

                // Left icon badge following global Settings icon style
                FrameLayout badge = new FrameLayout(mActivity);
                LinearLayout.LayoutParams badgeLp =
                        new LinearLayout.LayoutParams(badgeSize, badgeSize);
                badgeLp.setMarginEnd(ElixirPastelPalette.dp(mActivity, 16f));
                badge.setLayoutParams(badgeLp);

                ImageView iv = new ImageView(mActivity);
                VividSettingsIcons.applyBadge(
                        mActivity, badge, iv, pref.getIcon(), pref.getKey(),
                        globalIndex, pastel, titleColor);
                badge.addView(iv);
                row.addView(badge);

                // Right text column
                LinearLayout textCol = new LinearLayout(mActivity);
                textCol.setOrientation(LinearLayout.VERTICAL);
                textCol.setLayoutParams(new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView titleTv = new TextView(mActivity);
                titleTv.setText(pref.getTitle());
                titleTv.setTextSize(17f);
                titleTv.setTypeface(null, Typeface.BOLD);
                titleTv.setTextColor(titleColor);
                titleTv.setMaxLines(1);
                titleTv.setEllipsize(TextUtils.TruncateAt.END);
                textCol.addView(titleTv);

                CharSequence summary = pref.getSummary();
                if (!TextUtils.isEmpty(summary)) {
                    TextView sumTv = new TextView(mActivity);
                    sumTv.setText(summary);
                    sumTv.setTextSize(13f);
                    sumTv.setTextColor(subColor);
                    sumTv.setMaxLines(2);
                    sumTv.setEllipsize(TextUtils.TruncateAt.END);
                    LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    sLp.topMargin = ElixirPastelPalette.dp(mActivity, 2f);
                    sumTv.setLayoutParams(sLp);
                    textCol.addView(sumTv);
                }
                row.addView(textCol);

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
                if (!bucket.isEmpty()) groups.add(bucket);
            } else if (includePreference(p)) {
                ungrouped.add(p);
            }
        }
        if (!ungrouped.isEmpty()) groups.add(ungrouped);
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
