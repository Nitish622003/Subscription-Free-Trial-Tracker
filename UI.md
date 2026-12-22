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

The result: 9 themes, 11 accents, 6 surface effects, light/dark, 4 locales, one font family,
72 unit tests, and no raw hex colors anywhere in screens, shell or widget.

---

## 2. Architecture at a glance

### 2.1 Layers and folders

```
ui/design/        the design system - knows nothing about features
  theme/          tokens, palettes, registry, typography, shapes, spacing, motion, color math
  components/     buttons, inputs, surfaces, labels, pickers, dialogs, date picker
  charts/         canvas charts (forecast, donut, bars, gauge, sparkline, spend rows)
  effects/        glass surfaces, aurora backdrop, hero surface, sheets, top bars
  icons/          hand-built stroke icon set
ui/shell/         navigation chrome - dock, tab bar, rail, two-pane, snackbar host
ui/screens/       feature screens - consume tokens/components, own layout and state
data/ domain/ ... feature logic, persistence, pure math
```

Rules that keep the layers honest:

- `ui/design` never imports a feature screen or a data model it does not own (charts take
  plain values, not repositories).
- Screens never draw their own chrome and never hardcode colors, strings, or spacing values
  that exist as tokens.
- The widget and the reminder notification use the same `ThemeRegistry` colors as the app, so
  the product is visually one thing even outside the app.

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
RenewalsTheme(tokens, type, shapes, effect, reducedMotion)
                        |
        +---------------+----------------+
        v               v                v
   RenewalShell     screens          dialogs/sheets
```

- Settings are persisted as **keys**, never as colors: `theme_mode`, `app_theme_key`,
  `accent_key`, `ui_effect`. The palette is derived from the keys at runtime.
- `MainActivity` is the only place that wires keys to the theme. Screens only read
  `AppTheme.tokens` / `AppTheme.type` / `AppTheme.shapes` / `AppTheme.effect`.
- Widgets and notifications cannot compose the app theme, so they resolve colors through
  `ThemeRegistry.primaryArgb(themeKey, accentKey, dark)` instead.

### 2.3 The theme pipeline

```
ThemeSpec (curated seed: family, light/dark palette, radii, motion, type personality)
    -> ThemePalettes (full palette per theme, packed ARGB Longs)
    -> toTokens(palette)            contrast-safens text tokens
    -> withAccent(tokens, accent)   re-derives ink/muted/secondary/surfaces from the accent
    -> ThemeTokens                 everything the UI consumes
```

Two details matter:

- **Packed ARGB `Long`** is the interchange format (`0xFF0E8F6E`). `toColor()` converts at the
  Compose boundary. This keeps palettes data-only, testable, and usable from the widget.
- **The registry** (`ThemeRegistry`) maps stable string keys to specs. Keys are the
  persistence and backup contract; adding a theme is additive and old keys never change.

---

## 3. The design model

### 3.1 Independent axes

| Axis | Values | Persisted key | Why independent |
|---|---|---|---|
| Palette theme | sage, ocean, clay, forest, sand, midnight, rose, mono, cupertino | `app_theme_key` | identity |
| Mode | system, light, dark | `theme_mode` | environment |
| Accent | default, mint, cyan, cobalt, violet, magenta, rose, coral, amber, lime, mono | `accent_key` | personalization |
| Surface effect | glass, solid, soft, tinted, neumorphic, outline | `ui_effect` | material feel |

No axis is allowed to be a proxy for another. The effect selector is explicitly *not* part of
the theme selector; the accent is not a theme. This was a deliberate decision and it is what
keeps the matrix from collapsing into special cases.

### 3.2 Semantic tokens, not colors

A screen asks for a *role*:

- `background`, `surface`, `surfaceHigh`, `inset`
- `onBackground`, `onSurface`, `muted`, `outline`, `outlineSoft`
- `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondary`
- `error`, `errorContainer`, `onErrorContainer`, `successContainer`, `warningContainer`
- `heroStart`, `heroEnd`, `onHero`, `onHeroMuted`
- `auroraA/B/C`, `glassAlpha`, `glassBorder`, `shadowTint`
- chart ramps and category colors (`chartAt(i)`, `categoryColor(key)`)

The same screen therefore renders correctly in 9 themes x 2 modes x 11 accents x 6 effects
without a single `if (theme == ...)` in a screen. Family-specific behavior (e.g. the
Cupertino grouped-list look) lives in the design system, not in feature code.

### 3.3 Contrast is a feature

Accent swap can turn a safe palette into unreadable text. The solution is a solver, not a
manual palette per accent:

```
ensureContrast(foreground, background, minRatio)
  -> binary-search toward black or white until the WCAG ratio is met
