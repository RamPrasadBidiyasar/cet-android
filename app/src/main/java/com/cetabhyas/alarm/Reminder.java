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

/** Up to four "questions left" notifications a day, at the learner's times; one inexact alarm is armed at a time. */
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
                nextTrigger(p.remindAt, System.currentTimeMillis(), p.zone), pi);
    }

    /** The next of the reminder times (minutes after midnight, sorted) still ahead today, else the first tomorrow. */
    public static long nextTrigger(int[] times, long now, ZoneId zone) {
        ZonedDateTime n = Instant.ofEpochMilli(now).atZone(zone);
        for (int m : times) {
            ZonedDateTime t = n.with(LocalTime.of(m / 60, m % 60));
            if (t.isAfter(n)) return t.toInstant().toEpochMilli();
        }
        return n.with(LocalTime.of(times[0] / 60, times[0] % 60)).plusDays(1).toInstant().toEpochMilli();
    }

    /** "सुबह 9:00", "दोपहर 1:30", "शाम 7:00", "रात 9:15" for minutes after midnight. */
    public static String label(int minutes) {
        int h = minutes / 60, m = minutes % 60, h12 = h % 12 == 0 ? 12 : h % 12;
        String part = h < 4 ? "रात" : h < 12 ? "सुबह" : h < 16 ? "दोपहर" : h < 20 ? "शाम" : "रात";
        return String.format(java.util.Locale.US, "%s %d:%02d", part, h12, m);
    }

    /** The line under the title: a nudge, or on the day's last reminder (or any later firing) a last call. */
    static String subtext(int[] times, long now, ZoneId zone) {
        LocalTime n = Instant.ofEpochMilli(now).atZone(zone).toLocalTime();
        int last = times[times.length - 1];
        boolean isLast = n.getHour() * 60 + n.getMinute() >= last;
        return isLast ? "आज की आख़िरी याद — स्ट्रीक बचाने के लिए अभी 10 मिनट दें।" : "10 मिनट का अभ्यास स्ट्रीक बचाए रखेगा।";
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
