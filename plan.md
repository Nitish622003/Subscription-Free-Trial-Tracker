# Renewals — Full UI Overhaul & Correctness Plan

> Created: 2026-12-19
> Status: **Planned — no implementation started**
> Scope owner: this file is the single source of truth for the overhaul.

---

## 0. How this plan is maintained

- **Additive history only:** plan changes, scope additions and completed milestones are appended to Section 16 with a date. Earlier entries are never deleted or rewritten.
- **Previous logs are protected:** `log.md`, `context.md`, `idea-implementation-architecture.md`, `README.md` and `docs/UI_QA_CHECKLIST.md` are not rewritten as part of refactoring. Implementation results are appended to `log.md` chronologically at each finished milestone; existing entries stay intact.
- **UI replacement, not patching:** the existing UI layer is replaced end to end. No feature is dropped and no existing data is reset.
- **Do not ship until verified:** every milestone must compile, pass unit tests and be visually checked before it is marked done.

---

## 1. Baseline (verified before planning)

- Gradle wrapper `9.6.0`, AGP `9.5.3`, Kotlin `2.2.10`, KSP `2.3.15`.
- Compose BOM `2026.02.01` (Material3 `1.4.0`), Navigation `2.10.2`, Room `2.8.5` (DB v4), Haze `1.7.3`, Shimmer `1.3.3`, Lottie `6.7.1`, Firebase BoM `34.19.0`, Billing `9.2.1`, Glance `1.2.0`.
- `compileSdk`/`targetSdk` 37, `minSdk` 24, `applicationId` `com.nitish.renewals`, `versionCode` 2 / `versionName` 1.1.0.
- Build verified with JDK 17 from PyCharm JBR (Android Studio JBR is JDK 25 and is not used for Gradle):
  - `:app:testDebugUnitTest :app:assembleDebug` — **BUILD SUCCESSFUL**
  - **48/48 unit tests passed**, 0 failures, 0 errors, 0 skipped.
  - Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (~64.7 MB).
  - 4 deprecation warnings: `BillingManager.products`, `AddEditScreen.menuAnchor()`, `Theme.kt` status/navigation bar setters.
- `local.properties` points to `C:\Users\nitis\AppData\Local\Android\Sdk` (gitignored). Platform `android-37.0`, build-tools `36.0.0`.
- Available AVD: `Medium_Phone_API_37.0`.
- **ADB currently reports no attached device.** Phone must be reconnected with USB debugging authorized before on-device baseline/install checks. Both installed apps are kept; nothing is uninstalled.

---

## 2. Locked decisions

1. **Full root-up UI overhaul** — every screen, component, theme, navigation surface, motion pattern, widget and UI resource is replaced. Not a recolor or a layer of fixes on old layouts.
2. **All three visual directions coexist across 8 rebuilt themes:**
   - Aurora Glass (liquid glass / aurora mesh)
   - Porcelain Editorial (light-led, serif, warm)
   - Electric Cobalt (high-energy cobalt/violet)
   - plus dedicated Rose and Mono expressions.
3. **Keep 8 themes, rebuild every one.** Existing preference keys stay, so stored selections keep working.
4. **Add Accent Swap (color swap)** — an additional accent-override system persisted across app, widget and backup.
5. **External libraries allowed** — adopted only after a compatibility spike on the current Kotlin `2.2.10` / AGP `9.5.3` stack.
6. **Preserve all features and user data** — package ID stays `com.nitish.renewals`; upgrades install over the existing new app. Old app is left installed.
7. **Fix real issues as part of the work**, with data-loss/security/correctness items prioritized.
8. **No destructive DB fallback** in the final build; migrations are tested.
9. **Backup compatibility:** v1–v5 still import; new settings are added in v6.
10. **Offline-first, fail-soft behavior stays** for auth stub, billing and sync.

---

## 3. Diagnosis — why the current UI looks poor

- **Card pile instead of hierarchy:** Home, Settings and Insights stack many equal-weight cards, chips, banners and tiny uppercase labels; no focal point.
- **Themes are color filters:** all 8 map onto the same basic Material scheme without distinct surfaces, gradients, glass tint, charts, depth or typography mood.
- **Glass is barely used:** blur appears only on the bottom bar/rail; everything else is default flat Material cards with stock filled icons and default shapes.
- **No working transition system:** `AnimatedContent` wraps `NavHost` but does not drive destination rendering; `weight(1f)` is used in an invalid scope.
- **Brittle navigation:** `route.contains("Home" / "Detail" / ...)` drives tab selection, chrome visibility and two-pane detail visibility.
- **Duplicate detail rendering risk:** large screens can render `DetailRoute` in the NavHost and the side pane simultaneously.
- **Leaks and inconsistencies:** hardcoded English UI messages in `AppViewModel`, `"9:00 AM"` in Detail, `", Due soon"` in Calendar semantics, stale notification permission state, startup-only app lock.
- **Underlying defects:** destructive Room fallback, weak backup date validation, template backup rules, notification ID truncation, billing lifecycle gaps, dormant sync model drift, dead marker constants, duplicate tests, stale README count.

---

## 4. Research conclusions driving the redesign

- **One hero number + one primary action per screen**, not ten equal cards.
- **Bento rhythm:** varied tile sizes with deliberate whitespace and strong section hierarchy.
- **Glass is a highlight, not a texture:** blur only on floating chrome (dock, rail, top bar, sheets, hero overlays). Content cards remain crisp for readability and performance.
- **Typography-led premium feel:** distinct display face, clean UI sans, tabular numerals for money.
- **Motion with physics:** spring-based spatial changes, fast effects, meaningful haptics, a few memorable moments (onboarding, mark-paid, paywall selection).
- **Every state designed:** empty, loading, error, offline, cancelled, trial, free-limit reached, no search results, billing unavailable.
- **Accessibility is part of the visual system:** contrast-safe glass, 48dp targets, 200% font scale, TalkBack labels, reduced-motion behavior.

