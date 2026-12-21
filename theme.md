# theme.md - portable UI overhaul brief

A self-contained prompt + design-system reference distilled from the **Renewals** v2.3 overhaul.
Paste Section 1 into any coding agent (with this file attached), fill the `{{PLACEHOLDERS}}`, and it
will rebuild another app's UI with a premium glassmorphic system **without copying this app's look**.

> **Rule 0 - do not clone.** Section 3 is the *reference implementation* (what was actually built
> here). Section 4 is mandatory reading: it tells you which knobs to re-derive for the new app so the
> result feels like a sibling design language, not a copy. Never ship the same palette + the same
> five families + the same dock layout in two apps.

**Contents**

0. How to use this file
1. The reusable prompt (paste this)
2. What "premium" means here - the rubric
3. Reference implementation - Renewals v2.3
   1. Product + constraints
   2. Architecture and file map
   3. Theme model
   4. Colour combos (reference values)
   5. Accent-swap engine
   6. Typography
   7. Shapes and spacing
   8. Motion
   9. Effects - glass, aurora, hero, noise
   10. Component inventory
   11. Shell and navigation
   12. Screens
   13. Localisation boundary, messages and undo
   14. Widget and notification theming
   15. Persistence and backup
   16. Performance and accessibility rules
   17. Verification protocol
   18. Pitfalls and lessons (real bugs found)
4. Make it yours - the variation matrix
5. Per-app deliverables checklist
6. Appendix - token field reference

---

## 0. How to use this file

1. Open the target app's repo and let the agent read it first.
2. Fill every `{{PLACEHOLDER}}` in Section 1.
3. Tell the agent: *"Theme.md is attached. Treat Section 3 as a reference implementation and
   Section 4 as mandatory variation rules. Do not copy the reference palette or layout verbatim."*
4. Demand the verification protocol in Section 3.17 before it claims success.
5. Review the variation matrix diff: if the new app's screenshots could be mistaken for the
   reference app, send it back.

---

## 1. The reusable prompt (paste this)

