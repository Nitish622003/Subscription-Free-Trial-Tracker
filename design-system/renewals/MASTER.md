# Renewals Material 3 Rework - MASTER Token Spec

Status: **Material 3 rework complete through Step 11**  
Date: 2026-12-23  
Repo branch: `practical`  
Scope of this document: authoritative visual token, theming, motion, shape, typography and
surface-treatment contract for the delivered renewal UI. Steps 0-11 consume these tokens;
future changes extend them without inventing competing values.

Relevant implementation files:

| Area | Source of truth |
|---|---|
| Colour math, seeds, resolver, effects mapping, ARGB API | `app/src/main/java/com/app/myapplication/ui/theme/Color.kt` |
| Material 3 host, locals, dynamic accent overlay, system bars | `app/src/main/java/com/app/myapplication/ui/theme/Theme.kt` |
| Plus Jakarta Sans stack and extended scale | `app/src/main/java/com/app/myapplication/ui/theme/Type.kt` |
| Radius and sheet corners | `app/src/main/java/com/app/myapplication/ui/theme/Shape.kt` |
| Spacing, layout metrics, card insets | `app/src/main/java/com/app/myapplication/ui/theme/Spacing.kt` |
| Motion, reduced motion, semantic haptics | `app/src/main/java/com/app/myapplication/ui/theme/Motion.kt` |
| Shared components and charts | `app/src/main/java/com/app/myapplication/ui/components/*.kt` |
| Adaptive shell and navigation policy | `app/src/main/java/com/app/myapplication/ui/shell/*.kt` |
| Widget and notification ARGB consumers | `widget/RenewalWidget.kt`, `notifications/ReminderWorker.kt` |

Rules for Layer 2 and Layer 3:

- New and migrated UI reads `RenewalTheme.*` / `MaterialTheme.*` / `ui.theme.Spacing` /
  `ui.theme.Layout` / `LocalRenewalHaptics`; imported colours, radii, spacing and motion
  tokens are not redefined in screens, shell components or widgets.
- No raw hex colours, no hardcoded English copy, no ad-hoc corner radii, no ad-hoc spring
  specs, and no direct `MaterialTheme.colorScheme`-bypassing effect switches.
- All user-facing text comes from the four locale directories (`values`, `values-es`,
  `values-hi`, `values-pt-rBR`).
- Persisted keys and backup formats are never changed as part of visual migration.

## Approved product decisions (locked)

1. **Two surface treatments only**: `STANDARD` and `GLASS_CHROME`. All six legacy persisted
   effect keys remain readable and writable: `glass` (and the unknown/blank fallback) resolves
   to `GLASS_CHROME`; `solid`, `soft`, `tinted`, `neumorphic`, `outline` resolve to `STANDARD`.
   Cards, rows, fields and content panels are always Standard; the migrated shell uses filled
   Material 3 chrome, and the glass-chrome preview renders from Layer 1 glass roles.
2. **True-black dark canvas** (`#000000`) with a stepped tinted `surfaceContainer` ramp up to
   `surfaceContainerHighest` / `surfaceBright`.
3. **Opt-in Material You dynamic colour** on Android 12+ (`dynamicColorEnabled = false` by
   default). When enabled it replaces only accent and outline roles; the true-black canvas,
   surface ramp, status colours, hero, aurora, glass and chart tokens stay curated.
4. **Compact shell**: a 4-tab Material 3 `NavigationBar` plus a separate Material 3 FAB. Do
   **not** fall back to `NavigationRail` on compact 360dp phones. Use short localized labels
   (or active-only labels if 1.3x font scale still overflows) rather than removing a
   destination.
5. **Keep custom visualisation surfaces**: custom charts and the custom calendar grid stay;
   dialogs, bottom sheets, date/time pickers and menus use stock Material 3 components styled
   from these tokens.
6. **Cupertino is Android Material**: the persisted `cupertino` key uses a Material blue
   palette (below), not an iOS colour system.
7. **Unchanged persisted surface**: 9 theme keys, 11 accent keys, 6 effect keys, backup
   import `v1`..`v8`, and the persisted key lists (`ThemeKey`, `AccentKey`,
   `SurfaceEffectDefaults`) remain intact.

