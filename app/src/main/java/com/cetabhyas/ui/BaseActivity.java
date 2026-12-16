package com.cetabhyas.ui;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.Store;

/** Paper background, Mukta loaded, and a screen = scrolling body (+ optional tab bar at the bottom). */
public abstract class BaseActivity extends Activity {
    protected ScrollView scroll;
    /** The theme this screen was built in; it is rebuilt if that changes while it is in the background. */
    private boolean builtDark;

    @Override
    protected void onCreate(Bundle state) {
        UI.applyTheme(this, progress().theme);
        builtDark = UI.dark;
        super.onCreate(state);
        UI.load(this);
        paintWindow();
    }

    @Override
    protected void onResume() {
        super.onResume();
        UI.applyTheme(this, progress().theme);
        if (UI.dark != builtDark) recreate();
    }

    /** Window, status bar and navigation bar in the theme's paper and card colours. */
    private void paintWindow() {
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(UI.PAPER));
        w.setStatusBarColor(UI.PAPER);
        w.setNavigationBarColor(UI.CARD);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility() & ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if (!UI.dark) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        decor.setSystemUiVisibility(flags);
    }

    protected Progress progress() {
        return Store.get(this);
    }

    /** Body in a ScrollView with the page padding (14dp top, 20dp sides); tab is a TabBar constant or -1. */
    protected LinearLayout screen(int tab) {
        LinearLayout body = UI.col(this);
        UI.pad(body, 20, 14, 20, 20);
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