```

Applied in `toTokens`:
- `muted` >= ~4.6:1 on background, surface and surfaceHigh
- `onHeroMuted` >= ~4.6:1 on both hero gradient stops

Applied in `withAccent`:
- ink (`onBackground` / `onSurface`) >= ~7:1
- `muted` >= ~4.6:1
- accent-tinted `surfaceHigh`, `inset`, `outline`, `outlineSoft`, `glassBorder`,
  `shadowTint`, aurora stops

**Invariant locked by a test:** under a non-default accent, `background` and `surface` must
stay identical to the base palette (other tokens may tint). That test exists because an early
accent implementation recolored everything and destroyed surface opacity. When a design rule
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
- Shapes come from `AppTheme.shapes` (`sm`, `md`, `lg`, `xl`, `pill`); no ad-hoc
  `RoundedCornerShape(17.dp)` in a screen.
- Layout metrics: `touchTarget 48`, `primaryControl 56`, `dockHeight 68`,
  `dockClearance 118`, `topBarHeight 56`, `hairline 1`, breakpoints `600 / 840`.
- Bottom clearance is computed: `dockClearanceWithInsets()` adds the live navigation-bar
  inset, so the last row is never under the dock or the system bar, on gesture or 3-button
  navigation.

### 3.6 Motion

- Springs and short tweens for press, selection and page transitions; chart reveal ~850 ms.
- `AppTheme.reducedMotion` collapses animations to their end state - the flag is threaded
  through the design system, not checked per screen.
- Haptics accompany meaningful selection (day pick, chip, save).
- Motion is feedback, never decoration that delays the user.

### 3.7 Glass and aurora

- `glassSurface()` branches on `AppTheme.effect`:
  - **Glass** - real Haze blur + low-alpha tint gradient + luminous rim.
  - **Solid** - opaque gradient + fine outline.
  - **Soft** - elevated card with gentle shadow.
  - **Tinted** - theme-washed gradient + primary rim.
  - **Neumorphic** - dual light/shade emboss via `drawBehind`.
  - **Outline** - flat fill + bold ink border + offset shadow.
- The aurora backdrop is a live shader on modern APIs with a static blob fallback on older
  ones. It was deliberately calmed (desaturated toward the canvas, slower drift, lower
  amplitude and glow) because the first version was vivid enough to fight the content.
- Glass readability is tuned twice: the tint overlay alpha is raised for legibility, and the
  no-blur fallback is more opaque than the blurred path. Blur is never a substitute for
  contrast.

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

A curated seed (`ThemeSpec`) plus a derivation pipeline produced each palette. Eight themes
across five families were shipped first; a ninth (`cupertino`, a native-system family) was
added later **without touching the original eight keys**. Backup gained the new keys at
version 6/7 while old backups kept importing.

**Lesson:** theme keys are contracts. Adding a theme must be additive; never rename or
recycle a key.

### Phase 3 - Build the component kit

Buttons, text fields, pickers, chips, dropdowns, cards (`GlassCard`, `HeroSurface`), top bars,
sheets, snackbar, empty state, info banner, section titles, list rows and charts. Each
component reads tokens and is responsible for dark/light, every effect, large font scales and
long localized labels.

**Lesson:** components encode design decisions once. If a screen has to fix a component's
spacing for it, fix the component instead.

### Phase 4 - Build the shell

The dock, iOS-style tab bar, navigation rail, two-pane list-detail, snackbar host and glass
top bars. Navigation uses typed routes - never substring matching on a route name.

**Lesson:** chrome is infrastructure. Typed navigation and inset-aware layout belong in the
shell, not copied into every screen.

### Phase 5 - Rebuild the screens, then delete the old ones

All screens were rewritten on the design system and the legacy screen/theme files were
deleted in the same effort.

**Lesson:** keeping the old system "just in case" guarantees drift. Port, verify, delete.

### Phase 6 - Verify on a device, in a matrix

Because the Compose preview renderer times out in this environment, verification is emulator
screenshots: 9 themes x light/dark, 6 effects x light/dark, font scales 1.3x and 2.0x, a large
display size, es/hi/pt-BR, backup export/import, and notification posting. A physical phone
was used when available. Findings were fixed and re-captured.

**Lesson:** the matrix finds things a single "looks good" screenshot never will. Budget for
it, and keep the screenshots as evidence.

### Phase 7 - Expect a polish round (and plan for it)

After the system was "complete", two rework rounds still happened:

- **Round A:** accent-aware text/contrast, calmer aurora, Home filter dropdowns, reminder
  preset chips, a Settings hub with sub-pages.
- **Round B:** circular calendar day targets, interactive charts, a clean dock capsule,
  inset-aware bottom clearance, a custom date picker, automatic form drafts, an OCR parser
  overhaul, transient scan feedback, bolder text, legend/spacing fixes, and a multi-series
  forecast.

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
  text tokens.
- **Lesson:** blur is an effect, not a contrast strategy. Always design the fallback.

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
- **Fix:** `AppDatePickerDialog` - token surface, month navigation, locale week start,
  6-week round-day grid, today ring, dimmed out-of-month days, localized descriptions.
- **Lesson:** wrap or replace stock components that cannot be tokenized. Do not ship a
  foreign-looking control inside a designed app.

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
- **Fix:** `dockClearanceWithInsets()` = dock clearance + live nav-bar inset, applied to every
  list screen's content padding; the empty state was compacted.
- **Lesson:** floating chrome needs *computed* clearance. Test gesture and 3-button nav.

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

- **Define the axes before any screen:** palette, mode, accent, surface effect (and any other
  personalization). Decide explicitly which are independent and which are not.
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

- **Define breakpoints** (600 / 840 here) and what changes at each (dock -> rail ->
  list-detail).
- **Define insets handling:** edge-to-edge, status/navigation bars, IME, and computed
  clearance for floating chrome.
- **Decide the shell contract:** who owns the dock, top bars, snackbar, back handling,
  deep links. Typed routes, never substring matching.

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
matrix (reseeding palettes, family mixes, accent sets, typography alternatives, shape
personalities, layout variants, motion personalities, glass intensity, hero composition,
copy voice) plus an anti-copy self-check.

1. **Pick a different personality first.** Write one paragraph: calm/dense, playful/serious,
   editorial/utility. Choose a family mix, a shape language and a motion personality that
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
*verification matrix*, the *log with root causes*. Not the sage palette, not the dock shape,
not this app's typography.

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
- [ ] 6 surface effects x light/dark on one theme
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

1. Add a `ThemeSpec` entry and its palette to `ThemePalettes`.
2. Add the key to `APP_THEME_KEYS` (Settings, backup sanitization).
3. Add a localized display name/hint in all 4 locales.
4. Keep existing keys untouched; backup import defaults missing keys.
5. Add/extend a registry test (key set sync) and spot-check light/dark on a device.

### Add an accent

1. Add the tone to the accent registry and `ACCENT_KEYS`.
2. Add the localized label.
3. Verify contrast on background, surface, surfaceHigh and hero (the solver should handle it).
4. Spot-check a dialog, a chart and the notification color.

### Add a surface effect

1. Add the id to `SurfaceEffectId`/`SurfaceEffectDefaults` and `SURFACE_EFFECT_KEYS`.
2. Implement its branch in `glassSurface()` (and decide its aurora lift).
3. Add localized label + hint.
4. Check every component that nests surfaces (cards in sheets, dock, snackbar).

### Add a string

1. Add to `values/strings.xml`.
2. Mirror in `values-es`, `values-hi`, `values-pt-rBR` (same resource count).
3. Use format arguments, not string concatenation, for sentences.
4. Plurals get `one`/`many`/`other` where the language needs them.
5. Re-check long translations on 360dp.

### Add a component

1. Decide its semantic roles and states.
2. Build it token-only, with content padding from the constants.
3. Support dark/light, effects, 1.3x, long labels.
4. Add semantics (role, content description).
5. Use it in at least two places or delete it.

### Add a screen

1. Use the shell's chrome; do not draw your own dock/top bar.
2. Use `GlassCard`/`HeroSurface` and `CardContentPadding`.
3. Content padding bottom = `dockClearanceWithInsets()`.
4. Empty/loading/error states via the shared components.
5. All strings localized; all colors tokens.
6. Verify at 360dp and 1.3x before claiming done.

### Change typography or spacing

Change the scale/constants, not individual screens. Then re-check the matrix - this is
exactly the kind of change that breaks many screens at once.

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

- Colors only through `AppTheme.tokens` (or `ThemeRegistry` outside Compose).
- Strings only through resources; format args for sentences.
- Spacing from the scale; card padding from the constants; shapes from `AppTheme.shapes`.
- Touch targets >= 48dp.
- Semantics for interactive elements (role, label, state).
- Content clears floating chrome and system insets.
- Every component supports light/dark, all effects, 1.3x text and long labels.
- Typed navigation; exact route matching.
- New persistence keys are versioned, sanitized and backup-compatible.

**Never**

- Raw hex in screens/shell/widget.
- Hardcoded English (or any locale's text) in composables.
- `route.contains("...")` for navigation state.
- Ad-hoc `RoundedCornerShape`, `dp` paddings, or font sizes outside the scale.
- Ellipsis as the first answer to a long label.
- Blur as a substitute for contrast.
- Keeping a legacy screen "just in case" after porting.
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
  MainActivity.kt                  theme wiring, lock gate, deep links
  ui/AppViewModel.kt               settings/items state, draft accessors
  ui/design/theme/                 tokens, palettes, registry, typography, shapes,
                                   dimens, motion, color math
  ui/design/components/            buttons, inputs, surfaces, labels, date picker
  ui/design/charts/                Charts.kt (forecast/donut/bars/gauge/sparkline rows)
  ui/design/effects/               Glass.kt (glass surfaces, aurora, sheets, top bars)
  ui/design/icons/                 AppIcons.kt
  ui/shell/                        RenewalShell.kt (dock, tab bar, rail, two-pane, snackbar)
  ui/screens/                      Home, Calendar, Insights, AddEdit, Detail, Settings,
                                   Drafts, Onboarding, Auth, Paywall, Lock, BulkActions
  data/                            Room, DataStore, backup (Backup, BackupCrypto,
                                   LocalBackupStore, ScheduledBackup), FormDraft,
                                   PaymentRecord, CustomTemplate
  domain/                          money, dates, recurrence, OCR parser, validation,
                                   ReminderPlan, ExcelExport
app/src/main/res/values*/          strings in en / es / hi / pt-BR
docs/screenshots/                  evidence captured from devices
```