> **Role.** You are a senior Android UI engineer and product designer working in the existing
> `{{APP_NAME}}` codebase (`{{PACKAGE_NAME}}`, minSdk `{{MIN_SDK}}`, targetSdk `{{TARGET_SDK}}`,
> Kotlin `{{KOTLIN_VERSION}}`, AGP `{{AGP_VERSION}}`, Compose BOM `{{COMPOSE_BOM}}`).
>
> **Goal.** Overhaul the entire UI end to end - not a recolour, a rebuild - into a premium,
> benchmark-grade experience: a real design system, a glassmorphic visual language, an
> accent-swap engine, rich light/dark themes, an adaptive shell with creative motion, and every
> existing feature preserved. Fix real correctness bugs you find along the way.
>
> **Non-negotiables**
> - Keep every existing feature, screen, action, data field, backup format (add a new version, keep
>   importing old ones) and the existing package/applicationId so upgrades install over the old app.
> - Keep the persisted settings keys/theme keys (`{{THEME_KEYS}}`) - remap their names and palettes,
>   never lose user data.
> - No hardcoded user-visible English: all copy through string resources in
>   `{{SUPPORTED_LOCALES}}`.
> - No raw hex colours in screens: colours come from theme tokens only.
> - No route-string sniffing (`route.contains(...)`): typed navigation with destination metadata.
> - No legacy screen reachable after the rebuild: delete the old files once the new ones compile.
> - Preserve domain algorithms. Only targeted fixes with tests.
>
> **Process (do it in this order)**
> 1. **Audit.** Read the app, list screens, features, persistence, tests, and every correctness bug
>    you can prove (data loss, crashes, localization leaks, lifecycle bugs). Write the findings down.
> 2. **Baseline.** Run the existing tests/build first. Capture screenshots of the current app
>    (light/dark, key screens) into `docs/baseline/`.
> 3. **Design system first.** Build `ui/design` - theme families, palettes, accent engine, typography,
>    shapes, spacing, motion, effects (glass/aurora/hero), components, charts, icons. Nothing in it may
>    import a screen.
> 4. **Shell second.** Typed routes + destination metadata, adaptive dock/rail, two-pane list-detail,
>    transitions, snackbar/undo host, deep links, edge-to-edge.
> 5. **Screens third.** Rebuild every screen on the system, one at a time, keeping every legacy
>    feature. Delete the legacy file only after its replacement compiles.
> 6. **Correctness pass.** Fix the backlog from step 1 (P0 data/crash first, then P1 UX, then P2).
> 7. **Verify.** Compile, unit tests, assemble, lint, then visual QA on device/emulator. Only then
>    update checkboxes in `plan.md`.
>
> **Design direction for `{{APP_NAME}}`**
> - Brand seed: `{{BRAND_SEED_COLOR}}`; personality: `{{PERSONALITY_ADJECTIVES}}`.
> - Theme families to use: `{{THEME_FAMILIES}}` (choose from the catalogue in Section 4; do **not**
>   reuse the reference app's five-family mapping unless the brief says so).
> - Accents: `{{ACCENT_COUNT}}` curated accents derived from the brand seed + category colours.
> - Typography: `{{TYPEFACE_PAIRING}}`.
> - Shell: `{{SHELL_VARIANT}}` (phone dock / rail / tabs / hybrid).
> - Motion personality: `{{MOTION_PERSONALITY}}` (calm / snappy / playful).
> - Hero moments: `{{HERO_MOMENTS}}` (monthly spend, trial countdown, streak, weather...).
>
> **Deliverables**
> - New design system, shell, and every screen rebuilt.
> - `theme.md`-style documentation of the system in the repo (tokens table, screenshots).
> - `plan.md` (or equivalent) master plan kept append-only; `log.md` build record; README, QA
>   checklist, context/architecture docs updated additively.
> - CI running unit tests + lint + debug build.
> - Final report: what changed, what was verified (with commands and counts), what is still open.
>
> **Definition of done**
> - `./gradlew test lintDebug assembleDebug` green on JDK `{{JDK}}`.
> - Every screen rebuilt; no legacy layout reachable; no hardcoded UI English; no raw hex in
>   screens; no route-string sniffing.
> - All themes x light/dark reviewed; accent swap spot-checked; phone + tablet widths reviewed.
> - Existing features all still work; APK installs over the existing app.
> - Honest status: anything not verified is listed as open, never marked done.

Attach Section 3 as context. The agent should use it for *how*, and Section 4 for *what must differ*.

---

## 2. What "premium" means here - the rubric

A screen passes only if all of these are true:

| # | Criterion | Pass condition |
|---|-----------|----------------|
| 1 | Intentional hierarchy | One obvious focal point; display type for the hero, body for content, overline for labels - never three competing headline sizes |
| 2 | Real depth | Glass/elevation used for chrome and hero moments only; lists are cheap solid surfaces with hairline borders |
| 3 | Themed, not coloured | Every colour resolves from tokens; swapping theme/accent/dark mode changes the whole screen coherently |
| 4 | Motion with purpose | Entrance/stagger/press/selection animation, all respecting reduced-motion |
| 5 | Empty/loading/error states | Every list has skeleton, empty, and filtered-empty states; every action has feedback |
| 6 | Edge-to-edge done right | Content draws under bars, interactive content padded out of them; dock/IME interplay correct |
| 7 | Localised | Zero English literals; plurals through plurals resources; dates/currency through locale-aware formatters |
| 8 | Accessible | 48dp targets, content descriptions, switch/pill roles, TalkBack labels that read as sentences |
| 9 | Adaptive | Phone, tablet, foldable, landscape: no clipped content, no duplicated detail source |
| 10 | Performance budget | No full-composition jank: `remember`ed computations, stable keys, no blur on long lists, shader code API-guarded |

---

# 3. Reference implementation - Renewals v2.3

## 3.1 Product and constraints

- **Product**: tracks subscriptions, free trials, warranties, insurance and other renewals; warns
  before charges; offline-first; optional billing-notification detection; receipt OCR.
- **Package**: `com.nitish.renewals` (applicationId) with namespace `com.app.myapplication` -
  upgrades install over the old app.
- **Platform**: minSdk 24, targetSdk 37, Kotlin 2.2.10, AGP 9.5.3, Compose BOM 2026.02.01
  (Compose UI 1.10.4, Material3 1.4.0), Haze 1.7.3, shimmer 1.3.3, Lottie 6.7.1, Glance 1.2.0,
  navigation 2.10.2, window 1.5.1. JDK 17 locally; CI uses a newer JDK.
- **Storage**: Room v4 with real migrations + exported schema, DataStore for settings.
- **8 persisted theme keys**: `sage`, `ocean`, `clay`, `forest`, `sand`, `midnight`, `rose`, `mono`.
- **4 locales**: English base, `es`, `hi`, `pt-BR` (516 keys, 8 plurals each, verified in sync).

## 3.2 Architecture and file map

```
ui/
  design/                    <- design system (no screen imports)
    theme/                   AppThemeId, ThemePalettes, ThemeTokens, ThemeRegistry,
                             AppTypography, ColorMath, Dimens, Motion, Shapes, Theme, Type
    effects/                 Glass, AuroraBackdrop, Interactions
    components/              Buttons, Inputs, Labels, Surfaces
    charts/                  Charts (forecast, donut, bars, gauge, sparkline, category rows)
    icons/                   AppIcons
  screens/                   Home, Detail, AddEdit, Calendar, Insights, Settings,
                             AuthScreens, Paywall, Billing, Drafts, Onboarding, Lock,
                             RenewalCards (shared rows)
  shell/                     Routes (typed destinations + spec), RenewalShell (NavHost,
                             dock/rail, two-pane, snackbar/undo host)
MainActivity.kt              edge-to-edge, theme/accent/effect collection, lock gate, deep links
RenewalsApplication.kt       WorkManager Configuration.Provider
widget/                      Glance widget on ThemeRegistry
notifications/               worker, scheduler, receivers (themed via ThemeRegistry)
```

**Layering rules**

- `design` never imports `screens` or `shell`.
- `screens` never import `shell`; navigation callbacks are passed in.
- `shell` owns destinations, chrome and adaptive layout.
- `widget` and `notifications` never import the Compose theme - they use the pure
  `ThemeRegistry`.
- Legacy files are deleted **only after** their replacements compile (`ui/theme/*`, old
  `ui/*Screen.kt`, `AppNav.kt`, `Components.kt`, `PremiumSurfaces.kt`, `StatsChart.kt`,
  `StatsSheet.kt`, `TripGuardSection.kt`, unused fonts).

## 3.3 Theme model

### Theme identity

Each persisted key maps to a **visual family**. Families change corner roundness, tracking and
structural chrome variants (e.g. SYSTEM_GLASS grouped lists/tabs/alerts) - that is what makes the
themes feel like distinct products rather than recolours. Since v2.3.x typography is universal
(see 3.6) and surface treatment is a separate persisted axis (see **Surface effect axis** below).

| Family | Display type (historical) | Corner scale | Tracking | Themes mapped (reference app) |
|--------|--------------|--------------|----------|-------------------------------|
| Aurora Glass | Grotesque | 1.00 | airy | Aurora Mint (`sage`), Alpine Glass (`forest`) |
| Electric Cobalt | Grotesque | 1.12 | airy | Cobalt Current (`ocean`), Violet Nebula (`midnight`) |
| Porcelain Editorial | Serif | 0.72 | tight | Ember Clay (`clay`), Solar Sand (`sand`) |
| Editorial Glass | Serif | 0.94 | tight | Rosé Quartz (`rose`) |
| Editorial Mono | Grotesque | 0.42 | airy | Mono Ink (`mono`) |
| Native System | Platform sans | 0.66 | tight | Cupertino (`cupertino`) |

Reference names and blurbs live in string resources (`app_theme_*` / `app_theme_*_hint`); keys never
change. **For a new app, pick a different family mix and re-name every theme** (Section 4).
The "Display type" column is historical: v2.3.x ships one universal Plus Jakarta Sans scale.

### Surface effect axis (v2.3.x)

Independent from palette theme, accent and light/dark mode: the user picks how surfaces are drawn.

| Effect key | Rendering (via `Modifier.glassSurface`) |
|------------|------------------------------------------|
| `glass` (default) | Haze blur over the live aurora backdrop + low-alpha gradient tint, sheen, luminous rim |
| `solid` | Opaque surface gradient + hairline border |
| `soft` | Elevated card with soft shadow + top light edge |
| `tinted` | Theme-washed gradient + primary-coloured rim |
| `neumorphic` | Dual light/shade shadows (embossed) + embossed rim |
| `outline` | Flat fill + 1.5dp ink border + offset shadow |

- Persisted as `ui_effect`; `SurfaceEffectDefaults` owns the default (`glass`) and `KEYS`.
- `SurfaceEffectId` supplies localized `nameRes` / `blurbRes`; `fromKey` falls back to `glass`.
- `AuroraBackdrop` scales blob vividness per effect (Glass strongest + `glassLift`, Solid/Outline
  calmest). Every card, dock, top bar, rail, sheet, snackbar and nested panel calls
  `glassSurface(hazeState = null, ...)` so it follows the active effect.
- Backup **v7** carries sanitized `surfaceEffectKey`; older backups default to `glass`.

### Types

```kotlin
enum class AppThemeFamily(val cornerScale: Float)

enum class AppThemeId(
    val key: String,            // persisted - never changes
    val family: AppThemeFamily,
    @StringRes val nameRes: Int,
    @StringRes val blurbRes: Int
)

enum class AccentId(val key: String, @StringRes val labelRes: Int)

enum class SurfaceEffectId(
    val key: String,            // persisted in ui_effect
    @StringRes val nameRes: Int,
    @StringRes val blurbRes: Int
)
```

### Tokens (`ThemeTokens`)

Grouped fields - the full list is in the Appendix:

- **Surfaces**: `background`, `surface`, `surfaceHigh`, `inset`
- **Text**: `onBackground`, `onSurface`, `muted`
- **Lines**: `outline`, `outlineSoft`
- **Primary**: `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`
- **Secondary / tertiary**: same four each
- **Semantic**: `success`, `warning`, `error` + `on*` + `*Container` + `on*Container`
- **Hero / aurora / glass**: `heroStart`, `heroEnd`, `onHero`, `onHeroMuted`, `glowPrimary`,
  `glowSecondary`, `auroraA..D`, `glassTint`, `glassBorder`, `glassHighlight`, `glassAlpha`,
  `glassBlurDp`, `auroraIntensity`, `scrim`, `shadowTint`, `isDark`
- **Category / chart**: `catSubscription`, `catTrial`, `catWarranty`, `catInsurance`, `catOther`,
  `chart` (+ `chartAt(index)` and `categoryColor(key)` helpers)

### Curated seed (`ThemeSpec`)

Each theme/mode is hand-authored as a `ThemeSpec` (27 fields + `auroraIntensity`) and expanded to
tokens by `toTokens(dark)`. Light and dark are **independently art-directed**, not inverted copies.
Fields: `background, surface, surfaceHigh, inset, ink, muted, outline, primary, onPrimary,
primaryContainer, onPrimaryContainer, secondary, tertiary, heroStart, heroEnd, onHero, onHeroMuted,
auroraA..D, catTrial, catWarranty, catInsurance, catOther, chart, glassTint, glassAlpha,
glassBorder, glassHighlight, auroraIntensity`.

### Derivation pipeline (reference)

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

### Registry and composable

```kotlin
object ThemeRegistry {                       // pure: no Compose, used by widget/worker
    fun tokens(themeKey: String?, accentKey: String?, dark: Boolean): ThemeTokens
    fun primaryArgb(themeKey: String?, accentKey: String?, dark: Boolean): Int
    fun swatchArgb(theme: AppThemeId, accent: AccentId = AccentId.DEFAULT): Long
}

@Composable
fun RenewalsTheme(
    themeKey: String = "sage",
    accentKey: String = "default",
    effectKey: String = "glass",
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
)

object AppTheme {   // accessors: tokens, shapes, type, theme, accent, effect, reducedMotion, dark
}
```

`MainActivity` collects `themeMode`, `appThemeKey`, `accentKey`, `effectKey` from DataStore,
resolves system/light/dark, and wraps the shell in `RenewalsTheme`. System bar icon colours follow
`AppTheme.dark`.

## 3.4 Colour combos (reference values)

> **Reference only.** These are the exact values shipped in Renewals. They are listed so you can
> see the *structure* of a curated palette (surface ramp + ink + one saturated primary + a hero
> gradient + 4 aurora stops + category/chart ramp). **Reseed and re-tune every value for your app**
> using Section 4 - identical palettes are how apps start looking copied.

| Theme (key) | Family | Light identity | Dark identity |
|-------------|--------|----------------|---------------|
| Aurora Mint (`sage`) | Aurora Glass | ivory green + mint-cyan | obsidian + mint-cyan |
| Cobalt Current (`ocean`) | Electric Cobalt | ice blue + electric azure | midnight blue + azure |
| Ember Clay (`clay`) | Porcelain Editorial | warm paper + terracotta | espresso + ember |
| Alpine Glass (`forest`) | Aurora Glass | pale pine + celadon + brass | deep pine + celadon |
| Solar Sand (`sand`) | Porcelain Editorial | bone + amber + olive | dark umber + amber |
| Violet Nebula (`midnight`) | Electric Cobalt | lilac + violet + fuchsia | ink + violet + fuchsia |
| Rosé Quartz (`rose`) | Editorial Glass | blush + rose/plum | wine + rose |
| Mono Ink (`mono`) | Editorial Mono | paper white + ink + orange | near-black + paper + orange |
| Cupertino (`cupertino`) | Native System | grouped #F2F2F7 + system blue | #000000 + #1C1C1E + system blue |

### Full palette specs (packed ARGB `Long`)

```kotlin
// Aurora Mint (sage) - Aurora Glass
SAGE_LIGHT = ThemeSpec(
    background = 0xFFF3F7F3, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE9F2EC, inset = 0xFFE2EDE6,
    ink = 0xFF0B1A14, muted = 0xFF53695F, outline = 0xFFC3D5CA,
    primary = 0xFF0E8F6E, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFC6F2E0, onPrimaryContainer = 0xFF03382A,
    secondary = 0xFF2C9C8F, tertiary = 0xFF4C7AFF,
    heroStart = 0xFF0A3D32, heroEnd = 0xFF0F8A6C, onHero = 0xFFF1FFFA, onHeroMuted = 0xFFB6DDD0,
    auroraA = 0xFF6EE7C8, auroraB = 0xFF38BDF8, auroraC = 0xFFA7F3D0, auroraD = 0xFFC4B5FD,
    catTrial = 0xFFD98200, catWarranty = 0xFF3B7FE8, catInsurance = 0xFF8B5CF6, catOther = 0xFF64748B,
    chart = listOf(0xFF0E8F6E, 0xFF2C9C8F, 0xFF4C7AFF, 0xFFE09A2B, 0xFFD95C7A),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.56f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.50f
)
SAGE_DARK = ThemeSpec(
    background = 0xFF06110D, surface = 0xFF0D1C16, surfaceHigh = 0xFF13271F, inset = 0xFF0A1712,
    ink = 0xFFE9F5EF, muted = 0xFF92ADA1, outline = 0xFF233C33,
    primary = 0xFF4BE3B8, onPrimary = 0xFF04241B, primaryContainer = 0xFF104838, onPrimaryContainer = 0xFFB8F5DF,
    secondary = 0xFF5CD6E8, tertiary = 0xFFA5B4FC,
    heroStart = 0xFF0A2C24, heroEnd = 0xFF115F4D, onHero = 0xFFECFFF8, onHeroMuted = 0xFF9CCDBD,
    auroraA = 0xFF2DD4BF, auroraB = 0xFF22D3EE, auroraC = 0xFF34D399, auroraD = 0xFF818CF8,
    catTrial = 0xFFF2B24C, catWarranty = 0xFF7AB0FF, catInsurance = 0xFFB79CFF, catOther = 0xFF9AA8A0,
    chart = listOf(0xFF4BE3B8, 0xFF5CD6E8, 0xFFA5B4FC, 0xFFF2B24C, 0xFFF58BA5),
    glassTint = 0xFF0E1F19, glassAlpha = 0.46f, glassBorder = 0xFF9AF5DC, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.62f
)

// Cobalt Current (ocean) - Electric Cobalt
OCEAN_LIGHT = ThemeSpec(
    background = 0xFFF1F5FF, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE6EDFF, inset = 0xFFDBE5FB,
    ink = 0xFF08142E, muted = 0xFF4C5E82, outline = 0xFFC0CFEC,
    primary = 0xFF1D4ED8, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFD2E0FF, onPrimaryContainer = 0xFF0A1F5C,
    secondary = 0xFF0891B2, tertiary = 0xFF7C3AED,
    heroStart = 0xFF0A1F5C, heroEnd = 0xFF1D4ED8, onHero = 0xFFF5F8FF, onHeroMuted = 0xFFB7C8F5,
    auroraA = 0xFF38BDF8, auroraB = 0xFF6366F1, auroraC = 0xFF22D3EE, auroraD = 0xFFA78BFA,
    catTrial = 0xFFD97706, catWarranty = 0xFF2563EB, catInsurance = 0xFF7C3AED, catOther = 0xFF64748B,
    chart = listOf(0xFF1D4ED8, 0xFF0891B2, 0xFF7C3AED, 0xFF06B6D4, 0xFFE08A1E),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.55f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.58f
)
OCEAN_DARK = ThemeSpec(
    background = 0xFF040A1B, surface = 0xFF0A1630, surfaceHigh = 0xFF112247, inset = 0xFF071125,
    ink = 0xFFE6EEFF, muted = 0xFF8DA4CF, outline = 0xFF21355F,
    primary = 0xFF6D9BFF, onPrimary = 0xFF04102E, primaryContainer = 0xFF17357A, onPrimaryContainer = 0xFFCFE0FF,
    secondary = 0xFF38D3F0, tertiary = 0xFFA78BFA,
    heroStart = 0xFF0D2366, heroEnd = 0xFF1E52E0, onHero = 0xFFF2F6FF, onHeroMuted = 0xFFA9C0F5,
    auroraA = 0xFF2563EB, auroraB = 0xFF06B6D4, auroraC = 0xFF7C3AED, auroraD = 0xFF38BDF8,
    catTrial = 0xFFF2B24C, catWarranty = 0xFF6D9BFF, catInsurance = 0xFFB79CFF, catOther = 0xFF95A6C6,
    chart = listOf(0xFF6D9BFF, 0xFF38D3F0, 0xFFA78BFA, 0xFF22D3EE, 0xFFF2B24C),
    glassTint = 0xFF0B1630, glassAlpha = 0.46f, glassBorder = 0xFF7FA5FF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.70f
)

// Ember Clay (clay) - Porcelain Editorial
CLAY_LIGHT = ThemeSpec(
    background = 0xFFFAF5EE, surface = 0xFFFFFDF9, surfaceHigh = 0xFFF3EADF, inset = 0xFFEFE4D6,
    ink = 0xFF221A15, muted = 0xFF6C5C50, outline = 0xFFD7C8B8,
    primary = 0xFFB4492A, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFF7D8CB, onPrimaryContainer = 0xFF4A1608,
    secondary = 0xFF8A6B4F, tertiary = 0xFF3F6B57,
    heroStart = 0xFF3A1D12, heroEnd = 0xFFAE4728, onHero = 0xFFFFF7F1, onHeroMuted = 0xFFEBC8B9,
    auroraA = 0xFFE9A178, auroraB = 0xFFD97757, auroraC = 0xFFF2C9A8, auroraD = 0xFFB7C4A3,
    catTrial = 0xFFC2751A, catWarranty = 0xFF4D6E8F, catInsurance = 0xFF7A5C8E, catOther = 0xFF7A6A5E,
    chart = listOf(0xFFB4492A, 0xFF3F6B57, 0xFFC68A2E, 0xFF7A5C8E, 0xFF4D6E8F),
    glassTint = 0xFFFFFDF9, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.34f
)
CLAY_DARK = ThemeSpec(
    background = 0xFF1A110C, surface = 0xFF261812, surfaceHigh = 0xFF322117, inset = 0xFF21150F,
    ink = 0xFFF7ECE2, muted = 0xFFBBA08F, outline = 0xFF4A3325,
    primary = 0xFFEE8B62, onPrimary = 0xFF3A1508, primaryContainer = 0xFF5C2A17, onPrimaryContainer = 0xFFFFD9C9,
    secondary = 0xFFD9B08C, tertiary = 0xFFA8C3A0,
    heroStart = 0xFF2A1810, heroEnd = 0xFF7C3721, onHero = 0xFFFFF4EC, onHeroMuted = 0xFFD6AE9A,
    auroraA = 0xFFC2683F, auroraB = 0xFF8E4A2E, auroraC = 0xFFD9A16B, auroraD = 0xFF6E8B74,
    catTrial = 0xFFE8A85A, catWarranty = 0xFF8FB2D6, catInsurance = 0xFFC6A2DD, catOther = 0xFFB8A292,
    chart = listOf(0xFFEE8B62, 0xFFA8C3A0, 0xFFE0B25C, 0xFFC6A2DD, 0xFF8FB2D6),
    glassTint = 0xFF261812, glassAlpha = 0.52f, glassBorder = 0xFFF2B594, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.42f
)

// Alpine Glass (forest) - Aurora Glass
FOREST_LIGHT = ThemeSpec(
    background = 0xFFF1F6F1, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE4EEE5, inset = 0xFFDCE9DE,
    ink = 0xFF0F1E16, muted = 0xFF50655A, outline = 0xFFBCCFC2,
    primary = 0xFF1F6B4A, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFCCEAD7, onPrimaryContainer = 0xFF092E1F,
    secondary = 0xFF5E8C6A, tertiary = 0xFFA57A2E,
    heroStart = 0xFF113326, heroEnd = 0xFF2A7A57, onHero = 0xFFF2FBF5, onHeroMuted = 0xFFB6D8C3,
    auroraA = 0xFF7ED9A7, auroraB = 0xFF4FB3A8, auroraC = 0xFFC8E6B8, auroraD = 0xFFE3C07A,
    catTrial = 0xFFB87714, catWarranty = 0xFF3B7EA1, catInsurance = 0xFF7B61A8, catOther = 0xFF5F7268,
    chart = listOf(0xFF1F6B4A, 0xFF5E8C6A, 0xFFA57A2E, 0xFF2F8A86, 0xFF7B61A8),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.56f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.46f
)
FOREST_DARK = ThemeSpec(
    background = 0xFF07130E, surface = 0xFF0D1F17, surfaceHigh = 0xFF142B20, inset = 0xFF0A1913,
    ink = 0xFFE6F3EA, muted = 0xFF8EAA99, outline = 0xFF213D2F,
    primary = 0xFF6BD3A3, onPrimary = 0xFF05251A, primaryContainer = 0xFF1A4A37, onPrimaryContainer = 0xFFC4F2DB,
    secondary = 0xFF9BC4A6, tertiary = 0xFFDFB86A,
    heroStart = 0xFF0C2A1E, heroEnd = 0xFF1C6045, onHero = 0xFFEEFBF3, onHeroMuted = 0xFF9CC7B1,
    auroraA = 0xFF2FA373, auroraB = 0xFF3E8E8A, auroraC = 0xFF6FBF8E, auroraD = 0xFFC9A45C,
    catTrial = 0xFFF0BE6A, catWarranty = 0xFF7FB8DA, catInsurance = 0xFFB8A2E4, catOther = 0xFF9DB3A5,
    chart = listOf(0xFF6BD3A3, 0xFF9BC4A6, 0xFFDFB86A, 0xFF54B8B4, 0xFFB8A2E4),
    glassTint = 0xFF0D1F17, glassAlpha = 0.46f, glassBorder = 0xFF8FE0BE, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.52f
)

// Solar Sand (sand) - Porcelain Editorial
SAND_LIGHT = ThemeSpec(
    background = 0xFFFBF6E9, surface = 0xFFFFFDF6, surfaceHigh = 0xFFF4ECD8, inset = 0xFFEFE5CC,
    ink = 0xFF221D0D, muted = 0xFF6C6145, outline = 0xFFD9CBA7,
    primary = 0xFFAE7810, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFF8E2B3, onPrimaryContainer = 0xFF3D2A02,
    secondary = 0xFF6B7A3A, tertiary = 0xFF9A4A2E,
    heroStart = 0xFF392B0B, heroEnd = 0xFFA76F12, onHero = 0xFFFFF9E8, onHeroMuted = 0xFFE6CF9E,
    auroraA = 0xFFF2C14E, auroraB = 0xFFE89B4C, auroraC = 0xFFD9D48A, auroraD = 0xFFC97B5A,
    catTrial = 0xFFC47A10, catWarranty = 0xFF4E7A8A, catInsurance = 0xFF8D5C7A, catOther = 0xFF7C7058,
    chart = listOf(0xFFAE7810, 0xFF6B7A3A, 0xFF9A4A2E, 0xFF4E7A8A, 0xFF8D5C7A),
    glassTint = 0xFFFFFDF6, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.34f
)
SAND_DARK = ThemeSpec(
    background = 0xFF1A150A, surface = 0xFF251E10, surfaceHigh = 0xFF322816, inset = 0xFF20190C,
    ink = 0xFFF7EED9, muted = 0xFFBCAA84, outline = 0xFF4A3D23,
    primary = 0xFFF0B743, onPrimary = 0xFF3A2800, primaryContainer = 0xFF5C4514, onPrimaryContainer = 0xFFFFE0A3,
    secondary = 0xFFB9C17A, tertiary = 0xFFE08B66,
    heroStart = 0xFF2C220C, heroEnd = 0xFF7C5A16, onHero = 0xFFFFF9EA, onHeroMuted = 0xFFD8C296,
    auroraA = 0xFFC9963A, auroraB = 0xFFA86A2E, auroraC = 0xFF9AA062, auroraD = 0xFFB56B4E,
    catTrial = 0xFFF0B743, catWarranty = 0xFF88B3CC, catInsurance = 0xFFC99BB8, catOther = 0xFFB8A98B,
    chart = listOf(0xFFF0B743, 0xFFB9C17A, 0xFFE08B66, 0xFF88B3CC, 0xFFC99BB8),
    glassTint = 0xFF251E10, glassAlpha = 0.52f, glassBorder = 0xFFEBC980, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.42f
)

// Violet Nebula (midnight) - Electric Cobalt
MIDNIGHT_LIGHT = ThemeSpec(
    background = 0xFFF5F2FD, surface = 0xFFFFFFFF, surfaceHigh = 0xFFECE6FA, inset = 0xFFE3DAF7,
    ink = 0xFF1A0F33, muted = 0xFF5B4E80, outline = 0xFFCBBDEA,
    primary = 0xFF6D28D9, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFE3D3FF, onPrimaryContainer = 0xFF260A5E,
    secondary = 0xFFC026D3, tertiary = 0xFF2563EB,
    heroStart = 0xFF2A0E63, heroEnd = 0xFF6D28D9, onHero = 0xFFF8F4FF, onHeroMuted = 0xFFCDB8F5,
    auroraA = 0xFFA855F7, auroraB = 0xFFEC4899, auroraC = 0xFF818CF8, auroraD = 0xFF22D3EE,
    catTrial = 0xFFD97706, catWarranty = 0xFF3B82F6, catInsurance = 0xFFA855F7, catOther = 0xFF6B6480,
    chart = listOf(0xFF6D28D9, 0xFFC026D3, 0xFF4F46E5, 0xFF0891B2, 0xFFE08A1E),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.55f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.58f
)
MIDNIGHT_DARK = ThemeSpec(
    background = 0xFF0A0615, surface = 0xFF140D28, surfaceHigh = 0xFF1E143A, inset = 0xFF100920,
    ink = 0xFFEFE7FF, muted = 0xFFA292C9, outline = 0xFF34245E,
    primary = 0xFFB794FF, onPrimary = 0xFF230A55, primaryContainer = 0xFF3E2387, onPrimaryContainer = 0xFFE4D4FF,
    secondary = 0xFFF472D0, tertiary = 0xFF7EA6FF,
    heroStart = 0xFF1F0E4F, heroEnd = 0xFF5B21B6, onHero = 0xFFF8F4FF, onHeroMuted = 0xFFBFA8F0,
    auroraA = 0xFF7C3AED, auroraB = 0xFFDB2777, auroraC = 0xFF4F46E5, auroraD = 0xFF06B6D4,
    catTrial = 0xFFF2B24C, catWarranty = 0xFF7EA6FF, catInsurance = 0xFFC28BFF, catOther = 0xFFA79BCB,
    chart = listOf(0xFFB794FF, 0xFFF472D0, 0xFF7EA6FF, 0xFF38D3F0, 0xFFF2B24C),
    glassTint = 0xFF140D28, glassAlpha = 0.46f, glassBorder = 0xFFC4A8FF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.70f
)

// Rose Quartz (rose) - Editorial Glass
ROSE_LIGHT = ThemeSpec(
    background = 0xFFFBF2F4, surface = 0xFFFFFCFD, surfaceHigh = 0xFFF7E6EB, inset = 0xFFF2DCE3,
    ink = 0xFF2A1620, muted = 0xFF745965, outline = 0xFFDEC1CC,
    primary = 0xFFB23A6B, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFF9D2E0, onPrimaryContainer = 0xFF4E0F2B,
    secondary = 0xFF8A4F86, tertiary = 0xFFC88A6E,
    heroStart = 0xFF3D1630, heroEnd = 0xFFB23A6B, onHero = 0xFFFFF6FA, onHeroMuted = 0xFFEBC2D3,
    auroraA = 0xFFF4A6C1, auroraB = 0xFFD18BC9, auroraC = 0xFFF7C9B8, auroraD = 0xFFC9B6F0,
    catTrial = 0xFFC97A3A, catWarranty = 0xFF6B7FC4, catInsurance = 0xFFA45BA8, catOther = 0xFF7C6570,
    chart = listOf(0xFFB23A6B, 0xFF8A4F86, 0xFFC88A6E, 0xFF6B7FC4, 0xFF6E9A7A),
    glassTint = 0xFFFFFCFD, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.40f
)
ROSE_DARK = ThemeSpec(
    background = 0xFF190D14, surface = 0xFF25131D, surfaceHigh = 0xFF331B28, inset = 0xFF1F1019,
    ink = 0xFFFAE9F1, muted = 0xFFC2A0B0, outline = 0xFF4B2A3A,
    primary = 0xFFF58BB4, onPrimary = 0xFF431026, primaryContainer = 0xFF5F2140, onPrimaryContainer = 0xFFFFD4E3,
    secondary = 0xFFD3A0CF, tertiary = 0xFFF0B598,
    heroStart = 0xFF2E1324, heroEnd = 0xFF7D2C50, onHero = 0xFFFFF5FA, onHeroMuted = 0xFFDDB6C8,
    auroraA = 0xFFC75B93, auroraB = 0xFF8B5CA8, auroraC = 0xFFD99480, auroraD = 0xFF8E7DD6,
    catTrial = 0xFFF0B07A, catWarranty = 0xFF9EB0F0, catInsurance = 0xFFD99BE0, catOther = 0xFFBAA0AE,
    chart = listOf(0xFFF58BB4, 0xFFD3A0CF, 0xFFF0B598, 0xFF9EB0F0, 0xFFA8D3B5),
    glassTint = 0xFF25131D, glassAlpha = 0.52f, glassBorder = 0xFFF7B3CE, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.50f
)

// Mono Ink (mono) - Editorial Mono
MONO_LIGHT = ThemeSpec(
    background = 0xFFF6F6F4, surface = 0xFFFFFFFF, surfaceHigh = 0xFFEDEDEA, inset = 0xFFE6E6E2,
    ink = 0xFF111111, muted = 0xFF5B5B57, outline = 0xFFCCCCC7,
    primary = 0xFF111111, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFE2E2DE, onPrimaryContainer = 0xFF111111,
    secondary = 0xFF4A4A47, tertiary = 0xFFFF5A36,
    heroStart = 0xFF0E0E0E, heroEnd = 0xFF2C2C2C, onHero = 0xFFFAFAF8, onHeroMuted = 0xFFB4B4AE,
    auroraA = 0xFFD9D9D4, auroraB = 0xFFFFFFFF, auroraC = 0xFFBDBDB6, auroraD = 0xFFE8E8E4,
    catTrial = 0xFFB45309, catWarranty = 0xFF3F3F46, catInsurance = 0xFF71717A, catOther = 0xFF52525B,
    chart = listOf(0xFF111111, 0xFF52525B, 0xFFA1A1AA, 0xFFD4D4D8, 0xFFFF5A36),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.64f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.18f
)
MONO_DARK = ThemeSpec(
    background = 0xFF0A0A0A, surface = 0xFF141414, surfaceHigh = 0xFF1E1E1E, inset = 0xFF101010,
    ink = 0xFFF5F5F3, muted = 0xFFA3A39D, outline = 0xFF333330,
    primary = 0xFFF5F5F3, onPrimary = 0xFF0A0A0A, primaryContainer = 0xFF2C2C2A, onPrimaryContainer = 0xFFF5F5F3,
    secondary = 0xFFB8B8B2, tertiary = 0xFFFF7A5A,
    heroStart = 0xFF0F0F0F, heroEnd = 0xFF2A2A2A, onHero = 0xFFFAFAF8, onHeroMuted = 0xFFA8A8A2,
    auroraA = 0xFF3A3A38, auroraB = 0xFF55554F, auroraC = 0xFF262624, auroraD = 0xFF6E6E66,
    catTrial = 0xFFE0A35A, catWarranty = 0xFFA0A0AA, catInsurance = 0xFFC0C0C8, catOther = 0xFF8A8A84,
    chart = listOf(0xFFF5F5F3, 0xFFB8B8B2, 0xFF7A7A74, 0xFF4A4A46, 0xFFFF7A5A),
    glassTint = 0xFF141414, glassAlpha = 0.55f, glassBorder = 0xFF8C8C85, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.22f
)

// Cupertino (cupertino) - Native System: grouped surfaces + system blue (#0088FF / #0091FF)
CUPERTINO_LIGHT = ThemeSpec(
    background = 0xFFF2F2F7, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE5E5EA, inset = 0xFFE5E5EA,
    ink = 0xFF000000, muted = 0xFF8E8E93, outline = 0xFFC6C6C8,
    primary = 0xFF0088FF, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFD6EBFF, onPrimaryContainer = 0xFF003A66,
    secondary = 0xFF5856D6, tertiary = 0xFF34C759,
    heroStart = 0xFFFFFFFF, heroEnd = 0xFFF0F4FA, onHero = 0xFF000000, onHeroMuted = 0xFF6E6E73,
    auroraA = 0xFFAFD8FF, auroraB = 0xFFD6D4FF, auroraC = 0xFFD9F2D9, auroraD = 0xFFFFE3D1,
    catTrial = 0xFFFF9500, catWarranty = 0xFF0088FF, catInsurance = 0xFFAF52DE, catOther = 0xFF8E8E93,
    chart = listOf(0xFF0088FF, 0xFF34C759, 0xFFFF9500, 0xFFAF52DE, 0xFFFF2D55),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.82f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.22f
)
CUPERTINO_DARK = ThemeSpec(
    background = 0xFF000000, surface = 0xFF1C1C1E, surfaceHigh = 0xFF2C2C2E, inset = 0xFF1C1C1E,
    ink = 0xFFFFFFFF, muted = 0xFF98989F, outline = 0xFF38383A,
    primary = 0xFF0091FF, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFF0A3A66, onPrimaryContainer = 0xFFB8DCFF,
    secondary = 0xFF5E5CE6, tertiary = 0xFF30D158,
    heroStart = 0xFF1C1C1E, heroEnd = 0xFF2C2C2E, onHero = 0xFFFFFFFF, onHeroMuted = 0xFF98989F,
    auroraA = 0xFF1C3A5E, auroraB = 0xFF2A2A4A, auroraC = 0xFF1C3A24, auroraD = 0xFF3A2A1E,
    catTrial = 0xFFFF9F0A, catWarranty = 0xFF0A84FF, catInsurance = 0xFFBF5AF2, catOther = 0xFF8E8E93,
    chart = listOf(0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFBF5AF2, 0xFFFF375F),
    glassTint = 0xFF1C1C1E, glassAlpha = 0.80f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.18f
)
```

**Native system family - component variants.** When the active family is `SYSTEM_GLASS`, the same components
switch to native-style renderings (keep this list as a checklist for a "native" theme):

- Phone shell: full-width translucent tab bar (hairline top separator, 5 flat items, 10-11pt labels,
  blue selected tint, safe-area spacer) instead of a floating pill dock.
- Top bar: 44dp centred navigation bar with a blue back chevron and hairline separator.
- Alert: 270dp wide, 14dp radius, centred title/message, hairline-separated stacked buttons, blue
  actions, red destructive labels.
- Switch: 51x31 pill, 27dp white thumb, system green track.
- List rows: grouped cells (compact 29dp glyph, title + secondary line, trailing status and chevron).
- Content surfaces: flat grouped cards with 0.5-1dp hairline borders; blur only on the bar layer.
- Type: platform sans with SF text-style sizes/tracking; large titles bold, body regular.

### Accent tones (reference)

Each accent carries curated light/dark values: `primary, onPrimary, container, onContainer, secondary,
tertiary, heroStart, heroEnd, onHero, glow`.

```kotlin
// AccentMode(primary, onPrimary, container, onContainer, secondary, tertiary, heroStart, heroEnd, onHero, glow)
MINT    light = (0xFF0E8F6E, 0xFFFFFFFF, 0xFFC6F2E0, 0xFF03382A, 0xFF2C9C8F, 0xFF4C7AFF, 0xFF0A3D32, 0xFF0F8A6C, 0xFFF1FFFA, 0xFF5CF0C5)
        dark  = (0xFF52E5BC, 0xFF04241B, 0xFF104838, 0xFFB8F5DF, 0xFF5CD6E8, 0xFFA5B4FC, 0xFF0A2C24, 0xFF115F4D, 0xFFECFFF8, 0xFF34D399)
CYAN    light = (0xFF0A7E9E, 0xFFFFFFFF, 0xFFC4ECF8, 0xFF03313F, 0xFF0E93A8, 0xFF5B6CFF, 0xFF083C4F, 0xFF0A7E9E, 0xFFF0FCFF, 0xFF22D3EE)
        dark  = (0xFF45D8F2, 0xFF032530, 0xFF0E4A5E, 0xFFB9EFFB, 0xFF5AD0E6, 0xFF9AB0FF, 0xFF082F40, 0xFF0E5A70, 0xFFEBFCFF, 0xFF06B6D4)
COBALT  light = (0xFF1D4ED8, 0xFFFFFFFF, 0xFFD2E0FF, 0xFF0A1F5C, 0xFF0891B2, 0xFF7C3AED, 0xFF0A1F5C, 0xFF1D4ED8, 0xFFF5F8FF, 0xFF60A5FA)
        dark  = (0xFF6D9BFF, 0xFF04102E, 0xFF17357A, 0xFFCFE0FF, 0xFF38D3F0, 0xFFA78BFA, 0xFF0D2366, 0xFF1E52E0, 0xFFF2F6FF, 0xFF38BDF8)
VIOLET  light = (0xFF6D28D9, 0xFFFFFFFF, 0xFFE3D3FF, 0xFF260A5E, 0xFFA21CAF, 0xFF2563EB, 0xFF2A0E63, 0xFF6D28D9, 0xFFF8F4FF, 0xFFA855F7)
        dark  = (0xFFB794FF, 0xFF230A55, 0xFF3E2387, 0xFFE4D4FF, 0xFFE879E8, 0xFF7EA6FF, 0xFF1F0E4F, 0xFF5B21B6, 0xFFF8F4FF, 0xFFC084FC)
MAGENTA light = (0xFFA61E78, 0xFFFFFFFF, 0xFFFBCFE9, 0xFF43072F, 0xFF7E3AA8, 0xFFD4502E, 0xFF450B31, 0xFFA61E78, 0xFFFFF3FA, 0xFFF472B6)
        dark  = (0xFFF472B6, 0xFF450B31, 0xFF5E1650, 0xFFFFD3EC, 0xFFD99BFF, 0xFFFF9A80, 0xFF3D0D2D, 0xFF861657, 0xFFFFF3FA, 0xFFEC4899)
ROSE    light = (0xFFB8325F, 0xFFFFFFFF, 0xFFFAD3DF, 0xFF4C0D24, 0xFFA14C88, 0xFFC77B5C, 0xFF431427, 0xFFB8325F, 0xFFFFF5F8, 0xFFFB7185)
        dark  = (0xFFFB8FB0, 0xFF4A1028, 0xFF641F3E, 0xFFFFD6E2, 0xFFE2A4D4, 0xFFF0B598, 0xFF3A1124, 0xFF7E2547, 0xFFFFF5F8, 0xFFF472B6)
CORAL   light = (0xFFC2412D, 0xFFFFFFFF, 0xFFFFD9CF, 0xFF4D0F05, 0xFFD4652F, 0xFF2F7D7A, 0xFF4A140B, 0xFFC2412D, 0xFFFFF6F2, 0xFFFF8A65)
        dark  = (0xFFFF8F73, 0xFF4A140B, 0xFF6B2214, 0xFFFFD9CF, 0xFFF2A36B, 0xFF6FC7C1, 0xFF3D110A, 0xFF8E2C1E, 0xFFFFF6F2, 0xFFFF7A59)
AMBER   light = (0xFFA6690A, 0xFFFFFFFF, 0xFFFCE3AE, 0xFF3A2500, 0xFFB5851A, 0xFF3D7A5A, 0xFF3E2804, 0xFFA6690A, 0xFFFFF8E8, 0xFFFBBF24)
        dark  = (0xFFF5B942, 0xFF3A2500, 0xFF5A3B08, 0xFFFFE2A8, 0xFFE0B356, 0xFF7CC7A0, 0xFF332105, 0xFF7A5210, 0xFFFFF8E8, 0xFFF59E0B)
LIME    light = (0xFF4A7C12, 0xFFFFFFFF, 0xFFDCEFB8, 0xFF1A2E03, 0xFF6E9A1E, 0xFF0E8F86, 0xFF223A06, 0xFF4A7C12, 0xFFF7FFE9, 0xFFA3E635)
        dark  = (0xFFB4E85A, 0xFF1A2E03, 0xFF34520F, 0xFFE2F7BE, 0xFF9ED05A, 0xFF4FE0D0, 0xFF1B2E08, 0xFF436F14, 0xFFF7FFE9, 0xFFA3E635)
MONO    light = (0xFF1A1A1A, 0xFFFFFFFF, 0xFFE5E5E2, 0xFF111111, 0xFF4A4A46, 0xFFFF5A36, 0xFF111111, 0xFF333333, 0xFFFAFAF8, 0xFFD4D4D0)
        dark  = (0xFFF2F2EE, 0xFF111111, 0xFF30302D, 0xFFF2F2EE, 0xFFB8B8B2, 0xFFFF7A5A, 0xFF141414, 0xFF3A3A38, 0xFFFAFAF8, 0xFFA3A39D)
```

## 3.5 Accent-swap engine

One extra persisted key (`accent_key`) recolours the app, widget and reminders without touching
the theme's surfaces.

- **`AccentId.DEFAULT`** returns the theme untouched.
- **Any other accent** overrides exactly: `primary`, `onPrimary`, `primaryContainer`,
  `onPrimaryContainer`, `secondary`, `onSecondary`, `secondaryContainer`, `onSecondaryContainer`,
  `tertiary`, `onTertiary`, `tertiaryContainer`, `onTertiaryContainer`, `heroStart`, `heroEnd`,
  `onHero`, `onHeroMuted`, `glowPrimary`, `glowSecondary`, `auroraA`, `auroraB`, `catSubscription`,
  `chart`.
- **Kept from the theme**: `background`, `surface`, `surfaceHigh`, `inset`, `onBackground`,
  `onSurface`, `muted`, `outline`, `outlineSoft`, `success/warning/error` families, glass fields,
  category colours other than subscription.
- Containers are **recomputed** from the accent (never reused from another theme):
  `secondaryContainer = blend(surface, secondary, dark?0.24:0.14)`, `tertiaryContainer =
  blend(dark?surfaceHigh:background, tertiary, dark?0.26:0.16)`, `onSecondaryContainer =
  dark?onBackground:blend(onBackground, surface, 0.15)`, same pattern for tertiary.
- `auroraA/B` are blended 55% toward the accent primary/glow so the backdrop follows the accent.
- Persistence: `accent_key` in DataStore; exported/imported in **Backup v6**; read by the Glance
  widget and the notification worker through `ThemeRegistry`.
- UI: Theme Studio shows 11 swatches rendered with the **currently selected theme** + accent
  (`ThemeRegistry.swatchArgb(theme, accent)`), a check on the active one, and applies instantly.

## 3.6 Typography

**Current (v2.3.x): one universal family.** The whole app uses **Plus Jakarta Sans** (OFL, bundled
as variable + italic: `plusjakartavariable.ttf`, `plusjakarta_italic_variable.ttf`) with a generous
line-height scale (~1.35-1.5x). `appTypographyFor(family)` ignores the theme family and returns the
same `jakartaTypography()`; there is no per-theme font mixing and no serif/grotesque display axis.
The earlier three-family experiment below is superseded and those font files are no longer
referenced.

<details><summary>Original v2.3 pairing (superseded)</summary>

Three variable font families, bundled in `res/font` (OFL):

| Family | File | Role |
|--------|------|------|
| Instrument Serif | `instrument_serif_regular.ttf`, italic | Editorial display (Porcelain, Editorial Glass) |
| Bricolage Grotesque | `bricolage_grotesque_variable.ttf` | Display for Aurora Glass / Electric Cobalt / Editorial Mono |
| Manrope | `manrope_variable.ttf` | All UI body, labels, buttons, and tabular money |

- `AppThemeFamily.usesSerifDisplay` picks the display face; body/labels are always Manrope.
- `AppThemeFamily.airyTracking` widens display/label letter-spacing.

</details>

- Role set: `displayXl, displayLarge, displayMedium, displaySmall, displayItalic, headlineLarge,
  headlineMedium, headlineSmall, titleLarge, titleMedium, titleSmall, bodyLarge, bodyMedium,
  bodySmall, labelLarge, labelMedium, labelSmall, overline, money, moneyLarge, moneyHero, caption`.
- `money*` uses tabular figures so amounts don't jitter while animating.
- Rules: everything in `sp`; never fix a text container's height (min-height only); `maxLines` +
  ellipsis on rows; test at 200% font scale.

## 3.7 Shapes and spacing

```kotlin
object Spacing { xxs=4, xs=8, sm=12, md=16, lg=20, xl=24, xxl=32, xxxl=40 }   // dp
val CardContentPadding  = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
val DenseCardPadding    = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
object Layout  { touchTarget=48, primaryControl=56, dockHeight=68,
                 dockClearance=118, topBarHeight=56, hairline=1 }
```

- Use the scale tokens instead of ad-hoc 2/3/5/6/10dp gaps: icon/tile -> text 8-12dp, card
  title -> body 4-8dp, section headings 8dp top / 4dp bottom, list sections `spacedBy(16dp)`,
  dock/tab/rail items 4dp, snackbar content gap 8dp.
- Every card uses `CardContentPadding` (or `DenseCardPadding` for compact/nested panels) so text
  and icons never sit against rounded corners or borders.
- `AppShapes` base radii `8 / 14 / 18 / 24 / 30 / 36` multiplied by the family `cornerScale`
  (min 4dp): Mono is nearly square (0.42), Porcelain crisp (0.72), Cobalt extra round (1.12).
- Named shapes: `xsShape, smShape, mdShape, lgShape, xlShape, xxlShape, pill, card, hero, control,
  field, sheet`.
- `ScreenMetrics` per width class: COMPACT `(20, 16, dockClearance)`, MEDIUM `(28, 24, 104)`,
  EXPANDED `(32, 28, 112)` - horizontal padding, top padding, bottom clearance.

## 3.8 Motion

- Tokens: `spatialEnter/Exit` (fade + slight slide/scale), `modalEnter/Exit`, spring specs
  (`dampingRatio 0.65-0.8`, `stiffness` medium), durations 180-320ms for navigation, 220ms for
  selection, 850ms for chart reveals.
- Interactions: `pressScale` (0.96, spring), `AnimatedAmount` (count-up), `SuccessBurst`
  (particles/rings after mark-paid), `ShimmerBox` (skeletons), chart reveal.
- Navigation: enter = fade 260 + slide from 1/12 width; exit = fade 180 + slide -1/18;
  popEnter/popExit mirrored. Reduced motion: pure fade 120/100.
- Rules: animate entrance once, not every scroll; never block input on animation; every animation
  checks `reducedMotion`.

## 3.9 Effects - glass, aurora, hero, noise

> **v2.3.x update:** surfaces now render through the independent **surface effect** axis
> (`AppTheme.effect`): `glass` (default), `solid`, `soft`, `tinted`, `neumorphic`, `outline`.
> `glassSurface(hazeState = null, shape, ...)` works for cards/lists too, not just chrome;
> `Glass`, `GlassCard`, `GlassDock`, `GlassTopBar`, `GlassSheet`, `GlassSnackbar`, `GlassRail`,
> `IosTopBar` and `IosTabBar` all delegate to it. Glass uses real Haze blur with translucent
> gradient tints; other effects replace blur with opaque/elevated/tinted/embossed/outlined
> treatments. `AuroraBackdrop` scales vividness per effect (`effectBoost` + `glassLift` for Glass).

**Glass** (Haze) is the default effect and is used across chrome, cards, hero moments and nested
panels:

- `Modifier.glassSurface(hazeState = null, shape, tintAlpha, blurRadius, elevation)` - effect-aware
  surface; with Haze it is blurred translucent glass with gradient tint, sheen, rim and shadow,
  and with `hazeState = null` it renders the same effect from tokens/shapes only.
- `GlassCard(hazeState, modifier, shape, contentPadding = CardContentPadding, elevation, tintAlpha, onClick,
  onClickLabel) { ColumnScope }` - for banners, dialogs, forms, preview cards, rows.
- `GlassDock(hazeState) { RowScope }`, `GlassTopBar(hazeState, title, subtitle, onBack,
  backContentDescription, actions)`, `GlassSheet(hazeState, onDismissRequest)`.
- The root `AuroraBackdrop` applies `Modifier.hazeSource(hazeState)` so Glass blurs the live aurora
  and content behind it - never a plain colour.
- `tintAlpha` starts from `tokens.glassAlpha` (0.46-0.64) and adds ~0.12-0.26 for bars/snackbars;
  Haze blur radius uses `tokens.glassBlurDp` (22-26dp) plus ~6dp on chrome.

**Aurora backdrop**:

- Root background = `tokens.background`; six aurora blobs (four original + two accent `uE`/`uF`
  orbs) drift on a 26s seamless loop.
- API 33+: AGSL `RuntimeShader` with uniforms `uSize, uTime, uBase, uA..uF, uIntensity`.
  All shader calls live in `@RequiresApi(33)` helpers; brush creation is inside a
  `Build.VERSION.SDK_INT >= 33` check so lint and old devices are safe.
- Below API 33 (or shader failure): layered radial gradients with the same colours - visually
  close, zero risk.
- `intensity = tokens.auroraIntensity * callerIntensity * effectBoost`; Glass boosts to ~1.55,
  Soft/Solid/Outline/Neumorphic settle down to ~0.45-0.78; Mono uses 0.18-0.22, Cobalt 0.58-0.70.
- Reduced motion freezes `uTime` at a fixed value.

**Hero surface**: diagonal `heroStart -> heroEnd` gradient, two large soft glow circles, a sheen
border (white 0.42 -> 0.06 -> 0.16) and the app's rounded `hero` shape. Always hosts the big number.

**Noise overlay**: very low-alpha procedural noise that kills gradient banding.

## 3.10 Component inventory

**Buttons** (`components/Buttons.kt`)
- `AppButton(label, onClick, modifier, style, icon, enabled, loading, compact)` - styles
  `PRIMARY, TONAL, OUTLINE, TEXT, DANGER`; pill shape; 52dp (40dp compact); primary uses the accent
  gradient + glow; loading swaps the label for a spinner.
- `AppIconButton(icon, contentDescription, onClick, modifier, style, enabled)` - styles
  `SOFT, GHOST, PRIMARY, DANGER, TONAL`; 44dp circular.
- `MiniActionButton(label, onClick, icon, style)`, `IconTile(icon, container, content, size)`.

**Inputs** (`components/Inputs.kt`)
- `AppTextField(value, onValueChange, label, placeholder, leadingIcon, trailingIcon, isError,
  supportingText, singleLine, minLines, enabled, keyboardOptions, visualTransformation, prefix)`.
- `AppSearchField`, `AppSegmentedControl(options, selectedIndex, onSelect)`, `AppSwitch`,
  `AppSlider`, `SwitchRow(title, subtitle, checked, onCheckedChange, icon, enabled)`,
  `InfoBanner(text, icon, container, content, actionLabel, onAction)`.

**Labels** (`components/Labels.kt`)
- `categoryLabel(category|key)`, `recurrenceLabel`, `relativeLabel(days)`, `daysLabel`,
  `itemsLabel`, `chargesLabel`, `compactCurrencyTotals(map, maxShown)`.
- `rememberDateFormatter(pattern)` / `DateFmt` / `formatDate(epochDay)` - locale-observable.
- `categoryColorPair`, `StatusPill`, `CategoryBadge`, `AppChip`, `AccentPill`,
  `UrgencyPill(item)` (due-soon = error, soon = tertiary, paused/cancelled = muted).

**Surfaces** (`components/Surfaces.kt`)
- `SectionTitle(title, overline, actionLabel, onAction)`, `AppListRow(title, subtitle, icon,
  iconContainer, iconContent, trailingText, showChevron, enabled, onClick)`.
- `BrandMark(size)`, `EmptyState(title, body, icon, actionLabel, onAction, secondaryLabel,
  onSecondary)`, `SkeletonCard`, `SkeletonList(count)`, `AppDialog(title, body, confirmLabel,
  onConfirm, onDismiss, dismissLabel, destructive, icon, extraContent)`, `Overline`.

**Charts** (`charts/Charts.kt`)
- `ForecastBucket`, `buildForecastBuckets(items, currency, days, today)` - pure, unit-tested.
- `ForecastChart(buckets, height, contentDescription, lineColor, fillColor)` - animated area+line.
- `DonutSlice`, `CategoryDonutChart(slices, strokeWidth, trackColor, contentDescription, center)`.
- `BarDatum`, `MonthlyBarsChart(bars, height, contentDescription, accent, accentEnd)`.
- `BudgetGauge(progress, strokeWidth, progressColor, progressColorEnd, trackColor,
  contentDescription, content)`.
- `PriceSparkline(points, lineColor, contentDescription)`, `CategorySpendRow(label, amountText,
  fraction, color, supporting)`.

**Icons** (`icons/AppIcons.kt`): a hand-built stroke icon set (Home, PieChart, Calendar, Settings,
Plus, Close, Check, CheckCircle, Back, Chevron*, Search, Filter, Sort, Bell, BellOff, Lock, Key,
Fingerprint, Shield, Crown, Wallet, Receipt, Scan, Share, Download, Upload, FileText,
FileSpreadsheet, Trash, Edit, Copy, Refresh, Repeat, Alarm, Clock, Hourglass, Sparkles, Sun, Moon,
Monitor, Palette, User, LogOut, Info, AlertTriangle, TrendingUp/Down, ArrowUpRight/DownRight,
Gift, Tag, Target, Zap, Globe, More, MoreVertical, Pause, Play, Circle, Droplet, Forward, Undo,
Umbrella, Coins, Eye, Logo) plus `categoryIcon(category)`.

## 3.11 Shell and navigation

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

data class DestinationSpec(
    val topLevel: Boolean,
    val hidesDock: Boolean,
    val showsAddAction: Boolean,
    val paneBehavior: PaneBehavior
)
```

- **No route-string sniffing.** The current destination is resolved with
  `NavDestination.hasRoute<T>()` / `entry.toRoute<T>()` into a typed route object, then
  `destinationSpec()` decides chrome.
- **Top-level navigation**: `popUpTo(graph.findStartDestination().id) { saveState = true };
  launchSingleTop = true; restoreState = true` - tab state survives.
- **Phone dock**: floating glass pill, 4 tabs + central add button; selected tab animates its
  tint/indicator/scale; hidden for `hidesDock` destinations and while the IME is open (compare
  `WindowInsets.ime` bottom vs navigation bar).
- **Rail** (>=600dp): floating glass rail with brand mark, tabs, add button.
- **Two-pane** (>=840dp): list-detail with **one detail source**. Selecting a row sets
  `selectedDetailId`; the pane renders `DetailScreen(inPane = true)` next to the list instead of
  pushing a duplicate `DetailRoute`. Leaving the section clears the selection.
- **Breakpoints**: `<600dp` dock, `600-840dp` rail, `>=840dp` rail + two-pane.
- **Transitions**: fade + 12-18% horizontal slide, mirrored on pop, reduced-motion fade.
- **Message host**: `SnackbarHost` with glass snackbars; `UiMessage` localised via
  `UiMessage.localized()`; undo prompts show the localized template + Undo action.
- **Deep links**: `Intent` extra `item_id` (Long). Initial intent + `onNewIntent`; consumed once via
  `onDeepLinkConsumed()`; on two-pane it selects the detail pane, otherwise navigates to
  `DetailRoute(id)`.
- **Start destination**: resolve `onboardingDone` before creating the NavHost (Onboarding vs Home).
- **Lock gate** lives above the shell in `MainActivity` (see 3.15).

## 3.12 Screens

Every screen draws on the root aurora (no own background), pads for status/navigation bars, and
leaves `Layout.dockClearance` at the bottom of scrolling content.

**Onboarding** - 3 pages (value, categories, privacy) + optional notification permission card:
brand mark + overline header, animated progress bar and spring dots, hero display type, a glass
sample-renewal card built from a localized sample item (`IconTile`, `UrgencyPill`, date), a story
card, a horizontally scrolling category strip, a privacy panel, and Next / Skip / Get started.
Completing writes `onboardingDone` then calls `onDone()` (double-tap guarded, loading state).

**Home**
- Header: display title + subtitle; share button (builds a localized share report).
- Drafts banner (plural count, opens drafts) and trials-ending banner (opens Insights).
- Spend hero: `AnimatedAmount` monthly total, summary line (year / next 30 days / active count),
  secondary-currency chips, and a budget gauge when a budget is set.
- Next-renewal strip; search field; status chips; sort chips + Agenda toggle; category chips.
- Notification-permission banner (Allow / Settings) - permission re-checked on `ON_RESUME`.
- "Spending by category" glance: donut with yearly total + top category rows.
- Agenda groups (overdue/today/next 7/next 30/later/paused/cancelled) or flat upcoming list of
  `RenewalListCard`s with Mark paid; empty and filtered-empty states; free-limit note.

**Detail**
- Glass top bar with back + category badge.
- Hero: recurrence overline, display name, animated amount, urgency pill + localized date.
- Price-summary card with sparkline when history changed.
- Info card: cost, next date + relative, started, reminder (lead + 9:00 AM), status, cancelled on,
  reason, notes, template.
- Active switch row; actions: Mark paid / Mark trial ended (+ success burst), Snooze 1/3 days,
  Mark cancelled (dialog with optional reason chips), Edit, Duplicate, Delete (confirm -> `onBack`).
- Driven by `repo.itemById(id)` Flow with skeleton while null; `inPane` reduces padding.

**Add / Edit**
- Glass top bar (title Add item / Edit item), quick-add hero with Scan receipt and templates.
- Service name + template search, category chips, recurrence chips, cost + currency picker, free
  switch, date picker, reminder lead, notes.
- Save bar pinned above the IME. Validates name/cost/date; **free-limit check happens before save**
  and emits the free-limit message, not a cost validation error. OCR loads a downscaled bitmap and
  runs the recognizer abstraction. Editing preserves clientId/updatedAt/start/cancel metadata.

**Calendar**
- Header + paused note; glass month card: swipe left/right, prev/next, Today, month total
  (`compactCurrencyTotals`), progress hint, Monday-first weekday labels, day grid with dots
  (urgent = error), legend.
- Repeats card (items firing more than once), selected-day header with total, empty-day card,
  day cards (open + mark paid), and an Insights link. Urgent semantics are localized.

**Insights**
- Forecast window chips 30/90/180/365; hero with total due, charges count, first charge, largest,
  heaviest month, plus the animated `ForecastChart` built from `buildForecastBuckets`.
- Trials ending soon (exposure total + rows with Open), Price rises (loaded on IO, total + rows),
  Saved by cancelling (annualized + reasons), Spending by category rows + next-30 line.
- Yearly donut with centre total + legend + biggest item; monthly budget gauge + 90-day forecast
  line; year-recap share button.

**Settings / Theme Studio**
- Quick-jump chips (account, premium, security, defaults, notifications, backup).
- Account card (sign in or email + demo note + sign out), Premium card (status + billing/plans).
- Security: app-lock switch, biometric availability text, PIN fallback note, PIN setup dialog
  (digits 4-8, confirm, mismatch error).
- Appearance: System/Light/Dark segmented control, 9 live two-tone theme previews (8 originals +
  Cupertino; each rendered from its own tokens, selected one shows its blurb), 11 accent swatches.
- Surface effect picker: 6 live preview cards (Glass, Solid, Soft, Tinted, Neumorphic, Outline)
  applied independently of theme/accent/mode and persisted in `ui_effect`.
- Currency picker dialog with search; default reminder lead slider; monthly budget field
  (validated, save/clear).
- Notifications + billing-detection cards (permission and listener access re-checked on resume),
  drafts shortcut.
- Backup card: export JSON, import JSON, export CSV via SAF; localized status line.
- Privacy note + premium footer.

**Auth**
- Sign in: email/password, validation, busy state, Google button only when configured, stub-mode
  banner, forgot/create links, optional back.
- Sign up: email/password/confirm, 3-segment strength meter, demo notice, back to sign in.
- Forgot: email validation, reset call, success dialog with demo vs real copy.
- Errors always go through `localizedValidationMessage` / `localizedAuthError` - never raw
  repository English.

**Lock**
- Hero brand, biometric prompt when available (activity must be a `FragmentActivity`), PIN field
  (digits, max 8, `PinHasher.verify`), attempts >= 5 shows the "too many" message, localized
  failure text, continue when no PIN and no biometric.

**Paywall**
- Display headline + body (free limit), benefit rows, premium-active card or "preparing" card,
  or plan cards (monthly/yearly, formatted price, monthly equivalent, savings vs monthly, best
  value pill, radio selection, subscribe). Restore action, billing event banner, secure note,
  trust line and terms. Purchase launches with the Activity resolved from the Compose context.

**Billing**
- Status card (premium active/inactive + explanation), Restore and Plans buttons, event banner,
  trust line. Uses `billing.event` + localized helpers (never `billing.message`).

**Drafts**
- Detected notifications as cards: source package, title/text, parsed name/amount/date, created
  age pill, Add (confirm) and Dismiss; skeleton before the first emission; empty state.

## 3.13 Localisation boundary, messages and undo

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

fun uiMessageStringRes(message: UiMessage): Int          // pure, unit-tested

object UiTextKeys {
    fun authFailureRes(message: String?): Int?             // maps repository English -> res
    fun billingEventRes(event: BillingEvent): Int
}

@Composable fun UiMessage.localized(): String
@Composable fun localizedAuthError(message: String?): String?
@Composable fun localizedBillingEvent(event: BillingEvent): String
```

- **Undo**: `UndoPrompt(kind: UndoKind { DELETED, MARKED_PAID, CANCELLED }, name, restore)`.
  The shell shows `deleted_item_message` / `marked_paid_message` / `cancelled_item_message` with an
  Undo action; `vm.undo()` restores through the repository (recording price history only for
  deletes), `vm.dismissUndo()` clears it.
- All text via `stringResource` / `pluralStringResource`; dates via a locale-observable formatter;
  money via `MoneyUtils.format`; never `Locale.getDefault()` inside composition (lint
  `NonObservableLocale`) - use the locale from `LocalConfiguration`.
- Never call `context.getString` inside composition for UI copy (lint
  `LocalContextGetResourceValueCall`); resolve with `stringResource` first and pass it into
  launchers/callbacks.
- Keep all locales key-identical. Verify with a script that diffs `<string name>` sets and plural
  counts between the base and every translation.

## 3.14 Widget and notification theming

Both surfaces resolve the same palette without Compose:

```kotlin
val mode   = settings.themeMode.first()
val theme  = settings.appThemeKey.first()
val accent = settings.accentKey.first()
val dark   = when (mode) { DARK -> true; LIGHT -> false; else -> systemNight }
val tokens = ThemeRegistry.tokens(theme, accent, dark)
```

- **Glance widget**: background/surface/ink/muted/primary/onPrimary/outline/urgent from tokens;
  header in primary, monthly total in money style, subtitle, up to 3 upcoming rows sorted by date,
  `+N more` when there are more, per-row Mark paid broadcast and a click that deep-links
  `item_id`. Whole widget opens the app. Update widgets after every item write **and** after theme,
  accent or mode changes (`updateAllWidgets` in the settings setters).
- **Notifications**: one channel with a localized name; per-item unique string tag
  (`renewal_reminder_<id>`) and a deterministic mixed 32-bit request code per action - never
  `Long.toInt()` truncation; cancel with the same tag. Title/body fully localized, accent from
  `ThemeRegistry.primaryArgb`, actions Mark paid / Snooze with localized labels and deep links.
- The worker re-reads the item from the DB and validates name/currency/date before posting, so
  stale work can never notify with old payload data.

## 3.15 Persistence and backup

**DataStore settings** (`SettingsRepository`): `theme_mode` (system/light/dark), `app_theme_key`
(9 keys: 8 originals + `cupertino`), `accent_key` (11 keys), `ui_effect` (6 surface-effect keys,
default `glass`), `currency_code`, `default_lead_days`, `monthly_budget_minor`,
`onboarding_done`, `app_lock_enabled`, `pin_hash`, `signed_in_email`, premium cache. Every setter
validates/clamps; every value is exposed as a `Flow<*>`.

**Backup** (`Backup`):

- `VERSION = 7`; `exportJson(items, settings?)` writes `{version, settings:{currencyCode,
  defaultLeadDays, themeMode, appThemeKey, accentKey, surfaceEffectKey, monthlyBudgetMinor}, items:[...]}`.
- v1-v6 import unchanged because every newer field is optional on read; older backups default
  `surfaceEffectKey` to `glass`.
- Hardened import: size cap (5 MB), item cap (5000), epoch-day range checks, name/cost/currency
  validation, duplicate skipping, notes/template length caps, control-character stripping,
  cancellation reason whitelist, settings sanitized (unknown theme/accent/effect fall back to
  defaults).
- `importJsonDetailed` returns `ImportResult(items, skipped, settings)`; importing applies settings
  through `applyBackupSettings`.
- Export/import via the Storage Access Framework; CSV export uses the same repository snapshot.

**App lock**: salted SHA-256 PIN (`PinHasher`), optional biometric prompt (requires a
`FragmentActivity`), session unlock state held in a ViewModel (rotation keeps it, process death
re-locks), re-lock after 15 s in the background via a lifecycle observer.

**Room**: version 4, `exportSchema = true`, schema JSON committed, explicit
`MIGRATION_1_2 / 2_3 / 3_4` in `ALL_MIGRATIONS`, no destructive fallback.

**WorkManager**: on-demand initialisation from `RenewalsApplication : Configuration.Provider`
(the eager `androidx.startup` initializer is removed in the manifest).

## 3.16 Performance and accessibility rules

**Performance**

- `remember` filters, groupings, reports and formatted strings keyed on their inputs.
- Stable `key` in every `LazyColumn` item; avoid nested lazies inside scrolling columns.
- Blur only on chrome; list rows are solid surfaces. Prefer `drawBehind` over extra layout nodes.
- Guard platform-only APIs with version checks / `@RequiresApi` helpers.
- Variable fonts, no bitmap scaling in the hot path; OCR decodes a downscaled bitmap (max 2400px).
- Keep `androidx.startup` initializers minimal; avoid work in `Application.onCreate`.

**Accessibility**

- 48dp minimum touch targets (`Layout.touchTarget`), 44dp icon buttons.
- `contentDescription` for every icon-only control; `null` for decorative icons next to text.
- Roles: `Role.Tab` for dock/rail entries with `selected` state, `Role.Button` for cards,
  `onClickLabel` describing the outcome; switches labelled by their row title.
- Card summaries built as sentences: name, relative date, amount (`a11y_card_summary`).
- Contrast comes from the curated palette pairs (container/content are always paired).
- Respect font scale (no fixed text heights), reduced motion, and TalkBack order.

## 3.17 Verification protocol

1. **Compile**: `./gradlew :app:compileDebugKotlin --console=plain -q` on JDK 17.
2. **Unit tests**: `./gradlew :app:testDebugUnitTest`. Existing tests must stay green; add tests
   for every new pure layer (see below).
3. **Assemble**: `./gradlew :app:assembleDebug` - catches resource, manifest and Glance issues.
4. **Lint**: `./gradlew :app:lintDebug`. Treat as failures: `NewApi`, `NonObservableLocale`,
   `LocalContextGetResourceValueCall`, `MissingTranslation`, `UnusedResources` for deleted files.
5. **Visual QA** on a phone emulator/device: onboarding, Home (empty + populated, light/dark),
   Add/Edit (IME open), Detail, Calendar, Insights, Settings + Theme Studio, Paywall, Billing,
   Auth, Drafts, Lock, widget, notification; plus the 6 surface effects x light/dark (Glass,
   Solid, Soft, Tinted, Neumorphic, Outline) and a dual-font sanity check (one universal family).
   Screenshots into `docs/screenshots/`.
6. **Adaptive QA**: tablet/foldable emulator, landscape, two-pane, rotation.
7. **Upgrade QA**: install the debug APK over the existing release app; data, theme, accent, lock,
   reminders and widget must survive.
8. **Process death**: kill the app with lock enabled -> must lock again; rotation -> must not.
9. **Only then** tick plan checkboxes and write "verified" in the log. Anything not run stays open.

- **Phone QA (2026-12-20)** - Samsung SM-F127G (Android 13 / API 33, 720x1600,
density override 320 = 360dp width, font scale 1.1): upgrade install preserved data; 9
themes x light/dark with Glass; 6 surface effects x light/dark on Cobalt Current with
DataStore `ui_effect` checked per switch; 1.3x/2.0x font scale on Home/Settings/Add-Edit/
Detail; large display size (density 280); es/hi/pt-BR Home + Surface effect section; Backup
v7 export/import round trip; reminder notification posted (channel, priority, accent colour
and actions inspected via `dumpsys notification`). Evidence: `docs/screenshots/phone_*.png`.
The phone then went offline (battery at 4% and dropped off adb around 17:45), so the
post-QA text-fit fixes below were verified on the emulator instead; phone screenshots of
screens touched by those fixes (Settings backup/notifications/budget/surface-effect tiles,
locale surface shots, 1.3x/2.0x Add/Edit/Detail/Settings) are pre-fix and need recapture when
a phone is reconnected. Phone state was restored before it went offline (empty list,
ocean/light/glass, font scale 1.1, density override 320, app locale `[]`,
`POST_NOTIFICATIONS` revoked, QA files/jobs removed); only `screen_off_timeout` (left at
1800000) and a final on-device confirmation remain unverified.
Still open: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet
two-pane, Paywall/Billing, auth/lock flows, live notification-action tap, native translation
review.

**New tests worth writing** (all pure JVM):
- Theme/accent registry: keys in sync between settings and design enums, every theme x accent x mode
  yields opaque ARGB, accent keeps surfaces, `primaryArgb` matches tokens.
- Backup: v7 round trip of settings + accent + surface effect, v6/v5/v1 payloads still import,
  hostile accent/effect sanitized to defaults, invalid epoch days rejected.
- Surface effect sync: `SurfaceEffectId` keys match `SurfaceEffectDefaults.KEYS` and
  `Backup.SURFACE_EFFECT_KEYS`; invalid effect key falls back to `glass`.
- Spacing/layout tokens: card padding uses `CardContentPadding`/`DenseCardPadding`, all explicit
  gaps use the `Spacing` scale.
- UI mapping: every `UiMessage` variant resolves to a resource; every `BillingEvent`; known auth
  failures map and unknown ones fall back.
- Notification identity: unique tag per item (no 32-bit truncation), 200 request codes distinct.
- Chart helpers: forecast buckets tile the window with no gaps and sum the occurrences.
- Sync: cancellation fields survive `RenewalItem -> RenewalItemRecord -> RenewalItem`.
- Data sanity: template keys unique, currencies unique and valid.
- Home query: text/status filters, sorts, agenda grouping total equals input size.

## 3.18 Pitfalls and lessons (real bugs found in this overhaul)

1. **WorkManager crash** - `IllegalStateException: WorkManager is not initialized properly` when a
   saved item triggered `rescheduleAll`. The manifest removed the eager initializer but the app had
   no `Configuration.Provider`. Fix: `RenewalsApplication : Application(), Configuration.Provider`
   with `workManagerConfiguration`, and `tools:node="remove"` on the initializer metadata. Test by
   saving an item, not just launching.
2. **AGSL shader lint** - `Build.VERSION.SDK_INT >= 33` around `RuntimeShader` still produced 13
   `NewApi` errors because the calls lived inside lambdas. Fix: move every platform call into
   `@RequiresApi(33)` helper functions and call them from inside the version check.
3. **Locale lint** - `Locale.getDefault()` and `context.getString()` inside composition are flagged
   (`NonObservableLocale`, `LocalContextGetResourceValueCall`) and genuinely go stale on language
   change. Resolve once with `stringResource`, take the locale from `LocalConfiguration`.
4. **NavHost overload** - `NavHost(navController: NavHostController, startDestination: Any, ...)`
   does not accept a `NavController` parameter. Type shell helpers as `NavHostController`.
5. **Wrong animation import** - `animateColorAsState` lives in `androidx.compose.animation`, not
   `androidx.compose.animation.core`; a duplicate import hides the real one.
6. **Legacy files break the build after a ViewModel rewrite** - old screens still referenced
   `billing.message`. Keep compiling in checkpoints and delete legacy files only when replacements
   are complete; a file with the same name in another package still collides in error output.
7. **Haze needs a source** - `hazeEffect` without a `hazeSource` looks like flat translucency. Attach
   the state to the root backdrop and pass it to chrome.
8. **Theme previews must be self-rendering** - render each theme card from *its own* tokens, not the
   currently active theme, or all previews look identical.
9. **Dark error/semantic banners can go muddy** - a dark green background blended with a salmon
   error becomes olive. Prefer the curated `errorContainer` derivation or a slightly stronger error
   weight; review in dark mode.
10. **String format types** - `%1$d` templates must receive ints; passing a preformatted "3 days"
    string crashes at runtime. Compose the value with the right type.
11. **Localisation drift** - four locales drift silently; keep a parity script in the loop.
12. **Long gradle runs + emulator** - full test+assemble+lint can exceed 10 minutes under emulator
    load. Run verification builds without an emulator competing for CPU, or in the background with
    no explicit timeout.
13. **Test assumptions** - write tests against the algorithm's actual contract (bucket count =
    ceil((window+1)/bucketDays), not a guessed constant).
