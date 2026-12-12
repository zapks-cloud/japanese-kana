package com.zaid.nihongo;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/**
 * The update card: a rounded dialog in the app's own colours with the icon, the app name, the new
 * version and its size, the release notes in a scroll area, and «تحديث الآن» / «لاحقًا».
 *
 * «تحديث الآن» downloads the APK inside the app with a real progress bar, hands it to the system
 * installer through ApkProvider, and falls back to the browser if either step cannot run.
 */
public class UpdateDialog extends Dialog {

    private static final int IDLE = 0, PERMISSION = 1, DOWNLOADING = 2, FAILED = 3, INSTALLING = 4;

    private final BaseActivity act;
    private final Update.Release rel;
    private final Palette P;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private LinearLayout actions;
    private LinearLayout progressBox;
    private LinearLayout msgBox;
    private ProgressBar bar;
    private TextView percent;
    private TextView msg;
    private Update.Downloader downloader;
    private boolean waitingForPermission;

    public UpdateDialog(BaseActivity a, Update.Release rel) {
        super(a);
        this.act = a;
        this.rel = rel;
        this.P = Theme.p();
        requestWindowFeature(Window.FEATURE_NO_TITLE);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private int card() {
        return P.dark ? 0xFF161D42 : P.surface;
    }

    private void build() {
        int side = Ui.dp(act, 22);

        LinearLayout root = Ui.column(act);
        root.setBackground(Ui.rr(act, card(), 26));
        root.setPadding(side, side, side, Ui.dp(act, 16));

        // ---- header: icon, app name, «يتوفر إصدار جديد»
        LinearLayout head = Ui.row(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(act);
        icon.setImageResource(R.mipmap.ic_launcher);
        int isz = Ui.dp(act, 44);
        head.addView(icon, new LinearLayout.LayoutParams(isz, isz));
        LinearLayout names = Ui.column(act);
        LinearLayout.LayoutParams nlp = Ui.lpW(1f);
        nlp.setMarginStart(Ui.dp(act, 12));
        names.setLayoutParams(nlp);
        names.addView(Ui.tv(act, Lang.s("حروفي اليابانية"), 15, P.ink, true));
        names.addView(Ui.tv(act, Lang.s("يتوفر إصدار جديد"), 13, P.primary, true));
        head.addView(names);
        root.addView(head);
        root.addView(Ui.gap(act, 14));

        // ---- version + size
        LinearLayout meta = Ui.row(act);
        meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.addView(Ui.pill(act, P, Lang.s("الإصدار ") + rel.version,
                P.dark ? 0x33FFFFFF : P.chipBg, P.dark ? 0xFFFFFFFF : P.primary, 12));
        if (rel.apkSize > 0) {
            TextView size = Ui.tv(act, Update.size(rel.apkSize), 12, P.muted, false);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.setMarginStart(Ui.dp(act, 8));
            size.setLayoutParams(slp);
            meta.addView(size);
        }
        root.addView(meta);

        // ---- release notes: always in a scroll area, capped once its real height is known
        String notes = rel.fullNotes.isEmpty() ? rel.notes : rel.fullNotes;
        if (!notes.isEmpty()) {
            root.addView(Ui.gap(act, 12));
            final TextView n = Ui.tv(act, notes, 12, P.ink, false);
            n.setLineSpacing(Ui.dp(act, 3), 1f);
            final ScrollView sc = new ScrollView(act);
            sc.setVerticalScrollBarEnabled(true);
            sc.setBackground(Ui.rr(act, P.dark ? 0x1FFFFFFF : P.surfaceAlt, 16));
            int pad = Ui.dp(act, 10);
            sc.setPadding(pad, pad, pad, pad);
            sc.addView(n, new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.WRAP_CONTENT));
            root.addView(sc, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            // once measured, hold the notes at a fixed height so long notes scroll instead of
            // pushing the buttons off the screen
            sc.post(new Runnable() {
                public void run() {
                    int cap = Ui.dp(act, 168);
                    if (n.getHeight() > cap) {
                        ViewGroup.LayoutParams lp = sc.getLayoutParams();
                        lp.height = cap;
                        sc.setLayoutParams(lp);
                    }
                }
            });
        }

        // ---- message line (permission explanation, errors)
        msgBox = Ui.column(act);
        msg = Ui.tv(act, "", 12, P.muted, false);
        msg.setLineSpacing(Ui.dp(act, 2), 1f);
        msgBox.addView(msg);
        root.addView(msgBox);
        msgBox.setVisibility(View.GONE);

        // ---- progress
        progressBox = Ui.column(act);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Ui.dp(act, 12);
        progressBox.setLayoutParams(plp);
        LinearLayout prow = Ui.row(act);
        prow.setGravity(Gravity.CENTER_VERTICAL);
        bar = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        try {
            bar.setProgressTintList(ColorStateList.valueOf(P.primary));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(
                    P.dark ? 0x33FFFFFF : P.divider));
        } catch (Throwable ignored) { }
        prow.addView(bar, Ui.lpW(1f));
        percent = Ui.tv(act, "0%", 12, P.ink, true);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.setMarginStart(Ui.dp(act, 10));
        percent.setLayoutParams(clp);
        prow.addView(percent);
        progressBox.addView(prow);
        progressBox.setVisibility(View.GONE);
        root.addView(progressBox);

        // ---- actions
        actions = Ui.row(act);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(act, 16);
        actions.setLayoutParams(alp);
        root.addView(actions);

        setContentView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.CENTER);
            int width = act.getResources().getDisplayMetrics().widthPixels - Ui.dp(act, 44);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        setCanceledOnTouchOutside(true);
        setState(IDLE, null);
    }

