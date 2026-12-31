#!/usr/bin/env python3
"""Packs the notes Markdown sources into the app's assets.

Input: Notes-Source.zip (or its extracted folder) with manifest.json, fonts/, and per subject the book HTML
(<section class="chapter"> per chapter, in manifest order, then the quick reference) and diagrams/*.svg. Output, under app/src/main/assets/notes/:
  index.tsv            subjectCode, key, chapterNo, title, type, topics, description   (one row per chapter;
                       the quick reference is chapter 0 with type "quick")
  book.css             the notes stylesheet (mobile.css as inlined in the book HTML, fonts from fonts/) followed by
                       tools/notes_screen.css (phone-screen overrides)
  fonts/*.woff2        Noto Serif / Sans Devanagari, as used by the PDFs
  <code>/theme.css     the subject's colour theme (:root variables)
  raj/theme.css        tools/notes_raj_theme.css: the theme of the Rajasthan subjects' quick notes (they have no book)
  <code>/NN.html       one chapter section of the subject's book HTML (the page that was printed to PDF), NFC
  <code>/quick.html    the book's last section, the quick reference (त्वरित पुनरावृत्ति)
  <code>/diagrams/*.svg the chapters' diagrams, without their embedded fonts
Topics come from tools/notes_topics.tsv (subjectCode, chapterNo, topics). Corrections to the books and chapters written
for the app come from tools/notes_updates.py and tools/notes_extra/. Pack the bank first: question chapters are counted
from bank.tsv.

Run: python3 tools/pack_notes.py [path/to/Notes-Source.zip]
"""
import json
import os
import re
import shutil
import sys
import unicodedata
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import notes_updates  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "assets", "notes")
DEFAULT = "/Users/B0296099/Documents/Learning/CET-college/App-Data/Notes-Source.zip"


def nfc(s):
    return unicodedata.normalize("NFC", s)


class Source:
    """Reads files from the zip (or a folder) by their path below Notes-Source/."""

    def __init__(self, path):
        self.zip = zipfile.ZipFile(path) if path.endswith(".zip") else None
        self.dir = None if self.zip else path
        if self.zip:
            names = self.zip.namelist()
            self.prefix = "Notes-Source/" if any(n.startswith("Notes-Source/") for n in names) else ""

    def read(self, rel):
        if ".." in rel.split("/") or rel.startswith("/"):
            raise ValueError("unsafe path in manifest: " + rel)
        if self.zip:
            return self.zip.read(self.prefix + rel)
        with open(os.path.join(self.dir, rel), "rb") as f:
            return f.read()


def topics_table():
    out = {}
    with open(os.path.join(ROOT, "tools", "notes_topics.tsv"), encoding="utf-8") as f:
        for line in f:
            if line.startswith("#") or not line.strip():
                continue
            code, no, topics = (line.rstrip("\n").split("\t") + [""])[:3]
            out[(code, int(no))] = nfc(topics)
    return out


SECTION = re.compile(r'<section class="chapter"[^>]*>(.*?)</section>', re.S)
THEME = re.compile(r":root\{--primary:[^}]*\}")
FONT_FACE = re.compile(r"@font-face\{[^}]*\}")


def text_of(html):
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", "", html)).strip()


def book_parts(html):
    """(stylesheet without the theme, theme :root block, chapter sections) of one subject's book HTML."""
    styles = re.findall(r"<style[^>]*>(.*?)</style>", html, re.S)
    if len(styles) != 1:
        raise RuntimeError("expected one <style> block, found %d" % len(styles))
    themes = THEME.findall(styles[0])
    if not themes:
        raise RuntimeError("no theme :root block")
    return THEME.sub("", styles[0]).strip(), themes[-1], SECTION.findall(html)


def chapter_html(section):
    """A chapter section for the phone: tables wrapped so a wide one scrolls sideways inside the page."""
    section = re.sub(r"<table>", '<div class="tw"><table>', section)
    return nfc(re.sub(r"</table>", "</table></div>", section)).strip() + "\n"


def extra(name):
    with open(os.path.join(ROOT, "tools", "notes_extra", name), encoding="utf-8") as f:
        return chapter_html(f.read())


def new_format_counts():
    out = {}
    with open(os.path.join(ROOT, "app", "src", "main", "assets", "bank.tsv"), encoding="utf-8") as f:
        for line in f:
            r = line.split("\t")
            if r[1] == "notes_new_format":
                out[r[4]] = out.get(r[4], 0) + 1
    return out


def add_chapters(rows):
    """Writes the chapters of notes_updates.ADDED and puts their index rows after the given key."""
    counts = new_format_counts()
    for after, name, row in notes_updates.ADDED:
        row = [nfc(x.replace("{n}", str(counts.get(row[0], 0)))) for x in row]
        if name:
            target = "quick" if row[4] == "quick" else "%02d" % int(row[2])
            with open(os.path.join(OUT, row[0], target + ".html"), "w", encoding="utf-8") as f:
                f.write(extra(name))
        rows.insert([r[1] for r in rows].index(after) + 1, row)