---

## 13. Glossary

- **Token** - a semantic color/type/shape role, not a literal value.
- **Palette** - the raw color set for one theme and mode.
- **Accent** - an optional highlight layered on top of a palette.
- **Surface effect** - how a card/panel is drawn (glass, solid, soft, tinted, neumorphic,
  outline).
- **Family** - a group of themes sharing a personality (e.g. `SYSTEM_GLASS`).
- **Hero surface** - the high-emphasis gradient card used for headline numbers.
- **Dock clearance** - the vertical space content must leave for the floating dock, plus the
  system navigation inset.
- **Reveal** - the chart's initial animation progress.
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

A persisted theme key maps to a **visual family**. The family is what makes themes feel like
different products instead of recolors: it changes corner roundness, tracking and structural
chrome variants. Since the typography unification, type is universal; since the surface-effect
axis, surface treatment is independent too.

| Family (reference app) | Corner scale | Tracking | Themes mapped |
|---|---|---|---|
| Aurora Glass | 1.00 | airy | Aurora Mint (`sage`), Alpine Glass (`forest`) |
| Electric Cobalt | 1.12 | airy | Cobalt Current (`ocean`), Violet Nebula (`midnight`) |
| Porcelain Editorial | 0.72 | tight | Ember Clay (`clay`), Solar Sand (`sand`) |
| Editorial Glass | 0.94 | tight | Rose Quartz (`rose`) |
| Editorial Mono | 0.42 | airy | Mono Ink (`mono`) |
| Native System | 0.66 | tight | Cupertino (`cupertino`) |

The "display type" column of the original brief is historical: every family now resolves to
the same Plus Jakarta Sans scale. Families still change *shape and chrome*, not fonts.

### 16.2 The types

```kotlin
enum class AppThemeFamily(val cornerScale: Float)
enum class AppThemeId(val key: String, val family: AppThemeFamily,
                      @StringRes val nameRes: Int, @StringRes val blurbRes: Int)
enum class AccentId(val key: String, @StringRes val labelRes: Int)
enum class SurfaceEffectId(val key: String, @StringRes val nameRes: Int,
                           @StringRes val blurbRes: Int)
```

Three rules:

- `key` is the persisted contract. It never changes; display names live in resources.
- Enums carry resource IDs, not text, so the design system stays locale-free.
- `fromKey` / `sanitize` fall back to a default instead of throwing on unknown values from
  backups or old installs.

### 16.3 Curated seeds and derivation

Each theme/mode is hand-authored as a `ThemeSpec` (27 fields + `auroraIntensity`). Light and
dark are **independently art-directed**, not inverted copies: the dark palettes are not
`1.0 - light`.

Spec fields: `background, surface, surfaceHigh, inset, ink, muted, outline, primary,
onPrimary, primaryContainer, onPrimaryContainer, secondary, tertiary, heroStart, heroEnd,
onHero, onHeroMuted, auroraA..D, catTrial, catWarranty, catInsurance, catOther, chart,
glassTint, glassAlpha, glassBorder, glassHighlight, auroraIntensity`.

The derivation pipeline expands a spec into the full token set:

```
readableOn(argb)      = luminance(argb) > 0.42 ? #0B0F14 : #FFFFFF
outlineSoft           = blend(outline, background, 0.55)
secondaryContainer    = blend(surface, secondary, dark ? 0.24 : 0.14)
tertiaryContainer     = blend(dark ? surfaceHigh : background, tertiary, dark ? 0.26 : 0.16)
onSecondaryContainer  = dark ? ink : blend(ink, surface, 0.15)
onTertiaryContainer   = dark ? ink : blend(ink, tertiary, 0.12)
success               = dark ? #6FD9A6 : #157A52
warning               = dark ? #F2C15C : #9A6400
error                 = dark ? #F2B8B5 : #B3261E
successContainer      = blend(background, success, dark ? 0.26 : 0.15)
warningContainer      = blend(background, warning, dark ? 0.26 : 0.16)
errorContainer        = blend(background, error,   dark ? 0.28 : 0.14)
onErrorContainer      = dark ? blend(error, #FFFFFF, 0.72) : blend(error, #000000, 0.25)
glassBlurDp           = dark ? 26 : 22
scrim                 = dark ? 0xB3050710 : 0x8A140F17
shadowTint            = blend(dark ? #000000 : primary, #000000, 0.5)
catSubscription       = primary
chart                 = rampColors(primary, secondary, tertiary, curated chart)
```

Why derive instead of hand-writing every token? Because a palette has ~40 tokens and only ~28
are worth curating; the rest must stay *consistent* with the curated ones. Deriving them from
`blend` keeps the relationships intact when a seed changes.

### 16.4 Color representation and conversion

- Palette values are packed ARGB `Long` (`0xFF0E8F6E`). This keeps palettes plain data:
  testable on the JVM, usable from Glance and from the notification worker without Compose.
- `toColor()` converts at the Compose boundary. Screens never see the Long.
- `ColorMath` provides `blendArgb`, `argbLuminance`, `contrastRatio`, `ensureContrast`,
  `ensureContrastAll`, `readableOn` and `rampColors`. It is pure Kotlin and unit-tested.

### 16.5 Registry and composable

```kotlin
object ThemeRegistry {  // pure: no Compose - used by widget and worker
    fun tokens(themeKey: String?, accentKey: String?, dark: Boolean): ThemeTokens
    fun primaryArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int
    fun swatchArgb(theme: AppThemeId, accent: AccentId = AccentId.DEFAULT): Long
}

@Composable
fun RenewalsTheme(themeKey: String = "sage", accentKey: String = "default",
                  effectKey: String = "glass", darkTheme: Boolean = isSystemInDarkTheme(),
                  reducedMotion: Boolean = false, content: @Composable () -> Unit)

object AppTheme {  // tokens, shapes, type, theme, accent, effect, reducedMotion, dark
}
```

