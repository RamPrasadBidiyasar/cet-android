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
            if (Anim.on()) a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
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

    /** Practice one source set of a subject, e.g. a notes chapter's 40 new-format questions ("notes_new_format"). */
    public static void practiceSet(Activity a, String subject, String set, String title) {
        Intent i = intent(a, "PracticeActivity");
        i.putExtra("subject", subject);
        i.putExtra("set", set);
        i.putExtra("title", title);
        open(a, i);
    }

    /** Where "नोट्स: … →" goes: the quick notes screen for subjects without notes, else the Notes list. */
    public static void notesFor(Activity a, String subject, String topic) {
        boolean quick = com.cetabhyas.data.Subjects.quickNotesOnly(subject);
        Intent i = intent(a, quick ? "QuickNotesActivity" : "NotesActivity");
        i.putExtra("subject", subject);
        if (topic != null) i.putExtra("topic", topic);
        open(a, i);
    }

    /** A subject's Topic screen. */
    public static void subject(Activity a, String code) {
        Intent i = intent(a, "TopicActivity");
        i.putExtra("subject", code);
        open(a, i);
    }

    /** The notes reader at a chapter ("ind_pol/02"). */
    public static void chapter(Activity a, String key) {
        Intent i = intent(a, "NoteReaderActivity");
        i.putExtra("key", key);
        open(a, i);
    }
}
