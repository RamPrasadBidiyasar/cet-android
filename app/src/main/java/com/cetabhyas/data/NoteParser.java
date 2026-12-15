package com.cetabhyas.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses the notes Markdown (the subset tools/pack_notes.py ships) into blocks for the native reader: headings,
 * paragraphs, bullet and numbered lists, 💡/⚠️/➕ callouts, diagrams, GFM tables, and the closing takeaways.
 */
public final class NoteParser {
    private NoteParser() {}

    public static final int HEADING = 1, PARA = 2, BULLETS = 3, NUMBERED = 4, CALLOUT = 5, IMAGE = 6, TABLE = 7, TAKEAWAYS = 8;
    public static final int NOTE = 0, IDEA = 1, WARN = 2, BEYOND = 3;

    public static final class Block {
        public final int kind;
        public int level, callout;
        public String text = "", title = "", src = "";
        public final List<String> items = new ArrayList<>();
        public final List<List<String>> rows = new ArrayList<>();

        Block(int kind) {
            this.kind = kind;
        }
    }

    /** Text without markers plus [start, end) pairs of bold and code runs. */
    public static final class Inline {
        public final String text;
        public final int[] bold, code;

        Inline(String text, int[] bold, int[] code) {
            this.text = text;
            this.bold = bold;
            this.code = code;
        }
    }