`MainActivity` collects `theme_mode`, `app_theme_key`, `accent_key`, `ui_effect` from DataStore,
resolves system/light/dark and wraps the shell. System bar icon colors follow `AppTheme.dark`.

### 16.6 The native-system family

`SYSTEM_GLASS` is not just a palette: components switch to native renderings.

- Phone shell: full-width translucent tab bar (hairline separator, 5 flat items, 10-11pt
  labels, blue selected tint, safe-area spacer) instead of the floating pill dock.
- Top bar: 44dp centered navigation bar, blue back chevron, hairline separator.
- Alert: 270dp wide, 14dp radius, centered title/message, hairline-separated stacked buttons,
  blue actions, red destructive labels.
- Switch: 51x31 pill, 27dp white thumb, system green track.
- List rows: grouped cells (compact 29dp glyph, title + secondary line, trailing status and
  chevron).
- Content surfaces: flat grouped cards with 0.5-1dp hairline borders; blur only on the bar
  layer.
- Type: platform sans at SF text-style sizes/tracking.

The lesson: a "native" theme is a *component variant*, not a palette. If the family changes
interaction patterns, the branch belongs in the design system.

---

## 17. Deep dive: the accent engine

One extra persisted key (`accent_key`) recolors the app, widget and reminders without touching
the theme's surfaces.

- `AccentId.DEFAULT` returns the theme untouched.
- Any other accent overrides exactly: `primary`, `onPrimary`, `primaryContainer`,
  `onPrimaryContainer`, `secondary`, `onSecondary`, `secondaryContainer`,
  `onSecondaryContainer`, `tertiary`, `onTertiary`, `tertiaryContainer`, `onTertiaryContainer`,
  `heroStart`, `heroEnd`, `onHero`, `onHeroMuted`, `glowPrimary`, `glowSecondary`, `auroraA`,
  `auroraB`, `catSubscription`, `chart`.
- Kept from the theme: `background`, `surface`, `surfaceHigh`, `inset`, `onBackground`,
  `onSurface`, `muted`, `outline`, `outlineSoft`, the success/warning/error families, glass
  fields, and category colors other than subscription.
- Containers are **recomputed** from the accent, never reused from another theme:
  `secondaryContainer = blend(surface, secondary, dark?0.24:0.14)`,
  `tertiaryContainer = blend(dark?surfaceHigh:background, tertiary, dark?0.26:0.16)`,
  `onSecondaryContainer = dark?onBackground:blend(onBackground, surface, 0.15)`, same for
  tertiary.
- `auroraA/B` are blended 55% toward the accent primary/glow so the backdrop follows the
  accent.
- Persistence: `accent_key` in DataStore, exported in Backup v6+, read by the widget and the
  notification worker through `ThemeRegistry`.
- UI: the accent picker shows 11 swatches rendered with the *currently selected theme* +
  accent (`swatchArgb`), a check on the active one, and applies instantly.

Then contrast safening runs after the accent is applied (`ensureContrast` on ink, muted,
hero-muted, outline), so an accent can be bold without becoming unreadable.

The invariant test: with a non-default accent, light mode, `tokens.background == base.background`
and `tokens.surface == base.surface`. Everything else may tint.

---

## 18. Deep dive: surface effects, glass and aurora

### 18.1 The effect axis

| Effect key | Rendering (via `Modifier.glassSurface`) |
|---|---|
| `glass` (default) | Haze blur over the live aurora + low-alpha gradient tint, sheen, luminous rim |
| `solid` | Opaque surface gradient + hairline border |
| `soft` | Elevated card with soft shadow + top light edge |
| `tinted` | Theme-washed gradient + primary-colored rim |
| `neumorphic` | Dual light/shade shadows (embossed) + embossed rim |
| `outline` | Flat fill + 1.5dp ink border + offset shadow |

- Persisted as `ui_effect`; `SurfaceEffectDefaults` owns the default and `KEYS`.
- Every card, dock, top bar, rail, sheet, snackbar and nested panel calls
  `glassSurface(hazeState = null, ...)`, so all of them follow the active effect.
- `AuroraBackdrop` scales blob vividness per effect: Glass strongest (`effectBoost` +
  `glassLift`), Solid/Outline calmest.
- Backup v8 carries a sanitized `surfaceEffectKey`; older backups default to `glass`.

### 18.2 Glass

- `Modifier.glassSurface(hazeState, shape, tintAlpha, blurRadius, elevation)` is the single
  effect-aware surface primitive.
- `GlassCard(hazeState, modifier, shape, contentPadding = CardContentPadding, elevation,
  tintAlpha, onClick, onClickLabel) { ColumnScope }` for banners, dialogs, forms, preview
  cards and rows.
- `GlassDock`, `GlassTopBar`, `GlassSheet`, `GlassSnackbar`, `GlassRail`, `IosTopBar` and
  `IosTabBar` all delegate to the same primitive.
- The root `AuroraBackdrop` applies `Modifier.hazeSource(hazeState)` so Glass blurs the live
  aurora and content - never a flat color.
- `tintAlpha` starts from `tokens.glassAlpha` (0.46-0.64) and adds ~0.12-0.26 for bars and
  snackbars; blur radius uses `tokens.glassBlurDp` (22-26dp) plus ~6dp on chrome.
- Glass overlay alpha after calibration:
  `(tintAlpha * 0.80 dark / 0.68 light).coerceIn(0.34, 0.64)`; fallback 0.90/0.88; light top
  sheen 0.20.

### 18.3 Aurora

- Root background is `tokens.background`; six aurora blobs (four palette stops + two accent
  orbs) drift on a seamless loop.
- API 33+: an AGSL `RuntimeShader` with uniforms `uSize, uTime, uBase, uA..uF, uIntensity`.
  Every shader call lives in a `@RequiresApi(33)` helper; the brush is created inside a
  `Build.VERSION.SDK_INT >= 33` check so lint and old devices are safe.
- Below API 33 (or if the shader fails): layered radial gradients with the same colors -
  visually close, zero risk.
- `intensity = auroraIntensity * callerIntensity * effectBoost`; Glass boosts, Soft/Solid/
  Outline/Neumorphic settle down; Mono sits at 0.18-0.22, Cobalt at 0.58-0.70.
- Reduced motion freezes `uTime`.
- Calibration after the "too vivid" finding: stops mixed 30-36% into the canvas, intensity cap
  0.46, blob radii 0.70-0.82, 44s loop at half amplitude, accent glows at 0.52x opacity, Glass
  `effectBoost` 1.12 / `glassLift` 0.05 / overall cap 0.62, fallback blob alpha 0.74/0.62,
  hero glow alpha 0.24/0.18.

### 18.4 Hero surface and noise