---

## 5. New design system

### 5.1 Structure

Create `ui/design/` as the new foundation; remove the old `ui/theme/` implementation after migration.

- `ui/design/theme/` — `AppThemeId`, `AppThemeFamily`, `AppColors`, `AppColorScheme`, `AccentId`, `ThemeTokens`, `Theme.kt`, `Type.kt`, `Shapes.kt`, `Motion.kt`, `Dimens.kt`.
- `ui/design/effects/` — `AuroraBackdrop`, `GlassSurface`, `GlassDock`, `GlassTopBar`, `GlassSheet`, `MeshHero`, `NoiseOverlay`, `PressScale`, `AnimatedAmount`, `SuccessBurst`.
- `ui/design/components/` — buttons, chips, inputs, segmented controls, sheets, cards, section headers, empty states, skeleton loaders, chart components, list rows, badges.
- `ui/design/icons/` — Lucide icon mapping through a single `AppIcons` object so the icon source can be swapped without touching screens.
- `ui/design/charts/` — forecast area/line, category donut, monthly bars, budget gauge, price sparkline, textual accessibility summaries.

### 5.2 Semantic tokens

Every theme defines light and dark sets for:

- background, elevated surface, glass surface, inset surface, outline, scrim
- primary, secondary, tertiary, on-colors, containers
- positive/success, warning, danger/error and containers
- category colors (subscription, trial, warranty, insurance, other)
- aurora gradient stops, accent gradient, glow colors, shadow tint
- chart ramp (5+ ordered series colors)
- glass blur radius, tint alpha, border gradient, top highlight, elevation

Components consume semantic tokens only — no raw hex values in screens.

### 5.3 Typography

- **Instrument Serif** — display/editorial headings and hero numerals for Porcelain Editorial themes.
- **Bricolage Grotesque** — display headings for Aurora Glass and Electric Cobalt themes.
- **Manrope** — UI body, labels, buttons, captions across all themes.
- **Tabular numerals** for money, dates and charts.
- Fixed type scale: display, headline, title, body, label, caption, overline; no arbitrary `sp` in screens.
- Bundle fonts as variable TTFs under `res/font/`.

### 5.4 Spacing, shape, elevation

- Spacing: 4 / 8 / 12 / 16 / 20 / 24 / 32 / 40dp; screen margin 20dp phone, 24–32dp tablet.
- Radii: 8 / 14 / 20 / 28 / 36 / full; shape personality varies by family.
- Borders: 1dp hairline with gradient highlight on glass; colored shadows, not heavy black drops.
- Minimum touch target 48dp; primary controls 52–56dp.

### 5.5 Icons

- Replace all stock Material filled icons with Lucide line icons via `AppIcons`.
- Category glyphs: bespoke simple vector marks per category.
- Onboarding/empty-state illustrations drawn in Compose (aurora orbs, glass cards), no raster assets.

---

## 6. Eight rebuilt themes + families

Existing keys preserved: `sage`, `ocean`, `clay`, `forest`, `sand`, `midnight`, `rose`, `mono`.

| Key | New identity | Family | Mood |
|---|---|---|---|
| `sage` | **Aurora Mint** | Aurora Glass | Obsidian/ivory, luminous mint-cyan, flagship liquid glass |
| `forest` | **Alpine Glass** | Aurora Glass | Deep pine, celadon, warm brass, calm glass |
| `ocean` | **Cobalt Current** | Electric Cobalt | Midnight blue, electric cobalt/azure glow |
| `midnight` | **Violet Nebula** | Electric Cobalt | Ink, violet, fuchsia glow, high contrast |
| `clay` | **Ember Clay** | Porcelain Editorial | Ivory paper, terracotta, charcoal, serif editorial |
| `sand` | **Solar Sand** | Porcelain Editorial | Bone, amber, olive-black, magazine warmth |
| `rose` | **Rosé Quartz** | Editorial Glass | Blush, rose/plum, soft glass |
| `mono` | **Mono Ink** | Editorial Mono | Monochrome, typography-led, one sharp accent |

Each theme includes:

- full light scheme and full dark scheme (independently designed, not auto-inverted)
- theme-specific display font, shape personality, gradient treatment and chart ramp
- matching Glance widget palette
- matching system bar appearance, selection and ripple colors
- updated localized theme name, blurb and swatches in all four locales (`values`, `values-es`, `values-hi`, `values-pt-rBR`)

---

## 7. Accent Swap (color swap)

- New `AccentId` enum: `default`, `mint`, `cyan`, `cobalt`, `violet`, `magenta`, `rose`, `coral`, `amber`, `lime`, `mono`.
- `default` inherits the selected theme's native accent; other accents override primary/secondary/tertiary, hero gradient, selected states, chart highlight, dock indicator, notification accent and widget accent while keeping the theme's surfaces and art direction.
- Accent tones are defined per light/dark mode to guarantee contrast; no runtime color guessing.
- New Settings row: **Theme Studio** → 8 live theme preview cards + light/dark/system selector + Accent Swap swatch row with live preview.
- Persist `accentKey` in `SettingsRepository` DataStore.
- Add to backup format **v6**; older backups load with `default`; widget reads the same value.
- Unit tests: accent persistence round-trip, backup v6 export/import, v5 import defaulting, invalid key fallback.