## 1. Colour foundation

### 1.1 Persisted keys

Themes (9): `sage` (default), `ocean`, `clay`, `forest`, `sand`, `midnight`, `rose`, `mono`,
`cupertino`. Unknown/blank/null keys resolve to `sage`.

Accents (11): `default` (theme's own accent), `mint`, `cyan`, `cobalt`, `violet`, `magenta`,
`rose`, `coral`, `amber`, `lime`, `mono`. Unknown/blank/null accents resolve to `default`.

Effects (6 legacy keys): `glass`, `solid`, `soft`, `tinted`, `neumorphic`, `outline`.
Unknown/blank/null keys resolve to the legacy default `glass` (rendering as
`GLASS_CHROME`). See section 2.

### 1.2 Three-layer pipeline

```
primitive seeds (private in Color.kt)
  -> semantic tokens RenewalColors (packed opaque ARGB Long)
     -> Material 3 ColorScheme + RenewalTheme locals (Theme.kt)
     -> ui.components / ui.shell / ui.screens
     -> ARGB resolver RenewalColorResolver (widget, notifications, workers)
```

`resolveRenewalColors(themeKey, accentKey, dark)` is pure Kotlin with no Android/Compose
runtime dependency. `RenewalColorResolver.*`, the Compose host, widget, reminder worker and
JVM tests all resolve through the same function, so the widget, reminder notifications and
the app UI cannot drift.

### 1.3 Semantic token roles

`RenewalColors` carries packed opaque ARGB `Long` values for every role:

- Canvas/surfaces: `background`, `surface`, `surfaceDim`, `surfaceBright`,
  `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`,
  `surfaceContainerHigh`, `surfaceContainerHighest`, `surfaceVariant`, `inset`.
- On-surface/ink: `onBackground`, `onSurface`, `onSurfaceVariant`, `outline`,
  `outlineVariant`, `inverseSurface`, `inverseOnSurface`.
- Accent: `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`,
  `inversePrimary`, `secondary`, `onSecondary`, `secondaryContainer`,
  `onSecondaryContainer`, `tertiary`, `onTertiary`, `tertiaryContainer`,
  `onTertiaryContainer`, `surfaceTint`.
- Status: `error`, `onError`, `errorContainer`, `onErrorContainer`, `success`,
  `onSuccess`, `successContainer`, `onSuccessContainer`, `warning`, `onWarning`,
  `warningContainer`, `onWarningContainer`.
- Curated decorative: `heroStart`, `heroEnd`, `onHero`, `onHeroMuted`, `auroraA`..`auroraD`,
  `glowPrimary`, `glowSecondary`, `glassTint`, `glassBorder`, `glassHighlight`, `glassAlpha`,
  `glassBlurDp`, `auroraIntensity`, `shadowTint`, `scrim`, `catSubscription`, `catTrial`,
  `catWarranty`, `catInsurance`, `catOther`, `chart`. The decorative roles are retained in
  Layer 1 after the Step 11 renderer cleanup: `SettingsScreen` uses the glass roles for the
  treatment preview, `BrandMark` uses `glassHighlight`, `categoryColorPair` uses the category
  seeds, and hero/chart accents use `auroraA`.
- `scrim` is the only translucent role: `0xB3000000` dark / `0x8A000000` light. Every other
  semantic colour is fully opaque (`0xFF......`).

### 1.4 Surface ramps (locked formulas)

`blendArgb(base, overlay, fraction)` mixes sRGB channels with rounding and keeps alpha `0xFF`.

**Dark mode**

- `canvas = background = surface = surfaceDim = surfaceContainerLowest = #FF000000`
- `surfaceContainerLow = blend(#FF000000, seed.surface, 0.70)`
- `surfaceContainer = seed.surface`
- `surfaceContainerHigh = seed.surfaceHigh`
- `surfaceContainerHighest = blend(surfaceContainerHigh, seed.primary, 0.14)`
- `surfaceBright = blend(surfaceContainerHighest, #FFFFFFFF, 0.08)`
- `surfaceVariant = surfaceContainerHigh`
- `inset = surfaceContainerLow`
- The ramp `[surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
  surfaceContainerHigh, surfaceContainerHighest, surfaceBright]` is **strictly ascending in
  WCAG luminance** for every one of the 9 themes x 11 accents.

**Light mode**

- `surface = seed.surface`; `canvas = seed.background`
- `surfaceContainerLowest = surface`
- `surfaceContainerLow = blend(surface, seed.surfaceHigh, 0.40)`
- `surfaceContainer = blend(surface, seed.surfaceHigh, 0.72)`
- `surfaceContainerHigh = seed.surfaceHigh`
- `surfaceContainerHighest = seed.inset`
- `surfaceBright = surface`; `surfaceDim = canvas`
- `surfaceVariant = surfaceContainerHigh`
- `inset = surfaceContainerHighest`
- The five container stops are distinct for every theme/accent (stepped down from white
  surface toward the tinted inset).

### 1.5 Contrast guarantees

All guarantees are enforced over the complete matrix: **9 themes x 11 accents x 2 modes =
198 resolved token sets** (plus dark true-black/ramp assertions over 99 dark sets).

| Pair category | Internal target | Test floor |
|---|---|---:|
| `onBackground` / `onSurface` vs every opaque surface, container, container stop, `inset`, `surfaceVariant`, `surfaceBright`, `surfaceDim` | >= 7.20:1 | 7.0:1 |
| `onSurfaceVariant` (muted) vs every opaque surface listed above | >= 4.70:1 | 4.5:1 |
| Filled roles: `onPrimary/primary`, `onSecondary/secondary`, `onTertiary/tertiary`, `onError/error`, `onSuccess/success`, `onWarning/warning` | >= 4.65:1 | 4.5:1 |
| Container roles: `onPrimaryContainer/primaryContainer`, `onSecondaryContainer/secondaryContainer`, `onTertiaryContainer/tertiaryContainer`, `onErrorContainer/errorContainer`, `onSuccessContainer/successContainer`, `onWarningContainer/warningContainer` | >= 4.70:1 | 4.5:1 |
| Hero gradient text: `onHero` and `onHeroMuted` vs both `heroStart` and `heroEnd` | >= 4.65:1 | 4.5:1 |
| Inverse pair: `inverseOnSurface/inverseSurface` | >= 4.5:1 | 4.5:1 |

The resolver reaches these floors by construction, not hand-tuning per combination:

- `accessiblePair(fillSeed, preferLightInk, 4.65f)` keeps the curated hue when it already
  passes, otherwise binary-searches the smallest move toward black/white that reaches
  `4.65:1` for the light/dark-preferred ink.
- `ensureContrast` / `ensureContrastAll` move ink or muted text only as far as needed toward
  the far end of the lightness scale to reach the 7.2 / 4.7 target against every surface.
- `capLuminance(heroStop, 0.16f)` caps each hero gradient stop at luminance `<= 0.16` before
  `onHero` / `onHeroMuted` are enforced against both stops. This closes the baseline gaps:
  `onHero/heroEnd`, `onHeroMuted/heroStart`, `onPrimary/primary`, `onSecondary/secondary`,
  `onTertiary/tertiary`, `onError/error`.
- Status fills/containers derive from fixed status seeds independent of theme/accent:
  light `success 0xFF157A52`, `warning 0xFF9A6400`, `error 0xFFB3261E`; dark
  `success 0xFF6FD9A6`, `warning 0xFFF2C15C`, `error 0xFFF2B8B5`. Dark containers blend 26%
  fill into black; light containers blend 14% fill into canvas; container ink is enforced at
  `4.70:1`.

Light mode accent swaps keep the theme's `background` and `surface` identical (the accent
changes primary/secondary/tertiary/containers/chart/aurora, never the light canvas). Sage
light produces 10 distinct accent primaries; `mint` equals the sage default primary in light
and differs in dark.

