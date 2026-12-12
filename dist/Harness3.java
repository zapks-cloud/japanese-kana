import android.content.Context;
import com.zaid.nihongo.Backup;
import com.zaid.nihongo.Data;
import com.zaid.nihongo.Store;
import com.zaid.nihongo.Word;

import java.util.ArrayList;
import java.util.List;

/** Backup round trip: export everything, wipe, restore, compare. */
public class Harness3 {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) { fails++; System.out.println("FAIL: " + msg); }
    }

    public static void main(String[] args) throws Exception {
        Context ctx = new Context(args[0]);
        Data.load(ctx);
        Store s = Store.get(ctx);

        // state before the backup
        s.saveCard("h-a-a", new int[]{2, 300, 7, (int) s.today(), 1});
        s.touchStudy();
        s.setNewPerDay(15);
        s.setReminder(true, 21, 30);
        List<Word> words = new ArrayList<Word>();
        for (int i = 0; i < 3; i++) {
            Word w = new Word();
            w.id = "w-bk" + i;
            w.japanese = "テスト" + i;
            w.meaningAr = "اختبار" + i;
            w.group = "imported";
            w.source = "test";
            words.add(w);
        }
        Data.addUserWords(ctx, words);
        check(Data.words().size() == 13, "13 words before backup, got " + Data.words().size());

        String json = Backup.export(ctx);
        check(json.contains("\"prefs\"") && json.contains("\"words\""), "backup has prefs and words");
        System.out.println("backup size " + json.length() + " chars");

        // wipe everything the way a fresh install would look
        s.resetProgress();
        s.setNewPerDay(10);
        s.setReminder(true, 20, 0);
        check(s.card("h-a-a") == null, "card cleared before restore");

        String summary = Backup.restore(ctx, json);
        System.out.println("restore summary: " + summary);
        int[] card = s.card("h-a-a");
        check(card != null && card[2] == 7, "card state restored, got " + (card == null ? "null" : card[2]));
        check(s.newPerDay() == 15, "newPerDay restored, got " + s.newPerDay());
        check(s.reminderHour() == 21 && s.reminderMin() == 30, "reminder time restored");
        check(Data.wordById("w-bk0") != null, "imported word back in memory");
        check(Data.words().size() == 13, "13 words after restore, got " + Data.words().size());
        check(Data.wordsOf("n5").isEmpty(), "no phantom groups after restore");

        // a bad file must not be accepted
        boolean threw = false;
        try {
            Backup.restore(ctx, "{\"hello\":1}");
        } catch (Exception e) {
            threw = true;
        }
        check(threw, "invalid backup rejected");

        if (fails == 0) System.out.println("ALL CHECKS PASSED (backup)");
        else System.out.println(fails + " FAILURES");
    }
}
