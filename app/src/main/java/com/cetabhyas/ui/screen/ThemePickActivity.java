package com.cetabhyas.ui.screen;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.R;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Shade;
import com.cetabhyas.ui.ThemeChoice;
import com.cetabhyas.ui.Themes;
import com.cetabhyas.ui.UI;

/**
 * "अपना रंग चुनें", shown once on the first open (and once after the update that added colour themes). A sample of
 * the app recolours live as a swatch is tapped. "यही रखें" keeps the choice; "अभी नहीं" (or back) returns to the
 * original blue, light or dark as the phone is. Either way it never shows again; Settings can still change it.
 */
public class ThemePickActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout body = screen(-1);
        UI.add(body, UI.space(this, 12), 0);
        body.addView(UI.text(this, "अपना रंग चुनें", 28, UI.INK, UI.BOLD));
        UI.add(body, UI.lines(UI.text(this, "जो रंग आँखों को अच्छा लगे, वही चुनें। नीचे का नमूना तुरंत उसी रंग में बदल जाएगा। बाद में सेटिंग में कभी भी बदल सकते हैं।",
                15, UI.INK2, UI.REG), 1.35f), 6);

        UI.add(body, sample(), 18);

        UI.add(body, UI.text(this, "रंग", 14, UI.INK2, UI.SEMI), 18);
        UI.add(body, ThemeChoice.swatches(this), 6);
        UI.add(body, UI.text(this, "रूप", 14, UI.INK2, UI.SEMI), 12);
        UI.add(body, ThemeChoice.modes(this, new Runnable() {
            @Override
            public void run() {
                recreate();
            }
        }), 8);

        TextView keep = UI.button(this, "यही रखें", UI.INDIGO, UI.CARD);
        UI.withArrow(keep);
        keep.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                done(false);
            }
        });
        UI.add(body, keep, 24);
        TextView later = UI.text(this, "अभी नहीं — नीला रंग ही रखें", 15, UI.MUTED, UI.SEMI);
        later.setGravity(Gravity.CENTER);
        later.setMinHeight(UI.dp(this, 48));
        later.setBackground(UI.press(this, null, 12));
        later.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                done(true);
            }
        });
        UI.add(body, later, 6);
    }

    @Override
    public void onBackPressed() {
        done(true);
    }

    /** Marks the question answered; skipping returns to the original look. */
    private void done(boolean skip) {
        Progress p = progress();
        if (skip) {
            p.colours = Themes.INDIGO;
            p.theme = Shade.SYSTEM;
            UI.applyTheme(this, p.theme, p.colours);
        }
        p.themeAsked = true;
        Store.save(this);
        finish();
        overridePendingTransition(0, android.R.anim.fade_out);
    }

    /** A few pieces of the real screens, in the current colours: exam card, suggestion, an answer, the tab bar. */
    private View sample() {
        LinearLayout card = UI.card(this, 20);
        UI.pad(card, 14, 14, 14, 0);

        LinearLayout exam = UI.col(this);
        exam.setBackground(UI.rr(this, UI.NAVY, 16));
        UI.pad(exam, 16, 12, 16, 14);
        exam.addView(UI.text(this, "CET स्नातक स्तर", 12, UI.NAVY_SOFT, UI.REG));
        exam.addView(UI.text(this, "आज का लक्ष्य: 90 प्रश्न", 20, UI.ON_NAVY, UI.BOLD));
        FrameLayout track = new FrameLayout(this);
        track.setBackground(UI.rr(this, UI.NAVY_TRACK, 3));
        View fill = new View(this);
        fill.setBackground(UI.rr(this, UI.ON_NAVY, 3));
        track.addView(fill, new FrameLayout.LayoutParams(UI.dp(this, 90), -1));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, UI.dp(this, 5));
        tl.topMargin = UI.dp(this, 10);
        exam.addView(track, tl);
        card.addView(exam);

        LinearLayout next = UI.row(this);
        next.setGravity(Gravity.CENTER_VERTICAL);
        next.setBackground(UI.rr(this, UI.INDIGO, 14));
        UI.pad(next, 12, 10, 12, 10);
        next.addView(UI.iconTile(this, R.drawable.ic_pen, UI.dark ? 0x1F000000 : 0x33FFFFFF, UI.CARD));
        LinearLayout nt = UI.col(this);
        nt.addView(UI.text(this, "अभ्यास करें · सुझाव", 12, UI.CARD, UI.REG));
        nt.addView(UI.ellipsize(UI.text(this, "राज. इतिहास · राजस्थान का एकीकरण", 15, UI.CARD, UI.BOLD), 1));
        LinearLayout.LayoutParams ntl = UI.lpW(1);
        ntl.leftMargin = UI.dp(this, 10);
        next.addView(nt, ntl);
        UI.add(card, next, 10);

        TextView picked = UI.text(this, "B   went", 15, UI.INK, UI.SEMI);
        picked.setBackground(UI.outline(this, UI.INDIGO_BG, 12, UI.INDIGO, 2));
        UI.pad(picked, 14, 10, 14, 10);
        UI.add(card, picked, 10);
        TextView right = UI.text(this, "सही उत्तर! +10 XP", 14, UI.CORRECT_INK, UI.BOLD);
        right.setBackground(UI.rr(this, UI.CORRECT_BG, 10));
        UI.pad(right, 12, 6, 12, 6);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-2, -2);
        rl.topMargin = UI.dp(this, 8);
        card.addView(right, rl);

        LinearLayout tabs = UI.row(this);
        int[] icons = {R.drawable.ic_home, R.drawable.ic_grid, R.drawable.ic_timer, R.drawable.ic_cycle, R.drawable.ic_bars};
        String[] labels = {"आज", "विषय", "मॉक", "रिवीजन", "प्रगति"};
        for (int i = 0; i < icons.length; i++) {
            int color = i == 0 ? UI.INDIGO : UI.MUTED;
            LinearLayout t = UI.col(this);
            t.setGravity(Gravity.CENTER);
            t.addView(UI.icon(this, icons[i], color, 20));
            t.addView(UI.text(this, labels[i], 11, color, UI.SEMI), new LinearLayout.LayoutParams(-2, -2));
            tabs.addView(t, UI.lpW(1));
        }
        UI.pad(tabs, 0, 8, 0, 8);
        UI.add(card, UI.divider(this, UI.LINE), 12);
        card.addView(tabs);
        return card;
    }
}
