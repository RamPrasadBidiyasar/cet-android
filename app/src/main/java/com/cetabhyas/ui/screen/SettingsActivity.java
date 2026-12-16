package com.cetabhyas.ui.screen;

import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import com.cetabhyas.R;
import com.cetabhyas.alarm.Reminder;
import com.cetabhyas.exam.Plan;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Shade;
import com.cetabhyas.ui.Themes;
import com.cetabhyas.ui.UI;
import java.util.Locale;

/** Settings, reached from the Progress header: daily goal, light or dark look, reminder, and resetting progress. */
public class SettingsActivity extends BaseActivity {
    private LinearLayout body;
    private TextView blocked;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        body = UI.col(this);
        UI.pad(body, 20, 16, 20, 24);
        setScreen(body, -1, true);
        render();
    }

    private void render() {
        body.removeAllViews();
        final Progress p = progress();
        body.addView(UI.backLink(this, "प्रगति"));
        UI.add(body, UI.text(this, "सेटिंग्स", 26, UI.INK, UI.BOLD), 6);

        // Daily goal
        LinearLayout goal = card("रोज़ का लक्ष्य", "हर दिन इतने प्रश्न पूरे करने पर स्ट्रीक बढ़ती है।");
        LinearLayout stepper = UI.row(this);
        stepper.setGravity(Gravity.CENTER_VERTICAL);
        final TextView value = UI.text(this, Plan.todayGoal(p.goal) + " प्रश्न", 22, UI.INK, UI.BOLD);
        value.setGravity(Gravity.CENTER);
        stepper.addView(step("−", -10, value), new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 48)));
        stepper.addView(value, UI.lpW(1));
        stepper.addView(step("+", 10, value), new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 48)));
        UI.add(goal, stepper, 12);
        UI.add(body, goal, 16);

        // Look
        LinearLayout look = card("रूप और रंग", "गहरा रूप रात में आँखों पर कम ज़ोर डालता है। रंग बदलने पर पूरा ऐप उसी रंग में ढल जाता है।");
        LinearLayout modes = UI.row(this);
        String[][] options = {{Shade.SYSTEM, "फ़ोन जैसा"}, {Shade.LIGHT, "हल्का"}, {Shade.DARK, "गहरा"}};
        for (int k = 0; k < options.length; k++) {
            final String mode = options[k][0];
            TextView chip = UI.chip(this, options[k][1], mode.equals(p.theme));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    progress().theme = mode;
                    if (UI.applyTheme(SettingsActivity.this, mode, progress().colours)) recreate();
                    else render();
                }
            });
            LinearLayout.LayoutParams cl = UI.lpW(1);
            if (k > 0) cl.leftMargin = UI.dp(this, 8);
            modes.addView(chip, cl);
        }
        UI.add(look, modes, 12);
        UI.add(look, UI.text(this, "रंग", 14, UI.INK2, UI.SEMI), 16);
        LinearLayout swatches = UI.row(this);
        for (final Themes.Theme t : Themes.ALL) swatches.addView(swatch(t, t.id.equals(UI.colours)), UI.lpW(1));
        UI.add(look, swatches, 8);
        UI.add(body, look, 16);

        // Reminder
        LinearLayout rem = card("रोज़ याद दिलाएँ", "लक्ष्य पूरा हो चुका हो तो सूचना नहीं आती।");
        LinearLayout row = UI.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(UI.text(this, "सूचना चालू", 15, UI.INK, UI.SEMI), UI.lpW(1));
        final Switch sw = new Switch(this);
        sw.setChecked(p.remind);
        sw.setContentDescription("रोज़ की सूचना");
        row.addView(sw);
        UI.add(rem, row, 12);
        final TextView time = UI.text(this, "", 15, UI.INDIGO, UI.BOLD);
        time.setGravity(Gravity.CENTER_VERTICAL);
        time.setMinHeight(UI.dp(this, 44));
        time.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
        UI.pad(time, 14, 0, 14, 0);
        paintTime(time, p);
        time.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new TimePickerDialog(SettingsActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int h, int m) {
                        p.remindHour = h;
                        p.remindMin = m;
                        changed();
                        paintTime(time, p);
                    }
                }, p.remindHour, p.remindMin, false).show();
            }
        });
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                p.remind = on;
                changed();
                paintBlocked();
                paintTime(time, p);
            }
        });
        UI.add(rem, time, 10);
        blocked = UI.lines(UI.text(this, "", 13, UI.WRONG_INK, UI.SEMI), 1.3f);
        blocked.setBackground(UI.press(this, UI.rr(this, UI.WRONG_BG, 10), 10));
        UI.pad(blocked, 12, 8, 12, 8);
        blocked.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                try {
                    startActivity(i);
                } catch (android.content.ActivityNotFoundException e) {
                    // no settings screen to open
                }
            }
        });
        UI.add(rem, blocked, 10);
        UI.add(body, rem, 12);

        // Reset
        LinearLayout reset = card("प्रगति रीसेट", "सभी उत्तर, रिवीजन, मॉक और स्ट्रीक मिट जाएँगे। लक्ष्य और सूचना की सेटिंग बनी रहेगी।");
        TextView btn = UI.outlineButton(this, "प्रगति रीसेट करें", UI.WRONG_INK);
        btn.setBackground(UI.press(this, UI.outline(this, UI.CARD, 14, UI.dk(0xFFE3B3A4), 1.5f), 14));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmReset();
            }
        });
        UI.add(reset, btn, 12);
        UI.add(body, reset, 12);
    }

    private LinearLayout card(String title, String note) {
        LinearLayout c = UI.card(this, 18);
        UI.pad(c, 16, 14, 16, 14);
        c.addView(UI.text(this, title, 17, UI.INK, UI.BOLD));
        c.addView(UI.lines(UI.text(this, note, 13, UI.MUTED, UI.REG), 1.3f));
        return c;
    }

    private TextView step(String label, final int delta, final TextView value) {
        TextView b = UI.text(this, label, 22, UI.INK, UI.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
        b.setContentDescription(delta > 0 ? "लक्ष्य बढ़ाएँ" : "लक्ष्य घटाएँ");
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Progress p = progress();
                p.goal = Plan.todayGoal(Plan.todayGoal(p.goal) + delta);
                value.setText(p.goal + " प्रश्न");
                Store.save(SettingsActivity.this);
            }
        });
        return b;
    }

    private void paintTime(TextView t, Progress p) {
        int h12 = p.remindHour % 12 == 0 ? 12 : p.remindHour % 12;
        String part = p.remindHour < 12 ? "सुबह" : p.remindHour < 17 ? "दोपहर" : "शाम";
        t.setText(String.format(Locale.US, "समय: %s %d:%02d", part, h12, p.remindMin));
        t.setEnabled(p.remind);
        t.setAlpha(p.remind ? 1f : .45f);
    }

    @Override
    protected void onResume() {
        super.onResume();
        paintBlocked();
    }

    /** Shows the warning while the reminder is on but the phone blocks this app's notifications. */
    private void paintBlocked() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        String note = Reminder.blockedNote(progress().remind, nm == null || nm.areNotificationsEnabled());
        blocked.setText(note == null ? "" : note);
        blocked.setVisibility(note == null ? View.GONE : View.VISIBLE);
    }

    /** One colour theme: its main colour as a dot on its own paper, named below; ticked when in use. */
    private View swatch(final Themes.Theme t, boolean on) {
        int[] c = UI.swatch(t.id);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        UI.pad(col, 0, 6, 0, 6);
        FrameLayout ring = new FrameLayout(this);
        ring.setBackground(UI.outline(this, c[0], 999, on ? UI.INK : UI.LINE, on ? 2 : 1));
        View dot = new View(this);
        dot.setBackground(UI.rr(this, c[1], 999));
        FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26), Gravity.CENTER);
        ring.addView(dot, dl);
        if (on) {
            ImageView tick = new ImageView(this);
            tick.setImageResource(R.drawable.ic_tick);
            tick.setColorFilter(UI.dark ? c[0] : 0xFFFFFFFF);
            ring.addView(tick, new FrameLayout.LayoutParams(UI.dp(this, 16), UI.dp(this, 16), Gravity.CENTER));
        }
        col.addView(ring, new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44)));
        TextView name = UI.text(this, t.name, 13, on ? UI.INK : UI.MUTED, on ? UI.SEMI : UI.REG);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-2, -2);
        nl.topMargin = UI.dp(this, 4);
        col.addView(name, nl);
        col.setContentDescription(t.name + " रंग" + (on ? ", चुना हुआ" : ""));
        col.setBackground(UI.press(this, null, 12));
        col.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                progress().colours = t.id;
                if (UI.applyTheme(SettingsActivity.this, progress().theme, t.id)) recreate();
            }
        });
        return col;
    }

    private void changed() {
        Store.save(this);
        Reminder.schedule(this);
    }

    private void confirmReset() {
        AlertDialog dialog = new AlertDialog.Builder(this, UI.dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("सारी प्रगति मिटाएँ?")
                .setMessage("यह वापस नहीं होगा। सभी उत्तर, रिवीजन कार्ड, मॉक और स्ट्रीक हट जाएँगे।")
                .setNegativeButton("रहने दें", null)
                .setPositiveButton("हाँ, मिटाएँ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Store.reset(SettingsActivity.this);
                        Reminder.schedule(SettingsActivity.this);
                        Toast.makeText(SettingsActivity.this, "प्रगति रीसेट हो गई", Toast.LENGTH_SHORT).show();
                        render();
                    }
                })
                .show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(UI.WRONG);
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(UI.INDIGO);
    }
}
