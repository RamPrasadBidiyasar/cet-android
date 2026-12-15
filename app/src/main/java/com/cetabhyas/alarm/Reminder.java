package com.cetabhyas.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.cetabhyas.exam.Plan;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** One daily "questions left" notification, scheduled as a single inexact alarm at a time. */
public final class Reminder {
    private Reminder() {}

    public static final String ACTION = "com.cetabhyas.REMINDER";
    public static final String CHANNEL = "daily";

    /**
     * Creates the reminder channel. Called when Home opens: on Android 13+ an app that targets API 30 gets the
     * notification-permission prompt when it creates its first channel while on screen.
     */
    public static void ensureChannel(Context context) {
        android.app.NotificationManager nm = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.createNotificationChannel(new android.app.NotificationChannel(CHANNEL, "रोज़ का अभ्यास",
                    android.app.NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    /** The Settings warning when the reminder is on in the app but the phone blocks the app's notifications. */
    public static String blockedNote(boolean remindOn, boolean phoneAllows) {
        return remindOn && !phoneAllows ? "फ़ोन की सेटिंग में इस ऐप की सूचनाएँ बंद हैं। चालू करने के लिए यहाँ टैप करें।" : null;
    }

    /** (Re)arms the next reminder, or cancels it when reminders are off. */
    public static void schedule(Context context) {
        Context app = context.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intent(app);
        am.cancel(pi);
        Progress p = Store.get(app);
        if (!p.remind) return;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                nextTrigger(p.remindHour, p.remindMin, System.currentTimeMillis(), p.zone), pi);
    }

    /** Next time the clock shows hour:minute, today if still ahead, otherwise tomorrow. */
    static long nextTrigger(int hour, int minute, long now, ZoneId zone) {
        ZonedDateTime n = Instant.ofEpochMilli(now).atZone(zone);
        ZonedDateTime t = n.with(LocalTime.of(hour, minute));
        if (!t.isAfter(n)) t = t.plusDays(1);
        return t.toInstant().toEpochMilli();
    }

    /** "आज के N प्रश्न बाकी हैं", or null once today's goal is met. */
    static String message(Progress p, long now) {
        int left = Plan.todayGoal(p.goal) - p.today(now).done;
        return left <= 0 ? null : "आज के " + left + " प्रश्न बाकी हैं";
    }

    private static PendingIntent intent(Context app) {
        Intent i = new Intent(app, ReminderReceiver.class).setAction(ACTION);
        return PendingIntent.getBroadcast(app, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
