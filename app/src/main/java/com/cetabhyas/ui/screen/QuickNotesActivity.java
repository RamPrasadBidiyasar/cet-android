package com.cetabhyas.ui.screen;

import android.graphics.Color;
import android.os.Bundle;
import android.webkit.WebView;
import android.widget.LinearLayout;
import com.cetabhyas.data.Bank;
import com.cetabhyas.data.BankStore;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.exam.QuickNotes;
import com.cetabhyas.ui.BaseActivity;
import com.cetabhyas.ui.Nav;
import com.cetabhyas.ui.NotesWeb;
import com.cetabhyas.ui.UI;
import java.util.ArrayList;
import java.util.List;

/**
 * "त्वरित नोट्स" of a subject without notes chapters (the Rajasthan subjects): per topic, facts from its questions'
 * explanations, shown in the same style as the chapter notes ({@link NotesWeb}, theme assets/notes/raj/theme.css),
 * each topic ending with a link to practise it. Extras: subject, and optionally topic to show only that topic.
 */
public class QuickNotesActivity extends BaseActivity {
    private static final String PRACTICE = "cet://practice/";

    private String subject;
    private final List<QuickNotes.Section> sections = new ArrayList<>();
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        subject = getIntent().getStringExtra("subject");
        String only = getIntent().getStringExtra("topic");
        Bank bank = BankStore.get(this);
        for (String topic : bank.topics(subject)) {
            if (only != null && !only.equals(topic)) continue;
            List<Question> qs = bank.byTopic(subject, topic);
            sections.add(new QuickNotes.Section(topic, QuickNotes.forTopic(qs), qs.size()));
        }

        LinearLayout root = UI.col(this);
        root.setBackgroundColor(UI.CARD);
        root.addView(NotesWeb.topBar(this, progress(), "त्वरित नोट्स", Subjects.label(subject), new NotesWeb.SizeChange() {
            @Override
            public void changed(int zoom) {
                web.getSettings().setTextZoom(zoom);
            }
        }));
        web = NotesWeb.create(this, new NotesWeb.Links() {
            @Override
            public void open(String url) {
                if (!url.startsWith(PRACTICE)) return;
                try {
                    int i = Integer.parseInt(url.substring(PRACTICE.length()));
                    Nav.practice(QuickNotesActivity.this, subject, sections.get(i).topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                } catch (RuntimeException ignored) {
                    // not one of this page's links
                }
            }

            @Override
            public void loaded() {
                if (web == null) return;
                if (com.cetabhyas.ui.Anim.on() && web.getAlpha() < 1f) web.animate().alpha(1f).setDuration(180).start();
                else web.setAlpha(1f);
            }
        });
        if (com.cetabhyas.ui.Anim.on()) web.setAlpha(0f);
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setScreen(root, -1, false);
        getWindow().setStatusBarColor(UI.CARD);

        String kicker = only != null ? Subjects.label(subject) + " · त्वरित नोट्स" : "राजस्थान · त्वरित नोट्स";
        String title = only != null ? only : Subjects.rowName(subject);
        String intro = "इस विषय के अलग अध्याय-नोट्स नहीं हैं। ये तथ्य इसके प्रश्नों की व्याख्याओं से चुने गए हैं; "
                + "हर टॉपिक के बाद उसके प्रश्न हल करें।";
        NotesWeb.load(web, progress().noteSize, "raj", QuickNotes.page(kicker, title, intro, sections));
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