14. **Emulator flakiness** - taps drop right after screencaps, storage can die after long runs. Use
    `uiautomator dump` bounds instead of guessing pixels; retry a tap once; restart the emulator
    rather than trusting a wedged adb transport.
15. **ICU regex rejects bare brackets/braces** - `Backup.importJsonDetailed` used
    `"items"\s*:\s*\[(.*)]\s*}` and `"settings"\s*:\s*\{([^}]*)}`. These compile on the JVM
    (so unit tests passed) but Android's ICU engine throws `PatternSyntaxException` on device,
    surfacing as "Import failed. The backup file is not valid." Fix: escape every bracket/brace
    (`\\[`, `\\]`, `\\{`, `\\}`). Treat JVM regex tests as insufficient for Android-only engines.
16. **Do not report async import success eagerly** - Settings set the "Import complete" status
    immediately after reading the file, before `importFromJson` parsed it. `importFromJson` now
    takes an `onComplete: (Boolean) -> Unit` callback and the screen sets its localized
    complete/failed status from that callback.
17. **Floating dock labels truncate on 360dp phones** - fixed 12sp labels with 8dp tab padding,
    20dp outer margin and 12dp inner dock padding clipped "Renewals/Insights/Calendar/Settings"
    to "Ren.../Insig.../Cale.../Setti..." at default 1.1x font scale. Fix: 11sp tab label,
    outer horizontal margin 12dp, compact pill padding via Spacing tokens and
    `TextAutoSize.StepBased(minFontSize = 5.5.sp, maxFontSize = 11.sp, stepSize = 0.5.sp)`
    with a dp-capped 16dp line box (`semantics(mergeDescendants = true)` keeps the full label
    for accessibility); iOS tab items get the same auto-size treatment (7-12sp). Re-verify with
    es/hi/pt-BR labels and font scale 2.0x.
