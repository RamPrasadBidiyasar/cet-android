package com.cetabhyas.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.widget.Toast;

/** Opens screens by name, so screens can link to ones built later without a compile-time dependency. */
public final class Nav {
    private Nav() {}

    public static Intent intent(Activity a, String screen) {
        Intent i = new Intent();
        i.setClassName(a, "com.cetabhyas.ui.screen." + screen);
        return i;
    }

    public static void open(Activity a, Intent i) {
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "जल्द आ रहा है", Toast.LENGTH_SHORT).show();
        }
    }

    public static void open(Activity a, String screen) {
        open(a, intent(a, screen));
    }

    /** Practice a subject, topic or explicit list of ids. Any of them may be null. */
    public static void practice(Activity a, String subject, String topic, String mode, String[] ids, String title) {
        Intent i = intent(a, "PracticeActivity");
        if (subject != null) i.putExtra("subject", subject);
        if (topic != null) i.putExtra("topic", topic);
        if (mode != null) i.putExtra("mode", mode);
        if (ids != null) i.putExtra("ids", ids);
        if (title != null) i.putExtra("title", title);
        open(a, i);
    }

    /** Where "नोट्स: … →" goes: quick notes on the Topic screen for subjects without PDFs, else the Notes reader. */
    public static void notesFor(Activity a, String subject, String topic) {
        boolean noPdf = subject != null && (subject.startsWith("raj_") || subject.equals("ca"));
        Intent i = intent(a, noPdf ? "TopicActivity" : "NotesActivity");
        i.putExtra("subject", subject);
        if (topic != null) i.putExtra("topic", topic);
        open(a, i);
    }
}
