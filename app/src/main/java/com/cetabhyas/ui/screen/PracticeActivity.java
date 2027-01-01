package com.cetabhyas.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.cetabhyas.R;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.Plan;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;
import com.cetabhyas.ui.Anim;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.QuestionView;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.BarView;
import com.cetabhyas.ui.widget.OptionRow;
import com.cetabhyas.ui.widget.RingView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Practice (board 4): one question at a time with instant feedback, then a set summary. */
public class PracticeActivity extends BaseActivity {
    private static final String LETTERS = "ABCD";
    /** Longest set drawn with one segment per question; a longer one gets a single bar. */
    private static final int MAX_SEGMENTS = 30;

    private String subject, topic, title;
    private PracticeSet.Mode mode;
    private List<Question> pool, set;
    /** Questions of the sets already started on this screen, which the next set leaves out. */
    private final Set<String> served = new HashSet<>();
    private int i, combo, right, xpEarned, masteryBefore;
    private char[] results;
    private boolean answered, timed;
    private int[] picks;
    private long shownAt, startedAt, endsAt;
    private final android.os.Handler ticker = new android.os.Handler();
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long left = endsAt - SystemClock.elapsedRealtime();
            if (left <= 0) {
                showDone();
                return;
            }
            long sec = (left + 999) / 1000;
            xpPill.setText(String.format(java.util.Locale.US, "%d:%02d", sec / 60, sec % 60));
            xpPill.setTextColor(sec <= 60 ? UI.SAFFRON_INK : UI.INDIGO);
            ticker.postDelayed(this, 1000 - (left % 1000));
        }
    };

    private LinearLayout segs, content, bottom;
    /** Progress through a set too long for segments, else null. */
    private BarView longBar;
    private ScrollView scrollView;
    private TextView xpPill, xpFloat;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        staysAwake = true;
        Intent in = getIntent();
        subject = in.getStringExtra("subject");
        topic = in.getStringExtra("topic");
        title = in.getStringExtra("title");
        timed = in.getBooleanExtra("timed", false);
        String m = in.getStringExtra("mode");
        mode = m == null ? PracticeSet.Mode.NEW_FIRST : PracticeSet.Mode.valueOf(m);
        Bank bank = BankStore.get(this);
        Plan.syncAutoGoal(progress(), bank.all().size());
        String[] ids = in.getStringArrayExtra("ids");
        if (ids != null) {
            pool = new ArrayList<>();
            for (String id : ids) {
                Question q = bank.byId(id);
                if (q != null) pool.add(q);
            }
        } else if (subject != null && in.getStringExtra("set") != null) {
            pool = bank.bySet(subject, in.getStringExtra("set"));
        } else if (subject != null && in.getStringArrayExtra("topics") != null) {
            pool = bank.byTopics(subject, java.util.Arrays.asList(in.getStringArrayExtra("topics")));
        } else if (subject != null && topic != null) {
            pool = bank.byTopic(subject, topic);
        } else if (subject != null) {
            pool = bank.bySubject(subject);
        } else {
            pool = mode == PracticeSet.Mode.WRONG_ONLY ? bank.withPast() : bank.all();
        }
        if (title == null) title = topic != null ? topic : subject != null ? Subjects.label(subject) : "मिला-जुला अभ्यास";
        Progress p = progress();
        if (subject != null && ids == null) {
            p.lastSubject = subject;
            p.lastTopic = topic == null ? "" : topic;
            p.lastWasNote = false;
        }
        chooseSet();
    }

    /**
     * Asks how many questions to take now, or starts at once when the size is fixed or there are too few to split.
     */
    private void chooseSet() {
        if (timed || mode == PracticeSet.Mode.QUICK) {
            startSet(build(pool, timed ? PracticeSet.TIMED_SIZE : PracticeSet.QUICK_SIZE));
            return;
        }
        List<Question> left = left();
        List<Integer> sizes = PracticeSet.sizes(left.size());
        if (sizes.size() == 1) {
            startSet(left);
        } else {
            showSizes(left, sizes);
        }
    }

    private List<Question> build(final List<Question> from, final int size) {
        return PracticeSet.build(from, progress(), size, mode, System.nanoTime(), System.currentTimeMillis());
    }

    /**
     * Returns the questions not yet served on this screen, in the order they would be practised.
     */
    private List<Question> left() {
        List<Question> unserved = new ArrayList<>();
        for (Question question : pool) {
            if (!served.contains(question.id)) {
                unserved.add(question);
            }
        }
        return build(unserved, PracticeSet.ALL);
    }

    private void showSizes(final List<Question> left, final List<Integer> sizes) {
        LinearLayout body = UI.col(this);
        UI.pad(body, 20, 18, 20, 22);
        UI.add(body, UI.backLink(this, "वापस"), 0);
        UI.add(body, UI.lines(UI.text(this, "एक बार में कितने प्रश्न?", 25, UI.INK, UI.BOLD), 1.1f), 14);
        int fresh = 0;
        for (Question question : left) {
            if (!progress().attempts.containsKey(question.id)) {
                fresh++;
            }
        }
        String counts = title + " · " + left.size() + " प्रश्न"
                + (fresh > 0 && fresh < left.size() ? " · " + fresh + " नए, जो पहले आएँगे" : "");
        UI.add(body, UI.lines(UI.text(this, counts, 15, UI.INK2, UI.REG), 1.3f), 6);
        for (final int size : sizes) {
            boolean isAll = size == left.size();
            TextView choice = UI.outlineButton(this, isAll ? "सभी " + size + " प्रश्न एक साथ" : size + " प्रश्न", UI.INK);
            choice.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    startSet(new ArrayList<>(left.subList(0, size)));
                }
            });
            UI.add(body, choice, size == sizes.get(0) ? 20 : 10);
        }
        setScreen(body, -1, true);
        Anim.rise(body, 0);
    }

    private void startSet(final List<Question> questions) {
        Progress p = progress();
        set = questions;
        if (set.isEmpty()) {
            showEmpty();
            return;
        }
        for (Question question : set) {
            served.add(question.id);
        }
        results = new char[set.size()];
        picks = new int[set.size()];
        java.util.Arrays.fill(picks, -1);
        i = 0;
        combo = 0;
        right = 0;
        xpEarned = 0;
        masteryBefore = PracticeSet.level(PracticeSet.mastery(pool, p));
        startedAt = SystemClock.elapsedRealtime();
        buildPlayer();
        showQuestion();
        if (timed) {
            endsAt = startedAt + set.size() * PracticeSet.TIMED_SECONDS_PER_QUESTION * 1000L;
            ticker.post(tick);
        }
    }

    @Override
    protected void onDestroy() {
        ticker.removeCallbacks(tick);
        super.onDestroy();
    }

    // ---- Player -------------------------------------------------------------------------------------------------

    private void buildPlayer() {
        LinearLayout root = UI.col(this);
        root.setBackgroundColor(UI.PAPER);

        LinearLayout top = UI.row(this);
        UI.pad(top, 18, 16, 18, 10);
        FrameLayout close = new FrameLayout(this);
        close.addView(UI.icon(this, R.drawable.ic_close, UI.INK2, 22), new FrameLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22), Gravity.CENTER));
        close.setContentDescription("अभ्यास बंद करें");
        UI.pressable(close, 10);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(close, new LinearLayout.LayoutParams(UI.dp(this, 36), UI.dp(this, 36)));
        segs = UI.row(this);
        longBar = null;
        if (set.size() > MAX_SEGMENTS) {
            longBar = new BarView(this, UI.DISABLED_BG, UI.INDIGO);
            segs.addView(longBar, new LinearLayout.LayoutParams(-1, UI.dp(this, 8)));
        }
        for (int k = 0; longBar == null && k < set.size(); k++) {
            View s = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UI.dp(this, 8), 1);
            if (k > 0) lp.leftMargin = UI.dp(this, set.size() > 20 ? 2 : 4);
            segs.addView(s, lp);
        }
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        segLp.leftMargin = segLp.rightMargin = UI.dp(this, 12);
        top.addView(segs, segLp);
        FrameLayout xpBox = new FrameLayout(this);
        xpBox.setClipChildren(false);
        xpPill = UI.pill(this, "", 15, UI.INDIGO_SOFT, UI.INDIGO);
        UI.pad(xpPill, 10, 3, 10, 3);
        xpBox.addView(xpPill, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        xpFloat = UI.text(this, "", 15, UI.CORRECT, UI.BOLD);
        xpFloat.setVisibility(View.GONE);
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.TOP);
        fl.rightMargin = UI.dp(this, 6);
        xpBox.addView(xpFloat, fl);
        top.addView(xpBox);
        top.setClipChildren(false);
        root.setClipChildren(false);
        root.addView(top);

        scrollView = new ScrollView(this);
        content = UI.col(this);
        UI.pad(content, 18, 4, 18, 12);
        scrollView.addView(content);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));

        bottom = UI.row(this);
        UI.pad(bottom, 18, 10, 18, 20);
        LinearLayout bottomWrap = UI.col(this);
        bottomWrap.addView(UI.divider(this, UI.DIVIDER));
        bottomWrap.addView(bottom, UI.matchWrap());
        root.addView(bottomWrap);
        setContentView(root);
        updateXp();
    }

    private void updateXp() {
        if (timed) return;
        xpPill.setText(progress().today(System.currentTimeMillis()).xp + " XP");
    }

    private void paintSegments() {
        if (longBar != null) {
            longBar.set((i + (answered ? 1 : 0)) / (float) set.size(), UI.INDIGO);
            return;
        }
        for (int k = 0; k < segs.getChildCount(); k++) {
            char r = results[k];
            if (timed && (r == 'r' || r == 'w')) r = 'a';
            int c = r == 'a' ? UI.br(0xFF9A9DE6) : r == 'r' ? UI.CORRECT : r == 'w' ? UI.WRONG_SEG : r == 's' ? UI.SKIPPED : k == i ? UI.INDIGO : UI.DISABLED_BG;
            segs.getChildAt(k).setBackground(UI.rr(this, c, 4));
        }
    }

    private final List<OptionRow> optionRows = new ArrayList<>();

    private void showQuestion() {
        final Question q = set.get(i);
        answered = false;
        shownAt = SystemClock.elapsedRealtime();
        paintSegments();
        content.removeAllViews();
        optionRows.clear();
        Anim.rise(content, 0, 180, 8);

        LinearLayout tags = UI.row(this);
        UI.add(tags, UI.tag(this, QuestionView.formatLabel(q.format), UI.INDIGO_SOFT, UI.INDIGO), 0);
        TextView src = UI.ellipsize(UI.tag(this, QuestionView.sourceLabel(q), UI.CHIP_BG, UI.INK2), 1);
        src.setTypeface(UI.SEMI);
        LinearLayout.LayoutParams srcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0);
        src.setLayoutParams(srcLp);
        src.setMaxWidth(UI.dp(this, 170));
        UI.add(tags, src, 6);
        if (combo >= 2) {
            TextView cb = UI.tag(this, combo + " लगातार सही", UI.SAFFRON_BG, UI.SAFFRON_INK);
            android.graphics.drawable.Drawable f = getDrawable(R.drawable.ic_flame).mutate();
            f.setTint(UI.SAFFRON);
            f.setBounds(0, 0, UI.dp(this, 12), UI.dp(this, 12));
            cb.setCompoundDrawables(f, null, null, null);
            cb.setCompoundDrawablePadding(UI.dp(this, 3));
            UI.add(tags, cb, 6);
            Anim.rise(cb, 0);
        }
        View gap = new View(this);
        tags.addView(gap, new LinearLayout.LayoutParams(0, 1, 1));
        tags.addView(UI.text(this, (i + 1) + " / " + set.size(), 13, UI.MUTED, UI.SEMI));
        UI.add(content, tags, 0);

        QuestionView.bind(this, content, q, 18);

        LinearLayout opts = UI.col(this);
        for (int k = 0; k < q.options.size(); k++) {
            final int pick = k;
            OptionRow row = new OptionRow(this, String.valueOf(LETTERS.charAt(k)), q.options.get(k));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (timed) answerTimed(pick);
                    else answer(pick);
                }
            });
            optionRows.add(row);
            UI.add(opts, row, 8);
        }
        UI.add(content, opts, 12);

        bottom.removeAllViews();
        TextView skip = UI.outlineButton(this, "छोड़ें", UI.INK2);
        skip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                results[i] = 's';
                combo = 0;
                next();
            }
        });
        bottom.addView(skip, new LinearLayout.LayoutParams(0, UI.dp(this, 52), 1));
        TextView wait = UI.button(this, "उत्तर चुनें", UI.DISABLED_BG, UI.DISABLED_INK);
        wait.setClickable(false);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, UI.dp(this, 52), 2);
        wl.leftMargin = UI.dp(this, 10);
        bottom.addView(wait, wl);
        scrollView.scrollTo(0, 0);
    }

    private void answer(int pick) {
        if (answered) return;
        answered = true;
        final Question q = set.get(i);
        boolean ok = pick == q.answerIndex;
        long now = System.currentTimeMillis();
        Progress p = progress();
        p.record(q, pick, now, SystemClock.elapsedRealtime() - shownAt);
        Store.save(this);
        results[i] = ok ? 'r' : 'w';
        combo = ok ? combo + 1 : 0;
        if (ok) right++;
        int gained = ok ? Progress.XP_RIGHT : Progress.XP_WRONG;
        xpEarned += gained;
        content.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);

        for (int k = 0; k < optionRows.size(); k++) {
            OptionRow row = optionRows.get(k);
            row.setClickable(false);
            if (k == q.answerIndex) {
                if (ok) row.setState(OptionRow.RIGHT, true);
            } else if (k == pick) row.setState(OptionRow.WRONG, true);
            else row.setState(OptionRow.DIM, false);
        }
        if (!ok) {
            final OptionRow correct = optionRows.get(q.answerIndex);
            correct.postDelayed(new Runnable() {
                @Override
                public void run() {
                    correct.setState(OptionRow.RIGHT, true);
                }
            }, 150);
        }
        paintSegments();
        updateXp();
        if (ok) {
            xpFloat.setText("+" + gained);
            Anim.floatUp(xpFloat);
            Anim.bump(xpPill);
        }

        LinearLayout fb = UI.col(this);
        fb.setBackground(UI.rr(this, ok ? UI.CORRECT_BG : UI.WRONG_BG, 14));
        UI.pad(fb, 14, 12, 14, 12);
        String head = ok ? "सही उत्तर!  +" + gained + " XP" : "ग़लत — सही उत्तर (" + LETTERS.charAt(q.answerIndex) + ")";
        UI.add(fb, UI.text(this, head, 16, ok ? UI.CORRECT_INK : UI.WRONG_INK, UI.BOLD), 0);
        String exp = q.explanation.isEmpty() ? "सही उत्तर: " + q.answerText : q.explanation;
        UI.add(fb, UI.lines(UI.text(this, exp, 14, UI.BODY, UI.REG), 1.3f), 6);
        com.cetabhyas.ui.widget.FlowRow links = new com.cetabhyas.ui.widget.FlowRow(this, UI.dp(this, 8), UI.dp(this, 6));
        TextView notes = UI.text(this, "नोट्स: " + q.topic + " →", 13, UI.INDIGO, UI.BOLD);
        notes.setBackground(UI.press(this, UI.rr(this, UI.CARD, 8), 8));
        UI.pad(notes, 10, 4, 10, 4);
        UI.ellipsize(notes, 1);
        notes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.notesFor(PracticeActivity.this, q.subjectCode, q.topic);
            }
        });
        links.addView(notes);
        if (!ok) {
            TextView added = UI.text(this, "रिवीजन में जुड़ा · कल फिर आएगा", 13, UI.nt(0xFF4A4640), UI.SEMI);
            added.setBackground(UI.rr(this, UI.CARD, 8));
            UI.pad(added, 10, 4, 10, 4);
            links.addView(added);
        }
        UI.add(fb, links, 8);
        UI.add(content, fb, 12);
        Anim.rise(fb, 0);

        bottom.removeAllViews();
        boolean last = i + 1 >= set.size();
        TextView nextBtn = UI.button(this, last ? "परिणाम देखें" : "अगला", ok ? UI.CORRECT : UI.INK, UI.CARD);
        UI.withArrow(nextBtn);
        nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                next();
            }
        });
        bottom.addView(nextBtn, new LinearLayout.LayoutParams(0, UI.dp(this, 52), 1));
        Anim.rise(nextBtn, 0);
        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.smoothScrollTo(0, content.getHeight());
            }
        });
    }

    /** Timed mode: the choice is marked (no right/wrong yet) and the next question follows. */
    private void answerTimed(int pick) {
        if (answered) return;
        answered = true;
        Question q = set.get(i);
        boolean ok = pick == q.answerIndex;
        progress().record(q, pick, System.currentTimeMillis(), SystemClock.elapsedRealtime() - shownAt);
        Store.save(this);
        picks[i] = pick;
        results[i] = ok ? 'r' : 'w';
        if (ok) right++;
        xpEarned += ok ? Progress.XP_RIGHT : Progress.XP_WRONG;
        optionRows.get(pick).setState(OptionRow.SELECTED, false);
        for (OptionRow r : optionRows) r.setClickable(false);
        content.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing() && set != null && answered) next();
            }
        }, 250);
    }

    private void next() {
        if (i + 1 < set.size()) {
            i++;
            showQuestion();
        } else {
            showDone();
        }
    }

    // ---- Summary ------------------------------------------------------------------------------------------------

    private void showDone() {
        ticker.removeCallbacks(tick);
        answered = false;
        Progress p = progress();
        long now = System.currentTimeMillis();
        int n = set.size();
        LinearLayout body = UI.col(this);
        UI.pad(body, 22, 34, 22, 22);
        body.setBackgroundColor(UI.PAPER);

        LinearLayout head = UI.col(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout ringBox = new FrameLayout(this);
        RingView ring = new RingView(this, UI.CORRECT_BG, UI.CORRECT, 10);
        ringBox.addView(ring, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout mid = UI.col(this);
        mid.setGravity(Gravity.CENTER);
        mid.addView(UI.text(this, right + "/" + n, 28, UI.INK, UI.BOLD), new LinearLayout.LayoutParams(-2, -2));
        mid.addView(UI.text(this, "सही", 12, UI.MUTED, UI.REG), new LinearLayout.LayoutParams(-2, -2));
        ringBox.addView(mid, new FrameLayout.LayoutParams(-1, -1));
        head.addView(ringBox, new LinearLayout.LayoutParams(UI.dp(this, 104), UI.dp(this, 104)));
        float ratio = right / (float) n;
        String doneTitle = ratio >= .8f ? "शानदार सत्र!" : ratio >= .6f ? "अच्छा सत्र" : "अच्छी शुरुआत — रिवीजन करें";
        TextView dt = UI.lines(UI.text(this, doneTitle, 24, UI.INK, UI.BOLD), 1.3f);
        dt.setGravity(Gravity.CENTER);
        UI.add(head, dt, 12);
        long elapsedMs = SystemClock.elapsedRealtime() - startedAt;
        int minutes = Math.max(1, Math.round(elapsedMs / 60000f));
        int avgSec = Math.max(1, Math.round((elapsedMs / 1000f) / Math.max(1, n)));
        TextView sub = UI.text(this, title + " · " + n + " प्रश्न · " + minutes + " मिनट · " + avgSec + " से./प्र.", 15, UI.INK2, UI.REG);
        sub.setGravity(Gravity.CENTER);
        UI.add(head, sub, 4);
        UI.add(body, head, 0);
        ring.setProgress(ratio, true);

        LinearLayout tiles = UI.row(this);
        TextView xp = tile(tiles, "+0", "XP", UI.CARD, UI.INDIGO, UI.MUTED, true);
        tile(tiles, String.valueOf(p.streak(p.epochDay(now))), "दिन की स्ट्रीक", UI.SAFFRON_BG, UI.SAFFRON_INK, UI.dk(0xFF7A4A12), false);
        tile(tiles, p.today(now).done + "/" + Plan.todayGoal(p.goal), "आज का लक्ष्य", UI.CARD, UI.INK, UI.MUTED, true);
        UI.add(body, tiles, 18);
        Anim.countUp(xp, "+", xpEarned, "");

        int after = PracticeSet.level(PracticeSet.mastery(pool, p));
        LinearLayout mastery = UI.card(this, 14);
        UI.pad(mastery, 14, 12, 14, 12);
        LinearLayout mh = UI.row(this);
        TextView mt = UI.ellipsize(UI.text(this, title + " — महारत", 15, UI.INK, UI.BOLD), 1);
        mh.addView(mt, UI.lpW(1));
        mh.addView(UI.text(this, after > masteryBefore ? "स्तर " + masteryBefore + " → " + after : "स्तर " + after, 15, UI.INDIGO, UI.BOLD));
        mastery.addView(mh);
        BarView bar = new BarView(this, UI.INDIGO_SOFT, UI.INDIGO);
        bar.set(PracticeSet.mastery(pool, p), UI.INDIGO);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, UI.dp(this, 8));
        bl.topMargin = UI.dp(this, 8);
        mastery.addView(bar, bl);
        UI.add(body, mastery, 18);
        bar.grow(.4f, 400, 1200);

        final ArrayList<String> wrongIds = new ArrayList<>();
        for (int k = 0; k < set.size(); k++) if (results[k] == 'w') wrongIds.add(set.get(k).id);
        int wrong = wrongIds.size();
        String note = wrong == 0
                ? "सभी सही! ऐसे ही जारी रखें।"
                : wrong + " प्रश्न रिवीजन में जोड़े गए। ये कल, फिर 3, 7 और 21 दिन बाद दोबारा आएँगे — हर बार सही होने पर अगली सीढ़ी।";
        LinearLayout noteCard = UI.card(this, 14);
        UI.pad(noteCard, 14, 12, 14, 12);
        noteCard.addView(UI.lines(UI.text(this, note, 14, UI.nt(0xFF3E3A34), UI.REG), 1.3f));
        if (avgSec > 75) {
            UI.add(noteCard, UI.lines(UI.text(this, "गति सुझाव: परीक्षा में औसतन 72 सेकंड/प्रश्न मिलते हैं — अगला सेट टाइम्ड मोड में हल करें।", 13, UI.SAFFRON_INK, UI.SEMI), 1.3f), 8);
        }
        UI.add(body, noteCard, 18);
        if (!wrongIds.isEmpty() && mode != PracticeSet.Mode.WRONG_ONLY) {
            TextView retryWrong = UI.outlineButton(this, wrong + " ग़लत प्रश्न अभी दोबारा करें", UI.WRONG_INK);
            retryWrong.setBackground(UI.press(this, UI.outline(this, UI.CARD, 14, UI.WRONG, 1.5f), 14));
            retryWrong.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Nav.practice(PracticeActivity.this, null, null, null, wrongIds.toArray(new String[0]),
                            "ग़लत प्रश्नों का अभ्यास");
                }
            });
            UI.add(body, retryWrong, 12);
        }
        if (timed) UI.add(body, review(), 18);

        View fill = new View(this);
        body.addView(fill, new LinearLayout.LayoutParams(1, 0, 1));
        final int left = left().size();
        String again = timed ? PracticeSet.TIMED_SIZE + " प्रश्न और"
                : mode == PracticeSet.Mode.QUICK ? PracticeSet.QUICK_SIZE + " प्रश्न और"
                : left > 0 ? "अगले प्रश्न · " + left + " बाकी" : "सभी प्रश्न दोबारा करें";
        TextView more = UI.button(this, again, UI.INDIGO, UI.CARD);
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (left == 0) {
                    served.clear();
                }
                chooseSet();
            }
        });
        UI.add(body, more, 18);
        TextView home = UI.outlineButton(this, "होम पर जाएँ", UI.INK);
        home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent h = Nav.intent(PracticeActivity.this, "HomeActivity");
                h.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                Nav.open(PracticeActivity.this, h);
                finish();
            }
        });
        UI.add(body, home, 10);
        boolean isOnce = getIntent().getStringArrayExtra("ids") != null || mode == PracticeSet.Mode.WRONG_ONLY;
        if (isOnce && left == 0) more.setVisibility(View.GONE);

        setScreen(body, -1, true);
        Anim.rise(head, 0);
        Anim.rise(tiles, 150);
        Anim.rise(mastery, 300);
        Anim.rise(noteCard, 450);
    }

    /** Timed mode summary: wrong/skipped questions first, then correct ones, each with its explanation. */
    private View review() {
        LinearLayout box = UI.card(this, 14);
        UI.pad(box, 14, 12, 14, 12);
        UI.add(box, UI.text(this, "उत्तर और व्याख्या (ग़लत पहले)", 15, UI.INK, UI.BOLD), 0);
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < set.size(); k++) {
                Question q = set.get(k);
                boolean isRight = picks[k] == q.answerIndex;
                if ((pass == 0) == isRight) continue;
                UI.add(box, UI.divider(this, UI.LINE_SOFT), 10);
                UI.add(box, UI.ellipsize(UI.lines(UI.text(this, (k + 1) + ". " + q.question, 14, UI.INK, UI.SEMI), 1.25f), 3), 10);
                String yours = picks[k] < 0 ? "छोड़ा" : "आपका: " + LETTERS.charAt(picks[k]) + (isRight ? " ✓" : " ✗");
                int color = picks[k] < 0 ? UI.MUTED : isRight ? UI.CORRECT_INK : UI.WRONG_INK;
                UI.add(box, UI.text(this, yours + " · सही: " + LETTERS.charAt(q.answerIndex) + " — " + q.answerText, 13, color, UI.BOLD), 4);
                if (!q.explanation.isEmpty()) UI.add(box, UI.lines(UI.text(this, q.explanation, 13, UI.BODY, UI.REG), 1.25f), 4);
            }
        }
        return box;
    }

    private TextView tile(LinearLayout parent, String value, String label, int bg, int valueColor, int labelColor, boolean border) {
        LinearLayout t = UI.col(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setBackground(border ? UI.outline(this, bg, 14, UI.LINE, 1) : UI.rr(this, bg, 14));
        UI.pad(t, 10, 10, 10, 10);
        TextView v = UI.text(this, value, 22, valueColor, UI.BOLD);
        v.setGravity(Gravity.CENTER);
        t.addView(v);
        TextView l = UI.text(this, label, 12, labelColor, UI.REG);
        l.setGravity(Gravity.CENTER);
        t.addView(l);
        LinearLayout.LayoutParams lp = UI.lpW(1);
        if (parent.getChildCount() > 0) lp.leftMargin = UI.dp(this, 10);
        parent.addView(t, lp);
        return v;
    }

    private void showEmpty() {
        LinearLayout body = UI.col(this);
        UI.pad(body, 22, 60, 22, 22);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView et = UI.text(this, mode == PracticeSet.Mode.WRONG_ONLY ? "आज कोई ग़लती दोहरानी नहीं" : "अभी कोई प्रश्न नहीं", 22, UI.INK, UI.BOLD);
        et.setGravity(Gravity.CENTER);
        UI.add(body, et, 0);
        TextView msg = UI.lines(UI.text(this, mode == PracticeSet.Mode.WRONG_ONLY
                ? "जो ग़लतियाँ आज लौटनी थीं, वे हो गईं। नया अभ्यास करें।"
                : "इस टॉपिक के सभी प्रश्न अभी उपलब्ध नहीं हैं — मॉक के प्रश्न मॉक देने के बाद खुलते हैं।", 15, UI.INK2, UI.REG), 1.3f);
        msg.setGravity(Gravity.CENTER);
        UI.add(body, msg, 10);
        TextView back = UI.outlineButton(this, "वापस", UI.INK);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        UI.add(body, back, 24);
        setScreen(body, -1, false);
    }
}