    // ------------------------------------------------------------------ actions

    private TextView action(String label, boolean primary, View.OnClickListener l) {
        TextView t = Ui.button(act, P, label,
                primary ? P.primary : (P.dark ? 0x26FFFFFF : P.surfaceAlt),
                primary ? P.onPrimary : (P.dark ? 0xFFFFFFFF : P.primary), 14);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.weight = 1f;
        t.setLayoutParams(lp);
        t.setOnClickListener(l);
        return t;
    }

    private void setState(int state, String message) {
        actions.removeAllViews();
        progressBox.setVisibility(state == DOWNLOADING ? View.VISIBLE : View.GONE);
        if (message == null || message.isEmpty()) {
            msgBox.setVisibility(View.GONE);
        } else {
            msgBox.setVisibility(View.VISIBLE);
            msg.setText(message);
            msg.setTextColor(state == FAILED ? (P.dark ? 0xFFFF9B93 : P.red) : P.muted);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.topMargin = Ui.dp(act, 12);
            msgBox.setLayoutParams(mlp);
        }

        if (state == IDLE) {
            TextView go = action(Lang.s("تحديث الآن"), true, new View.OnClickListener() {
                public void onClick(View v) { startUpdate(); }
            });
            TextView later = action(Lang.s("لاحقًا"), false, new View.OnClickListener() {
                public void onClick(View v) { dismissAndRemember(); }
            });
            LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) later.getLayoutParams();
            llp.setMarginStart(Ui.dp(act, 8));
            actions.addView(go);
            actions.addView(later);
        } else if (state == PERMISSION) {
            TextView open = action(Lang.s("فتح الإعدادات"), true, new View.OnClickListener() {
                public void onClick(View v) {
                    if (!Update.openInstallSettings(act)) {
                        setState(FAILED, Lang.s("لم أستطع فتح صفحة السماح. اسمح للتطبيق بتثبيت التطبيقات غير المعروفة من إعدادات النظام ثم أعد المحاولة."));
                    }
                }
            });
            TextView later = action(Lang.s("لاحقًا"), false, new View.OnClickListener() {
                public void onClick(View v) { dismissAndRemember(); }
            });
            LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) later.getLayoutParams();
            llp.setMarginStart(Ui.dp(act, 8));
            actions.addView(open);
            actions.addView(later);
        } else if (state == DOWNLOADING) {
            TextView cancel = action(Lang.s("إلغاء التنزيل"), false, new View.OnClickListener() {
                public void onClick(View v) {
                    if (downloader != null) downloader.cancel();
                    setState(IDLE, Lang.s("أُلغي التنزيل. يمكنك المحاولة في أي وقت."));
                }
            });
            actions.addView(cancel);
        } else if (state == FAILED) {
            TextView retry = action(Lang.s("أعد المحاولة"), true, new View.OnClickListener() {
                public void onClick(View v) { startUpdate(); }
            });
            TextView web = action(Lang.s("فتح في المتصفح"), false, new View.OnClickListener() {
                public void onClick(View v) {
                    Update.download(act, rel);
                    dismiss();
                }
            });
            LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) web.getLayoutParams();
            llp.setMarginStart(Ui.dp(act, 8));
            actions.addView(retry);
            actions.addView(web);
        } else if (state == INSTALLING) {
            TextView web = action(Lang.s("فتح في المتصفح"), false, new View.OnClickListener() {
                public void onClick(View v) {
                    Update.download(act, rel);
                    dismiss();
                }
            });
            TextView close = action(Lang.s("إغلاق"), true, new View.OnClickListener() {
                public void onClick(View v) { dismissAndRemember(); }
            });
            LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) close.getLayoutParams();
            llp.setMarginStart(Ui.dp(act, 8));
            actions.addView(web);
            actions.addView(close);
        }
    }

    // ------------------------------------------------------------------ flow

    private void startUpdate() {
        if (!Update.canInstall(act)) {
            waitingForPermission = true;
            setState(PERMISSION, Lang.s("لتثبيت التحديث من داخل التطبيق، اسمح لـ«حروفي اليابانية» بتثبيت التطبيقات غير المعروفة مرة واحدة. بعد السماح يكمل التنزيل وحده."));
            return;
        }
        waitingForPermission = false;
        startDownload();
    }

    private void startDownload() {
        bar.setProgress(0);
        percent.setText("0%");
        setState(DOWNLOADING, Lang.s("جارٍ تنزيل التحديث داخل التطبيق..."));
        downloader = new Update.Downloader(act, rel);
        downloader.start(new Update.Progress() {
            public void onProgress(int pct, long done, long total) {
                if (!isShowing()) return;
                bar.setProgress(pct);
                percent.setText(pct + "%");
            }
        }, new Update.Done() {
            public void onDone(File apk, String error) {
                if (!isShowing()) return;
                if (error != null || apk == null) {
                    setState(FAILED, Lang.s("تعذر تنزيل التحديث: ") + (error == null ? Lang.s("خطأ غير معروف") : error));
                    return;
                }
                onDownloaded(apk);
            }
        });
    }

    private void onDownloaded(File apk) {
        bar.setProgress(100);
        percent.setText("100%");
        if (!Update.install(act, apk)) {
            setState(FAILED, Lang.s("نُزّل الملف لكن لم أستطع فتح مثبّت النظام. أفتحه من المتصفح بدلا من ذلك."));
            Update.download(act, rel);
            return;
        }
        setState(INSTALLING, Lang.s("جارٍ فتح مثبّت النظام. أكمل التثبيت من هناك، وسيُحدَّث التطبيق فوق نسختك دون فقدان تقدمك."));
    }

    private void dismissAndRemember() {
        try {
            Store.get(act).setUpdateDismissed(rel.version);
        } catch (Throwable ignored) { }
        dismiss();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && waitingForPermission && Update.canInstall(act)) {
            waitingForPermission = false;
            startDownload();
        }
    }

    @Override
    public void dismiss() {
        if (downloader != null && !downloader.isFinished()) downloader.cancel();
        super.dismiss();
    }
}
