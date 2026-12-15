package com.cetabhyas.ui.screen;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.R;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.exam.QuickNotes;
import com.cetabhyas.exam.Stats;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.UI;
import java.util.List;

/**
 * Topic (board 3): one subject's practice modes and topics with 0–5 level dots. With extra "notes" it shows the
 * subject's "त्वरित नोट्स" instead (Rajasthan subjects and current affairs have no notes PDF).
 */
public class TopicActivity extends BaseActivity {
    private static final String[][] MODES = {
            {"learn", "सीखें", "हर उत्तर के बाद व्याख्या, कोई टाइमर नहीं"},
            {"timed", "टाइम्ड 20", "72 सेकंड/प्रश्न, अंत में व्याख्या"},
            {"format", "नए प्रारूप", "अभिकथन-कारण, सुमेलन, कथन"},
            {"pyq", "केवल PYQ", "पिछले CET पेपरों के प्रश्न"},
    };
    private static final int PYQ_CAP = 50;

    private String subject, mode = "learn";
    private Bank bank;
    private LinearLayout body, modes, topics;
    private TextView cta, masteryText;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        subject = getIntent().getStringExtra("subject");
        bank = BankStore.get(this);
        if (getIntent().getBooleanExtra("notes", false)) {
            showQuickNotes(getIntent().getStringExtra("topic"));
            return;
        }
        buildSubject();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (topics != null) renderTopics();
    }

    private String subjectName() {
        List<Question> qs = bank.bySubject(subject);
        return qs.isEmpty() ? Subjects.rowName(subject) : qs.get(0).subject;
    }

    private void buildSubject() {
        LinearLayout root = UI.col(this);
        root.setBackgroundColor(UI.PAPER);
        body = UI.col(this);
        UI.pad(body, 20, 18, 20, 12);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        UI.add(body, UI.backLink(this, "विषय"), 0);
        LinearLayout head = UI.row(this);
        LinearLayout ht = UI.col(this);
        ht.addView(UI.lines(UI.text(this, subjectName(), 25, UI.INK, UI.BOLD), 1.1f));
        int share = Subjects.examShare(subject);
        String meta = bank.bySubject(subject).size() + " प्रश्न · " + bank.topics(subject).size() + " टॉपिक"
                + (share > 0 ? " · परीक्षा में ~" + share + " प्रश्न" : "");
        ht.addView(UI.text(this, meta, 13, UI.MUTED, UI.REG));
        head.addView(ht, UI.lpW(1));
        LinearLayout mb = UI.col(this);
        mb.setGravity(Gravity.CENTER_HORIZONTAL);
        masteryText = UI.text(this, "", 24, UI.INDIGO, UI.BOLD);
        mb.addView(masteryText);
        mb.addView(UI.text(this, "महारत", 12, UI.MUTED, UI.REG));
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2);
        ml.leftMargin = UI.dp(this, 12);
        head.addView(mb, ml);
        UI.add(body, head, 14);

        modes = UI.col(this);
        UI.add(body, modes, 14);

        topics = UI.card(this, 16);
        UI.pad(topics, 0, 6, 0, 6);
        UI.add(body, topics, 14);

        LinearLayout bar = UI.row(this);
        UI.pad(bar, 20, 12, 20, 20);
        bar.setBackgroundColor(UI.PAPER);
        FrameLayout notes = new FrameLayout(this);
        notes.setBackground(UI.press(this, UI.outline(this, UI.CARD, 14, UI.BTN_LINE, 1.5f), 14));
        notes.addView(UI.icon(this, R.drawable.ic_book, UI.INK, 22), new FrameLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22), Gravity.CENTER));
        notes.setContentDescription("नोट्स पढ़ें");
        notes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.notesFor(TopicActivity.this, subject, null);
            }
        });
        bar.addView(notes, new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 52)));
        cta = UI.button(this, "", UI.INDIGO, UI.CARD);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, UI.dp(this, 52), 1);
        cl.leftMargin = UI.dp(this, 10);
        bar.addView(cta, cl);
        cta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                start(null);
            }
        });
        root.addView(bar);
        setContentView(root);
        renderModes();
    }

    private int pyqCount() {
        return Math.min(PYQ_CAP, PracticeSet.build(bank.bySubject(subject), progress(), PYQ_CAP, PracticeSet.Mode.PYQ_ONLY, 1, 0).size());
    }

    private void renderModes() {
        modes.removeAllViews();
        LinearLayout row = null;
        for (int k = 0; k < MODES.length; k++) {
            final String[] m = MODES[k];
            if (k % 2 == 0) {
                row = UI.row(this);
                row.setGravity(Gravity.TOP);
                UI.add(modes, row, 10);
            }
            boolean on = m[0].equals(mode);
            LinearLayout b = UI.col(this);
            b.setBackground(UI.press(this, UI.outline(this, on ? UI.INDIGO_BG : UI.CARD, 14, on ? UI.INDIGO : UI.LINE, 1.5f), 14));
            UI.pad(b, 12, 10, 12, 10);
            b.addView(UI.text(this, m[1], 15, UI.INK, UI.BOLD));
            b.addView(UI.lines(UI.text(this, m[2], 12, UI.INK2, UI.REG), 1.1f));
            b.setTranslationY(on ? -UI.dp(this, 1) : 0);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mode = m[0];
                    renderModes();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            if (k % 2 == 1) lp.leftMargin = UI.dp(this, 10);
            row.addView(b, lp);
        }
        String label;
        switch (mode) {
            case "timed": label = "टाइम्ड शुरू करें · " + PracticeSet.TIMED_SIZE + " प्रश्न"; break;
            case "format": label = "नए प्रारूप · " + PracticeSet.SIZE + " प्रश्न"; break;
            case "pyq": label = "PYQ शुरू करें · " + pyqCount() + " प्रश्न"; break;
            default: label = "सीखना शुरू करें · " + PracticeSet.SIZE + " प्रश्न"; break;
        }
        cta.setText(label);
        UI.withArrow(cta);
    }

    /** Starts practice in the chosen mode, for one topic or (topic == null) the whole subject. */
    private void start(String topic) {
        switch (mode) {
            case "timed":
                Nav.practice(this, subject, topic, PracticeSet.Mode.NEW_FIRST.name(), null, null, true, 0);
                break;
            case "format":
                Nav.practice(this, subject, topic, PracticeSet.Mode.FORMATS.name(), null, null);
                break;
            case "pyq":
                Nav.practice(this, subject, topic, PracticeSet.Mode.PYQ_ONLY.name(), null, null, false, PYQ_CAP);
                break;
            default:
                Nav.practice(this, subject, topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                break;
        }
    }

    private void renderTopics() {
        Progress p = progress();
        masteryText.setText(Math.round(PracticeSet.mastery(bank.bySubject(subject), p) * 100) + "%");
        topics.removeAllViews();
        LinearLayout h = UI.row(this);
        UI.pad(h, 14, 6, 14, 4);
        TextView a = UI.text(this, "टॉपिक", 12, UI.MUTED, UI.BOLD);
        a.setLetterSpacing(.04f);
        h.addView(a, UI.lpW(1));
        TextView b = UI.text(this, "स्तर 0–5", 12, UI.MUTED, UI.BOLD);
        b.setLetterSpacing(.04f);
        h.addView(b);
        topics.addView(h);
        for (final String topic : bank.topics(subject)) {
            List<Question> qs = bank.byTopic(subject, topic);
            int count = PracticeSet.available(qs, p).size();
            int[] at = Stats.attempts(qs, p);
            String meta;
            if (subject.equals(p.lastSubject) && topic.equals(p.lastTopic)) meta = count + " प्रश्न · अभी चल रहा";
            else if (at[1] == 0) meta = count + " प्रश्न · शुरू नहीं किया";
            else meta = count + " प्रश्न · " + Stats.accuracy(at[0], at[1]) + " सही";
            int level = at[1] == 0 ? 0 : PracticeSet.level(PracticeSet.mastery(qs, p));
            LinearLayout row = UI.row(this);
            UI.pad(row, 14, 9, 14, 9);
            row.setMinimumHeight(UI.dp(this, 44));
            row.setBackground(UI.press(this, UI.rr(this, 0, 0), 0));
            LinearLayout t = UI.col(this);
            t.addView(UI.text(this, topic, 15, UI.INK, UI.SEMI));
            t.addView(UI.text(this, meta, 12, UI.MUTED, UI.REG));
            row.addView(t, UI.lpW(1));
            LinearLayout dots = UI.row(this);
            dots.setContentDescription("स्तर " + level + " / 5");
            for (int d = 0; d < 5; d++) {
                View dot = new View(this);
                dot.setBackground(UI.rr(this, d < level ? UI.INDIGO : 0xFFE4DFF5, 4));
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(UI.dp(this, 8), UI.dp(this, 8));
                if (d > 0) dl.leftMargin = UI.dp(this, 3);
                dots.addView(dot, dl);
            }
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
            dlp.leftMargin = UI.dp(this, 12);
            row.addView(dots, dlp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    start(topic);
                }
            });
            topics.addView(row);
        }
    }

    // ---- त्वरित नोट्स --------------------------------------------------------------------------------------------

    private void showQuickNotes(String onlyTopic) {
        LinearLayout b = UI.col(this);
        UI.pad(b, 20, 18, 20, 20);
        setScreen(b, -1, true);
        UI.add(b, UI.backLink(this, onlyTopic != null ? "वापस" : Subjects.label(subject)), 0);
        UI.add(b, UI.text(this, "त्वरित नोट्स", 25, UI.INK, UI.BOLD), 6);
        UI.add(b, UI.text(this, subjectName() + " · प्रश्नों की व्याख्याओं से बने तथ्य", 13, UI.MUTED, UI.REG), 0);
        for (final String topic : bank.topics(subject)) {
            if (onlyTopic != null && !onlyTopic.equals(topic)) continue;
            List<String> facts = QuickNotes.forTopic(bank.byTopic(subject, topic));
            if (facts.isEmpty()) continue;
            LinearLayout card = UI.card(this, 16);
            UI.pad(card, 14, 12, 14, 12);
            LinearLayout h = UI.row(this);
            h.addView(UI.text(this, topic, 16, UI.INK, UI.BOLD), UI.lpW(1));
            TextView go = UI.text(this, "अभ्यास →", 13, UI.INDIGO, UI.BOLD);
            go.setMinHeight(UI.dp(this, 32));
            go.setGravity(Gravity.CENTER_VERTICAL);
            go.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Nav.practice(TopicActivity.this, subject, topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                }
            });
            h.addView(go);
            card.addView(h);
            for (String f : facts) {
                LinearLayout line = UI.row(this);
                line.setGravity(Gravity.TOP);
                line.addView(UI.text(this, "•", 14, UI.INDIGO, UI.BOLD));
                TextView ft = UI.lines(UI.text(this, f, 14, UI.BODY, UI.REG), 1.3f);
                LinearLayout.LayoutParams fl = UI.lpW(1);
                fl.leftMargin = UI.dp(this, 8);
                line.addView(ft, fl);
                UI.add(card, line, 8);
            }
            UI.add(b, card, 14);
        }
    }
}