18. **Validate bundled font binaries** - `.ttf` resources fetched from a URL can silently be an
    HTML error page, which degrades or falls back at runtime. Check the sfnt signature
    (`00 01 00 00`), bundle genuine OFL variable fonts, and inspect screenshots for the real
    typeface. The final APK contains real Plus Jakarta Sans variable + italic TTFs.
19. **Notification shade blocks `uiautomator dump`** - with the shade focused, dumps fail and
    screenshots can be stale. Verify posted notifications with `dumpsys notification --noredact`
    (tag/id, channel importance, colour, title/body, actions) and force WorkManager jobs with
    `cmd jobscheduler run -f <package> <jobId>`; keep the shade closed for UI automation.
20. **Fixed 15sp single-line labels/rows ellipsize at 360dp** - not effect-specific. At 360dp
    width and 1.1x+ font scale, single-line button labels, Settings action rows, surface-effect
    hints and template card titles were cut off with "...". Fixes: `AppButton` labels use
    `TextAutoSize.StepBased` (9sp -> labelLarge, 0.5sp steps, single line); Settings Backup
    actions and budget Save/Clear are stacked full-width buttons; notification/detection actions
    use `FlowRow` compact auto-sizing buttons; theme/Surface-effect grids use
    `IntrinsicSize.Min` + `fillMaxHeight()` with fully wrapping hints and auto-sized titles;
    accent swatch cells are 64dp wide with auto-sized centred labels and a shortened
    `accent_default` string in all four locales; ES/PT `custom_entry_action` shortened to
    "Entrada manual"; Add/Edit quick-add hero buttons stack at `fontScale >= 1.2f` and template
    cards allow two-line titles/meta; Detail info rows are 40/60 label/value and stack
    label-above-value at `fontScale >= 1.5f`; `GlassTopBar`/`IosTopBar` titles auto-size
    (9sp -> titleLarge) instead of truncating. Verified on emulator (API 37, 360dp) at
    1.1x/1.3x/2.0x: Settings backup/notification/budget buttons, surface-effect tiles and
    accent labels, Add/Edit quick-add and template cards, Detail info rows at 1.1x/1.3x; the
    final 2.0x Detail stacked rows and auto-sized top-bar title are compiled/linted and
    installed on the emulator but the last visual smoke check was interrupted, and all
    post-fix phone recaptures are blocked until the phone is reconnected. 2.0x is an extreme
    stress test beyond Android 13's normal max (~1.3x).
