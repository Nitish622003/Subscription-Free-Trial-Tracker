# Context — Subscription & Free-Trial Tracker

> Single source of truth for *all* context. Update this file whenever anything here changes.
> Last updated: 2026-07-27 (v1.2 batch: foundation + billing + engagement). Previous: 2026-07-27 (v1.1).

## 1. What we're building

- **Product:** A global Android app that stops users getting surprise-charged when free trials end or subscriptions renew.
- **One-liner:** "Never get charged again for a trial you forgot about."
- **Angle:** Subscription-first (sharper Play Store ASO), with a general "renewals vault" inside the same engine (warranties, insurance, licence/domain renewals).
- **Working title:** Renewal Tracker — **final app name TBD** (must be checked for Play Store uniqueness/trademark before launch).

## 2. Who it's for

- Every smartphone user, every country (global audience). English-first UI.
- Anyone with 3+ subscriptions/trials: streaming, music, AI tools (ChatGPT etc.), gyms, apps.
- Pain = direct money loss → willingness to pay for prevention.

## 3. Locked decisions (user-confirmed 2026-07-26)

| Decision | Choice | Rationale |
|---|---|---|
| Niche | Subscription-first, vault features inside | Sharper ASO keywords; same data model serves both |
| Monetization | Freemium premium subscription, **no ads in v1** | Ads need SDK + heavier Data Safety; hurt trust in a finance-adjacent app |
| Backend | **v1.1: Firebase Auth (identity only) + local-first data.** Items stay on-device; cloud sync deferred to v1.2. (Supersedes the v1.0 fully-offline/no-accounts decision below.) | User chose Firebase Auth + Both auto-import (D1–D6, serial) |
| Sync | Deferred to v1.2 (Firestore) | Auth-only in v1.1; merge rules modelled in `sync/` but `NoOpSyncEngine` default |
| Auth UX | **Guest-first** — app usable signed-out; sign-in prompted from Settings | D1-A: no install friction |
| Auto-import | **Notification Listener (opt-in, draft-only) + Receipt OCR (ML Kit)**; manual entry stays | D3-A/D5: nothing auto-saves; user confirms drafts |
| Crash reporting | **No third-party crash SDK in v1**; rely on Play Console Android Vitals + local QA logs | Privacy-first stance, zero extra Data Safety collection beyond Auth email |
| Language | English v1; es/pt-BR/de/hi later if traction | Global but staged |

## 4. Hard constraints

- **Solo developer**, ~3–4 weeks of part-time evenings.
- **Offline-first data**: items work with no network. Auth needs network (Firebase); guest mode fully offline.
- **No bank sync** (Plaid etc.): expensive, mostly US-only, heavy compliance. Manual entry + templates + on-device detection instead. Android cannot read subscriptions inside other apps (sandbox) — detection works only via notifications the user opted to share.
- **Permissions:** `POST_NOTIFICATIONS`; Notification Listener is a **Settings grant** (not runtime) — opt-in only, allowlist-gated, draft-only. No broad storage/camera permissions (photo picker + GetContent need none).
- Money stored as **integer minor units** (paise/cents) + ISO currency code — never floats.

## 5. Tech stack (current project state)

- Jetpack Compose + Material 3 (template already in repo: `app/src/main/java/com/app/myapplication/MainActivity.kt`)
- `minSdk 24`, `targetSdk/compileSdk 37`, Kotlin, Java 11 source compat
- To add: Room (persistence), Navigation Compose, DataStore (settings), WorkManager (reminders), Lifecycle ViewModel
- Architecture: single-module, MVVM (see `idea-implementation-architecture.md`)

## 6. Play Store facts to remember

- **New personal developer accounts:** must run **closed testing with 12+ testers for 14 days** before production access → recruit testers during Week 3 of the build, start the clock early.
- Data Safety form: **v1.1 change — account email is collected (Firebase Auth).** Declare: personal info (email) collected for account functionality, data encrypted in transit, not sold/shared. Local items/drafts are NOT uploaded (auth-only). Still needs a hosted privacy policy URL (e.g. GitHub Pages). Notification-access usage must be declared honestly.
- Content rating questionnaire; target audience 18+ is fine; declare "no ads".
- ASO keywords to target: *subscription tracker, free trial reminder, renewal reminder, money saver*.

## 7. Repository layout

- `D:/APP_BRAIN_STORM/app/` — the Android app module
- `D:/APP_BRAIN_STORM/log.md` — chronological build log (every task)
- `D:/APP_BRAIN_STORM/context.md` — this file
- `D:/APP_BRAIN_STORM/idea-implementation-architecture.md` — idea + implementation + architecture planning

## 8. Open items / TODOs

- [ ] Final app name + package id change (`com.app.myapplication` → production id) before release build
- [ ] Free-tier item limit (tune after ASO/competitor check)
- [ ] Final popular-template list (50+ services, icons via template keys — no trademarked logo assets shipped)
- [ ] Privacy policy hosting URL
- [ ] Recruit 12+ closed-test testers (Week 3)
- [ ] Play Console: app created, Data Safety, content rating, listing assets (icon, feature graphic, screenshots)

## 8b. Build status (updated 2026-07-27 — calendar month view pushed; last green checkpoint a0db842; user device-verifying meanwhile)

