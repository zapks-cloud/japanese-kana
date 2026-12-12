package com.zaid.nihongo;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (i != null && Reminder.ACTION_DISMISS.equals(i.getAction())) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(Reminder.ID);
            return;
        }
        Data.load(c);
        Reminder.show(c);
        // keep the daily chain alive after a reboot or an app update
        Reminder.schedule(c);
    }
}
