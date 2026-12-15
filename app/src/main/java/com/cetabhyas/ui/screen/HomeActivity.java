package com.cetabhyas.ui.screen;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;
import com.cetabhyas.R;

/** Home (board 1). For now a placeholder so the skeleton builds. */
public class HomeActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        TextView t = new TextView(this);
        Typeface bold = getResources().getFont(R.font.mukta_bold);
        t.setTypeface(bold);
        t.setText("CET अभ्यास");
        t.setTextSize(28);
        t.setTextColor(0xFF1C1B19);
        t.setGravity(Gravity.CENTER);
        setContentView(t);
    }
}