---

## 8. Effects & motion system

### 8.1 Effects kit

- `AuroraBackdrop`: animated mesh/aurora via AGSL `RuntimeShader` on API 33+; layered radial/linear gradients on older APIs; static when reduced motion is on or screen is not visible.
- `GlassSurface` / `GlassDock` / `GlassTopBar` / `GlassSheet`: Haze backdrop blur where a backdrop exists, layered tint, 1dp gradient specular border, inner top highlight, tinted shadow. Graceful fallback on API < 31 and low-end/permission cases.
- `NoiseOverlay`: subtle grain via tiny shader/bitmap at low alpha to prevent gradient banding.
- `MeshHero`: themed hero panel reused on Home, Detail, Paywall, Auth and Onboarding.
- `PressScale`: spring scale + haptic on press.
- `AnimatedAmount`: animated numeric transitions for money totals.
- `SuccessBurst`: Lottie/Compose success moment after mark-paid, onboarding complete and purchase success.
- `ShimmerBlock` / new skeletons for loading states.
- Bottom sheets and dialogs use glass/blur chrome, drag handle and spring dismissal.

### 8.2 Motion

- Motion tokens in `Motion.kt`: spatial springs (medium bouncy), effects springs (fast), durations and easing.
- Destination transitions: directional shared-axis slide + fade + subtle scale; vertical reveal for modal screens; predictive-back-friendly.
- Nav selection indicator morphs; FAB presses/rotates; cards lift on press; list items enter with short stagger where cheap.
- Undo bar animates in as a floating glass capsule.
- Charts animate sweep/rise on first composition; counters animate.
- System animator scale 0 / reduced motion disables ambient loops and reduces transitions to fades.

### 8.3 Haptics

- Tactile feedback on primary actions, tab changes, plan selection, confirmations and success moments only.
- No haptics on scrolling or ordinary taps.

---

## 9. App shell & navigation rewrite

- Replace `AppNav.kt` with typed routes and a destination model:
  - `topLevel: Boolean`
  - `hidesDock: Boolean`
  - `showsAddAction: Boolean`
  - `paneBehavior: PaneBehavior`
- Keep typed serializable routes (`HomeRoute`, `InsightsRoute`, `CalendarRoute`, `SettingsRoute`, `DetailRoute(id)`, `EditRoute(id)`, `AddRoute`, `OnboardingRoute`, `SignInRoute`, `SignUpRoute`, `ForgotRoute`, `DraftsRoute`, `PaywallRoute`, `BillingRoute`).
- **Phone shell:** floating glass pill bottom dock with 4 tabs + central luminous `+` action; selected tab has morphing indicator + icon/label emphasis; hidden on editors/auth/onboarding/full-screen flows and when IME is open.
- **Tablet/foldable shell:** floating glass navigation rail capsule; list–detail layout using a single detail source. Fixes duplicate detail rendering and back-stack ambiguity.
- **Adaptive sizing:** use window size classes (androidx.window / material3 adaptive), not raw `pixels / 160` math.
- Collapsing large-title headers on top-level screens, frosting into a compact glass bar on scroll.
- Edge-to-edge everywhere with correct insets for status bar, nav bar, cutout and IME.
- Top-level navigation preserves/restores state per tab; explicit singleTop + popUpTo semantics.
- Deep links (`item_id`) route to detail (or pane) once and are consumed cleanly.
- Central UI event host for snackbars/undo and resource-backed messages.
- No `route.contains(...)` checks anywhere.

---

## 10. Screen-by-screen rebuild

All screens use new tokens/components only; zero legacy layout code remains.

### 10.1 Onboarding
- 3 full-bleed editorial scenes with animated aurora/orb layers, large display headlines and live sample cards.
- Page indicator with morphing pill; swipe + button navigation.
- Notification permission page with a visual preview of a reminder; skip/allow.
- Final CTA completes onboarding; smooth page transitions.

### 10.2 Home
- Immersive aurora header with greeting/date and profile/theme quick action.
- **Hero card:** “Monthly outflow” with animated large amount, next-charge date, 30-day forecast curve and currency switcher when multiple currencies exist.
- At most one priority insight card (trials ending ≤ 7 days, budget near/over, notifications disabled, pending drafts) instead of stacked banners; tapping opens the relevant screen.
- Bento quick-stat tiles (next 7 days, trials, budget, active count).
- Upcoming list with date rail/timeline and redesigned renewal cards; agenda mode via segmented control; sticky glass search/filter chip row.
- Search collapses from header; filter/sort in a bottom sheet instead of a long chip row.
- Share moves to header overflow; drafts banner appears only when drafts exist.
- Bespoke empty state with illustration and “Add first renewal” CTA plus template shortcuts.
- All filters, categories, agenda sections (including CANCELLED distinct from PAUSED) preserved.

### 10.3 Detail
- Themed hero panel: category glyph, name, large price, due status pill, recurrence, next date.
- Primary action dock: Mark paid / Trial ended; secondary actions (snooze 1d/3d, cancel with reason, edit, duplicate) in an action row/sheet.
- Bento info cards: schedule, reminder preview (localized time, no hardcoded `9:00 AM`), started date, status, notes, template, price change sparkline.
- Cancelled state: cancellation banner, reason, savings since cancellation; active toggle rebuilt as a labeled switch row with correct callback semantics (no double-flip copy).
- Delete in overflow with confirmation dialog.
- Loading skeleton and missing-item state.

