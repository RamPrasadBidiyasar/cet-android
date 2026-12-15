#!/usr/bin/env python3
"""Packs the notes Markdown sources into the app's assets.

Input: Notes-Source.zip (or its extracted folder) with manifest.json, <subject>/chapters/*.md, diagrams/*.svg and
cheat_sheet_source.md. Output, under app/src/main/assets/notes/:
  index.tsv            subjectCode, key, chapterNo, title, type, topics, description   (one row per chapter;
                       the quick reference is chapter 0 with type "quick")
  <code>/NN.md         chapter Markdown, NFC, with diagram links rewritten to img/<name>.png
  <code>/quick.md      the "One-page cheat sheet" part of cheat_sheet_source.md
  <code>/img/*.png     diagrams rendered from SVG with macOS Quick Look (qlmanage) and cropped to the drawing (tools/crop_top.swift)
Topics come from tools/notes_topics.tsv (subjectCode, chapterNo, topics).

Run: python3 tools/pack_notes.py [path/to/Notes-Source.zip]
"""
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import unicodedata
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "assets", "notes")
DEFAULT = "/Users/B0296099/Documents/Learning/CET-college/App-Data/Notes-Source.zip"
DIAGRAM_WIDTH = 960
IMG = re.compile(r"^!\[([^\]]*)\]\(diagrams/([^)]+)\.svg\)\s*$")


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


def crop_tool(tmp):
    """Compiles tools/crop_top.swift once per run (sips ignores --cropOffset and crops from the centre)."""
    exe = os.path.join(tmp, "crop_top")
    if not os.path.exists(exe):
        subprocess.run(["swiftc", "-O", os.path.join(ROOT, "tools", "crop_top.swift"), "-o", exe], check=True, capture_output=True)
    return exe


def render_svg(svg_bytes, png_path, tmp):
    """SVG → PNG at DIAGRAM_WIDTH. Quick Look draws into a square, fitted to its width from the top; keep that part."""
    m = re.search(rb'viewBox="0 0 ([\d.]+) ([\d.]+)"', svg_bytes[:400])
    w, h = (float(m.group(1)), float(m.group(2))) if m else (1.0, 1.0)
    if m and h > w:
        # Quick Look fits the drawing to the square's width and cuts what falls below, so widen a tall
        # drawing's canvas to a square (blank on the right); the crop below keeps only the drawing.
        head = svg_bytes[:400].replace(m.group(0), b'viewBox="0 0 ' + m.group(2) + b' ' + m.group(2) + b'"', 1)
        head = re.sub(rb'(<svg[^>]*?\swidth=")[\d.]+(")', lambda x: x.group(1) + m.group(2) + x.group(2), head, count=1)
        svg_bytes = head + svg_bytes[400:]
    src = os.path.join(tmp, "d.svg")
    with open(src, "wb") as f:
        f.write(svg_bytes)
    size = 1260
    subprocess.run(["qlmanage", "-t", "-s", str(size), "-o", tmp, src], check=True, capture_output=True)
    thumb = src + ".png"
    if not os.path.exists(thumb):
        raise RuntimeError("Quick Look did not render " + png_path)
    long_side_w = w >= h
    crop_w = size if long_side_w else round(size * w / h)
    crop_h = round(size * h / w) if long_side_w else size
    subprocess.run([crop_tool(tmp), thumb, thumb, str(crop_w), str(crop_h)], check=True, capture_output=True)
    subprocess.run(["sips", "--resampleWidth", str(min(DIAGRAM_WIDTH, crop_w)), thumb, "--out", png_path], check=True, capture_output=True)
    os.remove(thumb)


def rewrite(md):
    lines = []
    for line in nfc(md).split("\n"):
        m = IMG.match(line)
        lines.append("![%s](img/%s.png)" % (m.group(1), m.group(2)) if m else line)
    return "\n".join(lines).rstrip() + "\n"


def quick(md):
    md = nfc(md)
    i = md.find("## One-page cheat sheet")
    if i < 0:
        return None
    body = md[i:].split("\n", 1)[1] if "\n" in md[i:] else ""
    return body.strip() + "\n"


def main():
    src = Source(sys.argv[1] if len(sys.argv) > 1 else DEFAULT)
    manifest = json.loads(src.read("manifest.json"))
    topics = topics_table()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(OUT)
    rows, problems, diagrams = [], [], 0
    with tempfile.TemporaryDirectory() as tmp:
        for s in manifest["subjects"]:
            chapters = s.get("chapters") or []
            if not chapters:
                continue  # the two question banks: their questions are already in the bank
            code = s["subject_code"]
            sdir = os.path.join(OUT, code)
            os.makedirs(os.path.join(sdir, "img"))
            for c in chapters:
                no = int(c["order"])
                key = "%s/%02d" % (code, no)
                kind = c["type"]
                if kind == "notes":
                    md = rewrite(src.read(c["file"]).decode("utf-8"))
                    with open(os.path.join(sdir, "%02d.md" % no), "w", encoding="utf-8") as f:
                        f.write(md)
                    for name in re.findall(r"\]\(img/([^)]+)\.png\)", md):
                        png = os.path.join(sdir, "img", name + ".png")
                        if not os.path.exists(png):
                            render_svg(src.read(os.path.dirname(os.path.dirname(c["file"])) + "/diagrams/" + name + ".svg"), png, tmp)
                            diagrams += 1
                t = topics.get((code, no), "")
                if (code, no) not in topics:
                    problems.append("no topics row for %s %d" % (code, no))
                rows.append([code, key, str(no), nfc(c["title"]), kind, t, nfc(c.get("description", ""))])
            q = s.get("quick_reference")
            if q:
                text = quick(src.read(q).decode("utf-8"))
                if text:
                    with open(os.path.join(sdir, "quick.md"), "w", encoding="utf-8") as f:
                        f.write(text)
                    rows.append([code, code + "/quick", "0", "त्वरित पुनरावृत्ति", "quick", "", "पूर्ण रूप, शॉर्टकट और एक-पंक्ति तथ्य"])
                else:
                    problems.append("no cheat sheet heading in " + q)
    for p in problems:
        print("WARNING:", p)
    with open(os.path.join(OUT, "index.tsv"), "w", encoding="utf-8") as f:
        for r in rows:
            f.write("\t".join(x.replace("\t", " ").replace("\n", " ") for x in r) + "\n")
    print("%d chapters, %d diagrams → %s" % (len(rows), diagrams, OUT))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
