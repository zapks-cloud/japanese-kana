import android.content.Context;
import com.zaid.nihongo.Data;
import com.zaid.nihongo.Word;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Topic classification of the bundled vocabulary. */
public class Harness7 {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) { fails++; System.out.println("FAIL: " + msg); }
    }

    public static void main(String[] args) throws Exception {
        Context ctx = new Context(args[0]);
        Data.load(ctx);
        Data.seedBundled(ctx);

        List<String> topics = Data.topics();
        int sum = 0;
        Set<String> seen = new HashSet<String>();
        for (String t : topics) {
            int n = Data.topicCount(t);
            sum += n;
            System.out.println(t + ": " + n);
            for (Word w : Data.wordsOfTopic(t)) check(seen.add(w.id), "word in one topic only: " + w.japanese);
        }
        System.out.println("topics " + topics.size() + ", words " + sum);
        check(sum == Data.wordCount(), "topics cover every word, " + sum + " of " + Data.wordCount());
        check(topics.contains("غير مصنف"), "unsorted topic present");
        check(topics.get(0).equals("الطعام"), "topics follow the agreed order, first is " + topics.get(0));

        int noTopic = 0, noLevel = 0;
        for (Word w : Data.words()) {
            if (w.topic == null || w.topic.isEmpty()) noTopic++;
            // the ten demo words that ship with the app carry no JLPT level
            if ((w.level == null || w.level.isEmpty()) && !w.id.startsWith("w-")) noLevel++;
        }
        check(noTopic == 0, "every word has a topic, missing " + noTopic);
        check(noLevel == 0, "every bundled JLPT word keeps its level, missing " + noLevel);

        if (fails == 0) System.out.println("ALL CHECKS PASSED (topics)");
        else System.out.println(fails + " FAILURES");
    }
}