### 10.4 Add / Edit
- Full-screen editor with aurora-framed header and back/discard handling.
- Add mode: OCR receipt scan tile (with preview/loading/error/review states), horizontal template carousel.
- Form sections: What (name/category), How much (amount + currency), When (recurrence segmented control incl. custom days, date picker), Reminder (lead slider 0–30 days + live preview), Details (notes).
- Sticky glass save bar with enabled/disabled/loading states; free-limit banner when blocked.
- Inline validation using existing `Validation` keys and localized messages; no misleading error reuse.
- Proper IME actions, focus order, scroll-to-error, large font support.

### 10.5 Calendar
- Large month header with prev/next/today controls and glass month-summary card.
- Redesigned month grid: selected-day halo, charge-intensity markers, urgent badges, paused/cancelled treatment.
- Horizontal swipe between months with threshold, plus buttons; animated month content.
- Selected-day agenda below with animated content and empty-day state; month repeats summary.
- Localized semantics (no hardcoded “Due soon”); open item and mark-paid actions preserved.

### 10.6 Insights
- Window segmented control (30/90/180/365 days).
- Forecast hero chart + key stats (total, count, first charge, largest charge, heaviest month).
- Bento grid: budget guardrail gauge, category donut, monthly trend bars, price rises, trials ending soon, cancellation savings, year recap share.
- Each section has an intentional empty state; charts expose textual summaries for TalkBack.
- Share actions moved into card menus; all existing calculations and labels preserved.

### 10.7 Settings / Theme Studio
- Split the 478-line screen into section files/composables.
- Profile hero with avatar, email/guest, premium badge.
- Premium card with status and manage/upgrade CTA.
- Grouped settings rows with Lucide icons, subtitles and trailing controls in glass-tinted groups:
  - Theme Studio (8 live preview cards, mode selector, Accent Swap)
  - Notifications (permission status refreshed on resume, open settings)
  - Detection (listener status refreshed on resume, request access)
  - App lock (PIN setup dialog rebuilt, biometric availability)
  - Defaults (currency dropdown, default lead days, monthly budget with validation)
  - Data (JSON export/import, CSV export, drafts)
  - Privacy/about footer.
- All dialogs/sheets redesigned; no stock M3 defaults left unstyled.
- Section jump removed or replaced by clean scroll navigation.

### 10.8 Auth (Sign in / Sign up / Forgot password)
- Aurora backdrop + glass form panel on tablet/top on phone.
- Redesigned fields, password visibility toggle with icon + semantics, animated password-strength meter.
- Styled demo-mode notice when using stub auth; Google button custom-styled and shown only when configured.
- Busy/loading states, error banners, success dialog/sheet for reset.
- All validation and flows preserved.

### 10.9 Paywall / Billing
- Premium value hero with aurora/glass treatment and feature grid.
- Two plan cards (monthly/yearly) with selected ring, savings/best-value badge, clear price/period.
- Sticky bottom CTA; restore purchase link; billing message area.
- Dedicated states: products loading (skeleton), no products (preparing card), active premium, billing disconnected, purchase in progress, purchase error.
- Styled terms/privacy link area.
- Billing product IDs and flow preserved.

### 10.10 Drafts
- Inbox-style list with source icon, title, parsed fields as chips (name/amount/date), created label.
- Clear confirm/dismiss hierarchy; batch count header; empty state with explanation.
- Confirm still creates the same sanitized item and respects free limit.

### 10.11 Lock screen
- Full-screen themed aurora; optional blurred app snapshot behind if feasible without privacy risk.
- Custom PIN dots with spring shake on error; keypad or secure field with 48dp targets.
- Prominent biometric button when available; continue button only when neither method exists.
- Attempts feedback preserved; localized labels.
- Re-lock on background return with short grace period (not only cold start).

### 10.12 Glance widget
- Rebuilt with new theme + accent tokens (light/dark/system aware): rounded themed gradient/glass-like background.
- Header app name + monthly total; up to 3 upcoming rows with category accent dot, name, amount, localized relative date.
- Whole-widget tap opens app; row tap deep-links to detail; mark-paid action uses broadcast.
- Bespoke empty state; contrast-safe palette; explicit refresh after all repository writes.
- Widget info/preview layout updated to match.

### 10.13 Notifications
- Update notification small icon/accent/action icons to match the new language; keep existing actions and permission behavior.
- Clearer title/body formatting with category accent where supported.

---

## 11. Correctness and refactoring backlog

### P0 — Data loss, broken behavior, security

1. **Remove destructive Room fallback**
   - Remove `fallbackToDestructiveMigration(...)` from `AppDatabase`.
   - Configure Room schema export (`room.schemaLocation`), commit schema JSONs.
   - Add instrumented migration tests covering `1→2→3→4`.
2. **Backup hardening + v6**
   - Reject invalid/negative/out-of-range epoch days and impossible dates on import.
   - Validate all numeric fields and ranges consistently.
   - Backup version 6 adds `accentKey`; export includes it; import v1–v5 remains compatible.
   - Replace template `backup_rules.xml` / `data_extraction_rules.xml` with explicit policies; exclude credential/stub-auth DataStore files from cloud/device transfer.
3. **Notification correctness**
   - Remove `Long → Int` notification ID truncation; use unique notification tag per item and robust PendingIntent request codes.
   - Cancel by the same tag.
   - Boot/reschedule path cancels work for items that became inactive, then schedules active items.
   - ReminderWorker verifies item state/payload sanity before posting where feasible.