### 1.6 Material You dynamic accent (opt-in)

`DynamicAccentArgb` carries only accent/outline roles:
`primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `inversePrimary`,
`secondary`, `onSecondary`, `secondaryContainer`, `onSecondaryContainer`, `tertiary`,
`onTertiary`, `tertiaryContainer`, `onTertiaryContainer`, `outline`, `outlineVariant`.

`RenewalColors.withDynamicAccent(dynamic)` replaces those roles plus
`surfaceTint = dynamic.primary` and `glowPrimary = dynamic.primary`. It **never** changes:
`background` (dark stays `#000000`), `surface`, all `surfaceContainer*` stops, `surfaceDim`,
`surfaceBright`, `surfaceVariant`, `inset`, `onBackground`, `onSurface`,
`onSurfaceVariant`, `inverseSurface`, `inverseOnSurface`, `error`/`success`/`warning` families,
`heroStart`/`heroEnd`/`onHero`/`onHeroMuted`, `aurora*`, `glowSecondary`, glass tokens,
`shadowTint`, `scrim`, category colours or chart colours.

Host rules (`ui.theme.RenewalsTheme`):

- `dynamicColorEnabled` defaults to `false`.
- Dynamic scheme lookup is compiled/guarded for API 31+ (`Build.VERSION_CODES.S`) and skipped
  in Compose previews (`LocalInspectionMode`).
