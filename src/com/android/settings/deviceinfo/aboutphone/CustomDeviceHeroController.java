package com.android.settings.deviceinfo.aboutphone;

import android.app.ActivityManager;
import android.content.Context;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.View;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settingslib.widget.LayoutPreference;

import org.json.JSONObject;

import java.util.Locale;

public final class CustomDeviceHeroController {

    private CustomDeviceHeroController() {}

    public static void bind(Fragment fragment, LayoutPreference headerPreference) {
        if (fragment == null || headerPreference == null) return;
        final Context context = fragment.getContext();
        if (context == null) return;

        headerPreference.setVisible(true);

        TextView titleView = headerPreference.findViewById(R.id.hero_os_title);
        TextView codenameView = headerPreference.findViewById(R.id.hero_device_codename);
        TextView versionView = headerPreference.findViewById(R.id.hero_build_version);
        TextView hwView = headerPreference.findViewById(R.id.hero_chip_hw);
        TextView ramView = headerPreference.findViewById(R.id.hero_chip_ram);
        TextView storageView = headerPreference.findViewById(R.id.hero_chip_storage);
        TextView batteryView = headerPreference.findViewById(R.id.hero_chip_battery);
        TextView pifStatusView = headerPreference.findViewById(R.id.hero_pif_status);
        View pifBanner = headerPreference.findViewById(R.id.hero_pif_banner);

        if (titleView != null) {
            titleView.setText("CustomOS " + Build.VERSION.RELEASE);
        }
        if (codenameView != null) {
            codenameView.setText(Build.MODEL + " (" + Build.DEVICE + ")");
        }
        if (versionView != null) {
            String displayVer = SystemProperties.get("ro.lineage.display.version", Build.DISPLAY);
            versionView.setText(displayVer);
        }
        if (hwView != null) {
            String soc = !TextUtils.isEmpty(Build.SOC_MODEL) ? Build.SOC_MODEL : Build.HARDWARE;
            hwView.setText(soc);
        }
        if (ramView != null) {
            ramView.setText(getRamSummary(context));
        }
        if (storageView != null) {
            storageView.setText(getStorageSummary(context));
        }
        if (batteryView != null) {
            batteryView.setText(getBatterySummary(context));
        }
        if (pifStatusView != null) {
            boolean pifEnabled = Settings.Secure.getIntForUser(
                    context.getContentResolver(), "custom_pif_enabled", 1, UserHandle.USER_CURRENT) == 1;
            String curJson = Settings.Secure.getStringForUser(
                    context.getContentResolver(), "spoof_pif_config", UserHandle.USER_CURRENT);
            boolean isEs = "es".equalsIgnoreCase(Locale.getDefault().getLanguage());
            if (!pifEnabled) {
                pifStatusView.setText(isEs
                        ? "Play Integrity Fix: Desactivado"
                        : "Play Integrity Fix: Disabled");
            } else if (!TextUtils.isEmpty(curJson)) {
                String spoofModel = "pif.json";
                try {
                    JSONObject obj = new JSONObject(curJson);
                    spoofModel = obj.optString("MODEL", obj.optString("model", "pif.json"));
                } catch (Exception ignored) {}
                pifStatusView.setText((isEs
                        ? "Play Integrity Fix: Activo ("
                        : "Play Integrity Fix: Active (") + spoofModel + ")");
            } else {
                pifStatusView.setText(isEs
                        ? "Play Integrity Fix: Activo (Predeterminado)"
                        : "Play Integrity Fix: Active (Default)");
            }
        }
        if (pifBanner != null) {
            pifBanner.setOnClickListener(v -> new SubSettingLauncher(context)
                    .setDestination("com.android.settings.custom.PlayIntegritySettings")
                    .setTitleRes(R.string.play_integrity_title)
                    .setSourceMetricsCategory(0)
                    .launch());
        }
    }

    private static String getRamSummary(Context context) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return "—";
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        String avail = Formatter.formatShortFileSize(context, mi.availMem);
        String total = Formatter.formatShortFileSize(context, mi.totalMem);
        return avail + " / " + total;
    }

    private static String getStorageSummary(Context context) {
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        long totalBytes = stat.getBlockCountLong() * stat.getBlockSizeLong();
        long availBytes = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
        long usedBytes = Math.max(0L, totalBytes - availBytes);
        String used = Formatter.formatShortFileSize(context, usedBytes);
        String total = Formatter.formatShortFileSize(context, totalBytes);
        return used + " / " + total;
    }

    private static String getBatterySummary(Context context) {
        BatteryManager bm = context.getSystemService(BatteryManager.class);
        if (bm == null) return "—";
        int pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        return pct >= 0 ? (pct + "%") : "—";
    }
}
