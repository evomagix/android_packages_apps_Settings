/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.settings.deviceinfo.storage;

import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.UserHandle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.utils.ThreadUtils;
import com.android.settingslib.widget.LayoutPreference;
import com.mist.freeflow.ElixirPastelPalette;

import java.io.File;
import java.io.IOException;

/**
 * Shows Expressive Hero storage summary card and progress bar.
 */
public class StorageUsageProgressBarPreferenceController extends BasePreferenceController {

    private static final String TAG = "StorageProgressCtrl";

    private final StorageStatsManager mStorageStatsManager;
    @VisibleForTesting
    long mUsedBytes;
    @VisibleForTesting
    long mTotalBytes;
    private LayoutPreference mHeroPreference;
    private StorageEntry mStorageEntry;
    boolean mIsUpdateStateFromSelectedStorageEntry;
    private StorageCacheHelper mStorageCacheHelper;

    public StorageUsageProgressBarPreferenceController(Context context, String key) {
        super(context, key);

        mStorageStatsManager = context.getSystemService(StorageStatsManager.class);
        mStorageCacheHelper = new StorageCacheHelper(context, UserHandle.myUserId());
    }

    /** Set StorageEntry to display. */
    public void setSelectedStorageEntry(StorageEntry storageEntry) {
        mStorageEntry = storageEntry;
        getStorageStatsAndUpdateUi();
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE_UNSEARCHABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        mHeroPreference = screen.findPreference(getPreferenceKey());
        if (mHeroPreference != null) {
            bindHeroCard();
        }
    }

    private void getStorageStatsAndUpdateUi() {
        if (mStorageEntry != null && mStorageEntry.isMounted() && mStorageEntry.isPrivate()) {
            StorageCacheHelper.StorageCache cachedData = mStorageCacheHelper.retrieveCachedSize();
            mTotalBytes = cachedData.totalSize;
            mUsedBytes = cachedData.totalUsedSize;
            mIsUpdateStateFromSelectedStorageEntry = true;
            updateState(mHeroPreference);
        }
        ThreadUtils.postOnBackgroundThread(() -> {
            try {
                if (mStorageEntry == null || !mStorageEntry.isMounted()) {
                    throw new IOException();
                }

                if (mStorageEntry.isPrivate()) {
                    mTotalBytes = mStorageStatsManager.getTotalBytes(mStorageEntry.getFsUuid());
                    mUsedBytes = mTotalBytes
                            - mStorageStatsManager.getFreeBytes(mStorageEntry.getFsUuid());
                } else {
                    final File rootFile = mStorageEntry.getPath();
                    if (rootFile == null) {
                        Log.d(TAG, "Mounted public storage has null root path: " + mStorageEntry);
                        throw new IOException();
                    }
                    mTotalBytes = rootFile.getTotalSpace();
                    mUsedBytes = mTotalBytes - rootFile.getFreeSpace();
                }
            } catch (IOException e) {
                mTotalBytes = 0;
                mUsedBytes = 0;
            }

            if (mHeroPreference == null) {
                return;
            }
            mIsUpdateStateFromSelectedStorageEntry = true;
            ThreadUtils.postOnMainThread(() -> updateState(mHeroPreference));
        });
    }

    @Override
    public void updateState(Preference preference) {
        if (!mIsUpdateStateFromSelectedStorageEntry) {
            return;
        }
        mIsUpdateStateFromSelectedStorageEntry = false;
        bindHeroCard();
    }