- The Compose host resolves `RenewalColors` from the three inputs and applies the optional
  dynamic overlay before providing `LocalRenewalColors` / `RenewalTheme.colors`; no separate
  legacy token bridge exists.

### 1.7 ARGB resolver for widget/notifications

`RenewalColorResolver` (also callable from Java via `@JvmStatic`):

```kotlin
RenewalColorResolver.colors(themeKey, accentKey, dark): RenewalColors
RenewalColorResolver.primaryArgb(themeKey, accentKey, dark): Int
RenewalColorResolver.backgroundArgb(themeKey, accentKey, dark): Int
RenewalColorResolver.surfaceArgb(themeKey, accentKey, dark): Int
RenewalColorResolver.onSurfaceArgb(themeKey, accentKey, dark): Int
```

`RenewalColorResolver` is the only ARGB entry point for widget, notification, worker and other
non-Compose consumers.

### 1.8 No legacy token bridge

The temporary `ui.design` token bridge and all legacy renderers were removed in Step 11. The
widget and reminder worker call `RenewalColorResolver` directly; the Compose app consumes
`RenewalColors` and `RenewalTheme` directly. There is no second `ThemeTokens`/`ThemeRegistry`
palette path to keep in sync.

## 2. Surfaces and effect collapse

`SurfaceTreatment` has exactly two values: `STANDARD` (`standard`) and `GLASS_CHROME`
(`glass_chrome`). `surfaceTreatmentFor(effectKey)` maps:

| Persisted effect key | Treatment |
|---|---|
| `glass` | `GLASS_CHROME` |
| `solid` | `STANDARD` |
| `soft` | `STANDARD` |
| `tinted` | `STANDARD` |
| `neumorphic` | `STANDARD` |
| `outline` | `STANDARD` |
| unknown / blank / null | `GLASS_CHROME` (legacy default fallback) |

Rendering rules:

- **Standard**: opaque tonal fill (`colors.surface`, i.e. light `surface` / dark stepped
  `surfaceContainer`) plus 1dp hairline `outlineVariant` at 0.80 light / 0.85 dark alpha.
  Optional shadow is clamped to `<= 8dp`; no gradient, tint wash, neumorphic emboss or outline
  offset remains. Applies to cards, list rows, form fields, callout panels, navigation bars,
  sheets and preview tiles. All migrated screens and shell chrome render Material 3 filled
  surfaces; no Haze blur, aurora backdrop, shimmer or custom effect renderer remains.
- **Glass chrome**: the `GLASS_CHROME` treatment stays as a token contract (`glassTint`,
  `glassAlpha`, `glassBorder`, `glassHighlight`, `glassBlurDp`) for floating chrome/preview
  and is never applied to content cards or lists. Settings > Appearance renders its Glass
  chrome preview from these roles; the shell uses stock Material 3 filled surfaces.
- Layer 1 keeps the decorative roles (`aurora*`, `glow*`, `glass*`, `shadowTint`) because
  existing chart, brand and preview surfaces resolve them; no custom aurora/glass draw code
  remains.
- Settings > Appearance shows the collapsed Standard vs Glass chrome preview for the six
  persisted effect keys; keys and backup compatibility are unchanged.

## 3. Typography

