package com.zaid.nihongo;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SplashActivity extends Activity {

    private boolean started = false;
    private int waited = 0;
    private Palette P;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.init(this);
        P = Theme.p();
        Data.load(this);
        Data.loadUserWordsAsync(this);
        Content.loadAsync(this);
        Strokes.load(this);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(P.bg);
        ImageView art = new ImageView(this);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        art.setImageResource(P.scene ? R.drawable.bg_night_home : R.drawable.bg_light_home);
        frame.addView(art, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(0x00000000);
        root.setLayoutDirection(Lang.en() ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        root.setGravity(Gravity.CENTER);
        frame.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(frame);

        TextView glyph = Ui.jp(this, "あ", 64, P.onPrimary);
        glyph.setGravity(Gravity.CENTER);
        int size = Ui.dp(this, 124);
        LinearLayout badge = Ui.column(this);
        badge.setBackground(Ui.circle(this, P.primary));
        badge.setGravity(Gravity.CENTER);
        badge.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        badge.addView(glyph);
        root.addView(badge);

        TextView name = Ui.tv(this, Lang.s("حروفي اليابانية"), 24, P.ink, true);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 20);
        name.setLayoutParams(nlp);
        root.addView(name);

        final TextView sub = Ui.tv(this, Lang.s("الأبجدية والمفردات بالتكرار المتباعد"), 13, P.muted, false);
        sub.setShadowLayer(8f, 0f, 1f, 0x66000000);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 8);
        sub.setLayoutParams(slp);
        root.addView(sub);

        Reminder.schedule(this);

        // while the bundled vocabulary is being read, say so instead of showing a bare splash
        final Handler h = new Handler();
        h.postDelayed(new Runnable() {
            public void run() {
                if (started) return;
                if (!Data.userWordsReady) {
                    sub.setText(Lang.s("جارٍ تجهيز المفردات...") + " " + Data.wordCount() + Lang.s(" كلمة حتى الآن"));
                    h.postDelayed(this, 400);
                } else {
                    sub.setText(Lang.s("الأبجدية والمفردات بالتكرار المتباعد"));
                }
            }
        }, 300);

        new Handler().postDelayed(new Runnable() {
            public void run() { maybeAskNotifications(); }
        }, 1000);
    }

    private void maybeAskNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !Store.get(this).askedNotif()
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            Store.get(this).setAskedNotif();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
            new Handler().postDelayed(new Runnable() {
                public void run() { go(); }
            }, 6000);
        } else {
            go();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        go();
    }

    private void go() {
        if (started) return;
        // Imported words are read off the disk on a background thread; wait for them so the
        // first screen already counts every word (a few thousand reads a fraction of a second).
        if ((!Data.userWordsReady || !Content.ready) && waited < 200) {
            waited++;
            new Handler().postDelayed(new Runnable() {
                public void run() { go(); }
            }, 100);
            return;
        }
        started = true;
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
