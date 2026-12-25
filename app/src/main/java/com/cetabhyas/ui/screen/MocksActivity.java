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
    private int selected;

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
        Set<Integer> done = submitted(p);
        LocalDate today = LocalDate.ofEpochDay(p.epochDay(System.currentTimeMillis()));
        List<Integer> papers = bank.mockPapers();
        List<Plan.MockDay> schedule = Plan.schedule(papers, done, today);
        Plan.MockDay next = Plan.nextMock(papers, done, today);
        if (selected == 0 && next != null) selected = next.paper;

        UI.add(body, UI.titleRow(this, "मॉक टेस्ट", done.size() + " / " + papers.size() + " पूरे · 16 जन से पहले सभी"), 0);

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
            final MockSession running = p.mocks.get(selected);
            // A paper that was only opened (nothing bubbled or marked) can still change mode and starts afresh.
            boolean inProgress = running != null && !running.submitted && !running.untouched();
            if (!inProgress) {
                LinearLayout seg = UI.row(this);
                seg.setBackground(UI.rr(this, UI.CHIP_BG, 12));
                UI.pad(seg, 3, 3, 3, 3);
                seg.addView(segment("ऐप में टैप करें", "app"), UI.lpW(1));
                seg.addView(segment("OMR शीट पर", "omr"), UI.lpW(1));
                UI.add(card, seg, 12);
                TextView note = UI.lines(UI.text(this, "omr".equals(p.mockMode) ? NOTE_OMR : NOTE_APP, 13, UI.nt(0xFF3E3A34), UI.REG), 1.3f);
                note.setBackground(UI.rr(this, UI.PAPER, 10));
                UI.pad(note, 10, 8, 10, 8);
                UI.add(card, note, 12);
            } else {
                long left = running.remainingMs(System.currentTimeMillis()) / 60000;
                TextView note = UI.lines(UI.text(this, "यह मॉक अधूरा है (" + ("omr".equals(running.mode) ? "OMR" : "ऐप") + " मोड) · लगभग " + left
                        + " मिनट बचे · " + running.answeredCount() + " उत्तर भरे", 13, UI.nt(0xFF3E3A34), UI.REG), 1.3f);
                note.setBackground(UI.rr(this, UI.PAPER, 10));
                UI.pad(note, 10, 8, 10, 8);
                UI.add(card, note, 12);
            }
            TextView go = UI.button(this, String.format(Locale.US, "मॉक %02d ", selected) + (inProgress ? "जारी रखें" : "शुरू करें"), UI.INDIGO, UI.CARD);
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
        Guide.show(this, "mocks",
                Guide.step(card, "अगला मॉक",
                        "हर मॉक असली परीक्षा जैसा है: 150 प्रश्न, 3 घंटे, ग़लत उत्तर पर उस प्रश्न के अंकों का 1/3 कटता है। यहीं से शुरू करें।"));
    }

    private Plan.MockDay dayFor(int paper, List<Plan.MockDay> schedule) {
        for (Plan.MockDay d : schedule) if (d.paper == paper) return d;
        return schedule.get(0);
    }

    private View segment(String label, final String mode) {
        boolean on = mode.equals(progress().mockMode);
        TextView t = UI.text(this, label, 14, on ? UI.INK : UI.INK2, UI.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(UI.dp(this, 40));
        t.setBackground(on ? UI.rr(this, UI.CARD, 9) : null);
        if (on) t.setElevation(UI.dp(this, 1));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                progress().mockMode = mode;
                render();
            }
        });
        return t;
    }

    /** 40% of 300: the general qualifying mark. */
    private static final double PASS_MARKS = 120;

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
            double marks = Scoring.score(bank.mock(d.paper), s.answers).marks;
            dot = UI.CORRECT; bg = UI.CARD;
            // Red below zero, saffron under the 40% (120) qualifying line, green above it.
            ink = marks < 0 ? UI.WRONG : marks < PASS_MARKS ? UI.SAFFRON_INK : UI.CORRECT;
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
        TextView warn = UI.lines(UI.text(this, "15 (10%) से ज़्यादा प्रश्नों में कोई गोला नहीं = अयोग्य", 13, UI.dk(0xFF7E2612), UI.REG), 1.2f);
        warn.setBackground(UI.rr(this, UI.WRONG_BG, 8));
        UI.pad(warn, 8, 6, 8, 6);
        UI.add(box, warn, 8);
        return box;
    }
}
