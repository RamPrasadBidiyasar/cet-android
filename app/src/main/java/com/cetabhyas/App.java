package com.cetabhyas;

import android.app.Application;
import com.cetabhyas.data.BankStore;

/** Starts reading the question bank in the background as soon as the app process starts. */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        BankStore.preload(this);
        com.cetabhyas.alarm.Reminder.schedule(this);
    }
}