### Calendar month view (latest)
- ✅ **Fourth tab:** Calendar destination (bottom bar + rail) with Monday start grid, month paging, Today jump, saveable month/day state.
- ✅ **Occurrence engine:** pure CalendarOccurrences expands monthly/weekly/custom/yearly/one-time anchors into a month, paused excluded, per currency totals, covered by V19CalendarTest (written, not run).
- ✅ **Day cells:** selected/today fills, primary dot for any due, red dot for due within 2 days, spring press, merged TalkBack summary. Selected day list reuses RenewalCard with Mark paid.
- ⏳ **Verify at next checkpoint:** compile/lint, then device pass (paging feel, dots at 1.3x font, Mark paid roll forward from calendar).
- ✅ **Widget follows palette:** Glance widget colours derived from saved themeMode + appThemeKey schemes.
- ✅ **Backup v4:** export includes settings (currency, lead, theme mode, palette, budget); import restores them defensively. Old backups still load.
- ✅ **System bars + splash:** bars track scheme background and brightness; XML colours cleaned (stock purple/teal gone, paper background).
- ✅ **Picker preview card:** live mini preview under the swatches.
- ⏳ **Verify at next checkpoint:** compile/lint, widget recolor timing, fresh install restore, bar matching per palette.
- ✅ **Type pairing:** Fraunces serif for display/headlines/titleLarge, Plus Jakarta Sans for body/labels. Both bundled variable fonts.
- ✅ **Palette:** soothing sage and sand, softer contrast, no purple, dynamic color off. Dark background deepened.
- ✅ **Libraries:** Haze 1.7.3 (glass blur), Compose Shimmer 1.3.3 (skeletons), Lottie Compose 6.7.1 (added, assets pending). Gradle sync verified.
- ✅ **Surfaces/motion:** ambient glow backdrop, glass bars, clay hero gradient, soft cards, spring route/page transitions, card press spring.
- ⏳ **Verify at next checkpoint:** compile + on device feel (glass blur over lists, shimmer, serif headlines at 1.3x font, low end smoothness).

### v1.11 feature integration
- ✅ **Insights tab:** new top-level destination with 30/90/180/365-day forecast windows (saveable), hero due-total + first/largest/heaviest-month highlights, reusing StatsSection below.
- ✅ **Forecast engine:** `Forecast` gains largest-charge + heaviest-month (defaults keep old callers valid); covered by `V18ForecastTest` (written, not run).
- ✅ **Billing destination:** premium status card + Restore + plans entry + trust line; Settings Premium CTA routes here first.
- ✅ **Localisation:** insights/billing/forecast-window strings in base+es/pt-BR/hi. Static analysis clean; **no build** (user verifying prior build on phone). Next: checkpoint for v1.10+v1.11.

### v1.10 motion pass
- ✅ **Route transitions:** NavHost wrapped in subtle slide+fade `AnimatedContent` (220/160ms); two-pane detail logic unchanged.
- ✅ **Onboarding:** per-page vertical slide+fade for sample/story cards.
- ✅ **Charts:** annual donut sweep-in (750ms) + category bars animate (600ms), one-shot settle only.
- ⏳ **Verify next checkpoint:** compile/lint/tests for v1.10 + device feel (back-nav smoothness, reduced motion, 1.3× font overflow).

### v1.9 QA hardening
- ✅ **State preservation:** Home search/filters/sort/agenda + lazy-list scroll saveable; Add/Edit draft fields + epoch-day date saveable (OCR/template/picker consistent); two-pane selected detail saveable; Auth fields, onboarding page, Detail delete dialog saveable.
- ✅ **Accessibility semantics:** card merged summary + Button role, budget percent description, chart summary description, Detail loading description + Active-switch label (all localized base/es/pt-BR/hi).
- ✅ **Tactile/motion:** LongPress haptics on card tap/Mark-paid/Snooze/toggle/Subscribe; budget bar animates (650ms); Detail loading skeleton blocks; Paywall yearly selected by default with highlighted selected card.
- ✅ **Checkpoint build (2026-07-27):** v1.9 pushed (`ac00bfe`); fixed composable click-lambda compile error + 5 lint locale errors → **28/28 tests, lint clean, debug+release green (unsigned)**. Known-green base through v1.9.
- ⏳ **Still pending:** rendered/device pass per `docs/UI_QA_CHECKLIST.md` (rotation/fold, TalkBack, haptic feel, skeleton look, dark contrast); native translation review; signed release (keystore) + Play listing/Billing/Firebase launch blockers.

### Previous batches
- ✅ **Home hero:** primary spend in tinted 22dp hero surface (displayMedium bold, accent rule, summary inside); empty state as bordered card.
- ✅ **Cards:** 18dp corners, soft shadow, 50dp tiles, larger type, price stack; urgent ≤2d active cards get error border+pill.
- ✅ **Rhythm/Detail:** section headers get accent rule; Detail header = eyebrow + large name + primary price, pill in top bar.
- ✅ **Adaptive/previews:** two-pane requires max≥600dp & min≥320dp, pane padding; `FormFactorPreviews` (Phone/Phone-dark/Foldable/Tablet/Desktop) for card QA.
- ⏳ **Honest status:** looks materially more presentation-grade in code, but **not device-verified** — run `docs/UI_QA_CHECKLIST.md` previews/device + checkpoint build before claiming world-class.

