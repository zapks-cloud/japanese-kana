import android.content.Context;
import com.zaid.nihongo.Content;
import com.zaid.nihongo.Particle;
import com.zaid.nihongo.Sentence;
import com.zaid.nihongo.Store;
import com.zaid.nihongo.Word;
import com.zaid.nihongo.Data;

import java.util.HashSet;
import java.util.Set;

/** Sentences, grammar and the edit overlay. */
public class Harness6 {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) { fails++; System.out.println("FAIL: " + msg); }
    }

    public static void main(String[] args) throws Exception {
        Context ctx = new Context(args[0]);
        Data.load(ctx);
        Content.loadBlocking(ctx);

        check(Content.ready, "content ready");
        check(Content.count() == 40, "40 sentences, got " + Content.count());
        check(Content.particles().size() == 6, "6 particles, got " + Content.particles().size());
        check(Content.groups().size() == 4, "4 sentence groups, got " + Content.groups().size());

        Set<String> ids = new HashSet<String>();
        for (Sentence s : Content.sentences()) {
            check(ids.add(s.id), "unique id for " + s.japanese);
            check(!s.japanese.isEmpty(), "japanese present");
            check(!s.readingAr.isEmpty(), "reading present: " + s.japanese);
            check(!s.meaningAr.isEmpty(), "meaning present: " + s.japanese);
            check(s.words.length >= 1, "words for ordering: " + s.japanese);
            check("مضمّن - يحتاج مراجعة".equals(s.source), "bundled source tag: " + s.japanese);
            check(s.bundled, "bundled flag");
        }
        for (Particle p : Content.particles()) {
            check(!p.ch.isEmpty() && !p.explanationAr.isEmpty(), "particle text " + p.ch);
            check(p.examples.size() == 2, "two examples for " + p.ch + ", got " + p.examples.size());
            for (Particle.Example e : p.examples) {
                check(!e.japanese.isEmpty() && !e.readingAr.isEmpty() && !e.meaningAr.isEmpty(),
                        "example complete in " + p.ch);
            }
        }

        // spaced repetition sees sentences like any other item
        Store st = Store.get(ctx);
        String id = Content.sentences().get(0).id;
        st.addToReview(id);
        check(st.started(id), "sentence entered the review queue");
        check(st.dueSentences().size() == 1, "one sentence due, got " + st.dueSentences().size());
        check(st.dueCount() >= 1, "due count includes sentences");

        // the user's correction wins and survives a reload
        String before = Content.byId(id).readingAr;
        Content.saveEdit(ctx, id, "نطق مصحح", "معنى مصحح");
        check("نطق مصحح".equals(Content.byId(id).readingAr), "edit applied in memory");
        Content.reload(ctx);
        check("نطق مصحح".equals(Content.byId(id).readingAr), "edit survives a reload");
        check("معنى مصحح".equals(Content.byId(id).meaningAr), "edited meaning survives");
        check(!before.equals(Content.byId(id).readingAr), "the edit actually changed the reading");

        // imported sentences join the bundled ones
        Sentence imp = new Sentence();
        imp.id = Sentence.idFor("これはぺんです");
        imp.japanese = "これはぺんです";
        imp.meaningAr = "هذا خبز.";
        imp.readingAr = "كوريه وا بيهن ديهسُو";
        imp.group = "imported";
        imp.source = "اختبار";
        imp.words = new String[]{"これ", "は", "ぺん", "です"};
        java.util.List<Sentence> batch = new java.util.ArrayList<Sentence>();
        batch.add(imp);
        check(Content.addUserSentences(ctx, batch) == 1, "one sentence imported");
        check(Content.count() == 41, "41 sentences after import, got " + Content.count());
        check(Content.addUserSentences(ctx, batch) == 0, "duplicate sentence rejected");
        check(!Content.byId(imp.id).bundled, "imported sentence is not marked bundled");

        if (fails == 0) System.out.println("ALL CHECKS PASSED (sentences and grammar)");
        else System.out.println(fails + " FAILURES");
    }
}