    public static List<Block> parse(String md) {
        String[] lines = md.replace("\r", "").split("\n", -1);
        List<Block> out = new ArrayList<>();
        boolean afterRule = false;
        int i = 0;
        while (i < lines.length) {
            String line = lines[i];
            String t = line.trim();
            if (t.isEmpty()) {
                i++;
                continue;
            }
            if (t.equals("---")) {
                afterRule = true;
                i++;
                continue;
            }
            if (t.startsWith("#")) {
                int level = 0;
                while (level < t.length() && t.charAt(level) == '#') level++;
                String text = t.substring(level).trim();
                i++;
                if (afterRule) {
                    Block b = new Block(TAKEAWAYS);
                    b.title = text;
                    while (i < lines.length && (lines[i].trim().isEmpty() || isBullet(lines[i]) || isContinuation(lines[i]))) {
                        if (isBullet(lines[i])) b.items.add(bulletText(lines[i]));
                        else if (isContinuation(lines[i]) && !b.items.isEmpty()) appendLast(b.items, lines[i].trim());
                        i++;
                    }
                    out.add(b);
                    afterRule = false;
                    continue;
                }
                Block b = new Block(HEADING);
                b.level = Math.min(level, 3);
                b.text = text;
                out.add(b);
                continue;
            }
            if (t.startsWith(">")) {
                List<String> body = new ArrayList<>();
                while (i < lines.length && lines[i].trim().startsWith(">")) {
                    body.add(lines[i].trim().substring(1).trim());
                    i++;
                }
                out.add(callout(body));
                continue;
            }
            if (t.startsWith("![") && t.contains("](") && t.endsWith(")")) {
                Block b = new Block(IMAGE);
                b.text = t.substring(2, t.indexOf("]("));
                b.src = t.substring(t.indexOf("](") + 2, t.length() - 1);
                out.add(b);
                i++;
                continue;
            }
            if (t.startsWith("|")) {
                Block b = new Block(TABLE);
                while (i < lines.length && lines[i].trim().startsWith("|")) {
                    String row = lines[i].trim();
                    if (!row.matches("\\|?\\s*:?-{2,}.*")) b.rows.add(cells(row));
                    i++;
                }
                out.add(b);
                continue;
            }
            if (isBullet(line) || isNumbered(line)) {
                boolean numbered = isNumbered(line);
                Block b = new Block(numbered ? NUMBERED : BULLETS);
                while (i < lines.length) {
                    String l = lines[i];
                    if (numbered ? isNumbered(l) : isBullet(l)) b.items.add(numbered ? numberedText(l) : bulletText(l));
                    else if (isContinuation(l) && !b.items.isEmpty()) appendLast(b.items, l.trim());
                    else break;
                    i++;
                }
                out.add(b);
                continue;
            }
            Block p = new Block(PARA);
            StringBuilder sb = new StringBuilder();
            while (i < lines.length) {
                String l = lines[i];
                String lt = l.trim();
                if (lt.isEmpty() || lt.startsWith("#") || lt.startsWith(">") || lt.startsWith("|") || lt.startsWith("![")
                        || lt.equals("---") || isBullet(l) || isNumbered(l)) break;
                boolean hard = l.endsWith("  ") || lt.endsWith("\\");
                if (lt.endsWith("\\")) lt = lt.substring(0, lt.length() - 1).trim();
                if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '\n') sb.append(' ');
                sb.append(lt);
                if (hard) sb.append('\n');
                i++;
            }
            p.text = sb.toString().trim();
            out.add(p);
        }
        return out;
    }

    private static Block callout(List<String> body) {
        Block b = new Block(CALLOUT);
        b.callout = NOTE;
        String first = body.isEmpty() ? "" : body.get(0);
        List<String> rest = new ArrayList<>(body.subList(Math.min(1, body.size()), body.size()));
        if (first.startsWith("**")) {
            int end = first.indexOf("**", 2);
            String head = end > 0 ? first.substring(2, end).trim() : "";
            int kind = head.startsWith("💡") ? IDEA : head.startsWith("⚠") ? WARN : head.startsWith("➕") ? BEYOND : -1;
            if (kind >= 0) {
                b.callout = kind;
                String title = head.substring(Character.charCount(head.codePointAt(0)));
                b.title = title.replace("️", "").trim();
                String after = first.substring(end + 2).trim();
                if (!after.isEmpty()) rest.add(0, after);
                first = null;
            }
        }
        if (first != null) rest.add(0, first);
        StringBuilder sb = new StringBuilder();
        for (String s : rest) {
            if (s.isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(s.startsWith("- ") || s.startsWith("* ") ? "• " + s.substring(2).trim() : s);
        }
        b.text = sb.toString();
        return b;
    }

    private static List<String> cells(String row) {
        String r = row.replace("\\|", "\u0000");
        if (r.startsWith("|")) r = r.substring(1);
        if (r.endsWith("|")) r = r.substring(0, r.length() - 1);
        List<String> out = new ArrayList<>();
        for (String c : r.split("\\|", -1)) out.add(c.replace("\u0000", "|").trim());
        return out;
    }

    private static boolean isBullet(String l) {
        String t = l.replaceFirst("^\\s+", "");
        return (t.startsWith("- ") || t.startsWith("* ")) && l.indexOf(t) < 4;
    }

    private static boolean isNumbered(String l) {
        return l.matches("^\\s{0,3}\\d+[.)]\\s+.*");
    }

    /** An indented line that continues the previous list item. */
    private static boolean isContinuation(String l) {
        return l.startsWith("  ") && !l.trim().isEmpty() && !isBullet(l) && !isNumbered(l);
    }

    private static String bulletText(String l) {
        return l.replaceFirst("^\\s*[-*]\\s+", "").trim();
    }

    private static String numberedText(String l) {
        return l.replaceFirst("^\\s*\\d+[.)]\\s+", "").trim();
    }

    private static void appendLast(List<String> items, String more) {
        items.set(items.size() - 1, items.get(items.size() - 1) + " " + more);
    }

    /** Splits **bold** and `code` runs out of a line; an unclosed marker stays as text. */
    public static Inline inline(String s) {
        StringBuilder out = new StringBuilder();
        List<Integer> bold = new ArrayList<>(), code = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            if (s.startsWith("**", i)) {
                int end = s.indexOf("**", i + 2);
                if (end > i + 2) {
                    bold.add(out.length());
                    out.append(s, i + 2, end);
                    bold.add(out.length());
                    i = end + 2;
                    continue;
                }
            } else if (s.charAt(i) == '`') {
                int end = s.indexOf('`', i + 1);
                if (end > i + 1) {
                    code.add(out.length());
                    out.append(s, i + 1, end);
                    code.add(out.length());
                    i = end + 1;
                    continue;
                }
            }
            out.append(s.charAt(i));
            i++;
        }
        return new Inline(out.toString(), ints(bold), ints(code));
    }

    private static int[] ints(List<Integer> l) {
        int[] a = new int[l.size()];
        for (int k = 0; k < a.length; k++) a[k] = l.get(k);
        return a;
    }

}