- Hero: diagonal `heroStart -> heroEnd` gradient, two large soft glow circles, a sheen border
  (white 0.42 -> 0.06 -> 0.16) and the `hero` shape. It always hosts the big number.
- Noise overlay: very low-alpha procedural noise that kills gradient banding.

---

## 19. Deep dive: typography

- Universal family: Plus Jakarta Sans (OFL), bundled as `plusjakartavariable.ttf` and
  `plusjakarta_italic_variable.ttf`. `appTypographyFor(family)` ignores the family and returns
  the same scale.
- Role set: `displayXl, displayLarge, displayMedium, displaySmall, displayItalic,
  headlineLarge, headlineMedium, headlineSmall, titleLarge, titleMedium, titleSmall,
  bodyLarge, bodyMedium, bodySmall, labelLarge, labelMedium, labelSmall, overline, money,
  moneyLarge, moneyHero, caption`.
- `money*` uses tabular figures (`tnum`) so animated amounts do not jitter.
- Line heights ~1.35-1.5x. Weight hierarchy: display/headline bold-to-extrabold, titles
  semibold, body medium, labels bold, overline bold with wide tracking.
- Rules: sizes in `sp`; never fix a text container's height (min-height only); `maxLines` +
  ellipsis only where truncation is acceptable; test at 200%.
- **Semantic role policy (v2.4)** - one role per element class, app-wide:
  - `displaySmall`: screen titles. `displayMedium/Large`: marketing or hero moments only.
  - `headlineSmall`: `SectionTitle`, empty-state titles, dialog titles.
  - `titleSmall`: every card title, in-card section header, list row title, form group
    header, summary total. `titleMedium` is reserved for dialog/list option rows.
  - `bodyLarge`: text-field values and iOS-family list row titles.
  - `bodyMedium`: body copy, info-row label + value, inline sentences.
  - `bodySmall`: every secondary/meta/helper/hint line (the only small role in general UI -
    `caption` is no longer used outside chrome).
  - `labelLarge`: regular button labels. `labelMedium`: chip/pill text, compact button labels,
    inline actions. `labelSmall`: status pills, badges, chart axis labels, count pills.
  - `overline`: eyebrows only (hero kickers, `SectionTitle.overline`), never form groups.
  - `money` for every standalone row amount; `moneyLarge` for a card hero amount; `moneyHero`
    for the largest figure on a screen. Never a label/title role for a standalone amount.
  - Placement rhythm: screen title -> subtitle 4dp; row title -> meta 4dp; icon -> text
    12dp; trailing content 8-12dp; every row's title/meta column is start-aligned and the
    trailing slot end-aligned and vertically centred.
- Autosize policy applied in this app (only where a bounded box must never clip):
  - Dock/tab labels: `TextAutoSize.StepBased(5.5.sp..11.sp, 0.5sp)` with a dp-capped line box.
  - `AppButton` labels: 12sp..labelLarge (regular) / 12sp..labelMedium (compact), single line.
  - Top-bar titles (`GlassTopBar`, `IosTopBar`): 13sp..titleLarge.
  - iOS tab items: 7sp..12sp.
  - Donut center totals and the Home glance row: bounded, 7.5sp..12sp.
  - Everywhere else text wraps instead of shrinking.
- Weight calibration after device review: body Normal -> Medium, titles Medium -> SemiBold,
  labels SemiBold -> Bold, caption Medium -> SemiBold. The UI read too light at 1.1x on a real
  phone.

---

## 20. Deep dive: spacing, shapes and layout

```kotlin
object Spacing { xxs=4; xs=8; sm=12; md=16; lg=20; xl=24; xxl=32; xxxl=40 }  // dp
val CardContentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
val DenseCardPadding   = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
object Layout { touchTarget=48; primaryControl=56; dockHeight=68;
                dockClearance=118; topBarHeight=56; hairline=1 }
```

- Gap language: icon/tile -> text 12dp; row title -> meta 4dp; screen title -> subtitle 4dp;
  section heading 8dp top / 4dp bottom; list sections `spacedBy(12-16dp)`; dock/tab/rail
  items 4dp; snackbar content 8dp.
- Every card uses `CardContentPadding` (or `DenseCardPadding` for compact/nested panels), so
  content never sits against a rounded corner or border.
- Base radii `8 / 14 / 18 / 24 / 30 / 36` multiplied by the family `cornerScale` (min 4dp):
  Mono ~0.42 (nearly square), Porcelain 0.72, Cobalt 1.12 (extra round).
- Named shapes: `xsShape, smShape, mdShape, lgShape, xlShape, xxlShape, pill, card, hero,
  control, field, sheet`.
- `ScreenMetrics` per width class: COMPACT `(horizontal 20, top 16, bottom dockClearance)`,
  MEDIUM `(28, 24, 104)`, EXPANDED `(32, 28, 112)`.
- Breakpoints: `<600dp` dock, `600-840dp` rail, `>=840dp` rail + two-pane.
- Insets: edge-to-edge; screens pad status/navigation bars; the dock adds
  `navigationBarsPadding()`; list content uses `dockClearanceWithInsets()` (dock clearance +
  live nav inset) so nothing hides under floating chrome; the IME hides the dock.

---

## 21. Deep dive: motion and feedback

- Tokens: `spatialEnter/Exit` (fade + slight slide/scale), `modalEnter/Exit`, spring specs
  (`dampingRatio 0.65-0.8`, medium stiffness), 180-320ms navigation, 220ms selection, 850ms
  chart reveal.
- Interactions: `pressScale` (0.96 spring), `AnimatedAmount` (count-up), `SuccessBurst`
  (particles/rings after mark-paid), `ShimmerBox` (skeletons), chart reveal.
- Navigation: enter = fade 260 + slide from 1/12 width; exit = fade 180 + slide -1/18;
  popEnter/popExit mirrored. Reduced motion: pure fade 120/100.
- Rules: animate entrance once (not every scroll); never block input on an animation; every
  animation checks `reducedMotion`; haptics on meaningful selection.

---

## 22. Deep dive: component contracts

A component is a design decision with an API. These are the contracts actually shipped.

### Buttons

```kotlin
AppButton(label, onClick, modifier, style, icon, enabled, loading, compact)
AppIconButton(icon, contentDescription, onClick, modifier, style, enabled)
MiniActionButton(label, onClick, icon, style)
IconTile(icon, container, content, size)
```

- Styles `PRIMARY, TONAL, OUTLINE, TEXT, DANGER`; pill shape; 52dp tall (40dp compact);
  primary uses the accent gradient + glow; loading swaps the label for a spinner.
- Icon-button styles `SOFT, GHOST, PRIMARY, DANGER, TONAL`; 44dp circular target.
- Labels auto-size (9sp..labelLarge) before ever ellipsizing.

### Inputs

- `AppTextField(value, onValueChange, label, placeholder, leadingIcon, trailingIcon, isError,
  supportingText, singleLine, minLines, enabled, keyboardOptions, visualTransformation, prefix)`.
