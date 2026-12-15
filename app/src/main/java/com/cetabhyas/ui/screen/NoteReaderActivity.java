package com.cetabhyas.ui.screen;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.NotesIndex;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.BarView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Reads one notes chapter: the chapter's section of the notes book HTML with the PDFs' own stylesheet, colour theme
 * and Noto Devanagari fonts (all from assets/notes, built by tools/pack_notes.py), so it looks like the PDF but
 * reflows to the phone. Saves how far the chapter has been read (for the list's dots) and the scroll position (to
 * resume). Ends with "practise this chapter" and "next chapter". Extra: key ("ind_pol/06").
 */
public class NoteReaderActivity extends BaseActivity {
    /** Text sizes for the "अ" button, as WebView text zoom percentages; Progress.noteSize picks one (default 1). */
    static final int[] ZOOM = {100, 115, 130};
    private static final String PRACTICE = "cet://practice", NEXT = "cet://next", LIST = "cet://list";

    private NotesIndex.Chapter chapter;
    private NotesIndex.Chapter next;
    private WebView web;
    private BarView readBar;
    private boolean restored;
    private float resumeAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        NotesIndex index = NotesIndex.get(this);
        chapter = index.byKey(getIntent().getStringExtra("key"));
        if (chapter == null || !chapter.isReading()) {
            finish();
            return;
        }
        next = index.next(chapter);

        LinearLayout root = UI.col(this);
        root.setBackgroundColor(Color.WHITE);
        LinearLayout bar = UI.row(this);
        bar.setBackgroundColor(Color.WHITE);
        UI.pad(bar, 10, 4, 16, 4);
        TextView back = UI.backLink(this, "");
        back.setContentDescription("वापस");
        back.setMinWidth(UI.dp(this, 44));
        back.setMinHeight(UI.dp(this, 44));
        bar.addView(back);
        LinearLayout t = UI.col(this);
        t.addView(UI.ellipsize(UI.text(this, Subjects.label(chapter.subject), 12, UI.MUTED, UI.SEMI), 1));
        t.addView(UI.ellipsize(UI.text(this, chapterLabel(chapter), 15, UI.INK, UI.BOLD), 1));
        bar.addView(t, UI.lpW(1));
        TextView size = UI.text(this, "अ", 18, UI.INDIGO, UI.BOLD);
        size.setGravity(Gravity.CENTER);
        size.setBackground(UI.press(this, UI.outline(this, UI.CARD, 10, UI.LINE, 1), 10));
        size.setContentDescription("अक्षर का आकार बदलें");
        size.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Progress p = progress();
                p.noteSize = (p.noteSize + 1) % ZOOM.length;
                final float at = position();
                web.getSettings().setTextZoom(ZOOM[p.noteSize]);
                web.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        scrollToFraction(at);
                    }
                }, 120);
            }
        });
        bar.addView(size, new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44)));
        root.addView(bar);
        readBar = new BarView(this, UI.LINE_SOFT, UI.INDIGO);
        root.addView(readBar, new LinearLayout.LayoutParams(-1, UI.dp(this, 3)));

        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBuiltInZoomControls(false);
        s.setTextZoom(ZOOM[Math.max(0, Math.min(ZOOM.length - 1, progress().noteSize))]);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                open(url);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                view.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (web == null) return;
                        scrollToFraction(resumeAt);
                        restored = true;
                        saveProgress();
                    }
                }, 150);
            }
        });
        web.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int x, int y, int ox, int oy) {
                if (restored) saveProgress();
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setScreen(root, -1, false);
        getWindow().setStatusBarColor(Color.WHITE);

        Progress p = progress();
        resumeAt = state != null ? state.getFloat("at", 0) : chapter.key.equals(p.lastNote) ? p.lastNoteAt : 0;
        String base = "file:///android_asset/notes/" + chapter.subject + "/";
        web.loadDataWithBaseURL(base, page(), "text/html", "utf-8", null);
    }

    static String chapterLabel(NotesIndex.Chapter c) {
        return c.isQuick() ? c.title : "अध्याय " + c.no + " · " + c.title;
    }

    /** The whole page: stylesheet, subject theme, the chapter's section, then the end-of-chapter links. */
    private String page() {
        String section = read(chapter.asset());
        StringBuilder b = new StringBuilder(section == null ? 1024 : section.length() + 2048);
        b.append("<!DOCTYPE html><html lang=\"hi\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
                .append("<link rel=\"stylesheet\" href=\"../book.css\"><link rel=\"stylesheet\" href=\"theme.css\">")
                .append("</head><body>");
        b.append(section != null ? section : "<p class=\"missing\">यह अध्याय खुल नहीं पाया।</p>");
        b.append("<div class=\"end\">");
        int n = practiceCount();
        if (n > 0) link(b, PRACTICE, "go", "इस अध्याय के " + n + " प्रश्न हल करें");
        if (next != null) link(b, NEXT, "", "अगला: " + chapterLabel(next) + " →");
        else link(b, LIST, "", "सभी अध्याय");
        b.append("</div></body></html>");
        return b.toString();
    }

    private static void link(StringBuilder b, String href, String cls, String label) {
        b.append("<a href=\"").append(href).append("\" class=\"").append(cls).append("\">").append(escape(label)).append("</a>");
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private int practiceCount() {
        if (chapter.topics.isEmpty()) return 0;
        Bank bank = BankStore.get(this);
        List<Question> pool = bank.byTopics(chapter.subject, chapter.topics);
        return PracticeSet.available(pool, progress()).size();
    }

    /** The end-of-chapter links; anything else is ignored (notes are offline and have no outside links). */
    private void open(String url) {
        if (PRACTICE.equals(url)) {
            if (chapter.topics.size() == 1) {
                Nav.practice(this, chapter.subject, chapter.topics.get(0), null, null, null);
            } else {
                Nav.practiceTopics(this, chapter.subject, chapter.topics.toArray(new String[0]), chapter.title);
            }
        } else if (NEXT.equals(url) && next != null) {
            Intent i = Nav.intent(this, "NoteReaderActivity");
            i.putExtra("key", next.key);
            startActivity(i);
            finish();
            overridePendingTransition(0, 0);
        } else if (LIST.equals(url)) {
            finish();
        }
    }

    private String read(String asset) {
        try (InputStream in = getAssets().open(asset)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    /** Height of the laid-out page in screen pixels. */
    private int contentPx() {
        return Math.round(web.getContentHeight() * getResources().getDisplayMetrics().density);
    }

    /** Scroll position as 0–1 of the scrollable range. */
    private float position() {
        int range = contentPx() - web.getHeight();
        return range <= 0 ? 0 : Math.max(0, Math.min(1, web.getScrollY() / (float) range));
    }

    private void scrollToFraction(float at) {
        int range = contentPx() - web.getHeight();
        if (range > 0) web.scrollTo(0, Math.round(at * range));
    }

    private void saveProgress() {
        int h = contentPx();
        if (h <= 0) return;
        float seen = Math.min(1f, (web.getScrollY() + web.getHeight()) / (float) h);
        int pct = Math.round(seen * 100);
        Progress p = progress();
        Integer before = p.noteRead.get(chapter.key);
        if (before == null || pct > before) p.noteRead.put(chapter.key, pct);
        p.lastNote = chapter.key;
        p.lastNoteAt = position();
        Integer best = p.noteRead.get(chapter.key);
        readBar.set(best == null ? 0 : best / 100f, UI.INDIGO);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) out.putFloat("at", position());
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
