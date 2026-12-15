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
        practice(a, subject, topic, mode, ids, title, false, 0);
    }

    /** As above; {@code timed} plays a timed set, {@code size} > 0 overrides the set size. */
    public static void practice(Activity a, String subject, String topic, String mode, String[] ids, String title,
                                boolean timed, int size) {
        Intent i = intent(a, "PracticeActivity");
        if (timed) i.putExtra("timed", true);
        if (size > 0) i.putExtra("size", size);
        if (subject != null) i.putExtra("subject", subject);
        if (topic != null) i.putExtra("topic", topic);
        if (mode != null) i.putExtra("mode", mode);
        if (ids != null) i.putExtra("ids", ids);
        if (title != null) i.putExtra("title", title);
        open(a, i);
    }

    /** A practice set drawn from several topics of one subject (a notes chapter that spans them). */
    public static void practiceTopics(Activity a, String subject, String[] topics, String title) {
        Intent i = intent(a, "PracticeActivity");
        i.putExtra("subject", subject);
        i.putExtra("topics", topics);
        i.putExtra("title", title);
        open(a, i);
    }

    /** Where "नोट्स: … →" goes: quick notes on the Topic screen for subjects without PDFs, else the Notes reader. */
    public static void notesFor(Activity a, String subject, String topic) {
        boolean noPdf = com.cetabhyas.data.Subjects.quickNotesOnly(subject);
        Intent i = intent(a, noPdf ? "TopicActivity" : "NotesActivity");
        i.putExtra("subject", subject);
        if (noPdf) i.putExtra("notes", true);
        if (topic != null) i.putExtra("topic", topic);
        open(a, i);
    }
}