### Previous batches
- ✅ **Adaptive:** `androidx.window` wired; ≥600dp uses NavigationRail + two-pane Home(list)↔Detail(pane) with deep-link pane routing; narrow layout unchanged.
- ✅ **Scanability:** Settings summary + jump chips (scroll offsets), Home “Quick actions” label, Detail “Actions” header.
- ✅ **Onboarding:** page-1 saved-money story card (localized title/body/chip) under the sample card.
- ✅ **Localisation coverage:** domain `Validation` returns stable `val:*` keys mapped via `ui/ValidationMessages` (Add/Edit + Auth); `ReminderWorker` title/body/actions/channel localized with locale dates.
- ✅ **Paywall:** yearly savings-vs-monthly line computed from live Play prices (only when true) + trust line above terms.
- ✅ **Rendered QA:** `docs/UI_QA_CHECKLIST.md` added (previews + device/font-scale/TalkBack/adaptive/notification passes). `V17BestInClassTest` written.
- ⏳ **Still pending:** Gradle checkpoint build; actually running the checklist on device/preview; native review of es/pt-BR/hi; Firebase error-string mapping if Firebase goes live.

### v1.6 insights
- ✅ **Monthly budget guardrail:** optional primary-currency budget (`SettingsRepository.monthlyBudgetMinor`, DataStore-capped) with Settings → Defaults editor (save/clear/validation) and Home stats status card (under/near ≥80%/over, remaining/over-by, progress bar). No FX conversion.
- ✅ **90-day forecast:** pure `BudgetGuardrail.forecast` expands recurring charges in the primary currency; Home card shows total due, charge count, and first upcoming item/date (or empty state).
- ✅ **Yearly recap share:** `ShareReport.buildYearRecap` (yearly/monthly run-rate, active count, biggest item, 90-day total, top categories) + Stats “Year recap” share button.
- ✅ **Localisation/tests:** budget/forecast/recap strings in base+es/pt-BR/hi; `V16InsightsTest` written (not run). Static analysis clean on changed files; Gradle checkpoint still deferred.

### Previous batches
- ✅ **Real localisation wiring:** es/pt-BR/hi translations for extracted UI strings (no longer English copies for those keys); Home/Detail/AddEdit/Drafts/Auth/Settings/Stats/Onboarding/Paywall/navigation/lock/widget use resources. Category/recurrence/relative-date/agenda labels localized.
- ✅ **Add/Edit:** sticky bottom save bar, IME padding/actions, localized validation/OCR messages, flowing chips.
- ✅ **Accessibility:** localized icon descriptions, 48dp targets on key actions, FlowRow wrapping for translated chips at large font scales.
- ✅ **Settings:** Defaults + Backup grouped into bordered cards; status copy localized.
- ✅ **Onboarding:** per-page benefit bullet + localized copy/actions.
- ✅ **Paywall:** yearly “Best value” badge, conditional monthly-equivalent line, secure-payment note.
- ⏳ **Verification pending:** no Gradle run for v1.5 (user instruction); static analysis clean for changed files. Next: checkpoint build + device/font-scale/TalkBack/native-translation review + listing assets/adaptive layout decision.

### Previous batches

### Latest pushed batches (build pending)
- ✅ **Google Sign-In:** Credential Manager flow behind Firebase + `GOOGLE_WEB_CLIENT_ID`; version-safe implementation avoids googleid 1.2.1 Kotlin-2.4 metadata on Kotlin 2.2.10.
- ✅ **Annual chart:** pure `AnnualReport` + Canvas donut in Home stats.
- ✅ **Backup v3:** detailed import result/skipped count, duplicate dedupe, export timestamps; v1/v2 compatibility.
- ✅ **Home productivity:** text/status/category filters, date/name/cost sorting, date-window agenda groups, duplicate item action.
- ✅ **Appearance:** persistent System/Light/Dark theme preference.
- ✅ **CSV export:** spreadsheet-safe export with formula-injection guard.
- ✅ **Widget:** each upcoming row deep-links to its item detail; repository refreshes on update/delete/active-toggle/import.
- ✅ **Localisation:** v1.5 replaced es/pt-BR/hi English fallbacks with real translations for extracted UI strings and wired remaining main screens to resources.
- ✅ **Checkpoint build (2026-07-27):** googleid removed from compile classpath (Kotlin 2.4 metadata vs compiler 2.2.10; runtime via play-services-auth) → **24/24 unit tests pass, debug+release green (unsigned).** Known-green base locked before UI hardening.

### v1.2 batch (slices 1–3; slice 4 cloud sync deferred by user)

### v1.2 batch (slices 1–3; slice 4 cloud sync deferred by user)
- ✅ **Foundation:** production `applicationId com.nitish.renewals`, versionCode 2 / 1.1.0, conditional release signing via root `key.properties` (create keystore with keytool → `assembleRelease` signs automatically), new deep-green adaptive launcher icon (+ monochrome themed layer).
- ✅ **App lock:** biometric/device-credential unlock (`FragmentActivity` prompt) with optional 4–8 digit PIN fallback (salted SHA-256 in DataStore), Settings → Security; lock gate resolves before first frame (no content flash). Device must have biometrics enrolled or a PIN set.
- ✅ **Monetization:** Play Billing (`premium/BillingManager`, products `premium_monthly`/`premium_yearly` — **create in Play Console**), paywall screen with live prices + Restore, premium cached offline, free limit 10 unless premium. Fails soft until products exist.
- ✅ **Engagement:** Glance home-screen widget (monthly total + next 3, refresh on add/mark-paid/snooze), shareable text spend report (Home → Share), localisation scaffolding (`values-es`, `values-pt-rBR`, `values-hi` for new strings; full extraction TODO).
- ✅ **Build/tests:** 17/17 unit tests pass; debug+release green (release unsigned until keystore exists). **Process rule (user): no per-fix builds — one checkpoint build per significant turn.**

