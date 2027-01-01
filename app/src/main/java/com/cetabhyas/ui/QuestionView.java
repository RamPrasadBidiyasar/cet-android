package com.cetabhyas.ui;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.UnderlineSpan;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.exam.PastPapers;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

/** The question part of the Practice board: text, then statements card or match table. Options are separate. */
public final class QuestionView {
    private QuestionView() {}

    private static final String[] NEGATIVES = {"नहीं", "असत्य", "ग़लत", "गलत", "NOT", "INCORRECT", "EXCEPT"};

    public static String formatLabel(Format f) {
        switch (f) {
            case STATEMENTS: return "कथन आधारित";
            case ASSERTION_REASON: return "अभिकथन-कारण";
            case MATCH: return "सुमेलन";
            case EXCEPTION: return "कौन-सा नहीं";
            case SYLLOGISM: return "न्याय-निगमन";
            case SHORT_ANSWER: return "लघु उत्तर";
            default: return "एकल उत्तर";
        }
    }

    public static String sourceLabel(Question q) {
        if (q.isMock()) return String.format(Locale.US, "मॉक %02d · Q%d", q.paper, q.qNo);
        if (q.isOldMock()) return String.format(Locale.US, "पुराना मॉक %02d · Q%d", q.paper - Question.OLD_MOCK_OFFSET, q.qNo);
        if (q.isPastPaper()) return "CET " + PastPapers.examYear(q.paper) + " · " + PastPapers.title(q.paper) + " · Q" + q.qNo;
        String s = q.source.replace("अभ्यास प्रश्न (v2)", "अभ्यास प्रश्न").replace("अभ्यास प्रश्न (नया प्रारूप)", "अभ्यास प्रश्न")
                .replace("hisnotes", "इतिहास नोट्स")
                .replace("hinotes", "हिंदी नोट्स")
                .replace("polnotes", "राजव्यवस्था नोट्स")
                .replace("geonotes", "भूगोल नोट्स")
                .replace("econotes", "अर्थव्यवस्था नोट्स")
                .replace("engnotes", "अंग्रेज़ी नोट्स")
                .replace("mathnotes", "गणित नोट्स")
                .replace("phnotes", "लोक स्वास्थ्य नोट्स")
                .replace("rsnotes", "रीज़निंग नोट्स");
        return q.pyq && !s.contains("PYQ") ? "PYQ · " + s : s;
    }

    /** The question text, 18sp bold; "which is NOT" questions get the negative word underlined. */
    public static CharSequence questionText(Question q) {
        if (q.format != Format.EXCEPTION) return q.question;
        SpannableString s = new SpannableString(q.question);
        String upper = q.question.toUpperCase(Locale.ROOT);
        for (String w : NEGATIVES) {
            int at = upper.indexOf(w.toUpperCase(Locale.ROOT));
            if (at >= 0) {
                s.setSpan(new UnderlineSpan(), at, at + w.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                s.setSpan(com.cetabhyas.ui.UI.boldSpan(), at, at + w.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return s;
    }

    /** Adds the question text and its statements or table to {@code into}, 12dp apart. */
    public static void bind(Context c, LinearLayout into, Question q, float textSp) {
        TextView t = UI.lines(UI.text(c, questionText(q), textSp, UI.INK, UI.BOLD), 1.3f);
        UI.add(into, t, 12);
        View figure = figure(c, q);
        if (figure != null) UI.add(into, figure, 12);
        if (!q.statements.isEmpty()) {
            LinearLayout box = UI.col(c);
            box.setBackground(UI.outline(c, UI.CARD, 12, UI.LINE, 1));
            UI.pad(box, 12, 10, 12, 10);
            for (String st : q.statements) UI.add(box, UI.lines(UI.text(c, st, 15, UI.INK, UI.REG), 1.3f), 6);
            UI.add(into, box, 12);
        }
        if (!q.table.isEmpty()) UI.add(into, table(c, q.table), 12);
    }

    /**
     * Returns the printed figure of a past-paper question, or null when it has none. Figures are the files
     * "figures/&lt;question id&gt;.png" of the app; they are drawn on white in both themes.
     */
    private static View figure(final Context c, final Question q) {
        if (!q.isPastPaper()) {
            return null;
        }
        try (InputStream in = c.getAssets().open("figures/" + q.id + ".png")) {
            ImageView image = new ImageView(c);
            image.setImageBitmap(BitmapFactory.decodeStream(in));
            image.setAdjustViewBounds(true);
            image.setContentDescription("प्रश्न की आकृति");
            image.setBackground(UI.rr(c, Color.WHITE, 12));
            UI.pad(image, 8, 8, 8, 8);
            return image;
        } catch (IOException ex) {
            // Most questions have no figure.
            return null;
        }
    }

    private static View table(Context c, List<List<String>> rows) {
        LinearLayout box = UI.col(c);
        box.setBackground(UI.outline(c, UI.CARD, 12, UI.LINE, 1));
        box.setClipToOutline(true);
        for (int r = 0; r < rows.size(); r++) {
            List<String> row = rows.get(r);
            LinearLayout line = UI.row(c);
            line.setGravity(android.view.Gravity.TOP);
            line.setBackgroundColor(r == 0 ? UI.HOVER : UI.CARD);
            if (r > 0) UI.add(box, UI.divider(c, UI.LINE_SOFT), 0);
            for (int k = 0; k < 2; k++) {
                String cell = k < row.size() ? row.get(k) : "";
                TextView t = UI.text(c, cell, r == 0 ? 12 : 14, UI.INK, r == 0 ? UI.BOLD : UI.REG);
                UI.pad(t, 10, 6, 10, 6);
                if (k == 1) {
                    View sep = new View(c);
                    sep.setBackgroundColor(UI.LINE_SOFT);
                    line.addView(sep, new LinearLayout.LayoutParams(Math.max(1, UI.dp(c, 1)), LinearLayout.LayoutParams.MATCH_PARENT));
                }
                line.addView(t, UI.lpW(1));
            }
            box.addView(line, UI.matchWrap());
        }
        return box;
    }
}
