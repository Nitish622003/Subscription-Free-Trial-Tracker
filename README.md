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

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Room (v3, real migrations) · WorkManager · DataStore · Navigation Compose (type-safe routes) · ML Kit Text Recognition · Firebase Auth (prepared, BoM-pinned) · minSdk 24 / targetSdk 37 · core-library desugaring.

## Build & test

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

15 unit tests cover date/money/spend math, the validation layer, OCR + notification parsers, backup v1/v2 + hostile-input handling, and sync merge rules.

## Project docs

- [`log.md`](log.md) — chronological build record (every task, bug and fix)
- [`context.md`](context.md) — decisions, constraints, QA + Play Store checklist
- [`idea-implementation-architecture.md`](idea-implementation-architecture.md) — idea scoring, MVP scope, architecture

## Status

v1.1 code complete; on-device QA and Firebase project setup in progress. Not yet on Google Play — see `context.md` §10 for the launch checklist (signing, listing assets, 12-tester × 14-day closed test).
