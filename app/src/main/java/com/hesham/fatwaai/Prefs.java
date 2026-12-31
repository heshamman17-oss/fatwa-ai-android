package com.hesham.fatwaai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;

import java.util.UUID;

/** Device identity used for the server-side ban key (IP + device fingerprint). */
public class Prefs {
    private static final String FILE = "fatwa_ai";
    private static final String KEY_ID = "device_id";
    private static final String KEY_IP = "public_ip";
    private static final String KEY_IP_T = "public_ip_at";

    public static String deviceId(Context c) {
        SharedPreferences sp = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        String id = sp.getString(KEY_ID, null);
        if (id == null) {
            String androidId = null;
            try {
                androidId = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID);
            } catch (Throwable ignored) {
            }
            id = (androidId != null && androidId.length() > 6) ? androidId : UUID.randomUUID().toString().replace("-", "");
            sp.edit().putString(KEY_ID, id).apply();
        }
        return id;
    }

    public static String cachedIp(Context c) {
        SharedPreferences sp = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        long at = sp.getLong(KEY_IP_T, 0);
        if (System.currentTimeMillis() - at > 6L * 3600L * 1000L) return "";
        return sp.getString(KEY_IP, "");
    }

    public static void saveIp(Context c, String ip) {
        if (ip == null || ip.isEmpty()) return;
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
                .putString(KEY_IP, ip).putLong(KEY_IP_T, System.currentTimeMillis()).apply();
    }

    /** A stable, non-identifying fingerprint string for the server. */
    public static String fingerprint(Context c) {
        return deviceId(c) + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.VERSION.SDK_INT;
    }
}
