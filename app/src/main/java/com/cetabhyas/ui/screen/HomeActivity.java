package com.cetabhyas.ui.screen;

import android.content.Intent;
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
import com.cetabhyas.data.NotesIndex;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.Plan;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.exam.RevisionDeck;
import com.cetabhyas.exam.Stats;
import com.cetabhyas.exam.StudyGuide;
import com.cetabhyas.exam.Weakest;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.Anim;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.TabBar;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.RingView;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Home, "आज" (board 1): countdown and phases, what to study next, today's goal ring and today's plan. */
public class HomeActivity extends BaseActivity {
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.HOME, true);
        com.cetabhyas.alarm.Reminder.ensureChannel(this);
        // First open (or first after the colour-theme update): let the learner pick a colour once.
        if (state == null && !progress().themeAsked) startActivity(new android.content.Intent(this, ThemePickActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        body.removeAllViews();
        Progress p = progress();
        Bank bank = BankStore.get(this);
        Plan.syncAutoGoal(p, bank.all().size());
        long now = System.currentTimeMillis();
        LocalDate today = LocalDate.ofEpochDay(p.epochDay(now));
        int goal = Plan.todayGoal(p.goal);
        Progress.Day day = p.today(now);
        int streak = p.streak(today.toEpochDay());

        // Header: date, greeting, streak
        LinearLayout head = UI.row(this);
        LinearLayout hl = UI.col(this);
        hl.addView(UI.text(this, UI.hindiDate(today), 13, UI.MUTED, UI.SEMI));
        hl.addView(UI.lines(UI.text(this, "नमस्ते, चलो शुरू करें", 26, UI.INK, UI.BOLD), 1.05f));
        head.addView(hl, UI.lpW(1));
        TextView badge = UI.text(this, String.valueOf(streak), 16, UI.SAFFRON_INK, UI.BOLD);
        android.graphics.drawable.Drawable flame = getDrawable(R.drawable.ic_flame).mutate();
        flame.setTint(UI.SAFFRON);
        flame.setBounds(0, 0, UI.dp(this, 18), UI.dp(this, 18));
        badge.setCompoundDrawables(flame, null, null, null);
        badge.setCompoundDrawablePadding(UI.dp(this, 4));
        badge.setGravity(Gravity.CENTER_VERTICAL);
        badge.setBackground(UI.rr(this, UI.SAFFRON_BG, 999));
        UI.pad(badge, 9, 6, 12, 6);
        badge.setContentDescription("स्ट्रीक " + streak + " दिन");
        head.addView(badge);
        UI.add(body, head, 0);

        // Exam card
        LinearLayout exam = UI.col(this);
        exam.setBackground(UI.rr(this, UI.NAVY, 18));
        UI.pad(exam, 18, 14, 18, 12);
        exam.addView(UI.text(this, "CET स्नातक स्तर · 16–18 जनवरी 2027", 13, UI.NAVY_SOFT, UI.SEMI));
        int left = Plan.daysLeft(today);
        String big = left > 0 ? left + " दिन बाकी" : today.isAfter(Plan.EXAM.plusDays(2)) ? "परीक्षा हो चुकी" : "परीक्षा का समय — शुभकामनाएँ!";
        exam.addView(UI.lines(UI.text(this, big, 22, UI.ON_NAVY, UI.BOLD), 1.1f));
        exam.addView(UI.text(this, "सिलेबस कवर: " + Weakest.coverage(bank, p) + "% · मॉक दिए: " + p.mocksDone() + " / " + bank.mockPapers().size(), 13, UI.NAVY_SOFT, UI.REG));
        exam.addView(phaseStrip(today), phaseLp(12));
        exam.addView(phaseLabels(today), phaseLp(5));
        exam.setContentDescription(left + " दिन का प्लान: चरण " + Plan.phase(today) + " चल रहा है");
        UI.add(body, exam, 14);

        // Today's plan
        LinearLayout plan = UI.card(this, 18);
        UI.pad(plan, 6, 8, 6, 8);
        TextView ph = UI.text(this, "आज का प्लान", 13, UI.MUTED, UI.BOLD);
        ph.setLetterSpacing(.02f);
        UI.pad(ph, 14, 6, 14, 2);
        plan.addView(ph);
        int cards = RevisionDeck.today(bank, p, now).size() + RevisionDeck.wrongMcqsDue(bank, p, now);
        if (cards > 0) {
            plan.addView(task(R.drawable.ic_redo, UI.SAFFRON_BG, UI.SAFFRON_ICON, cards + " प्रश्न दोहराने हैं",
                    "पिछली ग़लतियाँ और PYQ कार्ड · ~" + Math.max(1, Math.round(cards * .4f)) + " मिनट", "पहले", new Runnable() {
                        @Override
                        public void run() {
                            Nav.open(HomeActivity.this, "RevisionActivity");
                        }
                    }));
        } else {
            plan.addView(task(R.drawable.ic_redo, UI.SAFFRON_BG, UI.SAFFRON_ICON, "आज दोहराने को कुछ नहीं",
                    "ग़लत उत्तर अगले दिन यहाँ लौटते हैं", null, null));
        }
        final String[] weak = Weakest.topic(bank, p, 5);
        if (weak != null) {
            plan.addView(task(R.drawable.ic_warn, UI.WRONG_BG, UI.WRONG, "कमज़ोर टॉपिक: " + weak[1],
                    Subjects.label(weak[0]) + " · " + weak[2] + " सही · " + weak[3] + " प्रश्न", null, new Runnable() {
                        @Override
                        public void run() {
                            Nav.practice(HomeActivity.this, weak[0], weak[1], PracticeSet.Mode.NEW_FIRST.name(), null, null);
                        }
                    }));
        } else {
            plan.addView(task(R.drawable.ic_warn, UI.WRONG_BG, UI.WRONG, "कमज़ोर टॉपिक",
                    "किसी टॉपिक में 5 प्रश्न करने पर यहाँ दिखेगा", null, new Runnable() {
                        @Override
                        public void run() {
                            Nav.open(HomeActivity.this, "SubjectsActivity");
                        }
                    }));
        }
        Set<Integer> done = new HashSet<>();
        for (Map.Entry<Integer, com.cetabhyas.exam.MockSession> e : p.mocks.entrySet()) if (e.getValue().submitted) done.add(e.getKey());
        Plan.MockDay next = Plan.nextMock(bank.mockPapers(), done, today);
        if (next != null) {
            String mode = "omr".equals(p.mockMode) ? "OMR मोड" : "ऐप मोड";
            plan.addView(task(R.drawable.ic_clock, UI.INDIGO_SOFT, UI.INDIGO, String.format(java.util.Locale.US, "मॉक टेस्ट %02d", next.paper),
                    UI.hindiDate(next.date) + " · " + mode + " · 3 घंटे + 10 मिनट", null, new Runnable() {
                        @Override
                        public void run() {
                            Nav.open(HomeActivity.this, "MocksActivity");
                        }
                    }));
        }
        plan.addView(task(R.drawable.ic_bars, UI.CORRECT_BG, UI.CORRECT, "सभी विषयों की तैयारी", "हर विषय कितना हुआ, कहाँ कमज़ोर हैं", null, new Runnable() {
            @Override
            public void run() {
                Nav.open(HomeActivity.this, "ProgressActivity");
            }
        }));
        UI.add(body, plan, 14);

        // What to study next
        View guide = nextStep(bank, p);
        UI.add(body, guide, 14);

        // Goal card
        LinearLayout goalCard = UI.card(this, 18);
        UI.pad(goalCard, 18, 16, 18, 16);
        LinearLayout gr = UI.row(this);
        FrameLayout ringBox = new FrameLayout(this);
        RingView ring = new RingView(this, UI.INDIGO_SOFT, UI.INDIGO, 9);
        ringBox.addView(ring, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout mid = UI.col(this);
        mid.setGravity(Gravity.CENTER);
        TextView doneN = UI.text(this, String.valueOf(day.done), 22, UI.INK, UI.BOLD);
        UI.lines(doneN, 1.3f);
        mid.addView(doneN, new LinearLayout.LayoutParams(-2, -2));
        mid.addView(UI.lines(UI.text(this, "/ " + goal, 12, UI.MUTED, UI.REG), 1.3f), new LinearLayout.LayoutParams(-2, -2));
        ringBox.addView(mid, new FrameLayout.LayoutParams(-1, -1));
        gr.addView(ringBox, new LinearLayout.LayoutParams(UI.dp(this, 84), UI.dp(this, 84)));
        ring.setProgress(day.done / (float) goal, true);
        LinearLayout gt = UI.col(this);
        gt.addView(UI.text(this, "आज का लक्ष्य", 17, UI.INK, UI.BOLD));
        int need = goal - day.done;
        String line = need > 0
                ? need + " प्रश्न और, फिर स्ट्रीक " + p.streakIfTodayMet(today.toEpochDay()) + " दिन की हो जाएगी।"
                : "आज का लक्ष्य पूरा! स्ट्रीक " + streak + " दिन की।";
        gt.addView(UI.lines(UI.text(this, line, 14, UI.INK2, UI.REG), 1.2f));
        LinearLayout stats = UI.row(this);
        stats.addView(stat("+" + day.xp, " XP"));
        UI.add(stats, stat(Stats.accuracy(day.right, day.answered()), " सही"), 12);
        UI.add(stats, stat(String.valueOf(day.minutes()), " मिनट"), 12);
        LinearLayout.LayoutParams sl = UI.matchWrap();
        sl.topMargin = UI.dp(this, 4);
        gt.addView(stats, sl);
        LinearLayout.LayoutParams gl = UI.lpW(1);
        gl.leftMargin = UI.dp(this, 16);
        gr.addView(gt, gl);
        goalCard.addView(gr);
        UI.add(body, goalCard, 14);

        Anim.stagger(80, exam, plan, guide, goalCard);
    }

    private TextView stat(String value, String label) {
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder();
        b.append(value);
        b.setSpan(new android.text.style.ForegroundColorSpan(UI.INK), 0, value.length(), 0);
        b.setSpan(com.cetabhyas.ui.UI.boldSpan(), 0, value.length(), 0);
        b.append(label);
        return UI.text(this, b, 13, UI.INK2, UI.REG);
    }

    private static final int[] PHASE_WEIGHTS = {15, 11, 7};

    private LinearLayout.LayoutParams phaseLp(float top) {
        LinearLayout.LayoutParams lp = UI.matchWrap();
        lp.topMargin = UI.dp(this, top);
        return lp;
    }

    private View phaseStrip(LocalDate today) {
        LinearLayout strip = UI.row(this);
        int current = Plan.phase(today);
        float frac = Plan.phaseFraction(today);
        for (int k = 1; k <= 3; k++) {
            FrameLayout seg = new FrameLayout(this);
            seg.setBackground(UI.rr(this, UI.NAVY_TRACK, 3));
            seg.setClipToOutline(true);
            float fill = k < current ? 1f : k == current ? frac : 0f;
            if (fill > 0) {
                View f = new View(this);
                f.setBackgroundColor(UI.ON_NAVY);
                seg.addView(f, new FrameLayout.LayoutParams(0, -1));
                final View fv = f;
                final float ff = fill;
                seg.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                        int w = Math.round((r - l) * ff);
                        if (fv.getLayoutParams().width != w) {
                            fv.getLayoutParams().width = w;
                            fv.post(new Runnable() {
                                @Override
                                public void run() {
                                    fv.requestLayout();
                                }
                            });
                        }
                    }
                });
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UI.dp(this, 6), PHASE_WEIGHTS[k - 1]);
            if (k > 1) lp.leftMargin = UI.dp(this, 4);
            strip.addView(seg, lp);
        }
        return strip;
    }

    private View phaseLabels(LocalDate today) {
        LinearLayout labels = UI.row(this);
        labels.setGravity(Gravity.TOP);
        int current = Plan.phase(today);
        for (int k = 1; k <= 3; k++) {
            boolean on = k == current;
            TextView t = UI.lines(UI.text(this, Plan.PHASES[k - 1][0] + "\n" + Plan.PHASES[k - 1][1], 11,
                    on ? UI.ON_NAVY : UI.NAVY_SOFT, on ? UI.BOLD : UI.REG), 1.0f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, PHASE_WEIGHTS[k - 1]);
            if (k > 1) lp.leftMargin = UI.dp(this, 4);
            labels.addView(t, lp);
        }
        return labels;
    }

    /**
     * "अब क्या पढ़ें": the study guide's first step as the main button (read the next chapter, or practise the
     * least-done topic of the subject with the most exam questions left), two more as small rows, and "जारी रखें" for
     * the chapter or topic opened last, unless it is already one of those.
     */
    private View nextStep(Bank bank, Progress p) {
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 12);
        if (p.attempts.isEmpty() && p.revision.isEmpty()) {
            TextView startCue = UI.tag(this, "यहीं से शुरू करें — पहला अभ्यास 2 मिनट में", UI.INDIGO_SOFT, UI.INDIGO);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            cl.bottomMargin = UI.dp(this, 8);
            card.addView(startCue, cl);
        }
        card.addView(UI.text(this, "अब क्या पढ़ें", 17, UI.INK, UI.BOLD));
        card.addView(UI.lines(UI.text(this, "परीक्षा में ज़्यादा प्रश्नों वाले और कम तैयार विषय पहले", 13, UI.MUTED, UI.REG), 1.2f));
        List<StudyGuide.Step> steps = StudyGuide.next(bank, p, NotesIndex.get(this), 3);
        if (steps.isEmpty()) {
            UI.add(card, UI.lines(UI.text(this, "सब विषयों के सभी प्रश्न हो चुके — अब मॉक और रिवीजन पर ध्यान दें।", 15, UI.INK2, UI.REG), 1.3f), 10);
            return card;
        }
        UI.add(card, mainStep(steps.get(0)), 12);
        for (int k = 1; k < steps.size(); k++) UI.add(card, smallStep(steps.get(k)), k == 1 ? 8 : 0);
        final StudyGuide.Resume r = StudyGuide.resume(bank, p, NotesIndex.get(this), steps);
        if (r != null) {
            String sub = r.chapter != null
                    ? Subjects.label(r.subject) + " · अध्याय " + r.chapter.no + ": " + r.chapter.title + " · " + r.left + "% पढ़ा"
                    : Subjects.label(r.subject) + (r.topic.isEmpty() ? "" : " · " + r.topic) + " · " + r.left + " प्रश्न बाकी";
            View cont = task(R.drawable.ic_play, UI.HOVER, UI.INK2, r.chapter != null ? "पढ़ना जारी रखें" : "अभ्यास जारी रखें", sub, null, new Runnable() {
                @Override
                public void run() {
                    if (r.chapter != null) Nav.chapter(HomeActivity.this, r.chapter.key);
                    else Nav.practice(HomeActivity.this, r.subject, r.topic.isEmpty() ? null : r.topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                }
            });
            UI.pad(cont, 0, 10, 0, 6);
            card.addView(cont);
        }
        return card;
    }

    private static String what(StudyGuide.Step s) {
        return s.chapter != null ? "पहले पढ़ें" : "अभ्यास करें";
    }

    private static String title(StudyGuide.Step s) {
        String subject = Subjects.label(s.subject);
        return s.chapter != null ? subject + " · अध्याय " + s.chapter.no + ": " + s.chapter.title : subject + " · " + s.topic;
    }

    private static String why(StudyGuide.Step s) {
        String then = s.chapter != null
                ? (s.questions > 0 ? "फिर इसके " + s.questions + " प्रश्न" : "फिर अगला अध्याय")
                : s.questions + " प्रश्न";
        return then + " · परीक्षा में ~" + s.state.share + " प्रश्न · " + s.state.seenPercent() + "% हुआ";
    }

    private void go(StudyGuide.Step s) {
        if (s.chapter != null) Nav.chapter(this, s.chapter.key);
        else Nav.practice(this, s.subject, s.topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
    }

    private View mainStep(final StudyGuide.Step s) {
        LinearLayout b = UI.row(this);
        b.setBackground(UI.press(this, UI.rr(this, UI.INDIGO, 14), 14));
        UI.pad(b, 16, 12, 14, 12);
        b.setMinimumHeight(UI.dp(this, 56));
        b.addView(UI.iconTile(this, s.chapter != null ? R.drawable.ic_book : R.drawable.ic_pen, UI.dark ? 0x1F000000 : 0x33FFFFFF, UI.CARD));
        LinearLayout tx = UI.col(this);
        tx.addView(UI.text(this, what(s) + " · सुझाव", 12, UI.INDIGO_ON, UI.SEMI));
        tx.addView(UI.ellipsize(UI.lines(UI.text(this, title(s), 16, UI.CARD, UI.BOLD), 1.2f), 2));
        tx.addView(UI.ellipsize(UI.text(this, why(s), 12, UI.INDIGO_ON, UI.REG), 1));
        LinearLayout.LayoutParams txl = UI.lpW(1);
        txl.leftMargin = UI.dp(this, 12);
        b.addView(tx, txl);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22));
        al.leftMargin = UI.dp(this, 10);
        b.addView(UI.icon(this, R.drawable.ic_arrow, UI.CARD, 22), al);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go(s);
            }
        });
        return b;
    }

    private View smallStep(final StudyGuide.Step s) {
        View r = task(s.chapter != null ? R.drawable.ic_book : R.drawable.ic_pen, s.chapter != null ? UI.INDIGO_SOFT : UI.CORRECT_BG,
                s.chapter != null ? UI.INDIGO : UI.CORRECT, title(s), why(s), null, new Runnable() {
            @Override
            public void run() {
                go(s);
            }
        });
        UI.pad(r, 0, 10, 0, 10);
        return r;
    }

    private View task(int icon, int bg, int fg, String title, String sub, String pill, final Runnable go) {
        LinearLayout r = UI.row(this);
        UI.pad(r, 14, 12, 14, 12);
        r.setMinimumHeight(UI.dp(this, 44));
        r.addView(UI.iconTile(this, icon, bg, fg));
        LinearLayout t = UI.col(this);
        t.addView(UI.ellipsize(UI.lines(UI.text(this, title, 15, UI.INK, UI.BOLD), 1.2f), 2));
        t.addView(UI.ellipsize(UI.lines(UI.text(this, sub, 13, UI.MUTED, UI.REG), 1.15f), 2));
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = UI.dp(this, 12);
        r.addView(t, tl);
        if (pill != null) {
            TextView pl = UI.pill(this, pill, 12, UI.SAFFRON_BG, UI.SAFFRON_INK);
            LinearLayout.LayoutParams pll = new LinearLayout.LayoutParams(-2, -2);
            pll.leftMargin = UI.dp(this, 8);
            r.addView(pl, pll);
        }
        if (go != null) {
            r.setBackground(UI.press(this, UI.rr(this, 0, 14), 14));
            r.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    go.run();
                }
            });
        }
        return r;
    }
}
