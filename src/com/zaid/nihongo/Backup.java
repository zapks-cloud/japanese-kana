package com.zaid.nihongo;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.Map;

/**
 * One file that holds everything the app knows on the device: every stored card, the streak,
 * the quiz history, the settings, and the words the user imported. Restoring puts it back.
 */
public final class Backup {

    public static final int FORMAT = 1;

    private Backup() { }

    /** The whole state as one JSON document. */
    public static String export(Context c) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "com.zaid.nihongo");
        root.put("format", FORMAT);
        root.put("version", "1.4.1");
        root.put("exported_at", System.currentTimeMillis());

        JSONObject prefs = new JSONObject();
        for (Map.Entry<String, ?> e : c.getSharedPreferences("nihongo", Context.MODE_PRIVATE).getAll().entrySet()) {
            Object v = e.getValue();
            if (v instanceof String) prefs.put(e.getKey(), wrap("s", v));
            else if (v instanceof Integer) prefs.put(e.getKey(), wrap("i", v));
            else if (v instanceof Long) prefs.put(e.getKey(), wrap("l", v));
            else if (v instanceof Boolean) prefs.put(e.getKey(), wrap("b", v));
        }
        root.put("prefs", prefs);

        JSONArray words = new JSONArray();
        File f = new File(c.getFilesDir(), "user_words.jsonl");
        if (f.exists()) {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("{")) {
                    try {
                        words.put(new JSONObject(line));
                    } catch (Exception ignored) {
                    }
                }
            }
            r.close();
        }
        root.put("words", words);

        JSONArray sents = new JSONArray();
        File sf = new File(c.getFilesDir(), "user_sentences.jsonl");
        if (sf.exists()) {
            BufferedReader sr = new BufferedReader(new InputStreamReader(new FileInputStream(sf), "UTF-8"));
            String line;
            while ((line = sr.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("{")) {
                    try {
                        sents.put(new JSONObject(line));
                    } catch (Exception ignored) {
                    }
                }
            }
            sr.close();
        }
        root.put("sentences", sents);

        File ef = new File(c.getFilesDir(), "sentence_edits.json");
        if (ef.exists()) {
            ByteArrayOutputStream eb = new ByteArrayOutputStream();
            FileInputStream ei = new FileInputStream(ef);
            byte[] ebuf = new byte[8192];
            int en;
            while ((en = ei.read(ebuf)) > 0) eb.write(ebuf, 0, en);
            ei.close();
            try {
                root.put("sentence_edits", new JSONObject(new String(eb.toByteArray(), "UTF-8")));
            } catch (Exception ignored) {
            }
        }
        return root.toString();
    }

    private static JSONObject wrap(String t, Object v) throws Exception {
        JSONObject o = new JSONObject();
        o.put("t", t);
        o.put("v", v);
        return o;
    }

    /** Reads a backup document; returns a short summary or throws. */
    public static String restore(Context c, String json) throws Exception {
        JSONObject root = new JSONObject(json);
        JSONArray words = root.optJSONArray("words");
        JSONObject prefs = root.optJSONObject("prefs");
        if (words == null && prefs == null) throw new Exception("no data");

        if (prefs != null) {
            SharedPreferences.Editor e = c.getSharedPreferences("nihongo", Context.MODE_PRIVATE).edit();
            e.clear();
            JSONArray keys = prefs.names();
            if (keys != null) {
                for (int i = 0; i < keys.length(); i++) {
                    String k = keys.getString(i);
                    JSONObject o = prefs.optJSONObject(k);
                    if (o == null) continue;
                    String t = o.optString("t", "s");
                    if ("i".equals(t)) e.putInt(k, o.optInt("v", 0));
                    else if ("l".equals(t)) e.putLong(k, o.optLong("v", 0));
                    else if ("b".equals(t)) e.putBoolean(k, o.optBoolean("v", false));
                    else e.putString(k, o.optString("v", ""));
                }
            }
            e.apply();
        }
        Store.get(c).clearCache();

        int n = 0;
        if (words != null) {
            File f = new File(c.getFilesDir(), "user_words.jsonl");
            OutputStreamWriter out = new OutputStreamWriter(new FileOutputStream(f, false), "UTF-8");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < words.length(); i++) {
                JSONObject w = words.optJSONObject(i);
                if (w == null) continue;
                sb.append(w.toString()).append('\n');
                n++;
                if (sb.length() > 48 * 1024) {
                    out.write(sb.toString());
                    sb.setLength(0);
                }
            }
            if (sb.length() > 0) out.write(sb.toString());
            out.close();
        }
        // sentences and the user's corrections to the bundled ones
        JSONArray sents = root.optJSONArray("sentences");
        if (sents != null) {
            OutputStreamWriter so = new OutputStreamWriter(
                    new FileOutputStream(new File(c.getFilesDir(), "user_sentences.jsonl"), false), "UTF-8");
            for (int i = 0; i < sents.length(); i++) {
                JSONObject x = sents.optJSONObject(i);
                if (x != null) so.write(x.toString() + "\n");
            }
            so.close();
        }
        JSONObject edits = root.optJSONObject("sentence_edits");
        if (edits != null) {
            OutputStreamWriter eo = new OutputStreamWriter(
                    new FileOutputStream(new File(c.getFilesDir(), "sentence_edits.json"), false), "UTF-8");
            eo.write(edits.toString());
            eo.close();
        }
        Content.reload(c);

        Data.reloadUserWords(c);
        // A backup from before the vocabulary was bundled carries no words; let the app seed
        // them again on the next launch instead of leaving an empty vocabulary screen.
        if (Data.wordCount() == 0) Store.get(c).setSeeded(false);
        return n + " " + Lang.s("كلمة");
    }

    /** A suggested file name that says what it is. */
    public static String fileName() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        return "nihongo-backup-" + cal.get(java.util.Calendar.YEAR) + "-"
                + Store.two(cal.get(java.util.Calendar.MONTH) + 1) + "-"
                + Store.two(cal.get(java.util.Calendar.DAY_OF_MONTH)) + ".json";
    }

    public static String readAll(Context c, java.io.InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        int total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > 32 * 1024 * 1024) break;
            bos.write(buf, 0, n);
        }
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }
}
