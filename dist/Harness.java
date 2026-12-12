import android.content.Context;
import com.zaid.nihongo.Data;
import com.zaid.nihongo.Kana;
import com.zaid.nihongo.Srs;
import com.zaid.nihongo.Store;
import com.zaid.nihongo.Word;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Harness {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) {
            fails++;
            System.out.println("FAIL: " + msg);
        }
    }

    public static void main(String[] args) throws Exception {
        Context ctx = new Context(args[0]);
        Data.load(ctx);

        check(Data.all().size() == 208, "kana count 208, got " + Data.all().size());
        check(Data.of("hiragana", null).size() == 104, "hiragana 104, got " + Data.of("hiragana", null).size());
        check(Data.of("katakana", null).size() == 104, "katakana 104, got " + Data.of("katakana", null).size());
        Set<String> ids = new HashSet<String>();
        for (Kana k : Data.all()) {
            check(ids.add(k.id), "duplicate id " + k.id);
            check(!k.ch.isEmpty() && !k.romaji.isEmpty() && !k.ar.isEmpty(), "empty field " + k.id);
            check(!k.rowAr.isEmpty() && !k.source.isEmpty(), "missing row/source " + k.id);
            check(k.ttsJa.equals(k.ch), "tts_ja mismatch " + k.id);
        }
        check(Data.of("hiragana", "base").size() == 46, "hira base 46");
        check(Data.of("hiragana", "dakuten").size() == 25, "hira dakuten 25");
        check(Data.of("hiragana", "yoon").size() == 33, "hira yoon 33");
        check(Data.of("katakana", "base").size() == 46, "kata base 46");
        check(Data.of("katakana", "dakuten").size() == 25, "kata dakuten 25");
        check(Data.of("katakana", "yoon").size() == 33, "kata yoon 33");
        check(Data.words().size() == 10, "10 demo words loaded, got " + Data.words().size());
        check(Data.byId("h-ta-chi") != null && Data.byId("h-ta-chi").ch.equals("ち"), "lookup by id");
        System.out.println("data: " + Data.all().size() + " kana, rows ok");

        long day = 20000;
        int[] s = Srs.next(null, Srs.GOOD, day);
        check(s[2] == 1 && s[3] == day + 1, "good#1 interval 1 due+1, got " + s[2] + "/" + s[3]);
        check(s[1] == 250, "ef stays 2.50 after good, got " + s[1]);
        s = Srs.next(s, Srs.GOOD, day + 1);
        check(s[2] == 6, "good#2 interval 6, got " + s[2]);
        s = Srs.next(s, Srs.GOOD, day + 7);
        check(s[2] == 15, "good#3 interval 15, got " + s[2]);
        int[] easy = Srs.next(null, Srs.EASY, day);
        check(easy[1] == 260, "easy raises ef to 2.60, got " + easy[1]);
        int[] hard = Srs.next(null, Srs.HARD, day);
        check(hard[1] == 236, "hard lowers ef to 2.36, got " + hard[1]);
        int[] again = Srs.next(new int[]{3, 250, 15, (int) day + 15, 0}, Srs.AGAIN, day);
        check(again[0] == 0 && again[2] == 1 && again[3] == day && again[4] == 1, "again resets reps/due/lapses");
        int[] floor = null;
        for (int i = 0; i < 20; i++) floor = Srs.next(floor, Srs.HARD, day);
        check(floor[1] >= 130, "ef never below 1.30, got " + floor[1]);
        System.out.println("srs: intervals " + s[2] + ", ef floor " + floor[1]);

        Store st = Store.get(ctx);
        check(st.dueCount() == 0, "no due cards at start");
        List<Kana> fresh = st.newKana(10);
        check(fresh.size() == 10, "10 new cards offered, got " + fresh.size());
        Random r = new Random(7);
        int graded = 0;
        for (int round = 0; round < 40; round++) {
            List<Kana> due = st.dueKana();
            List<Kana> add = st.newKana(3);
            List<Kana> session = new ArrayList<Kana>(due);
            session.addAll(add);
            if (session.isEmpty()) break;
            for (Kana k : session) {
                int q;
                int roll = r.nextInt(100);
                if (roll < 12) q = Srs.AGAIN;
                else if (roll < 30) q = Srs.HARD;
                else if (roll < 85) q = Srs.GOOD;
                else q = Srs.EASY;
                int[] next = Srs.next(st.card(k.id), q, st.today());
                check(next[3] >= st.today(), "due never in the past after grading " + k.id);
                check(next[2] >= 1, "interval at least 1 day " + k.id);
                st.saveCard(k.id, next);
                graded++;
            }
            st.touchStudy();
            if (graded > 900) break;
        }
        check(graded > 0, "graded cards");
        int started = st.countKana(null, null, 2) + st.countKana(null, null, 1);
        check(started > 0, "started counter grows, got " + started);
        check(st.countKana(null, null, 0) == 208, "total 208");
        check(st.countKana(null, null, 1) + st.countKana(null, null, 2) + st.countKana(null, null, 3) == 208, "counters partition");
        check(st.streak() >= 1, "streak starts at 1 after study, got " + st.streak());
        System.out.println("store: graded " + graded + ", learned " + st.countKana(null, null, 1)
                + ", in progress " + st.countKana(null, null, 2) + ", new " + st.countKana(null, null, 3)
                + ", streak " + st.streak());

        // learned transition: two good reviews must mark a card learned and push it out of today's due list
        long t0 = st.today();
        Kana probe = Data.byId("h-a-a");
        int[] c1 = Srs.next(null, Srs.GOOD, t0);
        st.saveCard(probe.id, c1);
        check(!st.learned(probe.id), "not learned after one review");
        int[] c2 = Srs.next(c1, Srs.GOOD, t0 + 1);
        st.saveCard(probe.id, c2);
        check(st.learned(probe.id), "learned after two good reviews, interval " + c2[2]);
        check(c2[3] == t0 + 7, "due at t0+7, got " + c2[3]);
        boolean inDue = false;
        for (Kana k : st.dueKana()) if (k.id.equals(probe.id)) inDue = true;
        check(!inDue, "learned card is not due today");

        List<Kana> pool = new ArrayList<Kana>();
        for (Kana k : Data.all()) if (st.card(k.id) != null) pool.add(k);
        check(pool.size() >= 4, "quiz pool size " + pool.size());
        int qcount = 0, ambiguous = 0;
        for (int t = 0; t < 200; t++) {
            Random qr = new Random(t);
            List<Kana> picked = new ArrayList<Kana>(pool);
            Collections.shuffle(picked, qr);
            for (int i = 0; i < 10; i++) {
                Kana k = picked.get(i % picked.size());
                int type = i % 2;
                Set<String> seen = new HashSet<String>();
                List<String> opts = new ArrayList<String>();
                String correct = type == 0 ? k.ar : k.ch;
                seen.add(correct);
                opts.add(correct);
                int guard = 0;
                while (opts.size() < 4 && guard++ < 800) {
                    Kana o = Data.all().get(qr.nextInt(Data.all().size()));
                    if (type == 1 && o.ar.equals(k.ar)) continue;
                    String lab = type == 0 ? o.ar : o.ch;
                    if (seen.add(lab)) opts.add(lab);
                }
                Collections.shuffle(opts, qr);
                check(opts.size() == 4, "4 options");
                check(new HashSet<String>(opts).size() == 4, "unique options");
                check(opts.contains(correct), "correct option present");
                if (type == 1) {
                    for (String o : opts) {
                        if (!o.equals(k.ch)) {
                            Kana other = null;
                            for (Kana c : Data.all()) if (c.ch.equals(o)) { other = c; break; }
                            if (other != null && other.ar.equals(k.ar)) ambiguous++;
                        }
                    }
                }
                qcount++;
            }
        }
        check(ambiguous == 0, "ambiguous Arabic-to-char options: " + ambiguous);
        System.out.println("quiz: " + qcount + " questions generated, ambiguous " + ambiguous);

        // ---------- phase 2: readings, vocabulary, weak counters, import ----------
        check("شي".equals(Data.byId("h-sa-shi").ar), "shi reading is شي");
        check("تشي".equals(Data.byId("h-ta-chi").ar), "chi reading is تشي");
        check("تسُو".equals(Data.byId("h-ta-tsu").ar), "tsu reading is تسُو");
        check("كو".equals(Data.byId("h-ka-ko").ar), "ko reading is كو");
        check("كُو".equals(Data.byId("h-ka-ku").ar), "ku reading is كُو");

        check(Data.words().size() == 10, "10 demo words, got " + Data.words().size());
        check(Data.groups().size() >= 5, "5 groups, got " + Data.groups().size());
        check(Data.wordsOf("greetings").size() == 6, "6 greeting words");
        check(Data.wordsOf("numbers").size() == 4, "4 number words");
        check(Data.wordsOf("days").isEmpty(), "days group empty by design");
        for (Word w : Data.words()) {
            check(!w.japanese.isEmpty() && !w.meaningAr.isEmpty(), "word fields " + w.id);
            check(w.source.contains("تجريبي"), "demo source flagged: " + w.source);
        }

        // words enter the same scheduler through addToReview
        Word word = Data.wordsOf("greetings").get(0);
        check(!st.started(word.id), "word not started before adding");
        st.addToReview(word.id);
        check(st.started(word.id), "word started after addToReview");
        boolean dueNow = false;
        for (Word w : st.dueWords()) if (w.id.equals(word.id)) dueNow = true;
        check(dueNow, "added word is due today");
        int[] ws = Srs.next(st.card(word.id), Srs.GOOD, st.today());
        check(ws[2] == 1, "word first interval 1 day, got " + ws[2]);

        // weakness counters
        st.bumpWrong("h-a-a");
        st.bumpWrong("h-a-a");
        st.bumpWrong(word.id);
        check(st.weakIds(10).get(0).equals("h-a-a"), "weakest item first");
        check(st.wrong("h-a-a") == 2, "wrong counter");

        // import: addUserWords persists and dedupes
        Word imported = new Word();
        imported.id = "w-utest";
        imported.japanese = "テスト";
        imported.readingAr = "تيسُوتو";
        imported.meaningAr = "اختبار";
        imported.group = "imported";
        imported.source = "اختبار آلي";
        List<Word> batch = new ArrayList<Word>();
        batch.add(imported);
        int added = Data.addUserWords(ctx, batch);
        check(added == 1, "one word imported, got " + added);
        check(Data.wordById("w-utest") != null, "imported word in memory");
        check(Data.addUserWords(ctx, batch) == 0, "duplicate import rejected");
        check(Data.words().size() == 11, "11 words after import");

        // vocabulary quiz option generation: 4 distinct options, one correct, no ambiguous prompt
        int vq = 0, vamb = 0;
        for (int t = 0; t < 200; t++) {
            Random qr = new Random(t * 31 + 7);
            List<Word> wpool = Data.words();
            for (int i = 0; i < 10; i++) {
                Word item = wpool.get(qr.nextInt(wpool.size()));
                boolean jaToAr = (i % 2 == 1);
                String prompt = jaToAr ? item.japanese : item.meaningAr;
                String correct = jaToAr ? item.meaningAr : item.japanese;
                List<String> opts = new ArrayList<String>();
                Set<String> seen2 = new HashSet<String>();
                seen2.add(correct);
                opts.add(correct);
                List<Word> cands = new ArrayList<Word>(wpool);
                Collections.shuffle(cands, qr);
                for (Word c : cands) {
                    if (opts.size() >= 4) break;
                    String promptSide = jaToAr ? c.japanese : c.meaningAr;
                    if (promptSide.equals(prompt)) continue;
                    String label = jaToAr ? c.meaningAr : c.japanese;
                    if (seen2.add(label)) opts.add(label);
                }
                check(opts.size() == 4, "vocab 4 options");
                check(opts.contains(correct), "vocab correct present");
                for (String o : opts) {
                    if (o.equals(correct)) continue;
                    for (Word c : wpool) {
                        String label = jaToAr ? c.meaningAr : c.japanese;
                        String promptSide = jaToAr ? c.japanese : c.meaningAr;
                        if (label.equals(o) && promptSide.equals(prompt)) vamb++;
                    }
                }
                vq++;
            }
        }
        check(vamb == 0, "ambiguous vocab options: " + vamb);
        System.out.println("vocab quiz: " + vq + " questions, ambiguous " + vamb);

        System.out.println(fails == 0 ? "ALL CHECKS PASSED" : (fails + " CHECKS FAILED"));
        if (fails > 0) System.exit(1);
    }
}
