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

    /** A stable, non-identifying fingerprint string for the server. */
    public static String fingerprint(Context c) {
        return deviceId(c) + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.VERSION.SDK_INT;
    }
}
