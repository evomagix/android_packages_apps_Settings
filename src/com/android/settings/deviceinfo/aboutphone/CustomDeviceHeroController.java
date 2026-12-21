package com.android.settings.deviceinfo.aboutphone;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.display.DisplayManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Display;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settingslib.widget.LayoutPreference;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;

public final class CustomDeviceHeroController {

    private CustomDeviceHeroController() {}

    public static void bind(Fragment fragment, LayoutPreference headerPreference) {
        if (fragment == null || headerPreference == null) return;
        final Context context = fragment.getContext();
        if (context == null) return;

        headerPreference.setVisible(true);

        TextView titleView = headerPreference.findViewById(R.id.hero_os_title);
        TextView androidPillView = headerPreference.findViewById(R.id.hero_android_pill);
        TextView codenameView = headerPreference.findViewById(R.id.hero_device_codename);
        TextView versionView = headerPreference.findViewById(R.id.hero_build_version);

        TextView hwView = headerPreference.findViewById(R.id.hero_chip_hw);
        TextView ramView = headerPreference.findViewById(R.id.hero_chip_ram);
        ProgressBar ramProgress = headerPreference.findViewById(R.id.hero_ram_progress);
        TextView storageView = headerPreference.findViewById(R.id.hero_chip_storage);
        ProgressBar storageProgress = headerPreference.findViewById(R.id.hero_storage_progress);
        TextView batteryView = headerPreference.findViewById(R.id.hero_chip_battery);
        ProgressBar batteryProgress = headerPreference.findViewById(R.id.hero_battery_progress);
        TextView displayView = headerPreference.findViewById(R.id.hero_chip_display);
        TextView kernelView = headerPreference.findViewById(R.id.hero_chip_kernel);
        TextView pifStatusView = headerPreference.findViewById(R.id.hero_pif_status);

        View hwTile = headerPreference.findViewById(R.id.hero_tile_hw);
        View storageTile = headerPreference.findViewById(R.id.hero_tile_storage);
        View batteryTile = headerPreference.findViewById(R.id.hero_tile_battery);
        View displayTile = headerPreference.findViewById(R.id.hero_tile_display);
        View kernelTile = headerPreference.findViewById(R.id.hero_tile_kernel);
        View pifBanner = headerPreference.findViewById(R.id.hero_pif_banner);

        if (titleView != null) {
            titleView.setText("CustomOS");
        }
        if (androidPillView != null) {
            androidPillView.setText("Android " + Build.VERSION.RELEASE);
        }
        if (codenameView != null) {
            codenameView.setText(Build.MODEL + " (" + Build.DEVICE + ")");
        }
        if (versionView != null) {
            String displayVer = SystemProperties.get("ro.lineage.display.version", Build.DISPLAY);
            versionView.setText(displayVer);
        }
        if (hwView != null) {
            hwView.setText(getSocDisplayName());
        }
        bindRam(context, ramView, ramProgress);
        bindStorage(context, storageView, storageProgress);
        bindBattery(context, batteryView, batteryProgress);
        if (displayView != null) {
            displayView.setText(getDisplaySummary(context));
        }
        if (kernelView != null) {
            kernelView.setText(getKernelSummary());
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

        if (hwTile != null) {
            hwTile.setOnClickListener(v -> launchFragment(
                    context,
                    "com.android.settings.deviceinfo.hardwareinfo.HardwareInfoFragment",
                    R.string.model_info));
        }
        if (storageTile != null) {
            storageTile.setOnClickListener(v -> launchFragment(
                    context,
                    "com.android.settings.deviceinfo.StorageDashboardFragment",
                    R.string.storage_settings));
        }
        if (batteryTile != null) {
            batteryTile.setOnClickListener(v -> launchFragment(
                    context,
                    "com.android.settings.fuelgauge.batteryusage.PowerUsageSummary",
                    R.string.power_usage_summary_title));
        }
        if (displayTile != null) {
            displayTile.setOnClickListener(v -> launchFragment(
                    context,
                    "com.android.settings.DisplaySettings",
                    R.string.display_settings));
        }
        if (kernelTile != null) {
            kernelTile.setOnClickListener(v -> launchFragment(
                    context,
                    "com.android.settings.deviceinfo.firmwareversion.FirmwareVersionSettings",
                    R.string.firmware_version));
        }
        if (pifBanner != null) {
            pifBanner.setOnClickListener(v -> launchFragment(
                    context,
                    "com.android.settings.custom.PlayIntegritySettings",
                    R.string.play_integrity_title));
        }
    }

    private static void launchFragment(Context context, String destination, int titleRes) {
        new SubSettingLauncher(context)
                .setDestination(destination)
                .setArguments(new Bundle())
                .setTitleRes(titleRes)
                .setSourceMetricsCategory(0)
                .launch();
    }

    private static String getSocDisplayName() {
        String soc = Build.SOC_MODEL;
        if (TextUtils.isEmpty(soc) || "unknown".equalsIgnoreCase(soc)) {
            soc = Build.HARDWARE;
        }
        if ("laguna".equalsIgnoreCase(soc) || "blazer".equalsIgnoreCase(soc)
                || "muzel".equalsIgnoreCase(soc)) {
            return "Google Tensor G5";
        }
        return soc;
    }

    private static void bindRam(Context context, TextView ramView, ProgressBar progressBar) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) {
            if (ramView != null) ramView.setText("—");
            return;
        }
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        long used = Math.max(0L, mi.totalMem - mi.availMem);
        int pct = mi.totalMem > 0 ? (int) Math.min(100L, (used * 100L) / mi.totalMem) : 0;
        if (ramView != null) {
            String avail = Formatter.formatShortFileSize(context, mi.availMem);
            String total = Formatter.formatShortFileSize(context, mi.totalMem);
            ramView.setText(context.getString(R.string.about_hero_ram_format, avail, total));
        }
        if (progressBar != null) {
            progressBar.setProgress(pct);
        }
    }

    private static void bindStorage(Context context, TextView storageView, ProgressBar progressBar) {
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        long totalBytes = stat.getBlockCountLong() * stat.getBlockSizeLong();
        long availBytes = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
        long usedBytes = Math.max(0L, totalBytes - availBytes);
        int pct = totalBytes > 0 ? (int) Math.min(100L, (usedBytes * 100L) / totalBytes) : 0;
        if (storageView != null) {
            String used = Formatter.formatShortFileSize(context, usedBytes);
            String total = Formatter.formatShortFileSize(context, totalBytes);
            storageView.setText(used + " / " + total);
        }
        if (progressBar != null) {
            progressBar.setProgress(pct);
        }
    }

    private static void bindBattery(Context context, TextView batteryView, ProgressBar progressBar) {
        BatteryManager bm = context.getSystemService(BatteryManager.class);
        if (bm == null) {
            if (batteryView != null) batteryView.setText("—");
            return;
        }
        int pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        int clamped = Math.max(0, Math.min(100, pct));
        boolean charging = bm.isCharging();
        if (batteryView != null) {
            if (pct >= 0) {
                boolean isEs = "es".equalsIgnoreCase(Locale.getDefault().getLanguage());
                Intent sticky = context.registerReceiver(
                        null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

                long chargeFull = readSysfsLong("/sys/class/power_supply/battery/charge_full");
                long chargeDesign = readSysfsLong("/sys/class/power_supply/battery/charge_full_design");
                int healthPct = -1;
                if (chargeFull > 0 && chargeDesign > 0) {
                    healthPct = Math.max(1, Math.min(100,
                            Math.round((chargeFull * 100f) / chargeDesign)));
                }

                long cycles = readSysfsLong("/sys/class/power_supply/battery/cycle_count");
                if (cycles < 0 && sticky != null) {
                    cycles = sticky.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1);
                }

                float tempC = Float.NaN;
                long sysTemp = readSysfsLong("/sys/class/power_supply/battery/temp");
                if (sysTemp > -500 && sysTemp < 1500) {
                    tempC = sysTemp / 10f;
                } else if (sticky != null) {
                    int t = sticky.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
                    if (t != Integer.MIN_VALUE) tempC = t / 10f;
                }

                float volts = Float.NaN;
                long sysVolt = readSysfsLong("/sys/class/power_supply/battery/voltage_now");
                if (sysVolt > 100_000L) {
                    volts = sysVolt / 1_000_000f;
                } else if (sticky != null) {
                    int mv = sticky.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
                    if (mv > 0) volts = mv / 1000f;
                }

                StringBuilder line1 = new StringBuilder();
                line1.append(clamped).append("%");
                if (charging) line1.append(" ⚡");
                if (healthPct > 0) {
                    line1.append(" · ").append(healthPct)
                            .append(isEs ? "% salud" : "% health");
                } else if (charging) {
                    line1.setLength(0);
                    line1.append(context.getString(R.string.about_hero_battery_charging, clamped));
                }

                StringBuilder line2 = new StringBuilder();
                if (cycles >= 0) {
                    line2.append(cycles).append(isEs ? " ciclos" : " cycles");
                }
                if (!Float.isNaN(tempC)) {
                    if (line2.length() > 0) line2.append(" · ");
                    line2.append(String.format(Locale.US, "%.1f°C", tempC));
                }
                if (!Float.isNaN(volts)) {
                    if (line2.length() > 0) line2.append(" · ");
                    line2.append(String.format(Locale.US, "%.2fV", volts));
                }

                if (line2.length() > 0) {
                    batteryView.setText(line1.append('\n').append(line2).toString());
                } else {
                    batteryView.setText(line1.toString());
                }
            } else {
                batteryView.setText("—");
            }
        }
        if (progressBar != null) {
            progressBar.setProgress(clamped);
        }
    }

    private static long readSysfsLong(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String s = br.readLine();
            if (s != null) {
                return Long.parseLong(s.trim());
            }
        } catch (Exception ignored) { }
        return -1L;
    }

    private static String getDisplaySummary(Context context) {
        DisplayManager dm = context.getSystemService(DisplayManager.class);
        Display display = dm != null ? dm.getDisplay(Display.DEFAULT_DISPLAY) : null;
        if (display == null) return "—";
        Display.Mode mode = display.getMode();
        int w = Math.min(mode.getPhysicalWidth(), mode.getPhysicalHeight());
        int h = Math.max(mode.getPhysicalWidth(), mode.getPhysicalHeight());
        int hz = Math.round(mode.getRefreshRate());
        return w + "×" + h + " · " + hz + " Hz";
    }

    private static String getKernelSummary() {
        String ver = System.getProperty("os.version", "");
        if (ver != null) {
            int dash = ver.indexOf('-');
            if (dash > 0) {
                ver = ver.substring(0, dash);
            }
        }
        String patch = Build.VERSION.SECURITY_PATCH;
        if (!TextUtils.isEmpty(ver) && !TextUtils.isEmpty(patch)) {
            return ver + " · " + patch;
        }
        return !TextUtils.isEmpty(ver) ? ver : (!TextUtils.isEmpty(patch) ? patch : "—");
    }
}
