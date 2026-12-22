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

- Glassmorphic design system: 9 themes across 6 visual families in light and dark (including a native-system theme with iOS-style grouped lists, tab bar, alerts and switches), plus 11 accent colors that swap the highlight across the app, widget and reminders.
- Surface effects independent of the palette: choose **Glass** (true blurred translucency over the live aurora backdrop), **Solid**, **Soft**, **Tinted**, **Neumorphic** or **Outline** in Settings — any effect pairs with any theme, accent and light/dark mode.
- Adaptive shell: floating glass dock on phones, rail + list-detail on tablets and foldables, edge-to-edge with reduced-motion support.
- Typography & spacing: one universal **Plus Jakarta Sans** family (variable + italic) with generous line heights, 4/8/12/16/20/24/32/40dp spacing tokens, uniform card insets and consistent icon/text gaps everywhere. Screenshots in [`docs/screenshots/`](docs/screenshots/).

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Haze glass effects · Room (v5, real migrations) · WorkManager · DataStore · Navigation Compose (type-safe routes) · ML Kit Text Recognition (Play Services model) · Firebase Auth (prepared, BoM-pinned) · minSdk 24 / targetSdk 37 · core-library desugaring.

## Build & test

```bash
# Development build (debuggable, unminified)
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Shipping build (R8 code + resource shrinking, locale-filtered resources)
./gradlew :app:assembleRelease
```

`assembleRelease` writes `app/build/outputs/apk/release/app-release.apk`. It signs with the release keystore when `key.properties` exists; otherwise it falls back to the debug key so the minified APK can be sideloaded over a debug install (never publish that fallback).

92 unit tests cover date/money/spend math, the validation layer, OCR + notification parsers, backup v1-v8 + hostile-input handling, import preview/merge, payment history + undo, reminder planning, backup encryption, surface-effect persistence/sanitization, sync merge rules, accent/theme tokens (including contrast-safened text and accent-tinted surfaces) and the UI event mapping.

## Project docs

- [`theme.md`](theme.md) - portable UI overhaul brief: reusable prompt, design-system reference, colour combos and variation rules for applying it to another app
- [`UI.md`](UI.md) - UI engineering handbook: how the design was built, difficulties and root causes, what to decide at project start, and a reusable procedure for other apps
- [`plan.md`](plan.md) - master plan, milestones and additive change log
- [`log.md`](log.md) - chronological build record (every task, bug and fix)
- [`context.md`](context.md) — decisions, constraints, QA + Play Store checklist
- [`idea-implementation-architecture.md`](idea-implementation-architecture.md) — idea scoring, MVP scope, architecture

## Status

v2.3 UI overhaul (9 themes, accents, universal Plus Jakarta Sans and 6 surface effects) is code-complete, emulator-verified and physical-phone QA'd on Android 13: themes, effects, 1.3x-2.0x font scale, large display size, es/hi/pt-BR, backup v7 and reminder notifications were verified, followed by text-fit fixes for 360dp phones (auto-sizing buttons and top-bar titles, stacked Backup/budget actions, wrapping effect cards, stacked quick-add at large font scales, two-line templates and Detail rows). Final build is green (`compileDebugKotlin`, 62 unit tests, `assembleDebug`, `lintDebug`) and the fixes were re-checked on the emulator. The physical phone went offline before the post-fix recaptures, so some `phone_*.png` screenshots are pre-fix and the phone's `screen_off_timeout` restore plus a final on-device check are pending. A later round added accent-aware text/contrast tokens, a calmer aurora, Home filter dropdowns, reminder preset chips with live preview, and a Settings hub with focused sub-pages; its build, 62 unit tests and lint are green (`app-debug.apk`, 66,337,277 bytes), but device visual verification is still pending because the emulator became unstable/offline and the phone remains offline. Open items: API < 31 blur fallback, reduced motion, TalkBack, widget host, tablet two-pane, billing/auth/lock device passes, live notification-action tap and native translation review; Firebase project setup is still pending. Not yet on Google Play - see `context.md` §10 for the launch checklist (signing, listing assets, 12-tester × 14-day closed test).

**App size (2026-12-22):** the minified release APK is **6,258,248 bytes (~6.0 MiB)** versus the 66.4 MB debug build (-90.6%) - R8 + resource shrinking with explicit keep rules, the Play Services ML Kit OCR model (no ~39 MB of bundled native OCR libraries), locale filters for en/es/hi/pt-rBR, and unused Lottie/androidx.window dependencies removed. `assembleRelease` falls back to the debug key when `key.properties` is absent; add `key.properties` with the upload key before publishing.
