package com.techgenius.tvoslauncher;

/* SPDX-License-Identifier: AGPL-3.0-only */

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

final class Panchang {
    private static final String PREFS = "panchang";
    private static final String CACHE = "cache_v1";
    private static final String ENABLED = "widget_enabled";

    static boolean isEnabled(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, true);
    }

    static void setEnabled(Context context, boolean enabled) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, enabled).apply();
    }
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean busy;

    interface Callback { void onData(JSONObject data); }

    private Panchang() {}

    static JSONObject cached(Context context) {
        String raw = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(CACHE, null);
        if (raw == null) return null;
        try { return new JSONObject(raw); } catch (Exception ignored) { return null; }
    }

    static void refresh(Context context, Callback callback) {
        Context app = context.getApplicationContext();
        synchronized (Panchang.class) {
            if (busy) {
                JSONObject old = cached(app);
                if (callback != null && old != null) MAIN.post(() -> callback.onData(old));
                return;
            }
            busy = true;
        }
        new Thread(() -> {
            JSONObject result = null;
            try {
                SharedPreferences p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                double lat, lon;
                String place = Weather.place(app);
                try {
                    double[] coords = Weather.panchangLocation(app);
                    lat = coords[0];
                    lon = coords[1];
                } catch (Exception locationError) {
                    lat = Double.longBitsToDouble(p.getLong("last_lat_bits", Double.doubleToLongBits(Double.NaN)));
                    lon = Double.longBitsToDouble(p.getLong("last_lon_bits", Double.doubleToLongBits(Double.NaN)));
                    if (!(!Double.isNaN(lat) && !Double.isInfinite(lat)) || !(!Double.isNaN(lon) && !Double.isInfinite(lon))) throw locationError;
                }

                TimeZone zone = TimeZone.getTimeZone("Asia/Kolkata");
                Calendar now = Calendar.getInstance(zone, Locale.ROOT);
                int offset = zone.getOffset(now.getTimeInMillis()) / 1000;
                String raw = PanchangEngine.computeNative(
                        now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
                        now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
                        lat, lon, 0.0, offset);
                result = new JSONObject(raw);
                if (result.has("error")) throw new IllegalStateException(result.optString("error"));
                if (place == null || place.trim().isEmpty()) {
                    Weather.Data wx = Weather.cached(app);
                    if (wx != null) place = wx.place;
                }
                result.put("place", place == null ? "" : place);
                result.put("syncedAt", System.currentTimeMillis());
                result.put("stale", false);
                p.edit().putString(CACHE, result.toString())
                        .putLong("last_lat_bits", Double.doubleToLongBits(lat))
                        .putLong("last_lon_bits", Double.doubleToLongBits(lon)).apply();
            } catch (Throwable ignored) {
                result = cached(app);
                if (result != null) {
                    try { result.put("stale", true); } catch (Exception ignoredAgain) {}
                }
            } finally {
                synchronized (Panchang.class) { busy = false; }
            }
            final JSONObject delivered = result;
            if (callback != null) MAIN.post(() -> callback.onData(delivered));
        }, "Panchang-Compute").start();
    }
}
