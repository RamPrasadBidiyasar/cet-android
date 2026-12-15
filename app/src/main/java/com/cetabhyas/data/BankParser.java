package com.cetabhyas.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Reads bank.tsv as written by tools/pack_bank.py (17 tab-separated fields per line). */
public final class BankParser {
    private BankParser() {}

    private static final char US = '\u001f', RS = '\u001e';

    public static List<Question> parse(Reader in) throws IOException {
        BufferedReader r = new BufferedReader(in, 1 << 16);
        List<Question> out = new ArrayList<>(4000);
        String line;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty()) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 17) continue;
            out.add(new Question(f[0], f[1], toInt(f[2]), toInt(f[3]), f[4], text(f[5]), text(f[6]),
                    Format.of(f[7]), text(f[8]), list(f[9]), table(f[10]), list(f[11]), toInt(f[12]),
                    text(f[13]), text(f[14]), text(f[15]), "1".equals(f[16])));
        }
        return out;
    }

    private static int toInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static String text(String s) {
        return s.replace("\\n", "\n").replace('\u001d', '\t');
    }

    private static List<String> split(String s, char sep) {
        if (s.isEmpty()) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= s.length(); i++) {
            if (i == s.length() || s.charAt(i) == sep) {
                out.add(s.substring(start, i));
                start = i + 1;
            }
        }
        return out;
    }

    private static List<String> list(String s) {
        List<String> parts = split(s, US);
        List<String> out = new ArrayList<>(parts.size());
        for (String p : parts) out.add(text(p));
        return Collections.unmodifiableList(out);
    }

    private static List<List<String>> table(String s) {
        List<List<String>> rows = new ArrayList<>();
        for (String row : split(s, RS)) rows.add(list(row));
        return Collections.unmodifiableList(rows);
    }
}
