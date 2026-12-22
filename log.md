# Build Log — Subscription & Free-Trial Tracker ("Renewals")

> Working title / app name: **Renewals** (Play Store name check still TODO before upload).
> Rule: **every task gets an entry here before the next task starts.**
> Newest entries at the bottom. Format: date → task → what was done → files → verification.

---

## 2026-07-26 — Project kickoff & idea selection

- **Task:** Brainstorm a global Play Store app solving an obvious real-life problem.
- **What was done:** Reviewed the blank Compose template project (`minSdk 24`, `targetSdk 37`, Material 3). Brainstormed and scored 6 ideas (renewal tracker, expiry tracker, screenshot organizer, medicine label reader, fridge-recipe helper, price-per-unit comparator) on audience, pain, build effort, ASO, policy risk, monetization.
- **Decision:** User approved the recommendation — **Subscription & Free-Trial Tracker** (subscription-first landing, "renewals vault" features inside the same engine). Full scoring in `idea-implementation-architecture.md`.
- **Files:** `implementation_plan.artifact.md` (planning artifact).
- **Verification:** N/A (planning).

## 2026-07-26 — Documentation system created

- **Task:** Task 1 — create the three living docs.
- **What was done:** Created `log.md` (this file), `context.md` (all context/decisions/constraints), and `idea-implementation-architecture.md` (idea + implementation + architecture planning) in the project root `D:/APP_BRAIN_STORM/`. The architecture doc was initially truncated by a file-writing glitch (see entry below) and completed in the same step.
- **Files created:** `log.md`, `context.md`, `idea-implementation-architecture.md`.
- **Verification:** Files present in project root; architecture doc completed with data model, notification design, package structure, risks.

## 2026-07-26 — App foundation (dependencies & config)

- **Task:** Task 2 — dependencies, desugaring, theme/navigation shell.
- **Versions resolved via version_lookup (latest stable at the time):** Room 2.8.5, Navigation Compose 2.10.2, DataStore 1.3.0, WorkManager 2.12.0, lifecycle-viewmodel-compose 2.11.1, coroutines 1.11.0, desugar_jdk_libs 2.1.5, material-icons-core 1.7.8 (added during UI pass).
- **KSP gotcha:** KSP `2.2.10-2.0.4` does not exist → Gradle sync failed. Correct latest stable: **KSP 2.3.15** (per version_lookup). Fixed in `gradle/libs.versions.toml`; sync then succeeded.
- **Desugaring:** `java.time.LocalDate` requires API 26+ but minSdk is 24 → enabled `isCoreLibraryDesugaringEnabled = true` + `coreLibraryDesugaring(libs.desugar.jdk.libs)` so date logic works on Android 7+.
- **Files:** `gradle/libs.versions.toml`, `app/build.gradle.kts`.
- **Verification:** `gradle_sync` success.

## 2026-07-26 — Domain layer (pure, unit-tested)

- **Task:** Task 3/4 (domain part) — recurrence enums, date math, money handling, spend aggregation.
- **`domain/Recurrence.kt`** — `Recurrence` (WEEKLY/MONTHLY/YEARLY/CUSTOM_DAYS/ONE_TIME) and `RenewalCategory` (SUBSCRIPTION/TRIAL/WARRANTY/INSURANCE/OTHER) enums with labels.
- **`domain/DateUtils.kt`** — `daysUntil`, `advance` (one period; month-end clamping via `plusMonths`), `rollForward` (bounded loop, ONE_TIME unchanged), `reminderDate` (lead days, clamped to today), `relativeLabel`.
- **`domain/MoneyUtils.kt`** — money as integer minor units; `parseToMinor` (accepts "." or "," decimals, max 2dp, rejects negatives/garbage), `minorToText`, `format` via `NumberFormat`, `defaultCurrencyCode`.
- **`domain/SpendCalculator.kt`** — `monthlyEquivalent`/`yearlyEquivalent` per recurrence, `totals()` grouped per currency (monthly/yearly/next-30-days/active count), `byCategory()`. NOTE: first write of this file was truncated mid-line by a tooling glitch (`fun totals(items: List` …); detected via compile errors and rewritten completely.
- **Verification:** covered by `DomainTest` (see Tests entry below).

## 2026-07-26 — Data layer (Room, DataStore, templates, backup)

- **`data/RenewalItem.kt`** — Room entity; dates as epochDay `Long`; `costMinor: Long` + `currencyCode`; category/recurrence enums; `startDate`/`nextRenewalDate` computed `LocalDate` getters.
- **`data/RenewalDao.kt`** — `Flow` observe-all/by-id + suspend CRUD.
- **`data/AppDatabase.kt`** — Room DB v1, enum `TypeConverters`, `fallbackToDestructiveMigration` (pre-release).
- **`data/RenewalRepository.kt`** — add/update/delete; `markPaid` (roll-forward via DateUtils then advance); `setActive` reactivation roll-forward; import/export; `rescheduleAll()`; schedules/cancels WorkManager per item.
- **`data/SettingsRepository.kt`** — DataStore Preferences: `currencyCode` (default from locale), `defaultLeadDays = 2`, `onboardingDone`.
- **`data/Templates.kt`** — 61 popular-service templates (incl. trial templates with `trialDays`) + `CURRENCIES` list. No trademarked logo assets shipped.
- **`data/Backup.kt`** — pure-Kotlin JSON export/import (v1, version field) — deliberately avoids `org.json` so it is JVM-unit-testable; tolerant parser.
- **Verification:** `BackupTest` JSON round-trip (see Tests entry).

## 2026-07-26 — Notifications (WorkManager)

- **`notifications/ReminderScheduler.kt`** — one unique one-time work per item (`reminder_<id>`), scheduled for (renewal date − lead days) at 09:00 local; cancel by name.
- **`notifications/ReminderWorker.kt`** — posts the reminder notification (channel ensured on app start via `ReminderWorker.ensureChannel` in `MainActivity`), opens the item detail via `item_id` deep link; "Mark paid" action broadcast.
- **`notifications/ActionReceivers.kt`** — `MarkPaidReceiver` (contract: copy item, `markPaid`, toast) and `BootReceiver` (`BOOT_COMPLETED` → `rescheduleAll()`).
- **`premium/PremiumManager.kt`** — `PremiumManager` interface + `FreePremiumManager` (free limit = 10 active items; paywall/Billing is a v1.1 stub).
- **Manifest:** `POST_NOTIFICATIONS` + `RECEIVE_BOOT_COMPLETED`; receivers declared; WorkManager default initializer kept.
- **Verification:** compiles; scheduling math unit-tested via `DateUtils.reminderDate` clamp test. On-device notification tap-through not yet exercised (see Verification limits).

## 2026-07-26 — UI layer (ViewModel + screens, first pass)

- **`ui/AppViewModel.kt`** — `AndroidViewModel`; `items`/`totals` as `StateFlow` (WhileSubscribed 5s); save/update/delete/markPaid/toggleActive; JSON import/export; `canAdd()` free-limit check; reschedules all reminders on init. Screens collect flows — no DB access from UI.
- **Screens (first pass, functional):** `HomeScreen` (spend summary, next-up line, upcoming list, permission banner), `AddEditScreen` (template picker + form), `DetailScreen`, `SettingsScreen` (currency, default lead, notifications, SAF backup export/import), `OnboardingScreen` (3 pages). `ui/AppNav.kt` — type-safe routes (`HomeRoute`, `SettingsRoute`, `AddRoute`, `OnboardingRoute`, `DetailRoute(id)`, `EditRoute(id)`), bottom bar + FAB, deep-link handling.
- **BUG FOUND LATER (see Runtime-crash fix entry):** type-safe navigation routes need the kotlinx-serialization plugin, which was missing — crashed at runtime on first launch. Caught only by actually running the app.

## 2026-07-26 — UI redesign pass (user: "UI MUST BE TOP PRIORITY, no AI slop")

- **Design system implemented** (no gradients, no purple, no dynamic color, no emoji):
  - **Light:** warm paper `#FAF8F4`, white surfaces, ink `#1C2420`, deep green primary `#17614A`, muted brass tertiary `#9A6A1B`, warm outlines; **Dark:** `#121613` bg / `#6FBF9B` primary.
  - `ui/theme/Color.kt` (full light/dark schemes), `Theme.kt` (static schemes, `dynamicColor=false`, shapes 6/10/14/18/24dp), `Type.kt` (refined scale, display 34sp → labelSmall 11sp, tight headline tracking).
  - **Dependency added:** `androidx.compose.material:material-icons-core:1.7.8` — real icons (Add, Home, Settings, ArrowBack, Search, Notifications, Check, DateRange) replacing text glyphs ("H"/"S"/"+").
- **Components:** flat bordered `RenewalCard` (0 elevation, 1dp outlineVariant border, 46dp category monogram tile, urgency pill — errorContainer ≤2d / tertiaryContainer ≤7d / neutral otherwise, compact tonal "Mark paid" pill, paused styling); `SectionHeader`; redesigned `EmptyState`. Previews: `RenewalCardPreviewLight/Dark`.
- **Home:** editorial spend block (big onSurface amount, per-currency divider rows, one-line "Next" strip), soft permission banner, "Upcoming" + count, 96dp FAB clearance.
- **Detail:** back icon, category pill, single grouped bordered info card, Active switch, delete via `AlertDialog`.
- **Add/Edit:** section headers, searchable template grid (selected = primary border/tint), FlowRow filter chips, read-only formatted date field opening the M3 date picker (manual `YYYY-MM-DD` typing removed), 52dp save button.
- **Settings:** grouped Defaults / Notifications / Backup sections; onboarding: eyebrow + per-page sample card + animated pill dots.
- **AppNav:** flat NavigationBar with top divider + real icons + primaryContainer indicator; rounded-square primary FAB.
- **Verification:** `:app:assembleDebug` + `:app:testDebugUnitTest` green. Compose preview renderer timed out in this environment (tooling), so visual verification was done on the emulator instead (see below).

## 2026-07-26 — 🐛 Runtime crash fix: missing serialization plugin (CRITICAL)

- **Symptom:** App deployed successfully but crashed instantly on launch; launcher stayed in focus.
- **Root cause (from logcat):** `kotlinx.serialization.SerializationException: Serializer for class 'HomeRoute' is not found` at `AppNav.kt` — type-safe Navigation Compose routes require the kotlinx-serialization compiler plugin.
- **Fix:** added `org.jetbrains.kotlin.plugin.serialization` (catalog alias `kotlin-serialization`, version = project Kotlin 2.2.10) + applied it in `app/build.gradle.kts`; added `kotlinx-serialization-json` runtime to dependencies.
- **Version pitfall:** first tried serialization **1.13.0** (latest) → its stdlib 2.4.10 broke the Kotlin 2.2.10 compiler (`Class 'kotlin.Unit' was compiled with an incompatible version`). Pinned to **1.9.0** (matches Kotlin 2.2.x) → build green. Rule recorded: serializer version must match the Kotlin compiler line.
- **Verification:** rebuild + 6/6 unit tests pass; redeployed; app now launches and renders (screenshots below). This bug is exactly why "it compiles" ≠ "it works" — always run it.

## 2026-07-26 — On-device verification (emulator-5554, Medium Phone API 37)

- **Onboarding screenshot:** warm paper background, green eyebrow "RENEWAL TRACKER", headline, sample bordered card ("M / Music Stream / Subscription · Monthly / $11.99 / 'In 2 days' brass pill / 28 Jul 2026"), paged dots, green "Get started" button. Design renders as intended — clean, flat, no template-purple.
- **Home screenshot (empty state):** "Renewals" headline + subtitle, "MONTHLY SPEND" section header, permission banner (deep-red container), centered empty state (bell icon in circle, "No reminders yet", primary CTA), bottom bar (Home selected with green indicator, Settings) + green FAB; edge-to-edge insets respected (status bar clock clear, nav bar clear).
- **Onboarding flow:** tapped "Get started" → `onboardingDone` persisted → next launch goes straight to Home. ✔
- **Fix applied from screenshot:** banner buttons ("Allow" + "Settings") overflowed off the right edge on first render (wrap-content Row in a Column measured before permissions state settled) → added `maxLines = 1` + spacer; needs one visual re-check on next run.
- **App name:** `strings.xml` `app_name` changed "My Application" → "Renewals" (launcher label).
- **Verification limits (honest):** Add-flow tap-through and an actual reminder notification firing were NOT exercised on device this session (automation taps on the emulator proved unreliable — taps occasionally hit gesture areas / app backgrounded). Code paths are unit-tested where pure (dates, money, spend, backup JSON, reminder clamp); manual QA checklist remains in `context.md` §10.

## 2026-07-26 — Tests

- `app/src/test/.../DomainTest.kt` + `BackupTest.kt` (+ template `ExampleUnitTest`):
  - DateUtils: advance (weekly/monthly/yearly month-end clamp/custom-days/ONE_TIME null), rollForward (multi-period catch-up, ONE_TIME unchanged), reminderDate clamps past → today.
  - MoneyUtils: parse valid/invalid/negative, minor↔decimal round-trip.
  - SpendCalculator: monthly-equivalent rules, per-currency totals (paused excluded), next-30-days window.
  - Backup: JSON export→import round-trip.
- **Result:** `app:testDebugUnitTest` — **6 passed, 0 failed**. Final: `app:testDebugUnitTest app:assembleDebug app:assembleRelease` all green.

## 2026-07-26 — Release readiness & handoff

- **Release build:** `assembleRelease` green (optimization/R8 config from template: packageScope androidx/kotlin/kotlinx). ⚠️ Release is **unsigned** (template has no signing config) — before Play upload: create upload keystore, add signing config, change `applicationId` from `com.app.myapplication` to the production id, and bump `versionCode` per upload.
- **Not yet done (by design — need user/Play Console):** final Play Store name & trademark/uniqueness check, app icon (still template launcher icon), feature graphic + screenshots for listing, hosted privacy policy URL, Play Console app creation, Data Safety form ("no data collected"), content rating, recruitment of **12+ closed-test testers for 14 days** (new personal-account requirement) — start Week 3, ideally NOW in parallel.
- **Architecture decisions on record:** single-module MVVM; Room offline-first; WorkManager one-time reminders at 09:00; money = integer minor units; per-currency totals (no FX in v1); backup via SAF JSON; premium isolated behind `PremiumManager` (free limit 10 active items; Billing = v1.1).
- **Next recommended steps:** 1) manual QA pass (add item → reminder fires → reboot survives → airplane-mode) using `context.md` §10 checklist; 2) visual re-check of the Home banner buttons; 3) recruit closed testers; 4) Play listing assets + privacy policy; 5) signing + production applicationId; 6) apply for production after 14-day closed test.

---

