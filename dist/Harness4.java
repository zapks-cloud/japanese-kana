import android.content.Context;
import com.zaid.nihongo.Data;
import com.zaid.nihongo.VocabFile;
import com.zaid.nihongo.Word;

import java.io.File;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.Set;

/** The real 2.4 MB vocabulary file, parsed by the same code the app ships, plus the seed path. */
public class Harness4 {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) { fails++; System.out.println("FAIL: " + msg); }
    }

    static String read(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    public static void main(String[] args) throws Exception {
        String text = read(new File(args[1]));
        System.out.println("file " + text.length() + " chars");

        long t0 = System.currentTimeMillis();
        VocabFile.Result r = VocabFile.parseJson(text, new HashSet<String>());
        long t1 = System.currentTimeMillis();
        System.out.println("parsed " + r.words.size() + " words, skipped " + r.skipped
                + ", failed " + r.failed + ", in " + (t1 - t0) + " ms");
        check(r.words.size() == 8107, "8107 words, got " + r.words.size());
        check(r.failed == 0, "no entry threw, got " + r.failed);
        check(r.groups.size() == 5, "5 level groups, got " + r.groups.size());

        int noRomaji = 0, noPos = 0, noReading = 0;
        for (Word w : r.words) {
            if (w.romaji.isEmpty()) noRomaji++;
            if (w.pos.isEmpty()) noPos++;
            if (w.reading().isEmpty()) noReading++;
        }
        System.out.println("without romaji " + noRomaji + ", without pos " + noPos
                + ", without any reading " + noReading);
        check(noReading == 0, "every word shows a reading");

        // same file twice: nothing new
        Set<String> ids = new HashSet<String>();
        for (Word w : r.words) ids.add(w.id);
        VocabFile.Result again = VocabFile.parseJson(text, ids);
        check(again.words.isEmpty(), "second pass adds nothing, got " + again.words.size());

        // a broken file must survive: one good entry, one without a meaning, one not an object
        String broken = "[{\"japanese\":\"\\u3042\",\"meaning_ar\":\"\\u0623\"},"
                + "{\"japanese\":\"\\u3044\"}, 7, {\"japanese\":\"\\u3046\",\"meaning_ar\":\"\\u0621\"}]";
        VocabFile.Result b = VocabFile.parseJson(broken, null);
        check(b.words.size() == 2, "two usable entries survive, got " + b.words.size());
        check(b.skipped == 2, "two entries skipped, got " + b.skipped);
        VocabFile.Result junk = VocabFile.parseJson("{not json", null);
        check(junk.words.isEmpty() && junk.failed == 1, "a broken file reports failure, no crash");

        // the seed path the app runs on first launch
        Context ctx = new Context(args[0]);
        Data.load(ctx);
        check(Data.wordCount() == 10, "10 demo words before seeding, got " + Data.wordCount());
        long s0 = System.currentTimeMillis();
        Data.seedBundled(ctx);
        long s1 = System.currentTimeMillis();
        System.out.println("seed " + (s1 - s0) + " ms, words now " + Data.wordCount());
        check(Data.wordCount() == 8117, "8117 words after seeding, got " + Data.wordCount());
        check(Data.wordsOf("n5").size() == 582, "n5 582, got " + Data.wordsOf("n5").size());
        check(Data.wordsOf("n1").size() == 3454, "n1 3454, got " + Data.wordsOf("n1").size());
        int before = Data.wordCount();
        Data.seedBundled(ctx);
        check(Data.wordCount() == before, "seeding twice adds nothing, got " + Data.wordCount());

        if (fails == 0) System.out.println("ALL CHECKS PASSED (vocabulary file and seed)");
        else System.out.println(fails + " FAILURES");
    }
}
