# Idea + Implementation + Architecture — Subscription & Free-Trial Tracker

> Living planning document. Update whenever the idea, scope, or architecture changes.
> Companion files: `context.md` (all context/decisions), `log.md` (chronological build record).
> Last updated: 2026-07-26.

## Part 1 — The Idea

### Problem

Everyone with a smartphone accumulates subscriptions and free trials (streaming, music, AI tools, gyms, apps). Trials silently convert to paid charges; renewals hit cards unnoticed. The loss is small per incident but repeated, annoying, and *entirely preventable with a reminder*.

### Solution

A tracker where adding an item takes ≤10 seconds (one-tap templates for popular services), and the app warns the user **before** every trial-end/renewal: *"Spotify renews in 2 days — $11.99. Cancel if you don't want it."* A dashboard shows total monthly/yearly spend and upcoming charges.

Same engine generalises to a **renewals vault**: warranties, insurance, passport/licence, domains — anything with a date + cost + reminder.

### Why this idea won (scored during brainstorm)

Criteria: global audience, pain intensity, solo build effort, ASO competition, Play policy risk, monetization, retention hook.

| Idea | Audience | Pain | Build effort | Policy risk | Monetization | Verdict |
|---|---|---|---|---|---|---|
| **⭐ Subscription/trial tracker** | ★★★★★ | ★★★★★ | ★★★★★ (offline, no API) | ★★★★★ (no data) | ★★★★☆ | **Chosen** |
| Food/medicine expiry scanner | ★★★★☆ | ★★★☆☆ | ★★★☆☆ (barcode DB) | ★★★★☆ | ★★★☆☆ | Friction kills retention |
| Screenshot organizer | ★★★★★ | ★★★★☆ | ★★★☆☆ | ★☆☆☆☆ (photo policy) | ★★★☆☆ | Review risk |
| Medicine label reader | ★★★★☆ | ★★★★☆ | ★★★☆☆ | ★★☆☆☆ (health) | ★★☆☆☆ | Slow trust build |
| Fridge-photo recipes (AI) | ★★★★★ | ★★☆☆☆ | ★★☆☆☆ (API cost/user) | ★★★★☆ | ★★☆☆☆ | Bad unit economics |
| Unit-price comparator | ★★★☆☆ | ★★★☆☆ | ★★☆☆☆ (OCR) | ★★★★☆ | ★★☆☆☆ | Weak retention |

### Positioning

- **Versus Rocket Money:** no bank linking → global, private, zero compliance. Trade-off: manual entry (mitigated by templates + ≤10s add flow).
- **Tagline candidates:** "Never get charged again." / "Trial ends? You'll know first." / "Track every subscription. Miss no renewal."
- **ASO keywords:** subscription tracker · free trial reminder · renewal reminder · money saver.

### Monetization (freemium, no ads)

- Free tier: limited number of tracked items (limit TBD).
- Premium: unlimited items, receipt photos, advanced stats, multi-currency, (v1.1) cloud sync/restore.
- Mechanism: Play Billing Library, isolated behind a `PremiumManager` interface; free build ships clean.

## Part 2 — Implementation Plan (MVP scope)

### Core experience

1. **Home:** "You spend $X/month · Next charge in 3 days: Spotify $11.99" + upcoming renewals.
2. **Add (≤10s):** pick a template (50+ services) or custom → price, currency, next renewal/trial-end date, remind-before → Save.
3. **Reminder:** notification 2 days before (configurable) each charge/trial-end.
4. **Manage:** mark paid (rolls recurrence forward), pause, edit, delete.
5. **Stats:** monthly/yearly spend, by category, top expenses.

### In scope (v1)

- Room persistence, fully offline; categories: Subscription, Trial, Warranty, Insurance, Other renewal.
- Recurrence: weekly / monthly / yearly / custom-days; trials are one-time with an end date.
- Notifications via WorkManager; reschedule on boot/app-open; `POST_NOTIFICATIONS` permission flow.
- Currency picker (ISO codes, default from locale); Material 3 dark theme.
- JSON export/import (user-initiated file) — backup without an account.
- 3-screen onboarding; notification-permission ask placed after first item is added.

### Out of scope (v1.1+ candidates)

Bank sync · cloud sync/accounts · family sharing · receipt-photo OCR · price-increase alerts · home-screen widget · localisation beyond English.

### Build sequence