# v1.1 — Auth, Auto-Import, Validation/Security, Features (D1–D6 applied serially)

## 2026-07-27 — v1.1 decisions locked (D1–D6)

- **User questions answered honestly first:** v1.0 had no sign-in by design (offline MVP); manual entry was the only input (bank-sync infeasible: sandbox + Plaid cost/US-only); agreed validation/security/UI/features were needed.
- **D1 Guest-first** (account prompt from Settings, app usable signed-out) · **D2 Auth-only** (items stay local; Firestore sync → v1.2) · **D3 Opt-in notification listener, draft-only, on-device** · **D4 Full validation+hardening pack** · **D5 Feature/UI bundle** (search/filter, snooze, stats, drafts inbox, receipt scan) · **D6 Firebase via interface+stub now**, user creates project + drops `google-services.json` (CLI cold-download timed out in this env; user owns the account anyway).
- **Plan artifact:** `implementation_plan.artifact.md` rewritten for v1.1 (supersedes v1.0 plan).

## 2026-07-27 — v1.1 backend layer (agent 1)

- **Deps:** ML Kit text-recognition 16.0.1; Firebase BoM pinned **34.19.0** (35.3.0/auth 25.0.0 metadata is Kotlin 2.4 → incompatible with project Kotlin 2.2.10 — same lesson as serialization 1.9.0). No google-services plugin yet.
- **`domain/Validation.kt`** — pure validators (name/cost/currency/email/password/lead/custom-days) + clean* helpers; constants MAX_COST_MINOR etc.
- **Room v2:** `RenewalItem.clientId/updatedAtEpochMs` (defaulted), `price_history` table + real `MIGRATION_1_2` (backfills baseline), repository stamps identity + records price on cost change. Backup format v2 (v1 still imports).
- **`domain/OcrParser`** + `ocr/MlKitTextRecognizer` (bundled Latin, caller-supplied Bitmap, no permissions) · `domain/PriceChange` · `sync/` models + pure last-write-wins merge + `NoOpSyncEngine` (v1.2-ready, dormant) · `auth/FirebaseAuthManager` (email/password, friendly errors, Validation-gated).
- **Settings:** `syncEnabled` (default false), `signedInEmail`.
- **Verification:** 11/11 unit tests (6 v1.0 + 5 new), debug green.

## 2026-07-27 — v1.1 UI + ingest layer (agent 2, IDE crashed mid-task, finished manually)

- **`auth/AuthRepository`** — interface + `FirebaseAuthRepository` (lazy manager; `isFirebaseConfigured` via `FirebaseApp.initializeApp` probe) + `StubAuthRepository` (own `stub_auth` DataStore, salted SHA-256, never plaintext, reset simulated with honest demo messaging, Google → failure until Firebase) + `AuthFactory`. GoogleAuthProvider credential + `sendPasswordResetEmail` added to `FirebaseAuthManager`.
- **Auth UI (`ui/AuthScreens.kt`)** — SignIn/SignUp/ForgotPassword in existing design system: demo-mode banner (stub), inline Validation errors after submit, password show/hide text toggle, strength hint, busy spinners, reset AlertDialog wording differs stub vs Firebase. No Google button (needs server client-id post-Firebase; TODO logged).
- **Detection:** `ingest/BillingNotificationListener` (service in manifest, `BIND_NOTIFICATION_LISTENER_SERVICE`; allowlist prefixes + strong-phrase gate; extras BIG_TEXT/TEXT; truncate 200/500; 10-min dedupe via DAO) → pure `domain/NotificationParser` (keyword gate, template-name match, amount/currency/date extraction) → `detected_drafts` (Room **v3** real `MIGRATION_2_3`) → `ui/DraftsScreen` confirm/dismiss (confirm builds item through Validation + free-limit check in VM).
- **Snooze:** `ReminderScheduler.buildData/scheduleWithDelay` extracted; `SnoozeReceiver` (manifest) + notification "Snooze 1 day" action; Detail Snooze 1d/3d buttons (semantics: shifts recorded next date — stated in UI copy).
- **Backup hardening (D4):** 5 MB cap, per-row Validation (invalid name/cost/date skipped), currency coerced to USD when invalid, lead clamped 0–30, notes cleaned, 5000-item cap. Signature unchanged (`List<RenewalItem>`).
- **Home:** search field, All/Active/Paused chips, filtered list + "No matching items.", detected-entry card (count → Drafts), `StatsSection` (by-category bars, next-30-days).
- **Settings:** Account card (Not signed in → Sign in / email + demo badge + Sign out), Subscription detection card (system-settings deep link, Check again, review-drafts button), privacy copy corrected (no longer claims "no account").
- **Detail:** price-change row from `price_history` (Was $X, now $Y (+%)) via `loadPriceSummary`.
- **AddEdit:** per-field inline errors (name/cost/custom) via Validation on save, input caps (name 60, cost charset+len 12, custom digits, notes 500 + counter), cleaned values stored; **Scan receipt** (GetContent, no permissions) → ML Kit → prefill name/cost/currency/date for review. `PhotoCamera` icon NOT in material-icons-core → text-only button.
- **Nav:** SignIn/SignUp/Forgot/Drafts routes; bottom bar hidden on those + Add/Edit/Onboarding; guest-first start destination unchanged.
- **Files:** auth/AuthRepository.kt, ingest/BillingNotificationListener.kt, ingest/NotificationAccess.kt, domain/NotificationParser.kt, data/DetectedDraft(.kt/Dao), ui/AuthScreens.kt, ui/DraftsScreen.kt, ui/StatsSheet.kt; modified AppNav/Home/Settings/Detail/AddEdit/AppViewModel/ReminderScheduler/ActionReceivers/ReminderWorker/AppDatabase/SettingsRepository/RenewalRepository/Backup/AndroidManifest.

## 2026-07-27 — 🐛 Bugs caught & fixed during v1.1 verification

- **`StatsSheet.kt` truncation:** agent write was truncated/corrupted mid-string (the known tooling pitfall) → compile errors → file rewritten cleanly.
- **`NotificationParser` amount regex typo:** `\\s` (literal backslash-s) instead of `\s` → amounts never matched → new `V12Test` failed (`expected 1199 but was null`) → fixed; test now guards it.
- **Backup date window vs v1 fixture:** new 2000..+3650 window rejected legacy test payload (epochDay 1/2) → relaxed to absurd-only rejection (negative or >year 9999); hostile-row test still passes.
- **AddEdit OCR lambda:** `rememberCoroutineScope()` inside launcher callback (non-composable context) + missing launches import + duplicate `showTemplates` → hoisted scope/context to composable body, single state declaration.
- **IDE crash + laptop restart mid-task:** agent session died; all files were already on disk; work resumed by auditing landed files (list_files + reads) and completing only the missing wiring. `adb` hung after restart (no devices; deploy timed out) — on-device verification deferred to user manual QA (§10).

## 2026-07-27 — Tests & build (v1.1 final)

- **New `V12Test` (4 tests):** NotificationParser gate/fields (Play-style $11.99, EUR thousands `1.234,56`, random-chat rejection, keyword-no-amount draft), Validation edges (email forms, confirm mismatch, `1e5`/overflow cost, control-char name), Backup hostile import (negative cost skipped, bad currency→USD, lead clamped), oversized backup rejected.
- **Result:** `:app:testDebugUnitTest` **15 passed, 0 failed** · `:app:assembleDebug` green · `:app:assembleRelease` green (unsigned).
- **Not verified on device (honest):** no emulator after restart. §10 checklist in `context.md` now covers auth stub flow, detection grant→draft→confirm, receipt scan, snooze, search/filter, stats. Run it before closed testing; screenshot pass on auth/drafts screens still owed.
- **Firebase remaining (D6-A):** user creates project, enables Email/Password, registers app, drops `app/google-services.json`; then: add google-services plugin, `AuthFactory` auto-switches, add Google Sign-In (Credential Manager + web client id), enable password-reset emails (works automatically), update Data Safety/privacy text (email collected).

---

# v1.2 batch — Foundation, Monetization, Engagement (slices 1–3; cloud sync deferred)

> Process note (user-directed 2026-07-27): **no per-fix Gradle builds** — code the whole batch, then ONE checkpoint build at the significant turn. Followed for this batch (static IDE checks only during development).

## 2026-07-27 — Slice 1: Foundation & launch-readiness

- **Deps:** biometric 1.4.0, billingclient 9.2.1, glance-appwidget/material3 1.2.0 (catalogued; used in slices 2–3).
- **Identity:** `applicationId = com.nitish.renewals` (namespace unchanged), `versionCode 2`, `versionName 1.1.0`.
- **Signing:** conditional `release` signingConfig from root `key.properties` (gitignored) — builds unsigned until the file exists; `import java.util.Properties` needed (Kotlin DSL `java` accessor collision).
- **Icon:** template Android-bot replaced with deep-green `#0F3D2E` adaptive icon (white clock mark foreground + monochrome themed layer) by replacing drawable contents behind existing mipmap refs.
- **App lock:** `security/PinHasher` (salted SHA-256 `salt:hash`, 4–8 digit PINs), `security/AppLock` (BiometricManager availability + AndroidX BiometricPrompt — note 1.4 API: `BiometricPrompt(activity, executor, callback)` + `PromptInfo.Builder`, NOT `BiometricPrompt.Builder`), `ui/LockScreen` (biometric preferred, PIN fallback, attempt counting), `MainActivity` now `FragmentActivity` with a settings-resolving gate (no content flash). Settings → Security section: toggle + PIN-set dialog + live biometric availability text.
- **Settings keys:** `app_lock_enabled`, `pin_hash`, `premium_cached`.

## 2026-07-27 — Slice 2: Monetization (Play Billing)

- **`premium/BillingManager`** implements `PremiumManager`: products `premium_monthly` / `premium_yearly` (create in Play Console), product query, launch purchase flow, acknowledge, `queryPurchases` refresh + restore, busy/message flows, premium cached to DataStore (offline gate) and refreshed from Play. Fails soft pre-Play (empty products).
- BillingClient 8/9 API note: `queryProductDetailsAsync` callback now yields `QueryProductDetailsResult` (use `.productDetailsList`) — fixed at checkpoint.
- **Paywall (`ui/PaywallScreen`, route `PaywallRoute`):** benefits list, plan cards from live `ProductDetails` prices (or "plans being prepared" state pre-Play), Restore purchase, required auto-renew/cancel copy. Settings → Premium card routes here; free-limit copy now reflects live premium state. `canAdd()` delegates to billing (premium OR count < 10).

## 2026-07-27 — Slice 3: Engagement

- **Glance widget (`widget/RenewalWidget` + `RenewalWidgetReceiver` + `res/xml/renewal_widget_info.xml` + placeholder layout):** monthly total + next 3 renewals (urgent ≤2d in red), tap opens app, 30-min update period; repository calls `updateAllWidgets()` after add/mark-paid/snooze. Glance 1.2 notes: `ColorProvider(day, night)` required; clickable via `androidx.glance.action.clickable`.
- **Share report:** pure `domain/ShareReport.build` (monthly/yearly/next-30/category/upcoming text) → Home header **Share** text action (ACTION_SEND chooser). `Share` icon NOT in material-icons-core — text button used.
- **Localisation scaffolding:** base strings (`paywall_*`, `share_report_title`, `app_lock_*`, `widget_description`) + `values-es`, `values-pt-rBR`, `values-hi` translations. Full UI string extraction remains future work (most copy still hardcoded English by design of earlier slices).

## 2026-07-27 — Checkpoint build & tests (single build for the batch)

- First checkpoint failed on BillingClient 9 `QueryProductDetailsResult` typing → fixed (`.productDetailsList`) → green.
- **Result:** `:app:testDebugUnitTest` **17/17 passed** (15 prior + `V12BatchTest`: ShareReport summary/empty-state, PinHasher round-trip/salt/format) · `assembleDebug` + `assembleRelease` (unsigned, pre-keystore) green.
- **Still needs user/device:** keystore creation (`key.properties`), Play Console products (`premium_monthly/yearly`), widget placement test, paywall purchase test (needs Play test account/internal track), app-lock on/off + biometric enrolment check, Firebase project (D6-A) — cloud sync slice 4 deferred per user.

---

# v1.3 next batch — Google Sign-In, annual chart, widget polish, backup v3, localisation extraction

> Process (user-directed): code first, **push before building**; checkpoint build only when user says go. This entry written pre-build — build result appended after the checkpoint runs.

## 2026-07-27 — Google Sign-In (Credential Manager, googleid-version-safe)

- **Deps:** credentials + credentials-play-services-auth 1.6.0, googleid 1.2.1 (catalogued + wired; sync clean).
- **🐛 Build failure found at previous checkpoint:** `googleid 1.2.1` ships Kotlin metadata 2.4 — unreadable by project Kotlin 2.2.10 (`compiled with an incompatible version of Kotlin... can read versions up to 2.3.0`). Same class of problem as serialization 1.13.0 / Firebase BoM 35.x.
- **Fix (no Kotlin upgrade):** `auth/GoogleSignIn.kt` rewritten to avoid compile-time googleid references: request built via `GetCustomCredentialOption` (type = googleid engine class name) through play-services-auth provider; token extracted from credential Bundle (known keys, then JWT-shape scan). Retries authorized→all accounts on no-credential. Button visibility gated by `canUseGoogle` = Firebase configured AND `BuildConfig.GOOGLE_WEB_CLIENT_ID` non-blank (new BuildConfig field, default empty → button hidden today). User still must: create Firebase project, enable Google provider, add `google-services.json`, set the web client id. On Kotlin 2.4 upgrade, swap to typed `GetGoogleIdOption`/`GoogleIdTokenCredential.createFrom`.
- `BuildConfig` generation enabled in buildFeatures.

## 2026-07-27 — Annual report chart + widget polish

- `domain/AnnualReport` (pure, per-currency yearly-by-category + top item) + `ui/StatsChart` (Canvas donut + legend, no chart library), embedded under Home stats.
- Widget: row dividers in design-system outline colour; sizes/colours unchanged otherwise.

## 2026-07-27 — Backup hardening round 3 (format v3)

- `Backup.VERSION = 3`: export stamps `exportedAtEpochMs`; `importJsonDetailed` returns `ImportResult(items, skipped)` (legacy `importJson` kept for callers/tests); name-length cap 120 pre-validation, duplicate (name|cost|date|currency) rows skipped+counted, `MAX_IMPORT_ITEMS = 5000` enforced during parse, `MAX_IMPORT_CHARS` named constant. VM import message now reports skipped count.
- v1/v2 files still import (new fields optional) — covered by tests.

## 2026-07-27 — Localisation extraction (scaffolding → real strings)

