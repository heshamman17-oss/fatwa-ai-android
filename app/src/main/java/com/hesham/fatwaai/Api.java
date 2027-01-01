package com.hesham.fatwaai;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Talks to the fatwa engine. All rulings live on the server; the app only renders. */
public class Api {
    public static final String CONFIG_URL =
            "https://heshamman17-oss.github.io/fajr-al-furqan/ai/data/engine.json";

    /** The live engine URL. Refreshed from CONFIG_URL so a new deployment needs no app update. */
    public static volatile String ENDPOINT =
            "https://script.google.com/macros/s/AKfycbzFM1DIRWgHhOZaDrlaS_STQS6OC98vaDpYDCEduthINgd3dsr3V17X9-_O7LpLUPWQ/exec";

    public static JSONObject ask(Context ctx, String question) throws Exception {
        JSONObject body = new JSONObject();
        body.put("q", question);
        final Context app = ctx.getApplicationContext();
        body.put("cid", Prefs.deviceId(app));
        body.put("ip", publicIp(app));
        body.put("fp", Prefs.fingerprint(app));
        body.put("ctx", "");
        body.put("fatwa", new JSONArray());
        body.put("tafsir", new JSONArray());

        HttpURLConnection conn = (HttpURLConnection) new URL(ENDPOINT).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "text/plain;charset=utf-8");
        byte[] out = body.toString().getBytes(StandardCharsets.UTF_8);
        OutputStream os = conn.getOutputStream();
        os.write(out);
        os.flush();
        os.close();

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while ((line = br.readLine()) != null) {
                if (sb.length() > 300000) break;
                sb.append(line);
            }
            br.close();
        }
        conn.disconnect();
        if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
        return new JSONObject(sb.toString());
    }

    /** Pulls the current engine URL. Silent on failure; the built-in URL stays in use. */
    public static void refreshEndpoint(Context ctx) {
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(CONFIG_URL).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Cache-Control", "no-store");
                if (conn.getResponseCode() != 200) return;
                StringBuilder sb = new StringBuilder();
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                String line;
                while ((line = br.readLine()) != null) {
                    if (sb.length() > 4000) break;
                    sb.append(line);
                }
                br.close();
                String u = new JSONObject(sb.toString()).optString("url", "");
                if (u.startsWith("https://script.google.com/macros/s/")) ENDPOINT = u;
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    /** Public IP, needed by the server's ban key (IP + fingerprint). Cached for 6 hours. */
    private static String publicIp(Context app) {
        String cached = Prefs.cachedIp(app);
        if (!cached.isEmpty()) return cached;
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL("https://api.ipify.org").openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            if (conn.getResponseCode() != 200) return "";
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = br.readLine()) != null) {
                if (sb.length() > 200) break;
                sb.append(line);
            }
            br.close();
            String ip = sb.toString().trim();
            if (ip.length() > 5 && ip.length() < 46) {
                Prefs.saveIp(app, ip);
                return ip;
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return "";
    }

    /** Build a chat message from an engine response. */
    public static Msg toMsg(JSONObject res) {
        String verdict = res.optString("verdict", "");
        String msg = res.optString("message", "");
        if ("busy".equals(verdict)) {
            return new Msg(Msg.SYS, msg.isEmpty() ? "الخدمة مشغولة دلوقتي، جرّب تاني بعد شوية." : msg);
        }
        if ("banned".equals(verdict)) {
            return new Msg(Msg.SYS, msg.isEmpty() ? "الخدمة متوقفة عندك لمدة ساعة. تقدر ترجع بعد ساعة." : msg);
        }
        if ("warning".equals(verdict)) {
            return new Msg(Msg.SYS, msg.isEmpty() ? "خلينا في أدب الحديث، ولو تكرر الكلام ده هتوقف الخدمة عنك ساعة." : msg);
        }
        if ("about".equals(verdict)) {
            return new Msg(Msg.SYS, msg.isEmpty() ? "المبرمج: هشام مصطفى." : msg);
        }
        if ("chat".equals(verdict)) {
            return new Msg(Msg.SYS, msg.isEmpty() ? "أنا هنا لفتاوى وتفسير الشيخ مصطفى العدوي بس." : msg);
        }
        if ("clarify".equals(verdict)) {
            return new Msg(Msg.SYS, msg.isEmpty() ? "وضّح سؤالك أكتر أو اكتبه بصيغة تانية." : msg);
        }
        if ("none".equals(verdict)) {
            Msg n = new Msg(Msg.SYS, msg.isEmpty() ? "مفيش فتوى للشيخ عن الموضوع ده." : msg);
            String q = res.optString("q", "");
            n.linkText = "دور على القناة";
            String enc;
            try {
                enc = java.net.URLEncoder.encode(q.length() > 60 ? q.substring(0, 60) : q, "UTF-8");
            } catch (Exception e) {
                enc = "";
            }
            n.linkUrl = "https://www.youtube.com/@ftwamostafaaladwy/search?query=" + enc;
            return n;
        }
        Msg m = new Msg(Msg.AI, "");
        m.ruling = res.optString("ruling", "");
        m.summary = res.optString("summary", "");
        m.condition = res.optString("condition", "");
        m.notice = res.optString("notice", "");
        JSONArray mts = res.optJSONArray("matches");
        if (mts != null) {
            for (int i = 0; i < mts.length(); i++) {
                JSONObject o = mts.optJSONObject(i);
                if (o == null) continue;
                Src s = new Src();
                s.type = "match";
                s.title = o.optString("title", "");
                s.text = o.optString("snippet", "");
                s.url = o.optString("url", "");
                s.number = o.optString("number", "");
                m.matches.add(s);
            }
        }
        JSONArray srcs = res.optJSONArray("sources");
        if (srcs != null) {
            for (int i = 0; i < srcs.length(); i++) {
                JSONObject o = srcs.optJSONObject(i);
                if (o == null) continue;
                Src s = new Src();
                s.type = o.optString("type", "fatwa");
                s.title = o.optString("title", "");
                s.text = o.optString("text", "");
                s.url = o.optString("url", "");
                s.number = o.optString("number", "");
                s.date = o.optString("date", "");
                m.sources.add(s);
                if ("video".equals(s.type) && m.videoUrl.isEmpty()) {
                    m.videoUrl = s.url;
                    m.videoTitle = s.title;
                }
            }
        }
        if (m.sources.isEmpty() && m.summary.isEmpty() && m.ruling.isEmpty()) {
            return new Msg(Msg.SYS, res.optString("message", "مفيش فتوى للشيخ عن الموضوع ده."));
        }
        return m;
    }
}