21. **Accent swaps and palette contrast are a system problem, not a per-screen problem** - tinting
    only `primary` left muted/helper text and secondary surfaces reading as an unrelated grey, and
    animated aurora blobs (saturated stops, 26s loop, radius 0.24-0.62, Glass boost 1.55 with
    0.14 lift) overwhelmed text and gave glass little contrast. Fix at the token layer: WCAG
    contrast helpers (`contrastRatio`, `ensureContrast`, `ensureContrastAll`) safen `muted`
    (>= 4.6:1) and `onHeroMuted` on every surface; `withAccent` tints ink (`onBackground`/
    `onSurface`, >= 7:1), muted, outline, `surfaceHigh`, `inset`, `onHeroMuted`, `glassBorder`,
    `shadowTint` and blends aurora stops toward accent + canvas while keeping `background`/
    `surface` untouched (required by the accent-swap test). Aurora stops mix 30-36% into the
    canvas, intensity caps at 0.46, blobs are wider (0.70-0.82) and slower (44s, half amplitude),
    accent glows at 0.52x, Glass `effectBoost` 1.12 / `glassLift` 0.05 / cap 0.62; Glass overlay
    alpha is `(tintAlpha * 0.80 dark / 0.68 light).coerceIn(0.34, 0.64)`, fallback 0.90/0.88 and
    light top sheen 0.20. Filter chips that needed horizontal scrolling were replaced with a
    token-styled `AppDropdown`/`AppToggleTile` 2x2 grid, the awkward 0-30 lead slider became a
    `LeadDaysPicker` preset row with live preview, and the single-scroll Settings screen became a
    hub with state summaries plus focused sub-pages (glass top bar + `BackHandler`). Verified by
    build/tests/lint only; device visual pass pending (emulator thrashed and went offline after
    the first install attempt, physical phone offline).

