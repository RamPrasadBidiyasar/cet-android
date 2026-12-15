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

Font: Mukta (SIL Open Font License, `app/licenses/Mukta-OFL.txt`).
