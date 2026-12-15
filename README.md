# CET अभ्यास (CET Abhyas)

Offline Android practice app for the Rajasthan CET Graduation exam (16–18 January 2027).
Plain Android framework Java built with Maven, like `../blueprint-android`.

Design: `docs/design.md`. Visual reference: `CET-college/design-canvas/`. Plan: `docs/superpowers/plans/`.

## Build

```
cd app
./build-apk.sh            # tests + signed APK in app/dist/CET-Abhyas.apk
./build-apk.sh --install  # also installs on a phone connected with USB debugging
```

Needs JDK 11+, Maven, and Android SDK platform 30 with build-tools 30.0.3.
The signing key is created on first build in `~/.config/cet-abhyas`; keep it, or updates will not install over the old app.

The APK is about 11 MB: the 14 notes PDFs (48 MB) compress well inside it.

## Install on a phone

1. On the phone: Settings → About phone → tap "Build number" seven times, then turn on Developer options → USB debugging.
2. Connect it with USB, accept the prompt on the phone, then run `./build-apk.sh --install` in `app/`.
3. Or copy `app/dist/CET-Abhyas.apk` to the phone and open it (allow "install unknown apps" for the file manager).

## Refreshing the content

```
python3 tools/pack_bank.py   # question_bank_v2.json → app/src/main/assets/bank.tsv
tools/copy_notes.sh          # Notes/*.pdf → assets/notes/, and rebuilds assets/notes_index.tsv
```

`copy_notes.sh` finds each chapter's start page in the PDFs and takes the titles from `tools/notes_titles.tsv`
(typed from each PDF's contents page, because the PDFs' text layer garbles Hindi). It stops with an error when a PDF's
chapter count no longer matches that file; update the file and run it again. `NotesBankLinkTest` checks that every
topic a chapter links to exists in the bank.

## Screens

Home (आज) · Subjects (विषय) → Topic → Practice · Notes → PDF reader · Mocks (मॉक) → live mock → analysis ·
Revision (रिवीजन) · Progress (प्रगति) → Settings. Progress is stored in the app's private files only; nothing leaves the phone.

Font: Mukta (SIL Open Font License, `app/licenses/Mukta-OFL.txt`).