One family: **Plus Jakarta Sans** variable font (`res/font/plusjakarta_variable.ttf` roman and
`plusjakarta_italic_variable.ttf` italic), weights Light, Normal, Medium, SemiBold, Bold,
ExtraBold (roman + italic). `PlusJakartaFamily` is exposed from `ui.theme.Type.kt`.

### 3.1 Extended scale (locked)

All sizes/line heights are `sp`; tracking is `sp`; every style uses `PlusJakartaFamily`.
Screens use semantic roles only (UI.md section 19 policy preserved): no new arbitrary `sp`
literals in migrated UI.

| Token | Size | Line | Weight | Tracking | Notes |
|---|---:|---:|---|---:|---|
| `displayXl` | 44 | 54 | ExtraBold | -1.2 | |
| `displayLarge` | 38 | 48 | Bold | -1.0 | |
| `displayMedium` | 32 | 42 | Bold | -0.8 | |
| `displaySmall` | 27 | 36 | Bold | -0.5 | |
| `displayItalic` | 27 | 36 | Bold | -0.5 | italic |
| `headlineLarge` | 23 | 32 | SemiBold | -0.35 | |
| `headlineMedium` | 20 | 29 | SemiBold | -0.25 | |
| `headlineSmall` | 18 | 27 | SemiBold | -0.15 | |
| `titleLarge` | 18 | 27 | SemiBold | -0.2 | |
| `titleMedium` | 16 | 25 | SemiBold | -0.1 | |
| `titleSmall` | 15 | 23 | SemiBold | 0.0 | |
| `bodyLarge` | 16 | 25 | Medium | 0.0 | |
| `bodyMedium` | 14 | 22 | Medium | 0.05 | |
| `bodySmall` | 13 | 21 | Medium | 0.08 | |
| `labelLarge` | 15 | 22 | Bold | 0.05 | |
| `labelMedium` | 13 | 20 | Bold | 0.1 | |
| `labelSmall` | 12 | 18 | SemiBold | 0.2 | |
| `overline` | 11 | 17 | Bold | 1.1 | |
| `money` | 16 | 23 | Bold | -0.1 | `tnum` |
| `moneyLarge` | 24 | 32 | Bold | -0.4 | `tnum` |
| `moneyHero` | 38 | 46 | ExtraBold | -1.0 | `tnum` |
| `caption` | 12 | 19 | SemiBold | 0.1 | |

`TextStyle.withTnum()` is available for one-off tabular amounts. Header amounts, prices,
progress and countdown numerals use `money*` with `fontFeatureSettings = "tnum"` so live
updates never jitter.

### 3.2 Material 3 `Typography` mapping (all 15 roles)

| M3 role | Layer 1 style |
|---|---|
| `displayLarge` | `displayXl` |
| `displayMedium` | `displayLarge` |
| `displaySmall` | `displayMedium` |
| `headlineLarge` | `headlineLarge` |
| `headlineMedium` | `headlineMedium` |
| `headlineSmall` | `headlineSmall` |
| `titleLarge` | `titleLarge` |
| `titleMedium` | `titleMedium` |
| `titleSmall` | `titleSmall` |
| `bodyLarge` | `bodyLarge` |
| `bodyMedium` | `bodyMedium` |
| `bodySmall` | `bodySmall` |
| `labelLarge` | `labelLarge` |
| `labelMedium` | `labelMedium` |
| `labelSmall` | `labelSmall` |

Every theme key shares this single scale; `RenewalTypography.toMaterialTypography()` maps it
onto all 15 Material 3 roles. Large-text behavior (1.3x font scale compact layouts, stacked
quick-add actions at >=1.2x, wrapping card meta) is preserved across the migrated screens.

## 4. Shapes

| Token | Value |
|---|---|
| `RenewalBaseRadius` / `RenewalShapes.base` | **10dp** |
| `RenewalShapes.sheetTop` | **14dp** |
| `RenewalShapes.shape`, `card`, `control`, `field`, `hero` | `RoundedCornerShape(10dp)` |
| `RenewalShapes.sheetShape` / `sheet` | `RoundedCornerShape(topStart = 14dp, topEnd = 14dp)` (bottom square) |
| `RenewalShapes.pillShape` / `pill` | 50% pill |

