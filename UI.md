# UI.md - UI engineering handbook for Renewals

> **What this file is.** A detailed record of how the UI of this app was designed, built,
> verified and repaired - the method, the decisions, the dead ends and the lessons - so the
> same work never has to be done twice and so the *procedure* can be reused on other apps
> without copying this app's visual identity.
>
> **Companions:** `theme.md` is the portable visual specification (tokens, palettes, variation
> matrix). `log.md` is the chronological build record. `context.md` holds decisions and
> constraints. `docs/UI_QA_CHECKLIST.md` is the device-verification checklist. `UI.md` (this
> file) is the bridge: why the design is what it is and how to repeat the process safely.

---

## 0. How to use this file

- **Before touching the UI:** read sections 2-4 so you understand the token pipeline and the
  invariants you must not break.
- **Before adding a screen or component:** read section 10 (guardrails) and section 9
  (maintenance recipes).
- **Before starting another app:** read sections 6-7. They are deliberately about *process*,
  not about this app's look.
- **When something breaks visually:** read section 5 first; most problems here have already
  happened once and are recorded with their root cause and fix.
- **Before claiming a UI task is done:** run section 8's verification protocol.

This app's look should stay here. Other apps should reuse the *procedure*: semantic tokens,
independent design axes, contrast automation, a component kit before screens, and an early
verification harness.

---

## 1. The short version

The UI is a small design system, not a collection of screens that happen to match:

1. **Everything is a semantic token.** Screens never say "this is #0E8F6E"; they say
   `tokens.primary`, `tokens.muted`, `tokens.onHero`.
2. **Appearance is split into independent axes.** Palette theme x light/dark x accent x
   surface effect. Any combination is legal and must stay readable.
3. **Readability is computed, not eyeballed.** Accent-derived text is pushed through a
   contrast solver against every surface it can appear on, and a unit test asserts the
   solver's guarantees.
4. **One typeface, one spacing scale, one shape language.** Hierarchy comes from size,
   weight and tracking - never from mixing fonts or ad-hoc paddings.
5. **The chrome is a typed shell.** Screens are content; the dock, rail, two-pane layout,
   top bars and snackbar host are owned by the shell.
6. **Every visual rule is verified on a device.** Compose previews time out in this
   environment, so emulator screenshots are the source of truth.

The result: 9 themes, 11 accents, 6 persisted effect keys collapsing to two surface treatments,
light/dark, 4 locales, one font family, 178 unit tests in 35 suites, and no raw hex colors
anywhere in screens, shell or widget.

---

## 2. Architecture at a glance

### 2.1 Layers and folders

```
ui/theme/         Layer 1 tokens: colour seeds/resolver, Material 3 host, typography,
                  shapes, spacing/metrics, motion and semantic haptics
ui/components/    shared controls, cards, inputs, labels, dialogs, charts and chrome
ui/shell/         adaptive shell: NavigationBar/rail, FAB, snackbar, typed routes,
                  navigation policy and two-pane detail
ui/screens/       feature screens - consume tokens/components, own layout and state
data/ domain/ ... feature logic, persistence, pure math
```

Rules that keep the layers honest:

- `ui/theme` owns tokens and the Material 3 host without importing screens or feature data;
  `ui/components` consume tokens and take plain values, not repositories.
- Screens never draw their own chrome and never hardcode colors, strings, or spacing values
  that exist as tokens.
- The widget and the reminder notification use `RenewalColorResolver` over the same Layer 1
  palette as the Compose theme, so the product is visually one thing even outside the app.

### 2.2 Data flow

```
SettingsRepository (DataStore)          Room (items, payments, templates, price history, drafts)
        |                                        |
        v                                        v
                 AppViewModel (StateFlows)
                        |
                        v
MainActivity collects theme / accent / effect / mode
                        |
                        v
RenewalsTheme(themeKey, accentKey, effectKey, darkTheme, reducedMotion)
                        |
        +---------------+----------------+----------------+
        v               v                v                v
   RenewalShell     screens       dialogs/sheets     widget/worker
                                              (RenewalColorResolver)
```

- Settings are persisted as **keys**, never as colors: `theme_mode`, `app_theme_key`,
  `accent_key`, `ui_effect`. The palette is derived from the keys at runtime.
- `MainActivity` is the only place that wires keys to the theme. Screens read
  `RenewalTheme.colors` / `.typography` / `.shapes` / `.treatment` / `.reducedMotion` /
  `.haptics` and `MaterialTheme`.
- Widgets and notifications cannot compose the app theme, so they resolve colors through
  `RenewalColorResolver.colors(...)` / `.primaryArgb(...)` (and the other ARGB accessors).

### 2.3 The theme pipeline

```
ThemeKey / AccentKey seeds (curated seeds, packed ARGB Longs)
    -> resolveRenewalColors(themeKey, accentKey, dark)
    -> RenewalColors                semantic roles, contrast-safened
    -> toColorScheme()              Material 3 ColorScheme
    -> RenewalsTheme                LocalRenewal* + LocalSurfaceTreatment
surfaceTreatmentFor(effectKey)      STANDARD | GLASS_CHROME
```

Three details matter:

- **Packed ARGB `Long`** is the interchange format (`0xFF0E8F6E`). `toColor()` converts at the
  Compose boundary. This keeps palettes data-only, testable, and usable from the widget.
- **Stable key enums** (`ThemeKey`, `AccentKey`) map persisted strings to seeds; unknown or
  blank keys fall back to `sage` / `default` so old and future backups stay safe.
- **One resolver** serves the Compose host, widget and reminder worker; there is no separate
  legacy token registry or bridge to keep in sync.

---

## 3. The design model

### 3.1 Independent axes

| Axis | Values | Persisted key | Why independent |
|---|---|---|---|
| Palette theme | sage, ocean, clay, forest, sand, midnight, rose, mono, cupertino | `app_theme_key` | identity |
| Mode | system, light, dark | `theme_mode` | environment |
| Accent | default, mint, cyan, cobalt, violet, magenta, rose, coral, amber, lime, mono | `accent_key` | personalization |
| Surface treatment | persisted keys: glass, solid, soft, tinted, neumorphic, outline; rendered as `STANDARD` or `GLASS_CHROME` | `ui_effect` | material feel |

No axis is allowed to be a proxy for another. The persisted effect keys stay
backup-compatible and collapse through `surfaceTreatmentFor`: `glass` (and unknown fallback)
resolves to `GLASS_CHROME`, the other five resolve to `STANDARD`. The accent is not a theme.
This was a deliberate decision and it is what keeps the matrix from collapsing into special
cases.

### 3.2 Semantic tokens, not colors

A screen asks for a *role* from `RenewalColors` / `MaterialTheme.colorScheme`:

- Canvas/surfaces: `background`, `surface`, `surfaceDim`, `surfaceBright`,
  `surfaceContainerLowest`..`surfaceContainerHighest`, `surfaceVariant`, `inset`, `scrim`
- Ink/outline: `onBackground`, `onSurface`, `onSurfaceVariant`, `outline`, `outlineVariant`,
  `inverseSurface`, `inverseOnSurface`
- Accent: `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondary`...
  `tertiary` families, `surfaceTint`
- Status: `error`, `success`, `warning` roles, containers and on-colors
- Hero/decorative: `heroStart`, `heroEnd`, `onHero`, `onHeroMuted`, `auroraA`..`auroraD`,
  `glowPrimary`, `glowSecondary`, `glassTint`, `glassAlpha`, `glassBorder`, `glassHighlight`,
  `shadowTint`
- Data-driven: `chart`, `chartAt(index)`, `categoryColor(key)` and the `cat*` seeds

The same screen therefore renders correctly in 9 themes x 2 modes x 11 accents x 6 persisted
effects without a single `if (theme == ...)` in a screen. Decorative tokens remain available
for charts, brand marks and the Settings treatment preview; generic glass/aurora renderers
were removed in Step 11.

### 3.3 Contrast is a feature

Accent swap can turn a safe palette into unreadable text. `resolveRenewalColors` reaches the
contrast floors by construction rather than by hand-tuned per-accent tables:

```
ensureContrast(foreground, background, minRatio)
  -> binary-search toward the far end of the lightness scale until the WCAG ratio is met
accessiblePair(fillSeed, preferLightInk, ratio)   // fills + their on-colors
capLuminance(heroStop, 0.16f)                     // hero gradient stops
ensureContrastAll(ink, surfaces, minRatio)        // ink/muted against every surface
```

Applied to the resolved semantic roles:
- ink (`onBackground` / `onSurface`) >= 7.2:1 against every opaque surface and container
- `onSurfaceVariant` (muted) >= 4.7:1 against every surface
- hero text (`onHero` / `onHeroMuted`) >= 4.65:1 against both hero gradient stops
- status/success/warning/error fills and containers each pass 4.5:1 with their on-colors

**Invariant locked by a test:** light/dark accent swaps keep the theme's `background` and
`surface` identical (other tokens may tint), and dimmed/overlay assumptions never turn a
semantic surface translucent except `scrim`. That test exists because an early accent
implementation recolored everything and destroyed surface opacity. When a design rule
matters, encode it as a test - not as a comment.

### 3.4 Typography

- **One family for the whole app:** Plus Jakarta Sans (variable roman + italic TTFs).
  Hierarchy is size + weight + tracking only.
- Line heights are deliberately roomy (~1.35-1.5x) so multi-line copy and amounts never feel
  cramped.
- Roles: display L/M/S, headline L/M/S, title L/M/S, body L/M/S, label L/M/S, `overline`,
  `money` / `moneyLarge` / `moneyHero` (tabular figures), `caption`.
- Body and label weights were later raised one step (body Normal -> Medium, labels
  SemiBold -> Bold) because the UI read too light on real devices at 1.1x font scale.
- Long labels (dock tabs, button labels, card titles, legend entries) use `TextAutoSize`
  or max-lines rules instead of ellipsis. Ellipsis is a last resort, not a layout strategy.

### 3.5 Spacing, shapes and metrics

- Spacing scale: **4 / 8 / 12 / 16 / 20 / 24 / 32 / 40 dp**. No arbitrary values in screens.
- Uniform card content padding: `CardContentPadding` (H20/V18), `DenseCardPadding`
  (H16/V14). Every card uses one of them.
- Shapes come from `RenewalTheme.shapes` (`shape`, `sheetShape`, `pillShape`, plus aliases
  `card`/`control`/`field`/`hero`/`sheet`/`pill`); every base shape is 10dp and bottom
  sheets are 14dp top-only. No ad-hoc `RoundedCornerShape(17.dp)` in a screen.
- Layout metrics: `touchTarget 48`, `primaryControl 56`, `dockHeight 68`,
  `dockClearance 118`, `topBarHeight 56`, `hairline 1`, breakpoints `600 / 840`.
- Insets are consumed by the shell (`Scaffold` inner padding + `navigationBarsPadding` /
  `imePadding`) instead of a `screenMetrics` helper; Add/Edit scrolling content adds
  `Layout.dockClearance` at the bottom.

### 3.6 Motion

- Springs and short tweens for press, selection and page transitions; the shared chart
  reveal uses `Motion.emphasized()` (420ms) and its `State<Float>` is read only in Layout or
  Draw phase, never in composition.
- `LocalReducedMotion` (from `RenewalTheme.reducedMotion` / `rememberReducedMotion()`)
  collapses animations to their end state - the flag is threaded through the design system,
  not checked per screen.
- Semantic haptics through `RenewalTheme.haptics` / `HapticSemantic` accompany meaningful
  selection (day pick, chip, save).
- Motion is feedback, never decoration that delays the user.

### 3.7 Surface treatments and retained decorative tokens

- `SurfaceTreatment` has two values: `STANDARD` and `GLASS_CHROME`; `surfaceTreatmentFor`
  maps the six persisted effect keys without changing storage.
- **Standard** is the single content treatment: opaque tonal fill (light `surface` / dark
  `surfaceContainer`), 10dp shape, 1dp `outlineVariant` hairline at 0.80 light / 0.85 dark
  alpha. It applies to cards, rows, fields, panels, navigation bars, rail, sheets, snackbar
  and preview tiles.
- **Glass chrome** is retained as a token contract (`glassTint`, `glassAlpha`, `glassBorder`,
  `glassHighlight`, `glassBlurDp`). Settings > Appearance renders its treatment preview from
  those roles; content cards never use it.
- The custom Haze blur, `AuroraBackdrop` shader/fallback, `glassSurface()` renderer, iOS
  branches and legacy `ui/design/` tree were deleted in Step 11. Layer 1 keeps decorative
  `aurora*`/`glow*`/`glass*` tokens because charts, the brand mark, category pairs and the
  Settings preview resolve them.
- Blur is never a substitute for contrast: all content remains readable on opaque or
  high-alpha surfaces.

---

## 4. How the design was built - the method and its chronology

The overhaul was not one heroic pass. It moved through deliberate phases, and each phase
produced something the next phase could stand on. This is the reusable part.

### Phase 0 - Write the brief and the rubric before touching code

