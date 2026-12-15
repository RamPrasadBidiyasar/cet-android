package com.cetabhyas.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.NoteParser;
import com.cetabhyas.data.NotesIndex;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.NoteRenderer;
import com.cetabhyas.ui.UI;
import com.cetabhyas.ui.widget.BarView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Reads one notes chapter as native text. Saves how far the chapter has been read (for the list's dots) and the
 * scroll position (to resume). Ends with "practise this chapter" and "next chapter". Extra: key ("ind_pol/06").
 */
public class NoteReaderActivity extends BaseActivity {
    private NotesIndex.Chapter chapter;
    private List<NoteParser.Block> blocks;
    private ScrollView sv;
    private LinearLayout body;
    private BarView readBar;
    private boolean restored;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        NotesIndex index = NotesIndex.get(this);
        chapter = index.byKey(getIntent().getStringExtra("key"));
        if (chapter == null || !chapter.isReading()) {
            finish();
            return;
        }
        String md = read(chapter.asset());
        blocks = NoteParser.parse(md == null ? "" : md);

        LinearLayout root = UI.col(this);
        LinearLayout bar = UI.row(this);
        bar.setBackgroundColor(UI.PAPER);
        UI.pad(bar, 10, 6, 16, 6);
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
                p.noteSize = (p.noteSize + 1) % NoteRenderer.SCALE.length;
                float at = position();
                render();
                scrollToFraction(at);
            }
        });
        bar.addView(size, new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44)));
        root.addView(bar);
        readBar = new BarView(this, UI.LINE_SOFT, UI.INDIGO);
        root.addView(readBar, new LinearLayout.LayoutParams(-1, UI.dp(this, 3)));

        sv = new ScrollView(this);
        sv.setBackgroundColor(UI.PAPER);
        body = UI.col(this);
        UI.pad(body, 20, 18, 20, 28);
        sv.addView(body, new ScrollView.LayoutParams(-1, -2));
        sv.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
            @Override
            public void onScrollChanged() {
                if (restored) saveProgress();
            }
        });
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setScreen(root, -1, false);
        render();

        Progress p = progress();
        final float resume = state != null ? state.getFloat("at", 0) : chapter.key.equals(p.lastNote) ? p.lastNoteAt : 0;
        sv.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                sv.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                scrollToFraction(resume);
                restored = true;
                saveProgress();
            }
        });
    }

    static String chapterLabel(NotesIndex.Chapter c) {
        return c.isQuick() ? c.title : "अध्याय " + c.no + " · " + c.title;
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

    private void render() {
        body.removeAllViews();
        int width = getResources().getDisplayMetrics().widthPixels - UI.dp(this, 40);
        TextView kicker = UI.text(this, chapter.isQuick() ? "त्वरित पुनरावृत्ति" : "अध्याय " + chapter.no, 13, UI.INDIGO, UI.BOLD);
        body.addView(kicker);
        float f = NoteRenderer.SCALE[progress().noteSize];
        if (!chapter.isQuick()) body.addView(UI.lines(UI.text(this, chapter.title, 24 * f, UI.INK, UI.BOLD), 1.15f));
        if (!chapter.description.isEmpty()) UI.add(body, UI.lines(UI.text(this, chapter.description, 14 * f, UI.MUTED, UI.REG), 1.3f), 4);
        if (blocks.isEmpty()) {
            UI.add(body, UI.text(this, "यह अध्याय खुल नहीं पाया।", 16, UI.WRONG_INK, UI.SEMI), 20);
        }
        new NoteRenderer(this, "notes/" + chapter.subject + "/", progress().noteSize, width).render(blocks, body);
        UI.add(body, footer(), 28);
    }

    private View footer() {
        LinearLayout col = UI.col(this);
        Bank bank = BankStore.get(this);
        Progress p = progress();
        if (!chapter.topics.isEmpty()) {
            List<Question> pool = bank.byTopics(chapter.subject, chapter.topics);
            int n = PracticeSet.available(pool, p).size();
            if (n > 0) {
                TextView go = UI.button(this, "इस अध्याय के " + n + " प्रश्न हल करें", UI.INDIGO, UI.CARD);
                go.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (chapter.topics.size() == 1) {
                            Nav.practice(NoteReaderActivity.this, chapter.subject, chapter.topics.get(0), null, null, null);
                        } else {
                            Nav.practiceTopics(NoteReaderActivity.this, chapter.subject, chapter.topics.toArray(new String[0]), chapter.title);
                        }
                    }
                });
                col.addView(go);
            }
        }
        final NotesIndex.Chapter next = NotesIndex.get(this).next(chapter);
        TextView more;
        if (next != null) {
            more = UI.outlineButton(this, "अगला: " + chapterLabel(next), UI.INDIGO);
            more.setSingleLine(true);
            more.setEllipsize(android.text.TextUtils.TruncateAt.END);
            UI.pad(more, 16, 0, 16, 0);
            UI.withArrow(more);
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = Nav.intent(NoteReaderActivity.this, "NoteReaderActivity");
                    i.putExtra("key", next.key);
                    startActivity(i);
                    finish();
                    overridePendingTransition(0, 0);
                }
            });
        } else {
            more = UI.outlineButton(this, "सभी अध्याय", UI.INDIGO);
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
        }
        UI.add(col, more, col.getChildCount() == 0 ? 0 : 10);
        return col;
    }

    /** Scroll position as 0–1 of the scrollable range. */
    private float position() {
        int range = body.getHeight() - sv.getHeight();
        return range <= 0 ? 0 : Math.max(0, Math.min(1, sv.getScrollY() / (float) range));
    }

    private void scrollToFraction(final float at) {
        sv.post(new Runnable() {
            @Override
            public void run() {
                int range = body.getHeight() - sv.getHeight();
                if (range > 0) sv.scrollTo(0, Math.round(at * range));
            }
        });
    }

    private void saveProgress() {
        int h = body.getHeight();
        if (h <= 0) return;
        float seen = Math.min(1f, (sv.getScrollY() + sv.getHeight()) / (float) h);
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
        if (sv != null) out.putFloat("at", position());
    }
}