Material 3 `Shapes` maps all five roles (`extraSmall`, `small`, `medium`, `large`,
`extraLarge`) to the single 10dp shape. `RenewalShapes` exposes the named aliases `card`,
`control`, `field`, `hero` (all 10dp), `sheet` (14dp top-only) and `pill` (50%). Do not
reintroduce per-theme corner personalities.

## 5. Spacing and layout

### 5.1 Spacing scale (4dp rhythm)

`xxs = 4dp`, `xs = 8dp`, `sm = 12dp`, `md = 16dp`, `lg = 20dp`, `xl = 24dp`, `xxl = 32dp`,
`xxxl = 40dp`.

### 5.2 Layout metrics

| Token | Value | Purpose |
|---|---:|---|
| `Layout.edge` | **20dp** | Standard horizontal screen edge inset |
| `Layout.touchTarget` | 48dp | Minimum interactive target |
| `Layout.primaryControl` | 56dp | Primary button/control height |
| `Layout.dockHeight` | 68dp | Floating dock height |
| `Layout.dockClearance` | 118dp | Scroll-content bottom clearance above dock |
| `Layout.topBarHeight` | 56dp | Top bar height |
| `Layout.hairline` | 1dp | Outline/divider hairline |
| `CardContentPadding` | horizontal 20dp, vertical 18dp | Uniform card inset |
| `DenseCardPadding` | horizontal 16dp, vertical 14dp | Compact nested panels/preview tiles |

All UI code imports `ui.theme.Spacing`, `Layout`, `CardContentPadding` and
`DenseCardPadding` directly. The 20dp edge applies to shell/screen content while nested
surfaces use the 4dp rhythm; window insets are consumed by the shell (`WindowInsets`,
`navigationBarsPadding`, `imePadding`) because there is no separate `screenMetrics` helper.

## 6. Motion and semantic haptics

### 6.1 Motion tokens (`ui.theme.Motion`)

| Token | Spec |
|---|---|
| `spatialSpring` (`IntOffset`) | no-bouncy damping, `StiffnessMediumLow`, `IntOffset.VisibilityThreshold` |
| `bouncySpring` (`Float`) | damping 0.72, `StiffnessMediumLow` |
| `effectsSpring` (`Float`) | no-bouncy damping, `StiffnessMedium` |
| `pressSpring` (`Float`) | damping 0.65, `StiffnessMedium` |
| `selectionSpring` (`Float`) | damping 0.80, `StiffnessMediumLow` |
| `toggleSpring` (`Float`) | damping 0.70, `StiffnessMedium` |
| `sheetSpring` (`Float`) | damping 0.80, `StiffnessMediumLow` |
| `enterEasing` | cubic-bezier(0.2, 0, 0, 1) |
| `exitEasing` | cubic-bezier(0.4, 0, 1, 1) |
| `quickMs` / `standardMs` / `emphasizedMs` | 140 / 240 / 420 ms |
| `quick()` / `standard()` / `emphasized()` | tween helpers using those durations and `enterEasing` |

Route transitions: `spatialEnter(direction, reduced)` / `spatialExit(direction, reduced)` use
the spatial spring/easing tokens for forward/back navigation; `modalEnter(reduced)` /
`modalExit(reduced)` handle sheets/dialogs. When `reduced = true` (or `LocalReducedMotion`
is true for component-level animations), motion collapses to quick fades (140ms) and
infinite/chart reveal animation settles at its end state. `LocalReducedMotion` is the single
CompositionLocal from `ui.theme.Motion`.

Do not add new spring constants or durations in shell/screens; use these tokens. All press
scales, selection indicators, progress sweeps and sheet drags must honour reduced motion.

### 6.2 Semantic haptics (`ui.theme.Motion`)

Call sites request intent via `HapticSemantic`, never raw platform constants:

| `HapticSemantic` | Compose `HapticFeedbackType` |
|---|---|
| `Selection` | `SegmentTick` |
| `ScrubTick` | `SegmentFrequentTick` |
| `ToggleOn` | `ToggleOn` |
| `ToggleOff` | `ToggleOff` |
| `Confirm` | `Confirm` |
| `Destructive` | `Reject` |
| `LongPress` | `LongPress` |
| `Threshold` | `GestureThresholdActivate` |
| `ContextClick` | `ContextClick` |
| `GestureEnd` | `GestureEnd` |

