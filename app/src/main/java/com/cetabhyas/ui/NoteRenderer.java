package com.cetabhyas.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import com.cetabhyas.data.NoteParser;
import java.io.InputStream;
import java.util.List;

/** Turns parsed notes blocks into views: Mukta text, coloured callout cards, scrollable tables and diagrams. */
public final class NoteRenderer {
    private static final int TEAL = 0xFF0F766E, TEAL_BG = 0xFFE7F5F2, TEAL_INK = 0xFF0B5C55;
    /** Text size steps for small, normal and large. */
    public static final float[] SCALE = {0.9f, 1f, 1.15f};

    private final Context c;
    private final String assetDir;
    private final float f;
    private final int width;

    /** {@code assetDir} is the chapter's folder under assets ("notes/ind_pol/"); {@code widthPx} the text column width. */
    public NoteRenderer(Context c, String assetDir, int sizeStep, int widthPx) {
        this.c = c;
        this.assetDir = assetDir;
        this.f = SCALE[Math.max(0, Math.min(SCALE.length - 1, sizeStep))];
        this.width = widthPx;
    }

    public void render(List<NoteParser.Block> blocks, LinearLayout into) {
        for (NoteParser.Block b : blocks) {
            View v = block(b);
            if (v == null) continue;
            UI.add(into, v, gapBefore(b));
        }
    }

    private float gapBefore(NoteParser.Block b) {
        if (b.kind == NoteParser.HEADING) return b.level <= 2 ? 26 : 18;
        if (b.kind == NoteParser.CALLOUT || b.kind == NoteParser.TABLE || b.kind == NoteParser.IMAGE || b.kind == NoteParser.TAKEAWAYS) return 16;
        return 12;
    }

    private View block(NoteParser.Block b) {
        switch (b.kind) {
            case NoteParser.HEADING: return b.level == 1 ? null : heading(b);
            case NoteParser.PARA: return para(b.text, UI.BODY);
            case NoteParser.BULLETS: return list(b.items, false, UI.INK2);
            case NoteParser.NUMBERED: return list(b.items, true, UI.INK2);
            case NoteParser.CALLOUT: return callout(b);
            case NoteParser.IMAGE: return image(b);
            case NoteParser.TABLE: return table(b);
            case NoteParser.TAKEAWAYS: return takeaways(b);
            default: return null;
        }
    }

    private View heading(NoteParser.Block b) {
        TextView t = UI.lines(UI.text(c, rich(b.text, b.level == 2 ? UI.INK : UI.INDIGO_DARK), (b.level == 2 ? 20 : 17) * f,
                b.level == 2 ? UI.INK : UI.INDIGO_DARK, UI.BOLD), 1.15f);
        if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return t;
    }

    private TextView para(String s, int color) {
        return UI.lines(UI.text(c, rich(s, color), 16 * f, color, UI.REG), 1.4f);
    }

    private View list(List<String> items, boolean numbered, int markColor) {
        LinearLayout col = UI.col(c);
        for (int k = 0; k < items.size(); k++) {
            LinearLayout r = UI.row(c);
            r.setGravity(Gravity.TOP);
            TextView mark = UI.text(c, numbered ? (k + 1) + "." : "•", 16 * f, markColor, UI.BOLD);
            mark.setMinWidth(UI.dp(c, numbered ? 24 : 16));
            r.addView(mark);
            r.addView(para(items.get(k), UI.BODY), UI.lpW(1));
            UI.add(col, r, k == 0 ? 0 : 6);
        }
        return col;
    }

    private View callout(NoteParser.Block b) {
        int bg, ink, edge;
        String icon;
        switch (b.callout) {
            case NoteParser.IDEA: bg = UI.INDIGO_BG; ink = UI.INDIGO_DARK; edge = UI.INDIGO; icon = "💡"; break;
            case NoteParser.WARN: bg = UI.WRONG_BG; ink = UI.WRONG_INK; edge = UI.WRONG; icon = "⚠️"; break;
            case NoteParser.BEYOND: bg = UI.SAFFRON_BG; ink = UI.SAFFRON_INK; edge = UI.SAFFRON; icon = "➕"; break;
            default: bg = TEAL_BG; ink = TEAL_INK; edge = TEAL; icon = null; break;
        }
        LinearLayout card = box(bg, edge);
        if (!b.title.isEmpty()) card.addView(UI.lines(UI.text(c, rich(icon + " " + b.title, ink), 15 * f, ink, UI.BOLD), 1.2f));
        if (!b.text.isEmpty()) UI.add(card, para(b.text, UI.BODY), b.title.isEmpty() ? 0 : 4);
        return card;
    }

    private View takeaways(NoteParser.Block b) {
        LinearLayout card = box(UI.CORRECT_BG, UI.CORRECT);
        card.addView(UI.text(c, "★ याद रखें", 16 * f, UI.CORRECT_INK, UI.BOLD));
        UI.add(card, list(b.items, false, UI.CORRECT), 6);
        return card;
    }