---

# 4. Make it yours - the variation matrix

> Treat the reference as a **grammar**, not a **vocabulary**. Keep the structure (tokens, families,
> glass discipline, adaptive shell, localisation boundary). Change everything a user can see and
> recognise.

## 4.1 Hard rule: overlap budget

| Layer | Keep | Must differ |
|-------|------|-------------|
| Architecture (design/screens/shell split, pure registry) | Yes | - |
| Token *model* (surfaces, accent overrides, hero fields) | Yes | Field names can stay; values change |
| Glass technique (Haze source + effect, blur only on chrome) | Yes | Intensity, tint, border, fallback style |
| Theme *families* | Concept of families | Which families, how many, how mapped |
| Palettes | Palette *structure* | Every ARGB value, hero gradients, aurora stops |
| Typography pairings | Three-role system | Typefaces and role assignment |
| Shape personality | Corner-scale parameter | Scale values, hero shape |
| Shell arrangement | Adaptive dock/rail/two-pane *idea* | Which pattern the app actually uses |
| Motion | Reduced-motion rule | Personality, durations, springs |
| Hero composition | One focal number | What the hero is and how it is composed |
| Icons | Stroke-set approach | Icon metaphors and set |
| Copy voice | Localization discipline | Theme names, blurbs, tone |