`RenewalHaptics.perform(semantic)` and `toggle(checked)` are the only API; use
`RenewalTheme.haptics` (or `LocalRenewalHaptics.current`) inside `RenewalsTheme`. Respect the
enabled flag (e.g., system haptics setting / reduced feedback) so disabled haptics never fire.
## 7. Theme host, edge-to-edge and system bars

- `ui.theme.RenewalsTheme(themeKey, accentKey, effectKey, darkTheme, reducedMotion,
  dynamicColorEnabled, content)` is the root Material 3 host. It resolves `RenewalColors`,
  applies optional dynamic accent overlay, provides `LocalRenewalColors`,
  `LocalRenewalTypography`, `LocalRenewalShapes`, `LocalSurfaceTreatment`,
  `LocalReducedMotion`, `LocalRenewalHaptics`, and passes `ColorScheme`, `Shapes` and
  `Typography` to `MaterialTheme`.
- `MainActivity` calls `enableRenewalEdgeToEdge()` from `ui.theme.Theme.kt` before
  `setContent`. This centralizes `enableEdgeToEdge` (`SystemBarStyle.auto` with transparent
  status bar and pre-29 navigation scrims `LIGHT_NAV_BAR_SCRIM = 0xE6FFFFFF`,
  `DARK_NAV_BAR_SCRIM = 0x801B1B1B`).
- The host applies system-bar appearance in a `SideEffect` through
  `configureRenewalSystemBars(view, colors.isDark)`: transparent bars, `decorFitsSystemWindows
  = false`, `isNavigationBarContrastEnforced = false` on API 29+, and light/dark bar icon
  flags matching the **resolved theme**, not the system dark-mode setting. Components consume
  `WindowInsets` rather than drawing under opaque bars.
- XML startup window background uses `@color/window_paper` (`#F3F7F3` light;
  `values-night/colors.xml` `#000000` dark) and matching light/dark `themes.xml` so cold
  start matches the true-black dark canvas. The widget/notification runtime palette comes
  from `RenewalColorResolver`; `widget_initial.xml` keeps `@color/paper`, `@color/ink` and
  `@color/sage_primary` only for its XML preview resources, with zero raw colors in widget
  Kotlin code.

## 8. Component treatment contract

Locked inputs applied across the migrated layers:

- **Navigation**: adaptive `NavigationBar` (compact, width < 600dp) / `NavigationRail`
  (>= 600dp) + separate M3 FAB; compact phone (360dp) never uses `NavigationRail`. Keep all
  4 destinations; at >= 1.3x font scale only the active label is shown (`alwaysShowNavigationLabels`)
  so labels never clip; expanded (>= 840dp) renders the list/detail two-pane.
- **Cards/rows/fields**: Standard opaque tonal surface (dark `surfaceContainer` / light
  `surface`) with 10dp radius, hairline outline, `CardContentPadding` 20x18 (or
  `DenseCardPadding` 16x14 for nested panels). No glass on content cards.
- **Chrome/sheets**: compact bottom bar, rail, top bar, snackbar and stock
  `ModalBottomSheet` use Material 3 surfaces; sheets use 14dp top-only corners. The
  `GLASS_CHROME` preview in Settings is the only glass-role surface.
- **Dialogs/menus/pickers**: stock Material 3 components styled automatically from
  `MaterialTheme.colorScheme`, 10dp shapes, Plus Jakarta typography. Keep custom charts and
  the custom calendar grid; the date picker dialog is the stock Material 3 picker.
- **Charts/calendar**: consume `chart`, `categoryColorPair`, semantic status/hero tokens and
  Layer 1 decorative accents; do not introduce new palette colours. Focus rings, selection
  and progress use `primary`/`onPrimary` and `surfaceContainer*` roles. Chart reveal state is
  read in Layout/Draw phase only; `CategorySpendRow` animates via `Animatable` +
  `snapshotFlow` + `collectLatest` without composition reads.
- **Localization**: no hardcoded English in screens/shell/widget; preserve all four locale
  directories and plural parity. Spanish (longest copy) is the primary overflow/compact check
  at 360dp / 1.3x.
