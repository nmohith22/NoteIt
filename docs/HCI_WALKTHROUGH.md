# NoteIt — 5-Iteration HCI Walkthrough Log

Verified live on Android 33 emulator (`emulator-5554`, `test_avd`, configured to `1080x2400 @ 420dpi`, plus compact/dark/font-scale passes). Evaluated using Impeccable's `critique-rubric.md` (Nielsen's 10 Heuristics 0–4, Cognitive Load 8-item checklist, Personas: Alex / Jordan / Sam / Riley / Casey), `android.md`, and `audit.native.md`.

Note: Emulator captures validate layout, hierarchy, dark/light contrast, font scaling, and navigation; physical hardware is still required to validate gesture feel, refresh rates, and real-device performance.

---

## Iteration 1 — Initial Build Baseline

**Screenshots:** `iter1_home_light.png`, `iter1_search_light.png`, `iter1_jump_checked.png`, `iter1_drawer.png`, `iter1_home_dark.png`

**Heuristic Scores:** Visibility `3`, Real World `3`, Control & Freedom `3`, Consistency `2`, Error Prevention `2`, Recognition `3`, Efficiency `3`, Minimalism `3`, Error Recovery `3`, Help `3` → **28/40**

**Key Findings (P1–P2):**
1. **[P1] Adaptive icon clipping** — Note sheet corners touched the edge of Android's circular mask on cold-start splash. → Scaled `ic_launcher_foreground.xml` vector to `0.72` centered at `(54, 54)`.
2. **[P1] Card preview double-ellipsis (`ones....`)** — `Welcome to NoteIt` cut mid-thought with 4 dots (`body.take(360)` + Compose ellipsis). → Raised card preview cap to 600 chars / 10 lines so concise notes display cleanly.
3. **[P1] Destructive `X` shown on search-highlighted row** — Jumping to `"Olive oil cooking spray"` exposed a remove icon even when the user did not focus the item to edit (Riley/Casey mis-tap risk, Nielsen #5). → Show remove `X` only when focused for editing.
4. **[P1] Missing substring highlight & note context when scrolled into 85 checked items** — Editor jumped to the exact row and showed `2/2`, but the matched substring wasn't highlighted inside the text field and the note title scrolled off-screen (Working Memory Bridge, Nielsen #6). → Added `VisualTransformation` live substring highlighting inside matching checklist rows, plus a sticky collapsed note title in `TopAppBar` (tap to scroll to top).
5. **[P1] Card order instability across theme recreation** — `Welcome to NoteIt` and `Master Grocery & Pantry List` swapped columns between light and dark screenshots. → Added `id DESC` tie-breaker in both `NoteRepository` SQL and `NoteItApp` sort.
6. **[P2] Redundant arrow iconography & verbose search header** — Prose match rows showed the same jump arrow on both left and right sides; badge gray clashed lightly with Sand cards. → Switched prose icon to `AutoMirrored.Outlined.Subject`, jump affordance to `KeyboardArrowRight`, tightened status line to `4 matches in 3 notes · Tap to jump`, and tinted badges via `onSurface.copy(alpha = 0.09f)` so they harmonize on all 8 note colors.
7. **[P2] Drawer switch tap targets & brand subtitle** — Only the `Switch` widget was clickable (Fitts's Law). → Made the entire row clickable with `Role.Switch`, added concise subtitle `Unlimited lists · Search inside notes`.
8. **[P2] Quick-add unreachable when scrolled deep in checked items** — Added `+` button to checklist editor bottom bar to append an item and jump straight to it from anywhere in a 100+ item list.
9. **[P2] 6 AutoMirrored icon deprecation warnings** — Migrated all `Label` and `Subject` icons to `Icons.AutoMirrored.Outlined.*`.

---

## Iteration 2 — Live Highlight & Icon Verification

**Screenshots:** `iter2_home_light.png`, `iter2_search_empty.png`, `iter2_search_light.png`, `iter2_jump_checked.png`, `iter2_home_font13.png`

**Heuristic Scores:** Visibility `3`, Real World `4`, Control & Freedom `3`, Consistency `3`, Error Prevention `3`, Recognition `3`, Efficiency `3`, Minimalism `3`, Error Recovery `3`, Help `3` → **31/40**

**Key Verified Wins:**
- Adaptive launcher icon now sits cleanly inside Android's circular mask with zero clipping.
- Card order remained stable (`Master Grocery & Pantry List` left, `Welcome to NoteIt` right).
- Sticky collapsed title (`Master Grocery & …`) and live `Olive oil` highlight worked directly inside the 85 checked items, with no accidental `X` remove icon.
- `Welcome to NoteIt` preview now reads completely cleanly without 4-dot truncation.
- Search empty state shows live index count (`5 notes and 135 items (91 checked)`).

**Key Findings (P1–P2):**
1. **[P1] False partial token highlight on `Kalamata olives (pitted)`** — Searching `"olive oil"` highlighted `"olive"` inside `"olives"` even though `"oil"` wasn't present on that row! Root cause: `SearchEngine.findHighlightRanges` highlighted any single token without checking full-row token satisfaction. → Added `requireAllTokens` parameter, wired in both checklist and prose callers, plus added regression test in `SearchEngineTest`.
2. **[P1] Bottom bar truncation (`35 active · 85 che...`)** — Adding the quick-add `+` button crowded the bottom bar. → Moved `Convert to text` out of bottom bar (already in overflow `⋮`), moved `"35 active · 85 checked"` into the collapsed `TopAppBar` subtitle, and kept a crisp `"120 items"` badge in the bottom bar with generous spacing.
3. **[P2] Search discovery chips clipped mid-word (`tor`)** — Switched suggestion chips from horizontal scroll to wrapped `FlowRow` with 4 clean examples (`olive oil`, `passport`, `vinegar`, `butter`), and cleaned `Recent notes` prose subtitles to `Note · N words`.
4. **[P2] Inline check/uncheck inside Search lacked feedback/Undo** — Added `SnackbarHost` + Undo snackbar (`"Moved to Checked items"` / `"Moved back to Active"`) right inside `SearchScreen`.
5. **[P2] Card title clipped too early at `font_scale 1.3`** — Raised `NoteCard` title `maxLines` from 2 to 3.
6. **[P2] Slightly stronger jump-highlight amber** — Deepened `activeJumpBg` and `matchHighlightBg` slightly for faster visual lock-on in both light and dark themes.

---

## Iteration 3 — Search Flow, Snackbars & State Resilience

**Screenshots:** `iter3_search_empty.png`, `iter3_jump_checked_light.png`, `iter3_editor_checklist_top.png`, `iter3_inline_toggle_snackbar.png`, `iter3_search_dark.png`

**Heuristic Scores:** Visibility `4`, Real World `4`, Control & Freedom `3`, Consistency `3`, Error Prevention `3`, Recognition `3`, Efficiency `4`, Minimalism `4`, Error Recovery `3`, Help `3` → **34/40**

**Key Verified Wins:**
- Search discovery screen wraps all 4 suggestion chips cleanly (`olive oil`, `passport`, `vinegar`, `butter`) with zero mid-word clipping and crisp `Note · N words` metadata.
- Bottom bar shows `120 items` with generous breathing room; collapsed `TopAppBar` shows `Master Grocery & …` with `35 active · 85 checked` subtitle.
- Checking/unchecking an item directly inside Search shows an instant Undo snackbar and updates the match count live (`2 matches · 2 active`).
- Tapping the sticky TopAppBar title scrolls straight back to the top of the 120-item checklist.

**Key Findings (P0–P2):**
1. **[P0] Search/Editor route lost on theme change / Activity recreation** — Toggling Dark mode while on Search dropped back to Home with an empty search query (`iter3_search_dark.png`). → Promoted section, label, view mode, search query/filter, active route, note/jump IDs, and theme overrides to `rememberSaveable`.
2. **[P0] Checked-item jump overshot/undershot during expand animation** — `iter3_jump_checked_light.png` landed on `Maple syrup` instead of `Olive oil cooking spray` because `animateScrollToItem` ran before the 85 checked items finished recomposing. → Switched to deterministic `pendingJumpItemId` + `snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > targetIndex }` + instant `scrollToItem(targetIndex, -220)`.
3. **[P2] Default Material purple snackbar `Undo` action** — `LightColors` / `DarkColors` omitted `inversePrimary`, so the `Undo` button fell back to default purple. → Set brand amber `inversePrimary` + warm `inverseSurface` / `inverseOnSurface`.
4. **[P2] Faint divider peek above checklist bottom bar** — Added a subtle hairline `HorizontalDivider` on top of the editor bottom bar for crisp visual separation while scrolling.

---

## Iteration 4 — Abstract Redesign ("Index Sculptures") Walkthrough

**Screenshots:** `iter4_home_light.png`, `iter4_home_dark.png`, `iter4_search_light.png`, `iter4_search_dark.png`, `iter4_jump_checked.png`, `iter4_editor_top.png`

**Direction change:** Replaced Google Keep look entirely per explicit user feedback with **Index Sculptures** — Gallery Chalk & Cobalt Ink (light) / Obsidian Studio & Luminous Periwinkle (dark), custom Compose `Canvas` geometric note backdrops, asymmetric sculptural corner radii, oversized masthead + proportional `RatioBar`, full-width pinned poster cards, floating capsule command dock, full-bleed high-contrast Search header with circular orb toggles & match-count orbs, and abstract geometric launcher icon.

**Heuristic Scores:** Visibility `4`, Real World `4`, Control & Freedom `4`, Consistency `3`, Error Prevention `4`, Recognition `4`, Efficiency `4`, Minimalism `4`, Error Recovery `4`, Help `3` → **38/40**

**Key Verified Wins:**
- `rememberSaveable` preserved Search route and `"olive oil"` query seamlessly across Light ↔ Dark Activity recreation (`iter4_search_dark.png`).
- Deterministic `snapshotFlow` + `scrollToItem` jumped dead-center to `"Olive oil cooking spray"` inside 85 checked items (`iter4_jump_checked.png`).
- `Kalamata olives (pitted)` no longer shows a false partial highlight!
- Unmistakably original, abstract, modern identity — zero Google Keep resemblance.

**Key Findings (P1–P2):**
1. **[P1] Low text contrast on Ochre cards (`35 open · 85 done`, `+32 more`, numeral `120`)** — Bright shape accent `#D99500` on light `#FBE9A4` card fill fell below WCAG AA 4.5:1. → Added text-safe `NoteColor.inkAccentColor(isDark)` with high-contrast darkened/lightened hues for every small text readout while keeping vibrant `accentColor` for shapes, strokes, and ratio bars.
2. **[P1] Dark-mode `+` FAB icon & selected Search filter pill text contrast** — Used `surfaceContainerLowest` (dark `#15151B`) on cobalt `#2835F5`. → Forced crisp `Color.White` on both.
3. **[P1] `Welcome to NoteIt` featured poster still truncated with `ones....`** — Raised `isFeatured` prose `maxLines` from `5` to `8` so paragraph reads cleanly.
4. **[P2] Soft bottom scrim behind `FloatingCommandDock`** — Added vertical transparent-to-background gradient behind the floating home dock so scrolled cards and `"stream"` fade smoothly behind it.
5. **[P2] Explicit `OrbToggle` checkmark contrast** — Locked check glyph to `#101014` on luminous dark-mode orbs and `#FFFFFF` on deep light-mode orbs.

---

## Iteration 5 — Final Contrast Polish, Import/Export & Checkbox Styles

**Screenshots:** `iter5_home_light.png`, `iter5_home_dark.png`, `iter5_drawer.png`, `iter5_search_dark.png`, `iter5_editor_top.png`, `iter5_home_font13.png`, `final_drawer_styles_backup.png`, `final_home_paws.png`, `final_editor_paws_search.png`

**Heuristic Scores:** Visibility `4`, Real World `4`, Control & Freedom `4`, Consistency `4`, Error Prevention `4`, Recognition `4`, Efficiency `4`, Minimalism `4`, Error Recovery `4`, Help `3` → **39/40**

**Verified Final State:**
- All AA+ contrast checks pass across Light, Dark, Ochre/Sage/Sky/Lavender cards, cobalt dock button, and selected Search filter pills.
- `Welcome to NoteIt` renders cleanly without trailing double-ellipsis; floating dock sits over a soft vertical fade scrim.
- `font_scale 1.3` scales cleanly with zero overlap or clipped buttons (`iter5_home_font13.png`).
- **Import / Export** added in drawer (`Export backup (.json)`, `Restore backup`, `Import Keep / Docs` supporting Google Keep Takeout `.zip`/`.json` and Google Docs `.docx`/`.html`/`.md`/`.txt`), verified by `ImportExportTest` (fixed `<head>` stripping bug caught by unit tests).
- **Checkbox styles** (`Circles`, `Squares`, `Diamonds`, `Stars`, `Hearts`, `Paws`) added via `LocalCheckboxStyle`, persisted in `SharedPreferences`, verified live across Home cards and Editor (`final_home_paws.png`, `final_editor_paws_search.png`).
- **In-note search** upgraded to unmistakable `Icons.Outlined.Search` icon + auto-focused `Search in this note…` bar (`1/4` verified on `"milk"`).

## `.agents` Rules, Skills & Plugins Audit

- **Ponytail (`AGENTS.md`, `.agents/rules/ponytail.md`, `.agents/skills/ponytail/SKILL.md`)**: Zero extra runtime dependencies, normalized SQLite + chunked reads instead of Room/KSP, pure Kotlin `SearchEngine` & `ImportExportCodec`, dead `indexInLazyColumn` removed, redundant `when else` removed, zero code comments across all source/config/test files.
- **No Code Comments Rule**: Committed to `AGENTS.md`, `GEMINI.md` (import), `.github/copilot-instructions.md`, `.cursorrules`, `.clinerules`, `.cursor/rules/ponytail.mdc`, `.agents/rules/ponytail.md`, `.agents/skills/ponytail/SKILL.md`, and global Gemini/Codex instructions.
- **Impeccable (`.agents/skills/impeccable`)**: Applied `new-work` redesign, `operate.md`, `android.md`, `craft-floor.md`, `critique-rubric.md`, and `audit.native.md`; produced `PRODUCT.md`, `DESIGN.md`, and `.impeccable/design.json`.
- **Graphify (`.agents/skills/graphify`)**: Invoked `.workspace-tools/.venv/Scripts/graphify.exe update NoteIt`; blocked by Windows Application Control policy on this host (`NativeCommandFailed`). Reported rather than bypassed.
- **Playwright (`.agents/skills/playwright`)**: Not used for screenshots because Impeccable `android.md` specifies emulator/device captures via `adb exec-out screencap -p` for native Android apps.
- **Vellurix rule & plugin (`.agents/rules/vellurix.md`, `.agents/plugins/vellurix-dev`)**: Scoped exclusively to `Development/Vellurix` per their own instructions; inspected and intentionally not applied to `NoteIt`.