- Base `values/strings.xml` expanded (~60 keys: widget, paywall, share, app-lock, lock settings, premium settings, auth basics) and used via `stringResource` in LockScreen, PaywallScreen, Settings (Premium/Security/footer), Home share action. `values-es`, `values-pt-rBR`, `values-hi` seeded with full key parity (English fallbacks until translated — proper translations welcome as follow-up; lint parity satisfied).
- Remaining hardcoded copy (Home/AddEdit/Detail/Drafts bodies) intentionally untouched this batch — extract incrementally to keep diffs reviewable.

## 2026-07-27 — Tests (written, NOT yet run — build deferred by user)

- `V13NextBatchTest`: backup v3 dedupe/report/export stamp + legacy compat; `GoogleSignIn.looksLikeJwt` shape checks. (Bundle extraction test needs Robolectric — not added; add dep only with user approval.)
- **Checkpoint build pending user go-ahead** (previous failure was googleid metadata; fix above is static-analysis clean).

---

# v1.4 productivity batch — agenda/filters, duplicate, theme mode, CSV, widget deep links

> User direction (2026-07-27): “keep pushing feature for now then we will check the build thing later.” No Gradle build/test run for this batch; static IDE diagnostics only.

## 2026-07-27 — Home agenda, filters, and sorting

- Added pure `domain/HomeAgenda` + `HomeQuery` (text/status/category/sort, injectable `today`). Agenda groups: Overdue, Today, Next 7 days, Next 30 days, Later, Paused. Flat list retains date/name/cost ordering; agenda mode is date-only by design.
- Home now exposes status chips, sort chips, Agenda toggle, and a single-select category chip row; result count reflects filtered items.

## 2026-07-27 — Duplicate item

- Repository `duplicate()` creates a fresh row/identity (`id=0`, new clientId/timestamp via `add()`), bounds the copied name to `Validation.MAX_NAME_LEN`, schedules reminders, refreshes widgets, and records initial price history. ViewModel enforces the same premium/free gate as `canAdd()` and can navigate to the new detail.

## 2026-07-27 — Manual theme mode

- Settings key `theme_mode` (`system`/`light`/`dark`) persisted in DataStore with allowlist sanitisation. `MainActivity` resolves stored mode before applying `MyApplicationTheme`; Settings → Defaults → Appearance uses the same design-system chips.

## 2026-07-27 — CSV export + import identity hygiene

- Added pure `domain/CsvExport` (RFC-style quoting, plain decimal amounts, formula-prefix guard for `= @ + -`, CRLF rows) and Settings → Backup → Export CSV via SAF `CreateDocument("text/csv")`.
- Backup import now strips imported clientId/timestamp before `add()` stamps fresh sync identity, preventing duplicate clientIds across devices/imports.

## 2026-07-27 — Widget polish and refresh coverage

- Widget rows now carry item ids and each row deep-links to `MainActivity?item_id=…`; header remains the app-level tap target.
- Repository refreshes widgets after update, delete, active-toggle, and bulk import in addition to existing add/mark-paid/snooze refreshes.

## 2026-07-27 — Tests written (not run)

- `V14ProductivityTest`: Home query text/status/category filtering + sorting, agenda grouping boundaries, CSV quoting/formula guard/amount/date formatting.
- **Checkpoint build remains deferred by user instruction.**

---

# Checkpoint build — 2026-07-27 (user-requested, before UI hardening batch)

- **Attempt 1 failed:** `googleid-1.2.1-api.jar` still on compile classpath — Kotlin compiler rejects its 2.4 metadata even with zero code references. **Fix:** removed `implementation(libs.googleid)` from `app/build.gradle.kts` (catalog entry kept + comment); runtime Google credential still provided by `credentials-play-services-auth`. Re-add after Kotlin 2.4 upgrade.
- **Attempt 2:** compile green; tests 23/24 — `V11BackendTest.backupV2RoundTripAndV1Compat` asserted `"version":2` literally; now asserts `Backup.VERSION` (v3). Behaviour unchanged (v1 payload compat still asserted).
- **Attempt 3 (final):** `:app:testDebugUnitTest` **24/24 passed** · `assembleDebug` green · `assembleRelease` green (unsigned). Known-green base locked before UI hardening.

---

# v1.5 UI hardening batch — localisation wiring, form/accessibility, settings/paywall polish

> User direction: push features first; no Gradle build for this batch. Static IDE analysis only (changed Kotlin files report no errors; only pre-existing style warnings remain).

## 2026-07-27 — Real translations + full string wiring

- Expanded base resources and replaced English fallbacks in `values-es`, `values-pt-rBR`, and `values-hi` with real translations for the UI string set (widget/paywall/share/app-lock/premium/auth/Home/Detail/AddEdit/Drafts/Onboarding/Settings/Stats plus category, recurrence, agenda, and relative-date labels).
- Added composable `localizedLabel()` helpers for `RenewalCategory`/`Recurrence` and `localizedRelativeLabel()`; wired Home, cards, Detail, Add/Edit, Drafts, Auth, Settings, Stats, navigation, lock screen, onboarding, and widget copy to resources. Domain `label` fields remain stable internal/search values; UI now displays resources.
- Fixed a duplicate `reminders_off_body` key introduced during extraction by renaming the Detail paused-state string to `paused_no_reminders_body` in all locales.
- Remaining known English-only areas: validation/auth server messages from domain/auth layers, currency codes, template/service names, notification/widget-adjacent parser text, and any user-entered content. Professional/native review still recommended before public launch.

## 2026-07-27 — Add/Edit form UX

- Save action is now a sticky bottom bar (with `imePadding()`), validation logic was extracted to a local `saveItem()` used by that bar, keyboard types/IME actions are set for name/custom-days/cost/notes, and template/category/recurrence chips remain flowing rows for long localized labels.
- OCR success/failure and validation messages now come from string resources.

## 2026-07-27 — Accessibility and layout hardening

- Back/home/settings/add/date icon content descriptions are localized; card mark-paid, Detail snooze, Drafts Add/Dismiss, Settings primary actions, and lock Continue targets were raised to 48dp where practical.
- Home filter/sort/category rows and Settings theme chips use `FlowRow` so translated labels wrap instead of overflowing at large font scale or narrow widths.

## 2026-07-27 — Settings + paywall + onboarding polish

- Settings Defaults and Backup are now grouped bordered cards consistent with Account/Premium/Security/Notification cards; status strings are localized.
- Onboarding pages now show a concise benefit bullet under each page body and use localized copy/actions.
- Yearly paywall card shows a “Best value” badge and, only when yearly is genuinely cheaper than 12× monthly, a localized monthly-equivalent line; a Google Play secure-payment/cancel note was added above the legal terms.

## 2026-07-27 — Verification status

- **No Gradle build/test run** (user instruction). Static file analysis on changed screens: no errors; remaining warnings are pre-existing style items (unused preview helpers/imports in unrelated code paths, redundant qualifiers, etc.).
- Still required before launch: checkpoint build, device QA at default + 1.3× font scale, TalkBack pass, es/pt-BR/hi native review, adaptive/tablet layout decision, and Play listing assets.

---

# v1.6 insights batch — monthly budget guardrail, 90-day forecast, yearly recap share

> User direction: continue pushing features; no Gradle build for this batch. Static IDE analysis only.

## 2026-07-27 — Monthly budget guardrail (primary currency, no FX)

