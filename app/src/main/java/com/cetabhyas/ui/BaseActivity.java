package com.cetabhyas.ui;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;

/** Paper background, Mukta loaded, and a screen = scrolling body (+ optional tab bar at the bottom). */
public abstract class BaseActivity extends Activity {
    protected ScrollView scroll;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        UI.load(this);
    }

    protected Progress progress() {
        return Store.get(this);
    }

    /** Body in a ScrollView with the canvas page padding (22dp top, 20dp sides); tab is a TabBar constant or -1. */
    protected LinearLayout screen(int tab) {
        LinearLayout body = UI.col(this);
        UI.pad(body, 20, 22, 20, 20);
        setScreen(body, tab, true);
        return body;
    }

    /** Puts {@code content} on screen, scrolling or not, with the tab bar when {@code tab >= 0}. */
    protected void setScreen(View content, int tab, boolean scrolls) {
        LinearLayout root = UI.col(this);
        root.setBackgroundColor(UI.PAPER);
        View main = content;
        if (scrolls) {
            scroll = new ScrollView(this);
            scroll.setFillViewport(true);
            scroll.setClipToPadding(false);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            main = scroll;
        }
        root.addView(main, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        if (tab >= 0) root.addView(TabBar.create(this, tab));
        setContentView(root);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Store.save(this);
    }
}