- `AppSearchField`, `AppSegmentedControl(options, selectedIndex, onSelect)`, `AppSwitch`,
  `AppSlider`, `SwitchRow(title, subtitle, checked, onCheckedChange, icon, enabled)`.
- `InfoBanner(text, icon, container, content, actionLabel, onAction)` - used for permission,
  free limit, OCR feedback and restored drafts. Every banner instance has an exit path.
- `AppDropdown` and `AppToggleTile` (`SelectTile`) - token-styled dropdown and 2x2-grid toggle
  used by Home filters; menu items show a checkmark for the current value.
- `LeadDaysPicker(value, onValueChange)` - preset chips (0,1,2,3,5,7,14,30 + any legacy custom)
  instead of a slider, paired with a live "9:00 AM" preview.

### Labels, pills and formatters

- `categoryLabel`, `recurrenceLabel`, `relativeLabel(days)`, `daysLabel`, `itemsLabel`,
  `chargesLabel`, `compactCurrencyTotals(map, maxShown)`.
- `rememberDateFormatter(pattern)` / `DateFmt` / `formatDate(epochDay)` - locale-observable
  (recompose on configuration change; never `Locale.getDefault()` inside composition).
- `categoryColorPair`, `StatusPill`, `CategoryBadge`, `AppChip`, `AccentPill`,
  `UrgencyPill(item)` (due-soon = error, soon = tertiary, paused/cancelled = muted).

### Surfaces and structure

- `SectionTitle(title, overline, actionLabel, onAction)`, `AppListRow(title, subtitle, icon,
  iconContainer, iconContent, trailingText, showChevron, enabled, onClick)`.
- `BrandMark(size)`, `EmptyState(title, body, icon, actionLabel, onAction, secondaryLabel,
  onSecondary)`, `SkeletonCard`, `SkeletonList(count)`.
- `AppDialog(title, body, confirmLabel, onConfirm, onDismiss, dismissLabel, destructive, icon,
  extraContent)`, `Overline`.
- `GlassCard`, `HeroSurface`, `GlassTopBar`, `GlassSheet`, `GlassSnackbar`.

### Charts

```kotlin
ForecastBucket / buildForecastBuckets(items, currency, days, today)
ForecastSeries(label, color, values)
ForecastChart(buckets, height, contentDescription, lineColor, fillColor, labelColor,
              valueFormatter, series)
DonutSlice / CategoryDonutChart(slices, strokeWidth, trackColor, contentDescription, center)
BarDatum / MonthlyBarsChart(bars, height, contentDescription, accent, accentEnd,
                             valueFormatter, onBarSelected)
BudgetGauge(progress, strokeWidth, progressColor, progressColorEnd, trackColor,
            contentDescription, content)
PriceSparkline(points, lineColor, contentDescription)
CategorySpendRow(label, amountText, fraction, color, supporting)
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

### Icons

A hand-built stroke set on a consistent grid (Home, PieChart, Calendar, Settings, Plus, Close,
Check, CheckCircle, Back, Chevron*, Search, Filter, Sort, Bell, BellOff, Lock, Key,
Fingerprint, Shield, Crown, Wallet, Receipt, Scan, Share, Download, Upload, FileText,
FileSpreadsheet, Trash, Edit, Copy, Refresh, Repeat, Alarm, Clock, Hourglass, Sparkles, Sun,
Moon, Monitor, Palette, User, LogOut, Info, AlertTriangle, TrendingUp/Down, ArrowUpRight/
DownRight, Gift, Tag, Target, Zap, Globe, More, MoreVertical, Pause, Play, Circle, Droplet,
Forward, Undo, Umbrella, Coins, Eye, Logo) plus `categoryIcon(category)`. Mixing icon sets is
visible; one stroke language is the rule.

### Date picker

`AppDatePickerDialog(initialEpochDay, onDismiss, onConfirm)`:

- Token surface + outline, `xl` shape, 92% width capped at 400dp.
- Month header with chevrons (back/forward content descriptions localized).
- Weekday row from `WeekFields.of(locale).firstDayOfWeek`, narrow names.
- Fixed 6x7 grid: square cells, round targets, selected fill, today ring (only in month),
  out-of-month days dimmed but tappable (they move the month).
- `MMMM yyyy` and `FormatStyle.MEDIUM` via the configuration locale.
- Cancel (outline) / OK (primary with check icon).

---

## 23. Deep dive: shell and navigation

```kotlin
@Serializable data object HomeRoute
@Serializable data object InsightsRoute
@Serializable data object CalendarRoute
@Serializable data object SettingsRoute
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
  `destinationSpec()` decides chrome.
- **Top-level navigation:** `popUpTo(graph.findStartDestination().id) { saveState = true };
  launchSingleTop = true; restoreState = true` - tab state survives.
- **Phone dock:** floating glass pill, 4 tabs + central add button; selected tab animates
  tint/indicator; hidden for `hidesDock` destinations and while the IME is open (compare
  `WindowInsets.ime` bottom vs navigation bar).
- **Rail** (>=600dp): floating glass rail with brand mark, tabs, add button.
- **Two-pane** (>=840dp): list-detail with **one detail source**. Selecting a row sets
  `selectedDetailId`; the pane renders `DetailScreen(inPane = true)` beside the list instead of
  pushing a duplicate route. Leaving the section clears it.
- **Breakpoints:** `<600` dock, `600-840` rail, `>=840` rail + two-pane.
- **Transitions:** fade + 12-18% horizontal slide, mirrored on pop; reduced-motion fade.
- **Message host:** `SnackbarHost` with glass snackbars; `UiMessage` localized via
  `UiMessage.localized()`; undo prompts show the localized template + Undo action.
- **Deep links:** `Intent` extra `item_id` (Long), initial intent + `onNewIntent`, consumed once
  via `onDeepLinkConsumed()`; on two-pane it selects the detail pane, otherwise navigates to
  `DetailRoute(id)`.
- **Start destination:** resolve `onboardingDone` before creating the NavHost.
- **Lock gate:** lives above the shell in `MainActivity`.

---

## 24. Deep dive: screens

Every screen draws on the root aurora (no own background), pads for system bars, and clears the
dock at the bottom of scrolling content.

**Onboarding** - 3 pages (value, categories, privacy) + optional notification permission card:
brand mark + overline, animated progress and spring dots, hero display type, a glass sample
renewal card built from a localized sample item, a story card, a category strip, a privacy
panel, Next/Skip/Get started. Completing writes `onboardingDone` (double-tap guarded, loading
state).

**Home** - header (title, subtitle, share), drafts banner, trials-ending banner, spend hero
(`AnimatedAmount`, year/next-30-days/active count, secondary currency chips, budget gauge),
next-renewal strip, search, filter grid (Status/Sort/Categories/Agenda), notification banner,
spending-by-category glance (donut with a width-bounded, auto-sized center total that stays
inside the ring + top rows; row meta is one wrapping "Recurrence · amount" line so the trailing
Mark paid action can never clip it), agenda groups or flat upcoming list with Mark paid, empty
and filtered-empty states, free-limit note. Long-pressing a card starts multi-select: a floating
`BulkSelectionBar` (glass, TopCenter overlay) shows the selected count, Select all/Clear and
Close, plus Mark paid / Pause / Cancel / Delete, each routed through the same undoable
ViewModel bulk methods as the single-item actions.