### v1.1 (previous)

### v1.1 additions (D1–D6)
- ✅ **Auth (D1 guest-first, D2 auth-only, D6 interface/stub):** `auth/AuthRepository.kt` — `FirebaseAuthRepository` (lazy Firebase init, BoM 34.19.0 pinned for Kotlin 2.2.10 — 35.3.0/1.13.0-era artifacts pull stdlib 2.4.x and break the compiler) + `StubAuthRepository` (salted SHA-256, own DataStore, clearly labelled demo, Google button omitted until Firebase exists) behind `AuthFactory`. Screens: SignIn/SignUp/ForgotPassword (`ui/AuthScreens.kt`) with inline validation, password visibility toggle, strength hint, busy states.
- ✅ **Auto-import (D3 draft-only):** `ingest/BillingNotificationListener` (manifest service, allowlist `com.android.vending`/`com.google.android.play`/`com.android.mms` + strong-phrase gate, 10-min dedupe, truncated storage) → `domain/NotificationParser` → `detected_drafts` table (Room v3 real migration) → Drafts inbox (`ui/DraftsScreen.kt`) confirm/dismiss. Confirm respects free limit + Validation.
- ✅ **Receipt OCR:** ML Kit text-recognition 16.0.1 (`ocr/MlKitTextRecognizer` over caller Bitmap) + pure `domain/OcrParser`; Add screen "Scan receipt" via GetContent (no permissions), prefills form for review.
- ✅ **Validation/security (D4):** `domain/Validation.kt` (name/cost/currency/email/password/lead/custom-days) used by forms, auth, draft-confirm, and hardened `Backup.importJson` (5 MB cap, hostile rows skipped, currency coerced to USD, lead clamped, absurd dates rejected, 5000-item cap). Generic auth errors (no user enumeration beyond stub demo honesty).
- ✅ **Features (D5):** Home search + All/Active/Paused chips + detected-entry card; `StatsSection` (by-category bars + next-30-days); Detail price-change row (price_history, Room v2 migration + `PriceChange`) and Snooze 1d/3d (Detail buttons + notification action via `SnoozeReceiver`, shifts recorded date — noted in UI copy).
- ✅ **Build/tests:** `:app:testDebugUnitTest` **15/15 passed** (v1.0 6 + V11Backend 5 + V12 4) · `assembleDebug` green · `assembleRelease` green (unsigned).
- ⚠️ **NOT verified on device this session:** emulator/adb unavailable after laptop restart (adb server hung, no devices; deploy timed out). All v1.1 screens need the §10 manual pass. Compose preview renderer also unreliable in this env.
- 🐛 **Bugs caught by tests:** NotificationParser amount regex had `\\s` typo (never matched) — fixed; Backup v1-fixture epochDay 1/2 initially rejected by new date window — relaxed to absurd-only rejection.
- 🎨 Design system unchanged (warm paper/ink-green); auth/drafts/stats reuse it. `PhotoCamera` icon is NOT in material-icons-core — scan button is text-only.
- **Firebase swap (D6-A, user-owned):** create project → enable Email/Password (+Google later) → register `com.app.myapplication` → drop `app/google-services.json` → tell agent; `AuthFactory` auto-selects Firebase, no UI changes. Google Sign-In UI + Credential Manager is the remaining auth TODO after that.

### v1.0 (shipped earlier, still valid)

- ✅ **App implemented and running:** onboarding → home (spend summary, upcoming list, empty state) → add/edit (61 templates + custom, date picker, reminder slider) → detail (mark paid / pause / delete) → settings (currency, default lead, notifications, JSON backup export/import). DataStore settings, Room offline DB, WorkManager reminders (09:00, lead days), boot reschedule, notification "Mark paid" action, deep link from notification to detail.
- ✅ **Build:** `:app:testDebugUnitTest` 6/6 passed · `:app:assembleDebug` green · `:app:assembleRelease` green (unsigned — see §10).
- ✅ **Verified on emulator (Medium Phone API 37):** onboarding renders with new design; "Get started" persists `onboardingDone` → Home on next launch; Home empty state + banner + nav bar + FAB render with correct edge-to-edge insets.
- 🐛 **Crash found & fixed:** type-safe Nav routes crashed at launch (`Serializer for class 'HomeRoute' is not found`) — added kotlin-serialization plugin + `kotlinx-serialization-json` **1.9.0** (1.13.0 pulls stdlib 2.4.10, incompatible with Kotlin 2.2.10 compiler). Lesson: serialization version must match the Kotlin compiler line; always run the app, not just compile it.
- ⚠️ **Not yet exercised on device:** add-item tap-through, real reminder notification firing, reboot reschedule. Emulator tap automation was unreliable this session; do the manual QA in §10 before closed testing.
- 🎨 **Design system (user: UI is TOP PRIORITY):** warm paper `#FAF8F4` + ink `#1C2420` + deep green `#17614A`, flat bordered cards, category monogram tiles, urgency pills, real Material icons. No gradients/purple/dynamic color/emoji. Dark scheme included. Details in `idea-implementation-architecture.md` Part 3.
- **App name in app:** "Renewals" (`strings.xml`). Final Play Store name still needs uniqueness/trademark check.
- **Free tier:** 10 active items (`FreePremiumManager.FREE_ITEM_LIMIT`); Play Billing not yet integrated (v1.1 stub behind `PremiumManager`).

