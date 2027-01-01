package com.cetabhyas.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.exam.MockSession;
import com.cetabhyas.exam.PastPapers;
import com.cetabhyas.exam.Plan;
import com.cetabhyas.exam.Scoring;
import com.cetabhyas.exam.Stats;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Guide;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.TabBar;
import com.cetabhyas.ui.UI;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Mocks (board 6): the next mock with OMR / app choice, the dated plan to the exam, and the marking rules. */
public class MocksActivity extends BaseActivity {
    static final String NOTE_OMR = "असली परीक्षा जैसा: प्रश्न स्क्रीन पर, उत्तर फ़ोल्डर वाली OMR शीट (प्रिंट) या ऐप की बबल-शीट में भरें। 3 घंटे + E भरने के 10 मिनट। अंत में उत्तर ऐप में डालें, विश्लेषण तुरंत।";
    static final String NOTE_APP = "टैप करके उत्तर, सभी प्रश्नों का पैलेट और टाइमर। रोज़ के अभ्यास के लिए आसान, पर परीक्षा से पहले कम-से-कम 3 मॉक OMR पर दें।";

    private LinearLayout body;
    private static final String PAST_NOTE = "सभी पेपर 2027 के नियमों से जाँचे जाते हैं: विकल्प E और ग़लत उत्तर पर 1/3 कटौती। 2022 की असली परीक्षा में दोनों नहीं थे। इनके अंक मॉक के औसत और तैयारी में नहीं जुड़ते।";
    private static final String GRADUATION_ABOUT = "असली परीक्षा में पूछे गए 150 प्रश्न। जब चाहें दें, इनकी कोई तारीख़ नहीं है।";
    private static final String TWELFTH_ABOUT = "12वीं स्तर की असली परीक्षा के 120 प्रश्न · 240 अंक · 2 घंटे 30 मिनट। कई विषय स्नातक CET वाले ही हैं। उत्तर बोर्ड की प्राथमिक कुंजी से हैं, अंतिम कुंजी में कुछ बदल सकते हैं।";
    private int selected;
    /** Whether the past papers are shown instead of the mocks; kept when she comes back from a paper. */
    private boolean isPastShown;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.MOCKS, true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        selected = 0;
        render();
    }

    private Set<Integer> submitted(Progress p) {
        Set<Integer> s = new HashSet<>();
        for (Map.Entry<Integer, MockSession> e : p.mocks.entrySet()) if (e.getValue().submitted) s.add(e.getKey());
        return s;
    }

    private void render() {
        body.removeAllViews();
        final Progress p = progress();
        Bank bank = BankStore.get(this);
        if (isPastShown) {
            renderPast(bank.pastPapers());
            return;
        }
        Set<Integer> done = submitted(p);
        LocalDate today = LocalDate.ofEpochDay(p.epochDay(System.currentTimeMillis()));
        List<Integer> papers = bank.mockPapers();
        List<Plan.MockDay> schedule = Plan.schedule(papers, done, today);
        Plan.MockDay next = Plan.nextMock(papers, done, today);
        if (selected == 0 && next != null) selected = next.paper;

        UI.add(body, UI.titleRow(this, "मॉक टेस्ट", p.mocksDone() + " / " + papers.size() + " पूरे · 16 जन से पहले सभी"), 0);

        View sections = sections();
        UI.add(body, sections, 12);

        // Next mock card
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 14);
        if (selected == 0) {
            card.addView(UI.text(this, "सभी " + papers.size() + " मॉक पूरे", 19, UI.INK, UI.BOLD));
            card.addView(UI.lines(UI.text(this, "अब ग़लतियाँ दोहराएँ और रिवीजन करें। किसी मॉक की पंक्ति पर टैप करके उसका विश्लेषण देखें।", 13, UI.INK2, UI.REG), 1.2f));
        } else {
            Plan.MockDay day = dayFor(selected, schedule);
            card.addView(UI.text(this, selected == (next == null ? -1 : next.paper) ? "अगला मॉक" : "चुना गया मॉक", 12, UI.MUTED, UI.BOLD));
            card.addView(UI.text(this, String.format(Locale.US, "मॉक %02d · ", selected) + UI.hindiDate(day.date), 19, UI.INK, UI.BOLD));
            card.addView(UI.text(this, "150 प्रश्न · 300 अंक · अपनी परीक्षा-पाली के समय पर दें", 13, UI.INK2, UI.REG));
            addStart(card, String.format(Locale.US, "मॉक %02d", selected), "मॉक");
        }
        UI.add(body, card, 14);

        // Plan
        LinearLayout plan = UI.card(this, 18);
        UI.pad(plan, 0, 6, 0, 6);
        LinearLayout ph = UI.row(this);
        UI.pad(ph, 14, 6, 14, 6);
        TextView a = UI.text(this, "परीक्षा तक का मॉक प्लान", 12, UI.MUTED, UI.BOLD);
        a.setLetterSpacing(.04f);
        ph.addView(a, UI.lpW(1));
        TextView b = UI.text(this, "अंक / 300", 12, UI.MUTED, UI.BOLD);
        b.setLetterSpacing(.04f);
        ph.addView(b);
        plan.addView(ph);
        for (int k = 0; k < schedule.size(); k++) plan.addView(planRow(schedule.get(k), k == schedule.size() - 1, p, bank, done, today));
        UI.add(body, plan, 14);

        UI.add(body, rules(), 14);
        showGuide(card, sections);
    }

    /**
     * Shows the guide of this screen once. It has its own name since the past papers came, so that someone who saw the
     * older "mocks" guide still gets the new step, and only that one.
     *
     * @param card     Card of the next mock
     * @param sections Switch between the mocks and the past papers
     */
    private void showGuide(final View card, final View sections) {
        Guide.Step pastPapers = Guide.step(sections, "पुराने पेपर",
                "असली परीक्षा के पेपर यहाँ हैं: CET स्नातक 2024 और 2022 के 8, और 12वीं स्तर 2026 का 1। जब चाहें दें, इनकी कोई तारीख़ नहीं है।");
        if (progress().guidesSeen.contains("mocks")) {
            Guide.show(this, "mocks-past", pastPapers);
            return;
        }
        Guide.show(this, "mocks-past",
                Guide.step(card, "अगला मॉक",
                        "हर मॉक असली परीक्षा जैसा है: 150 प्रश्न, 3 घंटे, ग़लत उत्तर पर उस प्रश्न के अंकों का 1/3 कटता है। यहीं से शुरू करें।"),
                pastPapers);
    }

    /**
     * Adds what starts the selected paper: the app / OMR choice, or how far an unfinished attempt has come, and the button.
     *
     * @param card Card of the selected paper
     * @param name Paper as named on the button
     * @param kind What the paper is called in a sentence: "मॉक" or "पेपर"
     */
    private void addStart(final LinearLayout card, final String name, final String kind) {
        Progress p = progress();
        MockSession running = p.mocks.get(selected);
        // A paper that was only opened (nothing bubbled or marked) can still change mode and starts afresh.
        boolean inProgress = running != null && !running.submitted && !running.untouched();
        if (!inProgress) {
            LinearLayout seg = UI.row(this);
            seg.setBackground(UI.rr(this, UI.CHIP_BG, 12));
            UI.pad(seg, 3, 3, 3, 3);
            seg.addView(modeSegment("ऐप में टैप करें", "app"), UI.lpW(1));
            seg.addView(modeSegment("OMR शीट पर", "omr"), UI.lpW(1));
            UI.add(card, seg, 12);
            TextView note = UI.lines(UI.text(this, "omr".equals(p.mockMode) ? omrNote() : NOTE_APP, 13, UI.nt(0xFF3E3A34), UI.REG), 1.3f);
            note.setBackground(UI.rr(this, UI.PAPER, 10));
            UI.pad(note, 10, 8, 10, 8);
            UI.add(card, note, 12);
        } else {
            long left = running.remainingMs(System.currentTimeMillis()) / 60000;
            TextView note = UI.lines(UI.text(this, "यह " + kind + " अधूरा है (" + ("omr".equals(running.mode) ? "OMR" : "ऐप") + " मोड) · लगभग " + left
                    + " मिनट बचे · " + running.answeredCount() + " उत्तर भरे", 13, UI.nt(0xFF3E3A34), UI.REG), 1.3f);
            note.setBackground(UI.rr(this, UI.PAPER, 10));
            UI.pad(note, 10, 8, 10, 8);
            UI.add(card, note, 12);
        }
        TextView go = UI.button(this, name + " " + (inProgress ? "जारी रखें" : "शुरू करें"), UI.INDIGO, UI.CARD);
        go.getLayoutParams().height = UI.dp(this, 50);
        UI.withArrow(go);
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                MockSession open = progress().mocks.get(selected);
                if (open != null && !open.submitted && open.untouched()) progress().mocks.remove(selected);
                Intent i = Nav.intent(MocksActivity.this, "MockLiveActivity");
                i.putExtra("paper", selected);
                Nav.open(MocksActivity.this, i);
            }
        });
        UI.add(card, go, 12);
    }

    /**
     * Returns the switch between the 20 mocks and the papers of earlier years.
     */
    private View sections() {
        LinearLayout sections = UI.row(this);
        sections.setBackground(UI.rr(this, UI.CHIP_BG, 12));
        UI.pad(sections, 3, 3, 3, 3);
        sections.addView(section("मॉक", false), UI.lpW(1));
        sections.addView(section("पुराने पेपर", true), UI.lpW(1));
        return sections;
    }

    private View section(final String label, final boolean isPast) {
        return segment(label, isPast == isPastShown, new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                isPastShown = isPast;
                selected = 0;
                render();
            }
        });
    }

    /**
     * Shows the papers of earlier years. They have no date: any of them can be chosen and taken at any time.
     */
    private void renderPast(final List<Integer> papers) {
        Progress p = progress();
        int done = p.submitted(true).size();
        if (selected == 0) {
            selected = nextPast(papers, p);
        }
        UI.add(body, UI.titleRow(this, "पुराने पेपर", done + " / " + papers.size() + " पूरे"), 0);
        UI.add(body, sections(), 12);
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 14);
        if (selected == 0) {
            card.addView(UI.text(this, "सभी " + papers.size() + " पुराने पेपर पूरे", 19, UI.INK, UI.BOLD));
            card.addView(UI.lines(UI.text(this, "किसी पेपर पर टैप करके उसका विश्लेषण देखें।", 13, UI.INK2, UI.REG), 1.2f));
        } else {
            card.addView(UI.text(this, "चुना गया पेपर · " + PastPapers.examName(selected), 12, UI.MUTED, UI.BOLD));
            card.addView(UI.text(this, PastPapers.title(selected), 19, UI.INK, UI.BOLD));
            card.addView(UI.lines(UI.text(this, PastPapers.isTwelfth(selected) ? TWELFTH_ABOUT : GRADUATION_ABOUT, 13, UI.INK2, UI.REG), 1.2f));
            addStart(card, "पेपर", "पेपर");
        }
        UI.add(body, card, 14);
        String exam = "";
        LinearLayout list = null;
        for (int paper : papers) {
            if (!PastPapers.examName(paper).equals(exam)) {
                exam = PastPapers.examName(paper);
                list = UI.card(this, 18);
                UI.pad(list, 0, 6, 0, 6);
                TextView heading = UI.text(this, exam + (PastPapers.examYear(paper) == 2022 ? " (जन 2023 में हुई)" : ""), 12, UI.MUTED, UI.BOLD);
                UI.pad(heading, 14, 6, 14, 6);
                list.addView(heading);
                UI.add(body, list, 14);
            }
            list.addView(pastRow(paper, p));
        }
        UI.add(body, UI.lines(UI.text(this, PAST_NOTE, 13, UI.INK2, UI.REG), 1.3f), 14);
        UI.add(body, rules(), 14);
    }

    /**
     * Returns the paper to offer first: one already begun, else the first one not taken, or 0 when all are done.
     */
    private static int nextPast(final List<Integer> papers, final Progress p) {
        int next = 0;
        for (int paper : papers) {
            MockSession session = p.mocks.get(paper);
            if (session != null && !session.submitted && !session.untouched()) {
                return paper;
            }
            if (next == 0 && (session == null || !session.submitted)) {
                next = paper;
            }
        }
        return next;
    }

    private View pastRow(final int paper, final Progress p) {
        final MockSession session = p.mocks.get(paper);
        final boolean isDone = session != null && session.submitted;
        boolean isBegun = session != null && !session.untouched();
        LinearLayout row = UI.row(this);
        UI.pad(row, 14, 7, 14, 7);
        row.setMinimumHeight(UI.dp(this, 46));
        row.setBackgroundColor(paper == selected ? UI.INDIGO_BG : UI.CARD);
        View dot = new View(this);
        dot.setBackground(isDone ? UI.rr(this, UI.CORRECT, 5) : paper == selected ? UI.rr(this, UI.INDIGO, 5)
                : UI.outline(this, UI.CARD, 5, UI.nt(0xFFB9B1A3), 1.5f));
        row.addView(dot, new LinearLayout.LayoutParams(UI.dp(this, 10), UI.dp(this, 10)));
        LinearLayout.LayoutParams nameLayout = UI.lpW(1);
        nameLayout.leftMargin = UI.dp(this, 10);
        row.addView(UI.text(this, PastPapers.title(paper), 15, UI.INK, paper == selected ? UI.BOLD : UI.SEMI), nameLayout);
        if (isDone) {
            Scoring.Result result = Scoring.score(BankStore.get(this).mock(paper), session.answers);
            row.addView(UI.text(this, Stats.marks(result.marks), 14, marksColor(result.marks, result.maxMarks), UI.BOLD));
            row.addView(UI.text(this, " /" + Math.round(result.maxMarks), 12, UI.MUTED, UI.REG));
        } else {
            row.addView(UI.text(this, isBegun ? "अधूरा" : "—", 14, UI.MUTED, UI.BOLD));
        }
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                if (isDone) {
                    Intent intent = Nav.intent(MocksActivity.this, "MockAnalysisActivity");
                    intent.putExtra("paper", paper);
                    Nav.open(MocksActivity.this, intent);
                } else {
                    selected = paper;
                    render();
                    scroll.smoothScrollTo(0, 0);
                }
            }
        });
        row.setForeground(UI.press(this, UI.rr(this, 0, 0), 0));
        LinearLayout column = UI.col(this);
        column.addView(UI.divider(this, UI.nt(0xFFF1ECE3)));
        column.addView(row);
        return column;
    }

    /**
     * Returns red below zero, saffron under the 40% qualifying line (120 of 300) and green above it.
     */
    private static int marksColor(final double marks, final double maxMarks) {
        return marks < 0 ? UI.WRONG : marks < PASS_SHARE * maxMarks ? UI.SAFFRON_INK : UI.CORRECT;
    }

    private Plan.MockDay dayFor(int paper, List<Plan.MockDay> schedule) {
        for (Plan.MockDay d : schedule) if (d.paper == paper) return d;
        return schedule.get(0);
    }

    /**
     * Returns the note on the OMR mode with the time of the selected paper.
     */
    private String omrNote() {
        return PastPapers.isTwelfth(selected) ? NOTE_OMR.replace("3 घंटे", "2 घंटे 30 मिनट") : NOTE_OMR;
    }

    private View modeSegment(final String label, final String mode) {
        return segment(label, mode.equals(progress().mockMode), new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                progress().mockMode = mode;
                render();
            }
        });
    }

    private TextView segment(final String label, final boolean isOn, final View.OnClickListener onClick) {
        TextView t = UI.text(this, label, 14, isOn ? UI.INK : UI.INK2, UI.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(UI.dp(this, 40));
        t.setBackground(isOn ? UI.rr(this, UI.CARD, 9) : null);
        if (isOn) {
            t.setElevation(UI.dp(this, 1));
        }
        t.setOnClickListener(onClick);
        return t;
    }

    /** Share of the full marks that is the general qualifying mark. */
    private static final double PASS_SHARE = 0.4;

    private View planRow(final Plan.MockDay d, boolean isExam, Progress p, Bank bank, Set<Integer> done, LocalDate today) {
        int dot, bg, ink, ring = 0;
        boolean bold = false;
        String right;
        boolean scored = false;
        final MockSession s = d.paper > 0 ? p.mocks.get(d.paper) : null;
        if (isExam) {
            dot = UI.INK; bg = UI.br(0xFFE9E9FB); ink = UI.dark ? UI.INDIGO : UI.NAVY; bold = true; right = "";
        } else if (d.paper == 0) {
            dot = UI.SAFFRON; bg = UI.dk(0xFFFFF8EE); ink = UI.dk(0xFF8A4A06); right = "";
        } else if (done.contains(d.paper)) {
            Scoring.Result result = Scoring.score(bank.mock(d.paper), s.answers);
            double marks = result.marks;
            dot = UI.CORRECT; bg = UI.CARD;
            ink = marksColor(marks, result.maxMarks);
            right = Stats.marks(marks);
            scored = true;
        } else if (d.paper == selected) {
            dot = UI.INDIGO; bg = UI.INDIGO_BG; ink = UI.INDIGO; bold = true;
            right = s != null && !s.untouched() ? "जारी" : "अगला";
        } else {
            dot = UI.CARD; bg = UI.CARD; ink = UI.MUTED; ring = UI.nt(0xFFB9B1A3);
            right = s != null && !s.untouched() ? "अधूरा" : "—";
        }
        LinearLayout col = UI.col(this);
        col.addView(UI.divider(this, UI.nt(0xFFF1ECE3)));
        LinearLayout r = UI.row(this);
        UI.pad(r, 14, 7, 14, 7);
        r.setMinimumHeight(UI.dp(this, 42));
        r.setBackgroundColor(bg);
        View dv = new View(this);
        dv.setBackground(ring != 0 ? UI.outline(this, dot, 5, ring, 1.5f) : UI.rr(this, dot, 5));
        r.addView(dv, new LinearLayout.LayoutParams(UI.dp(this, 10), UI.dp(this, 10)));
        TextView date = UI.text(this, d.dateLabel, 13, isExam ? (UI.dark ? UI.INDIGO : UI.NAVY) : UI.INK2, UI.REG);
        date.setSingleLine(true);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(UI.sp(this, 74), ViewGroup.LayoutParams.WRAP_CONTENT);
        dl.leftMargin = UI.dp(this, 10);
        r.addView(date, dl);
        TextView name = UI.lines(UI.text(this, d.label, 15, isExam ? (UI.dark ? UI.INDIGO : UI.NAVY) : UI.INK, bold ? UI.BOLD : UI.SEMI), 1.1f);
        LinearLayout.LayoutParams nl = UI.lpW(1);
        nl.leftMargin = UI.dp(this, 10);
        r.addView(name, nl);
        if (!right.isEmpty()) r.addView(UI.text(this, right, 14, ink, UI.BOLD));
        if (scored) r.addView(UI.text(this, " /300", 12, UI.MUTED, UI.REG));
        if (d.paper > 0) {
            r.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (s != null && s.submitted) {
                        Intent i = Nav.intent(MocksActivity.this, "MockAnalysisActivity");
                        i.putExtra("paper", d.paper);
                        Nav.open(MocksActivity.this, i);
                    } else {
                        selected = d.paper;
                        render();
                        if (scroll != null) scroll.smoothScrollTo(0, 0);
                    }
                }
            });
            r.setForeground(UI.press(this, UI.rr(this, 0, 0), 0));
        }
        col.addView(r);
        return col;
    }

    private View rules() {
        LinearLayout box = UI.card(this, 16);
        UI.pad(box, 14, 12, 14, 12);
        box.addView(UI.text(this, "अंकन नियम (RSSB)", 15, UI.INK, UI.BOLD));
        String[][] cells = {{"+2", " सही उत्तर", "17603C"}, {"−⅔", " ग़लत उत्तर", "9A2F17"}, {"0", " E (अनुत्तरित) भरा", "1C1B19"}, {"−⅔", " कोई गोला नहीं", "9A2F17"}};
        for (int k = 0; k < 4; k += 2) {
            LinearLayout r = UI.row(this);
            for (int j = k; j < k + 2; j++) {
                android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder(cells[j][0]);
                s.setSpan(new android.text.style.ForegroundColorSpan(UI.dk(0xFF000000 | Integer.parseInt(cells[j][2], 16))), 0, s.length(), 0);
                s.setSpan(com.cetabhyas.ui.UI.boldSpan(), 0, s.length(), 0);
                s.append(cells[j][1]);
                r.addView(UI.text(this, s, 13, UI.INK, UI.REG), UI.lpW(1));
            }
            UI.add(box, r, 8);
        }
        TextView warn = UI.lines(UI.text(this, (isPastShown ? "10% (150 में 15, 120 में 12)" : "15 (10%)") + " से ज़्यादा प्रश्नों में कोई गोला नहीं = अयोग्य", 13, UI.dk(0xFF7E2612), UI.REG), 1.2f);
        warn.setBackground(UI.rr(this, UI.WRONG_BG, 8));
        UI.pad(warn, 8, 6, 8, 6);
        UI.add(box, warn, 8);
        return box;
    }
}