    /** A tinted card with a 4dp coloured edge on the left. */
    private LinearLayout box(int bg, int edge) {
        LinearLayout card = UI.col(c);
        android.graphics.drawable.GradientDrawable fill = UI.rr(c, bg, 12);
        android.graphics.drawable.GradientDrawable stripe = UI.rr(c, edge, 12);
        android.graphics.drawable.LayerDrawable d = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{stripe, fill});
        d.setLayerInset(1, UI.dp(c, 4), 0, 0, 0);
        card.setBackground(d);
        UI.pad(card, 16, 12, 14, 12);
        return card;
    }

    private View image(NoteParser.Block b) {
        Bitmap bmp = null;
        try (InputStream in = c.getAssets().open(assetDir + b.src)) {
            bmp = BitmapFactory.decodeStream(in);
        } catch (Exception | OutOfMemoryError e) {
            // a missing or undecodable diagram leaves only its caption
        }
        LinearLayout card = UI.card(c, 12);
        UI.pad(card, 8, 10, 8, 10);
        if (bmp != null) {
            ImageView iv = new ImageView(c);
            iv.setAdjustViewBounds(true);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setImageBitmap(bmp);
            iv.setContentDescription(b.text);
            card.addView(iv, UI.matchWrap());
        }
        if (!b.text.isEmpty()) {
            TextView cap = UI.text(c, b.text, 13 * f, UI.MUTED, UI.SEMI);
            cap.setGravity(Gravity.CENTER);
            UI.add(card, cap, bmp == null ? 0 : 6);
        }
        return card;
    }

    /** GFM table: first row is the header; columns wrap at a share of the screen and scroll sideways when wide. */
    private View table(NoteParser.Block b) {
        int cols = 0;
        for (List<String> r : b.rows) cols = Math.max(cols, r.size());
        if (cols == 0) return null;
        int cellMax = cols <= 3 ? width / cols : Math.max(width / cols, Math.round(width * 0.42f));
        TableLayout t = new TableLayout(c);
        t.setStretchAllColumns(true);
        t.setMinimumWidth(width);
        t.setBackgroundColor(UI.LINE);
        int px = Math.max(1, UI.dp(c, 0.75f));
        t.setPadding(px, px, 0, 0);
        for (int ri = 0; ri < b.rows.size(); ri++) {
            List<String> row = b.rows.get(ri);
            boolean head = ri == 0;
            TableRow tr = new TableRow(c);
            for (int ci = 0; ci < cols; ci++) {
                String s = ci < row.size() ? row.get(ci) : "";
                TextView cell = UI.lines(UI.text(c, rich(s, head ? UI.INDIGO_DARK : UI.BODY), 14 * f,
                        head ? UI.INDIGO_DARK : UI.BODY, head ? UI.BOLD : UI.REG), 1.3f);
                cell.setMaxWidth(cellMax);
                cell.setBackgroundColor(head ? UI.INDIGO_BG : ri % 2 == 0 ? 0xFFFBF9F5 : UI.CARD);
                UI.pad(cell, 10, 7, 10, 7);
                TableRow.LayoutParams lp = new TableRow.LayoutParams(TableRow.LayoutParams.WRAP_CONTENT, TableRow.LayoutParams.MATCH_PARENT);
                lp.rightMargin = px;
                lp.bottomMargin = px;
                tr.addView(cell, lp);
            }
            t.addView(tr);
        }
        HorizontalScrollView sv = new HorizontalScrollView(c);
        sv.setFillViewport(true);
        sv.setHorizontalScrollBarEnabled(true);
        sv.addView(t);
        return sv;
    }

    /** **bold** in Mukta Bold (ink colour) and `code` on a soft background. */
    private CharSequence rich(String s, int boldColor) {
        NoteParser.Inline in = NoteParser.inline(s);
        if (in.bold.length == 0 && in.code.length == 0) return in.text;
        SpannableString sp = new SpannableString(in.text);
        for (int k = 0; k + 1 < in.bold.length; k += 2) {
            sp.setSpan(new Face(UI.BOLD), in.bold[k], in.bold[k + 1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sp.setSpan(new ForegroundColorSpan(boldColor == UI.BODY ? UI.INK : boldColor), in.bold[k], in.bold[k + 1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        for (int k = 0; k + 1 < in.code.length; k += 2) {
            sp.setSpan(new BackgroundColorSpan(UI.CHIP_BG), in.code[k], in.code[k + 1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sp;
    }

    /** A typeface span that works below API 28 (TypefaceSpan(Typeface) is 28+). */
    private static final class Face extends MetricAffectingSpan {
        private final Typeface tf;

        Face(Typeface tf) {
            this.tf = tf;
        }

        @Override
        public void updateDrawState(TextPaint p) {
            p.setTypeface(tf);
        }

        @Override
        public void updateMeasureState(TextPaint p) {
            p.setTypeface(tf);
        }
    }
}