## 8c. UI overhaul v2.3 (2026-12-20)

- New design system under `ui/design` (theme families, accent swap, typography, glass/aurora effects, component + chart kits); shell under `ui/shell` (typed routes, floating dock/rail, two-pane); every screen rebuilt under `ui/screens`; legacy `ui/theme` and the old screen files were deleted.
- The 8 persisted theme keys are unchanged (new names/blurbs); 11 accents are persisted as `accent_key` and included in Backup v6 while v1-v5 backups still import.
- `MainActivity`: edge-to-edge, theme/accent wiring, lock gate with re-lock after 15s in the background, deep links (`item_id`) from widget/notifications.
- WorkManager now initializes on demand via `RenewalsApplication : Configuration.Provider` - this fixed a real startup/save crash when reminders were rescheduled.
- Verified: `compileDebugKotlin`, 59 unit tests, `assembleDebug` and `lintDebug` green on JDK 17; emulator visual pass with screenshots in `docs/screenshots/`. Pending: physical phone matrix (8 themes x light/dark), tablet two-pane, widget/notification checks, native translation review.
- Added a ninth theme, **Cupertino** (`cupertino`, family `SYSTEM_GLASS`): native iOS-style grouped surfaces, SF text-style scale, system blue, flat tab bar, centred nav bar, native alert/switch/list rows. It is additive - the original 8 keys are unchanged and Backup v6 imports it. Verified on emulator light + dark; 61 unit tests green.

## 8d. v2.3.x UI polish - universal type, spacing pass, surface effects (2026-12-20)

