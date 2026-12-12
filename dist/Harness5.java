import com.zaid.nihongo.VocabFile;
import com.zaid.nihongo.Word;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Classification of the bundled file into the vocabulary screen's sections. */
public class Harness5 {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) { fails++; System.out.println("FAIL: " + msg); }
    }

    public static void main(String[] args) throws Exception {
        FileInputStream in = new FileInputStream(new File(args[0]));
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        VocabFile.Result r = VocabFile.parseJson(new String(bos.toByteArray(), "UTF-8"), null);
        check(r.words.size() == 8107, "8107 words, got " + r.words.size());

        Map<String, Integer> byKind = new LinkedHashMap<String, Integer>();
        for (Word w : r.words) {
            check(w.kind != null && !w.kind.isEmpty(), "every word has a kind");
            Integer c = byKind.get(w.kind);
            byKind.put(w.kind, c == null ? 1 : c + 1);
        }
        int sum = 0;
        for (String k : Word.KINDS) {
            Integer c = byKind.get(k);
            System.out.println(k + ": " + (c == null ? 0 : c));
            sum += c == null ? 0 : c;
        }
        check(sum == r.words.size(), "sections add up, got " + sum);
        check(byKind.size() <= Word.KINDS.length, "no section outside the list");

        // per level, the first word must be from the first section that exists
        String[] levels = {"n5", "n4", "n3", "n2", "n1"};
        for (String lv : levels) {
            List<Word> ws = new ArrayList<Word>();
            for (Word w : r.words) if (lv.equals(w.level)) ws.add(w);
            Collections.sort(ws, new Comparator<Word>() {
                public int compare(Word a, Word b) {
                    int ka = Word.kindOrder(a.kind), kb = Word.kindOrder(b.kind);
                    if (ka != kb) return ka - kb;
                    return a.readingJa.compareTo(b.readingJa);
                }
            });
            System.out.println(lv + ": " + ws.size() + " words, first section " + ws.get(0).kind
                    + ", first word " + ws.get(0).japanese);
            check(ws.size() > 0, lv + " has words");
            check(Word.kindOrder(ws.get(0).kind) == 0, lv + " starts with nouns");
        }

        if (fails == 0) System.out.println("ALL CHECKS PASSED (sections)");
        else System.out.println(fails + " FAILURES");
    }
}