4. **Billing lifecycle**
   - Idempotent connection start; no duplicate listener registration.
   - Busy state always resolved after launch result and purchase update, including failure/edge paths.
   - Safe restore/unavailable messages; explicit reconnect or clean fail-soft on disconnect.
   - Keep premium cache fail-soft behavior; no premium loss on temporary billing outage.
5. **Two-pane and navigation defects** — eliminated by Section 9 shell rewrite.

### P1 — UX consistency, localization, state

6. **Remove hardcoded user-visible English**
   - Replace ViewModel `message: MutableStateFlow<String?>` with resource-backed UI events (`UiMessage` with `@StringRes` + args) consumed by the new host.
   - Localize `"9:00 AM"`, `", Due soon"`, Add/Edit strings and any other literal UI copy in all four locales.
7. **Refresh permission/detection status on resume**
   - Shared composable state for notification permission and notification-listener access; refresh on `ON_RESUME` across Home, Settings, Onboarding.
8. **App lock lifecycle**
   - Re-lock when app returns from background after a short grace period; lock state not only evaluated at startup.
   - Keep PIN salted SHA-256 and biometric prompt; no plaintext storage.
9. **PriceHistoryDao flow types**
   - Change multi-row `observeForItem`/`observeAll` to `Flow<List<PriceHistoryItem>>` (and aliases) with call-site updates and tests.
10. **Sync drift**
    - Add cancellation fields (`isCancelled`, `cancelledAtEpochDay`, `cancelReason`) to sync models/records and merge handling.
    - Stamp `clientId`/`updatedAtEpochMs` through one repository helper on every write/import/restore path.
    - Keep `NoOpSyncEngine` dormant; tests for round-trip and merge.
11. **OCR and listener robustness**
    - Handle bitmap rotation/EXIF orientation before recognition; avoid blocking a `Dispatchers.Default` thread unnecessarily (dedicated dispatcher).
    - Notification listener dedupe includes notification key/source package plus content window; still draft-only (never auto-saves).
12. **Widget & detail action consistency**
    - Widget refresh after every relevant write; mark-paid from widget updates DB, reminders, notifications and widget together via shared repository/use-case path where feasible.

### P2 — Cleanup and docs

13. Remove dead marker constants (`endMarker`, `*EndMarker`) and `notifications/Placeholder.kt` if unused.
14. Remove duplicate V13 backup test overlap and template `ExampleUnitTest` (replace with meaningful test if coverage needs it).
15. Remove unused `FreePremiumManager` instance in `AppViewModel`; keep `FreePremiumManager` only if still used by fallback/tests.
16. Remove redundant `toggleActive` double-flip in Detail; centralize active toggling in repository/ViewModel.
17. Fix 4 deprecation warnings: `BillingManager.products` API, `menuAnchor` overload, status/navigation bar edge-to-edge handling in `Theme.kt`.
18. Update `README.md` (test count, architecture, build instructions, JDK 17 note), `log.md` (append only), `docs/UI_QA_CHECKLIST.md` (new flows/themes/accent swap) at delivery.
19. Update CI (`.github/workflows/android-ci.yml`) to run `lintDebug` + unit tests + build and keep JDK 17.

---

## 12. Dependencies & compatibility strategy

Current stack must stay green; redesign must not get blocked by a toolchain migration.

### Phase 0 spike (try and measure)
- **Material3 1.5.0 Expressive / Compose BOM 2026.11+** requires compileSdk 37.1 and may pull newer Kotlin/Haze constraints. Only adopt if it builds cleanly on AGP 9.5.3 + Kotlin 2.2.10 with installed SDK; otherwise keep current BOM/Material3 1.4.0 and use available expressive APIs + custom components.
- **androidx.graphics:graphics-shapes** — adopt for shape morphing if compile/tests pass.
- **Lucide icons** (`compose-icons` or equivalent) — adopt if compatible; fallback: vendor the needed Lucide SVGs as Compose `ImageVector`s inside `AppIcons` (no runtime dependency risk).
- **Vico** — adopt for charts if compatible with current Compose/Kotlin; fallback: custom Canvas chart kit (already required for donut/gauge/sparkline).
- **Haze** — keep `1.7.3` if newer 2.x requires Kotlin 2.4+; build glass kit against existing Haze API.
- **Lottie** — already included; use for success/onboarding moments with locally authored JSON.
- **Manrope / Instrument Serif / Bricolage Grotesque** — OFL variable TTFs added to `res/font`.
- **Material Symbols** only as fallback icon set if Lucide cannot be adopted.

Rule: each candidate library is added one at a time, compiled and reviewed before the next. Anything that forces an unplanned Kotlin/AGP/SDK upgrade is deferred to a separate post-overhaul task.

---

## 13. Target file/refactor map (UI replacement)

### New / rewritten
- `ui/design/**` — new design system (theme, tokens, type, shape, motion, effects, icons, charts, shared components).
- `ui/shell/AppShell.kt`, `ui/shell/Navigation.kt`, `ui/shell/Destinations.kt`, `ui/shell/Dock.kt`, `ui/shell/Rail.kt`, `ui/shell/MessageHost.kt`.
- `ui/screens/onboarding/**`, `home/**`, `detail/**`, `addedit/**`, `calendar/**`, `insights/**`, `settings/**` (split sections), `auth/**`, `paywall/**`, `billing/**`, `drafts/**`, `lock/**`.
- `ui/AppViewModel.kt` — keep feature state/methods; replace raw string messages with resource-backed events; remove unused fields; add accent/theme wiring.
- `MainActivity.kt` — new edge-to-edge root, lock gate with lifecycle re-lock, deep-link plumbing.
- `widget/**` — new widget content/palette mapping.
- `res/font/*`, `res/values*/strings.xml` additions, `res/values/themes.xml`, widget XML/layouts, backup XML rules.
- `ui/design/theme/AppThemes.kt` replacement with 8 full schemes + accents (old `ui/theme/*` removed).

