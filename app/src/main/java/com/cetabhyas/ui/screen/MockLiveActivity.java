package com.cetabhyas.ui.screen;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.cetabhyas.R;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.MockSession;
import com.cetabhyas.exam.PastPapers;
import com.cetabhyas.exam.Scoring;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;
import com.cetabhyas.ui.Anim;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.QuestionView;
import com.cetabhyas.ui.UI;
import java.util.List;
import java.util.Locale;

/**
 * A mock in progress (board 7). App mode: tap A–E on each question, palette of all 150. OMR mode: questions are read
 * on screen and answers go on the bubble sheet. Time runs only while this screen is open and is saved on every change.
 */
public class MockLiveActivity extends BaseActivity {
    private static final String LETTERS = "ABCDE";
    private static final int E_INK = 0xFF4A4640, MARK = 0xFFD97706, MARK_BG = 0xFFFFF4E5, BUBBLE_LINE = 0xFFB9B1A3;

    /** Paper time worth a second look at the questions left with E, in minutes. */
    private static final int SECOND_LOOK_MINUTES = 5;

    private int paper, cur;
    /** Positions of the E questions being looked at again, or null outside the second look. */
    private List<Integer> secondLook;
    private List<Question> qs;
    private MockSession s;
    private boolean omr;
    private long shownAt;

