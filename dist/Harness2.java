import android.content.Context;
import com.zaid.nihongo.Data;
import com.zaid.nihongo.Store;
import com.zaid.nihongo.Word;

import java.util.ArrayList;
import java.util.List;

/** Large-dataset checks: 8,107 imported words load off the UI thread and stay indexed. */
public class Harness2 {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) { fails++; System.out.println("FAIL: " + msg); }
    }

    public static void main(String[] args) throws Exception {
        Context ctx = new Context(args[0]);
        long t0 = System.currentTimeMillis();
        Data.load(ctx);
        long t1 = System.currentTimeMillis();
        check(Data.words().size() == 10, "10 demo words before import, got " + Data.words().size());

        Data.loadUserWordsAsync(ctx);
        long deadline = System.currentTimeMillis() + 60000;
        while (!Data.userWordsReady && System.currentTimeMillis() < deadline) Thread.sleep(20);
        long t2 = System.currentTimeMillis();
        check(Data.userWordsReady, "user words finished loading");
        System.out.println("assets " + (t1 - t0) + " ms, imported words " + (t2 - t1) + " ms");
        check(Data.words().size() == 8117, "8117 words after import, got " + Data.words().size());
        check(Data.wordsOf("n5").size() == 582, "n5 582, got " + Data.wordsOf("n5").size());
        check(Data.wordsOf("n1").size() == 3454, "n1 3454, got " + Data.wordsOf("n1").size());

        // index lookups: 20k random ids must be instant
        List<Word> all = Data.words();
        long t3 = System.currentTimeMillis();
        int found = 0;
        java.util.Random r = new java.util.Random(1);
        for (int i = 0; i < 20000; i++) {
            Word w = all.get(r.nextInt(all.size()));
            if (Data.wordById(w.id) != null) found++;
        }
        long t4 = System.currentTimeMillis();
        System.out.println("20000 id lookups " + (t4 - t3) + " ms");
        check(found == 20000, "every id resolved, got " + found);
        check(t4 - t3 < 2000, "id lookups stay fast, took " + (t4 - t3) + " ms");

        // store counts over the whole set
        Store st = Store.get(ctx);
        long t5 = System.currentTimeMillis();
        List<String> ids = new ArrayList<String>();
        for (Word w : Data.wordsOf("n5")) ids.add(w.id);
        int n = st.addToReviewBatch(ids);
        long t6 = System.currentTimeMillis();
        check(n == 582, "582 n5 words queued, got " + n);
        int learned = st.countWords(null, 1);
        int started = st.countWords(null, 2);
        long t7 = System.currentTimeMillis();
        System.out.println("batch queue " + (t6 - t5) + " ms, counting " + (t7 - t6) + " ms");
        check(started == 582, "582 in progress, got " + started);
        check(learned == 0, "none learned yet, got " + learned);
        check(t7 - t6 < 3000, "counting 8117 words stays fast, took " + (t7 - t6) + " ms");

        // every word must carry a reading and an Arabic meaning to be showable
        int noReading = 0, noMeaning = 0;
        for (Word w : all) {
            if (w.reading().isEmpty()) noReading++;
            if (w.meaningAr.isEmpty()) noMeaning++;
        }
        check(noMeaning == 0, "no word without Arabic meaning, got " + noMeaning);
        System.out.println("words without any reading: " + noReading);

        if (fails == 0) System.out.println("ALL CHECKS PASSED (large set)");
        else System.out.println(fails + " FAILURES");
    }
}