Aim for **under 40% visual overlap**. If two screenshots side by side read as "same app, recoloured",
iterate on 4.2-4.12.

## 4.2 Reseeding a palette from a brand seed

Given a brand seed colour `(H, S, L)`:

1. **Neutral temperature**. Warm brand? tint neutrals toward `H - 25` at 4-8% saturation. Cool brand?
   tint toward `H + 10`. Luxury? near-neutral with the brand only in accents.
2. **Surface ramp** (light): `background L 96-98`, `surface L 99-100`, `surfaceHigh L 93-95`,
   `inset L 91-93` - all with the neutral hue, low saturation. Dark: `background L 4-8`,
   `surface L 8-12`, `surfaceHigh L 12-16`, `inset L 6-10`.
3. **Ink**: light `L 8-12`, dark `L 92-96`, brand hue at low saturation. Muted = ink mixed 45-60%
   into background; outline = ink mixed 18-25%.
4. **Primary**: the seed nudged until it passes contrast (AA for body text, 3:1 for large).
   Light mode usually needs `L 38-45`; dark mode `L 65-75`.
5. **Primary container**: light `L 88-92` of the hue, on-container `L 22-30`; dark container
   `L 20-28`, on-container `L 88-92`.
6. **Secondary / tertiary**: rotate the hue `+35..50` and `+110..150` (or split-complement), keep
   saturation lower than primary.
7. **Hero gradient**: light `heroStart L 16-24 -> heroEnd L 38-46`; dark `L 12-18 -> L 30-38`.
   onHero = near-white with a hint of the hue; onHeroMuted = onHero mixed 25-30% into heroStart.
