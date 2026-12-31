package com.cetabhyas.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.NotesIndex;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.exam.Stats;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Guide;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.TabBar;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.BarView;
import java.util.List;

/** Notes (board 5): subject chips, "पढ़ना जारी रखें", the chapters with reading state, then the question chapters. */
public class NotesActivity extends BaseActivity {
    /** Board order: polity first, then the rest of the notes subjects. */
    private static final String[] CHIPS = {"ind_pol", "ind_his", "ind_geo", "ind_eco", "ca", "civic", "sci", "comp", "ph", "math", "reason", "hindi", "eng"};
    private static final String[] CHIP_LABELS = {"राजव्यवस्था", "इतिहास", "भूगोल", "अर्थव्यवस्था", "Current Affairs", "नागरिक कर्तव्य", "विज्ञान", "कंप्यूटर", "लोक स्वास्थ्य", "गणित", "रीज़निंग", "हिंदी", "English"};

    private NotesIndex index;
    private Bank bank;
    private String subject;
    private LinearLayout body;
    private int chipsScrollX;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        index = NotesIndex.get(this);
        bank = BankStore.get(this);
        Progress p = progress();
        subject = getIntent().getStringExtra("subject");
        if (subject == null || index.chapters(subject).isEmpty()) {
            NotesIndex.Chapter last = index.byKey(p.lastNote);
            subject = last != null ? last.subject : CHIPS[0];
        }
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.SUBJECTS, true);
        String topic = getIntent().getStringExtra("topic");
        if (state == null && topic != null) openTopic(topic);
    }

    /** From Practice's "नोट्स:" link: straight to the chapter that teaches this topic, if one does. */
    private void openTopic(String topic) {
        NotesIndex.Chapter c = index.chapterFor(subject, topic);
        if (c != null) open(c);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        body.removeAllViews();
        UI.add(body, UI.titleRow(this, "नोट्स", readingCount() + " अध्याय · ऑफ़लाइन"), 0);
        UI.add(body, chips(), 14);
        if (index.chapters(subject).isEmpty()) {
            UI.add(body, UI.text(this, "इस विषय के नोट्स अभी उपलब्ध नहीं हैं।", 15, UI.MUTED, UI.REG), 20);
            return;
        }
        UI.add(body, continueCard(), 14);
        View chapters = chapterList();
        UI.add(body, chapters, 14);
        Guide.show(this, "notes",
                Guide.step(chapters, "अध्याय पढ़ें", "किसी अध्याय पर टैप करके पढ़ें। कितना पढ़ा, यह याद रहता है, और सभी नोट्स बिना इंटरनेट के खुलते हैं।"));
        View questions = questionList();
        if (questions != null) UI.add(body, questions, 14);
    }

    private View chips() {
        final HorizontalScrollView sv = new HorizontalScrollView(this);
        sv.setHorizontalScrollBarEnabled(false);
        LinearLayout r = UI.row(this);
        for (int k = 0; k < CHIPS.length; k++) {
            final String code = CHIPS[k];
            TextView chip = UI.chip(this, CHIP_LABELS[k], code.equals(subject));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    chipsScrollX = sv.getScrollX();
                    subject = code;
                    render();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (k > 0) lp.leftMargin = UI.dp(this, 8);
            r.addView(chip, lp);
        }
        sv.addView(r);
        sv.post(new Runnable() {
            @Override
            public void run() {
                sv.scrollTo(chipsScrollX, 0);
            }
        });
        return sv;
    }

    private int readingCount() {
        int n = 0;
        for (String code : index.subjects()) for (NotesIndex.Chapter c : index.chapters(code)) if (c.isReading() && !c.isQuick()) n++;
        return n;
    }

    private void open(NotesIndex.Chapter c) {
        Intent i = Nav.intent(this, "NoteReaderActivity");
        i.putExtra("key", c.key);
        Nav.open(this, i);
    }

    private View continueCard() {
        Progress p = progress();
        NotesIndex.Chapter c = index.byKey(p.lastNote);
        String title, meta;
        float frac;
        final NotesIndex.Chapter target;
        if (c == null) {
            target = firstReading(subject);
            title = "पढ़ना शुरू करें";
            meta = Subjects.label(subject) + " · अध्याय 1 से";
            frac = 0;
        } else {
            target = c;
            Integer read = p.noteRead.get(c.key);
            title = NoteReaderActivity.chapterLabel(c);
            meta = Subjects.label(c.subject) + (read == null ? "" : " · " + read + "% पढ़ा");
            frac = read == null ? 0 : read / 100f;
        }
        LinearLayout card = UI.row(this);
        card.setBackground(UI.press(this, UI.outline(this, UI.CARD, 16, UI.LINE, 1), 16));
        UI.pad(card, 14, 12, 14, 12);
        card.addView(thumb(), new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 66)));
        LinearLayout t = UI.col(this);
        t.addView(UI.text(this, "पढ़ना जारी रखें", 12, UI.MUTED, UI.SEMI));
        t.addView(UI.ellipsize(UI.text(this, title, 16, UI.INK, UI.BOLD), 2));
        t.addView(UI.ellipsize(UI.text(this, meta, 13, UI.INK2, UI.REG), 1));
        BarView bar = new BarView(this, UI.LINE_SOFT, UI.INDIGO);
        bar.set(frac, UI.INDIGO);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, UI.dp(this, 5));
        bl.topMargin = UI.dp(this, 6);
        t.addView(bar, bl);
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = UI.dp(this, 14);
        card.addView(t, tl);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (target != null) open(target);
            }
        });
        return card;
    }

    /** The board's little page drawing: heading line, text lines, one highlighted line. */
    private View thumb() {
        LinearLayout th = UI.col(this);
        th.setBackground(UI.outline(this, UI.nt(0xFFF1ECE3), 6, UI.nt(0xFFE0D9CC), 1));
        UI.pad(th, 7, 8, 7, 8);
        int[][] lines = {{UI.br(0xFF3B3FB6), 70, 4}, {UI.nt(0xFFCFC7B8), 100, 3}, {UI.nt(0xFFCFC7B8), 100, 3}, {UI.dk(0xFFF2D38A), 80, 3}, {UI.nt(0xFFCFC7B8), 100, 3}};
        for (int[] l : lines) {
            View v = new View(this);
            v.setBackground(UI.rr(this, l[0], 2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UI.dp(this, l[2]));
            lp.width = (int) (UI.dp(this, 36) * l[1] / 100f);
            lp.bottomMargin = UI.dp(this, 4);
            th.addView(v, lp);
        }
        return th;
    }

    private NotesIndex.Chapter firstReading(String code) {
        for (NotesIndex.Chapter c : index.chapters(code)) if (c.isReading()) return c;
        return null;
    }

    private LinearLayout listBox(String left, String right) {
        LinearLayout box = UI.card(this, 16);
        UI.pad(box, 0, 6, 0, 6);
        LinearLayout head = UI.row(this);
        UI.pad(head, 14, 6, 14, 4);
        TextView a = UI.text(this, left, 12, UI.MUTED, UI.BOLD);
        a.setLetterSpacing(.04f);
        head.addView(a, UI.lpW(1));
        TextView b = UI.text(this, right, 12, UI.MUTED, UI.BOLD);
        b.setLetterSpacing(.04f);
        head.addView(b);
        box.addView(head);
        return box;
    }

    private View chapterList() {
        Progress p = progress();
        LinearLayout box = listBox("अध्याय", "पढ़ें, फिर अभ्यास");
        for (NotesIndex.Chapter c : index.chapters(subject)) {
            if (c.isReading()) box.addView(chapterRow(c, p));
        }
        return box;
    }

    /** The subject's PYQ, new-format and practice chapters, each opening its own question set. */
    private View questionList() {
        Progress p = progress();
        LinearLayout box = null;
        for (final NotesIndex.Chapter c : index.chapters(subject)) {
            if (c.isReading()) continue;
            final List<Question> set = bank.bySet(c.subject, c.bankSet());
            if (set.isEmpty()) continue;
            if (box == null) box = listBox("प्रश्न-अध्याय", "हल करें");
            int left = PracticeSet.available(set, p).size();
            int[] at = Stats.attempts(set, p);
            String meta = set.size() + " प्रश्न" + (at[1] > 0 ? " · " + Stats.accuracy(at[0], at[1]) + " सही" : "");
            View.OnClickListener go = new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Nav.practiceSet(NotesActivity.this, c.subject, c.bankSet(), c.title);
                }
            };
            box.addView(row(String.valueOf(c.no), UI.LINE_SOFT, UI.INK2, c.title, meta, left, c.title, go, go));
        }
        return box;
    }

    private View chapterRow(final NotesIndex.Chapter c, Progress p) {
        Integer read = p.noteRead.get(c.key);
        int state = NotesIndex.state(read);
        int dotBg = state == NotesIndex.DONE ? UI.CORRECT : state == NotesIndex.MID ? UI.INDIGO : UI.LINE_SOFT;
        int dotFg = state == NotesIndex.TODO ? UI.INK2 : UI.CARD;
        List<Question> pool = c.topics.isEmpty() ? null : bank.byTopics(c.subject, c.topics);
        String meta;
        if (state == NotesIndex.DONE) {
            int[] at = pool == null || pool.isEmpty() ? new int[]{0, 0} : Stats.attempts(pool, p);
            meta = at[1] > 0 ? "पढ़ लिया · " + Stats.accuracy(at[0], at[1]) + " सही" : "पढ़ लिया";
        } else if (state == NotesIndex.MID) {
            meta = read + "% पढ़ा";
        } else {
            meta = c.description.isEmpty() ? "बाकी" : "बाकी · " + c.description;
        }
        int count = pool == null || pool.isEmpty() ? 0 : PracticeSet.available(pool, p).size();
        View.OnClickListener practise = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (c.topics.size() == 1) {
                    Nav.practice(NotesActivity.this, c.subject, c.topics.get(0), null, null, null);
                } else {
                    Nav.practiceTopics(NotesActivity.this, c.subject, c.topics.toArray(new String[0]), c.title);
                }
            }
        };
        View.OnClickListener read1 = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(c);
            }
        };
        return row(c.isQuick() ? "★" : String.valueOf(c.no), dotBg, dotFg, c.title, meta, count, c.title, practise, read1);
    }

    /** One list row: numbered dot, title and meta, and an "N प्रश्न" pill when {@code count} > 0. */
    private View row(String dotText, int dotBg, int dotFg, String title, String meta, int count, String what,
                     View.OnClickListener onPill, View.OnClickListener onRow) {
        LinearLayout col = UI.col(this);
        col.addView(UI.divider(this, UI.nt(0xFFF1ECE3)));
        LinearLayout r = UI.row(this);
        UI.pad(r, 14, 8, 14, 8);
        r.setMinimumHeight(UI.dp(this, 44));
        r.setBackground(UI.press(this, UI.rr(this, UI.CARD, 0), 0));
        TextView dot = UI.text(this, dotText, 12, dotFg, UI.BOLD);
        dot.setGravity(Gravity.CENTER);
        dot.setBackground(UI.rr(this, dotBg, 11));
        r.addView(dot, new LinearLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22)));
        LinearLayout t = UI.col(this);
        t.addView(UI.lines(UI.text(this, title, 15, UI.INK, UI.SEMI), 1.15f));
        t.addView(UI.ellipsize(UI.text(this, meta, 12, UI.MUTED, UI.REG), 1));
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = tl.rightMargin = UI.dp(this, 10);
        r.addView(t, tl);
        if (count > 0) {
            TextView mini = UI.text(this, count + " प्रश्न", 13, UI.INDIGO, UI.BOLD);
            mini.setBackground(UI.press(this, UI.rr(this, UI.INDIGO_SOFT, 8), 8));
            UI.pad(mini, 10, 5, 10, 5);
            mini.setContentDescription(what + " — " + count + " प्रश्न का अभ्यास");
            mini.setOnClickListener(onPill);
            r.addView(mini);
        }
        r.setOnClickListener(onRow);
        col.addView(r);
        return col;
    }
}
