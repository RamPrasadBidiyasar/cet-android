package com.cetabhyas.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.cetabhyas.R;
import com.cetabhyas.store.Store;
import com.cetabhyas.ui.screen.HomeActivity;

/** Shows the daily reminder unless today's goal is already met, then arms tomorrow's. */
public class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "daily";

    @Override
    public void onReceive(Context context, Intent intent) {
        // Arm tomorrow first so a failure below can never end the chain.
        Reminder.schedule(context);
        String text = Reminder.message(Store.get(context), System.currentTimeMillis());
        if (text == null) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "रोज़ का अभ्यास", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, HomeActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_tick)
                .setContentTitle(text)
                .setContentText("10 मिनट का अभ्यास स्ट्रीक बचाए रखेगा।")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        nm.notify(1, n);
    }
}
