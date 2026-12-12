package com.zaid.nihongo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One parser for a vocabulary file, used by the import screen and by the bundled seed.
 *
 * A bad entry is skipped and counted; it never aborts the rest of the file. Duplicates are
 * recognised by the same id the app gives an imported word, so seeding the bundled file and
 * later importing the same file cannot double the vocabulary.
 */
public final class VocabFile {

    public static final int MAX_WARNINGS = 200;

    public static class Result {
        public final List<Word> words = new ArrayList<Word>();
        public final List<String> warnings = new ArrayList<String>();
        public final Map<String, String> groups = new LinkedHashMap<String, String>();
        public int skipped = 0;
        public int warningTotal = 0;
        public int failed = 0;

        void warn(String s) {
            warningTotal++;
            if (warnings.size() < MAX_WARNINGS) warnings.add(s);
        }
    }

    private VocabFile() { }

    /** The id the app stores for a word; the same text always gives the same id. */
    public static String idFor(String japanese, String meaningAr) {
        return "w-u" + Integer.toHexString((japanese + "|" + meaningAr).hashCode());
    }

    /** True when the text looks like JSON we can read (an array, or an object with words). */
    public static boolean looksLikeJson(String text) {
        String t = text == null ? "" : text.trim();
        return t.startsWith("[") || t.startsWith("{");
    }

    /** Reads a JSON vocabulary file. Never throws on a single bad entry. */
    public static Result parseJson(String text, Set<String> existingIds) {
        Result out = new Result();
        Set<String> seenIds = new HashSet<String>();
        Set<String> seenJapanese = new HashSet<String>();
        JSONArray arr;
        try {
            String t = text.trim();
            if (t.startsWith("{")) {
                JSONObject root = new JSONObject(t);
                JSONArray gs = root.optJSONArray("groups");
                if (gs != null) {
                    for (int i = 0; i < gs.length(); i++) {
                        JSONObject g = gs.optJSONObject(i);
                        if (g == null) continue;
                        String id = g.optString("id", "");
                        if (!id.isEmpty()) out.groups.put(id, g.optString("ar", id));
                    }
                }
                arr = root.optJSONArray("words");
                if (arr == null) arr = new JSONArray();
            } else {
                arr = new JSONArray(t);
            }
        } catch (Throwable e) {
            out.failed++;
            out.warn("تعذر تحليل الملف: " + e.getMessage());
            return out;
        }

        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = null;
            try {
                o = arr.optJSONObject(i);
            } catch (Throwable ignored) {
            }
            if (o == null) {
                out.skipped++;
                continue;
            }
            try {
                add(out, o, existingIds, seenIds, seenJapanese);
            } catch (Throwable e) {
                out.skipped++;
                out.failed++;
            }
        }
        return out;
    }

    private static void add(Result out, JSONObject o, Set<String> existingIds,
                            Set<String> seenIds, Set<String> seenJapanese) {
        String japanese = clean(o.optString("japanese", o.optString("word", "")));
        String meaning = clean(o.optString("meaning_ar", o.optString("meaning", "")));
        String readingAr = clean(o.optString("reading_ar", ""));
        String readingJa = clean(o.optString("reading_ja", o.optString("reading", "")));
        String romaji = clean(o.optString("romaji", ""));
        if (japanese.isEmpty() || meaning.isEmpty()) {
            out.skipped++;
            return;
        }
        String level = clean(o.optString("level", ""));
        String group = clean(o.optString("group", ""));
        if (group.isEmpty()) group = level.isEmpty() ? "imported" : level;
        String source = clean(o.optString("source", ""));

        String id = idFor(japanese, meaning);
        if (seenIds.contains(id) || (existingIds != null && existingIds.contains(id))) {
            out.warn("مكررة مع كلمات موجودة: " + japanese);
            out.skipped++;
            return;
        }
        if (seenJapanese.contains(japanese)) out.warn("نفس الكتابة اليابانية تكررت: " + japanese);
        seenIds.add(id);
        seenJapanese.add(japanese);

        if (readingAr.isEmpty() && readingJa.isEmpty() && romaji.isEmpty()) out.warn("بلا نطق: " + japanese);
        if (source.isEmpty()) out.warn("بلا مصدر: " + japanese);

        Word w = new Word();
        w.id = id;
        w.japanese = japanese;
        w.readingAr = readingAr;
        w.readingJa = readingJa;
        w.romaji = romaji;
        w.meaningAr = meaning;
        w.meaningEn = clean(o.optString("meaning_en", ""));
        w.pos = clean(o.optString("pos", ""));
        w.kind = Word.kindOf(w.pos);
        w.topic = clean(o.optString("topic", ""));
        if (w.topic.isEmpty()) w.topic = "غير مصنف";
        w.level = level;
        w.group = group;
        w.source = source;
        w.ttsJa = japanese;
        out.words.add(w);
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
}
