package com.cetabhyas.ui.screen;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.ui.Anim;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.TabBar;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.RingView;
import com.cetabhyas.ui.widget.TickView;

/** Home (board 1). Temporary UI-kit demo until Task 8 builds the real screen. */
public class HomeActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout body = screen(TabBar.HOME);
        UI.add(body, UI.text(this, "नमस्ते, चलो शुरू करें", 26, UI.INK, UI.BOLD), 0);
        final RingView ring = new RingView(this, UI.INDIGO_SOFT, UI.INDIGO, 9);
        UI.add(body, ring, 14);
        ring.getLayoutParams().width = UI.dp(this, 84);
        ring.getLayoutParams().height = UI.dp(this, 84);
        ring.setProgress(.6f, true);
        LinearLayout chips = UI.row(this);
        UI.add(chips, UI.chip(this, "सभी", true), 0);
        UI.add(chips, UI.chip(this, "राजस्थान", false), 8);
        UI.add(body, chips, 14);
        final TextView shake = UI.button(this, "हिलाएँ", UI.INDIGO, UI.CARD);
        UI.add(body, shake, 14);
        shake.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Anim.shake(v);
            }
        });
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(UI.rr(this, UI.CORRECT, 14));
        final TickView tick = new TickView(this, UI.CARD);
        circle.addView(tick, new FrameLayout.LayoutParams(UI.dp(this, 16), UI.dp(this, 16), Gravity.CENTER));
        circle.setLayoutParams(new LinearLayout.LayoutParams(UI.dp(this, 28), UI.dp(this, 28)));
        UI.add(body, circle, 14);
        circle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tick.play();
                Anim.pop(v);
            }
        });
    }
}