**Detail** - glass top bar + category badge; hero (recurrence overline, name, animated amount,
urgency pill, localized date); price summary with sparkline; info card (cost, next date +
relative, started, real reminder time + every lead label, status, cancelled on/reason, notes,
template); payment history card (date + amount + currency per recorded charge, or an empty
hint); active switch; Mark paid / trial ended (success burst), Snooze 1/3 days, Mark cancelled
(dialog with reason chips), Edit, Duplicate, Delete (confirm -> back). Driven by
`repo.itemById(id)` with a skeleton; `inPane` reduces padding.

**Add / Edit** - glass top bar; quick-add hero (Scan receipt, custom templates, Custom entry);
template search; category chips; recurrence chips; cost + currency picker; free switch;
date picker; reminder time picker (`TimeInput` dialog, hour/minute/AM-PM) plus one or more
lead-day chips (`MultiLeadDaysPicker`) with a live "time · leads" preview line; notes with
counter; save-as-template dialog (name, saved for reuse); pinned save bar above the IME.
Validation for name/cost/date; the free-limit check is separate and never flags the cost field.
Editing preserves `clientId`/`updatedAt`/start/cancel metadata. OCR runs on a downscaled bitmap
through the recognizer abstraction; its review banner is transient; the form persists a draft.

**Calendar** - header + paused note; glass month card (swipe left/right, prev/next, Today,
month total, progress hint, Monday-first labels, day grid with circular day faces where the
number and status dot share a centred column with a reserved dot slot so dots never touch the
digits, legend); repeats card; selected-day header with total; empty-day card; day cards (open
+ mark paid, long-press starts the same bulk selection); Insights link.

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

