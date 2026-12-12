package com.zaid.nihongo;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * The in-app updater. It reads the app's GitHub releases, finds the newest tag that starts with
 * japanese-kana-v, and compares it with the installed version. Nothing else in the app depends
 * on it: with no network the check simply fails and says so, and the app carries on.
 */
public final class Update {

    public static final String OWNER = "zapks-cloud";
    public static final String REPO = "japanese-kana";
    public static final String TAG_PREFIX = "japanese-kana-v";
    /** The installed version; bumped with the manifest on every build. */
    public static final String VERSION = "1.4.1";

    public static class Release {
        public String version = "";
        public String title = "";
        public String notes = "";
        public String apkUrl = "";
        public String pageUrl = "";
        public long apkSize = 0;

        public boolean newerThanInstalled() {
            return compare(version, VERSION) > 0;
        }
    }

    private Update() { }

    /** Blocking network read; call it off the main thread. Throws when the check cannot run. */
    public static Release latest() throws Exception {
        String url = "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases?per_page=30";
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("User-Agent", "nihongo-android");
        StringBuilder sb = new StringBuilder();
        BufferedReader r = null;
        try {
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignored) { }
            c.disconnect();
        }

        JSONArray arr = new JSONArray(sb.toString());
        Release best = null;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            if (o.optBoolean("draft", false)) continue;
            String tag = o.optString("tag_name", "");
            if (!tag.startsWith(TAG_PREFIX)) continue;
            Release rel = new Release();
            rel.version = tag.substring(TAG_PREFIX.length());
            rel.title = o.optString("name", tag);
            rel.notes = shortNotes(o.optString("body", ""));
            rel.pageUrl = o.optString("html_url", "");
            JSONArray assets = o.optJSONArray("assets");
            if (assets != null) {
                for (int k = 0; k < assets.length(); k++) {
                    JSONObject a = assets.optJSONObject(k);
                    if (a == null) continue;
                    String name = a.optString("name", "");
                    if (!name.toLowerCase().endsWith(".apk")) continue;
                    rel.apkUrl = a.optString("browser_download_url", "");
                    rel.apkSize = a.optLong("size", 0);
                    break;
                }
            }
            if (best == null || compare(rel.version, best.version) > 0) best = rel;
        }
        if (best == null) throw new Exception("no release");
        return best;
    }

    /** The first couple of lines of the release notes, without markdown headers. */
    private static String shortNotes(String body) {
        if (body == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String line : body.split("\n")) {
            String t = line.trim().replaceAll("^#+\\s*", "").replaceAll("^[-*]\\s*", "");
            if (t.isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append("• ").append(t);
            if (sb.length() > 220) break;
        }
        return sb.toString();
    }

    /** 1.4.10 is newer than 1.4.9, which string comparison gets wrong. */
    public static int compare(String a, String b) {
        String[] x = (a == null ? "" : a).split("\\.");
        String[] y = (b == null ? "" : b).split("\\.");
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            int xi = i < x.length ? num(x[i]) : 0;
            int yi = i < y.length ? num(y[i]) : 0;
            if (xi != yi) return xi < yi ? -1 : 1;
        }
        return 0;
    }

    private static int num(String s) {
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) d.append(c);
            else break;
        }
        if (d.length() == 0) return 0;
        try {
            return Integer.parseInt(d.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    public static String size(long bytes) {
        if (bytes <= 0) return "";
        double mb = bytes / (1024.0 * 1024.0);
        if (mb >= 1) return String.format(java.util.Locale.US, "%.1f م.ب", mb);
        return Math.round(bytes / 1024.0) + " ك.ب";
    }

    /** Opens the APK asset link in the browser so the system can download and install it. */
    public static void download(Context c, Release rel) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(rel.apkUrl));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }

    public static void openPage(Context c, Release rel) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(rel.pageUrl));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }
}