def slim_svg(svg):
    """Drops the base64 fonts embedded in each diagram (~170 KB each); the phone's own Noto Devanagari draws the text."""
    return FONT_FACE.sub("", svg.decode("utf-8")).encode("utf-8")


def main():
    src = Source(sys.argv[1] if len(sys.argv) > 1 else DEFAULT)
    manifest = json.loads(src.read("manifest.json"))
    topics = topics_table()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(os.path.join(OUT, "fonts"))
    rows, problems, diagrams, css = [], [], 0, None
    with open(os.path.join(ROOT, "tools", "notes_screen.css"), encoding="utf-8") as f:
        screen = f.read()
    for s in manifest["subjects"]:
        chapters = sorted(s.get("chapters") or [], key=lambda c: int(c["order"]))
        if not chapters:
            continue  # the two question banks: their questions are already in the bank
        code = s["subject_code"]
        folder = os.path.dirname(s["html"])
        style, theme, sections = book_parts(src.read(s["html"]).decode("utf-8"))
        if css is None:
            css = style
        elif style != css:
            problems.append(code + ": stylesheet differs from the first subject's")
        if len(sections) != len(chapters) + 1:
            problems.append("%s: %d sections for %d chapters + quick reference" % (code, len(sections), len(chapters)))
            continue
        sdir = os.path.join(OUT, code)
        os.makedirs(os.path.join(sdir, "diagrams"))
        with open(os.path.join(sdir, "theme.css"), "w", encoding="utf-8") as f:
            f.write(theme + "\n")
        for c, section in zip(chapters, sections):
            no = int(c["order"])
            kind = c["type"]
            h1 = re.search(r"<h1[^>]*>(.*?)</h1>", section, re.S)
            if not h1 or nfc(text_of(h1.group(1))) != nfc(text_of(c["title"])):
                problems.append("%s %d: section title %r is not %r" % (code, no, h1 and text_of(h1.group(1)), c["title"]))
            target_code, target_no = code, no
            if code == "ca" and no == 11:
                target_code, target_no = "civic", 1
                section = re.sub(r'(<div class="chap-num">)11(</div>)', r'\g<1>01\2', section, count=1)
                section = re.sub(r'(<div class="chap-kicker">)अध्याय 11(</div>)', r'\g<1>अध्याय 1\2', section, count=1)
                tdir = os.path.join(OUT, target_code)
                os.makedirs(os.path.join(tdir, "diagrams"), exist_ok=True)
                with open(os.path.join(tdir, "theme.css"), "w", encoding="utf-8") as f:
                    f.write(theme + "\n")
            else:
                tdir = sdir
            if kind == "notes":
                html = notes_updates.fix("%s/%02d" % (target_code, target_no), chapter_html(section))
                with open(os.path.join(tdir, "%02d.html" % target_no), "w", encoding="utf-8") as f:
                    f.write(html)
                for name in re.findall(r'<img src="diagrams/([^"/]+\.svg)"', html):
                    out = os.path.join(tdir, "diagrams", name)
                    if not os.path.exists(out):
                        with open(out, "wb") as f:
                            f.write(slim_svg(src.read(folder + "/diagrams/" + name)))
                        diagrams += 1
            if (target_code, target_no) not in topics:
                problems.append("no topics row for %s %d" % (target_code, target_no))
            rows.append([target_code, "%s/%02d" % (target_code, target_no), str(target_no), nfc(c["title"]), kind,
                         topics.get((target_code, target_no), ""), nfc(c.get("description", ""))])
        with open(os.path.join(sdir, "quick.html"), "w", encoding="utf-8") as f:
            f.write(notes_updates.fix(code + "/quick", chapter_html(sections[-1])))
            if code in notes_updates.QUICK_MORE:
                f.write(extra(notes_updates.QUICK_MORE[code]))
        rows.append([code, code + "/quick", "0", "त्वरित पुनरावृत्ति", "quick", "", "पूर्ण रूप, शॉर्टकट और एक-पंक्ति तथ्य"])
    add_chapters(rows)
    fonts = sorted(set(re.findall(r"url\('\.\./fonts/([^']+)'\)", css)))
    for name in fonts:
        with open(os.path.join(OUT, "fonts", name), "wb") as f:
            f.write(src.read("fonts/" + name))
    os.makedirs(os.path.join(OUT, "raj"))
    shutil.copyfile(os.path.join(ROOT, "tools", "notes_raj_theme.css"), os.path.join(OUT, "raj", "theme.css"))
    with open(os.path.join(OUT, "book.css"), "w", encoding="utf-8") as f:
        f.write(css.replace("url('../fonts/", "url('fonts/") + "\n\n" + screen)
    for p in problems:
        print("WARNING:", p)
    with open(os.path.join(OUT, "index.tsv"), "w", encoding="utf-8") as f:
        for r in rows:
            f.write("\t".join(x.replace("\t", " ").replace("\n", " ") for x in r) + "\n")
    print("%d chapters, %d diagrams, %d fonts → %s" % (len(rows), diagrams, len(fonts), OUT))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
