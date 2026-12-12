package com.zaid.nihongo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.ContextThemeWrapper;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;

public abstract class BaseActivity extends Activity {

    protected Palette P;
    protected LinearLayout root;
    protected LinearLayout body;
    private FrameLayout frame;
    private ImageView sceneView;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.init(this);
        P = Theme.p();
        Data.load(this);
        Data.loadUserWordsAsync(this);
        Content.loadAsync(this);
        Strokes.load(this);
        frame = new FrameLayout(this);
        frame.setBackgroundColor(P.bg);
        root = Ui.column(this);
        root.setBackgroundColor(P.scene ? 0x00000000 : P.bg);
        root.setLayoutDirection(Lang.en() ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        frame.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        applySystemBars();
        setScene(R.drawable.bg_night_plain, R.drawable.bg_light_plain);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Palette now = Theme.p();
        if (now.dark != P.dark) {
            P = now;
            recreate();
        }
    }

    /** Puts the illustrated artwork behind the content: the night set, or its daylight twin. */
    protected void setScene(int nightRes, int lightRes) {
        int res = P.scene ? nightRes : lightRes;
        if (frame == null) return;
        if (sceneView == null) {
            sceneView = new ImageView(this);
            sceneView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(sceneView, 0, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
        if (res != 0) sceneView.setImageResource(res);
    }

    protected void applySystemBars() {
        Window w = getWindow();
        w.setStatusBarColor(P.bg);
        w.setNavigationBarColor(P.bg);
        if (Build.VERSION.SDK_INT >= 23) {
            View dv = w.getDecorView();
            int f = dv.getSystemUiVisibility();
            if (P.dark) f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            dv.setSystemUiVisibility(f);
        }
    }

    protected int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : Ui.dp(this, 24);
    }

    /** kind: 0 = title only, 1 = back, 2 = close. actionIcon optional (0 = none). */
    protected LinearLayout topBar(String title, int kind, int actionIcon, View.OnClickListener action) {
        LinearLayout bar = Ui.row(this);
        int p = Ui.dp(this, 8);
        bar.setPadding(p, statusBarHeight() + Ui.dp(this, 6), p, Ui.dp(this, 6));
        int iconBg = P.scene ? 0x26FFFFFF : P.surface;
        int iconTint = P.scene ? 0xFFFFFFFF : P.ink;

        if (kind == 1) {
            View b = Ui.iconButton(this, P, R.drawable.ic_back, 20, iconTint, iconBg);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { finish(); }
            });
            bar.addView(b);
        } else if (kind == 2) {
            View b = Ui.iconButton(this, P, R.drawable.ic_close, 18, iconTint, iconBg);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { finish(); }
            });
            bar.addView(b);
        }

        TextView t = Ui.tv(this, title, 20, P.ink, true);
        if (P.scene) t.setShadowLayer(6f, 0f, 1f, 0x66000000);
        LinearLayout.LayoutParams lp = Ui.lpW(1f);
        lp.setMarginStart(kind == 0 ? Ui.dp(this, 8) : Ui.dp(this, 10));
        t.setLayoutParams(lp);
        t.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(t);

        if (actionIcon != 0) {
            View b = Ui.iconButton(this, P, actionIcon, 20, iconTint, iconBg);
            b.setOnClickListener(action);
            bar.addView(b);
        }
        root.addView(bar);
        return bar;
    }

    protected LinearLayout topBar(String title, int kind) {
        return topBar(title, kind, 0, null);
    }

    /** Four tabs, as in the approved design. active: 0 home, 1 alphabet, 2 review, 3 progress. */
    protected void bottomNav(int active) {
        LinearLayout nav = Ui.row(this);
        nav.setBackgroundColor(P.navBg);
        nav.setElevation(Ui.dp(this, 10));
        if (P.scene) nav.setBackground(Ui.rrStroke(this, P.navBg, 0, 0x1AFFFFFF, 1));
        int pv = Ui.dp(this, 8);
        nav.setPadding(Ui.dp(this, 4), pv, Ui.dp(this, 4), pv);

        String[] labels = {Lang.s("الرئيسية"), Lang.s("الأبجدية"), Lang.s("المراجعة"), Lang.s("التقدم")};
        int[] icons = {R.drawable.ic_home, 0, R.drawable.ic_repeat, R.drawable.ic_chart};
        Class<?>[] targets = {MainActivity.class, AlphabetActivity.class,
                ReviewActivity.class, ProgressActivity.class};

        for (int i = 0; i < labels.length; i++) {
            final Class<?> target = targets[i];
            final int index = i;
            int color = (i == active) ? (P.scene ? 0xFFFFFFFF : P.primary) : P.navInactive;
            LinearLayout item = Ui.column(this);
            item.setGravity(Gravity.CENTER);
            item.setLayoutParams(Ui.lpW(1f));
            item.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 2));
            if (P.scene) {
                item.setBackground(Ui.rr(this, i == active ? 0x26FFFFFF : 0x00000000, 14));
                int ip = Ui.dp(this, 6);
                item.setPadding(0, ip, 0, ip);
            }
            item.setClickable(true);
            item.setFocusable(true);

            if (icons[i] != 0) {
                ImageView iv = Ui.icon(this, icons[i], 22, color);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
                iv.setLayoutParams(ilp);
                item.addView(iv);
            } else {
                TextView aa = Ui.tv(this, "Aa", 18, color, true);
                aa.setGravity(Gravity.CENTER);
                aa.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 22)));
                item.addView(aa);
            }
            TextView lbl = Ui.tv(this, labels[i], 10, color, i == active);
            lbl.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            llp.topMargin = Ui.dp(this, 2);
            lbl.setLayoutParams(llp);
            item.addView(lbl);

            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (index == active) return;
                    Intent i = new Intent(BaseActivity.this, target);
                    i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(i);
                    overridePendingTransition(0, 0);
                }
            });
            nav.addView(item);
        }
        root.addView(nav);
    }

    protected LinearLayout scrollBody() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0);
        lp.weight = 1f;
        sv.setLayoutParams(lp);
        body = Ui.column(this);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));
        sv.addView(body, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(sv);
        return body;
    }

    // ---------------------------------------------------------- dialogs
    protected Context dialogContext() {
        return new ContextThemeWrapper(this, P.dark ? R.style.DialogDark : R.style.DialogLight);
    }

    protected void info(String title, String msg) {
        info(title, msg, null);
    }

    protected void info(String title, String msg, final Runnable after) {
        new AlertDialog.Builder(dialogContext()).setTitle(title).setMessage(msg)
                .setPositiveButton(Lang.s("حسنا"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (after != null) after.run();
                    }
                }).show();
    }

    protected void confirm(String title, String msg, String positive, final Runnable onYes) {
        new AlertDialog.Builder(dialogContext()).setTitle(title).setMessage(msg)
                .setNegativeButton(Lang.s("إلغاء"), null)
                .setPositiveButton(positive, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (onYes != null) onYes.run();
                    }
                }).show();
    }

    public interface Chooser { void onChosen(int index); }

    protected void choose(String title, String[] items, final Chooser cb) {
        new AlertDialog.Builder(dialogContext()).setTitle(title)
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) { cb.onChosen(which); }
                }).show();
    }

    protected void pickTime(int hour, int minute, final TimePickerDialog.OnTimeSetListener l) {
        new TimePickerDialog(dialogContext(), l, hour, minute, true).show();
    }

    protected void open(Class<?> c) {
        try {
            startActivity(new Intent(this, c));
        } catch (Throwable t) {
            info(Lang.s("تعذر فتح الشاشة"), reason(t));
        }
    }

    protected void open(Class<?> c, String key, String value) {
        Intent i = new Intent(this, c);
        i.putExtra(key, value);
        try {
            startActivity(i);
        } catch (Throwable t) {
            info(Lang.s("تعذر فتح الشاشة"), reason(t));
        }
    }

    /** The one-line reason a screen failed, for the error card and the failure dialog. */
    protected String reason(Throwable t) {
        if (t == null) return Lang.s("خطأ غير معروف");
        String m = t.getMessage();
        String s = t.getClass().getSimpleName() + (m == null || m.isEmpty() ? "" : ": " + m);
        return s.length() > 320 ? s.substring(0, 320) + "…" : s;
    }

    /**
     * Replaces the screen with a card that says what went wrong and offers «أعد المحاولة»,
     * so a failed build never closes the app.
     */
    protected void showError(final Throwable t, final Runnable retry) {
        if (root == null) return;
        try {
            root.removeAllViews();
            setScene(R.drawable.bg_night_plain, R.drawable.bg_light_plain);
            topBar(Lang.s("خطأ في الشاشة"), 1);
            LinearLayout box = scrollBody();
            LinearLayout card = Ui.card(this, P, 20, true);
            card.addView(Ui.tv(this, Lang.s("تعذر عرض هذه الشاشة"), 16, P.ink, true));
            card.addView(Ui.tv(this, Lang.s("السبب: ") + reason(t), 12, P.muted, false));
            TextView again = Ui.button(this, P, Lang.s("أعد المحاولة"), P.primary, P.onPrimary, 14);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 14);
            again.setLayoutParams(lp);
            again.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (retry != null) retry.run();
                }
            });
            card.addView(again);
            box.addView(card);
        } catch (Throwable ignored) {
            // If even the error card cannot be drawn, the back button in the top bar remains.
        }
    }

    protected void restart() { recreate(); }

    // ---------------------------------------------------------- updates

    /** Asks GitHub for the newest release off the main thread and reports back on it. */
    protected void checkForUpdate(final boolean manual) {
        new Thread(new Runnable() {
            public void run() {
                Update.Release rel = null;
                String error = null;
                try {
                    rel = Update.latest();
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final Update.Release found = rel;
                final String failure = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        if (found == null) {
                            if (manual) info(Lang.s("تعذر التحقق"), Lang.s("لم أستطع الوصول إلى خادم التحديثات. تحقق من اتصالك ثم أعد المحاولة."));
                            return;
                        }
                        if (!found.newerThanInstalled()) {
                            if (manual) info(Lang.s("التحديثات"), Lang.s("التطبيق محدَّث. الإصدار الحالي ") + Update.VERSION + ".");
                            return;
                        }
                        if (!manual && found.version.equals(Store.get(BaseActivity.this).updateDismissed())) return;
                        showUpdate(found);
                    }
                });
            }
        }, "update-check").start();
    }

    /** The update card. If it cannot be built for any reason, a plain dialog still offers the link. */
    private void showUpdate(final Update.Release rel) {
        try {
            new UpdateDialog(this, rel).show();
        } catch (Throwable t) {
            StringBuilder msg = new StringBuilder();
            msg.append(Lang.s("الإصدار الجديد: ")).append(rel.version);
            if (rel.apkSize > 0) msg.append("   •   ").append(Update.size(rel.apkSize));
            msg.append("\n");
            if (!rel.notes.isEmpty()) msg.append("\n").append(rel.notes).append("\n");
            new AlertDialog.Builder(dialogContext())
                    .setTitle(Lang.s("يتوفر إصدار جديد"))
                    .setMessage(msg.toString())
                    .setPositiveButton(Lang.s("تنزيل"), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) { Update.download(BaseActivity.this, rel); }
                    })
                    .setNegativeButton(Lang.s("لاحقًا"), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            Store.get(BaseActivity.this).setUpdateDismissed(rel.version);
                        }
                    })
                    .show();
        }
    }
}