    private void bindHeroCard() {
        if (mHeroPreference == null) return;

        final ElixirPastelPalette p = ElixirPastelPalette.from(mContext);
        final float r28 = ElixirPastelPalette.dpf(mContext, 28f);
        final float rFull = ElixirPastelPalette.dpf(mContext, 99f);

        View card = mHeroPreference.findViewById(R.id.storage_hero_card);
        if (card != null) {
            card.setBackground(ElixirPastelPalette.roundedRect(p.card, r28));
        }

        final long freeBytes = Math.max(0L, mTotalBytes - mUsedBytes);
        final int percent = mTotalBytes > 0
                ? (int) Math.max(0, Math.min(100, Math.round((mUsedBytes * 100.0) / mTotalBytes)))
                : 0;
        final CharSequence usedRaw = StorageUtils.getStorageSizeLabel(mContext, mUsedBytes);
        final CharSequence totalRaw = StorageUtils.getStorageSizeLabel(mContext, mTotalBytes);
        final CharSequence freeRaw = StorageUtils.getStorageSizeLabel(mContext, freeBytes);
        final String usedText = usedRaw != null ? usedRaw.toString() : "0 B";
        final String totalText = totalRaw != null ? totalRaw.toString() : "0 B";
        final String freeText = freeRaw != null ? freeRaw.toString() : "0 B";

        TextView usedBig = mHeroPreference.findViewById(R.id.storage_hero_used_big);
        if (usedBig != null) {
            usedBig.setText(usedText);
            usedBig.setTextColor(p.textPrimary);
        }

        TextView totalSub = mHeroPreference.findViewById(R.id.storage_hero_total_sub);
        if (totalSub != null) {
            totalSub.setText(mContext.getString(R.string.storage_hero_used_of, totalText));
            totalSub.setTextColor(p.textSecondary);
        }

        TextView percentPill = mHeroPreference.findViewById(R.id.storage_hero_percent_pill);
        if (percentPill != null) {
            percentPill.setText(percent + "%");
            percentPill.setTextColor(p.pillText);
            percentPill.setBackground(ElixirPastelPalette.roundedRect(p.pill, rFull));
        }

        final boolean isDark = (mContext.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final int colorApps = Color.parseColor(isDark ? "#818CF8" : "#4F46E5");
        final int colorMedia = Color.parseColor(isDark ? "#F472B6" : "#DB2777");
        final int colorDocs = Color.parseColor(isDark ? "#FBBF24" : "#D97706");
        final int colorSys = Color.parseColor(isDark ? "#2DD4BF" : "#0D9488");

        SegmentedStorageBarView segBar =
                mHeroPreference.findViewById(R.id.storage_hero_segmented_bar);
        if (segBar != null) {
            segBar.setTrackColor(p.accentTrack);
            final List<SegmentedStorageBarView.Segment> segments = new ArrayList<>();
            if (mTotalBytes > 0) {
                StorageCacheHelper.StorageCache cached = mStorageCacheHelper != null
                        ? mStorageCacheHelper.retrieveCachedSize() : null;
                long appsBytes = cached != null
                        ? Math.max(0L, cached.allAppsExceptGamesSize + cached.gamesSize) : 0L;
                long mediaBytes = cached != null
                        ? Math.max(0L, cached.imagesSize + cached.videosSize) : 0L;
                long docsBytes = cached != null
                        ? Math.max(0L, cached.audioSize + cached.documentsSize) : 0L;
                long knownBreakdown = appsBytes + mediaBytes + docsBytes;
                if (knownBreakdown > 0L && knownBreakdown <= mUsedBytes) {
                    long sysBytes = Math.max(0L, mUsedBytes - knownBreakdown);
                    segments.add(new SegmentedStorageBarView.Segment(
                            (float) appsBytes / mTotalBytes, colorApps));
                    segments.add(new SegmentedStorageBarView.Segment(
                            (float) mediaBytes / mTotalBytes, colorMedia));
                    segments.add(new SegmentedStorageBarView.Segment(
                            (float) docsBytes / mTotalBytes, colorDocs));
                    segments.add(new SegmentedStorageBarView.Segment(
                            (float) sysBytes / mTotalBytes, colorSys));
                } else if (mUsedBytes > 0L) {
                    segments.add(new SegmentedStorageBarView.Segment(
                            (float) mUsedBytes / mTotalBytes, p.accent));
                }
            }
            segBar.setSegments(segments);
        }

        final boolean isEs = Locale.getDefault().getLanguage().equalsIgnoreCase("es");
        bindLegendItem(R.id.storage_legend_apps_dot, R.id.storage_legend_apps_label,
                colorApps, "Apps", p.textSecondary, rFull);
        bindLegendItem(R.id.storage_legend_media_dot, R.id.storage_legend_media_label,
                colorMedia, isEs ? "Fotos/Vídeo" : "Media", p.textSecondary, rFull);
        bindLegendItem(R.id.storage_legend_docs_dot, R.id.storage_legend_docs_label,
                colorDocs, isEs ? "Audio/Docs" : "Audio/Docs", p.textSecondary, rFull);
        bindLegendItem(R.id.storage_legend_sys_dot, R.id.storage_legend_sys_label,
                colorSys, isEs ? "Sistema" : "System", p.textSecondary, rFull);

        View usedDot = mHeroPreference.findViewById(R.id.storage_hero_used_dot);
        if (usedDot != null) usedDot.setBackground(ElixirPastelPalette.roundedRect(p.accent, rFull));
        View freeDot = mHeroPreference.findViewById(R.id.storage_hero_free_dot);
        if (freeDot != null) freeDot.setBackground(ElixirPastelPalette.roundedRect(p.pill, rFull));

        TextView usedLbl = mHeroPreference.findViewById(R.id.storage_hero_used_label);
        if (usedLbl != null) {
            usedLbl.setText(mContext.getString(R.string.storage_hero_used_dot, usedText));
            usedLbl.setTextColor(p.textSecondary);
        }
        TextView freeLbl = mHeroPreference.findViewById(R.id.storage_hero_free_label);
        if (freeLbl != null) {
            freeLbl.setText(mContext.getString(R.string.storage_hero_free_dot, freeText));
            freeLbl.setTextColor(p.textSecondary);
        }
    }

    private void bindLegendItem(
            int dotId, int labelId, int dotColor, String text, int textColor, float radius) {
        if (mHeroPreference == null) return;
        View dot = mHeroPreference.findViewById(dotId);
        if (dot != null) dot.setBackground(ElixirPastelPalette.roundedRect(dotColor, radius));
        TextView lbl = mHeroPreference.findViewById(labelId);
        if (lbl != null) {
            lbl.setText(text);
            lbl.setTextColor(textColor);
        }
    }
}
