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
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.TabBar;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.BarView;
import java.util.List;

/** Notes (board 5): subject chips, "पढ़ना जारी रखें", and each PDF's chapters with reading state and practice. */
public class NotesActivity extends BaseActivity {
    /** Board order: polity first, then the rest of the PDF subjects. */
    private static final String[] CHIPS = {"ind_pol", "ind_his", "ind_geo", "ind_eco", "sci", "comp", "ph", "ca", "math", "reason", "hindi", "eng"};
    private static final String[] CHIP_LABELS = {"राजव्यवस्था", "इतिहास", "भूगोल", "अर्थव्यवस्था", "विज्ञान", "कंप्यूटर", "लोक स्वास्थ्य", "समसामयिकी", "गणित", "रीज़निंग", "हिंदी", "English"};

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
            String last = p.lastPdf.isEmpty() ? null : index.subjectOf(p.lastPdf);
            subject = last != null ? last : CHIPS[0];
        }
        body = UI.col(this);
        UI.pad(body, 20, 22, 20, 16);
        setScreen(body, TabBar.SUBJECTS, true);
        String topic = getIntent().getStringExtra("topic");
        if (state == null && topic != null) openTopic(topic);
    }

    /** From Practice's "नोट्स:" link: straight to the chapter that teaches this topic, if one does. */
    private void openTopic(String topic) {
        for (NotesIndex.Chapter c : index.chapters(subject)) {
            if (c.topics.contains(topic)) {
                open(c.file, c.page);
                return;
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        body.removeAllViews();
        UI.add(body, UI.titleRow(this, "नोट्स", "14 PDF · ऑफ़लाइन उपलब्ध"), 0);
        UI.add(body, chips(), 14);
        UI.add(body, continueCard(), 14);
        UI.add(body, chapterList(), 14);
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

    private void open(String file, int page) {
        Intent i = Nav.intent(this, "PdfActivity");
        i.putExtra("file", file);
        if (page > 0) i.putExtra("page", page);
        Nav.open(this, i);
    }

    private View continueCard() {
        Progress p = progress();
        String file = p.lastPdf;
        String code = file.isEmpty() ? null : index.subjectOf(file);
        Integer saved = code == null ? null : p.pdfPage.get(file);
        NotesIndex.Chapter c = saved == null ? null : index.chapterAt(file, saved);
        String title, meta;
        float frac;
        final String openFile;
        final int openPage;
        if (c == null) {
            List<NotesIndex.Chapter> l = index.chapters(subject);
            NotesIndex.Chapter first = l.get(0);
            openFile = first.file;
            openPage = 0;
            title = "पढ़ना शुरू करें";
            meta = NotesIndex.fileLabel(subject, first.file) + " · अध्याय 1 से";
            frac = 0;
        } else {
            openFile = file;
            openPage = 0;
            title = "अध्याय " + c.no + " · " + c.title;
            meta = NotesIndex.fileLabel(code, file) + " · पृष्ठ " + saved + " से";
            frac = index.fraction(c, saved);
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
                open(openFile, openPage);
            }
        });
        return card;
    }

    /** The board's little page drawing: heading line, text lines, one highlighted line. */
    private View thumb() {
        LinearLayout th = UI.col(this);
        th.setBackground(UI.outline(this, 0xFFF1ECE3, 6, 0xFFE0D9CC, 1));
        UI.pad(th, 7, 8, 7, 8);
        int[][] lines = {{0xFF3B3FB6, 70, 4}, {0xFFCFC7B8, 100, 3}, {0xFFCFC7B8, 100, 3}, {0xFFF2D38A, 80, 3}, {0xFFCFC7B8, 100, 3}};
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

    private View chapterList() {
        Progress p = progress();
        LinearLayout box = UI.card(this, 16);
        UI.pad(box, 0, 6, 0, 6);
        LinearLayout head = UI.row(this);
        UI.pad(head, 14, 6, 14, 4);
        TextView a = UI.text(this, "अध्याय", 12, UI.MUTED, UI.BOLD);
        a.setLetterSpacing(.04f);
        head.addView(a, UI.lpW(1));
        TextView b = UI.text(this, "पढ़ें, फिर अभ्यास", 12, UI.MUTED, UI.BOLD);
        b.setLetterSpacing(.04f);
        head.addView(b);
        box.addView(head);
        List<String> files = index.files(subject);
        for (String file : files) {
            if (files.size() > 1) {
                TextView fh = UI.text(this, NotesIndex.fileLabel(subject, file), 13, UI.INDIGO, UI.BOLD);
                fh.setBackgroundColor(UI.INDIGO_BG);
                UI.pad(fh, 14, 6, 14, 6);
                box.addView(fh);
            }
            for (NotesIndex.Chapter c : index.chapters(subject)) {
                if (c.file.equals(file)) box.addView(chapterRow(c, p.pdfPage.get(file), p));
            }
        }
        return box;
    }

    private View chapterRow(final NotesIndex.Chapter c, Integer saved, Progress p) {
        int state = index.state(c, saved);
        LinearLayout col = UI.col(this);
        col.addView(UI.divider(this, 0xFFF1ECE3));
        LinearLayout r = UI.row(this);
        UI.pad(r, 14, 8, 14, 8);
        r.setMinimumHeight(UI.dp(this, 44));
        r.setBackground(UI.press(this, UI.rr(this, UI.CARD, 0), 0));
        int dotBg = state == NotesIndex.DONE ? UI.CORRECT : state == NotesIndex.MID ? UI.INDIGO : UI.LINE_SOFT;
        TextView dot = UI.text(this, String.valueOf(c.no), 12, state == NotesIndex.TODO ? UI.INK2 : UI.CARD, UI.BOLD);
        dot.setGravity(Gravity.CENTER);
        dot.setBackground(UI.rr(this, dotBg, 11));
        r.addView(dot, new LinearLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22)));
        LinearLayout t = UI.col(this);
        t.addView(UI.lines(UI.text(this, c.title, 15, UI.INK, UI.SEMI), 1.15f));
        List<Question> pool = c.pyq ? null : bank.byTopics(c.subject, c.topics);
        String meta;
        if (state == NotesIndex.DONE) {
            int[] at = pool == null || pool.isEmpty() ? new int[]{0, 0} : Stats.attempts(pool, p);
            meta = at[1] > 0 ? "पढ़ लिया · " + Stats.accuracy(at[0], at[1]) + " सही" : "पढ़ लिया";
        } else if (state == NotesIndex.MID) {
            int pct = Math.round(index.fraction(c, saved) * 100);
            meta = (pct > 0 ? pct + "% पढ़ा · " : "") + "पृष्ठ " + saved + " पर";
        } else {
            meta = "बाकी · पृष्ठ " + c.page;
        }
        t.addView(UI.text(this, meta, 12, UI.MUTED, UI.REG));
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = tl.rightMargin = UI.dp(this, 10);
        r.addView(t, tl);
        int count = c.pyq ? pyqCount(c.subject, p) : pool.isEmpty() ? 0 : PracticeSet.available(pool, p).size();
        if (count > 0) {
            TextView mini = UI.text(this, count + " प्रश्न", 13, UI.INDIGO, UI.BOLD);
            mini.setBackground(UI.press(this, UI.rr(this, UI.INDIGO_SOFT, 8), 8));
            UI.pad(mini, 10, 5, 10, 5);
            mini.setContentDescription(c.title + " — " + count + " प्रश्न का अभ्यास");
            mini.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (c.pyq) {
                        Nav.practice(NotesActivity.this, c.subject, null, PracticeSet.Mode.PYQ_ONLY.name(), null, Subjects.label(c.subject) + " · PYQ");
                    } else if (c.topics.size() == 1) {
                        Nav.practice(NotesActivity.this, c.subject, c.topics.get(0), null, null, null);
                    } else {
                        Nav.practiceTopics(NotesActivity.this, c.subject, c.topics.toArray(new String[0]), c.title);
                    }
                }
            });
            r.addView(mini);
        }
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(c.file, c.page);
            }
        });
        col.addView(r);
        return col;
    }

    private int pyqCount(String code, Progress p) {
        int n = 0;
        for (Question q : PracticeSet.available(bank.bySubject(code), p)) if (q.pyq) n++;
        return n;
    }
}