### Kept and modified carefully
- `domain/**` — preserve algorithms; only targeted fixes (e.g., date/OCR helpers where required) with tests.
- `data/**` — migrations/schema export, backup v6, validation hardening, sync model updates, DAO flow types, repository stamping/notification/widget hooks.
- `notifications/**` — ID/tag fix, boot cancellation, worker sanity, styling; `auth/**`, `ingest/**`, `ocr/**`, `premium/**`, `security/**` — targeted fixes listed in Section 11.
- Existing tests stay green; new tests cover new behavior.

### Removed
- Old `ui/theme/Color.kt`, `AppThemes.kt`, `Theme.kt` implementation (replaced), `PremiumSurfaces.kt`, legacy `Components.kt`, old screen files, `notifications/Placeholder.kt`.

---

## 14. Execution milestones

Each milestone ends with compile + unit tests + visual check; commit after a green pass.

- [ ] **M0 — Baseline & dependency spike**
  - Reconnect/authorize phone (or use `Medium_Phone_API_37.0` emulator for interim visual checks).
  - Capture baseline screenshots of current new app (light/dark, key screens) for before/after.
  - Test candidate libraries one at a time; record accepted/rejected list and exact versions.
  - Confirm build command works with JDK 17.
- [ ] **M1 — Foundation**
  - New tokens, 8 light/dark themes, 3 type systems, accent swap engine, shapes, motion tokens.
  - Effects kit (aurora backdrop, glass surfaces, press scale, shimmer, animated amount).
  - Icon layer, fonts, Theme Studio preview data.
  - Static preview gallery / Compose previews for tokens and components.
- [ ] **M2 — Shell & navigation**
  - Typed destinations, floating glass dock, tablet rail, adaptive list–detail, real transitions, collapsing headers, edge-to-edge, messages/undo host.
  - Deep links and back behavior verified.
- [ ] **M3 — Core flow screens**
  - Onboarding, Home, Add/Edit, Detail fully rebuilt with all states and actions.
  - Phone install + visual review.
- [ ] **M4 — Remaining screens**
  - Calendar, Insights, Settings/Theme Studio, Auth, Paywall/Billing, Drafts, Lock, Widget, notification styling.
  - Phone/tablet visual review.
- [ ] **M5 — Correctness fixes**
  - P0 items first (Room, backup v6/rules, notifications, billing, nav verified in M2).
  - P1 items (localization events, permission refresh, lock lifecycle, DAO flows, sync model, OCR/listener).
  - P2 cleanup + docs.
- [ ] **M6 — Hardening & release verification**
  - Full matrix QA, accessibility, performance, screenshot regression set.
  - Lint, unit tests, migration tests, APK install over existing app, widget/notification/lock manual checks.
  - Append results to `log.md`; update `plan.md` Section 16 and checkboxes.
  - Version bump for the new build if appropriate (`versionCode`/`versionName`), release notes.

---

## 15. Verification & definition of done

### Automated
- `./gradlew :app:testDebugUnitTest :app:assembleDebug` green on JDK 17.
- Existing 48 unit tests + new tests for: accent swap, backup v6/v5, notif ID/tag helper, notification date/payload validation, DAO flow, sync cancellation fields, UI message mapping, billing state transitions where testable.
- Instrumented migration tests `1→2→3→4` pass on device/emulator.
- `./gradlew :app:lintDebug` clean of new errors.
- Build succeeds with `release` config as far as signing permits.

### Visual/manual
- Onboarding → Home → Add (manual + OCR) → Detail → Calendar → Insights → Settings/Theme Studio → Auth stub → Paywall/Billing states → Drafts → Lock → Widget → notifications.
- All **8 themes × light/dark** reviewed in flagship screens and a full flow sweep; Accent Swap spot-checked across themes, app and widget.
- Large phone, small phone, tablet/two-pane, landscape, foldable-width.
- Font scale 200%, display size large, TalkBack on key flows, keyboard/IME on Add/Edit/Auth/Settings.
- Reduced motion / animations off; blur fallback path.
- Process death/restart: data, theme, accent, lock, reminders, widget intact.
- Data safety: backup export→import round-trip, v1–v5 import, invalid date rows rejected, migration from v4 existing install without data loss.
- Notification permission off/on, mark paid from notification/widget, snooze, boot reschedule.
- No hardcoded English visible in UI; no `route.contains(...)`; no raw hex colors in screens; no legacy screen layouts reachable.
- APK installed over `com.nitish.renewals` without uninstalling; old app untouched.

### Definition of done
Every existing feature still works; every UI surface is rebuilt in the new design system; all 8 themes and accent swap feel intentional and readable; fixes in Section 11 are implemented and tested; build/tests green; APK installed and visually reviewed on the physical phone; plan/log history updated additively.

---

## 16. Additive change log (append only)