1. Living docs (`log.md`, `context.md`, this file) — **done, see log**
2. App foundation: deps (Room, Navigation, DataStore, WorkManager, ViewModel), theme, NavHost
3. Data layer: entity/DAO/DB, repository, templates, currency
4. Domain logic + unit tests (date math, roll-forward, aggregation)
5. Notifications: worker, scheduling, boot receiver, permission flow
6. UI screens: onboarding, home, list, add/edit, detail, settings (+backup)
7. Verify: unit tests, debug/release builds, airplane-mode + reboot reminder tests
8. Play launch package: icon, listing assets, privacy policy, Data Safety, closed testing (12+ testers × 14 days)

## Part 3 — Architecture

### Style

Single-module MVVM + repository pattern, offline-first. Unidirectional data flow: UI observes `StateFlow` from ViewModels; writes go through the repository.

```mermaid
flowchart TD
    UI["Compose UI (Home, List, Add/Edit, Detail, Settings)"] --> VM["ViewModels (StateFlow)"]
    VM --> REPO["Repository"]
    REPO --> DB["Room DB (RenewalItem)"]
    REPO --> DS["DataStore (settings)"]
    REPO --> SCHED["ReminderScheduler"]
    SCHED --> WM["WorkManager (ReminderWorker)"]
    WM --> NOTIF["Notification"]
    BOOT["BootReceiver"] --> SCHED
```

### Package structure (target)

```
com.app.myapplication
├── MainActivity.kt          // NavHost entry point
├── data/
│   ├── RenewalItem.kt       // Room entity
│   ├── RenewalDao.kt
│   ├── AppDatabase.kt
│   ├── RenewalRepository.kt // StateFlow exposure, writes, roll-forward
│   ├── SettingsRepository.kt// DataStore: currency, default lead days
│   └── Templates.kt         // 50+ popular services (name, category, typical price, icon key)
├── domain/
│   ├── Recurrence.kt        // WEEKLY/MONTHLY/YEARLY/CUSTOM_DAYS/ONE_TIME
│   ├── DateUtils.kt         // next-occurrence & roll-forward math (pure, unit-tested)
│   └── SpendCalculator.kt   // monthly/yearly totals, by-category (pure, unit-tested)
├── notifications/
│   ├── ReminderScheduler.kt // enqueue/cancel per-item work
│   ├── ReminderWorker.kt    // posts notification
│   └── BootReceiver.kt      // reschedule after reboot
├── premium/
│   └── PremiumManager.kt    // interface; Play Billing impl later
└── ui/
    ├── theme/               // existing Material 3 theme (extend)
    ├── onboarding/
    ├── home/                // dashboard + upcoming list
    ├── addedit/             // template picker + form
    ├── detail/
    └── settings/            // currency, lead days, backup export/import
```

### Data model — `RenewalItem`

| Field | Type | Notes |
|---|---|---|
| `id` | Long (auto) | PK |
| `name` | String | e.g. Spotify |
| `category` | Enum | SUBSCRIPTION, TRIAL, WARRANTY, INSURANCE, OTHER |
| `costMinor` | Long | Money as integer minor units (cents/paise) — never float |
| `currencyCode` | String | ISO 4217, e.g. USD, INR |
| `startDate` | LocalDate (epochDay Long) | When tracking began |
| `nextRenewalDate` | LocalDate (epochDay Long) | Trial-end or next charge date |
| `recurrence` | Enum + customDays Int? | WEEKLY / MONTHLY / YEARLY / CUSTOM_DAYS / ONE_TIME |
| `reminderLeadDays` | Int | Remind N days before (default 2) |
| `isActive` | Boolean | Paused items don't notify or count in spend |
| `notes` | String? | Free text |
| `templateKey` | String? | Popular-service template key, null = custom |

Dates stored as epoch-day Long (Room-friendly, timezone-free); converted to LocalDate in domain layer.

### Notification design

- One one-time WorkManager request per item, scheduled for (renewalDate − leadDays) at ~9:00 local time; unique work name per item id.
- BootReceiver on BOOT_COMPLETED reschedules all active items.
- Android 13+: request POST_NOTIFICATIONS contextually (after first item added). If denied → in-app banner with deep-link to Settings.
- Notification actions: Mark paid (rolls recurrence, reschedules) — handled without opening the app.
- All scheduling funnels through ReminderScheduler.

### Money & currency

- Amounts stored as minor units per item (costMinor + currencyCode).
- Dashboard totals grouped per currency in v1 (no fake FX conversion).
- Formatted via java.text.NumberFormat with the item currency.

### Backup (no account)

- Export: serialise all items to JSON via Storage Access Framework (ACTION_CREATE_DOCUMENT).
- Import: ACTION_OPEN_DOCUMENT, validate, insert. Version field in JSON.

