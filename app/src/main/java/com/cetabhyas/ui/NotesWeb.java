package com.cetabhyas.ui;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.store.Progress;

/**
 * The notes page frame shared by the chapter reader and the quick notes: a white top bar (back, kicker, title, "अ"
 * text-size button) over an offline WebView that shows notes HTML with the PDFs' stylesheet (assets/notes/book.css)
 * and a subject theme ({@code assets/notes/<folder>/theme.css}). Links with the cet:// scheme go to {@link Links}.
 */
public final class NotesWeb {
    private NotesWeb() {}

    /** Text sizes for the "अ" button, as WebView text zoom percentages; Progress.noteSize picks one (default 1). */
    public static final int[] ZOOM = {100, 115, 130};

    /** What the page asks of its screen. */
    public abstract static class Links {
        /** A tapped cet:// link. */
        public abstract void open(String url);

        /** The page has been laid out. */
        public void loaded() {}
    }

    public static WebView create(Activity a, final Links links) {
        WebView web = new WebView(a);
        web.setBackgroundColor(UI.CARD);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBuiltInZoomControls(false);
        // Dark theme: Android 10+ darkens the page itself (diagrams included); older phones get the CSS fallback in load().
        if (UI.dark && android.os.Build.VERSION.SDK_INT >= 29) s.setForceDark(WebSettings.FORCE_DARK_ON);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                links.open(url);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                links.loaded();
            }
        });
        return web;
    }

    /** Dark notes on phones without WebView force-dark: invert the page, turn hues back. */
    private static final String DARK_FALLBACK = "<style>html{background:#fff;filter:invert(.9) hue-rotate(180deg)}</style>";

    /** Shows {@code body} with the notes stylesheet and the theme of {@code folder} (a subject code, or "raj"). */
    public static void load(WebView web, int zoom, String folder, String body) {
        web.getSettings().setTextZoom(ZOOM[Math.max(0, Math.min(ZOOM.length - 1, zoom))]);
        String page = "<!DOCTYPE html><html lang=\"hi\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<link rel=\"stylesheet\" href=\"../book.css\"><link rel=\"stylesheet\" href=\"theme.css\">"
                + (UI.dark && android.os.Build.VERSION.SDK_INT < 29 ? DARK_FALLBACK : "")
                + "</head><body>" + body + "</body></html>";
        web.loadDataWithBaseURL("file:///android_asset/notes/" + folder + "/", page, "text/html", "utf-8", null);
    }

    /**
     * The top bar: back, small {@code kicker} over a one-line {@code title}, and the "अ" button, which steps
     * Progress.noteSize and calls {@code onSize} with the new zoom index.
     */
    public static LinearLayout topBar(final Activity a, final Progress p, String kicker, String title, final SizeChange onSize) {
        LinearLayout bar = UI.row(a);
        bar.setBackgroundColor(UI.CARD);
        UI.pad(bar, 10, 4, 16, 4);
        TextView back = UI.backLink(a, "");
        back.setContentDescription("वापस");
        back.setMinWidth(UI.dp(a, 44));
        back.setMinHeight(UI.dp(a, 44));
        bar.addView(back);
        LinearLayout t = UI.col(a);
        t.addView(UI.ellipsize(UI.text(a, kicker, 12, UI.MUTED, UI.SEMI), 1));
        t.addView(UI.ellipsize(UI.text(a, title, 15, UI.INK, UI.BOLD), 1));
        bar.addView(t, UI.lpW(1));
        TextView size = UI.text(a, "अ", 18, UI.INDIGO, UI.BOLD);
        size.setGravity(Gravity.CENTER);
        size.setBackground(UI.press(a, UI.outline(a, UI.CARD, 10, UI.LINE, 1), 10));
        size.setContentDescription("अक्षर का आकार बदलें");
        size.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                p.noteSize = (p.noteSize + 1) % ZOOM.length;
                onSize.changed(ZOOM[p.noteSize]);
            }
        });
        bar.addView(size, new LinearLayout.LayoutParams(UI.dp(a, 44), UI.dp(a, 44)));
        return bar;
    }

    /** Called with the new text zoom percentage. */
    public interface SizeChange {
        void changed(int zoom);
    }
}