- **2026-12-19** - Plan created. Captured locked decisions, current baseline, 8-theme design system, Accent Swap, full screen rebuild scope, correctness backlog, library strategy, milestones and verification. No source or existing docs modified.
- **2026-12-20** - Overhaul implemented end to end (see `log.md`). New design system (`ui/design`: 8 themes / 5 families, 11 accents, typography, shapes, glass + aurora effects, component and chart kits), typed shell (`ui/shell`: dock, rail, two-pane, undo host), all screens rebuilt under `ui/screens`, `MainActivity` rewritten (theme/accent wiring, lock gate + re-lock grace, deep links), widget rebuilt on `ThemeRegistry`, legacy `ui/theme` and old screen files deleted, unused fonts removed, backup v6 accent persistence, WorkManager on-demand initialization fix. Verification: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (59 tests), `:app:assembleDebug`, `:app:lintDebug` all green on JDK 17; emulator visual pass of onboarding, Home (light/dark), Insights, Calendar, Settings/Theme Studio (light/dark), Detail (dark) and Add/Edit; screenshots in `docs/screenshots/`. Still open: physical phone install/visual matrix (8 themes x light/dark), tablet two-pane, widget host and notification checks, native translation review.
- **2026-12-20** - Added a ninth theme, **Cupertino** (`cupertino`, family `SYSTEM_GLASS`), a native-system style modeled on Apple's current HIG values (system blue #0088FF light / #0091FF dark, grouped #F2F2F7/#000000 backgrounds, elevated white/#1C1C1E cells, 11 SF text styles with their tracking, 44pt bars, 51x31 switch, 270dp alert). Family-aware component variants: flat bottom tab bar with hairline + blur, centred nav bar, native alert, native switch, grouped list rows, system-sans type scale. The 8 original theme keys are untouched; `cupertino` is additive and importable from Backup v6. Verified on emulator in light and dark (Home, Settings/Theme Studio, Detail, cancel alert, tab bar, segmented control); 61 unit tests green including theme-key registry sync and backup round trip.
- **2026-12-20** - v2.3.x UI polish: universal **Plus Jakarta Sans** typography (variable + italic; generous line heights; per-theme font mixing removed) with explicit spacing scale (`Spacing` 4/8/12/16/20/24/32/40dp), uniform `CardContentPadding` (H20/V18) and `DenseCardPadding` (H16/V14), consistent icon/text gaps and generous section spacing across every screen and chrome (`GlassDock`, `GlassTopBar`, `GlassSheet`, `GlassSnackbar`, `IosTopBar`, `IosTabBar`, `GlassRail`, `AppListRow`, `SectionTitle`, `RenewalListCard`, `IosRenewalRow`, Settings, Onboarding, Auth, Add/Edit, Paywall, Drafts, Insights, Home, Calendar, Detail, Charts, Buttons/Inputs/Labels).
- **2026-12-20** - Added user-selectable **Surface effect** axis independent of palette theme: `SurfaceEffectId` (`glass` default, `solid`, `soft`, `tinted`, `neumorphic`, `outline`) persisted as `ui_effect`, localized in en/es/hi/pt-BR, selectable in Settings with live previews. `glassSurface()` branches on `AppTheme.effect` (real Haze blur + low-alpha tint gradient + luminous rim for Glass; opaque gradient for Solid; elevated shadows for Soft; theme-washed gradient + primary rim for Tinted; dual light/shade drawBehind embossing for Neumorphic; flat fill + bold ink border + offset shadow for Outline); `AuroraBackdrop` scales vividness/lift per effect; cards, dock, top bar, rail, sheet, snackbar and nested panels all honour the active effect. `RenewalsTheme` provides `LocalSurfaceEffect`; `MainActivity` collects `effectKey`. Backup bumped to **v7** with sanitized `surfaceEffectKey`, v1-v6 still import and default to `glass`. Verified: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (62 tests), `:app:assembleDebug`, `:app:lintDebug` all green; emulator visual matrix of all 6 effects x light/dark on Aurora Mint (`docs/screenshots/effect_*_home_*.png`, `surface_effect_settings_light.png`). Still open: physical-device matrix, tablet two-pane, widget/notifications, native translation review.
- **2026-12-20** - Physical-phone QA on Samsung SM-F127G (Android 13 / API 33, 720x1600, density override 320 = 360dp, font scale 1.1): upgrade install over `com.nitish.renewals` preserved data. Captured and verified 9 themes x light/dark with Glass (`phone_home_<theme>_<mode>_glass.png`), 6 surface effects x light/dark on Cobalt Current (`phone_home_ocean_*_glass.png` + `phone_effect_<effect>_home_<mode>.png`) with `ui_effect` persistence checked independently from theme/mode, Settings surface-effect picker light/dark, 1.3x/2.0x font scale, large display size (density 280), es/hi/pt-BR Home + Surface effect section, Backup v7 export/import round trip, and reminder notification posting (channel, priority, accent colour, actions via `dumpsys notification`). Phone-found fixes: escaped ICU-invalid regex brackets/braces in `Backup.importJsonDetailed` (Android rejected patterns that compiled on JVM, breaking real import); `AppViewModel.importFromJson(text, onComplete)` now drives the Settings import status instead of claiming success eagerly; non-Cupertino dock labels no longer ellipsize at 360dp (`RenewalShell.kt`: 11sp tab label, 20->12dp outer margin, compact pill padding, `TextAutoSize` 5.5-11sp with fixed 16dp line box and merged semantics; iOS tab labels auto-size 7-12sp); replaced HTML-disguised Plus Jakarta font resources with genuine variable + italic TTFs. Final verification: compileDebugKotlin, 62 unit tests, assembleDebug, lintDebug green on JDK 17. Phone returned to original empty list, ocean/light/glass, font scale 1.1, density override 320, app locale `[]`, POST_NOTIFICATIONS revoked and QA backup removed. Still open: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet two-pane, Paywall/Billing, auth/lock, live notification-action tap, native translation review.
- **2026-12-20** - Accent-aware text/contrast, calm aurora, Home dropdowns, Settings hub, reminder presets (see `log.md`). `ColorMath.kt` adds `contrastRatio`/`ensureContrast`/`ensureContrastAll`; `ThemeTokens` safens `muted`/`onHeroMuted` against every surface (>= 4.6:1), and `withAccent` tints ink/muted/outline/surfaceHigh/inset/heroMuted/aurora stops per accent while keeping `background`/`surface` unchanged. Aurora blobs widened, slowed (44s), desaturated toward canvas, intensity/boost/glow caps lowered; Glass overlay/fallback alpha raised and light sheen lowered. Home's three chip rows replaced by a 2x2 `AppDropdown`/`AppToggleTile` grid backed by a reusable token-styled dropdown primitive. `LeadDaysPicker` presets (on the day, 1, 2, 3, 5, 7, 14, 30 + legacy) replace the lead-days slider in Settings and Add/Edit with live 9:00 AM preview. `SettingsScreen` rebuilt as a hub (Account, Premium, Security, Appearance, Defaults, Notifications, Backup) navigating to focused sub-pages with glass top bars and back handling. 9 new resources per locale + rewritten `settings_summary_body` (539 strings + 9 plurals per locale). Verification: compileDebugKotlin, 62 unit tests, assembleDebug (APK 66,337,277 bytes), lintDebug green on JDK 17; visual verification of this round blocked (emulator thrashing/ANR then offline after reboot; phone offline).