### Testing strategy

- Unit (JVM): DateUtils (monthly/year-end/leap, roll-forward), SpendCalculator, currency conversion, JSON round-trip.
- Manual/device: reminder fires; survives kill + reboot; airplane-mode flow; permission-denied fallback.

### Risks & mitigations

| Risk | Mitigation |
|---|---|
| Manual-entry friction | One-tap templates; ≤10s add flow; smart defaults |
| Competition | Trial-trap angle + vault; no bank linking, 100% private |
| Notification permission denied | Contextual ask; in-app fallback |
| Play closed-test delay | Recruit testers in Week 3 |
| Mixed-currency totals | Per-currency grouping in v1 |

---

## Part 4 — v1.1 Architecture (Auth, Auto-Import, Validation, Features)

Decisions D1–D6 (2026-07-27, user-confirmed, applied serially): **D1** guest-first · **D2** auth-only (items local) · **D3** notification listener opt-in/draft-only · **D4** full validation+hardening · **D5** features/UI bundle · **D6** Firebase behind interface, stub now.

### New packages

```
com.app.myapplication
├── auth/
│   ├── AuthRepository.kt   // interface + FirebaseAuthRepository (lazy) + StubAuthRepository + AuthFactory
│   └── AuthManager.kt      // FirebaseAuthManager (email/password, Google credential, reset) + AuthUser/AuthResult
├── ingest/
│   ├── BillingNotificationListener.kt // NotificationListenerService -> draft insert (dedupe 10min)
│   └── NotificationAccess.kt          // isEnabled() via enabled_notification_listeners
├── ocr/
│   ├── TextRecognizer.kt   // interface recognize(Bitmap): OcrResult
│   └── MlKitTextRecognizer.kt // ML Kit bundled Latin, on-device
├── sync/                   // v1.2-ready, dormant: SyncModels, SyncMerge (LWW+tombstones), NoOpSyncEngine
└── domain/
    ├── Validation.kt       // pure validators used by forms/auth/backup/drafts
    ├── NotificationParser.kt // notification text -> ParsedDraft (pure, tested)
    ├── OcrParser.kt        // OCR lines -> OcrResult (pure, tested)
    └── PriceChange.kt      // price-history analytics (pure, tested)
```

### Auth design (D1/D2/D6)

- `AuthRepository.authState: Flow<AuthUser?>` is the single source of truth; UI never touches Firebase. `AppViewModel.authUser` stateIn(WhileSubscribed).
- **Guest-first:** null user = fully usable app. Sign-in entry points: Settings account card, (future) first sync/detection enable.
- **Stub:** salted SHA-256 in own `stub_auth` DataStore, in-memory `MutableStateFlow`, honest demo messaging (`isStub` badge in UI). **Never ship stub as real auth** — `AuthFactory` selects Firebase when `FirebaseApp` initialises (i.e. after `google-services.json` + plugin land).
- **Firebase:** BoM pinned **34.19.0** (auth 24.2.0) — newer BoMs pull Kotlin-2.4 metadata incompatible with the project's Kotlin 2.2.10. `FirebaseAuthManager()` is built lazily via `runCatching` so the app never crashes pre-configuration. Generic failure messages (no enumeration). Passwords never stored by Firebase impl.
- **Google Sign-In:** credential method exists (`signInWithGoogleCredential`); UI intentionally omitted until Firebase project + web client id exist (Credential Manager is the follow-up task).

### Auto-import design (D3)

- **Notification path:** system Settings grant → `BillingNotificationListener` → allowlist (`com.android.vending`, `com.google.android.play`, `com.android.mms`) OR strong-phrase gate → `NotificationParser` (keyword gate → template-name match → amount via symbol/ISO + separator normalisation → date ISO/slash/`d MMM yyyy`) → `detected_drafts` row (truncated title/text, 10-min dedupe). **Draft-only:** user confirms in Drafts inbox; confirm path rebuilds a `RenewalItem` through `Validation` + free-limit check. Raw notifications never leave the device.
- **OCR path:** photo picker (`GetContent`, no permission) → Bitmap decode (IO) → ML Kit → `OcrParser` (name/cost/currency/date heuristics) → **prefill** Add form; user reviews and saves through normal validation.
- Android sandbox limit (documented to user): we cannot read subscriptions inside other apps or sync banks; detection is notification-based only.

### Data model deltas

