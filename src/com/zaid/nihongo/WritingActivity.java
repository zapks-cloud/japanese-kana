package com.zaid.nihongo;

import android.graphics.PointF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class WritingActivity extends BaseActivity {

    private Kana kana;
    private List<Kana> list = new ArrayList<Kana>();
    private Tts tts;
    private WriteView demo, pad, mineView, modelView;
    private LinearLayout strokeCard, padCard, compareBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String id = getIntent().getStringExtra("kana");
        kana = Data.byId(id);
        tts = new Tts(this);
        buildList();
        if (kana == null && !list.isEmpty()) kana = list.get(0);
        render();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private void buildList() {
        list.clear();
        for (Kana k : Data.all()) {
            if (k.ch.length() == 1 && Strokes.count(k.ch) > 0) list.add(k);
        }
    }

    private String strokeWord(int n) {
        if (n == 1) return Lang.s("خطوة واحدة");
        if (n == 2) return Lang.s("خطوتان");
        if (n <= 10) return n + Lang.s(" خطوات");
        return n + Lang.s(" خطوة");
    }

    private void render() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_plain, R.drawable.bg_light_plain);
        if (kana == null) {
            topBar(Lang.s("تمارين الكتابة"), 1);
            LinearLayout empty = Ui.column(this);
            empty.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
            empty.addView(Ui.tv(this, Lang.s("لا توجد بيانات ضربات لهذا الحرف."), 14, P.muted, false));
            root.addView(empty);
            return;
        }

        topBar(Lang.s("تمارين الكتابة"), 1);

        // ---- kana strip with previous / next
        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 4));
        View prev = Ui.iconButton(this, P, R.drawable.ic_back, 18, P.ink, P.surface);
        prev.setScaleX(-1f);
        prev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { step(-1); }
        });
        head.addView(prev);

        LinearLayout mid = Ui.column(this);
        mid.setGravity(Gravity.CENTER);
        mid.setLayoutParams(Ui.lpW(1f));
        TextView big = Ui.jp(this, kana.ch, 34, P.ink);
        big.setGravity(Gravity.CENTER);
        mid.addView(big);
        TextView ar = Ui.tv(this, kana.ar + "   •   " + strokeWord(Strokes.count(kana.ch)), 11, P.muted, false);
        ar.setGravity(Gravity.CENTER);
        mid.addView(ar);
        head.addView(mid);

        View next = Ui.iconButton(this, P, R.drawable.ic_back, 18, P.ink, P.surface);
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { step(1); }
        });
        head.addView(next);
        root.addView(head);

        // ---- stroke order card (fixed height)
        strokeCard = Ui.card(this, P, 18, true);
        if (P.scene) strokeCard.setBackground(Ui.rr(this, P.lightCard, 18));
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 176));
        sclp.leftMargin = Ui.dp(this, 16);
        sclp.rightMargin = Ui.dp(this, 16);
        sclp.topMargin = Ui.dp(this, 4);
        strokeCard.setLayoutParams(sclp);

        LinearLayout titleRow = Ui.row(this);
        TextView title = Ui.tv(this, Lang.s("ترتيب الكتابة"), 13, P.scene ? P.lightInk : P.ink, true);
        title.setLayoutParams(Ui.lpW(1f));
        titleRow.addView(title);
        TextView replay = Ui.pill(this, P, Lang.s("شاهد"), P.scene ? 0xFFE4E0F4 : P.surfaceAlt,
                P.scene ? P.lightInk : P.ink, 11);
        replay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { demo.play(); }
        });
        titleRow.addView(replay);
        strokeCard.addView(titleRow);

        demo = new WriteView(this);
        if (P.scene) demo.setColors(0x33FFFFFF, 0x2A2C4A, 0x14142828, 0xFF2F6BFF);
        else demo.setColors(P.divider, P.ink, Ui.alpha(P.ink, 0.10f), P.primary);
        demo.setModel(Strokes.paths(kana.ch));
        demo.setMode(WriteView.MODE_ANIMATE);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        dlp.weight = 1f;
        dlp.topMargin = Ui.dp(this, 4);
        demo.setLayoutParams(dlp);
        strokeCard.addView(demo);
        root.addView(strokeCard);

        // ---- drawing pad card takes the rest of the screen
        padCard = Ui.card(this, P, 18, true);
        if (P.scene) padCard.setBackground(Ui.rr(this, P.lightCard, 18));
        LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        pclp.weight = 1f;
        pclp.leftMargin = Ui.dp(this, 16);
        pclp.rightMargin = Ui.dp(this, 16);
        pclp.topMargin = Ui.dp(this, 10);
        padCard.setLayoutParams(pclp);

        LinearLayout padTitle = Ui.row(this);
        TextView pt = Ui.tv(this, Lang.s("اكتب الحرف بإصبعك"), 13, P.scene ? P.lightInk : P.ink, true);
        pt.setLayoutParams(Ui.lpW(1f));
        padTitle.addView(pt);
        padTitle.addView(Ui.tv(this, Lang.s("قارن بالدليل"), 10, P.scene ? 0xFF6B6F8F : P.muted, false));
        padCard.addView(padTitle);

        pad = new WriteView(this);
        if (P.scene) pad.setColors(0x33FFFFFF, 0x1E2340, 0x14142828, 0xFF2F6BFF);
        else pad.setColors(P.divider, P.ink, Ui.alpha(P.ink, 0.13f), P.primary);
        pad.setModel(Strokes.paths(kana.ch));
        pad.setMode(WriteView.MODE_DRAW);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        plp.weight = 1f;
        plp.topMargin = Ui.dp(this, 4);
        pad.setLayoutParams(plp);
        padCard.addView(pad);

        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alpp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alpp.topMargin = Ui.dp(this, 8);
        actions.setLayoutParams(alpp);
        TextView clear = Ui.button(this, P, Lang.s("امسح"), P.scene ? 0xFFE4E0F4 : P.surfaceAlt,
                P.scene ? P.lightInk : P.ink, 14);
        LinearLayout.LayoutParams clp = Ui.lpW(1f);
        clp.setMarginEnd(Ui.dp(this, 5));
        clear.setLayoutParams(clp);
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pad.clearDrawing(); }
        });
        TextView check = Ui.button(this, P, Lang.s("تحقق"), P.primary, P.onPrimary, 14);
        LinearLayout.LayoutParams chlp = Ui.lpW(1f);
        chlp.setMarginStart(Ui.dp(this, 5));
        check.setLayoutParams(chlp);
        check.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { compare(); }
        });
        actions.addView(clear);
        actions.addView(check);
        padCard.addView(actions);
        root.addView(padCard);

        // ---- comparison, hidden until the user checks
        compareBox = Ui.column(this);
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        cblp.weight = 1f;
        cblp.leftMargin = Ui.dp(this, 16);
        cblp.rightMargin = Ui.dp(this, 16);
        cblp.topMargin = Ui.dp(this, 10);
        compareBox.setLayoutParams(cblp);
        compareBox.setVisibility(View.GONE);
        root.addView(compareBox);

        TextView note = Ui.tv(this, Lang.s("ترتيب الضربات من KanjiVG (CC BY-SA 3.0). لا تقييم آلي، قارن بعينك."), 10, P.muted, false);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));
        root.addView(note);

        demo.play();
        if (tts.ready()) tts.speak(kana);
    }

    private void step(int dir) {
        int idx = list.indexOf(kana);
        if (idx < 0) idx = 0;
        idx = (idx + dir + list.size()) % list.size();
        kana = list.get(idx);
        render();
    }

    private void compare() {
        if (!pad.hasDrawing()) {
            info(Lang.s("لا يوجد رسم"), Lang.s("اكتب الحرف بإصبعك أولا، ثم اضغط تحقق."));
            return;
        }
        List<List<PointF>> strokes = new ArrayList<List<PointF>>();
        for (List<PointF> s : pad.getMine()) strokes.add(new ArrayList<PointF>(s));

        strokeCard.setVisibility(View.GONE);
        padCard.setVisibility(View.GONE);
        compareBox.setVisibility(View.VISIBLE);
        compareBox.removeAllViews();

        LinearLayout row = Ui.row(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout leftCard = Ui.card(this, P, 18, true);
        leftCard.addView(Ui.tv(this, Lang.s("كتابتي"), 12, P.ink, true));
        mineView = new WriteView(this);
        mineView.setColors(P.divider, P.ink, Ui.alpha(P.ink, 0f), P.primary);
        mineView.setMode(WriteView.MODE_MINE);
        mineView.setGuide(false);
        mineView.setMine(strokes);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        mlp.weight = 1f;
        mlp.topMargin = Ui.dp(this, 4);
        mineView.setLayoutParams(mlp);
        leftCard.addView(mineView);
        LinearLayout.LayoutParams lclp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT);
        lclp.weight = 1f;
        lclp.setMarginEnd(Ui.dp(this, 6));
        leftCard.setLayoutParams(lclp);
        row.addView(leftCard);

        LinearLayout rightCard = Ui.card(this, P, 18, true);
        rightCard.addView(Ui.tv(this, Lang.s("الحرف الصحيح"), 12, P.ink, true));
        modelView = new WriteView(this);
        modelView.setColors(P.divider, P.ink, Ui.alpha(P.ink, 0f), P.primary);
        modelView.setMode(WriteView.MODE_MODEL);
        modelView.setGuide(false);
        modelView.setModel(Strokes.paths(kana.ch));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        rlp.weight = 1f;
        rlp.topMargin = Ui.dp(this, 4);
        modelView.setLayoutParams(rlp);
        rightCard.addView(modelView);
        LinearLayout.LayoutParams rclp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT);
        rclp.weight = 1f;
        rclp.setMarginStart(Ui.dp(this, 6));
        rightCard.setLayoutParams(rclp);
        row.addView(rightCard);
        compareBox.addView(row);

        TextView again = Ui.button(this, P, Lang.s("أعد المحاولة"), P.surfaceAlt, P.ink, 14);
        LinearLayout.LayoutParams aglp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        aglp.topMargin = Ui.dp(this, 10);
        again.setLayoutParams(aglp);
        again.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                compareBox.setVisibility(View.GONE);
                strokeCard.setVisibility(View.VISIBLE);
                padCard.setVisibility(View.VISIBLE);
                pad.clearDrawing();
            }
        });
        compareBox.addView(again);
    }
}