- **2026-12-21** - Rework round 2 (see `log.md`): perfectly round calendar day targets; interactive forecast + donut charts; clean dock capsule; nav-inset-aware dock clearance on every list screen plus a compacted empty state; token-styled `AppDatePickerDialog` replacing the stock Material date picker; automatic Add/Edit form drafts (`FormDraft` JSON in DataStore, restore banner, debounced saves, clear on save); `OcrParser` accuracy overhaul (noise masking, receipt-aware amount scoring, real currency symbols/ISO codes, merchant/date selection); transient scan notice; reminder preview pill; one-step-bolder body/label type. Verification: compileDebugKotlin, 72 unit tests, assembleDebug and lintDebug green on JDK 17; emulator cold-booted and the APK freshly installed and launched (onboarding -> Home). Full visual matrix still open.
- **2026-12-21** - Insights fixes + Excel export (see `log.md`): full-width donut legend (no clipped/shrunk category labels); decorative handle line removed from the forecast hero; window-aware Insights subtitle; "Monthly budget" static forecast text replaced by an interactive 4-month bar chart + tappable charge list + "Set budget" action (`BudgetGuardrail.ChargeEvent`/`events()`, `MonthlyBarsChart.onBarSelected`); dependency-free `.xlsx` export (`ExcelExport`) with Summary / Renewals / Schedule / Price history sheets covering last year, current year to date, rest of this year predicted and full-year totals, plus monthly and category breakdowns; export entry points in Insights and Settings -> Backup; 5 new localized strings per locale (549 strings + 9 plurals); 82 unit tests green. Verified on the physical phone including a real exported workbook parsed with openpyxl.
- **2026-12-21** - Same-day follow-up (see `log.md`): "Next 90 days" block unified on one type scale (title/charges row, fixed-size bar labels, consistent month header and charge rows); Home category donut center bounded + auto-sized so large totals stay inside the ring; Home/Upcoming recurrence + amount meta rendered as one wrapping line so "One-time · Free" and "Monthly · £110.00" are never clipped by "Mark paid". Build, 82 tests, APK and lint green; visually verified on the physical phone.
- **2026-12-21** - Calendar dots + forecast typography (see `log.md`): calendar day number and status dot share one centred column with a reserved constant-height dot slot in a larger circular face (dots never overlap digits, no date shifts); "Next 90 days" primary lines all `titleSmall`, secondary lines all `bodySmall` muted, `labelSmall` only for chart axis labels, day/name columns share the same two-line structure so baselines align. Build, 82 tests, APK and lint green; verified on the physical phone.
- **2026-12-22** - v2.4 feature batches (see `log.md`): payment history records + generalized undo (`DELETED/MARKED_PAID/CANCELLED/PAUSED`, bulk), multi-reminders (per-item time, several lead days, `ReminderPlan` with same-day dedupe, grouped notifications with summary), encrypted scheduled local backups (Keystore AES-GCM, `RNWB1` files, retention 14, periodic worker) with restore-latest, import preview with merge/replace, bulk multi-select on Home/Calendar, custom templates, Backup v8 and Room v5. Verified on the physical phone; unit tests/APK/lint re-run at the end of the round.
- **2026-12-22** - Typography normalization (see `log.md`): one semantic role per element class app-wide (`titleSmall` for row/card titles and form group headers, `titleMedium` only for dialog options, `bodySmall` for all meta/helper text, `money` for every standalone row amount, `labelMedium` for chips/compact buttons); autosize kept only in genuinely bounded boxes with 12sp floors; consistent 4dp title-to-meta rhythm and 20dp screen edges.
- **2026-12-22** - App size compression (see `log.md`): release APK 66,375,809-byte debug build -> **6,258,248 bytes (~6.0 MiB, -90.6%)** via R8 + resource shrinking with explicit keep rules (persisted enums, WorkManager, serialization), ML Kit OCR moved to the Play Services model (removes ~39 MB of per-ABI native libs), unused Lottie/androidx.window removed, locale filtering to en/es/hi/pt-rBR, and a debug-key fallback for local release signing.
