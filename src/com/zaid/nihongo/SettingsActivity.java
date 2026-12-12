package com.zaid.nihongo;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

public class SettingsActivity extends BaseActivity {

    private static final int REQ_EXPORT = 41;
    private static final int REQ_IMPORT = 42;
    private android.net.Uri pendingUri;

    private Tts tts;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new Tts(this);
        render();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private void render() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_plain, R.drawable.bg_light_plain);
        topBar(Lang.s("الإعدادات"), 1);
        LinearLayout body = scrollBody();
        final Store s = Store.get(this);

        // ---- reminder
        LinearLayout rem = Ui.card(this, P, 20, true);
        LinearLayout remRow = Ui.row(this);
        remRow.addView(iconBox(R.drawable.ic_clock));
        LinearLayout remText = Ui.column(this);
        LinearLayout.LayoutParams rtlp = Ui.lpW(1f);
        rtlp.setMarginStart(Ui.dp(this, 10));
        remText.setLayoutParams(rtlp);
        remText.addView(Ui.tv(this, Lang.s("التذكير اليومي"), 15, P.ink, true));
        remText.addView(Ui.tv(this, Lang.s("تذكير لمراجعة الحروف والمفردات"), 11, P.muted, false));
        remRow.addView(remText);
        remRow.addView(Ui.toggle(this, P, s.reminderOn(), new Ui.ToggleListener() {
            public boolean onToggle() {
                boolean now = !Store.get(SettingsActivity.this).reminderOn();
                s.setReminder(now, s.reminderHour(), s.reminderMin());
                Reminder.schedule(SettingsActivity.this);
                return now;
            }
        }));
        rem.addView(remRow);

        LinearLayout timeRow = Ui.row(this);
        timeRow.setPadding(0, Ui.dp(this, 14), 0, 0);
        timeRow.addView(iconBox(R.drawable.ic_clock));
        TextView timeLbl = Ui.tv(this, Lang.s("وقت التذكير"), 14, P.ink, false);
        LinearLayout.LayoutParams tllp = Ui.lpW(1f);
        tllp.setMarginStart(Ui.dp(this, 10));
        timeLbl.setLayoutParams(tllp);
        timeRow.addView(timeLbl);
        TextView timeVal = Ui.pill(this, P, Store.two(s.reminderHour()) + ":" + Store.two(s.reminderMin()),
                P.surfaceAlt, P.ink, 13);
        timeVal.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickTime(s.reminderHour(), s.reminderMin(), new TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(TimePicker view, int hour, int minute) {
                        s.setReminder(s.reminderOn(), hour, minute);
                        Reminder.schedule(SettingsActivity.this);
                        render();
                    }
                });
            }
        });
        timeRow.addView(timeVal);
        rem.addView(timeRow);
        body.addView(rem);
        body.addView(Ui.gap(this, 12));

        // ---- dark mode
        LinearLayout dark = Ui.card(this, P, 20, true);
        LinearLayout darkRow = Ui.row(this);
        darkRow.addView(iconBox(R.drawable.ic_moon));
        LinearLayout darkText = Ui.column(this);
        LinearLayout.LayoutParams dtlp = Ui.lpW(1f);
        dtlp.setMarginStart(Ui.dp(this, 10));
        darkText.setLayoutParams(dtlp);
        darkText.addView(Ui.tv(this, Lang.s("الوضع الليلي"), 15, P.ink, true));
        darkText.addView(Ui.tv(this, Lang.s("ألوان داكنة مريحة للعين"), 11, P.muted, false));
        darkRow.addView(darkText);
        darkRow.addView(Ui.toggle(this, P, Theme.isDark(), new Ui.ToggleListener() {
            public boolean onToggle() {
                boolean now = !Theme.isDark();
                Theme.set(SettingsActivity.this, now);
                restart();
                return now;
            }
        }));
        dark.addView(darkRow);
        body.addView(dark);
        body.addView(Ui.gap(this, 12));

        // ---- new cards per day
        LinearLayout newCards = Ui.card(this, P, 20, true);
        LinearLayout ncRow = Ui.row(this);
        ncRow.addView(iconBox(R.drawable.ic_layers));
        LinearLayout ncText = Ui.column(this);
        LinearLayout.LayoutParams ntlp = Ui.lpW(1f);
        ntlp.setMarginStart(Ui.dp(this, 10));
        ncText.setLayoutParams(ntlp);
        ncText.addView(Ui.tv(this, Lang.s("عدد البطاقات الجديدة يوميا"), 15, P.ink, true));
        ncText.addView(Ui.tv(this, Lang.s("حروف جديدة تدخل المراجعة كل يوم"), 11, P.muted, false));
        ncRow.addView(ncText);
        ncRow.addView(Ui.pill(this, P, String.valueOf(s.newPerDay()), P.surfaceAlt, P.ink, 13));
        newCards.addView(ncRow);
        newCards.setClickable(true);
        newCards.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String[] opts = {"5", "10", "15", "20", "30"};
                choose(Lang.s("بطاقات جديدة يوميا"), opts, new Chooser() {
                    public void onChosen(int i) {
                        s.setNewPerDay(Integer.parseInt(opts[i]));
                        render();
                    }
                });
            }
        });
        body.addView(newCards);
        body.addView(Ui.gap(this, 12));

        // ---- updates
        LinearLayout upd = Ui.card(this, P, 20, true);
        LinearLayout updRow = Ui.row(this);
        updRow.addView(iconBox(R.drawable.ic_refresh));
        LinearLayout updText = Ui.column(this);
        LinearLayout.LayoutParams uplp = Ui.lpW(1f);
        uplp.setMarginStart(Ui.dp(this, 10));
        updText.setLayoutParams(uplp);
        updText.addView(Ui.tv(this, "تحقق من التحديثات", 15, P.ink, true));
        updText.addView(Ui.tv(this, "الإصدار الحالي " + Update.VERSION, 11, P.muted, false));
        updRow.addView(updText);
        updRow.addView(Ui.icon(this, R.drawable.ic_back, 16, P.muted));
        upd.addView(updRow);
        upd.setClickable(true);
        upd.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { checkForUpdate(true); }
        });
        body.addView(upd);
        body.addView(Ui.gap(this, 12));

        // ---- language
        LinearLayout lang = Ui.card(this, P, 20, true);
        LinearLayout langRow = Ui.row(this);
        langRow.addView(iconBox(R.drawable.ic_layers));
        LinearLayout langText = Ui.column(this);
        LinearLayout.LayoutParams lglp = Ui.lpW(1f);
        lglp.setMarginStart(Ui.dp(this, 10));
        langText.setLayoutParams(lglp);
        langText.addView(Ui.tv(this, Lang.s("اللغة والتطبيق"), 15, P.ink, true));
        langText.addView(Ui.tv(this, Lang.s("لغة الواجهة: ") + Lang.name(), 11, P.muted, false));
        langRow.addView(langText);
        langRow.addView(Ui.icon(this, R.drawable.ic_back, 16, P.muted));
        lang.addView(langRow);
        lang.setClickable(true);
        lang.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { askLanguage(); }
        });
        body.addView(lang);
        body.addView(Ui.gap(this, 12));

        // ---- backup
        LinearLayout backup = Ui.card(this, P, 20, true);
        LinearLayout bkRow = Ui.row(this);
        bkRow.addView(iconBox(R.drawable.ic_import));
        LinearLayout bkText = Ui.column(this);
        LinearLayout.LayoutParams bklp = Ui.lpW(1f);
        bklp.setMarginStart(Ui.dp(this, 10));
        bkText.setLayoutParams(bklp);
        bkText.addView(Ui.tv(this, Lang.s("النسخ الاحتياطي"), 15, P.ink, true));
        bkText.addView(Ui.tv(this, Lang.s("احفظ تقدمك ومفرداتك في ملف، أو استعده من ملف"), 11, P.muted, false));
        bkRow.addView(bkText);
        bkRow.addView(Ui.icon(this, R.drawable.ic_back, 16, P.muted));
        backup.addView(bkRow);
        backup.setClickable(true);
        backup.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { askBackup(); }
        });
        body.addView(backup);
        body.addView(Ui.gap(this, 12));

        // ---- import
        LinearLayout imp = Ui.card(this, P, 20, true);
        LinearLayout impRow = Ui.row(this);
        impRow.addView(iconBox(R.drawable.ic_import));
        LinearLayout impText = Ui.column(this);
        LinearLayout.LayoutParams itlp = Ui.lpW(1f);
        itlp.setMarginStart(Ui.dp(this, 10));
        impText.setLayoutParams(itlp);
        impText.addView(Ui.tv(this, Lang.s("استيراد المفردات"), 15, P.ink, true));
        impText.addView(Ui.tv(this, Lang.s("من ملف JSON أو CSV على الجهاز"), 11, P.muted, false));
        impRow.addView(impText);
        impRow.addView(Ui.icon(this, R.drawable.ic_back, 16, P.muted));
        imp.addView(impRow);
        imp.setClickable(true);
        imp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(ImportActivity.class); }
        });
        body.addView(imp);
        body.addView(Ui.gap(this, 12));

        // ---- content and licence
        LinearLayout about = Ui.card(this, P, 20, true);
        about.addView(row(Lang.s("الحروف"), Data.all().size() + Lang.s(" حرفا (هيراغانا وكاتاكانا)")));
        about.addView(row(Lang.s("الكلمات"), Data.words().size() + Lang.s(" كلمة")));
        about.addView(row(Lang.s("ملف الحروف"), Lang.s("kana.json داخل التطبيق")));
        about.addView(row(Lang.s("ملف المفردات"), Lang.s("vocabulary.json داخل التطبيق")));
        about.addView(row(Lang.s("ترتيب الضربات"), Lang.s("KanjiVG، رخصة CC BY-SA 3.0")));
        about.addView(row(Lang.s("النسخة"), "1.3.0"));
        body.addView(about);
        body.addView(Ui.gap(this, 10));

        TextView lic = Ui.tv(this, Lang.s("بيانات ترتيب الضربات من مشروع KanjiVG (kanjivg.tagaini.net)، ")
                + Lang.s("الإصدار r20260714، حقوق Ulrich Apel، برخصة CC BY-SA 3.0. التطبيق بلا إنترنت."), 10, P.muted, false);
        body.addView(lic);
        body.addView(Ui.gap(this, 22));

        // ---- reset, last on the screen
        LinearLayout reset = Ui.column(this);
        reset.setBackground(Ui.ripple(this, Ui.rr(this, P.red, 16), Ui.alpha(0xFFFFFFFF, 0.16f)));
        reset.setGravity(Gravity.CENTER);
        reset.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout resetRow = Ui.row(this);
        resetRow.setGravity(Gravity.CENTER);
        resetRow.addView(Ui.icon(this, R.drawable.ic_refresh, 16, 0xFFFFFFFF));
        LinearLayout resetText = Ui.column(this);
        LinearLayout.LayoutParams rtlp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rtlp2.setMarginStart(Ui.dp(this, 8));
        resetText.setLayoutParams(rtlp2);
        resetText.addView(Ui.tv(this, Lang.s("إعادة تعيين التقدم"), 15, 0xFFFFFFFF, true));
        resetText.addView(Ui.tv(this, Lang.s("سيتم حذف جميع بياناتك"), 10, Ui.alpha(0xFFFFFFFF, 0.85f), false));
        resetRow.addView(resetText);
        reset.addView(resetRow);
        reset.setClickable(true);
        reset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirm(Lang.s("إعادة تعيين التقدم"), Lang.s("سيُحذف تقدم البطاقات والسلسلة ونتائج الاختبارات. لا يمكن التراجع."),
                        Lang.s("حذف"), new Runnable() {
                            public void run() {
                                Store.get(SettingsActivity.this).resetProgress();
                                render();
                            }
                        });
            }
        });
        body.addView(reset);
    }

    private void askLanguage() {
        choose(Lang.s("لغة الواجهة"), new String[]{Lang.s("العربية"), "English"}, new Chooser() {
            public void onChosen(int i) {
                Lang.set(SettingsActivity.this, i == 0 ? "ar" : "en");
                restart();
            }
        });
    }

    private void askBackup() {
        choose(Lang.s("النسخ الاحتياطي"), new String[]{Lang.s("تصدير نسخة إلى ملف"), Lang.s("استعادة نسخة من ملف")}, new Chooser() {
            public void onChosen(int i) {
                if (i == 0) exportBackup();
                else importBackup();
            }
        });
    }

    private void exportBackup() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, Backup.fileName());
        try {
            startActivityForResult(i, REQ_EXPORT);
        } catch (Exception e) {
            info(Lang.s("تعذر"), Lang.s("لا يوجد تطبيق لحفظ الملفات على هذا الجهاز."));
        }
    }

    private void importBackup() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain",
                "application/octet-stream"});
        try {
            startActivityForResult(i, REQ_IMPORT);
        } catch (Exception e) {
            info(Lang.s("تعذر"), Lang.s("لا يوجد تطبيق لاختيار الملفات على هذا الجهاز."));
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req == REQ_EXPORT) {
            try {
                java.io.OutputStream out = getContentResolver().openOutputStream(data.getData());
                if (out == null) throw new Exception("no stream");
                out.write(Backup.export(this).getBytes("UTF-8"));
                out.close();
                info(Lang.s("تم"), Lang.s("حُفظت النسخة في الملف الذي اخترته."));
            } catch (Exception e) {
                info(Lang.s("تعذر التصدير"), Lang.s("لم أستطع كتابة الملف: ") + e.getMessage());
            }
        } else if (req == REQ_IMPORT) {
            pendingUri = data.getData();
            confirm(Lang.s("استعادة نسخة"), Lang.s("سيُستبدل تقدمك الحالي ومفرداتك المستوردة بمحتوى الملف. لا يمكن التراجع."),
                    Lang.s("استعد"), new Runnable() {
                        public void run() { doRestore(); }
                    });
        }
    }

    private void doRestore() {
        if (pendingUri == null) return;
        final android.net.Uri uri = pendingUri;
        new Thread(new Runnable() {
            public void run() {
                String summary = null;
                String error = null;
                try {
                    java.io.InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) throw new Exception("no stream");
                    String json = Backup.readAll(SettingsActivity.this, in);
                    summary = Backup.restore(SettingsActivity.this, json);
                    Theme.refresh(SettingsActivity.this);
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final String okSummary = summary;
                final String failMessage = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (okSummary != null) {
                            info(Lang.s("تم"), Lang.s("استُعيدت النسخة: ") + okSummary
                                    + Lang.s("، وكل تقدمك في البطاقات."), new Runnable() {
                                public void run() { restart(); }
                            });
                        } else {
                            info(Lang.s("تعذر الاستعادة"), Lang.s("الملف ليس نسخة صالحة: ") + failMessage);
                        }
                    }
                });
            }
        }).start();
    }

    private LinearLayout iconBox(int res) {
        LinearLayout box = Ui.column(this);
        box.setGravity(Gravity.CENTER);
        int size = Ui.dp(this, 38);
        box.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        box.setBackground(Ui.rr(this, P.scene ? 0x26FFFFFF : P.surfaceAlt, 12));
        box.addView(Ui.icon(this, res, 18, P.ink));
        return box;
    }

    private LinearLayout row(String label, String value) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        TextView l = Ui.tv(this, label, 12, P.muted, false);
        l.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 96), LinearLayout.LayoutParams.WRAP_CONTENT));
        r.addView(l);
        TextView v = Ui.tv(this, value, 12, P.ink, false);
        v.setLayoutParams(Ui.lpW(1f));
        r.addView(v);
        return r;
    }
}