8. **Aurora stops**: 4 colours = brand + one analogous + one complementary + one neutral-tinted
   accent, desaturated 10-20%. Intensity: airy 0.45-0.6, editorial 0.25-0.4, mono 0.15-0.22.
9. **Category/chart ramp**: brand, secondary, tertiary, warning, rose - five hues far apart so chart
   slices are distinguishable.
10. **Semantics stay universal**: success ~145 deg, warning ~75 deg, error ~25 deg; only tweak
    lightness per mode.
11. **Verify**: every container/content pair >= 4.5:1 for body text, >= 3:1 for large text and
    icons. Accent overrides must keep the theme's background/surface contrast intact.

**Recipe examples** (all different from the reference):

| App brief | Neutral | Primary | Hero | Aurora intensity |
|-----------|---------|---------|------|------------------|
| Personal finance | cool graphite | deep emerald `#0F6B4F` | near-black -> emerald | 0.35 (calm) |
| Sleep / meditation | warm ink | dusk indigo `#5B5BD6` | indigo -> soft violet | 0.65 (dreamy) |
| Kids chores | cream | friendly orange `#F97316` | orange -> sunny yellow | 0.55 (playful) |
| Developer tool | true neutral | terminal lime `#A3E635` | charcoal -> lime | 0.18 (restrained) |
| Travel planner | sand | teal `#0D9488` | teal -> coral | 0.5 (sunny) |

## 4.3 Choosing a different family mix

Use **3-5 families** and map the app's themes to them differently from the reference. Family ideas:

- **Aurora Glass** - airy, rounded, gradient, mint/cyan auroras.
- **Electric Cobalt** - saturated, high-contrast, extra-round, blue/violet.
- **Porcelain Editorial** - serif display, crisp corners, paper texture feel.
- **Editorial Glass** - serif + soft glass, blush/cream.
- **Editorial Mono** - nearly square, mono-ish, paper/ink, one sharp accent.
- **Neo Brutalist** - thick 2dp borders, offset solid shadows, no blur, loud blocks.
- **Soft Clay** - huge radii (1.3-1.5), matte surfaces, pastel gradients, no glass.
- **Luxe Noir** - dark-first, gold/champagne accents, serif, low aurora.
- **Terminal** - monospace everywhere, hairline borders, green/amber on near-black.
- **Swiss Grid** - tight corners (0.5), strong grid, huge type, almost no decoration.
- **Native System** - platform-native conventions (grouped lists, tab bars, alerts, switches), system sans, flat surfaces, hairline separators, one system blue.

Pick families that match the product's emotional register. A meditation app should not inherit a
fintech's cobalt glass; a dev tool should not inherit a blush editorial serif.

## 4.4 Deriving the accent set

- 8-12 accents drawn from: the brand seed, one complementary, 3-4 category/domain colours, 1-2
  semantic-ish hues (amber, coral), and one monochrome/ink accent.
- Give each a **curated light and dark mode** `(primary, onPrimary, container, onContainer,
  secondary, tertiary, heroStart, heroEnd, onHero, glow)`. Never hue-rotate at runtime blindly -
  check contrast per mode.
- Name accents evocatively ("Cobalt", "Ember", "Sage"), not "Blue 2".
- Keep "Default" = the theme's native accent, always first.
- Don't reuse the reference's 11 names or values.

## 4.5 Typography alternatives

| Pairing | Display | Body | Fits |
|---------|---------|------|------|
| Editorial | Instrument Serif / Fraunces / Newsreader | Manrope / Inter / Work Sans | lifestyle, finance, wellness |
| Techno | Space Grotesk / Sora | DM Sans / Inter | SaaS, productivity |
| Playful | Bricolage / Baloo | Nunito / DM Sans | kids, social |
| Luxury | Playfair Display / Cormorant | Jost / Montserrat | fashion, travel |
| Terminal | JetBrains Mono / Space Mono | IBM Plex Sans | developer tools |
| Swiss | Archivo / Inter Tight | Inter | data-heavy tools |

Rules: 2 families max for UI (plus maybe a mono for code/numbers); body 12-16sp; tabular numbers for
money; never fix text container heights; test at 200% scale. All above are OFL - verify the licence
before bundling.

## 4.6 Shape personalities

| cornerScale | Feel | Use for |
|-------------|------|---------|
| 0.4-0.55 | Sharp editorial / terminal | dev tools, mono themes, brutalist |
| 0.65-0.8 | Crisp | finance, productivity |
| 0.9-1.05 | Soft | general apps, social |
| 1.1-1.3 | Playful / pill-heavy | wellness, kids, consumer |

Also vary the **hero shape**: fully rounded (`hero` = xxl), asymmetric (`topStart` huge, `bottomEnd`
small), cut-corner, or bordered rectangle for brutalist. Do not always use the same rounded rect.

## 4.7 Layout variants

Pick one phone pattern and one wide pattern:

- **Phone**: floating glass dock + centre add (reference) / bottom bar + FAB / top tabs +
  bottom nav / gesture-first with a radial add / drawer-based navigation / sheet-first.
- **Wide**: rail + list-detail (reference) / drawer + single pane / top tabs + side detail /
  three-pane inbox / dashboard grid.
- **Thresholds** are yours: try 600/840 (reference), 720/1000, or a single 900 breakpoint.
- **Hero placement**: top of list, sticky collapsing header, horizontal carousel, dashboard tile,
  or a full-bleed card that shrinks into the top bar on scroll.
- Match the domain: a dev tool wants density and a rail; a journal wants one calm column.

## 4.8 Motion personalities

| Personality | Durations | Springs | Extra |
|-------------|-----------|---------|-------|
| Calm | 300-450ms | damping 0.8, low stiffness | gentle fades, no parallax |
| Snappy | 120-220ms | damping 0.65, high stiffness | scale 0.94-0.97 on press |
| Playful | 250-400ms | damping 0.45-0.55, overshoot | staggered lists, bursts, confetti |

Always ship a reduced-motion path. Animate entrance once; never animate scrolling content.

## 4.9 Glass and aurora intensity by brand

| Brand feel | glassAlpha | blur | aurora intensity | Notes |
|------------|------------|------|------------------|-------|
| Airy / futuristic | 0.5-0.6 | high | 0.5-0.65 | reference Aurora |
| Editorial / warm | 0.6-0.7 | low | 0.25-0.4 | blur barely visible, paper feel |
| Bold / energetic | 0.45-0.55 | medium | 0.6-0.75 | saturated auroras |
| Minimal / mono | 0.55-0.65 | none | 0.15-0.22 | avoid blur entirely |
| Playful | 0.5-0.6 | medium | 0.5-0.6 | pastel auroras, more motion |

**Surface-effect axis (v2.3.x) for new apps:** expose effect choice separately from palette so
users can pair any feel with any theme. Suggested mapping of the six reference effects: Glass
(real blur, default for airy/futuristic brands), Solid (opaque crisp gradients, minimal brands),
Soft (gentle elevation, calm productivity), Tinted (theme-washed with primary rim, strong brand
tint), Neumorphic (dual light/shade embossing, tactile/playful), Outline (flat fill + bold ink
border + offset shadow, editorial/neo-brutalist). Scale `AuroraBackdrop` vividness per effect and
keep one universal type family if the app should feel soothing across all palettes.

## 4.10 Hero composition alternatives

- Big number + currency chips (reference).
- Ring/gauge with the number inside.
- Editorial headline + small inline stat + photo/gradient block.
- Split hero: left number, right sparkline.
- Streak/countdown hero ("Trial ends in 2 days" as the focal point).
- Dashboard grid of 4 mini stats instead of one hero.
Choose the one that answers the app's core question in one glance.

## 4.11 Copy voice and naming

- Theme names: two-word poetic ("Aurora Mint") vs single mineral ("Quartz") vs functional
  ("Paper Light"). Pick one voice and keep it.
- Blurbs: one sentence, benefit-led ("Luminous mint aurora in liquid glass").
- Accent names: materials ("Mint", "Cobalt") not colours ("Green", "Blue").
- Voice: warm/neutral/technical - match the product, and localize every string.

## 4.12 Fill this in before starting

| Decision | Reference app | Your app |
|----------|---------------|----------|
| Brand seed | mint green | `{{...}}` |
| Families (count + mix) | 5 (Aurora, Cobalt, Porcelain, Editorial Glass, Mono) | `{{...}}` |
| Theme names | Aurora Mint, Cobalt Current, Ember Clay, Alpine Glass, Solar Sand, Violet Nebula, Rosé Quartz, Mono Ink | `{{...}}` |
| Accents | 11 (mint, cyan, cobalt, violet, magenta, rose, coral, amber, lime, mono) | `{{...}}` |
| Type pairing | Instrument Serif + Bricolage Grotesque + Manrope | `{{...}}` |
| Shape scale | 0.42-1.12 across families | `{{...}}` |
| Phone shell | floating dock + centre add | `{{...}}` |
| Wide shell | rail + two-pane | `{{...}}` |
| Motion | calm/snappy mix | `{{...}}` |
| Hero | monthly spend number | `{{...}}` |
| Icon metaphor | stroke line icons | `{{...}}` |

## 4.13 Anti-copy self-check

- [ ] No palette value is reused verbatim.
- [ ] The family mix and theme names are different.
- [ ] The type pairing is different.
- [ ] The shape personality is different (corner scale and hero shape).
- [ ] The shell arrangement differs on at least one form factor.
- [ ] The motion personality is recognisably different.
- [ ] The hero answers a different question.
- [ ] Side-by-side screenshots would not be mistaken for the same app.

---

# 5. Per-app deliverables checklist

- [ ] `plan.md` master plan (append-only) with locked decisions, scope, backlog and milestones.
- [ ] `log.md` chronological build record (append-only).
- [ ] `context.md` / architecture doc updated additively.
- [ ] Design system documentation (this style of file) with the token table and theme combos.
- [ ] `docs/baseline/` before screenshots and `docs/screenshots/` after screenshots.
- [ ] Unit tests for every pure layer; existing tests green.
- [ ] CI: unit tests + lint + debug build.
- [ ] Backup version bump with backward-compatible import.
- [ ] README, QA checklist, version notes.
- [ ] Final report: verified vs open, with exact commands and counts.

---

# 6. Appendix - token field reference

**`ThemeSpec` (curated seed, per theme per mode)**

`background, surface, surfaceHigh, inset, ink, muted, outline, primary, onPrimary, primaryContainer,
onPrimaryContainer, secondary, tertiary, heroStart, heroEnd, onHero, onHeroMuted, auroraA, auroraB,
auroraC, auroraD, catTrial, catWarranty, catInsurance, catOther, chart, glassTint, glassAlpha,
glassBorder, glassHighlight, auroraIntensity`

**`AccentMode` (curated per accent per mode)**

`primary, onPrimary, container, onContainer, secondary, tertiary, heroStart, heroEnd, onHero, glow`

**`ThemeTokens` (resolved, read-only)**

- Identity: `isDark`
- Surfaces: `background, surface, surfaceHigh, inset`
- Text: `onBackground, onSurface, muted`
- Lines: `outline, outlineSoft`
- Primary: `primary, onPrimary, primaryContainer, onPrimaryContainer`
- Secondary: `secondary, onSecondary, secondaryContainer, onSecondaryContainer`
- Tertiary: `tertiary, onTertiary, tertiaryContainer, onTertiaryContainer`
- Semantic: `success, onSuccess, successContainer, onSuccessContainer, warning, onWarning,
  warningContainer, onWarningContainer, error, onError, errorContainer, onErrorContainer`
- Hero/aurora/glass: `heroStart, heroEnd, onHero, onHeroMuted, glowPrimary, glowSecondary,
  auroraA, auroraB, auroraC, auroraD, glassTint, glassBorder, glassHighlight, glassAlpha,
  glassBlurDp, auroraIntensity, scrim, shadowTint`
- Category/chart: `catSubscription, catTrial, catWarranty, catInsurance, catOther, chart`
- Helpers: `chartAt(index)`, `categoryColor(categoryKey)`

**Layout constants**

`Spacing: 4/8/12/16/20/24/32/40` · `touchTarget 48` · `primaryControl 56` · `dockHeight 68` ·
`dockClearance 118` · `topBarHeight 56` · `hairline 1` · breakpoints `600 / 840`.

**Reference file inventory (v2.3.x)**

`ui/design` 19 Kotlin files · `ui/screens` 13 files · `ui/shell` 2 files · `MainActivity` +
`RenewalsApplication` · widget + notification worker on `ThemeRegistry` · 72 unit tests · 4 locales
(550 string/plural resources each) · Room v4 with exported schema · 9 themes · 6 surface effects ·
one universal font family (Plus Jakarta Sans).

