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
    public static final String VERSION = "1.4.4";

    public static class Release {
        public String version = "";
        public String title = "";
        public String notes = "";
        /** The whole release body, cleaned for the update dialog. */
        public String fullNotes = "";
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

        return parse(sb.toString());
    }

    /** Picks the newest release tag and its APK asset out of the releases JSON. */
    public static Release parse(String json) throws Exception {
        JSONArray arr = new JSONArray(json);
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
            String body = sanitize(o.optString("body", ""));
            rel.notes = shortNotes(body);
            rel.fullNotes = cleanNotes(body);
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

    /**
     * Keeps only what the app's fonts can draw. Emoji, arrows, dingbats, CJK brackets and any
     * other codepoint outside Arabic, Latin, digits and plain punctuation are dropped, so a release
     * body can never reach the screen as a row of empty boxes. CJK brackets become the Arabic
     * guillemets the rest of the app uses.
     */
    public static String sanitize(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\u200D' || cp == '\uFE0F' || cp == '\u20E3' || cp == '\u200B') continue;
            if (cp >= 0x1F000) continue;                       // emoji
            if (cp >= 0x2600 && cp <= 0x27BF) continue;        // symbols and dingbats
            if (cp >= 0x2190 && cp <= 0x21FF) continue;        // arrows
            if (cp >= 0x2B00 && cp <= 0x2BFF) continue;
            if (cp >= 0xFE00 && cp <= 0xFE0F) continue;
            if (cp == '\u300C' || cp == '\u300E' || cp == '\u3010' || cp == '\u3014') { sb.append('\u00AB'); continue; }
            if (cp == '\u300D' || cp == '\u300F' || cp == '\u3011' || cp == '\u3015') { sb.append('\u00BB'); continue; }
            if (drawable(cp)) sb.appendCodePoint(cp);
            else sb.append(' ');
        }
        // squeeze runs of spaces and trim every line
        StringBuilder out = new StringBuilder(sb.length());
        boolean space = false;
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (c == ' ' || c == '\t') {
                if (!space) out.append(' ');
                space = true;
            } else if (c == '\n') {
                while (out.length() > 0 && out.charAt(out.length() - 1) == ' ') out.deleteCharAt(out.length() - 1);
                out.append('\n');
                space = false;
            } else {
                out.append(c);
                space = false;
            }
        }
        return out.toString().trim();
    }

    /** True for the scripts and marks the app's fonts actually carry. */
    private static boolean drawable(int cp) {
        if (cp == ' ' || cp == '\n' || cp == '\t') return true;
        if (cp >= '0' && cp <= '9') return true;
        if (cp >= 'A' && cp <= 'Z') return true;
        if (cp >= 'a' && cp <= 'z') return true;
        if (cp >= 0x00C0 && cp <= 0x024F) return true;   // accented Latin
        if (cp >= 0x0600 && cp <= 0x06FF) return true;   // Arabic
        if (cp >= 0x0750 && cp <= 0x077F) return true;
        if (cp >= 0x08A0 && cp <= 0x08FF) return true;
        if (cp >= 0xFB50 && cp <= 0xFDFF) return true;   // Arabic presentation forms
        if (cp >= 0xFE70 && cp <= 0xFEFF) return true;
        if (cp >= 0x3040 && cp <= 0x30FF) return true;   // kana, used in the word screens
        if (cp >= 0x4E00 && cp <= 0x9FFF) return true;   // kanji
        if (cp >= 0x3400 && cp <= 0x4DBF) return true;
        switch (cp) {
            case '.': case ',': case ':': case ';': case '!': case '?':
            case '-': case '_': case '(': case ')': case '[': case ']':
            case '\u00AB': case '\u00BB': case '"': case '\'': case '/': case '\\': case '|':
            case '%': case '+': case '=': case '*': case '#': case '@': case '&': case '~': case '^': case '$':
            case '\u060C': case '\u061B': case '\u061F': case '\u066A': case '\u0640':
            case '\u2022': case '\u00B7': case '\u2013': case '\u2014': case '\u00D7':
                return true;
            default:
                return false;
        }
    }

    /** What the update dialog shows: the sanitised body as plain bullet lines. */
    public static String notesFor(String body) {
        return cleanNotes(sanitize(body));
    }

    /** The whole release body as plain lines: no markdown headers, no ** or ` marks. */
    private static String cleanNotes(String body) {
        if (body == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String line : body.split("\n")) {
            String t = line.trim();
            if (t.isEmpty()) {
                if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '\n') sb.append("\n");
                continue;
            }
            t = t.replaceAll("^#+\\s*", "");
            t = t.replace("**", "").replace("`", "");
            boolean bullet = t.startsWith("- ") || t.startsWith("* ");
            if (bullet) t = t.substring(2);
            if (t.isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(bullet ? "• " : "").append(t);
        }
        return sb.toString().trim();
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

    // ------------------------------------------------------------ in-app download

    /** Progress and completion callbacks, both delivered on the main thread. */
    public interface Progress { void onProgress(int percent, long done, long total); }
    public interface Done { void onDone(java.io.File apk, String error); }

    /**
     * Downloads the release APK into cacheDir/updates off the main thread, reporting progress as a
     * percentage. Cancel deletes the partial file; a size mismatch counts as a failure.
     */
    public static class Downloader {
        private final Context ctx;
        private final Release rel;
        private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
        private volatile boolean cancelled;
        private volatile boolean finished;
        private HttpURLConnection conn;
        private Thread thread;

        public Downloader(Context c, Release r) { this.ctx = c; this.rel = r; }

        public java.io.File file() {
            String name = "JapaneseKana-" + rel.version + ".apk";
            return new java.io.File(ApkProvider.dir(ctx), name);
        }

        public boolean isFinished() { return finished; }

        public void cancel() {
            cancelled = true;
            if (conn != null) try { conn.disconnect(); } catch (Exception ignored) { }
            if (thread != null) thread.interrupt();
            final java.io.File f = file();
            ui.post(new Runnable() {
                public void run() { if (f.exists() && !finished) f.delete(); }
            });
        }

        public void start(final Progress p, final Done d) {
            thread = new Thread(new Runnable() {
                public void run() {
                    java.io.File out = file();
                    String error = null;
                    try {
                        if (out.exists()) out.delete();
                        conn = (HttpURLConnection) new URL(rel.apkUrl).openConnection();
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(20000);
                        conn.setRequestProperty("Accept", "application/octet-stream");
                        conn.setRequestProperty("User-Agent", "nihongo-android");
                        conn.setInstanceFollowRedirects(true);
                        int code = conn.getResponseCode();
                        if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
                        long total = conn.getContentLength();
                        if (total <= 0) total = rel.apkSize;
                        java.io.InputStream in = conn.getInputStream();
                        java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                        byte[] buf = new byte[32768];
                        long done = 0;
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            if (cancelled) throw new Exception("cancelled");
                            fos.write(buf, 0, n);
                            done += n;
                            final int pct = total > 0 ? (int) Math.min(100, done * 100 / total) : 0;
                            final long dnow = done, dtot = total;
                            ui.post(new Runnable() {
                                public void run() { if (!cancelled) p.onProgress(pct, dnow, dtot); }
                            });
                        }
                        fos.flush();
                        fos.close();
                        in.close();
                        if (cancelled) throw new Exception("cancelled");
                        if (rel.apkSize > 0 && out.length() != rel.apkSize) {
                            throw new Exception("size " + out.length() + " != " + rel.apkSize);
                        }
                        if (out.length() == 0) throw new Exception("empty file");
                        finished = true;
                    } catch (Exception e) {
                        if (!cancelled) error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                        if (out.exists()) out.delete();
                    } finally {
                        if (conn != null) try { conn.disconnect(); } catch (Exception ignored) { }
                    }
                    final String err = error;
                    final java.io.File result = (error == null && !cancelled) ? out : null;
                    ui.post(new Runnable() {
                        public void run() {
                            if (!cancelled) d.onDone(result, err);
                        }
                    });
                }
            }, "update-download");
            thread.start();
        }
    }

    /** True when this Android version lets the app hand an APK to the installer. */
    public static boolean canInstall(Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                return c.getPackageManager().canRequestPackageInstalls();
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    /** Opens this app's "install unknown apps" page so he can allow it once. */
    public static boolean openInstallSettings(Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + c.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                return true;
            }
            Intent i = new Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Hands the downloaded APK to the system package installer. False means: open the browser. */
    public static boolean install(Context c, java.io.File apk) {
        if (apk == null || !apk.exists()) return false;
        try {
            Uri uri = ApkProvider.uriFor(apk.getName());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, ApkProvider.MIME);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (i.resolveActivity(c.getPackageManager()) == null) return false;
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
