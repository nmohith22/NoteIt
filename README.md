# NoteIt

An offline-first Android note-taking and checklist app built with Kotlin, Jetpack Compose, and Material 3.

**[Download NoteIt 1.0.0 for Android](https://github.com/nmohith22/NoteIt/releases/download/v1.0.0/NoteIt-1.0.0.apk)**

## Why NoteIt

- **Unlimited checklists and note length** — Each checklist item is stored as its own normalized SQLite row (`note_items`), removing Google Keep's item cap and avoiding prompts to delete checked items. Long prose notes use chunked `substr()` reads to bypass Android's 2 MB `CursorWindow` limit.
- **Search inside every note** — Search results show matching checklist items and prose lines inline with open/done counts, filter chips, inline check-off with Undo, and deterministic jump-to-match that auto-expands Checked items and opens the live in-note find bar.
- **Abstract "Index Sculptures" UI** — Cool Gallery Chalk light mode and Obsidian Studio dark mode, deterministic Compose `Canvas` note geometry, asymmetric corner silhouettes, proportional completion bars, floating command dock, and 7 graphic note themes (`Plain`, `Market`, `Horizon`, `Rhythm`, `Atlas`, `Confetti`, `Kitchen`).
- **Customizable app theme, colors, and checkboxes** — `System` / `Light` / `Dark` modes, 5 accent palettes (`Cobalt`, `Vermilion`, `Emerald`, `Iris`, `Amber`), Android 12+ Dynamic Color toggle, and 6 vector checkbox styles (`Circles`, `Squares`, `Diamonds`, `Stars`, `Hearts`, `Paws`).
- **SUMEE-inspired spring motion** — Staggered bouncy entrances, tactile press squish, animated ratio bars, pop-burst toggles, `AnimatedContent` slide+scale transitions, and full Reduce Motion respect.
- **Backup & import** — Lossless NoteIt `.json` export/restore, Google Keep Takeout `.zip`/`.json` import, and Google Docs `.docx`/`.html`/`.md`/`.txt` import via Android SAF (zero storage permissions required).

## Build & Run Locally

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

To refresh the local `releases/` APK and README download link in one step:

```powershell
.\scripts\update_release.ps1
```

## CI & Automated Releases

[`.github/workflows/release-and-test.yml`](.github/workflows/release-and-test.yml) runs on pushes to `main` and manual dispatch:

1. Runs JVM unit tests (`testDebugUnitTest`) and builds the APK (`assembleDebug`).
2. Runs live Android emulator regressions (`tests/android_regression.py`) checking launch stability, accessibility checkbox semantics, and live toggle state.
3. Runs headless Playwright checks (`tests/playwright_check.mjs`) verifying the release page preview and download link markup on desktop and mobile viewports.
4. Saves the newest APK to `releases/NoteIt-<version>.apk`.
5. Publishes a GitHub Release tagged `v<version>` with the APK attached.
6. Updates the download link in `README.md` to point straight to the newest GitHub Release APK.

## Docs

- [`PRODUCT.md`](PRODUCT.md)
- [`DESIGN.md`](DESIGN.md)
- [`docs/HCI_WALKTHROUGH.md`](docs/HCI_WALKTHROUGH.md)
