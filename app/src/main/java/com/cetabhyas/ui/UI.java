package com.cetabhyas.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.R;

/** Colours, type and small view builders taken from the design canvas. */
public final class UI {
    private UI() {}

    // Surfaces and lines
    public static final int PAPER = 0xFFF7F4EE, CARD = 0xFFFFFFFF, LINE = 0xFFE7E1D6, LINE_OPT = 0xFFE2DBCE,
            LINE_SOFT = 0xFFEFEAE1, DIVIDER = 0xFFECE6DA, BTN_LINE = 0xFFD9D2C4, HOVER = 0xFFF4F0E8, CHIP_BG = 0xFFEFEAE1;
    // Text
    public static final int INK = 0xFF1C1B19, INK2 = 0xFF5C574F, MUTED = 0xFF6B655C, BODY = 0xFF2E2B27,
            DISABLED_BG = 0xFFE4DFD4, DISABLED_INK = 0xFF8A8478;
    // Brand
    public static final int INDIGO = 0xFF3B3FB6, INDIGO_DARK = 0xFF2A2E8F, INDIGO_SOFT = 0xFFECE8F9, INDIGO_BG = 0xFFF3F2FD,
            INDIGO_ON = 0xFFD6D8FA, NAVY = 0xFF1F2156, NAVY_TRACK = 0xFF34377A, NAVY_SOFT = 0xFFC9CBF2;
    // Feedback
    public static final int CORRECT = 0xFF1F7A4D, CORRECT_BG = 0xFFE3F3EA, CORRECT_INK = 0xFF17603C,
            WRONG = 0xFFB83A1E, WRONG_BG = 0xFFFBE8E2, WRONG_INK = 0xFF9A2F17, WRONG_SEG = 0xFFC2502C,
            SAFFRON = 0xFFE8860C, SAFFRON_BG = 0xFFFFF4E5, SAFFRON_INK = 0xFF9A4A06, SAFFRON_ICON = 0xFFB45309,
            WEAK = 0xFFD0612F, SKIPPED = 0xFFB8B0A2;

    public static Typeface REG = Typeface.DEFAULT, SEMI = Typeface.DEFAULT_BOLD, BOLD = Typeface.DEFAULT_BOLD;
    private static boolean loaded;

    public static void load(Context c) {
        if (loaded) return;
        REG = c.getResources().getFont(R.font.mukta_regular);
        SEMI = c.getResources().getFont(R.font.mukta_semibold);
        BOLD = c.getResources().getFont(R.font.mukta_bold);
        loaded = true;
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(true);
        return t;
    }

    /** A line height multiplier, as in the canvas's line-height values. */
    public static TextView lines(TextView t, float mult) {
        t.setLineSpacing(0, mult);
        return t;
    }