- **One universal font:** typography now uses **Plus Jakarta Sans** (variable + italic) everywhere with generous line heights; per-theme display/body mixing (Instrument Serif, Bricolage Grotesque, Manrope) is no longer referenced by the app. `appTypographyFor(family)` ignores the family and returns the same Jakarta scale.
- **Surface effect axis:** new `SurfaceEffectId` enum (`glass` default, `solid`, `soft`, `tinted`, `neumorphic`, `outline`) with localized names/blurbs in en/es/hi/pt-BR. It is persisted independently of the palette theme (`ui_effect` DataStore key, `SurfaceEffectDefaults`, `Backup.SURFACE_EFFECT_KEYS`) and selectable in Settings via live preview cards.
- **Effect rendering:** `Modifier.glassSurface()` branches on `AppTheme.effect` (Glass: real Haze blur, low-alpha gradient tint, sheen and luminous rim; Solid: opaque gradient + hairline; Soft: elevated shadow + top light; Tinted: theme-washed gradient + primary rim; Neumorphic: dual light/shade `drawBehind` emboss + embossed rim; Outline: flat fill + 1.5dp ink border + offset shadow). `AuroraBackdrop` scales blob vividness and has an extra `glassLift` for Glass. All chrome (dock, top bar, rail, sheet, snackbar, iOS bars) and cards inherit the active effect.
- **Backup v7:** export includes `surfaceEffectKey`; import sanitizes unknown values to `glass`; v1-v6 backups still import (older backups default to `glass`). Tests cover key sync across enum/defaults/backup, v7 round trip, dirty-key sanitization and v5 import.
- **Spacing and layout polish:** `Spacing` scale (4/8/12/16/20/24/32/40dp) applied across all screens/components; uniform `CardContentPadding` (H20/V18) and `DenseCardPadding` (H16/V14); list sections spaced 16dp, card title→body gaps 4–8dp, icon/tile→text gaps 8–12dp, consistent button/row/segment gaps, dock/tab/rail gaps 4dp, snackbar 8dp; ad-hoc 2/3/5/6/10dp gaps replaced with tokens; nested surfaces (Drafts parsed preview, Insights warning rows, Add/Edit picker, Paywall plan card) now use `glassSurface`, text never touches rounded corners.
- **Verification:** `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (62 tests, 0 failures), `:app:assembleDebug`, `:app:lintDebug` green. Emulator (Medium_Phone_API_37.0): Settings surface-effect picker plus all 6 effects × light/dark on Aurora Mint Home, screenshots in `docs/screenshots/` (`effect_*_home_*.png`, `surface_effect_settings_light.png`); prefs verified (`ui_effect` persisted, `app_theme_key` independent). Still open: physical phone matrix, tablet two-pane, font scale 1.3x+, widget/notifications, native translation review.
- **Physical phone QA (2026-12-20):** Samsung SM-F127G (Android 13 / API 33, 720x1600, density override 320 = 360dp width, font scale 1.1). Verified upgrade-in-place over `com.nitish.renewals` (data preserved); all 9 themes x light/dark with Glass; all 6 surface effects x light/dark on Cobalt Current with DataStore `ui_effect` checked independent of theme/mode; font scale 1.3x/2.0x across Home/Settings/Add-Edit/Detail; large display size (density 280); es/hi/pt-BR Home + Surface effect section; Backup v7 export/import round trip; reminder notification posted (channel `renewal_reminders`, high importance, accent colour, actions inspected via `dumpsys notification`). Fixed on phone: ICU-invalid regexes in `Backup.importJsonDetailed` (brackets/braces escaped), import completion status now driven by `importFromJson` callback, floating dock label truncation on 360dp phones (11sp label, 12dp outer margin, compact pill padding, `TextAutoSize` 5.5–11sp with dp-capped line box; iOS tab labels auto-size 7–12sp), and replaced bundled font files that were HTML error pages with genuine Plus Jakarta Sans variable + italic TTFs. Evidence `docs/screenshots/phone_*.png`. Final build: compileDebugKotlin, 62 unit tests, assembleDebug and lintDebug green. Still open: API < 31 blur fallback, reduced motion, TalkBack, widget host add, tablet two-pane, Paywall/Billing, auth/lock, live notification-action tap, native translation review.

- **Post-QA text-fit polish (2026-12-20):** fixed 15sp single-line labels/rows were ellipsizing at 360dp (not effect-specific). `AppButton` labels now auto-size (9sp -> labelLarge, 0.5sp steps, single line); Settings Backup and budget actions stack full-width, notification/detection actions use a wrapping `FlowRow` of compact buttons, theme and Surface-effect grid cards use equal row heights (`IntrinsicSize.Min` + `fillMaxHeight()`), hints wrap fully, titles auto-size, accent cells are 64dp wide with auto-sized centred labels and shortened `accent_default` strings; ES/PT `custom_entry_action` = "Entrada manual"; Add/Edit quick-add hero buttons stack at `fontScale >= 1.2f`, template cards allow two-line titles/meta; Detail info rows are 40/60 label/value and stack label-above-value at `fontScale >= 1.5f`; `GlassTopBar`/`IosTopBar` titles auto-size. Verified on emulator (API 37, 360dp): Settings backup/notifications/budget, surface tiles and accent labels, Add/Edit at 1.1x/1.3x/2.0x, Detail at 1.1x/1.3x; final build green (compileDebugKotlin, 62 tests, assembleDebug, lintDebug; APK 66,333,341 bytes after removing unused legacy font files). The physical phone went offline at ~17:45 (battery 4%), so post-fix phone recaptures (affected Settings/locale/font-scale screenshots are stale), 2.0x Detail visual confirmation, the es/hi/pt-BR post-fix smoke check and restoring `screen_off_timeout` to 600000 remain open.
- **Accent-aware text, calm aurora, dropdowns, Settings hub, reminder presets (2026-12-20, later):** `ColorMath` adds WCAG `contrastRatio`/`ensureContrast`/`ensureContrastAll`; `ThemeTokens` keeps `muted`/`onHeroMuted` at >= 4.6:1 on all surfaces, and `withAccent` now tints text/surfaceHigh/inset/outline/heroMuted/aurora toward the chosen accent while leaving `background`/`surface` untouched (preserving the accent-swap test constraint). Aurora stops are mixed 30-36% toward the canvas, opacity capped at 0.46, blobs widened, drift halved, loop slowed to 44s, Glass `effectBoost` 1.12/`glassLift` 0.05; Glass overlay alpha raised to 0.34-0.64, fallback 0.90/0.88, light sheen 0.20. Home uses a 2x2 grid of `AppDropdown`/`AppToggleTile` (status, sort, category, agenda) instead of three chip rows. `LeadDaysPicker` presets replace the lead slider in Settings > Defaults (auto-save with live preview) and Add/Edit. `SettingsScreen` is a hub (Account, Premium, Security, Appearance, Defaults, Notifications, Backup with live summaries) with focused sub-pages and glass top bars/back handling; 9 resources added per locale and `settings_summary_body` rewritten (539 strings + 9 plurals each). Verification: compileDebugKotlin, 62 unit tests, assembleDebug (APK 66,337,277 bytes at 20:32:17), lintDebug green on JDK 17. Visual verification of this round is pending: the emulator thrashed (system_server ~238% CPU, low memory, system "Updating...", launcher and app ANRs) and went offline after a reboot attempt; the physical phone remains offline.

## 9. Ideas explicitly NOT chosen (and why)

| Idea | Why not now |
|---|---|
| Food/medicine expiry scanner | High entry friction (scan everything) → churn; possible v2 category |
| Screenshot organizer | Photo/media permission policy risk on Play |
| Medicine label reader | Health-adjacent scrutiny, weaker monetization |
| Fridge-photo recipe AI | Per-user API cost, accuracy complaints, brutal competition |
| Unit-price shelf scanner | Unreliable OCR in-store, situational use, weak retention |

## 10. Pre-launch checklist (do in this order)

### Manual QA (on a real device or emulator — 30 min)
- [ ] Fresh install → onboarding → Home; add item via template AND via custom entry
- [ ] Add a trial ending in 2 days, lead = 2 → reminder notification fires (check notification shade + tap opens detail)
- [ ] Notification "Mark paid" + "Snooze" actions work; Detail Snooze 1d/3d moves date; "Mark paid" rolls forward
- [ ] Kill app + reboot emulator/phone → reminder still scheduled (BootReceiver)
- [ ] Airplane mode: guest flow works offline (auth will fail gracefully offline)
- [ ] Deny notification permission → in-app banner shows, buttons fit on screen (re-check Home banner after the `maxLines` fix)
- [ ] Settings: change currency + default lead; export backup JSON → import it back (incl. a deliberately corrupt/negative-cost file → row skipped)
- [ ] Dark mode: toggle system theme, check all screens
- [ ] Free limit: add 10 active items → 11th blocked with upgrade message
- [ ] **Auth (stub):** Settings → Sign in → create account demo@x.com → sign out → wrong password error → correct sign-in → Forgot password dialog (demo wording)
- [ ] **Detection:** Settings → Allow detection → grant in system settings → trigger a Play/billing-style notification (or a banking app charge notif) → Home shows "detected" card → Drafts → Add creates item; Dismiss removes it; duplicate notification within 10 min does not duplicate
- [ ] **Receipt scan:** Add → Scan receipt → pick a clear receipt/subscription-email screenshot → fields prefill (name/amount/date) → review → save
- [ ] **Home:** search filters items; Active/Paused chips filter; Stats by-category bars render; empty-search shows "No matching items."

### Play Console (needs your Google account — cannot be automated)
- [ ] Final app name check (uniqueness vs Play listings); `applicationId` is already `com.nitish.renewals` (namespace stays `com.app.myapplication`)
- [ ] Create upload keystore → add `key.properties` (keep keystore safe + backed up); without it `assembleRelease` falls back to the debug key so the minified APK can be sideloaded for QA - never publish that fallback build
- [ ] App icon (512×512) + feature graphic (1024×500) + phone screenshots (use the verified emulator screens: onboarding, home with items, add flow)
- [ ] Hosted privacy policy URL (GitHub Pages is fine) — text: account email via Firebase Auth; local items stored on-device; notification-access used only to draft subscriptions on-device; no ads, no sale of data
- [ ] Play Console app creation: Data Safety = email collected (account), encrypted in transit, not shared/sold; content rating questionnaire; target audience; ads declaration = None; category = Productivity/Finance
- [ ] **Recruit 12+ closed testers NOW** and start the 14-day closed-test clock (new personal developer accounts) — this is the long pole; do it in parallel with QA
- [ ] Upload closed-test build → run 14 days → apply for production access → staged rollout

### Known tech notes for future sessions
- kotlinx-serialization **1.9.0** is pinned on purpose (1.13.0 breaks Kotlin 2.2.10). Do not "upgrade" it casually.
- KSP 2.3.15 (not 2.2.10-2.0.4 — that version doesn't exist).
- Core-library desugaring is ON — `java.time` is safe on API 24+.
- Compose preview renderer timed out in this environment; verify UI via emulator screenshots instead.
- File-write tooling occasionally truncates very large files mid-line — always read back head+tail after writing big files, and compile.
- Firebase BoM pinned **34.19.0** (auth 24.2.0): BoM 35.3.0/auth 25.0.0 metadata needs Kotlin 2.4 — incompatible with project Kotlin 2.2.10. Bump Kotlin + BoM together.
- `material-icons-core` has no `PhotoCamera` (and no `Close` in some versions) — check before using new icons; prefer text buttons.
- After laptop restart, `adb` can hang (server needs kill/restart) and the emulator may not be running — start emulator from Device Manager, then `adb kill-server && adb start-server` if `adb devices` hangs.
- `internal val ...EndMarker` guard lines remain in several agent-written files (harmless; remove opportunistically, not worth churn).

### Rework round 2 (2026-12-21)
- Calendar day cell is a centered circle; charts (forecast, donut) are interactive; dock highlight is an icon capsule; every list screen clears the dock + nav bar via `dockClearanceWithInsets()`.
- Add/Edit persists an automatic `FormDraft` (JSON in DataStore `form_draft_json`) with restore banner, debounced saves and clear-on-save; the stock date picker was replaced by `AppDatePickerDialog`.
- `OcrParser` now masks date/time/card noise, scores receipt amounts, accepts real currency symbols/ISO codes and is covered by `FormDraftOcrTest`; 72 unit tests total, 550 string/plural resources per locale.

### Insights follow-up + Excel export (2026-12-21)
- Insights donut legend is full-width under the donut (no shrink/truncation); forecast hero has no handle line; subtitle follows the selected window.
- "Monthly budget" forecast is now an interactive month-bar chart with a tappable charge list and "Set budget" action (`BudgetGuardrail.events`, `MonthlyBarsChart.onBarSelected`).
- `domain/ExcelExport.kt` writes a real `.xlsx` (Summary / Renewals / Schedule / Price history) with no new dependencies; occurrences are computed backward via `RenewalAnchor.retreat` and forward via `advance`, tagged Past/Predicted, with cancelled/paused handling. Exports launch from Insights and Settings -> Backup. 82 unit tests total, 549 strings + 9 plurals per locale; verified on the physical phone and with openpyxl.
- Follow-up: "Next 90 days" forecast block uses one hierarchy (title + charge count row, fixed `labelSmall` bar labels with no per-bar auto-size, consistent month header/rows); Home category donut center bounded to 62dp with step auto-size (100dp donut, 11dp stroke) so large totals stay inside the ring; Home/Upcoming meta is one wrapping `recurrence · amount` Text in both card styles; `CategoryDonutChart` selected center block bounded to 56% width. Verified on the physical phone; combined test/assemble/lint green.
- Build on this machine: pass `-Porg.gradle.java.installations.auto-detect=false -Porg.gradle.java.installations.auto-download=false "-Porg.gradle.java.installations.paths=C:/Users/nitis/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2"` (with `JAVA_HOME` pointing at PyCharm's JBR 17) so Gradle uses the JDK 25 that has `jlink.exe`; otherwise it can pick VS Code's bundled JRE 25 and fail `JdkImageTransform`.
- Follow-up 2 (same day): calendar `CalendarDayCell` keeps number + dot in one centred column with an always-present dot slot and 2dp face inset so dots stay clear of digits on every date; `ForecastMonthsBlock` uses `titleSmall` for all primary lines (month header + amount, name, day, amount - tabular figures), `bodySmall` muted for all secondary lines (month abbr, category, hint, charge count), `labelSmall` only for bar axis labels, identical two-line structure in day and name columns (46dp day column). Verified on the phone (`calendar_fixed.png`, `forecast_fixed.png`); 82 tests, assemble, lint green. Note: a screenshot taken immediately after a cold force-stop launch briefly showed the empty Home state before Room's flow emitted - wait ~2s after launch before capturing.

### v2.4 feature batches (2026-12-22)
- **Room v5 / Backup v8:** `payment_records` and `custom_templates` tables; `renewal_items.reminderTimeMinutes` (default 540) and `extraReminderLeadDays` (CSV). `MIGRATION_4_5` matches the committed `app/schemas/.../5.json`. Backup v8 adds payments/templates and the reminder fields; v1-v7 still import (new fields optional).
- **Payments:** mark-paid writes an immutable `PaymentRecord` (amount/currency snapshot, `itemClientId` for re-linking after import). Undo of mark-paid deletes those rows. Detail + Insights surface history.
- **Undo:** one `UndoPrompt` for single and bulk `DELETED/MARKED_PAID/CANCELLED/PAUSED`; `restoreAll` re-inserts under original ids, restores price baselines for deletes.
- **Multi-reminders:** pure `domain/ReminderPlan` (lead CSV, slot planning, same-day dedupe preferring the primary lead); one unique WorkManager work per `(itemId, lead)` slot, snooze slot `-1`; grouped notifications + self-excluding InboxStyle summary with `GROUP_ALERT_CHILDREN`. `TimeInput` picker + `MultiLeadDaysPicker` in Add/Edit.
- **Scheduled backups:** `BackupCrypto` (Keystore AES-256-GCM), `LocalBackupStore` (`RNWB1` magic + 12-byte IV + ciphertext, `filesDir/backups`, newest 14), `ScheduledBackupWorker` (periodic, 1-30 days, re-applied on boot). Restore-latest reads/decrypts on IO and feeds the normal import preview.
- **Import UI:** preview counts new vs duplicate items (clientId + `duplicateKey`), payments, templates; Merge or DANGER Replace all. Replace cancels old reminders and clears first.
- **Bulk actions:** long-press on Home/Calendar -> `BulkSelectionState` + floating `BulkSelectionBar` (count, Select all/Clear/Close, Mark paid/Pause/Cancel/Delete).
- **Custom templates:** saved from Add (name dialog), applied from quick-add chips (`custom_<id>`), deleted in Settings -> Backup. Only the primary reminder lead is stored (known limitation).
- String budget: 600 strings + 13 plurals per locale (4 locales, key-identical).
- Phone `RZ8RA1ZQTTM` (720x1600, 360dp, font scale 1.1) is the verification device; the API 37 emulator renders but does not accept input headlessly, so it was abandoned (not a product issue).

### Typography policy (2026-12-22)
- One role per element class app-wide: `titleSmall` for row/card titles and in-card headers, `titleMedium` only for dialog options, `bodySmall` for all meta/helper text, `labelMedium` for chips/compact buttons/inline actions, `labelSmall` for pills/badges/axis/counts, `overline` for eyebrows only, `money*` for every standalone amount (`money` row, `moneyLarge` card hero, `moneyHero` screen hero).
- Autosize only in bounded boxes: dock labels, `AppButton` (floor 12sp), top-bar titles (floor 13sp), iOS tabs, donut centers. Everything else wraps or ellipsizes instead of shrinking.
- Rhythm: screen title -> subtitle 4dp, row title -> meta 4dp, icon -> text 12dp, content edge 20dp on phones (`Spacing.lg` / `ScreenMetrics` COMPACT).

### Size & release build (2026-12-22)
- `assembleRelease` produces a **6,258,248-byte (~6.0 MiB) APK** (previous debug APK: 66,375,809 bytes / 63.3 MiB): R8 (`optimization.enable = true`) + `isShrinkResources = true`, explicit `app/proguard-rules.pro` keeping name-persisted enums, WorkManager workers and Kotlin serialization. `lintVitalRelease` runs as part of the task.
- OCR uses `com.google.android.gms:play-services-mlkit-text-recognition:19.0.2` (same on-device Latin model, delivered/cached by Google Play services) instead of the bundled artifact, removing ~39 MB of `libmlkit_google_ocr_pipeline.so` across 4 ABIs plus the 1.42 MB model asset. First receipt scan may trigger a Play services model download; failures show the existing localized scan error.
- Unused `lottie-compose` and `androidx.window` dependencies removed. `androidResources.localeFilters = en, es, hi, pt-rBR` strips library translations for unshipped languages; resource shrinking removes unused resources/strings.
- Release falls back to the debug signing key when `key.properties` is absent, so the minified APK updates over an existing debug install (local sideload/QA only; add `key.properties` with the upload key before publishing).
- Debug APK is 21,043,958 bytes (~20.1 MiB, unminified dex) - down from 66.4 MB but still much larger than release; install the release APK for the small app. Pending: install the release APK on the phone and smoke-test data retention, OCR, backup/restore and widget.
