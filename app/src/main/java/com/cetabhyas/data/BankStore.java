package com.cetabhyas.data;

import android.content.Context;
import android.util.Log;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/** The one {@link Bank} for the app, read from assets/bank.tsv on a background thread. */
public final class BankStore {
    private BankStore() {}

    private static Bank bank;
    private static Thread loader;

    public static synchronized void preload(final Context c) {
        if (bank != null || loader != null) return;
        final Context app = c.getApplicationContext();
        loader = new Thread(new Runnable() {
            @Override
            public void run() {
                Bank b = read(app);
                synchronized (BankStore.class) {
                    bank = b;
                    BankStore.class.notifyAll();
                }
            }
        }, "bank-loader");
        loader.start();
    }

    /** Returns the bank, waiting for the background read if it has not finished. */
    public static synchronized Bank get(Context c) {
        if (bank == null) preload(c);
        while (bank == null) {
            try {
                BankStore.class.wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return bank;
    }

    private static Bank read(Context c) {
        try (Reader r = new InputStreamReader(c.getAssets().open("bank.tsv"), StandardCharsets.UTF_8)) {
            return new Bank(BankParser.parse(r));
        } catch (IOException e) {
            Log.e("CetBank", "could not read bank.tsv", e);
            return new Bank(Collections.<Question>emptyList());
        }
    }
}