- Added pure `domain/BudgetGuardrail` (`BudgetState`, `Forecast`, `BudgetStatus`) so budget/forecast maths are JVM-testable and reuse `SpendCalculator.monthlyEquivalent` + `AnnualReport.primaryCurrency`.
- Settings persistence: new DataStore key `monthly_budget_minor` (`SettingsRepository.monthlyBudgetMinor`, capped at 999,999,999 minor units; blank/0 clears). Settings → Defaults now has a localized Budget field with Save/Clear, validation, and status feedback (amount is interpreted in the user's primary/default currency context; UI copy states currencies are never converted).
- Home Stats now shows budget status (under / near-limit ≥80% / over), remaining or over-by amount, and a capped progress bar (full bar + error colour when over).

## 2026-07-27 — 90-day cash-flow forecast

- `BudgetGuardrail.forecast(items, days=90)` expands recurring items forward from `nextRenewalEpochDay` using `DateUtils.advance` (bounded guard), aggregates only the primary currency, and reports total due, charge count, and first upcoming name/date. One-time items count once if inside the window; past-due items are not counted as future forecast events.
- Forecast card lives under Home stats with the budget card and shows an empty state when nothing is due.

## 2026-07-27 — Yearly recap share

- Added `ShareReport.buildYearRecap(items, today, locale)`: yearly/monthly run-rate, active count, biggest subscription, next-90-days total, and top yearly categories (primary currency only). Stats section now has a full-width “Year recap” share button using the existing `ACTION_SEND` chooser pattern.

## 2026-07-27 — Localisation + tests (written, not run)

- Added budget/forecast/recap strings to base + es/pt-BR/hi (incl. plain over-budget line to avoid overload of `%` formatting in long strings).
- `V16InsightsTest`: budget no-budget/under/near/over states and primary-currency maths; forecast recurrence expansion/first event; recap content sanity (yearly/monthly run-rate, forecast, biggest, categories).
- **Verification:** static analysis on changed Kotlin files reports no errors (only pre-existing style warnings). **No Gradle build/test run** per user instruction; checkpoint remains pending.

---

# v1.7 best-in-class fix batch — adaptive layout, scanability, onboarding story, full validation/notification localisation, paywall anchoring, rendered-QA checklist

> User direction: fix the six gaps called out a turn ago (rendered QA, long-scroll scanability, persuasive onboarding, adaptive layout, verified localisation coverage, paywall conversion). No Gradle build in this batch (sync only for the new Window dependency); static analysis + checklist doc instead.

## 2026-07-27 — Gap 4 (adaptive): two-pane Home↔Detail on ≥600dp, NavigationRail shell

- Dependency: `androidx.window:window:1.5.1` catalogued + wired (`libs.androidx.window`); deliberately avoided the material3 adaptive-navigation-suite artifact to reduce Kotlin-metadata risk (same class of issue as googleid).
- `AppNav` now computes `useTwoPane` from WindowMetrics max dimension (≥600dp). Wide mode: NavigationRail replaces bottom bar, Home list (left) + Detail (right pane) stay visible together; tapping a card selects detail in-pane instead of pushing a route; deep links open the pane; Detail back clears the pane; Add/Edit/Auth/etc. hide both bottom bar and rail.
- Narrow mode unchanged (single-pane + bottom bar).

## 2026-07-27 — Gap 2 (scanability): Settings jump chips + summary, Home/Detail action headers

- Settings gets a summary line + quick-jump chip row (Account/Premium/Security/Defaults/Notifications/Backup) backed by `rememberScrollState` + `onGloballyPositioned` section offsets, so the long page is navigable in one tap.
- Home search/filter area now labelled “Quick actions”; Detail actions grouped under an “Actions” header.

## 2026-07-27 — Gap 3 (onboarding persuasion): saved-money story card

- Page 1 now shows a concrete story card under the sample renewal card: “You just saved $11.99”, warning copy, and an urgent “Trial ending in 2 days” chip — turning explanation into a savings moment. Localized in all four locales.

## 2026-07-27 — Gap 5 (localisation coverage): domain validation keys + notifications localized

- `domain/Validation` now returns stable keys (`val:*`) instead of English sentences; new `ui/ValidationMessages.localizedValidationMessage` maps keys to resources. Wired into Add/Edit field errors + summary and Auth `FieldError` (covers email/password/confirm).
- `ReminderWorker` title/body/actions and notification channel name/description now use resources with locale-formatted dates. Added val_*/notif_* strings to base + es/pt-BR/hi.
- Still English by necessity: Firebase/provider auth error strings, currency codes, template/service names, user content. Native-speaker review remains a launch gate (see checklist).

## 2026-07-27 — Gap 6 (paywall conversion): explicit yearly savings anchoring + trust line

- Yearly card now also shows “You save X vs paying monthly” computed from live Billing prices (only when both prices share a currency and savings > 0), alongside the existing monthly-equivalent. Added a trust line (“No ads · Cancel anytime · Secure Google Play payment”) above legal terms. No dark patterns: savings only rendered when mathematically true from Play prices.

## 2026-07-27 — Gap 1 (rendered QA): checklist doc + preview-ready surfaces

- Added `docs/UI_QA_CHECKLIST.md`: preview passes (cards light/dark, Home, Add/Edit IME, onboarding story at 1.3×, paywall with live prices, settings jump chips) and device passes (font scale, adaptive two-pane, localized notifications, TalkBack, dark contrast). This batch does **not** claim device verification — run the checklist (and checkpoint build) before calling the UI launch-certified.

## 2026-07-27 — Tests + verification status

- `V17BestInClassTest`: Validation returns stable keys for all major rules; `ValidationMessages.keyFor` maps keys/currency-unknown/null correctly.
- Gradle **sync** succeeded for `androidx.window` (no compile). Static analysis on changed files: no errors (remaining warnings are pre-existing style items). **Checkpoint build still pending user go-ahead.**

---

# v1.8 visual presentation pass — look/feel only (Home hero, card hierarchy, section rhythm, Detail header, form-factor previews)

> User asked specifically about visual look (“LOOK WISE”) and directed: fix it if not achieved. Honest assessment before this pass: UI was clean/functional but **not yet presentation-grade best-in-class** — Home spend read as flat text, cards were visually uniform regardless of urgency, section headers repeated without rhythm, Detail opened like a settings table, and only light/dark card previews existed. This pass targets look only; no feature/domain changes. **No Gradle build** (user: wait for QA); static analysis only.

## 2026-07-27 — Home hero spend surface

- Primary monthly spend is now a tinted hero card (primaryContainer, 22dp corners, subtle primary border + top accent rule) with displayMedium bold amount and the existing yearly/next-30/active summary inside it. Empty state kept as a bordered surface card so the section still reads as a designed block. Other-currency rows remain below the hero.

## 2026-07-27 — Renewal card hierarchy + urgency language

- Cards: 18dp corners, soft 2dp shadow (ambient/spot tinted to ink at 8% alpha; paused stays flat), larger 50dp monogram tile (16dp corners), titleLarge 2-line title/meta, and a right-aligned price stack (bold primary amount + currency label). Urgent (active, due ≤2d) cards get a 1.5dp error border + error pill — urgency is now visible at scan distance, not only in the pill text.

## 2026-07-27 — Section rhythm + Detail header

- `SectionHeader` now has a small primary accent rule before the uppercase label, giving repeated sections (Monthly spend, Upcoming, agenda groups, stats) a consistent editorial rhythm.
- Detail: category pill moved to the top bar; header shows recurrence eyebrow + headlineLarge name + primary price line before the details card, so detail reads like a product page instead of a form.

## 2026-07-27 — Adaptive polish + form-factor previews

- Two-pane threshold now requires max≥600dp **and** min≥320dp (avoids awkward panes on narrow landscape phones); detail pane gets horizontal breathing padding and slightly wider weight (1.05f).
- Added `FormFactorPreviews` multi-preview annotation (Phone / Phone-dark / Foldable / Tablet / Desktop) wired to a `RenewalCardFormFactorPreview` so visual QA can be rendered across form factors without a device. This is preview scaffolding only; it does not replace the device checklist in `docs/UI_QA_CHECKLIST.md`.

## 2026-07-27 — Verification status (honest)

- Static analysis on Components/Home/Detail/AppNav: no errors (only pre-existing style warnings). **No build, no rendered screenshots captured in this environment** — visual result must still be confirmed via previews/device per checklist. Do not market as “world-class verified” from code alone.

---

# v1.9 QA hardening (2 + 5) — state preservation, accessibility semantics, tactile/motion polish

> User chose items 2 (accessibility/state-preservation) and 5 (polish: motion/haptics/skeleton/selected-plan) from the “what more can be done” list. **No Gradle build** in this batch (consistent with wait-for-QA instruction); static analysis only. Checkpoint build + rendered QA remain the gate to calling this world-class.

## 2026-07-27 — Item 2: survive rotation/fold/process recreation

- Home: search text becomes `rememberSaveable`; status/category/sort stored as saveable **name** strings re-parsed with `runCatching` fallback (avoids fragile enum savers); agenda toggle saveable; list now uses `rememberLazyListState()` so scroll position is saved by the state saver.
- Add/Edit: name/cost/currency/notes/custom-days/template key saveable keyed by `existing?.id`; category/recurrence stored as saveable names (parsed with fallback); picked date stored as **epoch-day Long** (`pickedEpochDay`) + derived `pickedDate`; OCR/template/date-picker writes go through the epoch-day so drafts survive rotation. (`saveItem()` marked `@Composable` because it calls `localizedValidationMessage`.)
- AppNav two-pane: `selectedDetailId`/`showDetailPane` are `rememberSaveable`, so folding/rotating a tablet keeps the open detail pane.
- Auth: email/password/confirm/submitted are `rememberSaveable` (password field visibility intentionally not saved). Onboarding page index is `rememberSaveable`. Detail delete-dialog visibility is saveable keyed by item id.

## 2026-07-27 — Item 2/5: TalkBack semantics + haptics + motion + skeleton + selected plan

- Cards: merged semantics summary (`a11y_card_summary`: name + relative date + amount/free) with Button role; card tap and Mark-paid emit LongPress haptics.
- Detail: Active switch gets localized content description; Mark paid/Snooze/toggle emit haptics; loading state now shows skeleton blocks (3 muted rounded rows) with a loading content description instead of a bare spinner (spinner removed from Detail loading branch).
- Budget: progress bar animates width (650ms tween) and exposes `a11y_budget_progress` percent-used description to TalkBack.
- Annual chart Canvas gets a localized summary description (`a11y_chart_summary`, yearly total) — hoisted out of the semantics lambda to satisfy composable rules.
- Paywall: yearly plan is the default selected plan (`selectedProductId` saveable, falls back to monthly); selected card gets thicker primary border + tinted container + elevation; Subscribe buttons carry selected-plan semantics (`a11y_paywall_*_selected`) and purchase taps emit haptics.
- Strings: added a11y_* + free_limit_reached keys to base/es/pt-BR/hi (fixed one malformed pt-BR edit mid-batch).

## 2026-07-27 — Verification status (honest)

- Static analysis: Home/AppNav/Components/Detail/InsightsCards/StatsChart/Paywall/Auth report no errors; AddEdit timed out on re-analysis after the `@Composable saveItem` fix (no errors reported in the prior pass beyond the two fixed).

## 2026-07-27 — Checkpoint build (user: “do it”) ✅ GREEN

- Push first: v1.9 commit `ac00bfe` pushed after two earlier network stalls (`02c4703..ac00bfe`).
- Attempt 1 failed to compile: sticky-save button invoked `@Composable saveItem()` from a click lambda (`AddEditScreen.kt:286`). Fix: `saveItem()` is now a plain function; the localized summary uses new non-composable `ValidationMessages.localizeKey(message, context)` (Context.getString) with the hoisted `localContext`; item date derives from `pickedEpochDay`.
- Attempt 2: compile green, **27 tests passed**, but lint failed with 5 errors (`NonObservableLocale`×4 + `LocalContextGetResourceValueCall` in widget) and the test executor hit a connection timeout (infrastructure, tests themselves passed).
- Attempt 3: `LocalLocale` unresolved in this Compose version → switched to locale-independent `uppercase()` and existing `DateFmt` in Components/InsightsCards/Widget. **Result: `:app:testDebugUnitTest` 28/28 passed · `:app:lintDebug` clean · `assembleDebug` green · `assembleRelease` green (unsigned).**
- Lint warnings remain (55): InlinedApi POST_NOTIFICATIONS guards, widget UnusedAttribute, CredentialManagerMisuse note, PluralsCandidate suggestions, dependency-update notices (serialization 1.9.0 / Firebase BoM 34.19.0 deliberately pinned for Kotlin 2.2.10) — none block the build.
- **Still owed:** rendered/device QA per `docs/UI_QA_CHECKLIST.md` (rotation/fold state, TalkBack, haptics feel, skeleton look, dark contrast, 1.3× font) + signed release build (keystore) + Play listing assets.

---

# v1.10 motion pass — route transitions, onboarding page animation, chart/bar sweep-in

> User: “next batch”. Scope kept to motion only (checkpoint is green at `a0db842`); **no Gradle build** this batch per the push-first pattern — next checkpoint will verify. Static analysis clean on AppNav/Onboarding/StatsChart/StatsSheet.

## 2026-07-27 — Route transitions (AppNav)

- Wrapped the `NavHost` in `AnimatedContent` keyed by `route` with a subtle horizontal slide+fade (in 220ms / out 160ms, offset = width/24). Two-pane detail pane stays outside the animated content and reads the live `route`, so list↔detail pane behavior is unchanged; the unused-expression placeholder comment from v1.7 was removed.
- Note: `AnimatedContent` around a `NavHost` animates whole-route swaps; intra-graph back-stack transitions remain NavHost defaults. Verify on device that back navigation feel is acceptable (see checklist).

## 2026-07-27 — Onboarding page animation

- Sample card + page-1 story card now transition with vertical slide+fade per page change (260ms in / 180ms out) instead of an instant swap; dots/buttons unchanged.

## 2026-07-27 — Chart/bar sweep-in

- Annual donut sweeps in over 750ms (`animateFloatAsState` 0→1 scaling each slice sweep).
- Category bars in Stats animate width over 600ms.
- Both are one-shot settle animations (no loop), respecting the calm editorial tone; reduced-motion/wall-clock QA still owed on device.

## 2026-07-27 — Verification status (honest)

- Static analysis: no errors on the four changed files. **No compile/build run** — run the next checkpoint (`testDebugUnitTest lintDebug assembleDebug assembleRelease`) before release, plus the rendered checklist (transition smoothness, chart sweep at 1.3× font, onboarding overflow).

---

# v1.11 feature integration — Insights destination + multi-window forecast + Billing destination

> User: “Next feature integration + till then i will do the app verification in my phone”. Scope: turn the embedded Home stats into reachable product surfaces and deepen forecast usefulness. **No Gradle build** this batch (user is verifying the last green build on-device); static analysis only. Next checkpoint must confirm v1.10+v1.11 compile/lint/tests.

## 2026-07-27 — Forecast engine deepened (`BudgetGuardrail.Forecast`)

- Added backward-compatible fields (defaults keep existing callers/tests valid): `largestName/largestMinor/largestDate` (single biggest charge in window) and `heaviestMonthStart/heaviestMonthMinor` (calendar month with the highest total, tie-break earliest month).
- Existing behavior unchanged: primary-currency only, active+paid only, recurring expansion via `DateUtils.advance`, window clamped 1..366 days.

## 2026-07-27 — Insights destination (new top-level tab)

- New `InsightsRoute` + `InsightsScreen` (`ui/InsightsBillingScreens.kt`): saveable forecast window chips (30/90/180/365 days), hero due-total card (amount, charge count, first charge, largest charge, heaviest month), empty-window state, then the existing `StatsSection` (category bars, annual donut, budget card, recap share) so nothing is duplicated.
- Navigation: third bottom-bar item (Icons.Info) + third rail item on wide screens; `start` destination unchanged (Home/Onboarding). Insights back behavior uses popBackStack; two-pane item opening reuses the existing pane logic via `onOpenItem`.

## 2026-07-27 — Billing destination (premium status + restore entry)

- New `BillingRoute` (chrome-hidden like Paywall) + `BillingScreen`: premium active/inactive status card with check badge, products-empty hint, Restore purchase (haptics + busy spinner, reuses `BillingManager.restore()`), “See Premium plans” → Paywall, billing message line, trust-line footer.
- Settings → Premium CTA now routes to Billing (instead of straight to Paywall) so users land on status/restore first; labels reuse `billing_open_plans`/`billing_section`.

## 2026-07-27 — Localisation + tests (written, not run)

- Added `insights_*`, `billing_*`, `forecast_next_*`, `forecast_due/charges/empty_window/first_charge/largest/heaviest_month/no_charges` to base + es/pt-BR/hi.
- `V18ForecastTest`: window scaling (30<365 totals/counts), largest charge, heaviest month, first charge, 366-day clamp, empty-window nulls/zeros.
- **Verification:** static analysis clean on BudgetGuardrail/InsightsBillingScreens/AppNav/Settings/new test. **No build** — user is device-verifying `a0db842` meanwhile; run checkpoint after their QA notes arrive.

---

# Font change — Plus Jakarta Sans bundled (no more platform default)

User feedback: the generic default font looked like template output. Switched the whole app typography to Plus Jakarta Sans (OFL, Google Fonts), bundled locally so it renders identically on every device and works offline.

## What changed

- Downloaded variable font files into `res/font/plusjakarta_variable.ttf` and `res/font/plusjakarta_italic_variable.ttf` (about 226 KB each). First download attempt was aborted by the network; the retry with curl succeeded.
- Added `res/font/plus_jakarta_sans.xml` mapping weights 400/500/600/700/800 for normal and italic styles to those files.
- `ui/theme/Type.kt`: replaced `FontFamily.Default` with `AppFontFamily` built from the bundled files (weights Normal, Medium, SemiBold, Bold, ExtraBold for both styles). All text styles now use it, so the change applies app-wide including the widget (Glance uses the app theme fonts where available).

## Notes

- Plus Jakarta Sans has a warm, modern grotesque feel that suits the deep green wallet aesthetic better than Roboto, and it supports Latin, Vietnamese and Cyrillic. Devanagari (Hindi) will fall back to the system font for those glyphs, which is acceptable and common.
- **No build run yet.** The next checkpoint build will confirm the font resources compile (R.font entries) and lint is clean. User to verify the new look on phone.
- Writing style note for future replies: avoid em dashes between words.

---

# Premium UI overhaul — Fraunces + Plus Jakarta pairing, soothing sage palette, glass/soft surfaces, springs, shimmer, Lottie ready

User feedback: generic font looked like template output, tired of purple themes everywhere, wants peak level overhaul, smoothness, different morphism styles, best class external libraries, really attractive looks, soothing to eyes. Also repeated the writing note: avoid em dashes between words in replies.

## Fonts (Type.kt)

- Downloaded Fraunces variable (normal + italic, SOFT/WONK/opsz/wght axes) into res/font. Display styles (displaySmall, headlines, titleLarge) now use Fraunces serif. Body, titles mid/small and labels stay Plus Jakarta Sans. This pairing gives an editorial wallet feel instead of a single generic sans.
- Serif fallback note: Devanagari and some scripts fall back to system fonts for those glyphs, which is expected.

## Colours (Color.kt)

- Softened the palette toward soothing sage and warm sand: paper F7F4EE, ink 1E2A24, primary 1F6B4F, mistier containers and outlines. Added SageMist and SandGlow tokens (currently tokens only, reserved for future accents). No purple anywhere, dynamic color stays off. Dark palette deepened slightly for calmer night viewing.

## Libraries (catalog + build file, sync verified)

- Haze 1.7.3 (dev.chrisbanes.haze:haze) for backdrop blur glass. Chosen over 2.x because the 1.x hazeEffect API is stable and simpler here, and avoids the modular 2.x split.
- Compose Shimmer 1.3.3 (com.valentinilk.shimmer:compose-shimmer) pinned to the line matching our Compose version per library docs (1.5.0 targets a newer Compose). Used for skeleton loading.
- Lottie Compose 6.7.1 (com.airbnb.android:lottie-compose) added for future calm micro animations. No Lottie JSON assets bundled yet, so no lottie code is referenced this batch to keep size honest.
- Gradle sync succeeded, so all three resolve on the classpath.

## Surfaces and motion (PremiumSurfaces.kt + screens)

- New PremiumSurfaces helpers: AmbientBackdrop (two soft radial glows in primary and tertiary containers over the paper background), glassBar (Haze blur 18dp with translucent surface tint), clayHero (vertical gradient sage surface, 26dp corners, soft border), softCard (white surface, 22dp corners, hairline border), ShimmerBlock and SkeletonCard (shimmer library).
- AppNav: whole content now sits inside AmbientBackdrop. Bottom bar and rail use transparent containers with glassBar blur over the scrolling content (Haze state shared, content itself is the backdrop source by default in 1.x effect usage here). Route transitions upgraded from tweens to springs (MediumLow in, Medium out) for a smoother settle.
- Home hero spend surface now uses clayHero with transparent Surface color so the gradient shows through. Detail loading skeletons now use the shimmer SkeletonCard. EmptyState icon disc now uses clayHero. Renewal cards press scale to 0.985 with a bouncy spring via interaction source, and corners moved to 22dp to match the soft system.
- Onboarding: story card uses clayHero, page transitions upgraded to springs.

## Verification status (honest)

- Gradle sync OK for the new dependencies. Static analysis clean on AppNav, Components, Home, Detail, Onboarding, PremiumSurfaces, Type and Color (only pre-existing style warnings remain).
- **No compile/build run yet.** Next checkpoint must confirm: Haze effect over scrolling list looks right (blur needs the source behind the bar; verify on device/emulator), shimmer renders, Fraunces headlines read well at large font scale, and no jank from blur on low end devices. User is verifying the previous build on phone meanwhile.

---

# Multi theme engine — 8 curated palettes, live picker, persisted choice

User asked for different themes inside the app, best in class and world class. Built a proper theme engine instead of scattered colour swaps.

## Theme catalog (ui/theme/AppThemes.kt) — new file

- `AppThemeId` enum with stable DataStore keys: sage (default, existing palette), ocean, clay (Terracotta), forest, sand (Sandstone), midnight, rose (Rosewood), mono. `fromKey` falls back to sage for unknown values.
- Each theme provides a full light scheme and a full dark scheme (background, surface, containers, outlines, error shared). Sage reuses the existing Light/Dark schemes from Theme.kt. No purple anywhere. Rosewood hint copy was adjusted to avoid implying plum tones.
- Localized `label()` and `blurb()` per theme, plus `swatches()` (primary, container, tertiary) for picker previews. Strings added to base, es, pt-BR and hi: theme_palette_label/body and app_theme_* names and hints.

## Wiring

- Theme.kt: Light/Dark schemes made internal; `MyApplicationTheme` gains an `appTheme: AppThemeId` parameter (default SAGE) and picks `appTheme.lightScheme()` or `darkScheme()`.
- SettingsRepository: new `appThemeKey` flow plus `setAppThemeKey` with an allowlist (APP_THEME_KEYS), stored under `app_theme_key`. Existing themeMode (system/light/dark) is unchanged and orthogonal: mode decides light vs dark, palette decides colours.
- MainActivity: collects appThemeKey, resolves AppThemeId, passes it into MyApplicationTheme. Changes apply instantly with no restart because the whole tree recomposes from the flow.

## Picker UI (Settings, Defaults card)

- Below the System/Light/Dark mode chips: palette label, explainer line, live blurb of the selected theme, and a wrapping grid of circular swatches. Each swatch shows container colour with a primary dot, a check when selected, and the theme name under it. Tap saves immediately via DataStore. Selected theme text uses primary colour and bold weight.

## Verification status (honest)

- Static analysis clean on AppThemes, Theme, SettingsRepository, MainActivity and SettingsScreen. **No build run yet.** Next checkpoint must confirm compile and lint, then device check: tapping each swatch recolors the whole app smoothly (including glass bar tint, hero gradients and charts, which all read from colorScheme), dark variants look calm, and text contrast holds on every palette at large font scale.

---

# Theme completeness — widget follows palette, backup carries settings, system bars follow theme, live picker preview

Follow-up to the multi theme engine. Goal: no surface left behind when the palette changes.

## Widget follows palette (RenewalWidget)

- WidgetData now carries a WidgetPalette derived from the saved settings (themeMode plus appThemeKey) resolved through AppThemeId light/dark schemes. Background, ink, muted, primary, outline and urgent colours all come from the active scheme instead of fixed sage constants. Loading reads DataStore flows directly (suspend first) inside the existing IO load path.

## Backup settings round trip (v4)

- Backup.VERSION bumped 3 to 4. Export now optionally writes a settings object: currencyCode, defaultLeadDays, themeMode, appThemeKey, monthlyBudgetMinor. Import parses it defensively (currency validated, lead clamped 0..30, mode and theme allowlisted, budget clamped) and returns it in ImportResult.settings. Old v1 to v3 files still import with null settings. Existing tests that assert version via Backup.VERSION stay valid.
- SettingsRepository gains BackupSettings data class, currentBackupSettings() snapshot (via first on each flow) and applyBackupSettings() single edit. AppViewModel export includes settings; import applies them before importing items.

## System bars and XML theme

- Theme.kt now sets status and navigation bar colours to the scheme background via SideEffect and toggles light/dark bar appearance from the dark flag, so bars recolour instantly with palette or mode changes. (statusBarColor APIs are deprecated warnings only; they still work and edge to edge insets are unaffected.)
- res/values/colours.xml rewritten: removed stock purple/teal template colours, now paper, ink, sage_primary and white only. themes.xml sets windowBackground and bar colours to paper with light bar flags for the pre Compose first frame and splash, so there is no purple flash on launch.

## Picker live preview (Settings)

- Under the swatch grid, a mini preview card shows the selected palette in action: container tile, primary dot, theme name, blurb and tertiary accent bar. It updates instantly on selection, before the user leaves Settings.

## Verification status (honest)

- Static analysis clean on SettingsScreen, Theme, AppViewModel, widget, Backup and SettingsRepository (only pre-existing warnings remain, plus deprecation warnings on bar colour setters).
- **No build run yet.** Next checkpoint must confirm: widget recolors after palette change (widget updates on next refresh cycle or app open), backup file now contains settings and restores palette on a fresh install, bars match each palette, and no splash flash. User phone verification still pending for look and feel.

---

# Calendar month view — fourth tab, occurrence engine, day list with urgency dots

User said go ahead after the theme completeness batch. This batch adds the one visible feature recommended earlier: a month calendar for renewals.

## Occurrence engine (domain/CalendarOccurrences.kt) — new file

- Pure JVM logic: given items and a YearMonth, expands active items into occurrences inside that month. Monthly uses plusMonths from the anchor (month end clamping inherited from java.time). Weekly and custom days use day stepping with a fast skip when the anchor is far before the month. Yearly reconstructs the anchor day in the target year with a safe fallback for Feb 29. One time items only appear on their exact date. Paused items are excluded everywhere.
- summarize() groups occurrences by day and totals paid amounts per currency (no FX conversion, matching the rest of the app).

## Calendar screen (ui/CalendarScreen.kt) — new file

- Month grid starting Monday, localized weekday labels, previous and next month chevrons, Today jump button. Selected month and day are saveable so rotation keeps place. Month header shows serif month name plus per currency totals for the month.
- Day cells: selected day filled primary, today in primary container, a primary dot for any occurrence, a red dot when an occurrence is due within 2 days. Press scales with a bouncy spring. Each cell carries a merged TalkBack description with date, count, total and due soon flag.
- Selected day list below reuses RenewalCard (tap opens detail, Mark paid works, haptics included). Empty day and empty month states are explicit. A footer links to Insights for the wider forecast windows.

## Navigation (AppNav)

- New CalendarRoute as the third top level tab (Home, Insights, Calendar, Settings). Bottom bar and rail both gain the Calendar item with DateRange icon. Two pane behaviour matches Insights: tapping a card opens the detail pane on wide screens instead of pushing a route.

## Localisation and tests

- Added calendar_* strings (route, title, prev/next, today, month and day totals, empty states, urgent dot, paused note, weekday abbreviations, selected day) to base, es, pt-BR and hi.
- V19CalendarTest covers monthly expansion with paused filtered out, weekly and custom stepping, one time dates, yearly anchors, empty months, and per currency totals. Written, not run.

## Verification status (honest)

- Static analysis clean on CalendarOccurrences, CalendarScreen, AppNav and the new test. **No build run.** Next checkpoint must confirm compile and lint, then device check: month paging smoothness, dot visibility at large font, day list scrolling, and that Mark paid from the calendar rolls the next occurrence correctly.

















## 2026-12-20 - v2.3 full UI overhaul (design system, shell, every screen rebuilt)

### Design system (new `ui/design/`)
- 8 persisted theme keys kept (`sage`, `ocean`, `clay`, `forest`, `sand`, `midnight`, `rose`, `mono`) but rebuilt as 5 visual families: Aurora Glass, Electric Cobalt, Porcelain Editorial, Editorial Glass and Editorial Mono. Each family drives its own type pairing, corner scale and tracking, with hand-tuned light and dark palettes.
- Accent Swap: 11 accents (`default`, mint, cyan, cobalt, violet, magenta, rose, coral, amber, lime, mono) override primary/secondary/tertiary/hero/glow/aurora/chart while keeping the theme's surfaces. `ThemeRegistry` is pure (no Compose) so the app, widget and notification worker resolve identical tokens.
- Typography: Instrument Serif (editorial display), Bricolage Grotesque (Aurora/Cobalt display), Manrope (UI body + tabular money). Shapes, spacing, motion tokens and a reduced-motion flag round out the system.
- Effects kit: aurora mesh backdrop (AGSL shader on API 33+, layered radial-gradient fallback below), Haze-backed glass surfaces/dock/top bar/sheet, hero gradients, noise overlay, press-scale, animated amounts, success burst, shimmer.
- Component + chart + icon kits replace every legacy helper: buttons, inputs, chips/pills, list rows, shells, empty states, skeletons, dialogs, forecast area chart, donut, bars, budget gauge, sparkline.

### Shell & navigation (new `ui/shell/`)
- Typed `@Serializable` routes with a destination metadata model (top level, dock visibility, add action, pane behaviour) - no `route.contains(...)` anywhere.
- Phone: floating glass pill dock with 4 tabs and a central add button, morphing selection indicator, hidden for full-screen routes and when the IME is open.
- Tablet/foldable: floating glass rail plus list-detail layout from a single detail source (`DetailRoute` selects the pane id instead of rendering a second detail copy).
- Real enter/exit/pop transitions honoring reduced motion, saved tab state via `popUpTo(start){saveState}`/`restoreState`, snackbar host with localized messages and undo prompts.

### Screens (all rebuilt under `ui/screens/`)
- `MainActivity`: edge-to-edge, collects theme mode/theme/accent from settings, lock gate with lifecycle re-lock after a 15s grace period, deep-link `item_id` plumbing (initial intent + `onNewIntent`).
- Home, Detail, Add/Edit, Calendar, Insights, Settings/Theme Studio, Auth (sign in/up/forgot), Paywall, Billing, Drafts, Onboarding, Lock - every legacy feature preserved (filters/sort/agenda, price history, snooze/cancel with reasons, OCR add, backup/CSV/import, notification + listener access, budget, app lock PIN, billing restore/purchase, trial guard, price rises, cancellation savings, forecast 30/90/180/365).
- Settings now shows 8 live two-tone theme previews and 11 accent swatches; theme, accent and mode changes propagate to the widget as well.
- Notification permission and listener access re-check on `ON_RESUME` instead of only once.

### Widget, notifications, resources
- Widget rebuilt on `ThemeRegistry` (theme + accent + dark mode), shows "+N more" rows, localized strings only.
- Widget preview layout and colors updated to the new palette; unused Fraunces/Plus Jakarta fonts removed.
- Strings: 516 keys across en/es/hi/pt-BR verified in sync (8 plurals each); no hardcoded English left in the new UI.

### Correctness fixes folded in
- WorkManager on-demand initialization via `RenewalsApplication : Configuration.Provider` (removes a real crash when rescheduling reminders on startup/save).
- Unique notification tag/request code per item (no Long->Int truncation collisions).
- Room schema export + explicit migration list, price-history and detected-draft DAO flows, repository stamping/notification/widget hooks, backup v6 with accent while v1-v5 still import, sync cancellation state preserved, billing event flow, OCR bitmap downscaling + recognizer abstraction, validation and backup hardening.

### Verification
- `./gradlew :app:compileDebugKotlin`, `:app:testDebugUnitTest` (59 tests - the original 48 plus 12 new ones for accent swap, backup v6/v1-v5, UiMessage/auth/billing mapping, notification identity, forecast buckets, sync cancellation, templates/currencies and Home queries, minus the deleted template placeholder), `:app:assembleDebug` and `:app:lintDebug` all green on JDK 17.
- Emulator (Medium_Phone_API_37.0) visual pass: onboarding, Home light/dark with items, Insights forecast + stats, Calendar, Settings + Theme Studio light/dark, Detail dark, Add/Edit. Screenshots saved in `docs/screenshots/`.

## 2026-12-20 - v2.3.x UI polish (universal font, spacing pass, selectable surface effects)

### Typography
- Switched the whole app to one soothing universal family: **Plus Jakarta Sans** (variable + italic, `res/font/plusjakartavariable` + `plusjakarta_italic_variable`). `Type.kt` now builds a single `PlusJakartaFamily`; `appTypographyFor(family)` ignores the theme family and returns the same Jakarta scale with generous line heights (~1.35–1.5x). Removed `usesBricolageDisplay`; the earlier Manrope/Bricolage/Instrument Serif files are no longer referenced.

### Surface effect axis (independent of theme)
- Added `SurfaceEffectId` in `AppThemeId.kt`: `glass` (default), `solid`, `soft`, `tinted`, `neumorphic`, `outline` with localized `nameRes`/`blurbRes`; `SurfaceEffectDefaults` (`DEFAULT`, `KEYS`, `sanitize`) in `SettingsRepository.kt`; DataStore key `ui_effect`.
- `AppViewModel.setSurfaceEffectKey`, `MainActivity` collects `effectKey` and passes it to `RenewalsTheme(themeKey, accentKey, effectKey, ...)`, which provides `LocalSurfaceEffect` / `AppTheme.effect`.
- `Glass.kt` now renders per effect via `glassSurface()`: Glass uses Haze blur with low-alpha gradient tints, sheen and a luminous rim; Solid uses an opaque gradient + hairline; Soft adds elevated shadows + top light; Tinted uses a theme-washed gradient + primary rim; Neumorphic draws dual light/shade shadows and an embossed rim; Outline uses a flat fill + 1.5dp ink border + offset shadow. `glassSurface` accepts `hazeState = null` fallback and custom shapes. `GlassCard`/chrome all route through it, and `AuroraBackdrop` boosts/settles vividness per effect (with `glassLift` for Glass).
- Settings gained surface-effect preview cards with localized strings in `values`, `values-es`, `values-hi`, `values-pt-rBR`.
- Backup bumped to v7: export writes sanitized `surfaceEffectKey`, import sanitizes with fallback `glass`, and v1–v6 still import (defaulting to `glass`). New tests in `V23OverhaulTest.kt`: `surfaceEffectKeysStayInSyncAcrossLayers`, `backupV7RoundTripsSettingsAccentAndEffect`, older-backup assertion updated.

### Spacing and component polish
- Established `Spacing` scale 4/8/12/16/20/24/32/40dp, uniform `CardContentPadding` (H20/V18) and `DenseCardPadding` (H16/V14) in `Dimens.kt`; applied across every screen and chrome.
- Fixed tight line spacing via the new typography line heights; increased gaps between card titles and bodies, section headings, list sections (16dp), icons/tiles and adjacent text (8–12dp), docks/tabs/rail items (4dp), snackbars, buttons and form rows.
- Replaced ad-hoc 2/3/5/6/10dp gaps/paddings with spacing tokens across Settings, Home, Detail, Calendar, Insights, Add/Edit, Paywall, Drafts, Onboarding, Auth, Lock, Renewals cards, Charts, Buttons, Inputs, Labels, Surfaces, Glass chrome and RenewalShell.
- Converted remaining flat nested panels to effect-aware `glassSurface` (Drafts parsed preview, Insights warning rows, Add/Edit picker, Paywall plan card); text now sits inside consistent safe insets away from rounded borders.

### Verification
- `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` green on JDK 17; 62 unit tests, 0 failures; compile warnings limited to the pre-existing AddEditScreen always-true condition.
- Emulator (Medium_Phone_API_37.0) QA: Settings surface-effect picker; all 6 effects x light/dark on Aurora Mint Home captured in `docs/screenshots/effect_<name>_home_<mode>.png`; `surface_effect_settings_light.png`; persisted prefs confirmed `ui_effect` independent of `app_theme_key` and `theme_mode`.
- Still open: physical phone matrix, tablet two-pane, font scale 1.3x+, widget/notifications, native translation review.

### Still open
- Physical phone install over `com.nitish.renewals` and the full 9 themes x 6 effects x light/dark visual matrix; tablet two-pane pass; widget host + notification posting checks; native review of es/hi/pt-BR translations.


## 2026-12-20 - Native-system theme (Cupertino) added

- New ninth theme `cupertino` (family `SYSTEM_GLASS`) recreating a native iOS-style interface on Android. The eight existing theme keys are untouched; `cupertino` is accepted by SettingsRepository and Backup v6 and falls back safely on older builds.
- Palette follows Apple's published HIG reference values (June 2025 system colour update): system blue #0088FF light / #0091FF dark, grouped backgrounds #F2F2F7 / #000000, elevated cells #FFFFFF / #1C1C1E, secondary #8E8E93 / #98989F, separators #C6C6C8 / #38383A, plus iOS system green/orange/purple/pink for categories and charts.
- Typography: platform sans with the exact SF text-style sizes, leading and tracking (Large Title 34/41 +0.4, Title 1 28/34 +0.38, Title 2 22/28 -0.26, Title 3 20/25 -0.45, Headline/Body 17/22 -0.43, Callout 16/21 -0.31, Subheadline 15/20 -0.23, Footnote 13/18 -0.08, Caption 12/16, Caption 2 11/13) and tabular money.
- Shapes: corner scale 0.66 so grouped cells land near iOS radii while the pill stays a pill.
- Family-aware component variants (only active for SYSTEM_GLASS):
  - Bottom tab bar replaces the floating pill dock: full-width blurred bar, hairline top separator, 5 flat items with 24dp glyphs and 10pt labels, blue selected tint, safe-area padding.
  - Top bar: 44dp centred navigation bar with blue back chevron and hairline separator instead of the floating glass pill.
  - Alert: 270dp wide, 14dp radius, centred title/message, hairline-separated stacked buttons, blue actions and red destructive labels.
  - Switch: 51x31 pill with white 27dp thumb and system green track.
  - List rows: grouped cell style with compact 29dp glyph, secondary line, trailing status/mark-paid text and a chevron.
  - Surfaces: content cards are flat grouped surfaces with hairline borders; blur is reserved for the bar layer, matching Apple's Liquid Glass guidance.
- Home reminder banner switches to a plain grouped card with a red bell and blue text actions for this family instead of the error-container fill.
- Verified on emulator in both Light and Dark: Home, Settings/Theme Studio (segmented control, theme grid, accent swatches), Detail, cancel alert, tab bar. 61 unit tests green (added theme-key registry sync + Cupertino backup round trip).

## 2026-12-20 - v2.3.x physical phone QA (Samsung SM-F127G, Android 13 / API 33)

### Device
- SM-F127G, 720x1600, physical density 300, density override 320 (360dp width), system font scale 1.1, en-GB. Debug APK installed over the existing `com.nitish.renewals` with `adb install -r`; data and preferences preserved.

### Verified on the phone
- All 9 themes x light/dark with Glass: Aurora Mint, Cobalt Current, Ember Clay, Alpine Glass, Solar Sand, Violet Nebula, Rose Quartz, Mono Ink, Cupertino (`phone_home_<theme>_<mode>_glass.png`); dock labels complete and prefs checked after each switch.
- All 6 surface effects x light/dark on Cobalt Current (Glass via `phone_home_ocean_{light,dark}_glass.png`; Solid/Soft/Tinted/Neumorphic/Outline via `phone_effect_<effect>_home_<mode>.png`); `ui_effect` persisted independently from `app_theme_key` and `theme_mode`.
- Settings surface-effect picker light/dark, Theme Studio dark, Settings top light (`phone_surface_effect_settings_{light,dark}.png`, `phone_theme_studio_dark.png`, `phone_settings_ocean_light.png`).
- Font scale 1.3x and 2.0x on Home, Settings, Add/Edit and Detail (`phone_fontscale_*`); floating dock labels auto-size and stay unellipsized at 1.1x/1.3x/2.0x.
- Large display size (density 280, ~411dp wide) Home + Settings (`phone_displaysize_large_{home,settings}_light.png`).
- es / hi / pt-BR spot checks: Home dock + Settings Surface effect section (`phone_locale_{es,hi,ptbr}_{home,surface}_light.png`).
- Backup v7 export and import round trip on device: exported JSON included `surfaceEffectKey`; import restored theme/mode/effect and items (`phone_import_success_light.png`, `phone_import_home_after_light.png`). Existing behavior noted: import strips identity and appends items, so importing onto a populated list duplicated the QA items.
- Reminder notification posted by forcing the WorkManager job (`cmd jobscheduler run -f com.nitish.renewals <id>`): `dumpsys notification --noredact` confirmed tag `renewal_reminder_1`, channel `renewal_reminders` (IMPORTANCE_HIGH, system sound), accent colour `#1D4ED8` (ocean light primary), title "Netflix renews in 7 days", body "Upcoming charge: £15.49 on 27 Dec 2026.", icon `ic_stat_reminder` and actions "Mark paid" / "Snooze 1 day".
- Build: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (62 tests, 0 failures), `:app:assembleDebug` and `:app:lintDebug` all green on JDK 17.

### Defects found on phone and fixed
- **Backup import failed on Android (ICU regex):** `Backup.importJsonDetailed` used unescaped `]`/`}` in `"items"\s*:\s*\[(.*)]\s*}` and `"settings"\s*:\s*\{([^}]*)}`. These patterns compile on the JVM (unit tests passed) but Android's ICU regex throws `PatternSyntaxException`, surfacing as "Import failed. The backup file is not valid." Escaped as `\\[(.*)\\]\\s*\\}` and `\\{([^}]*)\\}`; verified by a real export/import on the phone.
- **Import success shown eagerly:** Settings set the import-complete status before parsing finished. `AppViewModel.importFromJson` now takes `onComplete: (Boolean) -> Unit`; Settings sets localized import-complete/import-failed status from the callback.
- **Dock labels ellipsized at 360dp:** non-Cupertino phone dock clipped "Renewals/Insights/Calendar/Settings" to "Ren.../Insig.../Cale.../Setti..." even at default font scale 1.1x. Reduced outer horizontal margin from 20dp to 12dp, added compact 11sp tab label style with dp-capped 16dp line height, merged semantics for accessibility, compact pill padding via Spacing tokens, and `TextAutoSize.StepBased(minFontSize = 5.5.sp, maxFontSize = 11.sp, stepSize = 0.5.sp)`; iOS tab items auto-size 7-12sp. Re-verified with full labels at 1.1x/1.3x/2.0x and localized dock labels.
- **Invalid font binaries:** the bundled Plus Jakarta `.ttf` resources were HTML pages from a failed download rather than font files. Replaced with genuine Plus Jakarta Sans variable and italic TTFs from the upstream OFL release; verified sfnt headers in the built APK and rendered typography on the phone.

### Phone state restored after QA
- All QA items deleted through the app (Home empty again); theme ocean, mode light, effect Glass; `POST_NOTIFICATIONS` revoked; exported backup file removed from `/sdcard/Download` and posted test notification cleared; system `font_scale=1.1`, density override `320`, app locale `[]`. Note: import leaves default-valued keys `currency_code=GBP`, `default_lead_days=2`, `accent_key=default` in DataStore (same values as defaults; `ui_effect=glass` now explicit).

### Still open
- API < 31 blur fallback and reduced-motion mode (no API <= 30 device); TalkBack pass; widget host add on a physical launcher; tablet/foldable two-pane; Paywall/Play Billing; auth stub and app-lock device flows; live notification-action tap from the shade (intents confirmed in dumpsys only); native-speaker review of es/hi/pt-BR translations.

## 2026-12-20 - Post-QA text-fit fixes and phone-offline wrap-up

### Defects fixed (pre-fix phone captures showed truncated text at 360dp)
- **Buttons (not effect-specific):** fixed 15sp single-line labels ellipsized at 360dp and 1.1x+. `AppButton` labels now use `TextAutoSize.StepBased(9.sp -> labelLarge, 0.5sp steps)` with single line, no wrap.
- **Settings:** Backup actions are stacked full-width buttons (Export backup / Import backup / Export CSV); notification and detection actions use a `FlowRow` of compact auto-sizing buttons so full labels wrap to two lines; budget Save/Clear stack full-width. Theme and Surface-effect choice cards in a row share height (`Row(Modifier.height(IntrinsicSize.Min))` + `weight(1f).fillMaxHeight()`), hints wrap fully (no `maxLines`), titles auto-size 9.5–13sp with ellipsis. Accent swatch cells widened 60→64dp with auto-sized (8.5–12sp) centred labels; `accent_default` shortened in all four locales (`Default` / `Por defecto` / `डिफ़ॉल्ट` / `Padrão`); ES/PT `custom_entry_action` -> "Entrada manual".
- **Add/Edit:** quick-add hero buttons stack vertically when `fontScale >= 1.2f` (side-by-side below, weighted) with compact auto-sizing buttons; template grid rows share equal height; template card title/meta allow two lines instead of single-line truncation. Fixed warning condition (`existing != null && existing.costMinor == 0L`).
- **Detail:** info-card rows use 40/60 label/value weights, and stack label-above-value with left-aligned SemiBold value when `fontScale >= 1.5f`.
- **Top bars:** `GlassTopBar` and `IosTopBar` titles auto-size (9sp -> titleLarge, 0.5sp steps, single line) so long localized/large-scale titles do not collapse to one letter plus ellipsis.

### Verification
- Final build green on JDK 17: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (62 tests, 0 failures), `:app:assembleDebug` (APK 66,333,341 bytes, rebuilt after removing the unused Bricolage/Instrument Serif/Manrope TTFs), `:app:lintDebug` (BUILD SUCCESSFUL).
- Emulator (Medium_Phone_API_37.0, 720x1600 @ 320dpi = 360dp), final APK installed: Backup stacked full labels, Notifications/Detection FlowRow full labels, budget stacked full labels, surface-effect tiles and accent labels seen on the phone build and emulator; Add/Edit quick-add full labels (side-by-side 1.1x, stacked 1.3x/2.0x) and two-line templates; Detail info rows at 1.1x/1.3x. Final 2.0x Detail stacked rows + top-bar title auto-size compiled/linted/installed; visual confirmation and the es/hi/pt-BR post-fix smoke check were interrupted because the session was wrapped up.
- Temporary QA captures (`inspect_*.png`) removed from `docs/screenshots/`.

### Blocked / carried forward
- Physical phone RZ8RA1ZQTTM went offline around 17:45 at 4% battery and did not return; post-fix phone recaptures were not possible. Affected `phone_*.png` files (Settings backup/notifications/budget/surface tiles, locale surface shots, 1.3x/2.0x Add/Edit/Detail/Settings) remain pre-fix and should be recaptured when a phone is reconnected. Earlier restoration on the phone (empty list, ocean/light/glass, font scale 1.1, density override 320, app locale `[]`, `POST_NOTIFICATIONS` revoked, QA files/jobs removed) was verified before it dropped; restoring `screen_off_timeout` from 1800000 to 600000 and a final open-app check remain pending.
- Unverified flows unchanged: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet two-pane, Paywall/Billing, auth/lock, live notification-action tap, native translation review.

## 2026-12-20 - Accent-aware text, calm aurora, Home dropdowns, Settings hub, reminder presets

### Changes
- **Contrast-first accent tokens:** `ColorMath.kt` gained `contrastRatio`, `ensureContrast` and `ensureContrastAll` (binary search toward black/white). `ThemeTokens.toTokens` now safens `muted` (>= 4.6:1 on background, surface, surfaceHigh) and `onHeroMuted` (>= 4.6:1 on heroStart/heroEnd). `withAccent` tints `surfaceHigh`, `inset`, ink (`onBackground`/`onSurface`, >= 7:1), `muted` (>= 4.6:1), `outline`, `outlineSoft`, `onHeroMuted`, `glassBorder` and `shadowTint`, and blends aurora stops toward the accent + canvas; `background` and `surface` stay identical to the base palette (light-mode accent test still passes). `onHeroMuted` is now contrast-safened against the hero gradient as well.
- **Calmer aurora:** `toTokens` pulls aurora stops toward the canvas (30% dark / 36% light) and clamps intensity to 0.78x (max 0.46). `AuroraBackdrop` AGSL blobs are wider (radii 0.70-0.82, accent glows 0.44/0.40), drift at roughly half the amplitude, animate over 44s (was 26s), and accent glows render at 0.52x opacity; `effectBoost` for Glass is 1.12 (was 1.55), `glassLift` 0.05 (was 0.14), overall cap 0.62 (was 0.96); fallback blob alpha 0.74/0.62 (was 0.92/0.74); `HeroSurface` glow alphas 0.24/0.18 (was 0.42/0.32).
- **Glass readability:** `glassSurface` GLASS tint overlay now `(tintAlpha * 0.80 dark / 0.68 light).coerceIn(0.34, 0.64)` (was `0.62/0.46` in `0.18..0.44`); blur fallback alpha 0.90/0.88; light top sheen 0.20 (was 0.34). Search field container/placeholder and unselected chips are more opaque.
- **Home filters:** new reusable `AppDropdown` and `AppToggleTile` (`SelectTile`) in `Inputs.kt` with token-styled M3 `DropdownMenu`, checkmark for selection, 60dp min-height triggers and auto-sizing values. Home's three horizontally scrolling chip rows were replaced by a 2x2 grid: Status, Sort, Category dropdowns + Agenda toggle.
- **Reminder presets:** new `LeadDaysPicker` chip row (On the day, 1, 2, 3, 5, 7, 14, 30 days, plus any legacy custom value) with live 9:00 AM preview text. Used in Settings > Defaults (saves immediately, shows saved status) and Add/Edit (replaces the 0-30 slider; validation and persistence unchanged).
- **Settings hub:** `SettingsScreen` is now a compact hub (Account, Premium, Security, Appearance, Defaults, Notifications, Backup) with live state summaries; each opens a focused sub-page with a glass top bar back button and system back handling. Appearance page holds mode/theme/accent/surface effect; Defaults holds currency, reminder presets and budget; existing dialogs, PIN setup, notification permission and backup launchers were preserved. Removed scroll-spy anchors, section offsets and the jump chip row.
- **Strings:** added 9 localized resources per locale (`filter_view_label`, `lead_on_day`, `lead_picker_hint`, `lead_preview_today`, plurals `lead_preview_days`, `state_on`, `state_off`, `backup_hub_body`) and rewrote `settings_summary_body`; `lead_preview_days` carries `one`/`many`/`other` for es/pt-BR. Each locale now has 539 strings + 9 plurals (548 resources).

### Verification
- `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (62 tests, 0 failures), `:app:assembleDebug`, `:app:lintDebug` green on JDK 17 after the final plural fix (APK 66,337,277 bytes, 20-12-2026 20:32:17; lint `MissingQuantity` warnings resolved). KSP required clearing `app/build/kspCaches` + `app/build/kotlin` and stopping the daemon to escape a classpath-snapshot mismatch after the first run.
- **Visual check blocked:** APK installed on `emulator-5554`, but the emulator was thrashing after an Android system "Updating..." pass (system_server ~238% CPU, memory 3.65/4.0 GB with swap, nexuslauncher also ANRing); launch stalled on the splash screen and ANR'd. A reboot was attempted and adb went offline permanently. No screenshots for this round were captured; physical phone RZ8RA1ZQTTM is still offline. Screen-level verification of the new Home grid, Settings hub/sub-pages and reminder chips remains pending on a healthy device; token math, backup keys and state logic are covered by the 62 unit tests and build/lint.

### Still open
- Physical-device visual pass for this round (Home dropdowns, Settings hub + sub-pages, Defaults reminder presets, Add/Edit picker, softened aurora/glass at 1.1x-2.0x, es/hi/pt-BR strings).
- Previous open items: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet two-pane, Paywall/Billing, auth/lock, live notification-action tap, native translation review, phone `screen_off_timeout` restore and final open-app check.


## 2026-12-21 - Rework round 2: calendar circle, interactive charts, form drafts, OCR, dock polish

### Changes
- **Calendar day cell:** `CalendarDayCell` is now a true circle instead of a rounded square: the outer target is `aspectRatio(1f)` + `clip(CircleShape)` with an unbounded ripple, and the face is a single centered circle (padded by `Spacing.xs`) carrying the selected fill or a same-size today ring. Day number + status dot are centered inside it, so the selected/today shape stays even at every row width.
- **Interactive charts:** `ForecastChart` gained tap/drag inspection - a dashed vertical guide, a highlighted point and a live date-range + amount readout replace the static axis labels while touching (resets on release); `CategoryDonutChart` hit-tests taps by angle/radius, thickens the selected arc, dims the others and swaps the center slot for the slice label + share until tapped again. Both keep their authored accessibility descriptions.
- **Dock highlight:** `DockTab` no longer scales/clips the whole icon+label column into an 18dp rounded rectangle. The selection is a fixed 44x28dp full capsule behind the icon only, with the label below it, animated tint and no layout-dependent blob. Labels stay auto-sized and non-ellipsized.
- **Bottom clearance:** new `dockClearanceWithInsets()` in `Dimens.kt` adds the live navigation-bar inset to `Layout.dockClearance`; Home, Calendar, Insights, Detail, Settings and Add/Edit content paddings use it, so the last row never hides under the floating dock + system bar. `EmptyState` was compacted (96dp icon, 16dp gap, `Spacing.lg` vertical padding) so its CTA clears the dock on first paint.
- **Custom date picker:** new `AppDatePickerDialog` (`ui/design/components/DatePicker.kt`) replaces the stock Material3 `DatePickerDialog` in Add/Edit: token surface + outline, month header with chevrons, locale week-start weekday row, 6-week grid with round day targets (selected fill, today ring), dimmed out-of-month days, localized month/day descriptions and Cancel/OK buttons.
- **Automatic form drafts:** new `FormDraft` + `FormDraftCodec` (`data/FormDraft.kt`) persisted as JSON in DataStore (`form_draft_json`). Add/Edit restores a matching draft on open with a localized "Unsaved draft restored" banner + Discard action, saves debounced edits (500ms) and again on back/dispose from `viewModelScope`, and clears the draft after a successful save. Separate from the notification-based `DetectedDraft`.
- **OCR accuracy:** `OcrParser` rewritten with real Unicode currency symbols (USD/EUR/GBP/INR/JPY/KRW/RUB/TRY/UAH/THB/VND plus US$/AU$/CA$/HK$/NZ$/S$/R$ variants) and ISO codes. It masks dates, times and card numbers before amount matching, scores amounts by receipt words (grand total/amount due/charged positive; tax/VAT/discount/card/qty negative), prefers the last amount on multi-amount total lines, rejects years and implausible values, and parses both `1,299.00` and `1299,00`. Merchant-name selection skips receipt/invoice/total noise; dates support ISO, dd/mm (with mm/dd fallback), `Aug 26, 2026` and `26 Aug 2026` with renewal-word scoring and card-expiry rejection.
- **Scan notice:** the receipt-review banner now auto-dismisses after 7s and has a Dismiss action instead of staying forever.
- **Reminder section:** the 9:00 AM lead preview sits in a subtle rounded surface with a bell icon rather than a bare line of text.
- **Bolder text:** `Type.kt` body/caption/title weights moved up one step (body Normal -> Medium, titles Medium -> SemiBold, labels SemiBold -> Bold) while keeping the same family and line heights.

### Verification
- `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (72 tests, 0 failures; 10 new in `FormDraftOcrTest`), `:app:assembleDebug` (APK 66,338,345 bytes, 21-12-2026 01:32:50) and `:app:lintDebug` green on JDK 17.
- KSP classpath-snapshot mismatch recurred repeatedly; clearing `app/build/kspCaches` (and stopping the daemon) before a build is the reliable workaround.
- Emulator `Medium_Phone_API_37.0` was fully stopped and cold-booted, then the app was uninstalled/reinstalled fresh and launched (onboarding -> Home) without crashes. Screenshots: fresh onboarding and empty Home with the new dock capsule.

### Still open
- Full visual matrix on the fresh install (calendar circle, chart interaction, date picker, draft banner, 1.3x/2.0x, es/hi/pt-BR) beyond the launch/Home smoke check.
- Previous open items: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet two-pane, Paywall/Billing, auth/lock, live notification-action tap, native translation review.

### Follow-up - forecast card cleanup (2026-12-21)
- Removed the "First / Largest / Heaviest month" text lines from the Insights forecast hero; it now shows only the amount due, charge count, graph and legend.
- `ForecastChart` accepts `ForecastSeries` and draws one colored line per subscription type (category color contrast-clamped against the hero surface) with a wrapping legend; `InsightsScreen` builds the series from per-category forecast buckets sharing one `today` with the total. The aggregate line is skipped when series are present; the area fill, peak dot, reveal and tap/drag readout remain.
- Verified on the emulator (Spotify item, dark theme): card renders `$11.99 due`, `1 charge`, mint line, axis dates and a "Subscription" legend without overflow. `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (72 tests) and `:app:lintDebug` green; `:app:assembleDebug` rebuilt.

### Follow-up - category legend truncation (2026-12-21)
- The "Yearly spend by category" card ellipsized legend labels ("Subscripti"). `CategorySpendRow` labels (Home) and the Insights donut legend now auto-size down instead of truncating, the Home donut shrank 96 -> 88dp and its gap `md` -> `sm`. Verified on the emulator with a Spotify item: "Subscription  $11.99" renders in full. `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (72 tests), `:app:assembleDebug` and `:app:lintDebug` green.

### Follow-up - spacing and centering fixes (2026-12-21)
- Donut legends: guaranteed gap between label and amount (`CategorySpendRow` + Insights legend) instead of the label running into the amount.
- Calendar day cell: the day number is centered on its own; the status dot is pinned to the bottom edge, so marked days no longer push the number off-center.
- Home header: added a 4dp gap between the "Renewals" title and its subtitle.
- Home category section: added `Spacing.sm` between "Spending by category" and its card.
- Verified on the emulator (Home header, category card, Calendar). `:app:assembleDebug`, `:app:testDebugUnitTest` (72 tests) and `:app:lintDebug` green.

## 2026-12-21 - UI.md: the UI engineering handbook

### Changes
- Added `UI.md` (1,487 lines after the same-day deep-reference expansion) as the permanent record of the UI work: architecture and theme pipeline, the independent design axes, semantic tokens, contrast automation, typography/spacing/motion/glass rules, the phase-by-phase method, 24 documented difficulties with root causes and lessons, the decisions to make at the start of a project, a procedure for adapting the method to other apps without copying the UI, the verification protocol, maintenance recipes, code-review guardrails, the documentation system, file map, glossary, anti-patterns and a definition of done. Part II adds deep dives on the token/theme engine, accent engine, surface effects/glass/aurora, typography, layout metrics, motion, component contracts, shell/navigation, every screen, the localization boundary, widget/notification theming, persistence/backup/form drafts, performance/accessibility, testing, verification practice, build-environment quirks, the full approaches catalog, the design review rubric, the variation procedure, a retrospective, a decision log and a quick index.
- Linked it from `README.md` next to `theme.md` (visual spec) - `UI.md` is the process/lessons companion.

### Notes
- No source code changed; build/test state is unchanged from the last green run.

## 2026-12-21 - Improvement round: security, reminders, search, calendar and chart polish

### Applied
- **PIN hardening:** `PinHasher` now stores `pbkdf2$<alg>$<iterations>$<salt>$<hash>` (PBKDF2, 120k iterations, 16-byte salt, 256-bit key; HMAC-SHA256 where the platform supports it, HMAC-SHA1 on older APIs). Legacy `salt:sha256` PINs still verify, and `AppViewModel.verifyPin` re-hashes them transparently after a successful unlock (`needsUpgrade`).
- **Reminder reconciliation:** `BootReceiver` now reschedules on boot, timezone change, manual time/date change and app update (the 9:00 AM trigger is local time), not just boot.
- **Predictive back:** enabled via `android:enableOnBackInvokedCallback="true"`.
- **Forgiving search:** `HomeQuery` matches tokens and in-order subsequences ("spfy" finds "Spotify Premium"), case-insensitively, on name/category/currency.
- **Interactive bars:** `MonthlyBarsChart` selects a bar on tap and swaps its month label for the formatted amount.
- **Calendar month picker:** tapping the month title opens a year-stepper + 12-month grid dialog.
- **Manage subscription:** active subscription/trial items get an action that opens the Play subscription-management page.
- **Tests:** new `HardeningTest` (PBKDF2 + legacy PIN formats, money hundredths contract, 400-case fuzz of OCR/money/backup parsers, fuzzy search) and the PIN round-trip test updated to the new format. 77 tests total.

### Deferred (documented backlog)
- Payment history/archive, bulk actions/multi-select, per-item reminder time, grouped notifications, widget size/quick-add variants, user-defined templates, encrypted backups, onboarding demo data, CSV import, scheduled local backups, recent searches, month-over-month Insights trend, TalkBack pass, RTL audit, dynamic color, tablet two-pane verification.
- Known limitation: amounts are stored as hundredths of the major unit for every currency, so 3-decimal currencies (KWD/BHD) cannot be entered with full precision. Fixing that needs an ISO-exponent data migration and a backup version bump.

## 2026-12-21 - Insights fixes, interactive 90-day forecast, Excel export

### Applied
- **Donut legend (physical phone bug):** the "Yearly spend by category" card stacked the donut over a full-width legend. Labels use `bodyMedium` with `weight(1f)`, up to 2 lines and no `TextAutoSize` shrinking, so "Subscriptions"/"Insurance" no longer clip or shrink; the amount stays right-aligned. Donut is 156dp with an auto-sized center total.
- **Forecast hero:** removed the decorative 34x4dp handle pill and its spacer above the amount due. Insights subtitle now reflects the selected 30/90/180/365 window instead of always saying "Next 90 days".
- **Monthly budget forecast:** replaced the static text under "Monthly budget" with `ForecastMonthsBlock` - one tappable bar per calendar month in the next 90 days (first month preselected), a header for the selected month total, a tappable row per charge (opens the item detail), a short tap hint, an empty-month message, and a "Set budget" action when no budget is configured. Backed by new `BudgetGuardrail.ChargeEvent`/`events()` (the forecast total now reuses `events()`), and `MonthlyBarsChart` gained an `onBarSelected` callback plus a bottom-aligned bar slot so tall bars never push the label row out of view.
- **Excel (.xlsx) export:** new dependency-free `domain/ExcelExport.kt` writes a real OOXML workbook via `ZipOutputStream` (content types, rels, workbook, styles with a `#,##0.00` numFmt and header/title fills, frozen header rows, escaped inline strings, numeric money cells). Sheets: **Summary** (last year, this year to date, rest of this year predicted, full year by currency; monthly and category breakdowns), **Renewals** (all items incl. status/cancel data), **Schedule** (every occurrence from Jan 1 last year through Dec 31 this year, tagged Past/Predicted, sorted), **Price history**. Occurrences walk each item's recurrence backward via new `RenewalAnchor.retreat` (anchor-day clamping, month-end/leap-safe) and forward via `advance`, clamped to start date and window; cancelled items stop at the cancellation day, paused items contribute history only. Wired through `RenewalRepository.exportAllPriceHistory()`, `AppViewModel.exportExcel()`, `AppViewModel.postMessage`, `UiMessage.ExcelExported`/`ExportFailed`; export buttons in Insights (next to Year recap) and Settings -> Backup using SAF `CreateDocument` with `renewals-report-<year>.xlsx` / `renewals-report.xlsx`. 5 new strings added to all 4 locales (549 strings + 9 plurals each).
- **Tests:** new `ExcelExportTest` (occurrences back-walk/tagging, paused/cancelled filtering, `retreat` anchors incl. month-end and leap day, workbook XML well-formedness + sheet names + escaped text + numeric values, empty dataset); `V23OverhaulTest` message mapping list updated. 82 tests total.

### Verification
- `:app:testDebugUnitTest` 82 tests / 0 failures; `:app:assembleDebug` green (APK 66,343,001 bytes); generated workbook parsed with `openpyxl` (4 sheets, expected rows/values); `:app:lintDebug` green (report written, no errors).
- Installed over the existing app on the physical phone (`RZ8RA1ZQTTM`, data kept) and verified on device: Insights donut legend shows full labels ("Subscriptions", "Insurance") with amounts; forecast hero has no handle line; budget forecast shows month bars with the first month selected, tapping March selected it and swapped the header/list; "Export to Excel" opened the system save dialog and wrote `/sdcard/Download/renewals-report-2026.xlsx` (6,193 bytes), pulled and parsed with `openpyxl`: Summary/Renewals/Schedule/Price history present, 5 renewals and 4 scheduled charges (all predicted inside Dec 2026 because the phone's items started 2026-12-20; last year / this year to date correctly 0).

## 2026-12-21 - Same-day follow-up: forecast type scale + Home card fixes (physical phone)

### Applied
- **Forecast block typography:** `ForecastMonthsBlock` now uses one hierarchy instead of mixed roles: "Next 90 days" (`titleSmall`) and "12 charges" (`bodySmall` muted) on one row, total on `headlineSmall`; bar labels fixed `labelSmall` (removed per-bar 9-12sp `TextAutoSize` from `MonthlyBarsChart` so neighbouring labels no longer render at different sizes; ellipsize only); tap hint is `bodySmall` with a 16dp info icon; month header + amount both `titleSmall`; charge rows use `titleSmall` name / `bodySmall` category / `labelLarge` amount, day + month consistent. All rows are localized through existing strings (no new resources).
- **Home donut overflow:** `SpendGlance` donut enlarged to 100dp (stroke 11dp); the center slot is bounded to 62dp with a step-based `TextAutoSize` (7.5-12sp, single line) for the total and item count, so "£1,907.76" stays inside the ring. `CategoryDonutChart`'s selected-slice center block is width-bounded to 56% of the chart.
- **Home clipped meta ("One-time · Fre"):** `RenewalListCard` and `IosRenewalRow` render recurrence + amount as one wrapping `Text(recurrence + " · " + amount, maxLines = 2, Ellipsis)` instead of two hard-clipped single-line cells; `MetaDot` removed. Wide actions (Mark paid) can no longer clip the amount.

### Verification
- Combined `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`: BUILD SUCCESSFUL; 82 tests / 0 failures; APK 66,343,001 bytes; lint report written with no errors. (Local toolchain note: Gradle must use the provisioned JDK 25 via `-Porg.gradle.java.installations.paths=...` because VS Code's bundled JRE lacks `jlink.exe` and breaks `JdkImageTransform`.)
- Installed on the physical phone (`RZ8RA1ZQTTM`) and verified from screenshots (`docs/screenshots/phone/home_fixed.png`, `home_fixed2.png`, `insights_fixed2.png`, `insights_fixed3.png`): Home donut centers "£1,907.76 / 5 items" inside the ring; Upcoming shows "One-time · Free" and wraps "Monthly · £110.00" cleanly; Insights "Next 90 days" header/charge count share a row, bars label at one size, month header + rows use the uniform hierarchy.

## 2026-12-21 - Calendar dots + forecast block type unification (physical phone)

### Applied
- **Calendar day cells:** the number and status dot now share one centred `Column` with a constant-height dot slot (always present, even on days without a dot) inside a larger circular face (2dp inset instead of 8dp; 5dp dot, 2dp gap below a 17sp line box). Dots keep clear space below the digits on every day — one- or two-digit, dotted or not — and dates sit at the same height regardless of whether they carry a dot. Previously the face was only ~25dp tall with the dot pinned at the bottom edge, so dots touched/overlapped the bottoms of digits on some dates and not others.
- **Forecast block type scale:** removed the remaining mixed styles in `ForecastMonthsBlock`: every primary line (month header + amount, item name, day number, row amount) is `titleSmall` (amounts with tabular figures), every secondary line (month abbreviation under the day, category, charge count, tap hint) is `bodySmall` muted, and `labelSmall` is used only for chart axis labels. The day column (46dp) and name column now share the same primary + 4dp + secondary structure so "Dec" and "Insurance" baselines line up. Previously "Dec" was `labelSmall` SemiBold while "Insurance" was `bodySmall` Medium, and row amounts used `labelLarge` Bold (heavier than the item name) with an extra 4dp spacer only in the name column.

### Verification
- Combined `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`: BUILD SUCCESSFUL; 82 tests / 0 failures; APK 66,343,001 bytes; lint report written with no errors.
- Installed on the physical phone (`RZ8RA1ZQTTM`) and verified from screenshots (`docs/screenshots/phone/calendar_fixed.png`, `forecast_fixed.png`): 21/22/23/27 dots sit below their digits with the same gap and no overlap; forecast month header, day/month and name/category stacks are aligned and on one consistent hierarchy.

## 2026-12-22 - v2.4: payment history + undo, multi-reminders, encrypted scheduled backups + import preview, bulk actions + custom templates

### Applied
- **Payment history (Room v5):** new `payment_records` table (`PaymentRecord`: itemId, itemClientId, itemName, amountMinor, currencyCode, paidAtEpochMs, dueEpochDay) written on every mark-paid (single and bulk); amount and currency are snapshotted at charge time so editing a renewal never rewrites history. Undo of a mark-paid deletes exactly the rows that action created. Detail shows a Payment history card; Insights adds `PaymentHistorySection` (payment count, latest 8 per item, "N older payments" plural).
- **Undo covers every destructive action:** `UndoPrompt` generalized to `DELETED / MARKED_PAID / CANCELLED / PAUSED` with `extraRestores` and `paymentRecordIds`; bulk variants share the same prompt. `RenewalRepository.restoreAll` re-inserts items under their original ids (`insertWithId` on REPLACE), re-creates price-history baselines for deletes and deletes undo-created payment rows.
- **Multi-reminders:** `renewal_items` gains `reminderTimeMinutes` (default 540 = 9:00) and `extraReminderLeadDays` (CSV). New pure `domain/ReminderPlan` parses/encodes leads, plans slots and collapses lead days that clamp onto the same resolved day (preferring the primary lead) so one item never double-alerts. `ReminderScheduler` enqueues one unique work per `(itemId, leadDays)` slot (`reminder_<id>_<lead>`), snooze uses slot `-1`; `ReminderWorker` validates the slot still belongs to the item, posts one grouped notification per slot and rebuilds an InboxStyle summary that excludes itself. Add/Edit gets a `TimeInput` time picker and `MultiLeadDaysPicker` chips with a live "time · leads" preview; Detail shows the real reminder time and every lead label.
- **Encrypted scheduled backups:** `BackupCrypto` (Android Keystore AES-256-GCM), `LocalBackupStore` (`RNWB1` magic + 12-byte IV + ciphertext in `filesDir/backups`, atomic write, newest 14 kept), `ScheduledBackupWorker` (unique periodic work, 1-30 day interval synced from settings and re-applied on boot). Settings -> Backup gains a scheduled backup card (switch, interval chips 1/3/7/14/30, last run, Back up now, Restore latest local backup) with file IO on `Dispatchers.IO`.
- **Import preview + merge/replace:** `Backup.importJsonDetailed` returns items, payments, templates, settings, skipped and version. `AppViewModel.buildImportPreview` compares against current data (clientId + stable `duplicateKey` = name + price + due date + currency); Settings shows a preview dialog (new vs already in list, payments/templates), then Merge or a DANGER "Replace all" (`applyImport(preview, replace)`). Merge skips duplicates; replace cancels old reminders, clears all data and re-seeds ids.
- **Bulk actions:** long-press a Home or Calendar card to enter multi-select (`BulkSelectionState`); a floating glass `BulkSelectionBar` overlay shows the count, Select all/Clear/Close and Mark paid/Pause/Cancel/Delete. Every action reuses the undoable ViewModel bulk methods.
- **Custom templates:** new `custom_templates` table. Save the current Add form as a named template (dialog), apply it from the quick-add chips (key `custom_<id>`), delete it from Settings -> Backup.
- **Backup v8:** items (+ reminder fields), payments, templates and settings. v1-v7 payloads still import because the new fields are optional on read.

### Notes
- Room v5 migration verified against the committed schema JSON (`app/schemas/.../5.json`); no destructive fallback.
- Known limitations kept in the backlog: amounts are hundredths for every currency; custom templates store only the primary reminder lead; the import skipped count covers rejected item rows only.

### Verification
- `:app:testDebugUnitTest` 92 tests / 0 failures; `:app:assembleDebug` green (APK 66,375,809 bytes); `:app:lintDebug` green (0 errors, warnings are the pre-existing resource/manifest categories).
- Physical phone (`RZ8RA1ZQTTM`, 360dp, font 1.1x): Home long-press -> bulk bar (count, Select all 6, Clear, Mark paid/Pause/Cancel/Delete), bulk Pause -> Undo restores, single Mark paid -> Detail payment history card + Insights payment history, Undo removes the payment row, Add/Edit time picker + multi-lead preview + save/apply/delete custom template, Settings -> Backup scheduled switch + intervals + "Back up now" (encrypted `RNWB1` file verified with `run-as`) + restore-latest -> import preview -> Merge, "Replace all" from a fresh backup.
- Carry-forward (phone disconnected during the round): bulk Mark paid/Cancel/Delete + undo, font 1.3x pass of the new typography, restore round-trip after deleting an item, worker interval firing, es/hi/pt-BR smoke - tracked in `docs/UI_QA_CHECKLIST.md`.

## 2026-12-22 - Typography normalization pass

### Applied
- **One role per element class, app-wide:** `titleSmall` for every card title, in-card section header, list row title and form group header; `titleMedium` reserved for dialog/list option rows; `bodySmall` for all secondary/meta/helper text; `labelMedium` only for chip/pill text, compact button labels and inline actions; `labelSmall` for status pills, badges, count pills and chart axis labels; `overline` only for eyebrows.
- **Form group headers fixed:** Add/Edit used `Overline` (11sp uppercase) for SERVICE/BILLING/DATE/REMINDER/TEMPLATE/NOTES - smaller than the 13sp field labels under them. They are now `FormSectionLabel` (`titleSmall`, sentence case).
- **Amounts unified on the `money*` roles:** standalone row amounts previously rendered in 12 different roles (`labelLarge`, `labelMedium`, `titleSmall`, `bodyMedium`, `bodySmall`...). Now every standalone row amount is `money` (tabular figures), card hero amounts `moneyLarge`, the biggest figure on a screen `moneyHero`.
- **Autosize bounded:** `AppButton` labels could shrink to 9sp - compact buttons now use `labelMedium`, regular `labelLarge`, and the floor is 12sp; top-bar titles floor 9sp -> 13sp; slider values and category spend row labels are fixed roles instead of auto-shrinking.
- **Forecast hero:** "£476.94 due" rendered the word "due" at 32sp. The localized template is preserved but only the amount renders at `moneyHero`; the surrounding words use `bodySmall` (colour-split, baseline-aligned).
- **Duplicate title:** Insights pushed from Calendar showed the top-bar "Insights" title and the displaySmall "Insights" title stacked; the big title now only renders in tab mode.
- **Placement rhythm:** screen title -> subtitle gap unified at 4dp on Home/Calendar/Insights/Settings; row title -> meta 4dp; icon -> text 12dp; `ScreenMetrics` COMPACT left at the shared 20dp content edge.

### Verification
- `:app:compileDebugKotlin` green (after one environment daemon crash caused by physical memory exhaustion - not a code failure); `:app:testDebugUnitTest` 92 tests / 0 failures; `:app:assembleDebug` green (APK 66,375,809 bytes); `:app:lintDebug` green (0 errors) with `--max-workers=2`.
- No on-device pass of the new typography yet: the phone disconnected from USB during the round. Carry-forward items are in `docs/UI_QA_CHECKLIST.md` (includes restoring the phone font scale to 1.1x, which was raised to 1.3x for the bulk-bar check).

## 2026-12-22 - App size reduction (66.4 MB debug -> 6.0 MiB release)

### What was big
- The 66,375,809-byte debug APK carried ~39 MB of `libmlkit_google_ocr_pipeline.so` across 4 ABIs plus a 1.42 MB OCR model asset (bundled ML Kit), ~49 MB of uncompressed unminified dex, and a 1.58 MB `resources.arsc`.

### Applied
- **Release shrinking:** `release` keeps `optimization.enable = true` and adds `isShrinkResources = true` with explicit `proguardFiles(proguard-android-optimize.txt, proguard-rules.pro)`. New `app/proguard-rules.pro` keeps enums persisted by name (Room converters, backup JSON, drafts, reminder extras), WorkManager workers, and Kotlin serialization generated serializers/companions. Room, WorkManager, Firebase and ML Kit consumer rules already cover the DB impl, workers and `ComponentRegistrar` reflection.
- **OCR via Play services:** replaced `com.google.mlkit:text-recognition:16.0.1` with `com.google.android.gms:play-services-mlkit-text-recognition:19.0.2` - same on-device Latin model and accuracy, delivered/cached by Google Play services (first scan may trigger a model download; failures already show the localized scan error). All OCR native libs and the model asset leave the APK; `INTERNET` is already in the merged manifest.
- **Dead dependencies removed:** `lottie-compose` and `androidx.window` had zero call sites.
- **Resources:** `androidResources.localeFilters = en, es, hi, pt-rBR` strips unshipped library translations; resource shrinking removes unused resources.
- **Local release signing:** when `key.properties` is absent, `release` falls back to the debug signing config so the minified APK installs over the existing debug install (same key, same versionCode). Add `key.properties` with the upload key before publishing; never ship the fallback.
- **Files:** `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/proguard-rules.pro` (new), `ocr/MlKitTextRecognizer.kt` (KDoc), `README.md`, `plan.md`, `context.md`, `docs/UI_QA_CHECKLIST.md`.

### Result
- `app-release.apk`: **6,258,248 bytes (5.97 MiB / 6.26 MB)** vs the 66,375,809-byte debug baseline - **-90.6%**; uncompressed 13.07 MB. Release dex 11.1 MB uncompressed (~4.67 MB packed), `resources.arsc` ~0.42 MiB, two Plus Jakarta Sans TTFs 0.34 MB, remaining native libs ~40 KB.
- Rebuilt `app-debug.apk`: **21,043,958 bytes (20.07 MiB)**, down from 63.3 MiB because the bundled OCR libs are gone.
- Shrunk-dex check: `TextRecognition`, `TextRecognizerOptions`, `TextRegistrar`, `MlKitInitProvider`, `Recurrence`/`RenewalCategory` (all constant names), `ReminderWorker`, `AppDatabase_Impl`, `MlKitTextRecognizer`, `RenewalWidgetReceiver`, `MainActivity` and `RNWB1` are all present. apksigner confirms the local release is signed with the Android Debug certificate (expected fallback).

### Verification
- `:app:assembleRelease` green (includes `lintVitalRelease`); `:app:testDebugUnitTest` green after the dependency swap (92 tests, 0 failures, 0 errors); `:app:assembleDebug` green.
- Environment notes: the first release attempt was killed by the tool's 10-minute timeout; a debug-test attempt hit a physical-RAM daemon crash on the 7.5 GB machine and succeeded on retry with `--max-workers=1`, Gradle heap 1536m and Kotlin daemon heap 1024m.
- Pending on-device (phone offline): install `app-release.apk` over the debug install, confirm data survives, smoke Home/Insights/Calendar/Settings, receipt scan via the Play services OCR model, Back up now / Restore latest, widget and installed size - tracked in `docs/UI_QA_CHECKLIST.md`.

