package com.hesham.fatwaai;

import android.content.Context;
import android.content.pm.PackageInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Checks GitHub Releases for a newer build. Silent when offline or when nothing newer exists. */
public class UpdateManager {

    private static final String LATEST =
            "https://api.github.com/repos/heshamman17-oss/fatwa-ai-android/releases/latest";

    public interface Cb {
        void onNewer(String version, String apkUrl);
    }

    public static void check(Context ctx, Cb cb) {
        final Context app = ctx.getApplicationContext();
        ExecutorService ex = Executors.newSingleThreadExecutor();
        ex.execute(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(LATEST).openConnection();
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(12000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                if (conn.getResponseCode() != 200) return;
                StringBuilder sb = new StringBuilder();
                BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                String line;
                while ((line = br.readLine()) != null) {
                    if (sb.length() > 200000) break;
                    sb.append(line);
                }
                br.close();
                JSONObject o = new JSONObject(sb.toString());
                String tag = o.optString("tag_name", "").trim();
                if (tag.isEmpty()) return;
                String ver = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
                if (compare(ver, currentVersion(app)) <= 0) return;
                String apk = "";
                JSONArray assets = o.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a == null) continue;
                        String n = a.optString("name", "");
                        if (n.endsWith(".apk")) {
                            apk = a.optString("browser_download_url", "");
                            break;
                        }
                    }
                }
                if (apk.isEmpty()) return;
                final String fv = ver, fu = apk;
                cb.onNewer(fv, fu);
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) conn.disconnect();
                ex.shutdown();
            }
        });
    }

    private static String currentVersion(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "0" : pi.versionName;
        } catch (Throwable e) {
            return "0";
        }
    }

    /** Compares dotted versions: >0 when a is newer. */
    static int compare(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            int xi = i < x.length ? num(x[i]) : 0;
            int yi = i < y.length ? num(y[i]) : 0;
            if (xi != yi) return xi > yi ? 1 : -1;
        }
        return 0;
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Throwable e) {
            return 0;
        }
    }
}
