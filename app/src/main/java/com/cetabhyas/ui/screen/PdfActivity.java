package com.cetabhyas.ui.screen;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import com.cetabhyas.data.NotesIndex;
import com.cetabhyas.store.Progress;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.UI;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reads one notes PDF offline. The asset is copied to the cache once (PdfRenderer needs a file), pages render
 * lazily at screen width on one background thread, and the page in view is saved so the reader resumes there.
 * Extras: file (asset name under notes/), page (1-based; when absent, the saved page).
 */
public class PdfActivity extends BaseActivity {
    private String file;
    private int startPage;
    private PdfRenderer renderer;
    private ParcelFileDescriptor fd;
    private float aspect = 16f / 9f;
    private int width;
    private ListView list;
    private TextView title, pageNote;
    private NotesIndex index;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private LruCache<Integer, Bitmap> cache;
    private volatile boolean closed;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        file = getIntent().getStringExtra("file");
        index = NotesIndex.get(this);
        Progress p = progress();
        Integer saved = p.pdfPage.get(file);
        startPage = getIntent().getIntExtra("page", saved == null ? 1 : saved);
        if (state != null) startPage = state.getInt("page", startPage);
        width = getResources().getDisplayMetrics().widthPixels;
        int budget = (int) Math.min(Runtime.getRuntime().maxMemory() / 5, 64L * 1024 * 1024);
        cache = new LruCache<Integer, Bitmap>(budget) {
            @Override
            protected int sizeOf(Integer key, Bitmap b) {
                return b.getByteCount();
            }
        };

        LinearLayout root = UI.col(this);
        LinearLayout bar = UI.row(this);
        bar.setBackgroundColor(UI.CARD);
        UI.pad(bar, 8, 8, 16, 8);
        TextView back = UI.backLink(this, "");
        back.setContentDescription("वापस");
        back.setMinWidth(UI.dp(this, 44));
        bar.addView(back);
        LinearLayout t = UI.col(this);
        String code = index.subjectOf(file);
        title = UI.ellipsize(UI.text(this, code == null ? "नोट्स" : NotesIndex.fileLabel(code, file), 15, UI.INK, UI.BOLD), 1);
        t.addView(title);
        pageNote = UI.text(this, "खुल रहा है…", 12, UI.MUTED, UI.REG);
        t.addView(pageNote);
        bar.addView(t, UI.lpW(1));
        root.addView(bar);
        root.addView(UI.divider(this, UI.LINE));
        list = new ListView(this);
        list.setDivider(null);
        list.setBackgroundColor(0xFFE9E4DA);
        list.setDividerHeight(0);
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView v, int s) {
            }

            @Override
            public void onScroll(AbsListView v, int first, int visible, int total) {
                if (renderer != null && total > 0) showPage(currentPage());
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        setScreen(root, -1, false);
        openAsync();
    }

    private int currentPage() {
        int first = list.getFirstVisiblePosition();
        View top = list.getChildAt(0);
        // When most of the first row has scrolled off, the next page is the one being read.
        if (top != null && top.getBottom() < list.getHeight() / 3 && first + 1 < renderer.getPageCount()) first++;
        return first + 1;
    }

    private void showPage(int page) {
        Progress p = progress();
        p.pdfPage.put(file, page);
        p.lastPdf = file;
        NotesIndex.Chapter c = index.chapterAt(file, page);
        pageNote.setText((c == null ? "" : "अध्याय " + c.no + " · " + c.title + " · ") + "पृष्ठ " + page + " / " + renderer.getPageCount());
    }

    private void openAsync() {
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    File f = cached();
                    fd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
                    renderer = new PdfRenderer(fd);
                    PdfRenderer.Page first = renderer.openPage(0);
                    aspect = first.getHeight() / (float) first.getWidth();
                    first.close();
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            if (closed) return;
                            list.setAdapter(new Pages());
                            int page = Math.max(1, Math.min(startPage, renderer.getPageCount()));
                            list.setSelection(page - 1);
                            showPage(page);
                        }
                    });
                } catch (IOException | RuntimeException e) {
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            pageNote.setText("यह PDF नहीं खुल सकी");
                        }
                    });
                }
            }
        });
    }

    /** Copies assets/notes/{file} to the cache the first time (or when the copy is incomplete). */
    private File cached() throws IOException {
        File dir = new File(getCacheDir(), "notes");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("no cache dir");
        File out = new File(dir, file);
        File done = new File(dir, file + ".ok");
        if (out.exists() && done.exists()) return out;
        File tmp = new File(dir, file + ".tmp");
        try (InputStream in = getAssets().open("notes/" + file); OutputStream o = new FileOutputStream(tmp)) {
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        }
        if (!tmp.renameTo(out)) throw new IOException("rename failed");
        if (!done.createNewFile() && !done.exists()) throw new IOException("marker failed");
        return out;
    }

    private final class Pages extends BaseAdapter {
        @Override
        public int getCount() {
            return renderer.getPageCount();
        }

        @Override
        public Object getItem(int i) {
            return i;
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(final int i, View convert, ViewGroup parent) {
            final ImageView v = convert instanceof ImageView ? (ImageView) convert : new ImageView(PdfActivity.this);
            v.setLayoutParams(new AbsListView.LayoutParams(-1, (int) (width * aspect)));
            v.setScaleType(ImageView.ScaleType.FIT_CENTER);
            v.setBackgroundColor(Color.WHITE);
            v.setContentDescription("पृष्ठ " + (i + 1));
            v.setTag(i);
            Bitmap b = cache.get(i);
            v.setImageBitmap(b);
            if (b == null) render(i, v);
            return v;
        }
    }

    private void render(final int i, final ImageView into) {
        worker.execute(new Runnable() {
            @Override
            public void run() {
                if (closed || !Integer.valueOf(i).equals(into.getTag())) return;
                Bitmap b = cache.get(i);
                if (b == null) {
                    PdfRenderer.Page page = renderer.openPage(i);
                    b = Bitmap.createBitmap(width, Math.max(1, (int) (width * page.getHeight() / (float) page.getWidth())), Bitmap.Config.ARGB_8888);
                    b.eraseColor(Color.WHITE);
                    page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    page.close();
                    cache.put(i, b);
                }
                final Bitmap done = b;
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (Integer.valueOf(i).equals(into.getTag())) into.setImageBitmap(done);
                    }
                });
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (renderer != null) out.putInt("page", currentPage());
    }

    @Override
    protected void onDestroy() {
        closed = true;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    if (renderer != null) renderer.close();
                    if (fd != null) fd.close();
                } catch (IOException ignored) {
                    // closing a read-only file
                }
            }
        });
        worker.shutdown();
        super.onDestroy();
    }
}
