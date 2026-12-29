# NoteIt — Design System ("Index Sculptures")

## Direction & Mode

- **Mode**: Operate (task speed, unlimited-list scanability, instant jump-to-match search).
- **Identity**: Abstract editorial canvas — cool Gallery Chalk (`#F3F3EE`) in light mode, deep Obsidian Studio (`#0D0D11`) in dark mode, Cobalt Ink (`#2835F5`) / Luminous Periwinkle (`#9EA6FF`) primary accents, Vermilion (`#FF5A36`) secondary accent, Emerald (`#0E9F6E`) tertiary accent.
- **Signature Language**:
  - Deterministic Compose `Canvas` geometric note backdrops (`NoteGeometryBackdrop`) using overlapping circles, quarter-arcs, diagonal capsules, and crisp stroke hairlines derived from `note.id`.
  - Asymmetric sculptural card corner radii (`sculpturalShape`): alternating `30dp / 6dp / 30dp / 18dp` silhouettes.
  - Proportional `RatioBar` showing open vs. done items on the masthead, featured posters, and editor header (celebrates large living lists without limits or warnings).
  - Elevated floating command dock (`FloatingCommandDock`) centered at the bottom of Home and Editor over a soft vertical fade scrim.
  - Full-bleed high-contrast Search header (`palette.dockBg`) with accent focus line, oversized match-count orbs, and electric highlight blocks.
  - 6 selectable, persisted checkbox glyph styles (`Circles`, `Squares`, `Diamonds`, `Stars`, `Hearts`, `Paws`) delivered globally via `LocalCheckboxStyle` using consistent vector/Material stroke iconography (zero emoji stand-ins).

## Color Tokens

### Light Theme — Gallery Chalk & Cobalt Ink
- `background` / `surface`: `#F3F3EE`
- `onBackground` / `onSurface`: `#101014`
- `primary`: `#2835F5` (`onPrimary`: `#FFFFFF`)
- `secondary`: `#FF5A36`
- `tertiary`: `#0E9F6E`
- `inverseSurface`: `#141419` / `inverseOnSurface`: `#F4F4F0` / `inversePrimary`: `#A8B0FF`
- `dockBg`: `#121217` / `dockFg`: `#F4F4F0` / `dockAccent`: `#FF5A36`
- `matchHighlightBg`: `#2835F5` / `matchHighlightFg`: `#FFFFFF` / `activeJumpBg`: `#DCE0FF`

### Dark Theme — Obsidian Studio & Luminous Periwinkle
- `background` / `surface`: `#0D0D11`
- `onBackground` / `onSurface`: `#F2F2EC`
- `primary`: `#9EA6FF` (`onPrimary`: `#0B115E`)
- `secondary`: `#FF886B`
- `tertiary`: `#56DDA8`
- `inverseSurface`: `#F2F2EC` / `inverseOnSurface`: `#141419` / `inversePrimary`: `#2835F5`
- `dockBg`: `#F2F2EC` / `dockFg`: `#101015` / `dockAccent`: `#2835F5`
- `matchHighlightBg`: `#9EA6FF` / `matchHighlightFg`: `#0A0D3D` / `activeJumpBg`: `#23285C`

### Note Surface Tones (`surface` / shape `accent` / AA+ text `inkAccent`)
| Key | Light Surface | Light Ink Accent | Dark Surface | Dark Ink Accent |
|---|---|---|---|---|
| `default` | `#FFFFFF` | `#1B27C9` | `#15151B` | `#B5BCFF` |
| `sand` | `#FBE9A4` | `#704A00` | `#342B0E` | `#FCD973` |
| `sage` | `#C9F2DE` | `#065E41` | `#123023` | `#7CF0C2` |
| `sky` | `#CCDCFF` | `#173A9E` | `#162749` | `#A0BEFF` |
| `lavender` | `#E0D5FF` | `#4B24A8` | `#281E47` | `#CBB6FF` |
| `rose` | `#FFD1CA` | `#941B14` | `#421C1B` | `#FFAEA7` |
| `peach` | `#FCD2B4` | `#943305` | `#402516` | `#FFBF94` |
| `slate` | `#DDE1E8` | `#333C4D` | `#1F232C` | `#C4CCD9` |

## Typography & Accessibility

- Roboto system face mapped to Material 3 roles in `sp` units (scales cleanly at `font_scale 1.3`).
- Tabular numerals (`fontFeatureSettings = "tnum"`) on every item count, match count, and `1/N` find indicator.
- Minimum `48 × 48 dp` touch targets on all toggles, icon buttons, and dock controls.
- Full-row `Role.Switch` targets for theme switches, `Role.Checkbox` semantics for `OrbToggle`.
- Honors Android `ANIMATOR_DURATION_SCALE == 0f` (Reduce Motion) via `LocalReduceMotion`.
- Edge-to-edge system bar insets, IME padding, and predictive/system Back handling everywhere.