- Room **v3**: v1→v2 (`price_history` + `clientId`/`updatedAtEpochMs` defaulted columns, backfill baseline) + v2→v3 (`detected_drafts`). Real migrations; destructive fallback retained only as last resort (pre-release).
- `DetectedDraft`: id, title, text, sourcePackage, parsedName/CostMinor/CurrencyCode/EpochDay (nullable), createdAtEpochMs, status (`pending|confirmed|dismissed`).
- Backup format **v2**: +`clientId`/`updatedAtEpochMs`; v1 files still import. Import hardening: 5 MB cap, row-level Validation skips, currency coercion, lead clamp, absurd-date rejection, 5000 cap.

### Validation boundary (D4)

Every write path funnels through `domain/Validation`: Add/Edit form (inline per-field errors + input caps), auth forms, draft confirmation, backup import, parser outputs (re-validated before persistence). Money stays integer minor units; `MAX_COST_MINOR = 999_999_999`.

### Features added (D5)

- Home search + All/Active/Paused filter chips; detected-drafts entry card (`pendingDraftCount` flow).
- `StatsSection`: by-category monthly bars + next-30-days total (reuses `SpendCalculator.byCategory`).
- Snooze: `SnoozeReceiver` + notification action + Detail buttons; semantics = reschedule work (notification) / shift recorded date (Detail) — copy states this.
- Price-change row on Detail from `price_history` (`Was … now … (+%)`).

### Testing (v1.1)

- JVM: `V11BackendTest` (validation, price change, OCR parse, backup v2+v1 compat, sync merge) + `V12Test` (notification parser incl. EUR thousands + rejection cases, validation edges, hostile backup, oversized backup) → **15/15 pass**.
- Device QA: pending (emulator unavailable post-restart) — checklist in `context.md` §10. Known env gotchas recorded there (adb hang fix, icon availability, BoM/Kotlin pinning).

### v1.1 risks added

| Risk | Mitigation |
|---|---|
| Play scrutiny of notification access | Opt-in + rationale + allowlist + draft-only; honest Data Safety declaration |
| Stub mistaken for secure auth | Demo badges in UI, docs, release gate = Firebase swap |
| False-positive drafts | Keyword+allowlist gates, 10-min dedupe, confirm-before-save |
| Kotlin/Firebase version skew | BoM 34.19.0 pinned; bump Kotlin+BoM together only |

---

## Part 5 - v2.3 UI architecture (2026-12-20)

### Layers

- `ui/design/` - the design system, split into `theme/` (pure tokens and registries), `effects/` (glass, aurora backdrop, interactions), `components/` (inputs, buttons, labels, surfaces), `charts/` and `icons/`. Nothing here imports a screen.
- `ui/screens/` - one file per feature area (Home, Detail, AddEdit, Calendar, Insights, Settings, Auth, Paywall, Billing, Drafts, Onboarding, Lock) plus `RenewalCards.kt` for shared rows.
- `ui/shell/` - `Routes.kt` (typed `@Serializable` destinations + `DestinationSpec`) and `RenewalShell.kt` (NavHost, dock/rail, two-pane, snackbar/undo host). Screens never inspect route strings.
- `MainActivity` owns process-level concerns: edge-to-edge, settings collection, lock gate/re-lock, deep links.

### Token flow

`SettingsRepository` (DataStore) -> `MainActivity` -> `RenewalsTheme(themeKey, accentKey, dark)` -> `LocalAppTokens` for Compose. Non-Compose surfaces (Glance widget, notification worker) call the pure `ThemeRegistry.tokens(themeKey, accentKey, dark)` so every surface resolves the same palette without Android resources.

### Adaptive shell

- Window width breakpoints: <600dp phone dock, 600-840dp rail, >=840dp rail + list-detail.
- One detail source: on wide screens selecting a row sets a pane id and `DetailRoute` is not duplicated; on phones the same `DetailScreen` is pushed as a route.
- Top-level navigation uses `popUpTo(startDestination){saveState}` + `launchSingleTop` + `restoreState`; selection is derived from `NavDestination.hasRoute<T>()`.

### Performance & motion

- Haze blur is reserved for chrome (dock, top bars, hero banners, sheets); long lists use solid token-colored cards.
- The AGSL aurora shader is API 33+ behind `@RequiresApi` helpers with a layered radial-gradient fallback; `reducedMotion` disables spatial animation and chart reveals.

### Localization boundary

- `AppViewModel` emits `UiMessage` / `UndoPrompt` / `BillingEvent` objects; composables resolve them to string resources (`uiMessageStringRes`, `localizedAuthError`, `localizedBillingEvent`). The ViewModel never stores English UI copy.