- **No `route.contains`**: navigation matching stays exact/typed route based.
- **Financial amounts**: use `tnum` money styles; preserve OCR/receipt parsing, backup import
  preview (v1-v8), notifications and widget behavior.

## 9. Verification and guardrails

Pure-JVM verification (35 suites, 178 tests; no emulator needed):

- `LayerOneThemeTest` (7 tests): every 9 x 11 x 2 palette resolves opaque semantic tokens and
  category/chart helpers; dark true-black canvas + strictly ascending container ramp; expanded
  role-pair contrast across all 198 combinations (including all six baseline gaps); resolver
  fallback + ARGB resolver for widget/notification; full Material 3 `ColorScheme` mapping;
  dynamic accent overlay preservation (canvas/surfaces/status/hero/charts) and accent
  replacement; effect-key collapse mapping.
- `LayerOneTokensTest` (4 tests): all 15 M3 typography roles mapped to Plus Jakarta Sans +
  `tnum` money; unified 10dp shapes / 14dp top-only sheets; 4dp spacing scale, 20dp edges,
  card insets; centralized motion tokens, shared reduced-motion local and semantic haptics
  mapping/behavior.
- `LayerTwoShellTest` through `LayerTenBillingPaywallTest`: adaptive shell/navigation policy,
  component/token guardrails, screen content, calendar, settings, onboarding/auth/lock and
  billing/paywall contracts.
- Step 0 guardrails remain green: `BackupFixturesTest`, `ThemeGuardrailTest`,
  `ThemeContrastTest`, `LocalizationParityTest`, plus the retained domain/UI suites.

Exit gate commands (from repo root, JDK 17/JBR as documented in
`docs/baseline/step0/README.md`):

```powershell
$env:JAVA_HOME='C:\Program Files\JetBrains\PyCharm Community Edition 2023.3.4\jbr'
.\gradlew.bat :app:testDebugUnitTest --max-workers=1 --console=plain --no-configuration-cache `
  "-Dorg.gradle.jvmargs=-Xmx1536m -Dfile.encoding=UTF-8" `
  "-Dkotlin.daemon.jvmargs=-Xmx1024m" `
  "-Porg.gradle.java.installations.auto-detect=false" `
  "-Porg.gradle.java.installations.auto-download=false" `
  "-Porg.gradle.java.installations.paths=C:/Users/nitis/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2"
```

Then `:app:assembleRelease` (R8 full optimization) must succeed with no release-size or
feature/OCR regression relative to the Step 0 baseline (`app-release.apk` 4,548,569 bytes
before Step 1). Step 11 final gate: `:app:testDebugUnitTest` green (35 suites, 178 tests, 0
failures) and `:app:assembleRelease` green - final `app-release.apk` **4,623,598 bytes**
(+75,029 / +1.65% vs baseline), SHA-256
`3ACF9C345DCB26EFFDFE6252DA4515D3D5B1C8A0F74B10DB8B12A73EED3B85FB`.

## 10. Non-regression checklist (all layers)

- Persisted themes: `sage`, `ocean`, `clay`, `forest`, `sand`, `midnight`, `rose`, `mono`,
  `cupertino` (9); unknown -> `sage`.
- Persisted accents: `default`, `mint`, `cyan`, `cobalt`, `violet`, `magenta`, `rose`, `coral`,
  `amber`, `lime`, `mono` (11); unknown -> `default`.
- Persisted effects: `glass`, `solid`, `soft`, `tinted`, `neumorphic`, `outline` (6);
  unknown -> `glass`; rendering collapses to `GLASS_CHROME` / `STANDARD`.
- Backup import `v1`..`v8` fixtures stay green; v9 still rejected.
- Locales: `values`, `values-es`, `values-hi`, `values-pt-rBR` with parity of 579 string names
  and 14 plurals (CLDR `many` where valid for es/pt-BR).
- No hardcoded English or raw hex colours in screens/shell/widget; no `route.contains`.
- Typography: Plus Jakarta Sans; UI.md section 19 preserved; `tnum` on money.
- Layout: 20dp edges, 4dp rhythm, 10dp base radius (14dp top-only sheets).
- All 35 suites (178 tests) green; release build passes R8; release size/OCR/features do not
  regress.