`theme.md` was written first as a *portable brief*: what "premium" means here, hard
constraints (offline, no ads, accessibility, 360dp phones, 4 locales), the reference
implementation, a variation matrix, and a per-app deliverables checklist. Deciding the rubric
up front ("generous spacing, one typeface, uniform card padding, readable at 1.3x, no raw
hex") removes subjective arguments later - a screen either meets the written bar or it does
not.

**Lesson:** a design document is cheaper than a redesign. Write the rubric before the first
composable.

### Phase 1 - One pilot theme and the full token schema

The first pass used a single palette (Sage) and defined the *complete* semantic token list
before building screens: background/surface/ink/muted/primary/containers/hero/aurora/glass/
chart/category roles. Screens were built against those roles from day one.

**Lesson:** if you start with screens and invent colors inside them, you will retrofit tokens
forever. Tokens first, screens second.

### Phase 2 - Expand palettes by derivation, not by hand

A curated seed plus a derivation pipeline produced each palette. The early engine used
`ThemeSpec`/`ThemePalettes`; the reworked Layer 1 keeps one independently art-directed
`ThemeSeed` per theme and mode in `Color.kt`. Eight themes were shipped first; a ninth
(`cupertino`) was added later **without touching the original eight keys**. Backup gained the
new keys at version 6/7 while old backups kept importing. The Step 11 Material 3 rework
collapsed the old families: all 9 keys share Material 3 components and the universal type
scale, and `cupertino` is a curated Material palette seed rather than a native iOS branch.

**Lesson:** theme keys are contracts. Adding a theme must be additive; never rename or
recycle a key.

### Phase 3 - Build the component kit

Buttons, text fields, pickers, chips, dropdowns, cards (`AppCard`, `RenewalCardSurface`), top
bars, sheets, snackbar, empty state, info banner, section titles, list rows and charts. Each
component reads Layer 1/Material 3 roles and is responsible for dark/light, large font scales
and long localized labels. (The pre-rework `GlassCard`/`HeroSurface` renderers were deleted in
Step 11 after zero-use checks; `AppCard`/`RenewalCardSurface`, `AppTopBar`, `AppSheet`,
`AppDialog` and the stock Material 3 wrappers are the contracts now.)

**Lesson:** components encode design decisions once. If a screen has to fix a component's
spacing for it, fix the component instead.

### Phase 4 - Build the shell

The adaptive shell: one Material 3 `Scaffold` owning a compact `NavigationBar` (4 tabs), a
medium/expanded `NavigationRail`, the expanded two-pane list-detail layout, FAB, top-bar inset
spacer and snackbar host. Navigation uses typed routes - never substring matching on a route
name.

**Lesson:** chrome is infrastructure. Typed navigation and inset-aware layout belong in the
shell, not copied into every screen.

### Phase 5 - Rebuild the screens, then delete the old ones

All screens were rewritten on the design system and the legacy screen/theme files were
deleted in the same effort.

**Lesson:** keeping the old system "just in case" guarantees drift. Port, verify, delete.

### Phase 6 - Verify on a device, in a matrix

Because the Compose preview renderer times out in this environment, verification is emulator
screenshots. The pre-rework device QA covered 9 themes x light/dark, the 6 persisted effect keys
x light/dark, font scales 1.3x and 2.0x, a large display size, es/hi/pt-BR, backup
export/import, and notification posting; a physical phone was used when available and findings
were fixed and re-captured. After the Step 11 Material 3 rework, the visual/device pass
(themes/accents, both treatments, font scales, locales, widget/reminder) is still pending on a
device and is listed as a carry-forward item in section 30.

**Lesson:** the matrix finds things a single "looks good" screenshot never will. Budget for
it, and keep the screenshots as evidence.

### Phase 7 - Expect a polish round (and plan for it)

After the system was "complete", two rework rounds still happened:

- **Round A:** accent-aware text/contrast, Home filter dropdowns, reminder preset chips, a
  Settings hub with sub-pages.
- **Round B:** circular calendar day targets, interactive charts, inset-aware bottom
  clearance, form drafts, an OCR parser overhaul, transient scan feedback, bolder text,
  legend/spacing fixes, and a multi-series forecast.
- **Step 11 (Material 3 rework):** source migrated to stock Material 3 components and the
  two-treatment Layer 1 contract, legacy `ui/design/` bridge/renderers deleted, dependency
  and resource cleanup, performance pass, and the final build/device smoke gate. The live
  Haze blur/aurora backdrop was retired; the retained decorative tokens feed the Settings
  preview, brand mark, category pairs and hero/chart accents.

**Lesson:** a design system makes the first pass fast, not final. Budget a polish round;
it is where product quality actually lands.

### The loop that made it converge

1. Inventory every screen and state.
2. Freeze the invariants you cannot afford to break (as tests where possible).
3. Build one vertical slice end to end: token -> component -> screen -> screenshot.
4. Scale horizontally: all themes, effects, font scales, locales.
5. Log every finding with its root cause, not just its symptom.
6. Re-verify after each round; keep the checklist as the source of truth.
7. Never accept "it looks fine in the preview".

---

## 5. Difficulties faced, root causes and fixes

Each entry is written as it actually happened: symptom, why, fix, lesson.

### 5.1 Mixing fonts per theme

- **Symptom:** each theme had its own typeface; the same screen felt like a different app.
- **Root cause:** typography was treated as part of a theme's personality.
- **Fix:** one universal family (Plus Jakarta Sans, variable + italic); hierarchy from size,
  weight and tracking only.
- **Lesson:** a theme should change color and shape, not the reader's font.

### 5.2 Sprawl and drift from legacy screens

- **Symptom:** old screens and new design-system screens coexisted, with different spacing.
- **Root cause:** incremental migration without deletion.
- **Fix:** typed shell + port every screen + delete the legacy files and themes.
- **Lesson:** a half-migrated UI is more expensive than either end state.

### 5.3 Accent swap broke text contrast

- **Symptom:** after swapping the accent, muted labels became unreadable on some surfaces.
- **Root cause:** accent tinting is a color *blend*, and blends do not respect WCAG ratios.
- **Fix:** a contrast solver (`ensureContrast` binary-searching toward black/white) applied to
  ink, muted, hero-muted and accent-tinted surfaces; a unit test locks the rule that
  background/surface stay opaque.
- **Lesson:** when personalization multiplies your palette, automate contrast instead of
  curating every combination.

### 5.4 The aurora fought the content

- **Symptom:** the animated backdrop was vivid and fast enough to compete with cards and text.
- **Root cause:** "premium" was interpreted as "more glow".
- **Fix:** desaturate stops toward the canvas, widen and slow the blobs (44 s), lower
  intensity/boost caps and glow alpha; raise glass overlay alpha for legibility.
- **Lesson:** a background's job is to support the foreground. Calm is a feature.

### 5.5 Glass surfaces were pretty but unreadable

- **Symptom:** muted text on glass failed in light mode, especially without blur.
- **Root cause:** blur was used as a substitute for contrast.
- **Fix:** stronger tint overlay on glass, a more opaque no-blur fallback, contrast-safened
  text tokens. The end state went further in Step 11: content surfaces are fully opaque
  Material 3 and glass survives only as a chrome token preview.
- **Lesson:** blur is an effect, not a contrast strategy. Always design the fallback - and be
  willing to retire the effect if the fallback keeps winning.

### 5.6 Dock labels ellipsized at 360dp

- **Symptom:** tab labels clipped on narrow phones and in longer locales.
- **Root cause:** fixed font size + horizontal padding larger than the available tab width.
- **Fix:** 11sp base label, compact outer margin and pill padding, `TextAutoSize` 5.5-11sp
  with a fixed line box, merged semantics.
- **Lesson:** a label that "usually fits" does not fit. Design the narrowest case first.

### 5.7 Font resources were not real fonts

- **Symptom:** text rendered with the wrong metrics / fallback behavior.
- **Root cause:** the "TTF" assets were HTML files disguised with a font extension.
- **Fix:** replace with genuine variable + italic TTFs; verify file magic and rendered
  weight before shipping.
- **Lesson:** validate binary assets. A wrong asset can look almost right.

### 5.8 Stock Material components broke the visual language

- **Symptom:** the Material date picker looked like a different app inside our dialog.
- **Root cause:** stock components bring their own surface, type and color system.
- **Fix then:** a token-native `AppDatePickerDialog` (month navigation, locale week start,
  6-week round-day grid, today ring, dimmed out-of-month days, localized descriptions).
- **Fix now:** after the Material 3 rework the stock `DatePickerDialog`/`DatePicker` is back,
  wrapped in Layer 1 tokens with pure epoch-day conversion - the app's own surface, shape and
  localized buttons around the platform calendar.
- **Lesson:** wrap or replace stock components that cannot be tokenized. Do not ship a
  foreign-looking control inside a designed app - but do prefer a wrapped stock control over
  a hand-maintained reimplementation once the design system can absorb it.

### 5.9 Charts were static

- **Symptom:** the "graph" was decorative; users could not inspect a value.
- **Root cause:** Canvas drawing without pointer input or selection state.
- **Fix:** tap/drag selection with a dashed guide, highlighted point, live date-range and
  money readout for the forecast; angle/radius hit-testing, selected-arc emphasis and a
  center readout for the donut; multi-series lines per renewal type with a legend.
- **Lesson:** an interactive chart needs (a) hit-testing, (b) visible selection, (c) a
  readout, and (d) an accessibility description.

### 5.10 The calendar "circle" was lopsided

- **Symptom:** the selected day looked like an uneven rounded square; the number sat high.
- **Root cause:** the cell was an aspect-ratio box with a rounded-rect clip, and the number
  shared a centered column with the status dot.
- **Fix:** a true circular face (2dp inset so the circle has room), number and dot in one
  centred column with a fixed-height dot slot that is always present, so dates never shift and
  the dot sits below the digits with clear space on every day (one- or two-digit, dotted or
  not); today as a same-size ring.
- **Lesson:** when a shape must be a circle, clip a square to `CircleShape` and center its
  content explicitly - do not approximate with corner radii.

### 5.11 Legend labels truncated into the amount

- **Symptom:** "Subscripti$11.99" - the label was ellipsized and touched the value.
- **Root cause:** the label had `weight(1f)` with no guaranteed gap; the donut left too
  little room.
- **Fix:** `TextAutoSize` on labels instead of ellipsis, an explicit spacer before the
  amount, smaller donut on Home.
- **Lesson:** never rely on leftover space for separation. Reserve gaps explicitly.

### 5.12 Content hidden under the floating dock

- **Symptom:** the last list row / empty-state CTA sat under the dock and navigation bar.
- **Root cause:** a constant bottom padding ignored the system navigation inset and the
  dock's overlay nature.
- **Fix:** originally `dockClearanceWithInsets()` added the live nav-bar inset; the Material 3
  shell now distributes insets through its single `Scaffold`/`consumeWindowInsets` content
  padding plus `navigationBarsPadding()`/`imePadding()`, and Add/Edit scroll content adds
  `Layout.dockClearance` (118dp) at its bottom edge; the empty state was compacted.
- **Lesson:** edge-to-edge chrome needs *computed* system-inset handling. Test gesture and
  3-button nav, and the IME-open state.

### 5.13 "Random numbers" from receipt scanning

- **Symptom:** scanned receipts filled implausible amounts and dates.
- **Root cause:** the parser took the first number it saw; the OCR engine was already
  on-device ML Kit.
- **Fix:** mask dates/times/card numbers before amount search; score lines by receipt words;
  prefer the last amount on multi-amount total lines; reject years and out-of-bounds values;
  parse thousands and both decimal conventions; better merchant/date selection.
- **Lesson:** fix accuracy in the parsing layer with unit tests. Do not promise a custom ML
  model you cannot ship offline; be honest about what the engine is.

### 5.14 The scan banner never went away

- **Symptom:** the receipt notice stayed on screen indefinitely.
- **Root cause:** one-shot state with no dismissal path.
- **Fix:** auto-dismiss after 7 s plus an explicit Dismiss action.
- **Lesson:** every transient message needs an exit: timeout or action (or both).

### 5.15 Losing form input on back

- **Symptom:** leaving Add/Edit discarded everything the user typed.
- **Fix:** `FormDraft` JSON persisted in DataStore - debounced while typing, saved on
  back/dispose, restored with a banner and Discard action, cleared on successful save.
- **Subtlety:** the dispose handler must read live state (not a composed snapshot) or a
  successful save can resurrect the just-cleared draft.
- **Lesson:** persist drafts separately from domain "drafts"; write down the save/clear
  lifecycle and test the codec.

### 5.16 KSP "Number of loaded files in snapshots differs"

- **Symptom:** KSP tasks fail intermittently with a classpath-snapshot mismatch.
- **Root cause:** stale incremental KSP caches after classpath/source changes.
- **Fix:** `gradlew --stop`, delete `app/build/kspCaches` and `app/build/kotlin`, rerun with
  `--no-configuration-cache`. A retry alone sometimes works, but clearing is reliable.
- **Lesson:** document build-environment workarounds in the repo. Flaky builds cost hours.

### 5.17 The emulator thrashed, ANR'd or went offline

- **Symptom:** launches stalled on the splash, system_server pegged CPU, adb disappeared.
- **Root cause:** snapshot boot + limited RAM + accumulated emulator state.
- **Fix:** fully stop the emulator, cold boot with `-no-snapshot-load -no-boot-anim
  -no-audio`, one bounded wait for `sys.boot_completed`, reinstall and retry once. Prefer
  `-r` installs for iteration and a true uninstall/install for a "fresh" check.
- **Lesson:** treat the emulator as an unreliable dependency: automate one bounded wait,
  never poll forever, and keep a carry-forward list when a device is unavailable.

### 5.18 Long verification loops burned more time than the code

- **Symptom:** sessions spent minutes sleeping and re-capturing.
- **Fix:** batch adb actions per capture, use `uiautomator dump` for exact bounds instead of
  guess-tapping, take one screenshot per state, and accept a targeted smoke check instead of
  a full matrix when the user has already waited long.
- **Lesson:** verification is engineering too. Design the shortest loop that still proves
  the claim, and be explicit about what is not verified.

### 5.19 Console mojibake vs real file encoding

- **Symptom:** source and strings looked corrupted in the terminal (`A�`, `�,�`).
- **Root cause:** PowerShell console display encoding, not the files - they were valid
  UTF-8.
- **Fix:** inspect with `python -X utf8` and `repr()`, or the read tool; keep source literals
  as Unicode escapes where a symbol is ambiguous.
- **Lesson:** never "fix" an encoding based on how a terminal renders it. Check bytes.

### 5.20 Large file rewrites got truncated

- **Symptom:** a very large source file was cut mid-line after a write.
- **Fix:** write, then read back head and tail, then compile.
- **Lesson:** treat large writes as risky operations with a verification step.

### 5.21 Backup and data compatibility

- **Symptom:** new theme/effect keys risked breaking old backups.
- **Fix:** versioned JSON schema (now v8), sanitize on import, keep v1-v7 import tested,
  never remove a field, default missing keys.
- **Lesson:** UI keys are data contracts. Version them from the first release.

### 5.22 The free-limit bug was treated as validation

- **Symptom:** hitting the free cap on a new item reported an invalid amount.
- **Root cause:** a business rule was routed through field validation.
- **Fix:** the cap is checked separately and surfaces a product message; the cost field is
  never flagged.
- **Lesson:** keep business rules out of field validation. Users read errors as "I typed
  something wrong".

### 5.23 Device availability

- **Symptom:** the physical phone went offline (battery) and stayed offline.
- **Fix:** continue on the emulator, keep a carry-forward list in the QA checklist, never
  claim unverified checks as done.
- **Lesson:** a QA plan must survive losing a device. Distinguish "code-complete" from
  "device-verified".

### 5.24 Test constraints are design constraints

- **Symptom:** an existing test asserted that accent swap keeps background/surface equal to
  the base palette, which limited how far tinting could go.
- **Fix:** tint the other tokens instead of weakening the test.
- **Lesson:** when a test encodes a product invariant, treat it as a boundary, not an
  obstacle. Changing it requires a product decision.

### 5.25 Several reminder lead days can resolve to the same day

- **Symptom:** an item with "On the day" plus a lead day that clamps to the same resolved date
  posted two alerts at the same instant.
- **Root cause:** each lead day was scheduled independently, but a lead larger than the days
  remaining clamps onto the same day.
- **Fix:** the pure `ReminderPlan` collapses slots per resolved day (preferring the primary
  lead) before any work is enqueued; WorkManager gets one unique work per
  `(itemId, leadDays)` slot and `dismiss`/cancel removes them by tag.
- **Lesson:** compute the *plan* as a pure function and unit-test it; scheduling is a dumb
  executor. Deduplicate on the resolved time, not on the input list.

### 5.26 A notification summary that counts itself

- **Symptom:** the grouped summary said one more alert than existed, and the InboxStyle size
  grew on every rebuild.
- **Root cause:** the summary was rebuilt from all active notifications, which included the
  previous summary.
- **Fix:** exclude the summary tag from the active list, set `GROUP_ALERT_CHILDREN` on both
  children and summary, and rebuild the summary after every child post/cancel.
- **Lesson:** derived UI must filter out its own previous output. Grouped notifications are
  state; treat the summary as a projection of the children, never as a peer.

### 5.27 An emulator that renders but never accepts input is not a device

- **Symptom:** the AVD booted and drew screens, but every tap/swipe was ignored
  (`qemu-system-x86_64` unresponsive) making verification meaningless.
- **Fix:** kill it, switch to the physical phone and treat the emulator as unavailable rather
  than half-verified.
- **Lesson:** verification requires input fidelity. If a device cannot accept input, no
  visual claim from it counts. Record the failed device in the session notes, not in product
  docs.

### 5.28 Clearing a multi-select must also end it

- **Symptom:** after "Clear" the selection bar stayed on screen showing "0 selected" with
  every action disabled.
- **Root cause:** `toggleAll` emptied the id set but never flipped the `active` flag; only
  `toggle` did.
- **Fix:** every path that can empty the set (`toggle`, `toggleAll`, `prune`) ends selection
  mode, and the bar is driven by one state object.
- **Lesson:** selection mode is a state machine - centralize transitions so "empty" implies
  "closed" no matter which action emptied it.

---

## 6. What to decide at the beginning of a project

These are the decisions that, made early, prevent most of the rework documented above.
Each one states why it matters and what it costs if deferred.

### A. Product and constraints

- **Write the constraints down first:** offline/online, minSdk, target devices, form factors,
  languages, accessibility bar, no-ads, privacy. Every later design choice is bounded by
  them. Deferring this means designing for a device you will not ship on.
- **Decide the target phone width** (here 360dp) and treat it as the primary canvas. Design
  for the narrowest case first; wide layouts are easy afterwards.
- **Decide font-scale support** (1.3x required, 2.0x stress). Retrofitting large-text support
  means touching every row.
- **List the locales on day one.** Text length changes layout; adding languages late means
  re-checking every screen.

### B. The design model

- **Define the axes before any screen:** palette, mode, accent, surface treatment (and any
  other personalization). Decide explicitly which are independent and which are not.
- **Write the semantic token schema.** Name roles, not colors. Every screen must be able to
  express itself with the schema. If a screen needs a one-off color, the schema is missing a
  role - fix the schema.
- **State the invariants** (e.g. "background and surface never tint under accent swap") and
  encode them as tests.
- **Decide the contrast budgets** (body text, muted text, hero text) and implement the solver
  early. Curating palettes by hand does not scale across accents.
- **Choose the shape and spacing personalities** and put them in constants
  (4/8/12/16/20/24/32/40; sm/md/lg/xl/pill; card paddings). Screens should not invent values.

### C. Typography and assets

- **Choose one family** with the weights you need, verify it is variable/italic as planned,
  check the license, and validate that the font files are genuine binaries (magic bytes,
  not renamed HTML).
- **Define the full type scale with line heights** before screens. Retrofitting line heights
  across a finished app is miserable.
- **Decide the autosize/ellipsis policy** for labels, buttons, tabs and card titles.
- **Plan icons:** either a licensed set or a hand-built stroke set with a consistent grid,
  cap and join. Mixing sets is visible.

### D. Layout and responsiveness

- **Define breakpoints** (600 / 840 here) and what changes at each (bottom bar -> rail ->
  list-detail).
- **Define insets handling:** edge-to-edge, status/navigation bars, IME, and how content
  consumes the shell's inset padding.
- **Decide the shell contract:** who owns the navigation chrome, top bars, snackbar, back
  handling, deep links. Typed routes, never substring matching.

### E. Components and screens

- **Build the component kit before the screens** and keep a catalog of states: default,
  pressed, disabled, loading, error, selected, empty, long label, large font.
- **Decide the empty/loading/error states** once, as components, so every screen is
  consistent.
- **Prefer wrapping/replacing stock components** that cannot be tokenized instead of
  accepting an off-brand control.

### F. Data contracts

- **Version any persisted UI state** (theme keys, effect keys, accent keys, drafts) and the
  backup format from the first release. Sanitize on read. Keep old-version import tests.
- **Keep keys stable forever.** Adding a theme is additive; renaming one is a migration.
- **Separate domain concepts from UI conveniences** (e.g. billing-detected drafts vs
  in-progress form drafts) even if both are called "drafts".

### G. Verification and tooling

- **Set up the screenshot/verification harness early.** In this environment Compose previews
  time out, so emulator screenshots are the only visual truth. Waiting until the end means
  discovering the harness problems at the worst time.
- **Learn the emulator's failure modes** and write down the recovery steps (cold boot, adb
  restart, wake, bounded waits).
