# Subscription-Free-Trial-Tracker

**Renewals** — an offline-first Android app that warns you before free trials end and subscriptions renew, so you never get surprise-charged.

> Never get charged again for a trial you forgot about.

## What it does

- Track subscriptions, free trials, warranties, insurance and other renewals with prices, currencies and recurrence (weekly / monthly / yearly / custom).
- Get reminded before every charge (default 2 days, at 9:00 AM), with **Mark paid** and **Snooze** actions right from the notification.
- Dashboard: monthly/yearly spend per currency, next charge, spending-by-category stats, and price-change history.
- Add items in seconds: 61 popular-service templates, fully manual entry, receipt-scan (on-device ML Kit OCR) prefill, or optional billing-notification detection that drafts items for you to confirm (nothing auto-saves).
- Accounts (guest-first): email sign-in/sign-up/forgot-password behind an `AuthRepository` interface — local stub in demo mode today, Firebase Auth drops in with `google-services.json`. Items stay on-device; cloud sync is on the roadmap.
- Private by design: Room + DataStore on-device, hardened backup import/export (JSON via SAF), no ads, no bank linking.

## Design

- **Material 3 design system, fully tokenized:** one Layer 1 (`ui/theme/`) resolves every color as packed ARGB from curated per-theme seeds (`ThemeKey`, 9 themes), optional accents (`AccentKey`, 11 accents) and light/dark. All themes share one Plus Jakarta Sans type scale, a 10dp shape language and the same Material 3 component set.
- **Two surface treatments:** content is always opaque Material 3 (standard tonal surfaces + hairline outline); glass survives only as a chrome token contract (`SurfaceTreatment.GLASS_CHROME`) used by the Appearance preview. The six persisted effect keys (`glass`, `solid`, `soft`, `tinted`, `neumorphic`, `outline`) remain a backup-compatible storage contract mapped by `surfaceTreatmentFor`.
- **Adaptive shell:** one Material 3 `Scaffold` owning a compact bottom `NavigationBar`, a medium/expanded `NavigationRail`, an expanded two-pane list-detail layout, the FAB and the snackbar host; typed Navigation Compose routes, edge-to-edge insets, reduced-motion and semantic haptics.
- **Widget and reminders** resolve the same palette through `RenewalColorResolver` (no Compose), so their colors always match the app.
- **Accessibility:** 48dp touch targets, content descriptions, contrast-solved text (ink ≥ 7.2:1, muted ≥ 4.7:1 on every surface), font-scale-safe layouts, 4 locales (en / es / hi / pt-BR) with identical resource sets. Screenshots in [`docs/screenshots/`](docs/screenshots/) are from before the Material 3 rework until re-captured.

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Room (v5, real migrations) · WorkManager · DataStore · Navigation Compose (type-safe routes) · Glance widget · ML Kit Text Recognition (Play Services model) · Firebase Auth (prepared, BoM-pinned) · minSdk 24 / targetSdk 37 · core-library desugaring.

## Build & test

```bash
# Development build (debuggable, unminified)
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Shipping build (R8 code + resource shrinking, locale-filtered resources)
./gradlew :app:assembleRelease
```

`assembleRelease` writes `app/build/outputs/apk/release/app-release.apk`. It signs with the release keystore when `key.properties` exists; otherwise it falls back to the debug key so the minified APK can be sideloaded over a debug install (never publish that fallback).

35 JVM unit-test suites cover date/money/spend math, the validation layer, OCR + notification parsers, backup v1-v8 + hostile-input handling, import preview/merge, payment history + undo, reminder planning, backup encryption, surface-treatment persistence/sanitization, sync merge rules, theme/accent resolution and contrast guardrails, localization parity and the UI event mapping. Latest run: **178 tests, 0 failures**.

## Project docs

- [`theme.md`](theme.md) - portable UI overhaul brief: reusable prompt, design-system reference, colour combos and variation rules for applying it to another app
- [`UI.md`](UI.md) - UI engineering handbook: how the design was built, difficulties and root causes, what to decide at project start, and a reusable procedure for other apps
- [`plan.md`](plan.md) - master plan, milestones and additive change log
- [`log.md`](log.md) - chronological build record (every task, bug and fix)
- [`context.md`](context.md) — decisions, constraints, QA + Play Store checklist
- [`idea-implementation-architecture.md`](idea-implementation-architecture.md) — idea scoring, MVP scope, architecture

## Status

The Material 3 UI rework is source-complete: stock Material 3 components across screens, components and shell; Layer 1 token resolver with 9 themes / 11 accents / 2 treatments; widget and reminder colors through the same resolver; the legacy `ui/design/` bridge, Haze/shimmer dependencies and unused resources deleted. Static guardrails pass (zero raw hex or `Color(0x` outside Layer 1, zero hardcoded user-facing strings, zero `route.contains`, exact 4-locale string/plural parity). Final unit tests and the release build are the current gate; the post-rework device smoke test (themes/accents, treatments, font scales, locales, widget/reminder) and the remaining open items (TalkBack, tablet two-pane, billing/auth/lock flows, native translation review) are tracked in `context.md` / `docs/UI_QA_CHECKLIST.md`. Firebase project setup is still pending. Not yet on Google Play - see `context.md` §10 for the launch checklist (signing, listing assets, 12-tester × 14-day closed test).

**App size:** the minified release APK is **4,623,598 bytes (~4.4 MiB)**, SHA-256 `3ACF9C345DCB26EFFDFE6252DA4515D3D5B1C8A0F74B10DB8B12A73EED3B85FB` - 78.6% smaller than the 21,611,350-byte debug build, thanks to R8 + resource shrinking with explicit keep rules, the Play Services ML Kit OCR model (no bundled native OCR libraries), locale filters for en/es/hi/pt-rBR, and unused dependencies removed. The Step 0 pre-rework release baseline was 4,548,569 bytes, so the reworked release is +75,029 bytes (+1.65%). `assembleRelease` falls back to the debug key when `key.properties` is absent; add `key.properties` with the upload key before publishing.
