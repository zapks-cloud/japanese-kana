package com.zaid.nihongo;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ImportActivity extends BaseActivity {

    private static final int REQ = 11;
    /** A full JLPT file is a couple of megabytes; do not cut it off. */
    private static final int MAX_BYTES = 32 * 1024 * 1024;
    private static final int MAX_WARNINGS = 200;

    private final List<Word> parsed = new ArrayList<Word>();
    private final List<Sentence> parsedSentences = new ArrayList<Sentence>();
    private boolean sentenceMode = false;
    private final List<String> warnings = new ArrayList<String>();
    private final Set<String> seenIds = new HashSet<String>();
    private final Set<String> seenJapanese = new HashSet<String>();
    private final Map<String, String> groupLabels = new LinkedHashMap<String, String>();
    private int skipped = 0;
    private int warningTotal = 0;
    private LinearLayout previewBox;
    private TextView pickButton;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        render();
    }

    private void render() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_plain, R.drawable.bg_light_plain);
        topBar(Lang.s("استيراد المفردات"), 1);
        LinearLayout body = scrollBody();

        LinearLayout info = Ui.card(this, P, 20, true);
        info.addView(Ui.tv(this, Lang.s("المفردات الكاملة مدمجة في التطبيق"), 15, P.ink, true));
        info.addView(Ui.tv(this, Lang.s("٨٬١٠٧ كلمة من N5 إلى N1 مثبتة مسبقا. الاستيراد لإضافة ملفك الخاص، والمكرر يُرفض."), 12, P.muted, false));
        info.addView(Ui.gap(this, 10));
        info.addView(Ui.tv(this, Lang.s("كيف يكون الملف"), 13, P.ink, true));
        TextView f = Ui.tv(this, "JSON: مصفوفة كلمات، أو كائن فيه مفتاح words.\n"
                + "CSV: أول سطر عناوين، أو خمسة أعمدة بالترتيب.\n"
                + Lang.s("الحقول: japanese، reading_ar أو reading_ja و romaji، meaning_ar، pos، level، group، source."), 12, P.muted, false);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(this, 8);
        f.setLayoutParams(flp);
        info.addView(f);
        TextView sample = Ui.tv(this, "{\"japanese\":\"こんにちは\",\"reading_ja\":\"こんにちは\","
                + "\"romaji\":\"konnichiwa\",\"meaning_ar\":\"مرحبا\",\"group\":\"greetings\",\"source\":\"درس 1\"}", 11, P.primary, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 8);
        sample.setLayoutParams(slp);
        info.addView(sample);
        body.addView(info);
        body.addView(Ui.gap(this, 14));

        pickButton = Ui.button(this, P, Lang.s("اختر ملفا من الجهاز"), P.primary, P.onPrimary, 15);
        pickButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickFile(); }
        });
        body.addView(pickButton);
        body.addView(Ui.gap(this, 14));

        previewBox = Ui.column(this);
        body.addView(previewBox);
    }

    private void pickFile() {
        if (busy) return;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "text/csv",
                "text/comma-separated-values", "application/octet-stream"});
        try {
            startActivityForResult(i, REQ);
        } catch (Exception e) {
            info(Lang.s("تعذر"), Lang.s("لا يوجد تطبيق لاختيار الملفات على هذا الجهاز."));
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ || res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        showBusy(Lang.s("جارٍ قراءة الملف..."));
        new Thread(new Runnable() {
            public void run() {
                final String text = read(uri);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (text == null) {
                            clearBusy();
                            info(Lang.s("تعذر القراءة"), Lang.s("لم أستطع قراءة الملف. جرّب ملفا نصيا صغيرا بترميز UTF-8."));
                            return;
                        }
                        showBusy(Lang.s("جارٍ تحليل ") + (text.length() / 1024) + Lang.s(" كيلوبايت..."));
                        parseAsync(text);
                    }
                });
            }
        }).start();
    }

    private void showBusy(String msg) {
        busy = true;
        if (pickButton != null) {
            pickButton.setEnabled(false);
            pickButton.setAlpha(0.6f);
        }
        previewBox.removeAllViews();
        LinearLayout card = Ui.card(this, P, 20, true);
        card.addView(Ui.tv(this, msg, 14, P.ink, true));
        card.addView(Ui.tv(this, Lang.s("الملفات الكبيرة تأخذ لحظات. لا تغلق الشاشة."), 11, P.muted, false));
        previewBox.addView(card);
    }

    private void clearBusy() {
        busy = false;
        if (pickButton != null) {
            pickButton.setEnabled(true);
            pickButton.setAlpha(1f);
        }
    }

    private String read(Uri uri) {
        BufferedReader r = null;
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) return null;
            r = new BufferedReader(new InputStreamReader(in, "UTF-8"), 32768);
            StringBuilder sb = new StringBuilder(256 * 1024);
            char[] buf = new char[16384];
            int n;
            while ((n = r.read(buf)) > 0) {
                sb.append(buf, 0, n);
                if (sb.length() > MAX_BYTES) break;
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignored) { }
        }
    }

    private void parseAsync(final String text) {
        new Thread(new Runnable() {
            public void run() {
                parse(text);
                runOnUiThread(new Runnable() {
                    public void run() {
                        clearBusy();
                        showPreview();
                    }
                });
            }
        }).start();
    }

    private void parse(String text) {
        parsedSentences.clear();
        sentenceMode = false;
        parsed.clear();
        warnings.clear();
        seenIds.clear();
        seenJapanese.clear();
        groupLabels.clear();
        skipped = 0;
        warningTotal = 0;
        if (parseSentences(text)) return;
        if (VocabFile.looksLikeJson(text)) {
            Set<String> existing = new HashSet<String>();
            for (Word w : Data.words()) existing.add(w.id);
            VocabFile.Result r = VocabFile.parseJson(text, existing);
            parsed.addAll(r.words);
            groupLabels.putAll(r.groups);
            skipped = r.skipped;
            warningTotal = r.warningTotal;
            for (String w : r.warnings) {
                if (warnings.size() < VocabFile.MAX_WARNINGS) warnings.add(w);
            }
        } else {
            parseCsv(text);
        }
    }

    /** Sentences: a JSON object with a sentences array, or entries that carry a words array. */
    private boolean parseSentences(String text) {
        String t = text.trim();
        if (!VocabFile.looksLikeJson(t)) return false;
        try {
            JSONArray arr;
            if (t.startsWith("{")) {
                JSONObject root = new JSONObject(t);
                arr = root.optJSONArray("sentences");
                JSONArray gs = root.optJSONArray("groups");
                if (gs != null) {
                    for (int i = 0; i < gs.length(); i++) {
                        JSONObject g = gs.optJSONObject(i);
                        if (g == null) continue;
                        String id = g.optString("id", "");
                        if (!id.isEmpty()) groupLabels.put(id, g.optString("ar", id));
                    }
                }
                if (arr == null) return false;
            } else {
                arr = new JSONArray(t);
                JSONObject first = arr.optJSONObject(0);
                if (first == null || !first.has("words")) return false;
            }
            Set<String> seen = new HashSet<String>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) { skipped++; continue; }
                String japanese = o.optString("japanese", "").trim();
                String meaning = o.optString("meaning_ar", "").trim();
                if (japanese.isEmpty() || meaning.isEmpty()) {
                    skipped++;
                    warn("جملة ناقصة: " + japanese);
                    continue;
                }
                String id = Sentence.idFor(japanese);
                if (Content.byId(id) != null || seen.contains(id)) {
                    skipped++;
                    warn("جملة مكررة: " + japanese);
                    continue;
                }
                seen.add(id);
                Sentence x = new Sentence();
                x.id = id;
                x.japanese = japanese;
                x.readingAr = o.optString("reading_ar", "").trim();
                x.meaningAr = meaning;
                x.group = o.optString("group", "imported").trim();
                if (x.group.isEmpty()) x.group = "imported";
                x.source = o.optString("source", "").trim();
                JSONArray w = o.optJSONArray("words");
                if (w != null && w.length() > 0) {
                    List<String> ws = new ArrayList<String>();
                    for (int k = 0; k < w.length(); k++) {
                        String v = w.optString(k, "").trim();
                        if (!v.isEmpty()) ws.add(v);
                    }
                    x.words = ws.toArray(new String[0]);
                }
                if (x.words.length < 2) {
                    skipped++;
                    warn("جملة بلا كلمات للترتيب: " + japanese);
                    continue;
                }
                if (x.source.isEmpty()) warn("بلا مصدر: " + japanese);
                parsedSentences.add(x);
            }
            sentenceMode = true;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void parseCsv(String text) {
        String[] lines = text.split("\\r?\\n");
        if (lines.length == 0) return;
        int cJa = 0, cReading = 1, cMeaning = 2, cGroup = 3, cSource = 4;
        int start = 0;
        String[] first = splitCsv(lines[0]);
        boolean header = false;
        for (int i = 0; i < first.length; i++) {
            String h = first[i].trim().toLowerCase();
            if (h.contains("japanese") || h.contains("word") || h.equals("ja")) {
                header = true;
                cJa = i;
            } else if (h.contains("reading")) cReading = i;
            else if (h.contains("meaning") || h.contains("translation")) cMeaning = i;
            else if (h.contains("group") || h.contains("category")) cGroup = i;
            else if (h.contains("source")) cSource = i;
        }
        if (header) start = 1;
        for (int i = start; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) continue;
            String[] c = splitCsv(lines[i]);
            add(cell(c, cJa), cell(c, cReading), "", "",
                    cell(c, cMeaning), "", "", "", cell(c, cGroup), cell(c, cSource));
        }
    }

    private String cell(String[] c, int i) {
        return i >= 0 && i < c.length ? c[i].trim() : "";
    }

    private String[] splitCsv(String line) {
        List<String> out = new ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else quoted = !quoted;
            } else if (ch == ',' && !quoted) {
                out.add(cur.toString());
                cur.setLength(0);
            } else cur.append(ch);
        }
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }

    private void warn(String s) {
        warningTotal++;
        if (warnings.size() < MAX_WARNINGS) warnings.add(s);
    }

    private void add(String japanese, String readingAr, String readingJa, String romaji,
                     String meaning, String meaningEn, String pos, String level,
                     String group, String source) {
        japanese = japanese == null ? "" : japanese.trim();
        meaning = meaning == null ? "" : meaning.trim();
        readingAr = readingAr == null ? "" : readingAr.trim();
        readingJa = readingJa == null ? "" : readingJa.trim();
        romaji = romaji == null ? "" : romaji.trim();
        if (japanese.isEmpty()) { skipped++; return; }
        if (meaning.isEmpty()) { skipped++; return; }
        String g = group == null ? "" : group.trim();
        if (g.isEmpty()) g = (level == null || level.trim().isEmpty()) ? "imported" : level.trim();
        String id = "w-u" + Integer.toHexString((japanese + "|" + meaning).hashCode());
        if (Data.hasWord(id) || seenIds.contains(id)) {
            warn(Lang.s("مكررة مع كلمات موجودة: ") + japanese);
            skipped++;
            return;
        }
        if (seenJapanese.contains(japanese)) warn(Lang.s("نفس الكتابة اليابانية تكررت: ") + japanese);
        seenIds.add(id);
        seenJapanese.add(japanese);
        if (readingAr.isEmpty() && readingJa.isEmpty() && romaji.isEmpty()) warn(Lang.s("بلا نطق: ") + japanese);
        if (source == null || source.trim().isEmpty()) warn(Lang.s("بلا مصدر: ") + japanese);
        Word w = new Word();
        w.id = id;
        w.japanese = japanese;
        w.readingAr = readingAr;
        w.readingJa = readingJa;
        w.romaji = romaji;
        w.meaningAr = meaning;
        w.meaningEn = meaningEn == null ? "" : meaningEn.trim();
        w.pos = pos == null ? "" : pos.trim();
        w.level = level == null ? "" : level.trim();
        w.group = g;
        w.source = source == null ? "" : source.trim();
        w.ttsJa = japanese;
        parsed.add(w);
    }

    private void showPreview() {
        previewBox.removeAllViews();
        if (sentenceMode) {
            showSentencePreview();
            return;
        }
        if (parsed.isEmpty()) {
            LinearLayout card = Ui.card(this, P, 20, true);
            card.addView(Ui.tv(this, Lang.s("لم أجد كلمات صالحة"), 15, P.ink, true));
            card.addView(Ui.tv(this, Lang.s("تأكد من وجود الحقلين japanese و meaning_ar في كل سطر.")
                    + (skipped > 0 ? Lang.s(" تم تجاهل ") + skipped + Lang.s(" سطرا.") : ""), 12, P.muted, false));
            previewBox.addView(card);
            return;
        }

        LinearLayout card = Ui.card(this, P, 20, true);
        card.addView(Ui.tv(this, Lang.s("معاينة ") + parsed.size() + (parsed.size() == 1 ? Lang.s(" كلمة") : Lang.s(" كلمة")), 15, P.ink, true));
        if (skipped > 0) {
            TextView sk = Ui.tv(this, Lang.s("تم تجاهل ") + skipped + Lang.s(" سطرا (ناقص أو مكرر)"), 11, P.orange, false);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 4);
            sk.setLayoutParams(slp);
            card.addView(sk);
        }

        Map<String, Integer> perGroup = new LinkedHashMap<String, Integer>();
        for (Word w : parsed) {
            Integer n = perGroup.get(w.group);
            perGroup.put(w.group, n == null ? 1 : n + 1);
        }
        StringBuilder gs = new StringBuilder();
        for (Map.Entry<String, Integer> e : perGroup.entrySet()) {
            if (gs.length() > 0) gs.append(Lang.s("، "));
            String label = groupLabels.containsKey(e.getKey()) ? groupLabels.get(e.getKey()) : Data.groupName(e.getKey());
            gs.append(label).append(" (").append(e.getValue()).append(")");
        }
        card.addView(Ui.tv(this, Lang.s("المجموعات: ") + gs, 11, P.muted, false));

        int shown = 0;
        for (Word w : parsed) {
            if (shown++ >= 12) break;
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            LinearLayout t = Ui.column(this);
            t.setLayoutParams(Ui.lpW(1f));
            t.addView(Ui.jp(this, w.japanese, 18, P.ink));
            String r = w.reading();
            t.addView(Ui.tv(this, (r.isEmpty() ? "" : r + "   •   ") + w.meaningAr, 12, P.muted, false));
            row.addView(t);
            card.addView(row);
        }
        if (parsed.size() > 12) {
            card.addView(Ui.tv(this, Lang.s("و ") + (parsed.size() - 12) + Lang.s(" أخرى"), 11, P.muted, false));
        }
        previewBox.addView(card);
        previewBox.addView(Ui.gap(this, 10));

        if (!warnings.isEmpty()) {
            LinearLayout warn = Ui.card(this, P, 16, false);
            warn.setBackground(Ui.rr(this, Ui.blend(P.surface, P.orange, 0.14f), 16));
            warn.addView(Ui.tv(this, Lang.s("تنبيهات"), 13, P.ink, true));
            int shownW = 0;
            for (String s : warnings) {
                if (shownW++ >= 8) break;
                warn.addView(Ui.tv(this, "• " + s, 11, P.ink, false));
            }
            int rest = warningTotal - Math.min(8, warnings.size());
            if (rest > 0) {
                warn.addView(Ui.tv(this, Lang.s("و ") + rest + Lang.s(" تنبيها آخر"), 11, P.muted, false));
            }
            previewBox.addView(warn);
            previewBox.addView(Ui.gap(this, 10));
        }

        TextView save = Ui.button(this, P, Lang.s("احفظ ") + parsed.size() + Lang.s(" كلمة"), P.primary, P.onPrimary, 15);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { save(); }
        });
        previewBox.addView(save);
    }

    private void showSentencePreview() {
        if (parsedSentences.isEmpty()) {
            LinearLayout card = Ui.card(this, P, 20, true);
            card.addView(Ui.tv(this, "لم أجد جملا صالحة", 15, P.ink, true));
            card.addView(Ui.tv(this, "كل جملة تحتاج japanese و meaning_ar و words."
                    + (skipped > 0 ? " تم تجاهل " + skipped + " جملة." : ""), 12, P.muted, false));
            previewBox.addView(card);
            return;
        }
        LinearLayout card = Ui.card(this, P, 20, true);
        card.addView(Ui.tv(this, "معاينة " + parsedSentences.size() + " جملة", 15, P.ink, true));
        if (skipped > 0) card.addView(Ui.tv(this, "تم تجاهل " + skipped + " جملة", 11, P.orange, false));
        Map<String, Integer> per = new LinkedHashMap<String, Integer>();
        for (Sentence x : parsedSentences) {
            Integer n = per.get(x.group);
            per.put(x.group, n == null ? 1 : n + 1);
        }
        StringBuilder gs = new StringBuilder();
        for (Map.Entry<String, Integer> e : per.entrySet()) {
            if (gs.length() > 0) gs.append("، ");
            String label = groupLabels.containsKey(e.getKey()) ? groupLabels.get(e.getKey())
                    : Content.groupName(e.getKey());
            gs.append(label).append(" (").append(e.getValue()).append(")");
        }
        card.addView(Ui.tv(this, "المجموعات: " + gs, 11, P.muted, false));
        int shown = 0;
        for (Sentence x : parsedSentences) {
            if (shown++ >= 8) break;
            LinearLayout row = Ui.column(this);
            row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            row.addView(Ui.jp(this, x.japanese, 16, P.ink));
            row.addView(Ui.tv(this, x.meaningAr + (x.readingAr.isEmpty() ? "" : "   •   " + x.readingAr), 11, P.muted, false));
            card.addView(row);
        }
        if (parsedSentences.size() > 8) card.addView(Ui.tv(this, "و " + (parsedSentences.size() - 8) + " أخرى", 11, P.muted, false));
        previewBox.addView(card);
        previewBox.addView(Ui.gap(this, 10));

        if (!warnings.isEmpty()) {
            LinearLayout warn = Ui.card(this, P, 16, false);
            warn.setBackground(Ui.rr(this, Ui.blend(P.surface, P.orange, 0.14f), 16));
            warn.addView(Ui.tv(this, "تنبيهات", 13, P.ink, true));
            int w2 = 0;
            for (String w : warnings) {
                if (w2++ >= 8) break;
                warn.addView(Ui.tv(this, "• " + w, 11, P.ink, false));
            }
            if (warningTotal > 8) warn.addView(Ui.tv(this, "و " + (warningTotal - 8) + " تنبيها آخر", 11, P.muted, false));
            previewBox.addView(warn);
            previewBox.addView(Ui.gap(this, 10));
        }

        TextView save = Ui.button(this, P, "احفظ " + parsedSentences.size() + " جملة", P.primary, P.onPrimary, 15);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveSentences(); }
        });
        previewBox.addView(save);
    }

    private void saveSentences() {
        List<Sentence> toSave = new ArrayList<Sentence>(parsedSentences);
        int added = Content.addUserSentences(this, toSave);
        previewBox.removeAllViews();
        parsedSentences.clear();
        info("تم", "حُفظت " + added + " جملة من " + toSave.size() + ". تجدها في شاشة الجمل بشارة «مستورد».");
    }

    private void save() {
        if (busy || parsed.isEmpty()) return;
        busy = true;
        final List<Word> toSave = new ArrayList<Word>(parsed);
        final Map<String, String> labels = new LinkedHashMap<String, String>(groupLabels);
        showBusy(Lang.s("جارٍ حفظ ") + toSave.size() + Lang.s(" كلمة..."));
        new Thread(new Runnable() {
            public void run() {
                for (Map.Entry<String, String> e : labels.entrySet()) {
                    Data.ensureGroup(e.getKey(), e.getValue(), orderOf(e.getKey()));
                }
                for (Word w : toSave) Data.ensureGroup(w.group, w.group, orderOf(w.group));
                final int added = Data.addUserWords(ImportActivity.this, toSave);
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy = false;
                        if (pickButton != null) {
                            pickButton.setEnabled(true);
                            pickButton.setAlpha(1f);
                        }
                        previewBox.removeAllViews();
                        parsed.clear();
                        info(Lang.s("تم"), added == toSave.size()
                                ? Lang.s("حُفظت ") + added + Lang.s(" كلمة. تجدها في شاشة المفردات، وأضفها للمراجعة من هناك.")
                                : Lang.s("حُفظت ") + added + Lang.s(" كلمة من ") + toSave.size() + ".");
                    }
                });
            }
        }).start();
    }

    /** Keeps N5 first and N1 last: JLPT levels carry their number, other groups sit after them. */
    private static int orderOf(String id) {
        if (id == null) return 50;
        String s = id.toLowerCase();
        if (s.startsWith("n") && s.length() == 2 && Character.isDigit(s.charAt(1))) {
            return 10 + (6 - (s.charAt(1) - '0'));
        }
        return 50;
    }
}