- **Keep a QA checklist file** with checkboxes and carry-forward items; update it after
  every round.
- **Automate what can be automated:** unit tests for parsers/math/tokens, lint in the build,
  string-parity counts, and a build command that runs everything.

### H. Process and documentation

- **Log as you go**, with root causes, not just "fixed X". The log is what makes the second
  round cheap.
- **Update the design docs in the same change** as the code. A stale design doc is worse than
  none.
- **Budget a polish round.** The first complete pass is not the end; plan for one or two
  focused rounds and keep them scoped.

---

## 7. Adapting the procedure to another app (without copying this UI)

The goal is to repeat the *method*, not the look. `theme.md` section 4 has the variation
matrix (reseeding palettes, theme identities, accent sets, typography alternatives, shape
personalities, layout variants, motion personalities, hero composition, copy voice) plus an
anti-copy self-check.

1. **Pick a different personality first.** Write one paragraph: calm/dense, playful/serious,
   editorial/utility. Choose a theme-seed set, a shape language and a motion personality that
   express it. Do not start from this app's tokens.
2. **Write your own brief + rubric** (like Phase 0). Include your constraints and your
   definition of "premium".
3. **Design your token schema.** It will overlap in roles (background, ink, primary) and
   differ in personality (radii, tracking, aurora vs flat, density).
4. **Cultivate one seed palette by hand** - the reference feel - then derive the rest.
5. **Run contrast automation** from the start.
6. **Build 8-12 components and a catalog** before screens.
7. **Build the shell for your target form factors.**
8. **Port screens one vertical slice at a time**, deleting the old implementation.
9. **Verify in a matrix** on real devices/emulators, at 1.3x and your locales.
10. **Do a polish round**, then freeze the system and document it.

Inspiration to take: the *axes*, the *contrast solver*, the *component-first order*, the
*verification matrix*, the *log with root causes*. Not the sage palette, not the navigation
shape, not this app's typography.

---

## 8. Verification protocol

### Build commands (this repo)

```powershell
$env:JAVA_HOME = 'C:\Program Files\JetBrains\PyCharm Community Edition 2023.3.4\jbr'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --console=plain --no-configuration-cache
```

If KSP fails with "Number of loaded files in snapshots differs":

```powershell
.\gradlew.bat --stop
Remove-Item -Recurse -Force app/build/kspCaches -ErrorAction SilentlyContinue
# rerun the build
```

### Emulator

```powershell
$emu = "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe"
Start-Process -FilePath $emu -ArgumentList '-avd','Medium_Phone_API_37.0','-no-snapshot-load','-no-boot-anim','-no-audio','-gpu','auto' -WindowStyle Hidden
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb wait-for-device
# one bounded wait for sys.boot_completed, never an open-ended poll
```

- Wake before every capture: `adb shell input keyevent KEYCODE_WAKEUP` and
  `adb shell wm dismiss-keyguard`.
- Iterate with `adb install -r app-debug.apk`; for a true fresh-install check do
  `adb uninstall com.nitish.renewals` first (this wipes app data).
- Capture: `adb shell screencap -p /sdcard/x.png` then `adb pull`.
- Use `adb shell uiautomator dump` and read the bounds when tapping by coordinates.

### The matrix (minimum before calling a UI round done)

- [ ] 9 themes x light/dark (spot-check all, fully check the default + one dark)
- [ ] 6 persisted effect keys map cleanly (`glass`/unknown -> `GLASS_CHROME`; the other five
      -> `STANDARD`) and the Settings chrome preview renders in light/dark (no live blur)
- [ ] 11 accents spot-checked for text contrast
- [ ] 360dp width, 1.0x / 1.3x / 2.0x font scale
- [ ] es / hi / pt-BR smoke (Home, Add/Edit, Settings, a dialog)
- [ ] no clipped/ellipsized labels in dock, buttons, cards, chips, legends
- [ ] empty, loading and error states
- [ ] backup export/import round trip
- [ ] notification posts with the themed accent and actions
- [ ] reduced motion and TalkBack spot-check (if claimed)
- [ ] tablet/two-pane if shipped
- [ ] no raw hex / hardcoded English introduced (grep)

### Reporting

State exactly what was verified on a device, what was verified by tests only, and what is
carried forward. Never report a visual check you did not perform.

---

## 9. Maintenance recipes

### Add a theme

1. Add a `ThemeSeed` pair (light + dark, independently art-directed) and its `ThemeKey` entry
   in `ui/theme/Color.kt`; wire it in `seedFor`.
2. Add the key to `SettingsRepository.APP_THEME_KEYS` and `Backup.kt` `THEME_KEYS` (the
   backup sanitizer keeps its own allow-list).
3. Add a localized display name/hint in all 4 locale `strings.xml` files.
4. Keep existing keys untouched; unknown/blank keys fall back to `sage` and old backups must
   keep importing.
5. Add/extend resolver tests (`ThemeKey` keys match settings, every theme x accent x mode
   resolves opaque ARGB, contrast floors hold) and spot-check light/dark on a device.

### Add an accent

1. Add the `AccentSeedPair` (light + dark primary/container/secondary/tertiary/hero/glow) and
   an `AccentKey` entry in `ui/theme/Color.kt`; wire it in `accentSeedFor`.
2. Add the key to `SettingsRepository.ACCENT_KEYS` and `AccentDefaults.KEYS` (backup sanitizer)
   and add the localized label in all 4 locales.
3. Verify contrast on background, surface, surface ramp and hero (the resolver's solver
   should handle it).
4. Spot-check a dialog, a chart and the notification color.

### Add or change a surface effect key

1. The product only renders two treatments (`SurfaceTreatment.STANDARD` and
   `GLASS_CHROME`); persisted effect keys are a compatibility layer. To add a legacy key, add
   it to `SurfaceEffectDefaults.KEYS`, `SettingsRepository.SURFACE_EFFECT_KEYS` and
   `Backup.SURFACE_EFFECT_KEYS`, and map it in `surfaceTreatmentFor` (`glass`/unknown ->
   `GLASS_CHROME`, the five non-glass keys -> `STANDARD`).
2. Do not add a new renderer: content stays opaque Material 3 standard; `GLASS_CHROME` is
   only the Settings preview's token render.
3. Add localized label + hint in all 4 locales.
4. Check every component that nests surfaces (cards in sheets, snackbar, dialogs) and that
   sanitization falls back to the legacy default `glass`.

### Add a string

1. Add to `values/strings.xml`.
2. Mirror in `values-es`, `values-hi`, `values-pt-rBR` (same resource key set).
3. Use format arguments, not string concatenation, for sentences.
4. Plurals get `one`/`many`/`other` where the language needs them; keep key-identical plural
   sets and counts across locales.
5. Re-check long translations on 360dp and run `LocalizationParityTest`.

### Add a component

1. Decide its semantic roles and states.
2. Build it token-only (stock Material 3 wrapped behind a token API where possible), with
   content padding from `CardContentPadding`/`DenseCardPadding`.
3. Support dark/light, 1.3x text and long labels; keep touch targets >= 48dp.
4. Add semantics (role, content description).
5. Use it in at least two places or delete it.

### Add a screen

1. Use the shell's chrome; do not draw your own navigation bar/rail/top bar or background.
2. Use `AppCard`/`RenewalCardSurface` and `CardContentPadding`/`DenseCardPadding`.
3. Let the shell's `Scaffold` inner padding and `navigationBarsPadding()`/`imePadding()`
   handle insets; Add/Edit-style scrolling forms add `Layout.dockClearance` at the bottom.
4. Empty/loading/error states via the shared components (`EmptyState`, `SkeletonList`,
   `InfoBanner`).
5. All strings localized; all colors from tokens; add a typed `@Serializable` route and
   `destinationSpec()` entry.
6. Verify at 360dp, 1.3x and in the locales before claiming done.

### Change typography, spacing, shapes or motion

Change the Layer 1 constants in `ui/theme/Type.kt`, `Spacing.kt`, `Shape.kt` or `Motion.kt`,
not individual screens. Then re-check the matrix - this is exactly the kind of change that
breaks many screens at once.

### Add a persisted UI field

1. Add to the DataStore schema with a default.
2. Sanitize allowed values on read.
3. Add to backup export/import with a version bump if needed.
4. Keep old backups importable; add a round-trip test.

### Fix a visual bug

