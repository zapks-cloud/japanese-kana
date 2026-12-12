package com.zaid.nihongo;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

public final class Reminder {

    public static final String CHANNEL = "reminder";
    public static final int ID = 1001;
    public static final String ACTION_DISMISS = "com.zaid.nihongo.DISMISS";

    private static PendingIntent alarmIntent(Context c) {
        Intent i = new Intent(c, ReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, 0, i, flags);
    }

    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Store s = Store.get(c);
        PendingIntent pi = alarmIntent(c);
        am.cancel(pi);
        if (!s.reminderOn()) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, s.reminderHour());
        cal.set(Calendar.MINUTE, s.reminderMin());
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long at = cal.getTimeInMillis();
        if (at <= System.currentTimeMillis()) at += AlarmManager.INTERVAL_DAY;
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, at, AlarmManager.INTERVAL_DAY, pi);
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(alarmIntent(c));
    }

    public static void show(Context c) {
        Store s = Store.get(c);
        if (!s.reminderOn()) return;
        int due = s.dueCount();

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, c.getString(R.string.channel_reminder),
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription(Lang.s("تذكير يومي بمراجعة الحروف اليابانية"));
            nm.createNotificationChannel(ch);
        }

        Intent open = new Intent(c, ReviewActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int pf = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) pf |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent piOpen = PendingIntent.getActivity(c, 1, open, pf);

        Intent dis = new Intent(c, ReminderReceiver.class);
        dis.setAction(ACTION_DISMISS);
        PendingIntent piDis = PendingIntent.getBroadcast(c, 2, dis, pf);

        String text = due > 0
                ? (due == 1 ? Lang.s("لديك بطاقة واحدة مستحقة اليوم") : Lang.s("لديك ") + due + Lang.s(" بطاقة مستحقة اليوم"))
                : Lang.s("لا بطاقات مستحقة، ومراجعة قصيرة تكفي للحفاظ على السلسلة");

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(c, CHANNEL);
        else b = new Notification.Builder(c);

        b.setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(Lang.s("وقت مراجعة الحروف اليابانية"))
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(piOpen)
                .addAction(0, Lang.s("ابدأ المراجعة"), piOpen)
                .addAction(0, Lang.s("لاحقاً"), piDis);

        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_DEFAULT);

        nm.notify(ID, b.build());
    }
}
