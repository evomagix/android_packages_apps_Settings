/*
 * SPDX-FileCopyrightText: 2025-2026 Project Mist OS & CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.mist.utils;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.display.DisplayManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Size;
import android.view.Display;

import com.android.internal.os.PowerProfile;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;

public class AboutPhoneData {

    private final Context context;

    private String codename;
    private String soc;
    private String battery;
    private String display;
    private String camera;
    private String front;
    private String platform;
    private String screen;

    public AboutPhoneData(Context context) {
        this.context = context;
        initializeData();
    }

    private void initializeData() {
        this.codename = firstNonEmpty(
                prop("ro.custom.device"),
                prop("ro.mist.device"),
                Build.DEVICE,
                "Unknown");
        this.soc = firstNonEmpty(
                prop("ro.custom.soc"),
                prop("ro.mist.soc"),
                detectSoc());
        this.battery = firstNonEmpty(
                prop("ro.custom.battery"),
                prop("ro.mist.battery"),
                detectBatteryCapacity());
        this.display = firstNonEmpty(
                prop("ro.custom.display"),
                prop("ro.mist.display"),
                detectDisplayResolution());
        this.screen = firstNonEmpty(
                prop("ro.custom.screen"),
                prop("ro.mist.screen"),
                detectScreenSize());
        this.camera = firstNonEmpty(
                prop("ro.custom.camera"),
                prop("ro.mist.camera"),
                detectCameraMp(CameraCharacteristics.LENS_FACING_BACK));
        this.front = firstNonEmpty(
                prop("ro.custom.front"),
                prop("ro.mist.front"),
                detectCameraMp(CameraCharacteristics.LENS_FACING_FRONT));
        this.platform = firstNonEmpty(
                prop("ro.custom.platform"),
                prop("ro.mist.platform"),
                prop("ro.board.platform"),
                Build.HARDWARE,
                "Unknown");
    }

    private static String prop(String key) {
        String value = SystemProperties.get(key);
        return value == null ? "" : value.trim();
    }

    private static String firstNonEmpty(String... values) {
        for (String v : values) {
            if (!TextUtils.isEmpty(v) && !"unknown".equalsIgnoreCase(v)) {
                return v;
            }
        }
        return "—";
    }

    private String detectSoc() {
        String model = Build.SOC_MODEL;
        if (TextUtils.isEmpty(model) || "unknown".equalsIgnoreCase(model)) {
            model = prop("ro.soc.model");
        }
        if (TextUtils.isEmpty(model) || "unknown".equalsIgnoreCase(model)) {
            model = Build.HARDWARE;
        }
        if ("laguna".equalsIgnoreCase(model) || "blazer".equalsIgnoreCase(model)
                || "muzel".equalsIgnoreCase(model)) {
            return "Google Tensor G5";
        }
        return model;
    }

    private String detectDisplayResolution() {
        DisplayManager dm = context.getSystemService(DisplayManager.class);
        Display d = dm != null ? dm.getDisplay(Display.DEFAULT_DISPLAY) : null;
        if (d == null) return "";
        Display.Mode mode = d.getMode();
        int w = Math.min(mode.getPhysicalWidth(), mode.getPhysicalHeight());
        int h = Math.max(mode.getPhysicalWidth(), mode.getPhysicalHeight());
        int hz = Math.round(mode.getRefreshRate());
        return w + " × " + h + " · " + hz + " Hz";
    }

    private String detectScreenSize() {
        DisplayManager dm = context.getSystemService(DisplayManager.class);
        Display d = dm != null ? dm.getDisplay(Display.DEFAULT_DISPLAY) : null;
        if (d == null) return "";
        DisplayMetrics metrics = new DisplayMetrics();
        d.getRealMetrics(metrics);
        if (metrics.xdpi <= 0 || metrics.ydpi <= 0) return "";
        double x = metrics.widthPixels / (double) metrics.xdpi;
        double y = metrics.heightPixels / (double) metrics.ydpi;
        double inches = Math.sqrt(x * x + y * y);
        if (inches < 3.0 || inches > 20.0) return "";
        return String.format(Locale.US, "%.2f\"", inches);
    }

    private String detectBatteryCapacity() {
        try {
            Intent sticky = context.registerReceiver(
                    null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (sticky != null) {
                int design = sticky.getIntExtra(BatteryManager.EXTRA_DESIGN_CAPACITY, -1);
                if (design > 100_000) {
                    return Math.round(design / 1000.0) + " mAh";
                } else if (design >= 500) {
                    return design + " mAh";
                }
                int maxCap = sticky.getIntExtra(BatteryManager.EXTRA_MAXIMUM_CAPACITY, -1);
                if (maxCap > 100_000) {
                    return Math.round(maxCap / 1000.0) + " mAh";
                } else if (maxCap >= 500) {
                    return maxCap + " mAh";
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            double capacity = new PowerProfile(context).getBatteryCapacity();
            if (capacity >= 1000.0) {
                return Math.round(capacity) + " mAh";
            }
        } catch (Throwable ignored) {
        }
        long uah = readSysfsLong("/sys/class/power_supply/battery/charge_full_design");
        if (uah <= 100_000L) {
            uah = readSysfsLong("/sys/class/power_supply/max77779fg/charge_full_design");
        }
        if (uah > 100_000L) {
            return Math.round(uah / 1000.0) + " mAh";
        }
        return "";
    }

    private static long readSysfsLong(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line = br.readLine();
            if (line != null) return Long.parseLong(line.trim());
        } catch (Exception ignored) {
        }
        return -1L;
    }

    private String detectCameraMp(int targetFacing) {
        try {
            CameraManager cm = context.getSystemService(CameraManager.class);
            if (cm == null) return "";
            double bestMp = 0.0;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (facing == null || facing != targetFacing) continue;
                Size pixelSize = cc.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                if (pixelSize != null) {
                    double mp = (pixelSize.getWidth() * (double) pixelSize.getHeight()) / 1_000_000.0;
                    if (mp > bestMp) bestMp = mp;
                }
            }
            if (bestMp >= 1.0) {
                return Math.round(bestMp) + " MP";
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    public String getCodename() {
        return codename;
    }

    public String getFront() {
        return front;
    }

    public String getPlatform() {
        return platform;
    }

    public String getScreen() {
        return screen;
    }

    public String getSoc() {
        return soc;
    }

    public String getBattery() {
        return battery;
    }

    public String getDisplay() {
        return display;
    }

    public String getCamera() {
        return camera;
    }
}