    private FrameLayout root;
    private LinearLayout content, options;
    private ScrollView scrollView;
    private TextView timer, markBtn, ePhaseBanner;
    private View sheetScrim, sheet;
    private final Handler handler = new Handler();
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateTimer();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        staysAwake = true;
        paper = getIntent().getIntExtra("paper", 1);
        qs = BankStore.get(this).mock(paper);
        Progress p = progress();
        s = p.mocks.get(paper);
        if (s == null || s.submitted || s.answers.length != qs.size()) {
            s = new MockSession(paper, qs.size(), p.mockMode);
            p.mocks.put(paper, s);
        }
        omr = MockSession.MODE_OMR.equals(s.mode);
        build();
        cur = firstBlank();
        showQuestion();
    }

    private int firstBlank() {
        for (int i = 0; i < s.answers.length; i++) if (s.answers[i] == Scoring.NONE) return i;
        return 0;
    }

    @Override
    protected void onResume() {
        super.onResume();
        s.resume(System.currentTimeMillis());
        shownAt = SystemClock.elapsedRealtime();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        countTime();
        s.pause(System.currentTimeMillis());
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (sheet != null) {
            closeSheet();
            return;
        }
        Toast.makeText(this, PastPapers.isPast(paper) ? "पेपर सेव है — बाद में जारी रखें" : "मॉक सेव है — बाद में जारी रखें", Toast.LENGTH_SHORT).show();
        super.onBackPressed();
    }

    /** Adds the time on the current question to its seconds. */
    private void countTime() {
        long now = SystemClock.elapsedRealtime();
        if (cur >= 0 && cur < s.secs.length) s.secs[cur] += (int) ((now - shownAt) / 1000);
        shownAt = now;
    }

    /** Folds running time into the session and writes it, so a killed app resumes where it was. */
    private void persist() {
        long now = System.currentTimeMillis();
        s.pause(now);
        s.resume(now);
        Store.save(this);
    }

    // ---- Layout -------------------------------------------------------------------------------------------------

    private void build() {
        root = new FrameLayout(this);
        root.setBackgroundColor(UI.PAPER);
        LinearLayout main = UI.col(this);
        root.addView(main, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = UI.row(this);
        head.setBackgroundColor(UI.CARD);
        UI.pad(head, 18, 14, 18, 10);
        LinearLayout ht = UI.col(this);
        ht.addView(UI.text(this, PastPapers.title(paper), 16, UI.INK, UI.BOLD));
        ht.addView(UI.text(this, qs.size() + " प्रश्न · " + qs.size() * 2 + " अंक · −" + Scoring.PENALTY + " नेगेटिव" + (omr ? " · OMR" : ""), 12, UI.MUTED, UI.REG));
        head.addView(ht, UI.lpW(1));
        timer = UI.text(this, "", 17, UI.INK, UI.BOLD);
        timer.setFontFeatureSettings("tnum");
        timer.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.Drawable clock = getDrawable(R.drawable.ic_timer).mutate();
        clock.setBounds(0, 0, UI.dp(this, 16), UI.dp(this, 16));
        timer.setCompoundDrawables(clock, null, null, null);
        timer.setCompoundDrawablePadding(UI.dp(this, 5));
        timer.setBackground(UI.rr(this, UI.HOVER, 10));
        UI.pad(timer, 10, 5, 10, 5);
        timer.setContentDescription("बचा समय");
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = tl.rightMargin = UI.dp(this, 10);
        head.addView(timer, tl);
        TextView submit = UI.text(this, "जमा करें", 14, UI.CARD, UI.BOLD);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(UI.press(this, UI.rr(this, UI.INK, 10), 10));
        UI.pad(submit, 12, 0, 12, 0);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openConfirm();
            }
        });
        head.addView(submit, new LinearLayout.LayoutParams(-2, UI.dp(this, 36)));
        main.addView(head);
        main.addView(UI.divider(this, UI.LINE));

        ePhaseBanner = UI.lines(UI.text(this, "E भरने के 10 मिनट: अब केवल बिना-गोला प्रश्नों में E भर सकते हैं।", 13, UI.SAFFRON_INK, UI.BOLD), 1.2f);
        ePhaseBanner.setBackgroundColor(UI.SAFFRON_BG);
        UI.pad(ePhaseBanner, 18, 8, 18, 8);
        ePhaseBanner.setVisibility(View.GONE);
        main.addView(ePhaseBanner);

        scrollView = new ScrollView(this);
        content = UI.col(this);
        UI.pad(content, 18, 14, 18, 14);
        scrollView.addView(content);
        main.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));

        main.addView(UI.divider(this, UI.LINE));
        LinearLayout bottom = UI.col(this);
        bottom.setBackgroundColor(UI.CARD);
        UI.pad(bottom, 18, 10, 18, 18);
        LinearLayout r1 = UI.row(this);
        markBtn = btn("बाद में देखें", R.drawable.ic_bookmark);
        markBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                s.marked[cur] = !s.marked[cur];
                persist();
                paintMark();
            }
        });
        r1.addView(markBtn, UI.lpW(1));
        TextView all = btn(omr ? "OMR शीट" : "सभी प्रश्न", R.drawable.ic_palette);
        all.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (omr) openOmrSheet();
                else openPalette();
            }
        });
        LinearLayout.LayoutParams al = UI.lpW(1);
        al.leftMargin = UI.dp(this, 8);
        r1.addView(all, al);
        bottom.addView(r1);
        LinearLayout r2 = UI.row(this);
        TextView prev = btn("← पिछला", 0);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                step(-1);
            }
        });
        prev.setSingleLine(true);
        r2.addView(prev, new LinearLayout.LayoutParams(UI.sp(this, 104), UI.dp(this, 48)));
        TextView next = btn(omr ? "अगला →" : "सेव करें और अगला →", 0);
        next.setTextColor(UI.CARD);
        next.setBackground(UI.press(this, UI.rr(this, UI.INDIGO, 12), 12));
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                step(1);
            }
        });
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1);
        nl.leftMargin = UI.dp(this, 8);
        r2.addView(next, nl);
        LinearLayout.LayoutParams r2l = UI.matchWrap();
        r2l.topMargin = UI.dp(this, 10);
        bottom.addView(r2, r2l);
        main.addView(bottom);
        setContentView(root);
    }

    /** The board's .btn: 48dp, radius 12, 15sp bold, #D9D2C4 border. */
    private TextView btn(String label, int icon) {
        TextView t = UI.text(this, label, 15, UI.INK, UI.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
        t.setLayoutParams(new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1));
        t.setMinHeight(UI.dp(this, 48));
        UI.pad(t, 14, 0, 14, 0);
        if (icon != 0) {
            android.graphics.drawable.Drawable d = getDrawable(icon).mutate();
            d.setBounds(0, 0, UI.dp(this, 18), UI.dp(this, 18));
            d.setTint(UI.INK);
            t.setCompoundDrawables(d, null, null, null);
            t.setCompoundDrawablePadding(UI.dp(this, 6));
            UI.hugIcon(t);
        }
        return t;
    }

    private void paintMark() {
        boolean m = s.marked[cur];
        markBtn.setText(m ? "चिह्नित" : "बाद में देखें");
        markBtn.setBackground(UI.press(this, UI.outline(this, m ? UI.dk(MARK_BG) : UI.CARD, 12, m ? UI.dk(MARK) : UI.BTN_LINE, 1.5f), 12));
        markBtn.getCompoundDrawables()[0].setTint(m ? UI.dk(0xFFF2B45A) : UI.INK);
    }

    // ---- Question -----------------------------------------------------------------------------------------------

    /**
     * Goes to the next or previous question, or during the second look to the next or previous of its questions; after the
     * last of them the submit sheet opens again.
     *
     * @param direction 1 for next, -1 for previous
     */
    private void step(final int direction) {
        if (secondLook == null) {
            go(cur + direction);
            return;
        }
        int at = secondLook.indexOf(cur) + direction;
        if (at >= secondLook.size()) {
            secondLook = null;
            openConfirm();
        } else if (at >= 0) {
            go(secondLook.get(at));
        }
    }

    private void go(int to) {
        if (to < 0 || to >= qs.size()) {
            if (to >= qs.size()) openConfirm();
            return;
        }
        countTime();
        cur = to;
        persist();
        showQuestion();
    }

    private void showQuestion() {
        Question q = qs.get(cur);
        content.removeAllViews();
        LinearLayout tags = UI.row(this);
        tags.addView(UI.tag(this, Subjects.label(q.subjectCode), UI.INDIGO_SOFT, UI.INDIGO));
        View gap = new View(this);
        tags.addView(gap, new LinearLayout.LayoutParams(0, 1, 1));
        String place = secondLook == null ? "प्रश्न " + (cur + 1) + " / " + qs.size()
                : "प्रश्न " + (cur + 1) + " · E वाले " + (secondLook.indexOf(cur) + 1) + " / " + secondLook.size();
        tags.addView(UI.text(this, place, 13, UI.MUTED, UI.SEMI));
        UI.add(content, tags, 0);
        QuestionView.bind(this, content, q, 18);
        options = UI.col(this);
        UI.add(content, options, 12);
        renderOptions();
        TextView note = UI.lines(UI.text(this, omr
                ? "उत्तर OMR शीट में भरें (नीचे “OMR शीट”)। उत्तर नहीं देना है तो E भरें: कोई अंक नहीं कटेगा। कोई भी गोला न भरने पर " + Scoring.PENALTY + " अंक कटेगा।"
                : "E — उत्तर नहीं देना है तो E चुनें: कोई अंक नहीं कटेगा। कोई भी गोला न भरने पर " + Scoring.PENALTY + " अंक कटेगा।", 12, UI.MUTED, UI.REG), 1.3f);
        note.setBackground(UI.rr(this, UI.nt(0xFFF1ECE3), 10));
        UI.pad(note, 10, 8, 10, 8);
        UI.add(content, note, 12);
        paintMark();
        scrollView.scrollTo(0, 0);
    }

    private boolean inEPhase() {
        return s.inEPhase(System.currentTimeMillis());
    }

    private void renderOptions() {
        options.removeAllViews();
        Question q = qs.get(cur);
        int count = q.options.size();
        for (int k = 0; k <= count; k++) {
            final int value = k == count ? Scoring.LEFT_E : k;
            String text = k == count ? "अनुत्तरित प्रश्न" : q.options.get(k);
            String letter = String.valueOf(LETTERS.charAt(Math.min(k, 4)));
            boolean on = s.answers[cur] == value;
            boolean isE = value == Scoring.LEFT_E;
            LinearLayout row = UI.row(this);
            UI.pad(row, 13, 11, 13, 11);
            row.setMinimumHeight(UI.dp(this, 44));
            GradientDrawable bg = UI.outline(this, on ? (isE ? UI.CHIP_BG : UI.INDIGO_BG) : UI.CARD, 12,
                    on ? (isE ? UI.nt(E_INK) : UI.INDIGO) : UI.LINE_OPT, 1.5f);
            if (isE && !on) bg.setStroke(UI.dp(this, 1.5f), UI.LINE_OPT, UI.dp(this, 5), UI.dp(this, 3));
            row.setBackground(omr ? bg : UI.press(this, bg, 12));
            TextView bub = UI.text(this, letter, 13, on ? UI.CARD : UI.INK, UI.BOLD);
            bub.setGravity(Gravity.CENTER);
            bub.setBackground(on ? UI.rr(this, isE ? UI.nt(E_INK) : UI.INDIGO, 13) : UI.outline(this, 0, 13, UI.nt(BUBBLE_LINE), 1.5f));
            row.addView(bub, new LinearLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26)));
            TextView t = UI.lines(UI.text(this, text, 15, UI.INK, UI.REG), 1.25f);
            LinearLayout.LayoutParams lp = UI.lpW(1);
            lp.leftMargin = UI.dp(this, 12);
            row.addView(t, lp);
            boolean allowed = !omr && (!inEPhase() || (isE && (s.answers[cur] == Scoring.NONE || on)));
            if (!omr && !allowed) row.setAlpha(.45f);
            if (allowed) {
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        setAnswer(cur, value);
                        renderOptions();
                    }
                });
            }
            UI.add(options, row, 8);
        }
    }

    /** Sets (or, when tapped again, clears) an answer; in the E phase only E on a blank question is allowed. */
    private boolean setAnswer(int index, int value) {
        boolean ePhase = inEPhase();
        if (ePhase && !(value == Scoring.LEFT_E && (s.answers[index] == Scoring.NONE || s.answers[index] == Scoring.LEFT_E))) {
            Toast.makeText(this, "अब केवल बिना-गोला प्रश्नों में E भर सकते हैं", Toast.LENGTH_SHORT).show();
            return false;
        }
        s.answers[index] = s.answers[index] == value ? Scoring.NONE : value;
        persist();
        return true;
    }

    private void updateTimer() {
        long now = System.currentTimeMillis();
        long left = s.remainingMs(now);
        if (left <= 0) {
            submit();
            return;
        }
        boolean e = s.inEPhase(now);
        long show = e ? left : left - MockSession.E_PHASE_MS;
        long sec = Math.max(0, show / 1000);
        timer.setText(String.format(Locale.US, "%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60));
        int color = e || sec < 900 ? UI.WRONG : UI.INK;
        timer.setTextColor(color);
        timer.getCompoundDrawables()[0].setTint(color);
        if (e && ePhaseBanner.getVisibility() != View.VISIBLE) {
            ePhaseBanner.setVisibility(View.VISIBLE);
            secondLook = null;
            if (!omr) renderOptions();
        }
    }

    // ---- Sheets -------------------------------------------------------------------------------------------------

    private LinearLayout openSheet(String label) {
        closeSheet();
        sheetScrim = new View(this);
        sheetScrim.setBackgroundColor(0x6B1C1B19);
        sheetScrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheet();
            }
        });
        root.addView(sheetScrim, new FrameLayout.LayoutParams(-1, -1));
        Anim.fadeIn(sheetScrim, 200);
        LinearLayout sh = UI.col(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(UI.CARD);
        float r = UI.dp(this, 22);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sh.setBackground(bg);
        sh.setClickable(true);
        sh.setContentDescription(label);
        root.addView(sh, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        sheet = sh;
        return sh;
    }

    private void closeSheet() {
        if (sheet == null) return;
        final View sc = sheetScrim, sh = sheet;
        sheet = null;
        sheetScrim = null;
        root.removeView(sc);
        root.removeView(sh);
        showQuestion();
    }

    private LinearLayout sheetHeader(LinearLayout sh, String title) {
        LinearLayout h = UI.row(this);
        h.addView(UI.text(this, title, 18, UI.INK, UI.BOLD), UI.lpW(1));
        TextView x = UI.text(this, "×", 18, UI.INK, UI.REG);
        x.setGravity(Gravity.CENTER);
        x.setBackground(UI.press(this, UI.rr(this, UI.HOVER, 10), 10));
        x.setContentDescription("बंद करें");
        x.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheet();
            }
        });
        h.addView(x, new LinearLayout.LayoutParams(UI.dp(this, 36), UI.dp(this, 36)));
        sh.addView(h);
        return h;
    }

    private int[] counts() {
        int a = 0, e = 0, m = 0, b = 0;
        for (int i = 0; i < s.answers.length; i++) {
            if (s.marked[i]) m++;
            if (s.answers[i] == Scoring.LEFT_E) e++;
            else if (s.answers[i] == Scoring.NONE) b++;
            else a++;
        }
        return new int[]{a, e, m, b};
    }

    private void openPalette() {
        countTime();
        LinearLayout sh = openSheet("प्रश्न पैलेट");
        UI.pad(sh, 18, 16, 18, 20);
        sheetHeader(sh, "सभी प्रश्न");
        int[] c = counts();
        LinearLayout legend = UI.row(this);
        legend.addView(legendItem(UI.INDIGO, 0, "उत्तर " + c[0]));
        legend.addView(legendItem(UI.nt(E_INK), 0, "E " + c[1]));
        legend.addView(legendItem(UI.dk(MARK_BG), UI.dk(MARK), "चिह्नित " + c[2]));
        legend.addView(legendItem(UI.CARD, UI.nt(0xFFCFC7B8), "बिना गोला " + c[3]));
        UI.add(sh, legend, 12);
        LinearLayout grid = UI.col(this);
        for (int r = 0; r * 10 < qs.size(); r++) {
            LinearLayout line = UI.row(this);
            for (int k = 0; k < 10; k++) {
                final int i = r * 10 + k;
                if (i >= qs.size()) {
                    line.addView(new View(this), cellLp(k));
                    continue;
                }
                TextView cell = UI.text(this, String.valueOf(i + 1), 11, UI.INK2, UI.SEMI);
                cell.setGravity(Gravity.CENTER);
                int bg, ink, border = 0;
                float bw = 1.5f;
                if (i == cur) {
                    bg = UI.CARD; ink = UI.INDIGO; border = UI.INDIGO; bw = 2;
                } else if (s.marked[i]) {
                    bg = UI.dk(MARK_BG); ink = UI.dk(0xFF7A3E06); border = UI.dk(MARK);
                } else if (s.answers[i] == Scoring.LEFT_E) {
                    bg = UI.nt(E_INK); ink = UI.CARD;
                } else if (s.answers[i] != Scoring.NONE) {
                    bg = UI.INDIGO; ink = UI.CARD;
                } else {
                    bg = UI.CARD; ink = UI.INK2; border = UI.nt(0xFFCFC7B8);
                }
                cell.setTextColor(ink);
                cell.setBackground(border != 0 ? UI.outline(this, bg, 6, border, bw) : UI.rr(this, bg, 6));
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        cur = i;
                        secondLook = null;
                        shownAt = SystemClock.elapsedRealtime();
                        closeSheet();
                    }
                });
                line.addView(cell, cellLp(k));
            }
            UI.add(grid, line, 5);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(grid);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, Math.min(UI.dp(this, 31 * 15), getResources().getDisplayMetrics().heightPixels / 2));
        gl.topMargin = UI.dp(this, 12);
        sh.addView(sv, gl);
        Anim.sheetIn(sh);
    }

    private LinearLayout.LayoutParams cellLp(int k) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UI.dp(this, 26), 1);
        if (k > 0) lp.leftMargin = UI.dp(this, 5);
        return lp;
    }

    private View legendItem(int fill, int border, String label) {
        LinearLayout r = UI.row(this);
        View sw = new View(this);
        sw.setBackground(border != 0 ? UI.outline(this, fill, 3, border, 1.5f) : UI.rr(this, fill, 3));
        r.addView(sw, new LinearLayout.LayoutParams(UI.dp(this, 12), UI.dp(this, 12)));
        TextView t = UI.text(this, label, 12, UI.nt(0xFF3E3A34), UI.REG);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = UI.dp(this, 4);
        tl.rightMargin = UI.dp(this, 12);
        r.addView(t, tl);
        return r;
    }

    /** OMR mode: the bubble sheet, one row of A–E per question, the current question's row highlighted. */
    private void openOmrSheet() {
        countTime();
        LinearLayout sh = openSheet("OMR शीट");
        UI.pad(sh, 18, 16, 18, 20);
        sheetHeader(sh, "OMR शीट");
        TextView hint = UI.text(this, "हर प्रश्न के सामने एक गोला भरें · दोबारा टैप करने पर गोला हटेगा", 12, UI.MUTED, UI.REG);
        UI.add(sh, hint, 6);
        final LinearLayout rows = UI.col(this);
        for (int i = 0; i < qs.size(); i++) rows.addView(omrRow(i));
        final ScrollView sv = new ScrollView(this);
        sv.addView(rows);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * .62f));
        lp.topMargin = UI.dp(this, 10);
        sh.addView(sv, lp);
        sv.post(new Runnable() {
            @Override
            public void run() {
                View r = rows.getChildAt(Math.max(0, cur - 2));
                if (r != null) sv.scrollTo(0, r.getTop());
            }
        });
        Anim.sheetIn(sh);
    }

    private View omrRow(final int i) {
        final LinearLayout r = UI.row(this);
        UI.pad(r, 8, 4, 8, 4);
        r.setBackground(i == cur ? UI.rr(this, UI.INDIGO_BG, 8) : null);
        TextView n = UI.text(this, String.valueOf(i + 1), 13, i == cur ? UI.INDIGO : UI.INK2, UI.BOLD);
        n.setFontFeatureSettings("tnum");
        r.addView(n, new LinearLayout.LayoutParams(UI.sp(this, 40), -2));
        for (int k = 0; k < 5; k++) {
            final int value = k == 4 ? Scoring.LEFT_E : k;
            boolean on = s.answers[i] == value;
            TextView b = UI.text(this, String.valueOf(LETTERS.charAt(k)), 12, on ? UI.CARD : UI.INK2, UI.BOLD);
            b.setGravity(Gravity.CENTER);
            b.setBackground(on ? UI.rr(this, value == Scoring.LEFT_E ? UI.nt(E_INK) : UI.INK, 14) : UI.outline(this, UI.CARD, 14, UI.nt(BUBBLE_LINE), 1.5f));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (setAnswer(i, value)) {
                        ViewGroup parent = (ViewGroup) r.getParent();
                        int at = parent.indexOfChild(r);
                        parent.removeViewAt(at);
                        parent.addView(omrRow(i), at);
                    }
                }
            });
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(UI.dp(this, 32), UI.dp(this, 32));
            bl.leftMargin = UI.dp(this, 8);
            r.addView(b, bl);
        }
        return r;
    }

    private void openConfirm() {
        countTime();
        final LinearLayout sh = openSheet("जमा करने की पुष्टि");
        UI.pad(sh, 18, 20, 18, 22);
        sh.addView(UI.text(this, "जमा करने से पहले जाँच लें", 20, UI.INK, UI.BOLD));
        int[] c = counts();
        LinearLayout tiles = UI.row(this);
        tiles.addView(tile(c[0], "उत्तर दिए", UI.INDIGO_BG, UI.INDIGO), UI.lpW(1));
        tiles.addView(tile(c[1], "E चुना", UI.nt(0xFFF1ECE3), UI.INK), gapW());
        boolean many = c[3] > qs.size() / 10;
        tiles.addView(tile(c[3], "बिना गोला", many ? UI.WRONG_BG : UI.nt(0xFFF1ECE3), many ? UI.WRONG : UI.INK), gapW());
        UI.add(sh, tiles, 14);
        if (c[3] > 0) {
            android.text.SpannableStringBuilder w = new android.text.SpannableStringBuilder("अयोग्य होने का खतरा: ");
            w.setSpan(com.cetabhyas.ui.UI.boldSpan(), 0, w.length(), 0);
            w.append(c[3] + " प्रश्नों में कोई गोला नहीं है। असली परीक्षा में 15 (10%) से ज़्यादा ऐसे प्रश्न होने पर अभ्यर्थी अयोग्य हो जाता है।");
            TextView warn = UI.lines(UI.text(this, w, 14, UI.dk(0xFF7E2612), UI.REG), 1.3f);
            warn.setBackground(UI.rr(this, UI.WRONG_BG, 12));
            UI.pad(warn, 12, 10, 12, 10);
            UI.add(sh, warn, 14);
            TextView fill = btn("सभी बिना-गोला प्रश्नों में E भरें", 0);
            fill.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.nt(E_INK), 1.5f), 12));
            fill.setLayoutParams(new LinearLayout.LayoutParams(-1, UI.dp(this, 48)));
            fill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (int i = 0; i < s.answers.length; i++) if (s.answers[i] == Scoring.NONE) s.answers[i] = Scoring.LEFT_E;
                    persist();
                    openConfirm();
                }
            });
            UI.add(sh, fill, 14);
        }
        int minutesLeft = s.paperMinutesLeft(System.currentTimeMillis());
        if (c[1] > 0 && minutesLeft >= SECOND_LOOK_MINUTES) {
            addSecondLook(sh, c[1], minutesLeft);
        } else if (c[3] == 0) {
            TextView ok = UI.lines(UI.text(this, "हर प्रश्न में कोई न कोई गोला भरा है। जमा करने के लिए तैयार।", 14, UI.CORRECT_INK, UI.REG), 1.3f);
            ok.setBackground(UI.rr(this, UI.CORRECT_BG, 12));
            UI.pad(ok, 12, 10, 12, 10);
            UI.add(sh, ok, 14);
        }
        LinearLayout r = UI.row(this);
        TextView back = btn("वापस जाएँ", 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheet();
            }
        });
        r.addView(back, new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1));
        TextView go = btn("जमा करें", 0);
        go.setTextColor(UI.CARD);
        go.setBackground(UI.press(this, UI.rr(this, UI.INK, 12), 12));
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1);
        gl.leftMargin = UI.dp(this, 8);
        r.addView(go, gl);
        UI.add(sh, r, 14);
        Anim.sheetIn(sh);
    }

    /**
     * Adds the reminder to use the time left on the questions marked E, with a button that goes through them.
     */
    private void addSecondLook(final LinearLayout parent, final int count, final int minutesLeft) {
        TextView reminder = UI.lines(UI.text(this, "अभी " + minutesLeft + " मिनट बाकी हैं और " + count
                + " प्रश्नों में E है। एक बार फिर देख लें? एक भी विकल्प हटा सकें तो उत्तर दें।", 14, UI.SAFFRON_INK, UI.REG), 1.3f);
        reminder.setBackground(UI.rr(this, UI.SAFFRON_BG, 12));
        UI.pad(reminder, 12, 10, 12, 10);
        UI.add(parent, reminder, 14);
        TextView look = btn("E वाले प्रश्न फिर देखें", 0);
        look.setTextColor(UI.CARD);
        look.setBackground(UI.press(this, UI.rr(this, UI.INDIGO, 12), 12));
        look.setLayoutParams(new LinearLayout.LayoutParams(-1, UI.dp(this, 48)));
        look.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                countTime();
                secondLook = s.leftWithE();
                cur = secondLook.get(0);
                closeSheet();
            }
        });
        UI.add(parent, look, 10);
    }

    private LinearLayout.LayoutParams gapW() {
        LinearLayout.LayoutParams lp = UI.lpW(1);
        lp.leftMargin = UI.dp(this, 8);
        return lp;
    }

    private View tile(int n, String label, int bg, int ink) {
        LinearLayout t = UI.col(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setBackground(UI.rr(this, bg, 12));
        UI.pad(t, 8, 8, 8, 8);
        t.addView(UI.text(this, String.valueOf(n), 22, ink, UI.BOLD));
        t.addView(UI.text(this, label, 12, UI.nt(0xFF4A4640), UI.REG));
        return t;
    }

    private boolean submitted;

    private void submit() {
        if (submitted) return;
        submitted = true;
        handler.removeCallbacks(tick);
        countTime();
        long now = System.currentTimeMillis();
        s.pause(now);
        s.submitted = true;
        s.submittedAt = now;
        progress().recordMock(qs, s, now);
        Store.save(this);
        Intent i = Nav.intent(this, "MockAnalysisActivity");
        i.putExtra("paper", paper);
        Nav.open(this, i);
        finish();
    }
}