1. Reproduce with a screenshot.
2. Find the layout/constraint that causes it (measure with bounds, don't guess).
3. Fix the component, not the instance, if it can recur.
4. Re-capture the same screenshot as proof.
5. Record the root cause in `log.md`.

---

## 10. UI guardrails (code review rules)

**Must**

- Colors only through `RenewalTheme.colors` / `MaterialTheme.colorScheme`, or
  `RenewalColorResolver` outside Compose (widget, notifications, workers).
- Strings only through resources; format args for sentences.
- Spacing from `Spacing`/`Layout`; card padding from `CardContentPadding`/`DenseCardPadding`;
  shapes from `RenewalTheme.shapes`.
- Touch targets >= 48dp (`Layout.touchTarget`).
- Semantics for interactive elements (role, label, state).
- Content clears system bars/IME through the shell's `Scaffold` inner padding and insets;
  scrollable forms add `Layout.dockClearance` where needed.
- Every screen/component supports light/dark, 9 themes x 11 accents, 1.3x text and long
  labels; effect keys resolve through `surfaceTreatmentFor`.
- Typed navigation; exact route matching.
- New persistence keys are versioned, sanitized and backup-compatible.

**Never**

- Raw hex / `Color(0x...)` outside Layer 1 (`ui/theme/Color.kt`), or raw colors in widget or
  notification code.
- Hardcoded English (or any locale's text) in composables.
- `route.contains("...")` for navigation state.
- Ad-hoc `RoundedCornerShape`, `dp` paddings, or font sizes outside the scale.
- Ellipsis as the first answer to a long label (only after wrapping/sizing rules).
- Blur or translucency as a substitute for contrast.
- Keeping a legacy screen or deleted `ui/design/` bridge "just in case".
- Claiming a visual check that was not performed.

---

## 11. The documentation system

Five documents, each with one job:

| File | Job | Update when |
|---|---|---|
| `theme.md` | Portable visual spec: tokens, palettes, variation matrix | The design language changes |
| `UI.md` | Engineering handbook: method, difficulties, playbook | A lesson is learned |
| `log.md` | Chronological record with root causes | Every working session |
| `plan.md` | Master plan + additive change log | A milestone or decision lands |
| `context.md` | Decisions, constraints, QA/launch checklist | A constraint or decision changes |
| `docs/UI_QA_CHECKLIST.md` | Device verification checklist | Every verification round |

Style rules for these docs: dates and numbers are real (test counts, APK bytes, versions),
root causes are written down, open items are explicit, and nothing is marked done without
evidence.

---

## 12. Where things live

```
app/src/main/java/com/app/myapplication/
  MainActivity.kt                  theme wiring, edge-to-edge system bars, lock gate, deep links
  ui/theme/                        Layer 1: Color.kt (seeds, RenewalColors, resolver,
                                   treatments, color math), Theme.kt (Material 3 host, dynamic
                                   accent, system bars), Type.kt, Shape.kt, Spacing.kt, Motion.kt
  ui/components/                   Buttons, Cards, Chrome, Dialogs, Feedback, Inputs, Labels,
                                   ListRow, Charts, Interactions, AppIcons
  ui/shell/                        RenewalShell.kt (Scaffold, NavigationBar/rail, FAB, snackbar
                                   host, two-pane), NavigationPolicy.kt, Routes.kt
  ui/screens/                      Home, Calendar, Insights, AddEdit, Detail, Settings,
                                   Drafts, Onboarding, AuthScreens, Paywall, Billing, Lock,
                                   BulkActions, RenewalCards
  widget/                          Glance widget (RenewalColorResolver)
  notifications/                   ReminderWorker / ReminderScheduler (Layer 1 colors)
  data/                            Room v5, DataStore, backup v1-v8 (Backup, BackupCrypto,
                                   LocalBackupStore, ScheduledBackup), FormDraft,
                                   PaymentRecord, CustomTemplate, DetectedDraft
  domain/                          money, dates, recurrence, OCR parser, validation,
                                   ReminderPlan, ExcelExport
  auth/ security/ premium/ sync/ ocr/ ingest/
app/src/main/res/values*/          strings in en / es / hi / pt-BR (579 strings + 14 plurals each)
docs/screenshots/                  pre-rework device evidence (historical until re-captured)
```

The old `ui/design/` bridge (theme, components, charts, effects, icons) was deleted in Step 11
after zero-use checks; its tokens now live in `ui/theme/` and its consumers in
`ui/components/`/`ui/shell/`/`ui/screens/`.

---

## 13. Glossary

- **Token** - a semantic color/type/shape role, not a literal value.
- **Seed** - the curated Layer 1 palette pair (`ThemeSeed` light/dark, `AccentSeedPair`)
  from which semantic tokens are derived.
- **Palette** - the resolved colour set for one theme + accent + mode (`RenewalColors`).
- **Accent** - an optional persisted highlight key (`AccentKey`) layered over a theme seed.
- **Surface treatment** - `SurfaceTreatment` (`STANDARD` or `GLASS_CHROME`); the 6 legacy
  persisted effect keys map through `surfaceTreatmentFor` without changing storage.
- **Theme key** - one of 9 persisted keys (`ThemeKey`): `sage`, `ocean`, `clay`, `forest`,
  `sand`, `midnight`, `rose`, `mono`, `cupertino`; unknown keys fall back to `sage`.
- **Hero surface** - the high-emphasis gradient surface using `heroStart`/`heroEnd` and
  `onHero`/`onHeroMuted` (e.g. Home/Insights headline cards).
- **Shell clearance** - content bottom padding from the Material 3 shell's `Scaffold` inner
  padding, `navigationBarsPadding()`/`imePadding()`, and `Layout.dockClearance` (118dp) for
  scrolling form content.
- **Reveal** - the chart's initial animation progress (`rememberChartReveal`), read in
  Layout/Draw phase.
- **Carry-forward** - a verification item deferred because a device/flow was unavailable,
  tracked in the QA checklist.

---

## 14. Anti-patterns (things that cost time here)

1. Building screens before the token schema.
2. Curating text colors by eye instead of solving contrast.
3. Treating a background as the star of the screen.
4. Using blur to excuse low contrast.
5. Approximating circles with rounded rectangles.
6. Letting labels ellipsize instead of sizing/stacking.
7. Fixed bottom padding with floating chrome.
8. Keeping the legacy UI around during migration.
9. Mixing fonts/shape languages per theme.
10. Stock components that cannot be tokenized.
11. Re-testing endlessly on an unhealthy emulator instead of fixing/restarting it once.
12. Claiming "verified" from a preview or a single screenshot.
13. Writing a huge design change without logging the root causes.
14. Assuming a physical device will be available when you need it.
15. Asking for a custom ML model when the constraint is offline inference - fix the parsing
    layer instead.
16. Leaving transient state with no dismissal path.
17. Saving UI state without a version/sanitizer.

---

## 15. Definition of done for a UI round

- [ ] Compiles, unit tests pass, APK assembled, lint clean.
- [ ] Every changed screen captured at 360dp, 1.0x/1.3x, light and dark.
- [ ] Long labels and all 4 locales smoke-checked.
- [ ] No raw hex, no hardcoded English, no legacy screen, no substring routing.
- [ ] Persistence/backup compatibility preserved and tested.
- [ ] `log.md`, `plan.md` (if a decision changed), `context.md` (if a constraint changed),
      `theme.md` (if the design language changed) and `docs/UI_QA_CHECKLIST.md` updated.
- [ ] Carry-forward items listed explicitly.
- [ ] The user-facing summary says what changed, what was verified, and what was not.

---

# Part II - Deep reference

The first half of this file explains the model and the method. This half records the specifics
that were actually applied, layer by layer, so a future change can be made without
re-discovering them.

---

## 16. Deep dive: the token and theme engine

### 16.1 Theme identity

A persisted theme key (`app_theme_key`) maps to a **curated seed pair**: one hand-tuned
`ThemeSeed` for light and one for dark in `ui/theme/Color.kt`. Light and dark are
independently art-directed, not inverted copies. All 9 themes share the universal Plus
Jakarta Sans scale, the 10dp shape language, the Material 3 component kit and the same shell;
their identity comes from the Layer 1 seed (canvas/surface ramp, ink/muted, primary/secondary/
tertiary, hero stops, aurora/glass decorative seeds, category/chart ramps, aurora intensity).

### 16.2 The types

```kotlin
enum class ThemeKey(val key: String) {
    SAGE("sage"), OCEAN("ocean"), CLAY("clay"), FOREST("forest"), SAND("sand"),
    MIDNIGHT("midnight"), ROSE("rose"), MONO("mono"), CUPERTINO("cupertino");
    companion object { fun fromKey(key: String?): ThemeKey }   // unknown/blank -> SAGE
}
enum class AccentKey(val key: String) {
    DEFAULT("default"), MINT("mint"), CYAN("cyan"), COBALT("cobalt"), VIOLET("violet"),
    MAGENTA("magenta"), ROSE("rose"), CORAL("coral"), AMBER("amber"), LIME("lime"),
    MONO("mono");
    companion object { fun fromKey(key: String?): AccentKey } // unknown/blank -> DEFAULT
}
enum class SurfaceTreatment(val key: String) { STANDARD("standard"), GLASS_CHROME("glass_chrome") }
fun surfaceTreatmentFor(effectKey: String?): SurfaceTreatment
data class DynamicAccentArgb(...)
```

Three rules:

- `key` is the persisted contract. It never changes; display names live in resources.
- Unknown or blank values from old/future backups resolve to `sage` / `default` / the legacy
  `glass` fallback instead of throwing. `SurfaceEffectDefaults` and `AccentDefaults` own the
  pure allow-lists used by settings and backup sanitization.
- Layer 1 stays locale-free and Compose-free; it is plain Kotlin data and math.

### 16.3 Curated seeds and derivation

`ThemeSeed` holds curated fields:
`background, surface, surfaceHigh, inset, ink, muted, outline, primary, onPrimary,
primaryContainer, onPrimaryContainer, secondary, tertiary, heroStart, heroEnd, onHero,
onHeroMuted, auroraA..D, catTrial, catWarranty, catInsurance, catOther, chart, glassTint,
glassAlpha, glassBorder, glassHighlight, auroraIntensity`. There is one `ThemeSeed` per
theme per mode, plus per-accent `AccentSeedPair` seeds (`ACCENT_MINT` ... `ACCENT_MONO`).

`resolveRenewalColors(themeKey, accentKey, dark)` expands seeds into semantic roles:

```
canvas                 = dark ? #FF000000 : seed.background
dark ramp              = containerLowest/surface/surfaceDim = #000000;
                         containerLow = blend(black, seed.surface, 0.70);
                         container = seed.surface; containerHigh = seed.surfaceHigh;
                         containerHighest = blend(containerHigh, primary, 0.14);
                         surfaceBright = blend(containerHighest, white, 0.08)
light ramp             = surface/containerLowest = seed.surface;
                         containerLow = blend(surface, surfaceHigh, 0.40);
                         container = blend(surface, surfaceHigh, 0.72);
                         containerHigh = surfaceHigh; containerHighest = seed.inset;
                         surfaceBright = surface; surfaceDim = canvas
ink / muted            = ensureContrastAll(seed.ink, all surfaces, 7.2f / 4.7f)
outlineVariant         = blend(outline, canvas, 0.55)
accent mode            = ACCENT_* light/dark pair overrides primary, primaryContainer,
                         onPrimaryContainer, secondary, tertiary, heroStart/End, onHero
primary/secondary/     = accessiblePair(seed, preferLightInk = !dark)
tertiary + containers  = recomputed containers, ensureContrast(..., 4.70f)
hero stops             = capLuminance(stop, 0.16f);
                         onHero / onHeroMuted = ensureContrastAll(..., 4.70f)
status families        = accessiblePair(seed, ...); containers blend canvas 0.26 dark /
                         0.14 light; on-containers ensureContrast 4.70f
aurora stops           = seed calm-blended toward canvas 0.30 dark / 0.36 light; with an
                         accent, tint 0.34/0.30 then calm 0.18/0.24;
auroraIntensity        = (seed.auroraIntensity * 0.78f).coerceIn(0.10f, 0.46f)
glassBorder (accent)   = blend(seed.glassBorder, accent glow, 0.45f)
glassBlurDp            = 26 dark / 22 light (retained token; no live blur renderer)
chart                  = rampColors(primary, secondary, tertiary, seed.chart)
scrim                  = 0xB3000000 dark / 0x8A000000 light  // only translucent semantic role
```

Why derive instead of hand-writing every token? A seed has ~30 curated fields; the full
semantic palette has ~70 roles. Deriving keeps the relationships intact when a seed or
accent changes, and contrast floors are enforced by construction rather than by curating each
combination.

### 16.4 Color representation and conversion

- Palette values are packed ARGB `Long` (`0xFF0E8F6E`). This keeps Layer 1 plain data:
  testable on the JVM, usable from Glance and from the notification worker without Compose.
- `toColor()` (in `Theme.kt`) converts at the Compose boundary. Screens never see the Long.
- `Color.kt` also carries the pure `ColorMath` helpers: `blendArgb`, `argbLuminance`,
  `contrastRatio`, `ensureContrast`, `ensureContrastAll`, `readableOn` and `rampColors`;
  thresholds are `INK_MIN_CONTRAST = 7.2`, `MUTED_MIN_CONTRAST = 4.7`,
  `CONTAINER_MIN_CONTRAST = 4.70`, `STATUS_MIN_CONTRAST = 4.65`, and hero stops are capped
  at luminance `0.16`. Every semantic colour is fully opaque except `scrim`.

### 16.5 Resolver, host and Material 3 pipeline

```kotlin
fun resolveRenewalColors(themeKey: String?, accentKey: String?, dark: Boolean): RenewalColors
fun resolveRenewalColors(theme: ThemeKey, accent: AccentKey, dark: Boolean): RenewalColors

object RenewalColorResolver {   // pure ARGB entry points for widget/notifications/workers
    fun colors(themeKey: String?, accentKey: String?, dark: Boolean): RenewalColors
    fun primaryArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int
    fun backgroundArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int
    fun surfaceArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int
    fun onSurfaceArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int
}

@Composable
fun RenewalsTheme(
    themeKey: String = "sage",
    accentKey: String = "default",
    effectKey: String = "glass",
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = rememberReducedMotion(),
    dynamicColorEnabled: Boolean = false,
    content: @Composable () -> Unit
)
```

`RenewalsTheme` resolves `RenewalColors`, converts `RenewalColors.toColorScheme()` +
`RenewalTypography.toMaterialTypography()` + `RenewalShapes.toMaterialShapes()` into
`MaterialTheme`, and provides `LocalRenewalColors`, `LocalRenewalTypography`,
`LocalRenewalShapes`, `LocalSurfaceTreatment`, `LocalReducedMotion` and `LocalRenewalHaptics`.
`RenewalTheme` exposes `.colors`, `.typography`, `.shapes`, `.treatment`, `.reducedMotion`
and `.haptics`.

`MainActivity` collects `theme_mode`, `app_theme_key`, `accent_key`, `ui_effect` and the
opt-in `dynamic_color_enabled` flag with lifecycle-aware state collection, resolves
system/light/dark and wraps the shell. It calls `ComponentActivity.enableRenewalEdgeToEdge()`
and `configureRenewalSystemBars(...)`; transparent status bar and light/dark navigation-bar
scrims (`LIGHT_NAV_BAR_SCRIM`, `DARK_NAV_BAR_SCRIM`) follow the resolved dark flag. On
Android 12+ with `dynamicColorEnabled`, `dynamicDarkColorScheme`/`dynamicLightColorScheme`
run unless in preview/edit mode and the result is overlaid only through
`RenewalColors.withDynamicAccent(DynamicAccentArgb)`.

### 16.6 Historical: retired families and native branch

Before Step 11 the theme layer used `AppThemeFamily`, `AppThemeId`, `AccentId`,
`SurfaceEffectId`, `ThemeRegistry`, `ThemeSpec`/`ThemePalettes`, `AppTheme` and a
`SYSTEM_GLASS`/`cupertino` branch that swapped in iOS-style top bars, tab bar, grouped lists
and alert/switch renderings. Those types and branches were deleted with `ui/design/` after
zero-use checks. `cupertino` is now a curated Material palette seed like the other eight
themes; it uses the same Material 3 components, typography and shapes. The lesson stands: if
a "native" theme changes interaction patterns, that is a component variant, not a colour
filter - and in this app the product decision is one shared Material 3 component set.

---

## 17. Deep dive: the accent engine

One extra persisted key (`accent_key`) recolors the app, widget and reminders without touching
the theme's surfaces.

- `AccentKey.DEFAULT` returns the theme seed untouched.
- Any of the other 10 persisted accent keys (`mint`, `cyan`, `cobalt`, `violet`, `magenta`,
  `rose`, `coral`, `amber`, `lime`, `mono`) selects its curated `AccentSeedPair` from
  `Color.kt` - one `AccentSeedMode` for light and one for dark. The resolver uses those
  curated primary/container/on-container/secondary/tertiary/hero/glow seeds, then derives the
  roles from them: accessible `onPrimary`/`onSecondary`/`onTertiary`, rebuilt secondary and
  tertiary containers (contrast-clamped), capped hero stops with safened `onHero`/
  `onHeroMuted`, accent-calmed aurora stops, accent-blended `glassBorder`, a rebuilt chart
  ramp and an accent-tinted `shadowTint`. `primary/surfaceTint/inversePrimary/glowPrimary`
  and `catSubscription` follow the resolved primary; `catTrial/Warranty/Insurance/Other` stay
  from the theme seed.
- Kept from the theme: the dark true-black canvas/stepped surface ramp (dark surfaces are
  black-based), `background`, `surface`, `onBackground`, `onSurface`, `muted`,
  `outline`/`outlineVariant`, the success/warning/error families and the per-category colors
  other than subscription.
- `glowSecondary` comes from the accent's curated `glow` in accent mode (otherwise the
  theme's `auroraB`); the four aurora stops blend the calm base stops toward the accent
  primary/glow/containers and then re-calm toward the canvas (dark 0.34/0.30, light
  0.30/0.24 before a 0.18/0.24 calm pass). Accent mode also raises the shadow tint toward the
  accent primary.
- `DynamicAccentArgb` (Android 12+ Material You) is a separate opt-in path:
  `RenewalColors.withDynamicAccent(...)` replaces only primary/onPrimary,
  primaryContainer/onPrimaryContainer, inversePrimary, the secondary family, the tertiary
  family, outline/outlineVariant, surfaceTint and glowPrimary. It never touches the canvas,
  surface ramp, status families, hero, category tokens or chart ramp.
- Persistence: `accent_key` in DataStore and backup export/import; the widget and the
  notification worker resolve through `RenewalColorResolver` / `resolveRenewalColors`.
- UI: Appearance shows all 11 accent swatches rendered through the same resolver for the
  currently selected theme + mode, marks the active key and applies instantly; the whole
  swatch column (48dp circle plus its label) is the click target.
- Contrast safening is built into the resolver after the accent is applied (`ensureContrastAll`
  on ink/muted, `ensureContrast` on containers/hero and `accessiblePair` for accent fills),
  so an accent can be bold without becoming unreadable.

The invariant tests: with a non-default accent, light mode `colors.background == base.background`
and `colors.surface == base.surface`; dark `background` is always `#FF000000`; every
theme x accent x mode resolves opaque ARGB; `RenewalColorResolver.primaryArgb` matches the
resolved `primary`.

---

## 18. Deep dive: surface treatments, retained decorative tokens and history

### 18.1 The collapsed treatment axis

| Legacy effect key | Resolved `SurfaceTreatment` |
|---|---|
| `glass` (default, and unknown/blank fallback) | `GLASS_CHROME` |
| `solid` | `STANDARD` |
| `soft` | `STANDARD` |
| `tinted` | `STANDARD` |
| `neumorphic` | `STANDARD` |
| `outline` | `STANDARD` |

- Persisted as `ui_effect`; `SurfaceEffectDefaults` owns the default (`glass`) and `KEYS`,
  and `surfaceTreatmentFor(effectKey)` is the single safe mapping.
- All six keys remain accepted for storage/backup compatibility, but the UI renders only two
  treatments. **Standard** is the single content treatment: opaque Material 3 tonal surfaces
  (`surface` light / `surfaceContainer` dark) with the 10dp shape and a 1dp `outlineVariant`
  hairline. Cards, rows, fields, dialogs, sheets, navigation bars, rail, snackbar and nested
  panels use Stock Material 3 surfaces.
- **Glass chrome** is retained as a token contract for Settings > Appearance's treatment
  preview (`glassTint`, `glassAlpha`, `glassBorder`, `glassHighlight`, `glassBlurDp`); it is
  never applied to content cards and no live blur runs. Settings shows the two treatment
  choices and the six compatibility effect-key cards, each previewing the resolved treatment.
- Backup v8 carries a sanitized `surfaceEffectKey`; older backups default to `glass`.

### 18.2 Standard content surfaces

- `AppCard` and `RenewalCardSurface` are the card primitives; both use stock Material 3
  `Card`/`Surface` with opaque tonal roles and the hairline border. `AppCard` uses
  `CardContentPadding`; list rows use `RenewalCardSurface` with `DenseCardPadding`.
- Selection/urgency/inactive states map to `primaryContainer`, `errorContainer` and
  `surfaceContainerHigh`; no glass, blur or shadow elevation is used for content.
- The root shell paints `RenewalTheme.colors.background` behind a transparent `Scaffold` so
  every screen shares the same Layer 1 canvas; the dark canvas is always true black.

### 18.3 Retained decorative tokens (no live aurora)

- Layer 1 still resolves `auroraA..D`, `auroraIntensity`, `glowPrimary`, `glowSecondary`,
  `glassTint`, `glassAlpha`, `glassBorder`, `glassHighlight`, `glassBlurDp`, `shadowTint` and
  the four category seeds for demonstrated consumers: the Settings glass-chrome preview, the
  `BrandMark` border/highlight, `categoryColorPair`, the Home budget gauge and Insights
  forecast fill (`auroraA`), and the chart ramps.
- There is no `AuroraBackdrop`, AGSL shader, animated blob loop or Haze blur source after the
  Step 11 cleanup; removing the decorative roles that still have consumers would break those
  screens, so they remain pure data in Layer 1.
- Calm calibration is still encoded in the resolver: aurora stops blend 30% (dark) / 36%
  (light) toward the canvas before any accent tint, and `auroraIntensity` is clamped to
  `0.10..0.46`. Glass chrome tokens remain fully opaque/alpha-checked for preview contrast.

### 18.4 Historical: Haze blur, aurora renderer and effect calibration

Before Step 11, `Modifier.glassSurface(hazeState, ...)` was the single effect-aware surface
primitive and branched across all six effects (blur + tint, solid gradient, soft shadow,
tinted rim, neumorphic dual shadow, outline). `GlassCard`, `GlassDock`, `GlassTopBar`,
`GlassSheet`, `GlassSnackbar`, `GlassRail`, `IosTopBar`/`IosTabBar`, `AuroraBackdrop` (AGSL
`RuntimeShader` on API 33+ with radial-gradient fallback), `SuccessBurst` and `ShimmerBox`
were deleted in Step 11 after zero-use checks. The old glass overlay calibration
(`(tintAlpha * 0.80 dark / 0.68 light).coerceIn(0.34, 0.64)`, fallback 0.90/0.88), effect
boost caps, 44s blob loop and hero glow/sheen recipes are retained only as historical
rationale - do not resurrect them without a device-verified design and performance case.
The enduring lessons stand: blur is an effect, not a contrast strategy; decorative tokens
must be calibrated against the canvas; and derived colors should be clipped/contrast-checked
in layer 1 rather than eyeballed per screen.

---

## 19. Deep dive: typography

- Universal family: Plus Jakarta Sans (OFL), bundled as `plusjakartavariable.ttf` and
  `plusjakarta_italic_variable.ttf`. `PlusJakartaFamily` registers Light..ExtraBold roman
  and italic instances; all 9 themes share the same `RenewalTypography` scale.
- Roles: `displayXl` (44/54 ExtraBold), `displayLarge` (38/48 Bold), `displayMedium` (32/42
  Bold), `displaySmall` (27/36 Bold), `displayItalic` (27/36 Bold italic), `headlineLarge`
  (23/32 SemiBold), `headlineMedium` (20/29 SemiBold), `headlineSmall` (18/27 SemiBold),
  `titleLarge` (18/27 SemiBold), `titleMedium` (16/25 SemiBold), `titleSmall` (15/23
  SemiBold), `bodyLarge` (16/25 Medium), `bodyMedium` (14/22 Medium), `bodySmall` (13/21
  Medium), `labelLarge` (15/22 Bold), `labelMedium` (13/20 Bold), `labelSmall` (12/18
  SemiBold), `overline` (11/17 Bold, wide tracking), `money` (16/23 Bold),
  `moneyLarge` (24/32 Bold), `moneyHero` (38/46 ExtraBold), `caption` (12/19 SemiBold).
- `money`, `moneyLarge` and `moneyHero` pin tabular figures (`tnum`); `TextStyle.withTnum()`
  is available for one-off styles. `RenewalTypography.toMaterialTypography()` maps all 15
  Material 3 typography roles onto this scale.
- Rules: sizes in `sp`; never fix a text container's height (min-height only); `maxLines` +
  ellipsis only where truncation is acceptable; test at 200%.
- **Semantic role policy** - one role per element class, app-wide:
  - `displaySmall`: screen titles. `displayMedium/Large/Xl`: marketing or hero moments only.
  - `headlineSmall`: `SectionTitle`, empty-state titles, dialog titles.
  - `titleSmall`: every card title, in-card section header, list row title, form group
    header, summary total. `titleMedium` is reserved for dialog/list option rows and
    prominent single-line values.
  - `bodyLarge`: text-field values and list row titles where a larger value is intended.
  - `bodyMedium`: body copy, info-row label + value, inline sentences.
  - `bodySmall`: every secondary/meta/helper/hint line; `caption` is available for compact
    supporting captions.
  - `labelLarge`: regular button labels. `labelMedium`: chip/pill text, compact button labels,
    inline actions. `labelSmall`: status pills, badges, chart axis labels, count pills.
  - `overline`: eyebrows only (hero kickers, `SectionTitle.overline`), never form groups.
  - `money` for every standalone row amount; `moneyLarge` for a card hero amount; `moneyHero`
    for the largest figure on a screen. Never a label/title role for a standalone amount.
  - Placement rhythm: screen title -> subtitle 4dp; row title -> meta 4dp; icon -> text
    12dp; trailing content 8-12dp; every row's title/meta column is start-aligned and the
    trailing slot end-aligned and vertically centred.
- Auto-size policy (only where a bounded money box must never clip):
  - `AppButton` labels do not auto-size; they use stock M3 button text (regular 56dp /
    compact 48dp minimum height) and wrap/ellipsis per layout, never a fixed height.
  - `AppTopBar` title/subtitle are single-line with ellipsis; header composition gives the
    title the width it needs. `NavigationBar`/`NavigationRail` labels are single-line; above
    1.3x font scale only the active item shows its label (`alwaysShowNavigationLabels`).
  - Bounded chart/donut/hero amounts use `TextAutoSize.StepBased`: Home hero amount
    (22..38sp), Home glance total (11..13sp), Detail hero amount (16..24sp) and Insights
    donut center (bounded). Everywhere else text wraps instead of shrinking.
- Weight calibration after device review: body Normal -> Medium, titles Medium -> SemiBold,
  labels SemiBold -> Bold, caption Medium -> SemiBold. The UI read too light at 1.1x on a real
  phone.

---

## 20. Deep dive: spacing, shapes and layout

```kotlin
object Spacing { xxs=4; xs=8; sm=12; md=16; lg=20; xl=24; xxl=32; xxxl=40 }  // dp
object Layout { edge=20; touchTarget=48; primaryControl=56; dockHeight=68;
                dockClearance=118; topBarHeight=56; hairline=1 }
val CardContentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
val DenseCardPadding   = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

val RenewalBaseRadius: Dp = 10.dp
val RenewalSheetTopRadius: Dp = 14.dp
data class RenewalShapes(base = 10.dp, sheetTop = 14.dp) {
    val shape: RoundedCornerShape            // 10dp all corners
    val sheetShape: RoundedCornerShape       // 14dp top-only
    val pillShape: RoundedCornerShape        // 50% pill
    fun toMaterialShapes(): Shapes           // all five M3 roles -> 10dp shape
}
// extension aliases: card/control/field/hero = shape; sheet = sheetShape; pill = pillShape
```

- Gap language: icon/tile -> text 12dp; row title -> meta 4dp; screen title -> subtitle 4dp;
  section heading 8dp top / 4dp bottom; list sections `spacedBy(12-16dp)`; bottom bar/rail
  items use the stock Material 3 metrics; snackbar content 8dp.
- Every card uses `CardContentPadding` (or `DenseCardPadding` for compact/nested panels), so
  content never sits against a rounded corner or border.
- One shape language for all 9 themes: every card, control, field, dialog, sheet and stock
  Material 3 shape role uses the 10dp `shape`; only bottom sheets use the 14dp top-only
  `sheetShape`; status pills/count capsules use `pillShape`. There is no per-family corner
  scale.
- Breakpoints live in `NavigationPolicy.kt`: `ShellBreakpoints.Medium = 600.dp`,
  `Expanded = 840.dp`. `<600dp` compact shows a bottom `NavigationBar` on top-level
  destinations; `>=600dp` uses a `NavigationRail`; `>=840dp` adds the list/detail two-pane.
  `detailPaneWidth(width) = ((width - 96dp) * 0.46f).coerceIn(360dp, 520dp)`.
- Insets: edge-to-edge via `ComponentActivity.enableRenewalEdgeToEdge()` and the `Scaffold`.
  The shell's single `Scaffold` owns the status-bar top spacer on top-level routes,
  `NavigationBar`/`NavigationRail` system-bar handling, FAB/snackbar placement and a
  transparent container over the Layer 1 canvas. Its content row applies `padding(inner)` +
  `consumeWindowInsets(inner)`; top-level content adds bottom/IME handling where the bar is
  hidden, while Add/Edit-style scrolling forms use `navigationBarsPadding()`/`imePadding()`
  and bottom `Layout.dockClearance`. Modal sheets use `navigationBarsPadding()` +
  `imePadding()` inside the sheet content. Test gesture and 3-button nav plus the IME-open
  state.

---

## 21. Deep dive: motion and feedback

- Tokens live in `ui/theme/Motion.kt`: `Motion.quick()` (140ms), `Motion.standard()`
  (240ms), `Motion.emphasized()` (420ms), plus `enterEasing`/`exitEasing` and spring specs
  `spatialSpring`, `bouncySpring`, `effectsSpring`, `pressSpring`, `selectionSpring`,
  `toggleSpring`, `sheetSpring` (`dampingRatio 0.65-0.8`, medium stiffness).
- `rememberReducedMotion()` reads the system animator scale (`ANIMATOR_DURATION_SCALE == 0`)
  and `RenewalsTheme` provides it through `LocalReducedMotion`; every animation checks the
  token. `MainActivity` passes the same flag into the host.
- Navigation transitions: `spatialEnter/Exit(direction, reduced)` = fade + horizontal slide
  from `1/7` width + slight scale (0.985) on enter, mirrored `-1/10` exit; modal transitions
  `modalEnter/Exit(reduced)` = fade + vertical slide (`it/8` in, `it/10` out). Reduced motion
  collapses all of them to a 140ms fade.
- Interactions: `Modifier.renewalPressScale(interactionSource, enabled, pressedScale=0.96f)`
  animates scale from the shared `pressSpring` and reads the value inside `graphicsLayer {}`
  so presses do not recompose a screen each frame; `ListRow` uses 0.985. `BrandMark`/cards
  keep ripple and haptic feedback; `AnimatedAmount`-style count changes use `Motion.standard`.
- Chart reveal: `rememberChartReveal()` returns `State<Float>` read only in Layout/Draw
  phase; charts animate once on appearance with `Motion.emphasized()` (420ms) and skip to
  the end state under reduced motion. `CategorySpendRow` converts the fraction through
  `Animatable` + `snapshotFlow`/`collectLatest`; bars use layout-phase `fractionalWidth`/
  `fractionalHeight` so animation does not recompose per frame.
- Skeletons are static tonal blocks (`SkeletonBlock`, `SkeletonCard`, `SkeletonList`) with
  no shimmer animation. Loading buttons show an in-place `CircularProgressIndicator` and
  disable clicks; transient feedback uses `InfoBanner` / `AppSnackbar` and the ViewModel
  undo prompt. `SuccessBurst` and `ShimmerBox` were retired in Step 11.
- Semantic haptics: `HapticSemantic { Selection, ScrubTick, ToggleOn, ToggleOff, Confirm,
  Destructive, LongPress, Threshold, ContextClick, GestureEnd }` maps to platform
  `HapticFeedbackType` in `Motion.kt`; call sites request intent through
  `RenewalTheme.haptics` (`perform`/`toggle`), and the wrapper can be disabled by its host.
- Rules: animate entrance once (not every scroll); never block input on an animation; every
  animation respects `reducedMotion`; reserve haptics for meaningful selection/actions.

---

## 22. Deep dive: component contracts

A component is a design decision with an API. These are the contracts actually shipped.

### Buttons

```kotlin
enum class AppButtonStyle { PRIMARY, TONAL, OUTLINE, TEXT, DANGER }
AppButton(label, onClick, modifier, style = PRIMARY, icon, enabled = true,
          loading = false, compact = false)
enum class AppIconButtonStyle { SOFT, GHOST, PRIMARY, DANGER, TONAL }
AppIconButton(icon, contentDescription, onClick, modifier, style = SOFT, enabled = true)
AppFab(onClick, icon, contentDescription, modifier, label = null,
       containerColor = primaryContainer, contentColor = onPrimaryContainer)
IconTile(icon, modifier, container = primaryContainer, content = onPrimaryContainer, size = 40.dp)
```

- All button styles wrap stock Material 3 `Button`/`FilledTonalButton`/`OutlinedButton`/
  `TextButton` with the 10dp shape and a minimum height (`Layout.primaryControl` 56dp;
  `Layout.touchTarget` 48dp when compact). `DANGER` maps to errorContainer/onErrorContainer;
  loading swaps in a progress spinner and blocks clicks; labels never auto-shrink.
- Icon buttons use 48dp square targets: `GHOST` is stock `IconButton`; `PRIMARY`/`DANGER` are
  `FilledIconButton` (danger uses error colors); `SOFT`/`TONAL` are `FilledTonalIconButton`.
- `AppFab` renders stock M3 `FloatingActionButton`, or `ExtendedFloatingActionButton` when a
  label is supplied, with primaryContainer defaults.
- `IconTile` is the shared 10dp rounded-square leading visual (used by category/list rows and
  dialogs).

### Inputs

- `AppTextField(value, onValueChange, label, modifier, placeholder, leadingIcon, trailingIcon,
  isError, supportingText, singleLine, minLines, enabled, keyboardOptions,
  visualTransformation, prefix)` - stock `OutlinedTextField` with token colors/shape and a
  48dp minimum target; `SearchField(value, onValueChange, placeholder, modifier,
  clearDescription)` adds the search icon/clear affordance.
- `AppSwitch(checked, onCheckedChange, modifier, enabled)` (semantic toggle haptics),
  `SwitchRow(title, subtitle, checked, onCheckedChange, modifier, icon, enabled)` (56dp list
  row with trailing switch), `AppCheckbox`, `AppRadioButton`, `AppSlider`,
  `AppSegmentedControl(options, selectedIndex, onSelect, modifier)` (single-choice M3
  segmented row with 10dp shape), and `SelectionRow(label, modifier, leading, trailing)`.
- `AppDropdownField(label, value, options, selectedIndex, onSelect, modifier, enabled)` -
  two-line `OutlinedButton` trigger + stock `DropdownMenu` (`AppMenu`/`AppMenuItem`); the
  current value shows a checkmark and the field height grows with font scale.
- `AppFilterChip(label, selected, onClick, modifier, leadingIcon)` - stock M3 `FilterChip`
  with a 48dp target; `AppPickerField(label, value, onClick, modifier, leadingIcon)` -
  read-only field-like trigger for date/time/currency pickers; `AppToggleTile(label, value,
  selected, onClick, modifier, leadingIcon)` - two-state tile paired with the dropdown field.
- `MultiLeadDaysPicker(selected, onSelectionChange, modifier)` - preset chips
  (0,1,2,3,5,7,14,30 + any legacy selected custom value; 0 displays "on due day") and keeps
  at least one lead selected.

### Labels, pills and formatters

- `categoryLabel`, `recurrenceLabel`, `relativeLabel(days)`, `daysLabel`, `itemsLabel`,
  `chargesLabel`, `compactCurrencyTotals(map, maxShown=2)`.
- `rememberDateFormatter(pattern = "d MMM yyyy")` / `DateFmt` / `formatDate(epochDay)` -
  locale-observable via the configuration locale (never `Locale.getDefault()` inside
  composition).
- `categoryColorPair(category|categoryKey)` - opaque container/content pair blended from the
  Layer 1 category seed (`catTrial/Warranty/Insurance/Other`, subscription from primary).
- `StatusPill(text, container, content, modifier, icon)`, `CategoryBadge(category|categoryKey)`,
  `UrgencyPill(item)` (overdue/<=2d error, <=7d tertiary, inactive muted, otherwise neutral),
  `CountPill(count)`.

### Surfaces, dialogs and structure

- `AppCard(modifier, onClick, containerColor, contentColor, contentPadding =
  CardContentPadding, shape, border, content)` - stock M3 `Card`, opaque tonal surface,
  10dp shape, hairline `outlineVariant`, zero elevation, `CardContentPadding` default.
- `RenewalCardSurface(modifier, selected, urgent, inactive, onClick, onLongClick,
  onClickLabel, contentPadding = DenseCardPadding, content)` - interactive list-row surface
  with selected/urgent/inactive Material roles, `combinedClickable`, long-press haptics and
  `renewalPressScale`.
- `AppTopBar(title, modifier, subtitle, onBack, backContentDescription, actions)` - stock
  `TopAppBar`, transparent over the root canvas, 48dp ghost back button, single-line
  title/subtitle.
- `AppDialog(title, body, confirmLabel, onConfirm, onDismiss, modifier, dismissLabel,
  destructive, icon, extraContent)` - stock `AlertDialog` with token shape/container and
  compact AppButtons; `AppSheet(onDismissRequest, modifier, content)` - stock
  `ModalBottomSheet` with 14dp top-only shape plus `navigationBarsPadding()` +
  `imePadding()` in its content.
- `AppMenu(expanded, onDismissRequest, modifier, content)` and `AppMenuItem(text, onClick,
  modifier, leadingIcon, trailingIcon, enabled)` wrap `DropdownMenu`/`DropdownMenuItem`.
- `AppDatePickerDialog(initialEpochDay, onDismiss, onConfirm)` uses the stock Material 3
  `DatePickerDialog`/`DatePicker`; pure `epochDayToUtcMillis`/`utcMillisToEpochDay` convert
  epoch days at UTC. `rememberAppTimePickerState(initialHour, initialMinute, is24Hour)` +
  `AppTimePicker(state, modifier)` / `AppTimeInput(state, modifier)` wrap the stock dial and
  keyboard time pickers.
- `SectionTitle(title, modifier, overline, actionLabel, onAction)`, `Overline(text,
  modifier, color)`, `BrandMark(modifier, size=48)`, `EmptyState(title, body, icon, modifier,
  actionLabel, onAction, secondaryLabel, onSecondary)`, `HeroRingDecoration(modifier,
  color, alpha)` - the static concentric-ring backdrop used behind hero content on the Home
  spend card, Insights forecast and Add/Edit quick-add hero.
- `ListRow(title, modifier, subtitle, leadingIcon, leadingContent, trailingText,
  trailingContent, showChevron, enabled, selected, minHeight, titleStyle, subtitleStyle,
  titleMaxLines, subtitleMaxLines, onClick, onLongClick)` - 48dp generic row with optional
  selection semantics and long-press haptics.
- `InfoBanner(text, modifier, icon, container, content, actionLabel, onAction)`,
  `AppSnackbar(data, modifier)` (stock `Snackbar`, inverseSurface, 10dp shape, action/dismiss
  labels), `SkeletonBlock(modifier, shape)`, `SkeletonCard(modifier)`,
  `SkeletonList(count=3, modifier)`.

### Charts

```kotlin
data class ForecastBucket(val start: LocalDate, val end: LocalDate, val amountMinor: Long)
fun buildForecastBuckets(items, currencyCode, days, today = LocalDate.now()): List<ForecastBucket>
data class ForecastSeries(val label: String, val color: Color, val values: List<Long>)
ForecastChart(buckets, modifier, height = 148.dp, contentDescription, lineColor, fillColor,
              labelColor, valueFormatter, series = emptyList(), markerBackground)
data class DonutSlice(val label: String, val value: Long, val color: Color)
CategoryDonutChart(slices, modifier, strokeWidth = 18.dp, trackColor, contentDescription,
                   center: @Composable BoxScope.() -> Unit)
data class BarDatum(val label: String, val amountMinor: Long, val highlight: Boolean = false)
MonthlyBarsChart(bars, modifier, height = 150.dp, contentDescription, accent, accentEnd,
                 valueFormatter, onBarSelected = null)
BudgetGauge(progress, modifier, strokeWidth = 16.dp, progressColor, progressColorEnd,
            trackColor, contentDescription, content: @Composable BoxScope.() -> Unit)
PriceSparkline(points, modifier, lineColor, contentDescription)
CategorySpendRow(label, amountText, fraction, color, modifier, supporting = null)
internal fun rememberChartReveal(): State<Float>
```

Chart contracts applied here:

- Pure helpers are separated from drawing (`buildForecastBuckets` is unit-tested; the chart
  just consumes it).
- Every chart takes a `contentDescription`; charts that are interactive also expose their
  readout as visible text, not only in semantics.
- `ForecastChart`: tap/drag sets a selected bucket -> dashed guide, emphasized point and a
  date-range + formatted amount row; releasing keeps nothing stale (the row resets to axis
  labels). With `series`, one colored line per renewal type is drawn on the total's scale, and
  the aggregate line is skipped; the legend wraps.
- `CategoryDonutChart`: tap hit-tests by angle and radius; the selected arc thickens, others
  dim, and the center shows `label` + share until tapped again.
- `MonthlyBarsChart`: bars sit in a bottom-aligned slot so the label row is never clipped by a
  tall bar; inactive bars use a low-alpha accent gradient so the selected bar is unmistakable.
  Labels are a fixed `labelSmall` (no per-bar auto-size, which made neighbouring labels
  different sizes) and ellipsize only when a formatted amount cannot fit. Standalone charts
  toggle off on a second tap; when a host supplies `onBarSelected`, selection is kept (no
  deselect) and selection state survives highlight-only rebuilds because it is keyed on
  `bars.size`, so a host-driven list stays in sync with the highlighted bar.
- `CategoryDonutChart`: the selected-slice center block is width-bounded to 56% of the chart so
  labels/percentages stay inside the ring.
- `BudgetGauge`: 270-degree open ring; progress animates on reveal; the center slot holds the
  percentage and label.
- `PriceSparkline`: compact history with an end-point dot; it stays informational by design
  (96x40 in Detail).
- Reveal/performance: every chart reads `rememberChartReveal()` only in Canvas draw or
  layout-phase width/height helpers, never in composition; selection state resets only when
  the data changes (`buckets`, `slices`, `bars.size`) and interaction updates only the
  selected index.

### Icons

A hand-built stroke set on a consistent grid (Home, PieChart, Calendar, Settings, Plus, Close,
Check, CheckCircle, Back, Chevron*, Search, Filter, Sort, Bell, BellOff, Lock, Key,
Fingerprint, Shield, Crown, Wallet, Receipt, Scan, Share, Download, Upload, FileText,
FileSpreadsheet, Trash, Edit, Copy, Refresh, Repeat, Alarm, Clock, Hourglass, Sparkles, Sun,
Moon, Monitor, Palette, User, LogOut, Info, AlertTriangle, TrendingUp/Down, ArrowUpRight/
DownRight, Gift, Tag, Target, Zap, Globe, More, MoreVertical, Pause, Play, Circle, Droplet,
Forward, Undo, Umbrella, Coins, Eye, Logo) plus `categoryIcon(category)`. Mixing icon sets is
visible; one stroke language is the rule.

### Date and time pickers

`AppDatePickerDialog(initialEpochDay, onDismiss, onConfirm)` wraps the stock Material 3
`DatePickerDialog`/`DatePicker` behind Layer 1 tokens and epoch-day conversion:

- `epochDayToUtcMillis` and `utcMillisToEpochDay` are pure UTC conversions so the local date
  selected in the picker round-trips to an epoch day without timezone drift.
- The dialog uses the app's 10dp shape, localized `cancel_label`/`ok_label` text buttons and
  returns the selected epoch day (or dismisses if nothing is selected).
- `rememberAppTimePickerState(initialHour, initialMinute, is24Hour)` centralizes time-picker
  state; `AppTimePicker` (dial) and `AppTimeInput` (keyboard) expose the stock Material 3
  controls inside token-styled dialogs/sheets.

---

## 23. Deep dive: shell and navigation

```kotlin
@Serializable data object HomeRoute
@Serializable data object InsightsRoute
@Serializable data object CalendarRoute
@Serializable data object SettingsRoute
@Serializable data object SettingsAccountRoute
@Serializable data object SettingsPremiumRoute
@Serializable data object SettingsSecurityRoute
@Serializable data object SettingsAppearanceRoute
@Serializable data object SettingsDefaultsRoute
@Serializable data object SettingsNotificationsRoute
@Serializable data object SettingsBackupRoute
@Serializable data object AddRoute
@Serializable data object OnboardingRoute
@Serializable data object SignInRoute
@Serializable data object SignUpRoute
@Serializable data object ForgotRoute
@Serializable data object DraftsRoute
@Serializable data object PaywallRoute
@Serializable data object BillingRoute
@Serializable data class DetailRoute(val id: Long)
@Serializable data class EditRoute(val id: Long)

enum class PaneBehavior { LIST_DETAIL, DETAIL, FULL_SCREEN }
data class DestinationSpec(topLevel: Boolean, hidesDock: Boolean, showsAddAction: Boolean,
                           paneBehavior: PaneBehavior)
```

- **No route-string sniffing.** The current destination is resolved with
  `NavDestination.hasRoute<T>()` / `entry.toRoute<T>()` into a typed object, then
  `destinationSpec()` decides chrome. There is zero `route.contains` in main code.
- **Top-level navigation:** `popUpTo(graph.findStartDestination().id) { saveState = true };
  launchSingleTop = true; restoreState = true` - tab state survives.
- **One Scaffold owns chrome.** `RenewalApp` hosts a single Material 3 `Scaffold` with a
  transparent container over the root `Box.background(RenewalTheme.colors.background)`: a
  status-bar spacer top bar on top-level routes, the adaptive navigation, the FAB
  (`DestinationSpec.showsAddAction`, hidden while the IME is open) and a `SnackbarHost`
  rendering `AppSnackbar`.
- **Compact phone bottom bar** (`<600dp`, top-level only): stock `NavigationBar` with 4
  `NavigationBarItem` entries (Home/Insights/Calendar/Settings), localized `@get:StringRes`
  labels, `secondaryContainer` indicator, single-line labels; above 1.3x font scale only the
  active item shows a label. Hidden on non-top-level routes and while the IME is open
  (`WindowInsets.ime` bottom > navigation bar bottom).
- **Rail** (`>=600dp`, top-level only): stock `NavigationRail` with the same 4 items
  (`windowInsets = WindowInsets(0)`), `navigationBarsPadding()` and the same label policy.
  There is no brand mark or add button inside the rail; the FAB is owned by the Scaffold.
- **Two-pane** (`>=840dp`): list-detail with **one detail source**. Selecting a row sets
  `selectedDetailId`; the pane (`detailPaneWidth(width)`, 360-520dp) renders
  `DetailScreen(inPane = true)` beside the list instead of pushing a duplicate route. Only
  `PaneBehavior.LIST_DETAIL` routes show the pane; leaving the section clears it.
- **Breakpoints** live in `NavigationPolicy.kt`: `<600` bottom bar, `600-840` rail, `>=840`
  rail + two-pane.
- **Transitions:** `spatialEnter/Exit` fade + horizontal slide + slight scale, mirrored on
  pop; reduced motion collapses to a fade.
- **Message host:** `SnackbarHost` with `AppSnackbar`; `UiMessage` localized via
  `UiMessage.localized()`; undo prompts show the localized (singular or bulk) template +
  Undo action and route `vm.undo()`/`vm.dismissUndo()`.
- **Deep links:** `Intent` extra `item_id` (Long), initial intent + `onNewIntent`, consumed once
  via `onDeepLinkConsumed()`; on two-pane it selects the detail pane, otherwise navigates to
  `DetailRoute(id)`.
- **Start destination:** resolve `onboardingDone` before creating the NavHost
  (`frozenStart` keeps it stable for the session).
- **Lock gate:** lives above the shell in `MainActivity`.

---

## 24. Deep dive: screens

Every screen draws on the root Layer 1 background (no own background) and receives an
inset-correct content area from the shell; Add/Edit-style scrolling forms handle IME/nav
padding and bottom clearance themselves.

**Onboarding** - 3 pages (value, categories, privacy) + optional notification permission card:
brand mark + overline, progress and step dots, hero display type, a sample renewal card
(`AppCard`, localized sample item), a story card, a category strip, a privacy panel,
Next/Skip/Get started. Completing writes `onboardingDone` (double-tap guarded, loading state).

**Home** - header (title, subtitle, share), drafts banner, trials-ending banner, spend hero
(`AnimatedAmount`, year/next-30-days/active count, secondary currency chips, budget gauge),
next-renewal strip, search, filter grid (Status/Sort/Categories/Agenda), notification banner,
spending-by-category glance (donut with a width-bounded, auto-sized center total that stays
inside the ring + top rows; row meta is one wrapping "Recurrence · amount" line so the trailing
Mark paid action can never clip it), agenda groups or flat upcoming list with Mark paid, empty
and filtered-empty states, free-limit note. Long-pressing a card starts multi-select: a
`BulkSelectionBar` (opaque tonal `AppCard`, TopCenter overlay) shows the selected count,
Select all/Clear and Close, plus Mark paid / Pause / Cancel / Delete, each routed through the
same undoable ViewModel bulk methods as the single-item actions.

**Detail** - `AppTopBar` + category badge; hero (recurrence overline, name, animated amount,
urgency pill, localized date); price summary with sparkline; info card (cost, next date +
relative, started, real reminder time + every lead label, status, cancelled on/reason, notes,
template); payment history card (date + amount + currency per recorded charge, or an empty
hint); active switch; Mark paid / trial ended, Snooze 1/3 days, Mark cancelled (dialog with
reason chips), Edit, Duplicate, Delete (confirm -> back). Driven by `repo.itemById(id)` with a
skeleton; `inPane` reduces padding.

**Add / Edit** - `AppTopBar`; quick-add hero (Scan receipt, custom templates, Custom entry);
service search + template dropdown (`AppDropdownField` over the 61 built-in and any saved
custom templates); quick-add secondary buttons use the filled `TONAL` style; the hero has the
static top-right `HeroRingDecoration`; category chips; recurrence chips; cost + currency picker; free switch;
date picker; reminder time picker (`AppTimeInput` dialog, hour/minute/AM-PM) plus one or more
lead-day chips (`MultiLeadDaysPicker`) with a live "time · leads" preview line; notes with
counter; save-as-template dialog (name, saved for reuse); pinned save bar above the IME.
Validation for name/cost/date; the free-limit check is separate and never flags the cost field.
Editing preserves `clientId`/`updatedAt`/start/cancel metadata. OCR runs on a downscaled bitmap
through the recognizer abstraction; its review banner is transient; the form persists a draft.

**Calendar** - header + paused note; month card (`AppCard`: swipe left/right, prev/next,
Today, month total, progress hint, Monday-first labels, day grid with circular day faces where
the number and status dot share a centred column with a reserved dot slot so dots never touch
the digits, legend); repeats card; selected-day header with total; empty-day card; day cards
(open + mark paid, long-press starts the same bulk selection); Insights link.

**Insights** - forecast window chips 30/90/180/365 (the subtitle under the screen title follows
the selected window); hero with total due (no decorative handle line), charge count and the
interactive multi-series `ForecastChart`; trials
ending soon (exposure + rows with Open); price rises (loaded on IO); saved by cancelling;
spending-by-category rows + next-30 line; yearly donut stacked above a full-width legend (dot +
label with `weight(1f)`, up to 2 lines, amount right-aligned, no font shrinking) plus biggest
item; budget gauge + an interactive "Next 90 days" block on one type scale (18sp total; 15sp
titleSmall for the month header and its amount, item name, day number and row amount; 13sp
bodySmall muted for charge count, category, month abbreviation under the day and the tap hint;
12sp labelSmall only for chart axis labels): title + charge count on one row, month bars (one
per calendar month in the window, first month preselected, tap a bar to select) with a month
header, a 46dp day column and the name column sharing the same two-line structure (primary +
4dp + secondary) so their baselines line up, tappable rows (open the item), tabular-figure
amounts, a tap hint and an empty-month line, plus a "Set budget" outline action when no budget
is set; payment history ("Payment history" header with a count, the latest 8 payments per item with date, amount and currency, and an "N older payments" plural line when more exist); year-recap share and "Export to Excel" (SAF `CreateDocument`, `.xlsx`).

**Settings** - a hub with live summaries for Account, Premium, Security, Appearance,
Defaults, Notifications and Backup. Each opens a focused sub-page (`SettingsAccountScreen` …
`SettingsBackupScreen`) with an `AppTopBar` and `BackHandler`. Appearance holds
mode/theme/accent/effect selectors (including the dynamic-color opt-in on Android 12+);
Defaults holds currency, reminder presets and budget; existing dialogs (PIN setup, currency
picker, permission launchers, backup SAF) are preserved. The Backup page adds a scheduled
encrypted backup card (enable switch, interval chips 1/3/7/14/30 days, last-run line,
"Back up now", "Restore latest local backup"), a custom templates list (delete per row), and
an import preview dialog: new vs already-in-list counts, payments/templates to import, Merge
and a DANGER "Replace all".

**Auth** - sign in (email/password, busy state, Google only when configured, stub banner,
forgot/create links), sign up (confirm + 3-segment strength meter), forgot (reset + success
dialog). Errors always through `localizedValidationMessage` / `localizedAuthError`.

**Lock** - hero brand, biometric prompt when available, PIN field (digits, max 8,
`PinHasher.verify`), attempts >= 5 message, localized failure, continue when no PIN/biometric.

**Paywall** - headline/body, benefit rows, premium-active or plan cards (monthly/yearly,
formatted price, monthly equivalent, savings, best-value pill, radio, subscribe), restore,
billing event banner, trust line and terms.

**Billing** - status card, Restore and Plans, event banner, trust line; uses `billing.event`
(never raw `billing.message`).

**Drafts** - billing-notification detections as cards: source package, title/text, parsed
name/amount/date, age pill, Add (confirm) and Dismiss; skeleton before first emission; empty
state.

---

## 25. Deep dive: the localization boundary

The ViewModel never holds English UI copy.

```kotlin
sealed interface UiMessage {
    data class Added(val name: String) : UiMessage
    data object Saved : UiMessage
    data object FreeLimit : UiMessage
    data class Duplicated(val name: String) : UiMessage
    data class ImportComplete(val count: Int, val skipped: Int) : UiMessage
    data object ImportFailed : UiMessage
}
fun uiMessageStringRes(message: UiMessage): Int   // pure, unit-tested
object UiTextKeys {
    fun authFailureRes(message: String?): Int?     // repository English -> res
    fun billingEventRes(event: BillingEvent): Int
}
@Composable fun UiMessage.localized(): String
@Composable fun localizedAuthError(message: String?): String?
@Composable fun localizedBillingEvent(event: BillingEvent): String
```

- **Undo:** `UndoPrompt(kind: UndoKind { DELETED, MARKED_PAID, CANCELLED, PAUSED }, name,
  restore, extraRestores, paymentRecordIds)`; the shell shows the matching localized template
  (singular or bulk) with Undo; `vm.undo()` restores through the repository (price history only
  for deletes, deleting the payment rows the mark-paid created, re-inserting every item under
  its original id); `vm.dismissUndo()` clears it.
- All text via `stringResource` / `pluralStringResource`; dates via a locale-observable
  formatter; money via `MoneyUtils.format`.
- Never `Locale.getDefault()` inside composition (lint `NonObservableLocale`); use
  `LocalConfiguration`.
- Never `context.getString` inside composition for UI copy (lint
  `LocalContextGetResourceValueCall`); resolve with `stringResource` and pass into callbacks.
- Keep locales key-identical; verify with a script that diffs `<string name>` sets and plural
  counts. Current: 4 locales, 593 resources each (579 strings + 14 plurals), zero set
  differences, format arguments preserved.
- Plurals carry `one`/`many`/`other` where the language needs them (es/pt-BR).
- Format arguments must match the template type (`%1$d` gets an Int, never a formatted string).

---

## 26. Deep dive: widget and notification theming

Both resolve the palette without Compose:

```kotlin
val mode   = settings.themeMode.first()
val theme  = settings.appThemeKey.first()
val accent = settings.accentKey.first()
val dark   = when (mode) { DARK -> true; LIGHT -> false; else -> systemNight }
val colors = RenewalColorResolver.colors(theme, accent, dark)
// or single roles: RenewalColorResolver.primaryArgb/backgroundArgb/surfaceArgb/onSurfaceArgb
```

- **Glance widget:** background/surface/ink/muted/primary/onPrimary/outline/urgent from the
  resolved `RenewalColors`; header in primary, monthly total in money style, subtitle, up to 3
  upcoming rows sorted by date, `+N more`, per-row Mark paid broadcast and a row click that
  deep-links `item_id`. The whole widget opens the app. Update widgets after every item write
  and after theme/accent/mode changes.
- **Notifications:** one channel with a localized name; one grouped alert per scheduled slot
  with tag `renewal_reminder_<id>_<slotKey>` (snooze slot `-1` renders as `snooze`) and a
  deterministic mixed 32-bit request code per action - never `Long.toInt()` truncation; cancel
  with the same tags. An `InboxStyle` summary (`renewal_reminders_summary`) is rebuilt from the
  currently active alerts (excluding itself) and `GROUP_ALERT_CHILDREN` is set on children and
  summary so the group alerts once. Title/body localized, accent from
  `RenewalColorResolver.primaryArgb`, actions Mark paid / Snooze with localized labels and deep
  links.
- Widget and notification code contain zero raw colors: every color comes from Layer 1 ARGB
  roles.
- The worker re-reads the item from the DB and validates name/currency/date and that the slot's
  lead day still belongs to the item before posting, so stale work can never notify with old
  payload data. Pure hash arithmetic for the request codes stays local to `ReminderWorker`.

---

## 27. Deep dive: persistence, backup and drafts

### DataStore settings

`theme_mode` (system/light/dark), `app_theme_key` (9 keys), `accent_key` (11 keys), `ui_effect`
(6 keys, default glass), `currency_code`, `default_lead_days`, `monthly_budget_minor`,
`onboarding_done`, `app_lock_enabled`, `pin_hash`, `signed_in_email`, premium cache,
`scheduled_backup_enabled`, `scheduled_backup_interval_days`, `scheduled_backup_last_ms`, and
`form_draft_json` (the in-progress Add/Edit form). Every setter validates/clamps; every value
is exposed as a `Flow`.

### Backup

- `VERSION = 8`; export writes `{version, settings:{currencyCode, defaultLeadDays, themeMode,
  appThemeKey, accentKey, surfaceEffectKey, monthlyBudgetMinor}, items:[...], payments:[...],
  templates:[...]}`. Items carry `reminderTimeMinutes` and `extraReminderLeadDays`.
- v1-v7 import still works because newer fields are optional on read; older backups default
  `surfaceEffectKey` to `glass`, `reminderTimeMinutes` to 540 and no extra lead days.
- Hardened import: 5 MB size cap, 5000-item cap, epoch-day range checks, name/cost/currency
  validation, duplicate skipping (stable `duplicateKey` = name + price + due date + currency,
  clientId-aware), notes/template length caps, control-character stripping,
  cancellation-reason whitelist, settings sanitized (unknown theme/accent/effect fall back).
- `importJsonDetailed` returns `ImportResult(items, skipped, settings, payments, templates,
  version)`; import applies settings through `applyBackupSettings`.
- Import UI shows a preview first: `AppViewModel.buildImportPreview` counts new vs duplicate
  items and the payments/templates to import; `applyImport(preview, replace)` then merges
  (skip duplicates) or replaces all data.
- Export/import via SAF; CSV export (`CsvExport`) and the Excel workbook (`ExcelExport`, a
  dependency-free OOXML zip writer: Summary / Renewals / Schedule / Price history sheets) use
  the same repository snapshot; `RenewalRepository.exportAllPriceHistory()` feeds the price
  history sheet.

### Encrypted local backups

- `BackupCrypto` encrypts the v8 JSON with an AES-256-GCM key from the Android Keystore;
  `LocalBackupStore` writes `RNWB1` magic + 12-byte IV + ciphertext into `filesDir/backups`
  atomically and prunes to the newest 14 files.
- `ScheduledBackupWorker` (unique periodic work, interval 1-30 days synced from settings and
  re-applied on boot) creates a backup and records the last-run timestamp; the Backup page can
  also back up now or restore the latest file (read + decrypt on `Dispatchers.IO`).

### Room

Version 5, `exportSchema = true`, committed schema JSON, explicit
`MIGRATION_1_2 / 2_3 / 3_4 / 4_5` in `ALL_MIGRATIONS`, no destructive fallback. v5 adds
`payment_records` (immutable charge rows: item id/client id, amount, currency, paid time, due
day) and `custom_templates`, plus `reminder_time_minutes` (default 540) and
`extra_reminder_lead_days` on `renewal_items`.

### WorkManager

On-demand initialization from `RenewalsApplication : Configuration.Provider`; the eager
`androidx.startup` initializer is removed in the manifest.

### App lock

Salted SHA-256 PIN (`PinHasher`), optional biometric prompt (requires a `FragmentActivity`),
session unlock state in the ViewModel (rotation keeps it, process death re-locks), re-lock after
15 s in background via a lifecycle observer.

### Form drafts

- Model: `FormDraft(itemId, name, categoryKey, recurrenceKey, costText, currency,
  pickedEpochDay?, lead?, customDaysText, notes, templateKey?, isFree, reminderTimeMinutes?,
  extraLeadDays?, savedAtEpochMs)`.
- Codec: `FormDraftCodec.encode/decode` with `ignoreUnknownKeys`; `sanitized()` clamps name,
  notes, cost text, lead, enum keys, currency, epoch day and timestamp.
- Lifecycle: read once on open -> if `itemId` matches, restore fields and show the banner;
  debounced (500ms) save while typing; save on back and on dispose; **read live state at
  dispose** (not a composed snapshot) so a successful save cannot resurrect the draft; clear
  after save; Discard resets to defaults and clears storage.
- Separate from `DetectedDraft` (billing-notification guesses) even though both are "drafts".

---

## 28. Deep dive: performance and accessibility

### Performance rules applied

- `remember` filters, groupings, reports and formatted strings keyed on their inputs.
- Every `LazyColumn` item has a stable `key` and a `contentType` (Home, Calendar, Detail,
  Drafts, Add/Edit); no nested lazies inside scrolling columns.
- No blur anywhere: content is opaque Material 3 tonal surfaces. Animated values are deferred
  out of composition - chart reveal is a `State<Float>` read only in draw/layout phase,
  spend bars animate through `Animatable` + `snapshotFlow`/`collectLatest`, bar/category
  widths use layout-phase `fractionalWidth`/`fractionalHeight`, and press scale is read inside
  `graphicsLayer {}`.
- Prefer `drawBehind` over extra layout nodes.
- Guard platform-only APIs with version checks / `@RequiresApi` helpers.
- Variable fonts (no bitmap scaling in the hot path); OCR decodes a downscaled bitmap
  (max 2400px).
- Keep `androidx.startup` initializers minimal; avoid work in `Application.onCreate`.
- State is collected with `collectAsStateWithLifecycle` (shell, screens, MainActivity) so
  flows stop in the background.
- Chart interaction updates only the selected index (no full recomposition of the data).

### Accessibility rules applied

- 48dp minimum touch targets (`Layout.touchTarget`); `AppIconButton` is a 48dp square.
- `contentDescription` on every icon-only control; `null` for decorative icons next to text.
- Roles: stock `NavigationBarItem`/`NavigationRailItem` tabs expose selected state,
  `Role.Button` for cards and rows, `onClickLabel` describing the outcome; switches are
  labelled by their row title.
- Card summaries are sentences: name, relative date, amount (`a11y_card_summary`).
- Container/content pairs from Layer 1 are always contrast-checked; accent-derived text goes
  through the solver.
- Respect font scale (no fixed text heights), reduced motion and TalkBack order.
- Charts expose a summary description; the interactive readout is visible text as well.

---

## 29. Deep dive: testing strategy

Tests are pure JVM unit tests (no instrumentation) and they encode product invariants, not
implementation details. The suite is 35 test classes / 178 tests under `app/src/test`
(`LayerOneThemeTest`..`LayerTenBillingPaywallTest`, feature-batch suites, hardening and
localization parity). Categories:

- **Theme/accent resolution:** `ThemeKey`/`AccentKey` keys stay in sync between settings and
  Layer 1; every theme x accent x mode yields opaque ARGB; the accent keeps background/surface
  stable; dark canvas is true black; `RenewalColorResolver.primaryArgb` matches the resolved
  `primary`; contrast-safened text keeps its ratio; all 9 themes + 11 accents + 6 legacy
  effect keys resolve cleanly.
- **Backup:** v8 round trip of settings + accent + surface effect + payments + templates,
  `reminderTimeMinutes`/`extraReminderLeadDays` on items; v7/v6/v5/v1 payloads still import;
  hostile accent/effect sanitized; invalid epoch days rejected; hostile text handled.
- **Surface treatment mapping:** the 6 persisted effect keys map through
  `surfaceTreatmentFor` (`glass`/unknown -> `GLASS_CHROME`, the other five -> `STANDARD`);
  the key set matches `SurfaceEffectDefaults.KEYS` and the backup allow-list; invalid key
  falls back to glass; persistence through DataStore.
- **Spacing/layout tokens:** card padding uses the constants; explicit gaps use the scale.
- **UI mapping:** every `UiMessage` variant resolves to a resource; every `BillingEvent`;
  known auth failures map and unknown ones fall back.
- **Notification identity:** unique tag per item (no 32-bit truncation); 200 request codes
  distinct.
- **Chart helpers:** forecast buckets tile the window with no gaps and sum the occurrences.
- **Sync:** cancellation fields survive `RenewalItem -> RenewalItemRecord -> RenewalItem`.
- **Data sanity:** template keys unique, currencies unique and valid.
- **Home query:** text/status filters, sorts and agenda grouping total equals input size.
- **Form drafts (new):** codec round trip, garbage/unknown-key handling, hostile-value
  sanitizing (enum keys, currency, clamp, length caps, invalid epoch day).
- **OCR heuristics (new):** total beats tax/subtotal; dates/card numbers/years are not
  amounts; currency symbols and thousands separators; multi-amount total line; merchant noise;
  slash/month-name dates; implausible totals.

Why this works: the risky logic is pure (color math, parsing, grouping, serialization,
backup), so it can be tested without a device. The UI itself is verified visually, not by
assertions on Composables.

---

## 30. Deep dive: verification in practice

### Commands used

- Font scale: `adb shell settings put system font_scale 1.3` (reset to 1.0; 2.0 is a stress
  test beyond Android 13's normal max).
- Display size: `adb shell wm size` / `wm density` (320 is the 360dp phone configuration on
  a 720px-wide device; 280 simulates a large display size).
- Locale: per-app language in system settings (or the debug flow), then relaunch.
- Notification inspection (shade closed): `adb shell dumpsys notification --noredact`.
- Force a worker: `adb shell cmd jobscheduler run -f com.nitish.renewals <jobId>`.
- UI bounds: `adb shell uiautomator dump /sdcard/ui.xml` + `adb shell cat`.
- Wake before capture: `input keyevent KEYCODE_WAKEUP` + `wm dismiss-keyguard`.

### The QA record (as of this writing)

**Historical (pre-rework, before the Step 11 Material 3 migration):**

- Emulator API 37, 360dp: onboarding, Home (empty + populated, light/dark), Insights,
  Calendar, Settings hub/sub-pages, Detail, Add/Edit with the date picker, all 9 themes and
  6 effects spot-checked, 1.3x/2.0x, es/hi/pt-BR smoke, backup v7, notification posting.
- Physical phone (Samsung SM-F127G, Android 13/API 33, 720x1600, density 320 = 360dp,
  font scale 1.1) on 2026-12-20: upgrade install preserved data; 9 themes x light/dark with
  Glass; 6 effects x light/dark on Cobalt Current with `ui_effect` checked per switch;
  1.3x/2.0x; large display size (density 280); es/hi/pt-BR; backup v7 round trip; reminder
  notification (channel, priority, accent, actions). The phone later went offline; post-fix
  recaptures are carried forward in the QA checklist.
- Open at that time: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet
  two-pane, Paywall/Billing, auth/lock flows, live notification-action tap, native translation
  review.

**Step 11 (Material 3 rework) status:**

- Static guardrails verified on the final tree: zero raw hex/`Color(0x` outside Layer 1,
  zero hardcoded user-facing strings in `ui/`, zero `route.contains` in main code, zero raw
  colors in widget/notification code, and exact 4-locale string/plural parity.
- Unit tests and the release build are the final gate; the post-rework visual/device pass on
  `RZ8RA1ZQTTM` is still pending (install with `adb install -r`). Until that smoke test runs,
  no rework visual claim is made: the pre-rework device results above are historical.
- Carried forward: device smoke (9 themes + 11 accents light/dark, both treatments, font
  scales, locales, widget host, reminder posting), TalkBack, tablet two-pane, billing/auth/lock
  flows, native translation review.

### Honesty rules

- A screenshot is evidence; a preview is not.
- "Build green" says nothing about layout.
- Anything not run is listed as open, never marked done.
- Keep the QA checklist as the single source of truth for what is carried forward.

---

## 31. Deep dive: the build environment and its quirks

- **JDK:** `JAVA_HOME` pointed at the bundled JetBrains runtime (JDK 17) for every build.
- **KSP snapshot mismatch:** intermittent `IllegalStateException: Number of loaded files in
  snapshots differs` from `ClasspathSnapshot.diff` in the KSP task. Recovery: stop the daemon,
  delete `app/build/kspCaches` (and `app/build/kotlin` if needed), rerun with
  `--no-configuration-cache`. A plain retry sometimes works, but clearing is reliable.
- **No configuration cache:** builds used `--no-configuration-cache` to avoid stale-task and
  snapshot problems.
- **Long builds:** full compile + tests + assemble + lint can take 9-16+ minutes, longer when
  an emulator competes for CPU. Run heavy builds in the background and continue with
  non-overlapping work.
- **Compose preview renderer:** times out in this environment - device screenshots are the
  visual truth.
- **Emulator:** cold boot (`-no-snapshot-load -no-boot-anim -no-audio`) after a full stop;
  one bounded wait for `sys.boot_completed`; flaky taps right after screenshots; occasional
  blank first frame after install (force-stop + relaunch fixes it); adb can wedge after a
  laptop restart (`adb kill-server` / `start-server`).
- **Screen timeout:** the emulator sleeps during long builds - wake before every capture.
- **Console encoding:** PowerShell may display UTF-8 as mojibake; verify with `python -X utf8`
  and `repr()`, never "fix" based on console output.
- **Large file writes:** can truncate; always read back head/tail and compile.

---

## 32. The approaches catalog (everything applied here)

1. **Tokens-first design** - semantic roles before screens; no raw hex in UI code.
2. **Semantic naming** - `primary`, `muted`, `onHero`, `inset`, never `greenDark`.
3. **Independent design axes** - palette x mode x accent x surface effect, all combinations legal.
4. **Curated seed + derivation** - hand-author the identity, derive the rest with `blend`.
5. **Art-directed light and dark** - independent palettes, not inversions.
6. **Packed ARGB data model** - palettes are pure `Long` data, usable outside Compose.
7. **Pure resolver for non-Compose surfaces** - widget/notification share the palette via
   `RenewalColorResolver` (no Compose in Layer 1).
8. **Automated contrast** - binary-search solver instead of eyeballed colors.
9. **Invariants as tests** - opaque surfaces under accent, key-set sync, backup round trips.
10. **Sanitize at boundaries** - every persisted/imported value is validated and clamped.
11. **Versioned contracts** - theme keys, DataStore keys, backup versions.
12. **Component-first construction** - kit before screens; screens do not re-decide.
13. **Shell owns chrome** - typed routes + `DestinationSpec`, stock Material 3 bottom bar/rail/two-pane.
14. **Typed navigation** - no `route.contains`.
15. **Localization boundary** - `UiMessage` + resource mapping; ViewModel holds no copy.
16. **Delete legacy after porting** - no reachable old screens.
17. **One component set for every theme** - `cupertino` is a palette seed, not a native branch; a theme never changes interaction patterns.
18. **Reduced motion threaded through the design system** - not checked per screen.
19. **Treatment collapse** - six persisted effect keys map to two treatments; content stays opaque Material 3 and glass survives only as a chrome token contract.
20. **Deferred animation reads** - chart reveal, bars and press scale are consumed in layout/draw phase, not composition.
21. **Platform-gated APIs** - dynamic color (API 31+) and system-bar styling live behind version checks and `@RequiresApi` helpers with graceful defaults.
22. **Wrap before ellipsis** - text wraps by default; `TextAutoSize` only in bounded money boxes that must never clip; ellipsis only where truncation is acceptable.
23. **Insets-aware clearance** - the shell's single `Scaffold` computes system/IME insets; screens consume them instead of hardcoding.
24. **Center the content, pin the decoration** - day number centered, dot at the edge.
25. **Reserve gaps explicitly** - never rely on leftover space for separation.
26. **Bounded waits, batched adb** - verification designed like an algorithm.
27. **Evidence-based QA + carry-forward list** - screenshots or it did not happen.
28. **Root-cause logging** - the log records why, not only what.
29. **Docs as part of the deliverable** - theme.md, UI.md, log, plan, context, QA checklist.
30. **Pure domain helpers + tests** - money, dates, recurrence, grouping, parsing.
31. **Noise masking + scored heuristics** - OCR parses receipts instead of first-match numbers.
32. **Draft lifecycle design** - save/restore/discard/clear with dispose ordering.
33. **Transient state with an exit** - banners time out and can be dismissed.
34. **Separate business rules from field validation** - the free cap is not a cost error.
35. **One typeface, one spacing scale, one shape language** - consistency by construction; every theme shares the 10dp shape and the same Material 3 component set.
36. **Honest reporting** - verified vs. unverified is always stated.

---

## 33. Design review rubric

The ten criteria used for every screen (from the brief):

| # | Criterion | Pass condition |
|---|---|---|
| 1 | Intentional hierarchy | One obvious focal point; display for the hero, body for content, overline for labels - never three competing headline sizes |
| 2 | Real depth | Elevation/tonal layers for chrome and hero moments only; list rows are cheap solid surfaces with hairlines |
| 3 | Themed, not coloured | Every colour from tokens; swapping theme/accent/mode changes the whole screen coherently |
| 4 | Motion with purpose | Entrance/stagger/press/selection, all respecting reduced motion |
| 5 | States | Skeleton, empty, filtered-empty; feedback for every action |
| 6 | Edge-to-edge done right | Content draws under bars, interactive content padded out, dock/IME interplay correct |
| 7 | Localised | Zero English literals; plurals via resources; locale-aware dates/currency |
| 8 | Accessible | 48dp targets, descriptions, roles, sentence-like TalkBack labels |
| 9 | Adaptive | Phone/tablet/foldable/landscape: no clipped content, no duplicate detail source |
| 10 | Performance budget | Remembered computations, stable keys/contentTypes, no blur, deferred animation reads |

Added checks for this codebase:

- 360dp width at 1.0x and 1.3x with every label intact.
- Contrast budget met (muted >= 4.6:1, ink >= 7:1 after accent).
- No raw hex, no hardcoded English, no reachable legacy screen, no route sniffing.
- Bottom content clears the navigation bar/IME (shell-owned insets).
- Interactive charts have a visible readout.
- Light and dark both reviewed (content is opaque; there is no blur fallback to check).

---

## 34. Bringing the procedure to another app

The full variation matrix is in `theme.md` section 4; the short version:

- Treat this app as a **grammar, not a vocabulary**. Keep: architecture, token model,
  contrast discipline, adaptive shell idea, localization boundary. Change: every palette
  value, theme set, typeface, shape personality, motion personality, hero composition, icon
  set, copy voice.
- Aim for **under 40% visual overlap**. If two screenshots read as "same app, recoloured",
  iterate.
- Reseed a palette from your brand: neutral temperature, surface ramp, ink, primary
  contrast-checked, container pairs, secondary/tertiary hue rotations, hero gradient, aurora
  stops (desaturated), category/chart ramp, universal semantics.
- Pick 3-5 theme seeds that match the product's emotional register; rename every theme.
- Derive 8-12 accents with curated light and dark values; never hue-rotate blindly.
- Choose different typography pairings or a different single family, different shapes and
  different motion.
- Fill in the brief (name, seed, personality, themes, accents, type, shell, motion, hero
  moments) before writing code.
- Run the anti-copy self-check.

---

## 35. Retrospective: where the effort went

No fabricated percentages - this is the qualitative map of what consumed the work and how to
shorten it next time.

| Area | Why it took time | How to shorten it next time |
|---|---|---|
| Visual verification | Emulator instability, slow screenshots, many states | Build the harness first; batch captures; bounded waits; accept targeted smoke checks |
| Contrast and accent tuning | Many combinations, text on tinted surfaces | Automate with a solver and invariant tests from the start |
| 360dp / 1.3x / 2.0x fit | Every label can clip | Autosize policy + narrowest-case-first design + locale parity |
| Font and asset problems | Disguised HTML "TTFs" | Validate binaries on day one |
| Surface/glass calibration (historical) | Readability vs. beauty | Design the fallback and the alpha budget early; retire blur if it cannot pay for itself |
| Stock component mismatch | Material date picker (first replaced, later wrapped) | Decide early: wrap, restyle or replace - and revisit after the design system matures |
| KSP/build flakes | Classpath snapshot corruption | Document the workaround; clear caches before a big run |
| Rework rounds | First pass is never final | Budget a polish round explicitly |
| Language parity | 4 locales drift | Parity script in the loop |
| Data/backup compatibility | Old backups must keep importing | Version from day one; keep old-payload tests |

---

## 36. Decision log (questions that will come up again)

**Why one typeface instead of a display/body pairing?**
The three-family experiment made the same screen feel like different apps and complicated every
layout. One variable family with a broad weight range gives hierarchy without inconsistency.
If a future app wants an editorial serif, treat it as a deliberate pairing and test line
heights per role.

**Why both themes and accents?**
A theme is an identity (palette seed + hero + category ramps). An accent is a preference
layered on top. Keeping them separate multiplies choice without multiplying palettes.

**Why are there still 6 effect keys if only 2 treatments render?**
The keys are a persisted compatibility contract (DataStore and backup v8). `surfaceTreatmentFor`
maps them safely; the product renders opaque Material 3 content and keeps glass only as a
chrome token preview. Removing keys would break old backups for no product gain.

**Why must `background`/`surface` stay opaque under an accent?**
Accent tinting is a blend; tinting the base surfaces makes text contrast unpredictable and
makes the app look muddy. The accent owns highlights and ink-adjacent surfaces; the canvas
stays stable. A test enforces this.

**Why DataStore for form drafts instead of Room?**
It is a single small JSON blob tied to settings, read once, written debounced; a table would add
migration and DAO overhead for no query needs. If drafts become multi-user or queryable, move
them to Room - the codec stays.

**Why not train a custom ML model for receipts?**
The app is offline-first and the bundled engine is already on-device ML Kit. Shipping a custom
model needs training data, licensing, size budget and a fallback. Fixing the deterministic
parser is cheaper, testable and improves accuracy directly.

**Why per-renewal-type lines in the forecast?**
They answer "what kind of charges make up this total" without extra screens. Colors come from
the category ramp and are contrast-clamped against the hero surface. A per-item series was
considered; it becomes unreadable with many items.

**Why replace the Material date picker - and why bring it back?**
The custom token-native calendar was small and controllable, but it duplicated a maintained
platform component. In the Material 3 rework the stock `DatePickerDialog` was wrapped in
Layer 1 tokens (`AppDatePickerDialog`) with pure epoch-day conversion, keeping consistency
without owning a calendar implementation. Decide with the same lens: wrap, restyle or
replace - whichever costs least to keep correct.

**Why delete the legacy screens?**
Because a half-migrated UI drifts: two spacing systems, two color systems, two behaviors. The
only safe end state is one system.

**Why a NavigationBar/rail instead of the floating dock?**
The floating glass pill depended on blur and overlay chrome that no longer exists. Stock
Material 3 navigation is inset-correct, accessible, adaptive (bar -> rail) and cheaper to
maintain. The dock's identity lives on in the palette, hero and spacing, not in custom chrome.

**Why is Cupertino a theme and not a separate mode?**
It is a palette seed in the same token pipeline; one Material 3 component set serves every
theme. A separate mode would duplicate the shell for no interaction benefit.

**Why 4 locales?**
English base plus es, hi and pt-BR, all key-identical. Adding a locale is a resource-file
exercise plus a layout smoke test - no code change.

**Why packed `Long` ARGB instead of Compose `Color` in palettes?**
So the widget and worker can use the palette without Compose, and so tests can compare values
on the JVM. `toColor()` is a boundary concern.

**Why `--no-configuration-cache`?**
It avoided stale-task and KSP snapshot failures in this environment. It costs build time; keep
it until the toolchain is upgraded and verified.

---

## 37. Appendix: quick index - where to change what

| Task | Where |
|---|---|
| Add/change a theme | `ui/theme/Color.kt` (`ThemeSeed`, `ThemeKey`, `seedFor`), `SettingsRepository.APP_THEME_KEYS`, `data/Backup.kt` `THEME_KEYS`, `values*/strings.xml` (`app_theme_*`) |
| Add/change an accent | `ui/theme/Color.kt` (`AccentSeedPair`, `ACCENT_*`, `AccentKey`, `accentSeedFor`), `SettingsRepository.ACCENT_KEYS`, `AccentDefaults.KEYS`, strings |
| Add/change a surface effect key | `SurfaceEffectDefaults`, `SettingsRepository.SURFACE_EFFECT_KEYS`, `data/Backup.kt` `SURFACE_EFFECT_KEYS`, `surfaceTreatmentFor` in `Color.kt`, `SettingsScreen` effect cards, strings |
| Tune the glass-chrome preview / decorative tokens | `ui/theme/Color.kt` (`ThemeSeed` glass/aurora fields, resolver) and `SettingsScreen.SurfaceEffectPreview` |
| Typography | `ui/theme/Type.kt` |
| Spacing/shapes/layout | `ui/theme/Spacing.kt`, `ui/theme/Shape.kt` |
| Motion | `ui/theme/Motion.kt` |
| Contrast / color math | `ui/theme/Color.kt` (`ColorMath` helpers) + `ThemeContrastTest`/`ThemeGuardrailTest` |
| Theme host / system bars / dynamic color | `ui/theme/Theme.kt`, `MainActivity.kt` |
| A reusable control | `ui/components/*` |
| A chart | `ui/components/Charts.kt` (+ pure helper tests) |
| Chrome/navigation | `ui/shell/RenewalShell.kt`, `NavigationPolicy.kt`, `Routes.kt` |
| A screen | `ui/screens/*` |
| Strings | `app/src/main/res/values*/strings.xml` |
| Backup schema | `data/Backup.kt` + round-trip tests |
| Form draft | `data/FormDraft.kt`, `SettingsRepository`, `AddEditScreen` |
| OCR parsing | `domain/OcrParser.kt` + `FormDraftOcrTest` |
| Notification/widget theming | `RenewalColorResolver` consumers in `notifications/`, `widget/` |
| QA checklist | `docs/UI_QA_CHECKLIST.md` |
| This handbook | `UI.md` |

---

*End of UI.md. Keep it current: when a new lesson appears, add it here in the same session.*