    public static TextView ellipsize(TextView t, int maxLines) {
        t.setMaxLines(maxLines);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    public static GradientDrawable rr(Context c, int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable outline(Context c, int fill, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable g = rr(c, fill, radiusDp);
        g.setStroke(Math.max(1, Math.round(dp(c, strokeDp * 10) / 10f)), stroke);
        return g;
    }

    /** Ripple on top of a background, for anything tappable. */
    public static Drawable press(Context c, Drawable bg, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(0x14000000), bg, rr(c, 0xFF000000, radiusDp));
    }

    public static void pressable(View v, float radiusDp) {
        Context c = v.getContext();
        v.setBackground(press(c, v.getBackground() == null ? rr(c, 0x00000000, radiusDp) : v.getBackground(), radiusDp));
        v.setClickable(true);
        v.setFocusable(true);
    }

    public static void pad(View v, float l, float t, float r, float b) {
        Context c = v.getContext();
        v.setPadding(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpW(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    public static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** Adds {@code child} below the previous child with a gap, as CSS flex gap does. */
    public static void add(LinearLayout parent, View child, float gapDp) {
        LinearLayout.LayoutParams p = child.getLayoutParams() instanceof LinearLayout.LayoutParams
                ? (LinearLayout.LayoutParams) child.getLayoutParams() : matchWrap();
        if (parent.getChildCount() > 0) {
            int g = dp(parent.getContext(), gapDp);
            if (parent.getOrientation() == LinearLayout.VERTICAL) p.topMargin = g; else p.leftMargin = g;
        }
        parent.addView(child, p);
    }

    /** White card with the canvas border (1px #E7E1D6). */
    public static LinearLayout card(Context c, float radiusDp) {
        LinearLayout l = col(c);
        l.setBackground(outline(c, CARD, radiusDp, LINE, 1));
        return l;
    }

    public static ImageView icon(Context c, int res, int color, float sizeDp) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(color));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return i;
    }

    /** Rounded square icon tile, as in the Home plan list (36dp, radius 10). */
    public static FrameLayout iconTile(Context c, int res, int bg, int fg) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(rr(c, bg, 10));
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(fg));
        f.addView(i, new FrameLayout.LayoutParams(dp(c, 18), dp(c, 18), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 36), dp(c, 36)));
        return f;
    }

    /** Small rounded label (6dp radius), e.g. the format tag above a question. */
    public static TextView tag(Context c, CharSequence s, int bg, int fg) {
        TextView t = text(c, s, 12, fg, BOLD);
        t.setBackground(rr(c, bg, 6));
        pad(t, 8, 1, 8, 1);
        return t;
    }

    /** Pill (999 radius) label. */
    public static TextView pill(Context c, CharSequence s, float sp, int bg, int fg) {
        TextView t = text(c, s, sp, fg, BOLD);
        t.setBackground(rr(c, bg, 999));
        pad(t, 8, 2, 8, 2);
        return t;
    }

    /** Filter chip (.chip on the Subjects and Notes boards): 13px 600, 34 tall, ink when on. */
    public static TextView chip(Context c, CharSequence s, boolean on) {
        TextView t = text(c, s, 13, on ? CARD : 0xFF3E3A34, SEMI);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 34));
        t.setBackground(press(c, on ? rr(c, INK, 999) : outline(c, CARD, 999, 0xFFE0D9CC, 1), 999));
        pad(t, 12, 0, 12, 0);
        return t;
    }

    /** Back link as on the Topic board: chevron and label in indigo, 15sp semibold. */
    public static TextView backLink(final android.app.Activity a, CharSequence label) {
        TextView t = text(a, label, 15, INDIGO, SEMI);
        Drawable d = a.getDrawable(R.drawable.ic_back).mutate();
        int s = dp(a, 20);
        d.setBounds(0, 0, s, s);
        d.setTint(INDIGO);
        t.setCompoundDrawables(d, null, null, null);
        t.setCompoundDrawablePadding(dp(a, 4));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(a, 32));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.finish();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        t.setLayoutParams(lp);
        return t;
    }

    /** Screen title with a muted note at the right, bottoms aligned (Subjects, Revision, Mocks boards). */
    public static LinearLayout titleRow(Context c, CharSequence title, CharSequence note) {
        LinearLayout r = row(c);
        r.setGravity(Gravity.BOTTOM);
        r.addView(text(c, title, 26, INK, BOLD), lpW(1));
        if (note != null) r.addView(text(c, note, 13, MUTED, REG));
        return r;
    }

    /** The canvas's 52dp button (.btn): 14 radius, Mukta 700 17px. */
    public static TextView button(Context c, CharSequence s, int bg, int fg) {
        TextView t = text(c, s, 17, fg, BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(press(c, rr(c, bg, 14), 14));
        t.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 52)));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView outlineButton(Context c, CharSequence s, int fg) {
        TextView t = button(c, s, 0, fg);
        t.setBackground(press(c, outline(c, 0x00000000, 14, BTN_LINE, 1.5f), 14));
        return t;
    }

    /** A button label followed by the arrow icon, as on "अगला →". */
    public static void withArrow(TextView t) {
        Drawable d = t.getContext().getDrawable(R.drawable.ic_arrow).mutate();
        int s = dp(t.getContext(), 20);
        d.setBounds(0, 0, s, s);
        d.setTint(t.getCurrentTextColor());
        t.setCompoundDrawables(null, null, d, null);
        t.setCompoundDrawablePadding(dp(t.getContext(), 8));
    }

    public static View space(Context c, float dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, dp), dp(c, dp)));
        return v;
    }

    public static View divider(Context c, int color) {
        View v = new View(c);
        v.setBackgroundColor(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1))));
        return v;
    }

    /** Hindi weekday and date as on Home: "मंगलवार, 15 दिसंबर". */
    public static String hindiDate(java.time.LocalDate d) {
        String[] days = {"सोमवार", "मंगलवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार", "रविवार"};
        String[] months = {"जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"};
        return days[d.getDayOfWeek().getValue() - 1] + ", " + d.getDayOfMonth() + " " + months[d.getMonthValue() - 1];
    }
}