**Settings** - now a hub with live summaries for Account, Premium, Security, Appearance,
Defaults, Notifications and Backup. Each opens a focused sub-page with a glass top bar and
`BackHandler`. Appearance holds mode/theme/accent/effect selectors; Defaults holds currency,
reminder presets and budget; existing dialogs (PIN setup, currency picker, permission
launchers, backup SAF) are preserved. The Backup page adds a scheduled encrypted backup card
(enable switch, interval chips 1/3/7/14/30 days, last-run line, "Back up now", "Restore latest
local backup"), a custom templates list (delete per row), and an import preview dialog: new vs
already-in-list counts, payments/templates to import, Merge and a DANGER "Replace all".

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
  counts. Current: 4 locales, 613 resources each (600 strings + 13 plurals).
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
val tokens = ThemeRegistry.tokens(theme, accent, dark)
```

- **Glance widget:** background/surface/ink/muted/primary/onPrimary/outline/urgent from
  tokens; header in primary, monthly total in money style, subtitle, up to 3 upcoming rows
  sorted by date, `+N more`, per-row Mark paid broadcast and a row click that deep-links
  `item_id`. The whole widget opens the app. Update widgets after every item write and after
  theme/accent/mode changes.
- **Notifications:** one channel with a localized name; one grouped alert per scheduled slot
  with tag `renewal_reminder_<id>_<slotKey>` (snooze slot `-1` renders as `snooze`) and a
  deterministic mixed 32-bit request code per action - never `Long.toInt()` truncation; cancel
  with the same tags. An `InboxStyle` summary (`renewal_reminders_summary`) is rebuilt from the
  currently active alerts (excluding itself) and `GROUP_ALERT_CHILDREN` is set on children and
  summary so the group alerts once. Title/body localized, accent from
  `ThemeRegistry.primaryArgb`, actions Mark paid / Snooze with localized labels and deep links.
- The worker re-reads the item from the DB and validates name/currency/date and that the slot's
  lead day still belongs to the item before posting, so stale work can never notify with old
  payload data.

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
- Stable `key` in every `LazyColumn` item; no nested lazies inside scrolling columns.
- Blur only on chrome; list rows are solid surfaces. Prefer `drawBehind` over extra layout
  nodes.
- Guard platform-only APIs with version checks / `@RequiresApi` helpers.
- Variable fonts (no bitmap scaling in the hot path); OCR decodes a downscaled bitmap
  (max 2400px).
- Keep `androidx.startup` initializers minimal; avoid work in `Application.onCreate`.
- Chart interaction updates only the selected index (no full recomposition of the data).

### Accessibility rules applied

- 48dp minimum touch targets (`Layout.touchTarget`), 44dp icon buttons.
- `contentDescription` on every icon-only control; `null` for decorative icons next to text.
- Roles: `Role.Tab` for dock/rail entries with selected state, `Role.Button` for cards,
  `onClickLabel` describing the outcome; switches labelled by their row title.
- Card summaries are sentences: name, relative date, amount (`a11y_card_summary`).
- Container/content pairs from the palette are always contrast-checked; accent-derived text
  goes through the solver.
- Respect font scale (no fixed text heights), reduced motion and TalkBack order.
- Charts expose a summary description; the interactive readout is visible text as well.

---

## 29. Deep dive: testing strategy

Tests are pure JVM unit tests (no instrumentation) and they encode product invariants, not
implementation details. Categories:

- **Theme/accent registry:** keys stay in sync between settings and design enums; every
  theme x accent x mode yields opaque ARGB; accent keeps surfaces; `primaryArgb` matches
  tokens; contrast-safened text keeps its ratio.
- **Backup:** v8 round trip of settings + accent + surface effect + payments + templates,
  `reminderTimeMinutes`/`extraReminderLeadDays` on items; v7/v6/v5/v1 payloads still import;
  hostile accent/effect sanitized; invalid epoch days rejected; hostile text handled.
- **Surface effects:** `SurfaceEffectId` keys match `SurfaceEffectDefaults.KEYS` and the
  backup set; invalid key falls back to glass; persistence through DataStore.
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

- Emulator API 37, 360dp: onboarding, Home (empty + populated, light/dark), Insights,
  Calendar, Settings hub/sub-pages, Detail, Add/Edit with the date picker, all 9 themes and
  6 effects spot-checked, 1.3x/2.0x, es/hi/pt-BR smoke, backup v7, notification posting.
- Physical phone (Samsung SM-F127G, Android 13/API 33, 720x1600, density 320 = 360dp,
  font scale 1.1) on 2026-12-20: upgrade install preserved data; 9 themes x light/dark with
  Glass; 6 effects x light/dark on Cobalt Current with `ui_effect` checked per switch;
  1.3x/2.0x; large display size (density 280); es/hi/pt-BR; backup v7 round trip; reminder
  notification (channel, priority, accent, actions). The phone later went offline; post-fix
  recaptures are carried forward in the QA checklist.
- Open: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet two-pane,
  Paywall/Billing, auth/lock flows, live notification-action tap, native translation review.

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
7. **Pure registry for non-Compose surfaces** - widget/notification share the palette.
8. **Automated contrast** - binary-search solver instead of eyeballed colors.
9. **Invariants as tests** - opaque surfaces under accent, key-set sync, backup round trips.
10. **Sanitize at boundaries** - every persisted/imported value is validated and clamped.
11. **Versioned contracts** - theme keys, DataStore keys, backup versions.
12. **Component-first construction** - kit before screens; screens do not re-decide.
13. **Shell owns chrome** - typed routes + `DestinationSpec`, adaptive dock/rail/two-pane.
14. **Typed navigation** - no `route.contains`.
15. **Localization boundary** - `UiMessage` + resource mapping; ViewModel holds no copy.
16. **Delete legacy after porting** - no reachable old screens.
17. **Family as component variants** - a native theme changes interaction patterns, not just color.
18. **Reduced motion threaded through the design system** - not checked per screen.
19. **Effect-aware surfaces** - one `glassSurface` primitive branches on the effect axis.
20. **Noise overlay** - kills gradient banding.
21. **Shader behind `@RequiresApi` helpers** - version-guarded platform code.
22. **Autosize before ellipsis** - labels shrink a little rather than disappear.
23. **Insets-aware clearance** - computed, not constant.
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
35. **One typeface, one spacing scale, one shape language** - consistency by construction.
36. **Honest reporting** - verified vs. unverified is always stated.

---

## 33. Design review rubric

The ten criteria used for every screen (from the brief):

| # | Criterion | Pass condition |
|---|---|---|
| 1 | Intentional hierarchy | One obvious focal point; display for the hero, body for content, overline for labels - never three competing headline sizes |
| 2 | Real depth | Glass/elevation for chrome and hero moments only; list rows are cheap solid surfaces with hairlines |
| 3 | Themed, not coloured | Every colour from tokens; swapping theme/accent/mode changes the whole screen coherently |
| 4 | Motion with purpose | Entrance/stagger/press/selection, all respecting reduced motion |
| 5 | States | Skeleton, empty, filtered-empty; feedback for every action |
| 6 | Edge-to-edge done right | Content draws under bars, interactive content padded out, dock/IME interplay correct |
| 7 | Localised | Zero English literals; plurals via resources; locale-aware dates/currency |
| 8 | Accessible | 48dp targets, descriptions, roles, sentence-like TalkBack labels |
| 9 | Adaptive | Phone/tablet/foldable/landscape: no clipped content, no duplicate detail source |
| 10 | Performance budget | Remembered computations, stable keys, no blur on long lists, shader API-guarded |

Added checks for this codebase:

- 360dp width at 1.0x and 1.3x with every label intact.
- Contrast budget met (muted >= 4.6:1, ink >= 7:1 after accent).
- No raw hex, no hardcoded English, no reachable legacy screen, no route sniffing.
- Bottom content clears the dock + navigation bar.
- Interactive charts have a visible readout.
- Light and dark both reviewed, and the no-blur fallback.

---

## 34. Bringing the procedure to another app

The full variation matrix is in `theme.md` section 4; the short version:

- Treat this app as a **grammar, not a vocabulary**. Keep: architecture, token model, glass
  discipline, adaptive shell idea, localization boundary. Change: every palette value, family
  mix, typeface, shape personality, motion personality, hero composition, icon set, copy
  voice.
- Aim for **under 40% visual overlap**. If two screenshots read as "same app, recoloured",
  iterate.
- Reseed a palette from your brand: neutral temperature, surface ramp, ink, primary
  contrast-checked, container pairs, secondary/tertiary hue rotations, hero gradient, aurora
  stops (desaturated), category/chart ramp, universal semantics.
- Pick 3-5 families that match the product's emotional register; rename every theme.
- Derive 8-12 accents with curated light and dark values; never hue-rotate blindly.
- Choose different typography pairings or a different single family, different shapes and
  different motion.
- Fill in the brief (name, seed, personality, families, accents, type, shell, motion, hero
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
| Surface/glass calibration | Readability vs. beauty | Design the fallback and the alpha budget early |
| Stock component mismatch | Material date picker | Decide early: wrap, restyle or replace |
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
A theme is an identity (palette + family + shape). An accent is a preference layered on top.
Keeping them separate multiplies choice without multiplying palettes.

**Why is surface effect a separate axis?**
Because "glass vs. solid vs. outlined" is a material decision, not a color identity. Users may
love a palette but want less blur.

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

**Why replace the Material date picker?**
It brought its own surface, typography and color system into a designed dialog. A token-native
calendar is small, controllable and consistent across themes.

**Why delete the legacy screens?**
Because a half-migrated UI drifts: two spacing systems, two color systems, two behaviors. The
only safe end state is one system.

**Why a floating dock instead of a NavigationBar?**
The floating glass pill is part of the identity and leaves the canvas visible; the native
family switches to a platform tab bar instead. Both are supported through the shell.

**Why is Cupertino a theme and not a separate mode?**
It is a family with component variants, so it flows through the same token and shell pipeline.
A separate mode would duplicate the shell.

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
| Add/change a theme | `ui/design/theme/ThemePalettes.kt`, `AppThemeId.kt`, `SettingsRepository.APP_THEME_KEYS`, `values*/strings.xml` (`app_theme_*`) |
| Add/change an accent | `AccentId`, accent tones in `ThemePalettes.kt`, `ACCENT_KEYS`, strings |
| Add/change a surface effect | `SurfaceEffectId`, `SurfaceEffectDefaults`, `Glass.kt` `glassSurface`, strings |
| Tune glass/aurora | `ui/design/effects/Glass.kt`, `ThemeTokens` (`glassAlpha`, `auroraIntensity`) |
| Typography | `ui/design/theme/Type.kt`, `AppTypography.kt` |
| Spacing/shapes/metrics | `ui/design/theme/Dimens.kt`, `Shapes.kt` |
| Motion | `ui/design/theme/Motion.kt` |
| Contrast | `ui/design/theme/ColorMath.kt` + tests |
| A reusable control | `ui/design/components/*` |
| A chart | `ui/design/charts/Charts.kt` (+ pure helper tests) |
| Chrome/navigation | `ui/shell/RenewalShell.kt` |
| A screen | `ui/screens/*` |
| Strings | `app/src/main/res/values*/strings.xml` |
| Backup schema | `data/Backup.kt` + round-trip tests |
| Form draft | `data/FormDraft.kt`, `SettingsRepository`, `AddEditScreen` |
| OCR parsing | `domain/OcrParser.kt` + `FormDraftOcrTest` |
| Notification/widget theming | `ThemeRegistry` consumers in `notifications/`, `widget/` |
| QA checklist | `docs/UI_QA_CHECKLIST.md` |
| This handbook | `UI.md` |

---

*End of UI.md. Keep it current: when a new lesson appears, add it here in the same session.*





