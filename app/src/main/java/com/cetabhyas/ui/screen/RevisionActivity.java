package com.cetabhyas.ui.screen;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;

import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.exam.RevisionDeck;
import com.cetabhyas.sched.Ladder;
import com.cetabhyas.sched.Rating;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;
import com.cetabhyas.ui.Anim;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Guide;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.QuestionView;
import com.cetabhyas.ui.TabBar;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.TickView;
import java.util.ArrayList;
import java.util.List;

/**
 * Revision (board 9): the due wrong MCQs come first, as the main card, then the flip cards for PYQ short answers
 * on the 1-3-7-21 ladder.
 */
public class RevisionActivity extends BaseActivity {
    private Bank bank;
    private List<Question> deck = new ArrayList<>();
    private int i, good, rated;
    private boolean flipped, replay;
    private LinearLayout body, stage, rateRow;
    private TextView leftNote, wrongCount, wrongButton;
    private com.cetabhyas.ui.widget.BarView deckBar;
    private FrameLayout flip;
    private View front, back;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        bank = BankStore.get(this);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.REVISION, true);

        UI.add(body, UI.text(this, "रिवीजन", 26, UI.INK, UI.BOLD), 0);

        LinearLayout wrong = UI.card(this, 20);
        UI.pad(wrong, 18, 16, 18, 18);
        wrong.addView(UI.text(this, "पिछली ग़लतियाँ", 13, UI.MUTED, UI.BOLD));
        wrongCount = UI.text(this, "", 30, UI.INDIGO, UI.BOLD);
        UI.add(wrong, wrongCount, 2);
        UI.add(wrong, UI.lines(UI.text(this, "अभ्यास और मॉक में ग़लत हुए प्रश्न, जो आज दोहराने हैं। सही करने पर ये 3, 7 और 21 दिन बाद फिर आते हैं।",
                14, UI.INK2, UI.REG), 1.25f), 4);
        wrongButton = UI.button(this, "", UI.INDIGO, UI.CARD);
        wrongButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.practice(RevisionActivity.this, null, null, PracticeSet.Mode.WRONG_ONLY.name(), null, "पिछली ग़लतियाँ", false, 50);
            }
        });
        UI.add(wrong, wrongButton, 14);
        UI.add(body, wrong, 14);

        LinearLayout cardsHead = UI.row(this);
        cardsHead.setGravity(Gravity.BOTTOM);
        cardsHead.addView(UI.text(this, "फ़्लैशकार्ड (PYQ)", 18, UI.INK, UI.BOLD), UI.lpW(1));
        leftNote = UI.text(this, "", 13, UI.MUTED, UI.REG);
        cardsHead.addView(leftNote);
        UI.add(body, cardsHead, 24);
        Guide.show(this, "revision",
                Guide.step(wrong, "पिछली ग़लतियाँ",
                        "अभ्यास और मॉक में जो प्रश्न ग़लत हुए, वे अपने-आप यहाँ आते हैं। बटन दबाकर उन्हें दोबारा करें।"),
                Guide.step(cardsHead, "फ़्लैशकार्ड",
                        "आज के कार्ड नीचे हैं: पहले मन में उत्तर सोचें, फिर कार्ड पलटें। जो याद न हो, वह 1, 3, 7 और 21 दिन बाद फिर आता है।"));

        deckBar = new com.cetabhyas.ui.widget.BarView(this, UI.LINE_SOFT, UI.INDIGO);
        LinearLayout.LayoutParams dbl = new LinearLayout.LayoutParams(-1, UI.dp(this, 4));
        dbl.topMargin = UI.dp(this, 10);
        body.addView(deckBar, dbl);

        stage = UI.col(this);
        UI.add(body, stage, 12);
        UI.add(body, ladder(), 14);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!replay) {
            deck = RevisionDeck.today(bank, progress(), System.currentTimeMillis());
            i = 0;
            good = 0;
            rated = 0;
        }
        refreshCounts();
        showCard();
    }

    private void refreshCounts() {
        int left = Math.max(0, deck.size() - i);
        leftNote.setText("आज " + left + " बाकी");
        int wrongDue = RevisionDeck.wrongMcqsDue(bank, progress(), System.currentTimeMillis());
        wrongCount.setText(wrongDue + " प्रश्न");
        wrongButton.setText(wrongDue > 0 ? "ग़लतियाँ दोहराएँ →" : "आज कोई ग़लती बाकी नहीं");
        wrongButton.setEnabled(wrongDue > 0);
        wrongButton.setAlpha(wrongDue > 0 ? 1f : .45f);
        if (deckBar != null) deckBar.set(deck.isEmpty() ? 1f : Math.min(1f, i / (float) deck.size()), UI.INDIGO);
    }

    private void showCard() {
        stage.removeAllViews();
        if (i >= deck.size()) {
            showFinished();
            return;
        }
        final Question q = deck.get(i);
        flipped = false;
        flip = new FrameLayout(this);
        flip.setMeasureAllChildren(true); // same height on both sides, so the card does not jump when it turns
        flip.setMinimumHeight(UI.dp(this, 280));
        flip.setCameraDistance(UI.dp(this, 1200) * getResources().getDisplayMetrics().density);
        front = face(q, false);
        back = face(q, true);
        back.setVisibility(View.GONE);
        flip.addView(front, new FrameLayout.LayoutParams(-1, -1));
        flip.addView(back, new FrameLayout.LayoutParams(-1, -1));
        flip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                turn();
            }
        });
        flip.setContentDescription("उत्तर देखें");
        stage.addView(flip, UI.matchWrap());
        Anim.cardIn(flip);

        rateRow = UI.row(this);
        TextView hint = UI.lines(UI.text(this, "पहले मन में उत्तर सोचें, फिर कार्ड पलटें", 13, UI.MUTED, UI.REG), 1.2f);
        hint.setGravity(Gravity.CENTER);
        rateRow.addView(hint, new LinearLayout.LayoutParams(-1, UI.dp(this, 58)));
        rateRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rl = UI.matchWrap();
        rl.topMargin = UI.dp(this, 14);
        stage.addView(rateRow, rl);
    }

    private View face(Question q, boolean isBack) {
        LinearLayout f = UI.col(this);
        UI.pad(f, 20, 20, 20, 20);
        String sub = Subjects.label(q.subjectCode) + " · " + q.topic;
        if (!isBack) {
            f.setBackground(UI.outline(this, UI.CARD, 20, UI.LINE, 1));
            LinearLayout top = UI.row(this);
            top.addView(UI.ellipsize(UI.text(this, sub, 12, UI.MUTED, UI.BOLD), 1), UI.lpW(1));
            top.addView(UI.text(this, (i + 1) + " / " + deck.size(), 12, UI.MUTED, UI.BOLD));
            f.addView(top);
            LinearLayout mid = UI.col(this);
            mid.setGravity(Gravity.CENTER_VERTICAL);
            mid.addView(UI.lines(UI.text(this, q.question, 21, UI.INK, UI.BOLD), 1.3f));
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-1, 0, 1);
            ml.topMargin = UI.dp(this, 14);
            ml.bottomMargin = UI.dp(this, 14);
            f.addView(mid, ml);
            f.addView(UI.ellipsize(UI.text(this, QuestionView.sourceLabel(q), 12, UI.MUTED, UI.REG), 1));
            TextView tap = UI.text(this, "टैप करें — उत्तर देखें", 14, UI.INDIGO, UI.BOLD);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
            tl.gravity = Gravity.CENTER_HORIZONTAL;
            tl.topMargin = UI.dp(this, 10);
            f.addView(tap, tl);
        } else {
            f.setBackground(UI.rr(this, UI.NAVY, 20));
            f.addView(UI.text(this, "उत्तर", 12, UI.NAVY_SOFT, UI.BOLD));
            LinearLayout mid = UI.col(this);
            mid.setGravity(Gravity.CENTER_VERTICAL);
            mid.addView(UI.lines(UI.text(this, q.answerText, 24, UI.ON_NAVY, UI.BOLD), 1.25f));
            TextView qq = UI.lines(UI.text(this, q.question, 14, UI.NAVY_SOFT, UI.REG), 1.35f);
            LinearLayout.LayoutParams ql = UI.matchWrap();
            ql.topMargin = UI.dp(this, 10);
            mid.addView(qq, ql);
            f.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1));
            f.addView(UI.ellipsize(UI.text(this, QuestionView.sourceLabel(q), 12, UI.NAVY_SOFT, UI.REG), 1));
        }
        return f;
    }

    /** Flips the card over .5s (rotateY 180 split in two halves), then shows the rating buttons. */
    private void turn() {
        final boolean toBack = !flipped;
        flipped = toBack;
        if (!Anim.on()) {
            front.setVisibility(toBack ? View.GONE : View.VISIBLE);
            back.setVisibility(toBack ? View.VISIBLE : View.GONE);
        } else {
            flip.animate().rotationY(toBack ? 90 : -90).setDuration(250).setInterpolator(new android.view.animation.AccelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            front.setVisibility(toBack ? View.GONE : View.VISIBLE);
                            back.setVisibility(toBack ? View.VISIBLE : View.GONE);
                            flip.setRotationY(toBack ? -90 : 90);
                            flip.animate().rotationY(0).setDuration(250).setInterpolator(Anim.SOFT).withEndAction(null).start();
                        }
                    }).start();
        }
        if (toBack && rateRow.getChildCount() == 1) showRatings();
    }

    private void showRatings() {
        rateRow.removeAllViews();
        Ladder.Card c = progress().revision.get(deck.get(i).id);
        int g = Ladder.gapDays(c, Rating.GOOD);
        rateRow.addView(rate("😕 भूल गया", "कल फिर", UI.dk(0xFFE3B3A4), UI.WRONG_INK, Rating.AGAIN), UI.lpW(1));
        rateRow.addView(rate("🤔 मुश्किल से", Ladder.HARD_DAYS + " दिन बाद", UI.dk(0xFFEBC78E), UI.dk(0xFF8A4A06), Rating.HARD), gapLp());
        rateRow.addView(rate("😊 याद था", g == 0 ? "पक्का" : g + " दिन बाद", UI.dk(0xFF9ECDB2), UI.CORRECT_INK, Rating.GOOD), gapLp());
        Anim.rise(rateRow, 0);
    }

    private LinearLayout.LayoutParams gapLp() {
        LinearLayout.LayoutParams lp = UI.lpW(1);
        lp.leftMargin = UI.dp(this, 8);
        return lp;
    }

    private View rate(String label, String sub, int border, int color, final Rating r) {
        LinearLayout b = UI.col(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(UI.press(this, UI.outline(this, UI.CARD, 14, border, 1.5f), 14));
        b.setMinimumHeight(UI.dp(this, 62));
        UI.pad(b, 4, 8, 4, 8);
        TextView l = UI.text(this, label, 14, color, UI.BOLD);
        l.setGravity(Gravity.CENTER);
        l.setSingleLine(true);
        b.addView(l, new LinearLayout.LayoutParams(-2, -2));
        TextView sb = UI.text(this, sub, 12, UI.MUTED, UI.SEMI);
        sb.setGravity(Gravity.CENTER);
        b.addView(sb, new LinearLayout.LayoutParams(-2, -2));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rateCard(r);
            }
        });
        return b;
    }

    private void rateCard(Rating r) {
        Question q = deck.get(i);
        if (!replay) {
            Progress p = progress();
            p.rate(q.id, r, System.currentTimeMillis());
            Store.save(this);
        }
        rated++;
        if (r == Rating.GOOD) good++;
        i++;
        refreshCounts();
        showCard();
    }

    private void showFinished() {
        LinearLayout done = UI.col(this);
        done.setGravity(Gravity.CENTER);
        done.setBackground(UI.outline(this, UI.CARD, 20, UI.LINE, 1));
        UI.pad(done, 20, 20, 20, 20);
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(UI.rr(this, UI.CORRECT_BG, 36));
        TickView tick = new TickView(this, UI.CORRECT);
        badge.addView(tick, new FrameLayout.LayoutParams(UI.dp(this, 34), UI.dp(this, 34), Gravity.CENTER));
        done.addView(badge, new LinearLayout.LayoutParams(UI.dp(this, 72), UI.dp(this, 72)));
        Anim.popIn(badge);
        tick.play();
        boolean none = deck.isEmpty();
        TextView title = UI.text(this, none ? "आज कोई कार्ड नहीं" : "आज के कार्ड पूरे", 22, UI.INK, UI.BOLD);
        title.setGravity(Gravity.CENTER);
        UI.add(done, title, 10);
        int wrongDue = RevisionDeck.wrongMcqsDue(bank, progress(), System.currentTimeMillis());
        String wrongLine = wrongDue > 0 ? " बाकी " + wrongDue + " ग़लत MCQ अभ्यास मोड में हैं।" : "";
        String summary = none
                ? "नए कार्ड कल आएँगे।" + wrongLine
                : good + " कार्ड याद थे, " + (rated - good) + " जल्दी लौटेंगे।" + wrongLine;
        TextView s = UI.lines(UI.text(this, summary, 14, UI.INK2, UI.REG), 1.3f);
        s.setGravity(Gravity.CENTER);
        UI.add(done, s, 10);
        final List<Question> more = RevisionDeck.extraNew(bank, progress(), 10);
        if (!more.isEmpty()) {
            TextView moreBtn = UI.button(this, more.size() + " और नए कार्ड", UI.INDIGO, UI.CARD);
            UI.pad(moreBtn, 18, 0, 18, 0);
            moreBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    replay = false;
                    deck = more;
                    i = 0;
                    good = 0;
                    rated = 0;
                    refreshCounts();
                    showCard();
                }
            });
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, UI.dp(this, 46));
            ml.topMargin = UI.dp(this, 16);
            done.addView(moreBtn, ml);
        }
        if (!none) {
            TextView again = UI.text(this, "फिर से दिखाएँ", 15, UI.INK, UI.BOLD);
            again.setGravity(Gravity.CENTER);
            again.setMinHeight(UI.dp(this, 44));
            again.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
            UI.pad(again, 16, 0, 16, 0);
            again.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    replay = true;
                    i = 0;
                    good = 0;
                    rated = 0;
                    refreshCounts();
                    showCard();
                }
            });
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2);
            al.topMargin = UI.dp(this, more.isEmpty() ? 16 : 10);
            done.addView(again, al);
        }
        stage.addView(done, new LinearLayout.LayoutParams(-1, UI.dp(this, 402)));
    }

    private View ladder() {
        LinearLayout box = UI.card(this, 14);
        UI.pad(box, 12, 10, 12, 10);
        box.addView(UI.text(this, "हर ग़लती कब लौटती है", 12, UI.MUTED, UI.BOLD));
        LinearLayout r = UI.row(this);
        String[] steps = {"1 दिन", "3", "7", "21"};
        int[][] colors = {{UI.WRONG_BG, UI.WRONG_INK}, {UI.SAFFRON_BG, UI.dk(0xFF8A4A06)}, {UI.INDIGO_SOFT, UI.INDIGO}, {UI.CORRECT_BG, UI.CORRECT_INK}};
        for (int k = 0; k < steps.length; k++) {
            r.addView(UI.tag(this, steps[k], colors[k][0], colors[k][1]));
            r.addView(arrow());
        }
        r.addView(UI.text(this, "पक्का", 13, UI.CORRECT_INK, UI.BOLD));
        LinearLayout.LayoutParams lp = UI.matchWrap();
        lp.topMargin = UI.dp(this, 6);
        box.addView(r, lp);
        return box;
    }

    private View arrow() {
        TextView a = UI.text(this, "→", 13, UI.nt(0xFFB0A898), UI.BOLD);
        UI.pad(a, 4, 0, 4, 0);
        return a;
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (i >= deck.size()) replay = false;
    }

}
