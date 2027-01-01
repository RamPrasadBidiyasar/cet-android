package com.cetabhyas.ui.screen;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.MockInsights;
import com.cetabhyas.exam.MockSession;
import com.cetabhyas.exam.PastPapers;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.exam.Scoring;
import com.cetabhyas.exam.Stats;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.Anim;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Guide;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.QuestionView;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.BarView;
import com.cetabhyas.ui.widget.LineChartView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** A submitted mock's result (board 8): score, trend, three lessons, subject table, format accuracy, next steps. */
public class MockAnalysisActivity extends BaseActivity {
    private static final int ROW_WEAK_BG = 0xFFFDF1EC, SLOW = 0xFF9A4A06;
    private LinearLayout body;
    private List<Question> qs;
    private MockSession s;
    private LinearLayout solutions;
    /** Opens practice of the questions left in this mock. */
    private TextView leftButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int paper = getIntent().getIntExtra("paper", 1);
        Bank bank = BankStore.get(this);
        qs = bank.mock(paper);
        s = progress().mocks.get(paper);
        body = UI.col(this);
        UI.pad(body, 18, 16, 18, 24);
        setScreen(body, -1, true);
        if (s == null || !s.submitted) {
            finish();
            return;
        }
        render(bank, paper);
    }

    private void render(Bank bank, int paper) {
        Progress p = progress();
        Scoring.Result r = Scoring.score(qs, s.answers);

        // Header
        LinearLayout head = UI.row(this);
        head.addView(UI.backLink(this, ""));
        LinearLayout ht = UI.col(this);
        ht.addView(UI.text(this, PastPapers.title(paper) + " · परिणाम", 20, UI.INK, UI.BOLD));
        LocalDate day = Instant.ofEpochMilli(s.submittedAt).atZone(p.zone).toLocalDate();
        ht.addView(UI.text(this, UI.hindiDate(day) + " · " + duration(s.elapsed(s.submittedAt)), 12, UI.MUTED, UI.REG));
        LinearLayout.LayoutParams htl = UI.lpW(1);
        htl.leftMargin = UI.dp(this, 4);
        head.addView(ht, htl);
        UI.add(body, head, 0);

        List<View> cards = new ArrayList<>();
        cards.add(scoreCard(r, p, paper));
        cards.add(trendCard(p, bank));
        cards.add(lessons(r));
        cards.add(subjectTable(r));
        cards.add(formatCard());
        for (View v : cards) UI.add(body, v, 14);
        Guide.show(this, "analysis",
                Guide.step(cards.get(3), "विषय-वार",
                        "किस विषय में अंक कटे, यहाँ दिखता है। किसी विषय पर टैप करके उसी का अभ्यास खोलें; इस " + kind() + " के ग़लत उत्तर रिवीजन में जुड़ चुके हैं।"));
        Anim.stagger(80, cards.toArray(new View[0]));

        // Actions
        final ArrayList<String> wrongIds = new ArrayList<>();
        for (int i = 0; i < qs.size(); i++) {
            int a = s.answers[i];
            if (a >= 0 && a <= 3 && a != qs.get(i).answerIndex && !qs.get(i).isCancelled()) wrongIds.add(qs.get(i).id);
        }
        if (!wrongIds.isEmpty()) {
            TextView redo = UI.button(this, wrongIds.size() + " ग़लत प्रश्न दोबारा हल करें", UI.INDIGO, UI.CARD);
            redo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Nav.practice(MockAnalysisActivity.this, null, null, null, wrongIds.toArray(new String[0]),
                            kind() + " की ग़लतियाँ");
                }
            });
            UI.add(body, redo, 14);
        }
        leftButton = UI.button(this, "", UI.INDIGO_SOFT, UI.INDIGO);
        leftButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                List<String> ids = MockInsights.leftToPractise(qs, s, progress());
                Nav.practice(MockAnalysisActivity.this, null, null, PracticeSet.Mode.GIVEN.name(), ids.toArray(new String[0]),
                        kind() + " में छोड़े प्रश्न");
            }
        });
        UI.add(body, leftButton, 10);
        showLeft();
        final TextView all = UI.outlineButton(this, "सभी " + qs.size() + " के हल देखें", UI.INK);
        all.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (solutions == null) {
                    solutions = solutions();
                    UI.add(body, solutions, 14);
                    all.setText("हल छिपाएँ");
                    scroll.post(new Runnable() {
                        @Override
                        public void run() {
                            scroll.smoothScrollTo(0, solutions.getTop() - UI.dp(MockAnalysisActivity.this, 12));
                        }
                    });
                } else {
                    body.removeView(solutions);
                    solutions = null;
                    all.setText("सभी " + qs.size() + " के हल देखें");
                }
            }
        });
        UI.add(body, all, 10);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (leftButton != null) {
            showLeft();
        }
    }

    /**
     * Updates the button for the questions left in this mock, whose number falls as they are practised, and hides it when
     * none is left.
     */
    private void showLeft() {
        int left = MockInsights.leftToPractise(qs, s, progress()).size();
        leftButton.setText("छोड़े हुए " + left + " प्रश्न हल करें");
        leftButton.setVisibility(left == 0 ? View.GONE : View.VISIBLE);
    }

    static String duration(long ms) {
        long min = ms / 60000;
        long h = min / 60, m = min % 60;
        if (h == 0) return m + " मिनट";
        return h + " घंटे " + m + " मिनट";
    }

    private LinearLayout card() {
        LinearLayout c = UI.card(this, 18);
        UI.pad(c, 16, 14, 16, 14);
        return c;
    }

    private View scoreCard(Scoring.Result r, Progress p, int paper) {
        LinearLayout c = UI.col(this);
        c.setBackground(UI.rr(this, UI.NAVY, 18));
        UI.pad(c, 16, 14, 16, 14);
        LinearLayout top = UI.row(this);
        top.setGravity(Gravity.BOTTOM);
        LinearLayout left = UI.col(this);
        left.addView(UI.text(this, "कुल अंक (नेगेटिव काटकर)", 13, UI.NAVY_SOFT, UI.REG));
        SpannableStringBuilder big = new SpannableStringBuilder(Stats.marks(r.marks));
        int end = big.length();
        big.append(" / ").append(String.valueOf(Math.round(r.maxMarks)));
        big.setSpan(new android.text.style.AbsoluteSizeSpan(18, true), end, big.length(), 0);
        big.setSpan(new android.text.style.ForegroundColorSpan(UI.NAVY_SOFT), end, big.length(), 0);
        TextView score = UI.text(this, big, 44, UI.ON_NAVY, UI.BOLD);
        score.setIncludeFontPadding(false);
        left.addView(score);
        top.addView(left, UI.lpW(1));
        String delta = MockInsights.delta(r.marks, previousMarks(p, paper));
        if (delta != null) {
            boolean up = delta.startsWith("▲");
            top.addView(UI.pill(this, delta, 13, up ? 0xFF2F8A5C : 0xFFB83A1E, UI.ON_NAVY));
        }
        c.addView(top);
        BarView bar = new BarView(this, UI.NAVY_TRACK, UI.ON_NAVY);
        bar.set(Math.max(0, (float) (r.marks / r.maxMarks)), UI.ON_NAVY);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, UI.dp(this, 8));
        bl.topMargin = UI.dp(this, 10);
        c.addView(bar, bl);
        bar.grow(0, 200, 1000);
        LinearLayout stats = UI.row(this);
        stats.addView(stat(String.valueOf(r.right), "सही", UI.ON_NAVY), UI.lpW(1));
        stats.addView(stat(String.valueOf(r.wrong), "ग़लत", 0xFFFFB59E), UI.lpW(1));
        stats.addView(stat(String.valueOf(r.leftE), "E चुना", UI.ON_NAVY), UI.lpW(1));
        stats.addView(stat(Stats.accuracy(r.right, r.right + r.wrong), "सटीकता", UI.ON_NAVY), UI.lpW(1));
        UI.add(c, stats, 10);
        if (r.unbubbled > 0) {
            TextView u = UI.lines(UI.text(this, r.disqualified
                    ? r.unbubbled + " प्रश्नों में कोई गोला नहीं — असली परीक्षा में यह अयोग्यता होती। हर प्रश्न में कम-से-कम E भरें।"
                    : r.unbubbled + " प्रश्नों में कोई गोला नहीं — हर एक पर ⅔ अंक कटे। अगली बार E भरें।", 13, UI.ON_NAVY, UI.REG), 1.3f);
            u.setBackground(UI.rr(this, r.disqualified ? 0xFFB83A1E : UI.NAVY_TRACK, 10));
            UI.pad(u, 10, 8, 10, 8);
            UI.add(c, u, 10);
        }
        if (r.cancelled > 0) {
            UI.add(c, UI.lines(UI.text(this, r.cancelled + " प्रश्न बोर्ड ने रद्द किए थे। उनके अंक न जुड़े, न कटे।", 13, UI.NAVY_SOFT, UI.REG), 1.3f), 10);
        }
        return c;
    }

    /**
     * Returns what this paper is called in a sentence.
     */
    private String kind() {
        return PastPapers.isPast(s.paper) ? "पेपर" : "मॉक";
    }

    private View stat(String value, String label, int color) {
        LinearLayout t = UI.col(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.addView(UI.text(this, value, 20, color, UI.BOLD));
        t.addView(UI.text(this, label, 12, UI.NAVY_SOFT, UI.REG));
        return t;
    }

    /**
     * Returns the finished papers whose marks can be compared with this one: mocks with mocks, and past papers of the
     * same level, because a 12th level paper has 240 marks instead of 300.
     */
    private List<MockSession> comparable(final Progress p) {
        List<MockSession> sameLevel = new ArrayList<>();
        for (MockSession session : p.submitted(PastPapers.isPast(s.paper))) {
            if (PastPapers.isTwelfth(session.paper) == PastPapers.isTwelfth(s.paper)) {
                sameLevel.add(session);
            }
        }
        return sameLevel;
    }

    /** Marks of the latest mock submitted before this one, or NaN. */
    private double previousMarks(Progress p, int paper) {
        MockSession best = null;
        for (MockSession m : comparable(p)) {
            if (m.paper == paper || m.submittedAt > s.submittedAt) continue;
            if (best == null || m.submittedAt > best.submittedAt) best = m;
        }
        if (best == null) return Double.NaN;
        return Scoring.score(BankStore.get(this).mock(best.paper), best.answers).marks;
    }

    private View trendCard(Progress p, Bank bank) {
        LinearLayout c = card();
        List<MockSession> done = comparable(p);
        LinearLayout h = UI.row(this);
        h.addView(UI.text(this, kind() + "-दर-" + kind() + " प्रगति", 15, UI.INK, UI.BOLD), UI.lpW(1));
        h.addView(UI.text(this, done.size() + " " + kind(), 13, UI.MUTED, UI.SEMI));
        c.addView(h);
        float[] v = new float[done.size()];
        String[] labels = new String[done.size()], values = new String[done.size()];
        for (int i = 0; i < done.size(); i++) {
            MockSession m = done.get(i);
            double marks = Scoring.score(bank.mock(m.paper), m.answers).marks;
            v[i] = (float) marks;
            labels[i] = com.cetabhyas.exam.Plan.mockShort(m.paper);
            values[i] = i == done.size() - 1 ? String.format(Locale.US, "%.1f", marks) : String.format(Locale.US, "%.0f", marks);
        }
        LineChartView chart = new LineChartView(this);
        chart.setData(v, labels, values);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, UI.dp(this, 96));
        cl.topMargin = UI.dp(this, 6);
        c.addView(chart, cl);
        if (done.size() == 1) {
            TextView one = UI.text(this, "अगले " + kind() + " के बाद यहाँ प्रगति की रेखा दिखेगी।", 12, UI.MUTED, UI.REG);
            c.addView(one);
        }
        return c;
    }

    private View lessons(Scoring.Result r) {
        LinearLayout c = card();
        c.addView(UI.text(this, "इस " + kind() + " से 3 सीख", 15, UI.INK, UI.BOLD));
        // 1. Negative marks
        double neg = MockInsights.negative(r);
        int[] quick = MockInsights.quickGuesses(qs, s, 30);
        String l1b = "नेगेटिव से " + Stats.marks(neg) + " अंक कटे।";
        String l1 = (quick[0] > 0
                ? " 30 सेकंड से कम में दिए " + quick[0] + " उत्तरों में से " + (quick[0] - quick[1]) + " सही थे।"
                : " ग़लत उत्तर " + r.wrong + ", बिना गोला " + r.unbubbled + "।")
                + " एक भी विकल्प हटा सकें तो उत्तर दें; E तभी भरें जब कुछ भी पता न हो।";
        UI.add(c, lesson(1, UI.WRONG_BG, UI.dk(0xFFB83A1E), l1b, l1), 10);
        // 2. Time
        String slow = MockInsights.slowestSubject(qs, s);
        if (slow != null) {
            int n = 0, secs = 0, total = 0;
            for (int i = 0; i < qs.size(); i++) {
                total += s.secs[i];
                if (qs.get(i).subjectCode.equals(slow)) {
                    n++;
                    secs += s.secs[i];
                }
            }
            float per = secs / 60f / n, avg = total / 60f / qs.size();
            int min = Math.round(secs / 60f);
            String l2b = Subjects.label(slow) + " में " + min + " मिनट";
            String l2 = String.format(Locale.US, " (%d प्रश्न, %.1f मिनट/प्रश्न)", n, per)
                    + (per >= avg * 1.5f
                    ? String.format(Locale.US, " — औसत (%.1f) से %.1f गुना। अगले मॉक में %d मिनट की सीमा रखें।", avg, per / avg, Math.max(1, Math.round(n * avg * 1.3f)))
                    : " — सबसे ज़्यादा समय यहीं लगा, पर औसत के आसपास।");
            UI.add(c, lesson(2, UI.SAFFRON_BG, UI.dk(SLOW), l2b, l2), 10);
        }
        // 3. Weakest subjects
        List<String> weak = MockInsights.weakestSubjects(r, 2);
        if (!weak.isEmpty()) {
            String names = Subjects.label(weak.get(0)) + (weak.size() > 1 ? " और " + Subjects.label(weak.get(1)) : "");
            String l3 = weak.size() > 1 ? " सबसे कमज़ोर — विषय-वार अभ्यास में इन्हीं से शुरू करें। ग़लत प्रश्न रिवीजन में जुड़ गए हैं।"
                    : " सबसे कमज़ोर — विषय-वार अभ्यास में इसी से शुरू करें।";
            View v = lesson(3, UI.INDIGO_SOFT, UI.INDIGO, names, l3);
            final String code = weak.get(0);
            v.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    android.content.Intent i = Nav.intent(MockAnalysisActivity.this, "TopicActivity");
                    i.putExtra("subject", code);
                    Nav.open(MockAnalysisActivity.this, i);
                }
            });
            UI.add(c, v, 10);
        }
        return c;
    }

    private View lesson(int n, int bg, int ink, String bold, String rest) {
        LinearLayout r = UI.row(this);
        r.setGravity(Gravity.TOP);
        TextView num = UI.text(this, String.valueOf(n), 13, ink, UI.BOLD);
        num.setGravity(Gravity.CENTER);
        num.setBackground(UI.rr(this, bg, 12));
        r.addView(num, new LinearLayout.LayoutParams(UI.dp(this, 24), UI.dp(this, 24)));
        SpannableStringBuilder t = new SpannableStringBuilder(bold);
        t.setSpan(com.cetabhyas.ui.UI.boldSpan(), 0, t.length(), 0);
        t.append(rest);
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = UI.dp(this, 10);
        r.addView(UI.lines(UI.text(this, t, 14, UI.INK, UI.REG), 1.3f), tl);
        return r;
    }

    private View subjectTable(Scoring.Result r) {
        LinearLayout c = UI.card(this, 18);
        UI.pad(c, 10, 12, 10, 6);
        LinearLayout titleRow = UI.row(this);
        UI.pad(titleRow, 6, 0, 6, 8);
        titleRow.addView(UI.text(this, "विषय-वार", 15, UI.INK, UI.BOLD), UI.lpW(1));
        titleRow.addView(UI.text(this, "टैप कर अभ्यास खोलें", 12, UI.MUTED, UI.REG));
        c.addView(titleRow);
        c.addView(tableRow("विषय", "सही/ग़लत/E", "अंक", "समय", UI.MUTED, UI.MUTED, UI.MUTED, UI.PAPER, true, false));
        Map<String, Integer> minutes = MockInsights.minutesBySubject(qs, s);
        List<String> weak = MockInsights.weakestSubjects(r, 2);
        String slow = MockInsights.slowestSubject(qs, s);
        int tr = 0, tw = 0, te = 0, tm = 0;
        for (Map.Entry<String, int[]> e : r.perSubject.entrySet()) {
            final String subjCode = e.getKey();
            int[] v = e.getValue();
            boolean isWeak = weak.contains(subjCode);
            Integer m = minutes.get(subjCode);
            int min = m == null ? 0 : m;
            c.addView(UI.divider(this, UI.nt(0xFFF1ECE3)));
            View row = tableRow(Subjects.fullName(subjCode), v[0] + "/" + v[1] + "/" + (v[2] + v[3]),
                    Stats.marks(Scoring.subjectMarks(v)), min + "m",
                    isWeak ? UI.WRONG_INK : UI.INK, isWeak ? UI.WRONG_INK : UI.INK, subjCode.equals(slow) ? UI.dk(SLOW) : UI.INK,
                    isWeak ? UI.dk(ROW_WEAK_BG) : 0, false, subjCode.equals(slow));
            row.setBackground(UI.press(this, row.getBackground() != null ? row.getBackground() : UI.rr(this, 0, 0), 8));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Nav.subject(MockAnalysisActivity.this, subjCode);
                }
            });
            c.addView(row);
            tr += v[0];
            tw += v[1];
            te += v[2] + v[3];
            tm += min;
        }
        View rule = new View(this);
        rule.setBackgroundColor(UI.INK);
        c.addView(rule, new LinearLayout.LayoutParams(-1, UI.dp(this, 1.5f)));
        c.addView(tableRow("कुल", tr + "/" + tw + "/" + te, Stats.marks(r.marks), tm + "m", UI.INK, UI.INK, UI.INK, 0, true, true));
        return c;
    }

    private View tableRow(String name, String counts, String marks, String time, int nameInk, int marksInk, int timeInk,
                          int bg, boolean bold, boolean timeBold) {
        LinearLayout r = UI.row(this);
        UI.pad(r, 6, 7, 6, 7);
        if (bg != 0) r.setBackgroundColor(bg);
        boolean head = bg == UI.PAPER;
        float sp = head ? 12 : 13;
        TextView n = UI.text(this, name, sp, nameInk, head || bold ? UI.BOLD : UI.SEMI);
        // Numbers keep one line in columns sized to the text (they grow with the phone's text size); the name wraps.
        r.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(cell(counts, sp, head ? UI.MUTED : UI.INK, head || bold ? UI.BOLD : UI.REG), new LinearLayout.LayoutParams(UI.sp(this, 74), -2));
        r.addView(cell(marks, sp, marksInk, UI.BOLD), new LinearLayout.LayoutParams(UI.sp(this, 62), -2));
        r.addView(cell(time, sp, timeInk, head || timeBold || bold ? UI.BOLD : UI.REG), new LinearLayout.LayoutParams(UI.sp(this, 40), -2));
        return r;
    }

    private TextView cell(String s, float sp, int ink, Typeface tf) {
        TextView t = UI.text(this, s, sp, ink, tf);
        t.setGravity(Gravity.END);
        t.setSingleLine(true);
        t.setPadding(UI.dp(this, 4), 0, 0, 0);
        t.setFontFeatureSettings("tnum");
        return t;
    }

    private View formatCard() {
        LinearLayout c = card();
        c.addView(UI.text(this, "प्रश्न-प्रारूप के अनुसार सटीकता", 15, UI.INK, UI.BOLD));
        Map<Format, int[]> f = MockInsights.byFormat(qs, s.answers);
        Format worst = null;
        float worstAcc = 2;
        long delay = 200;
        for (Map.Entry<Format, int[]> e : f.entrySet()) {
            float acc = e.getValue()[0] / (float) e.getValue()[1];
            if (e.getValue()[1] >= 3 && acc < worstAcc) {
                worstAcc = acc;
                worst = e.getKey();
            }
            int color = acc < .6f ? UI.dk(0xFFD0612F) : UI.INDIGO;
            LinearLayout r = UI.row(this);
            r.addView(UI.text(this, QuestionView.formatLabel(e.getKey()), 13, UI.INK, UI.SEMI), new LinearLayout.LayoutParams(UI.sp(this, 104), -2));
            BarView b = new BarView(this, UI.LINE_SOFT, color);
            b.set(acc, color);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, UI.dp(this, 8), 1);
            bl.leftMargin = bl.rightMargin = UI.dp(this, 10);
            r.addView(b, bl);
            TextView pct = UI.text(this, Math.round(acc * 100) + "%", 13, UI.INK, UI.BOLD);
            pct.setGravity(Gravity.END);
            r.addView(pct, new LinearLayout.LayoutParams(UI.sp(this, 40), -2));
            UI.add(c, r, 9);
            b.grow(0, delay, 1000);
            delay += 60;
        }
        if (f.isEmpty()) UI.add(c, UI.text(this, "इस " + kind() + " में कोई A–D उत्तर नहीं भरा गया।", 13, UI.MUTED, UI.REG), 9);
        if (worst != null && worstAcc < .7f) {
            String label = QuestionView.formatLabel(worst);
            TextView n = UI.lines(UI.text(this, label + " सबसे कमज़ोर: विषय की “नए प्रारूप” मोड में इन्हीं का अभ्यास करें।", 13, UI.INK2, UI.REG), 1.3f);
            UI.add(c, n, 9);
        }
        return c;
    }

    /** Solutions list with a filter bar (ग़लत / छूटे / सभी) so learners can focus on mistakes first. */
    private LinearLayout solutions() {
        final LinearLayout wrap = UI.col(this);
        final LinearLayout list = UI.col(this);
        int wrongCount = 0, skipCount = 0;
        for (int i = 0; i < qs.size(); i++) {
            int a = s.answers[i];
            if (qs.get(i).isCancelled()) continue;
            if (a < 0 || a > 3) skipCount++;
            else if (a != qs.get(i).answerIndex) wrongCount++;
        }
        final int[] filter = {wrongCount > 0 ? 0 : 2}; // 0=wrong, 1=skipped/E, 2=all
        final LinearLayout tabs = UI.row(this);
        final String[] names = {"ग़लत (" + wrongCount + ")", "छूटे (" + skipCount + ")", "सभी (" + qs.size() + ")"};
        final TextView[] pills = new TextView[3];
        final Runnable paint = new Runnable() {
            @Override
            public void run() {
                for (int k = 0; k < 3; k++) {
                    boolean on = k == filter[0];
                    pills[k].setBackground(UI.press(MockAnalysisActivity.this,
                            UI.outline(MockAnalysisActivity.this, on ? UI.INDIGO : UI.CARD, 20, on ? UI.INDIGO : UI.LINE, 1), 20));
                    pills[k].setTextColor(on ? UI.CARD : UI.INK2);
                }
                list.removeAllViews();
                String letters = "ABCD";
                int shown = 0;
                for (int i = 0; i < qs.size(); i++) {
                    Question q = qs.get(i);
                    int a = s.answers[i];
                    boolean isSkip = a < 0 || a > 3;
                    boolean isWrong = !isSkip && a != q.answerIndex;
                    if (filter[0] == 0 && (!isWrong || q.isCancelled())) continue;
                    if (filter[0] == 1 && (!isSkip || q.isCancelled())) continue;
                    LinearLayout c = card();
                    LinearLayout top = UI.row(MockAnalysisActivity.this);
                    top.addView(UI.text(MockAnalysisActivity.this, "प्रश्न " + (i + 1) + " · " + Subjects.label(q.subjectCode), 12, UI.MUTED, UI.BOLD), UI.lpW(1));
                    String mine;
                    int bg, fg;
                    if (q.isCancelled()) {
                        mine = "बोर्ड ने रद्द किया";
                        bg = UI.nt(0xFFF1ECE3);
                        fg = UI.INK2;
                    } else if (a == Scoring.NONE) {
                        mine = "बिना गोला";
                        bg = UI.WRONG_BG;
                        fg = UI.WRONG_INK;
                    } else if (a == Scoring.LEFT_E) {
                        mine = "E";
                        bg = UI.nt(0xFFF1ECE3);
                        fg = UI.INK2;
                    } else if (a == q.answerIndex) {
                        mine = "सही · " + letters.charAt(a);
                        bg = UI.CORRECT_BG;
                        fg = UI.CORRECT_INK;
                    } else {
                        mine = "ग़लत · " + letters.charAt(a);
                        bg = UI.WRONG_BG;
                        fg = UI.WRONG_INK;
                    }
                    top.addView(UI.tag(MockAnalysisActivity.this, mine, bg, fg));
                    c.addView(top);
                    QuestionView.bind(MockAnalysisActivity.this, c, q, 15);
                    if (q.answerIndex >= 0 && q.answerIndex < q.options.size()) {
                        TextView ans = UI.lines(UI.text(MockAnalysisActivity.this, "उत्तर: " + letters.charAt(q.answerIndex) + ". " + q.options.get(q.answerIndex), 14, UI.CORRECT_INK, UI.BOLD), 1.3f);
                        UI.add(c, ans, 8);
                    }
                    if (q.explanation != null && !q.explanation.isEmpty()) {
                        UI.add(c, UI.lines(UI.text(MockAnalysisActivity.this, q.explanation, 13, UI.INK2, UI.REG), 1.35f), 6);
                    }
                    UI.add(list, c, shown == 0 ? 0 : 10);
                    shown++;
                }
                if (shown == 0) {
                    TextView empty = UI.text(MockAnalysisActivity.this, "इस श्रेणी में कोई प्रश्न नहीं।", 14, UI.MUTED, UI.REG);
                    empty.setGravity(Gravity.CENTER);
                    UI.pad(empty, 0, 16, 0, 16);
                    list.addView(empty);
                }
            }
        };
        for (int k = 0; k < 3; k++) {
            final int idx = k;
            TextView pill = UI.text(this, names[k], 13, UI.INK2, UI.SEMI);
            pill.setGravity(Gravity.CENTER);
            UI.pad(pill, 12, 8, 12, 8);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    filter[0] = idx;
                    paint.run();
                }
            });
            pills[k] = pill;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (k > 0) lp.leftMargin = UI.dp(this, 8);
            tabs.addView(pill, lp);
        }
        wrap.addView(tabs);
        UI.add(wrap, list, 12);
        paint.run();
        return wrap;
    }
}
