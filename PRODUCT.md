# NoteIt — Product Context

> Note: Created autonomously during `/goal` execution directly from the user's brief (no interactive interview available). Assumptions are labeled inline.

## Product

**NoteIt** is a local-first, offline-capable Android note-taking and checklist app inspired by Google Keep, built in Kotlin + Jetpack Compose + Material 3.

## Problem & Differentiators

1. **No length or checklist item limit**: Google Keep blocks adding new items to long checklists and prompts users to delete checked items. NoteIt stores each checklist item as its own normalized SQLite row and reads long prose bodies in chunks, removing both Google Keep's item cap and Android's 2 MB `CursorWindow` row limit. Users are never forced to delete checked items.
2. **Search that takes you *inside* the note**: Google Keep only shows note cards containing a match, forcing users to open long notes and manually scan hundreds of items. NoteIt displays **every matching checklist item and text snippet inline** in search results (highlighting matched terms and showing Active vs. Checked state + match counts), filters results by state/type, and **jumps straight to and highlights the exact matched item** when tapped — including auto-expanding the Checked items section and providing an in-note Find bar (`prev / next`, `1 / N`).

## Familiar Behaviors (Google Keep parity)

- Pinned and Others sections in staggered 2-column grid or single-column list view
- Top pill search bar with navigation drawer (Notes, Archive, Trash, Labels) and view toggle
- Quick-capture bottom bar + single primary FAB
- Color-coded notes (8 muted tonal tints adapted for both Light and Dark themes)
- Checklists with collapsible Checked items, auto-save on change/back, Enter-to-add, Backspace-on-empty-to-remove, multi-line paste split, drag/move reorder, convert Note ↔ List, optional Uncheck all / Delete checked actions
- Undo/Redo inside the editor; Undo snackbars for archive, trash, discard empty note, and delete-checked
- Multi-select contextual actions via long-press (Pin, Archive, Color, Label, Trash)
- Labels, Duplicate, Share via Android share sheet
- Edge-to-edge layout, IME insets, predictive/system Back, Light + Dark themes (with Dynamic Color on Android 12+)

## Target Users & Assumptions

- *Assumption*: Primary user maintains long-running living lists (groceries, pantry, packing, reading, tasks, logs) with hundreds or thousands of checked and unchecked items on an Android phone.
- *Assumption*: Local-only storage (no cloud sync, account, or backend required in v1 — Ponytail YAGNI).
- *Assumption*: Minimum SDK 24, target/compile SDK 36; verified on Android 33 emulator (`test_avd`).

## Design Commitments

- **Mode**: Operate (task speed, scanability, earned familiarity over novelty).
- **Platform**: Native Android Material 3 — standard components, 48 dp touch targets, `sp` typography, Roboto, tonal elevation, dynamic color with warm paper/amber static fallback.
- **No artificial caps**: Never display warnings telling the user to delete checked items or shorten a note.
