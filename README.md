# CET अभ्यास (CET Abhyas)

Offline Android practice app for the Rajasthan CET Graduation exam (16–18 January 2027).
Plain Android framework Java built with Maven, like `../blueprint-android`.

Design: `docs/design.md`. Visual reference: `CET-college/design-canvas/`. Plan: `docs/superpowers/plans/`.

## Screenshots

The progress and scores shown are sample data.

| Home | Subjects | Practice | Notes |
|---|---|---|---|
| <img src="docs/screenshots/home.webp" width="200" alt="Home: days left, today's plan and what to study next"> | <img src="docs/screenshots/subjects.webp" width="200" alt="Subjects with how much of each is done"> | <img src="docs/screenshots/practice.webp" width="200" alt="A statement-based practice question"> | <img src="docs/screenshots/reader.webp" width="200" alt="A Hindi grammar chapter in the notes reader"> |

| Mock tests | Mock result | Revision | Progress |
|---|---|---|---|
| <img src="docs/screenshots/mocks.webp" width="200" alt="Mock test plan up to the exam"> | <img src="docs/screenshots/analysis.webp" width="200" alt="Mock result with score, trend and lessons"> | <img src="docs/screenshots/revision.webp" width="200" alt="Revision of past mistakes and flashcards"> | <img src="docs/screenshots/progress.webp" width="200" alt="Readiness score, subjects and streak"> |

## Build

```
cd app
./build-apk.sh            # tests + signed APK in app/dist/CET-Abhyas.apk
./build-apk.sh --install  # also installs on a phone connected with USB debugging
```

Needs JDK 11+, Maven, and Android SDK platform 30 with build-tools 30.0.3.
The signing key is created on first build in `~/.config/cet-abhyas`; keep it, or updates will not install over the old app.

The APK is about 2 MB.

## Install on a phone

1. On the phone: Settings → About phone → tap "Build number" seven times, then turn on Developer options → USB debugging.
2. Connect it with USB, accept the prompt on the phone, then run `./build-apk.sh --install` in `app/`.
3. Or copy `app/dist/CET-Abhyas.apk` to the phone and open it (allow "install unknown apps" for the file manager).

## Refreshing the content

```
python3 tools/pack_bank.py   # question_bank_v2.json + past_papers.json → app/src/main/assets/bank.tsv
python3 tools/pack_notes.py  # Notes-Source.zip → app/src/main/assets/notes/ (chapter HTML, stylesheet, fonts, SVG diagrams, index.tsv)
```

The notes are read in the app, not as PDFs, but they look like the PDFs: the reader shows each chapter's section of
the notes book HTML (the page that was printed to PDF) in a WebView, with the same stylesheet, the subject's colour theme
and the Noto Serif / Sans Devanagari fonts, reflowed to the phone. `pack_notes.py` reads the notes source
(`manifest.json`, `fonts/`, each subject's book HTML and SVG diagrams) and writes `book.css` (the book's stylesheet plus
`tools/notes_screen.css`, the phone overrides), each subject's `theme.css`, one HTML file per reading chapter plus
`quick.html` (the book's quick-reference section) and the diagrams as SVG without their embedded fonts. Chapter order,
titles and types come from the manifest; the script checks each HTML section's title against it. The bank topics each
chapter practises come from `tools/notes_topics.tsv`, which the script warns about when a chapter has no row.
Corrections to the books and pages written only for the app (the December 2026 update, extra quick tables, the civic
quick page) are in `tools/notes_updates.py` and `tools/notes_extra/`; the PDFs do not have them. Pack the bank before the notes. The
PYQ, new-format and practice chapters are not shipped as text: their questions are already in the bank, and the Notes
screen opens them as practice sets. `NotesBankLinkTest` checks that every linked topic and question set exists and that
every chapter, diagram and font file is shipped.

## Screens

Home (आज) · Subjects (विषय) → Topic → Practice · Notes → chapter reader · Mocks (मॉक: 20 mocks | पुराने पेपर: 8 Graduation papers
held in 2024 and January 2023, and three 12th level papers of December 2026) → live paper → analysis ·
Revision (रिवीजन) · Progress (प्रगति) → Settings. Progress is stored in the app's private files only; nothing leaves the phone.

Font: Mukta (SIL Open Font License, `app/licenses/Mukta-OFL.txt`).
