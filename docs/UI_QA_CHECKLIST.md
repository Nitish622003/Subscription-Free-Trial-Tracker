# UI QA checklist — rendered verification (v1.7)

Use Android Studio previews first, then a device/emulator. Do not mark a row passed from code reading alone.

## Preview passes (fast)

Open each preview with **Open Preview** / device frame:

- [ ] `RenewalCardPreviewLight` / `RenewalCardPreviewDark` (Components.kt)
- [ ] Home light + dark after adding at least 2 active items and 1 trial (device/emulator)
- [ ] Add/Edit with keyboard open (IME) — sticky save bar must remain visible above the keyboard
- [ ] Onboarding page 1 — “You just saved …” story card must not push dots/buttons off-screen at 1.3× font scale
- [ ] Paywall with products loaded (internal track) — yearly card shows monthly-equivalent + savings only when yearly is genuinely cheaper than 12× monthly
- [ ] Settings quick-chip row: tapping Account/Premium/Security/Defaults/Notifications/Backup scrolls to the matching section

## Device passes (required before calling UI “world-class”)

Density: default font scale **and** Display/Font size ≈ 1.3×.

- [ ] Home: search field + chips wrap without clipping; agenda groups render; budget card progress bar caps at 100% visually when over budget
- [ ] Detail: action buttons ≥48dp tap height; delete dialog fits localized strings at 1.3×
- [ ] Adaptive (tablet/foldable or resize emulator): ≥600dp max dimension shows NavigationRail; tapping a Home card opens detail in right pane; rotating/folding keeps the selected detail coherent; Add/Edit still bottom-bar hidden
- [ ] Notifications: reminder posts in es/pt-BR/hi (system locale) with localized title/body/actions; channel list shows localized channel name on Android 8+
- [ ] Validation: name/cost/email/password errors appear localized in Add/Edit + Auth (domain keys → resources)
- [ ] TalkBack pass: Home cards announce name/date/amount/action; icon buttons have content descriptions; switches labelled by their row title
- [ ] Dark mode: Home/Detail/AddEdit/Paywall/Settings contrast checked (no unreadable muted text on cards)

## Known limits of this batch

- Translations are real but **not native-reviewed**; get a native pass for es/pt-BR/hi before public launch.
- Server/Firebase auth error strings may still surface provider English — map `AuthResult.Failure` codes to resources in a follow-up if Firebase goes live.
- Two-pane adaptive uses WindowMetrics max-dimension ≥600dp fallback (no Navigation Suite dependency, to avoid Kotlin-metadata risk like googleid).

---

# UI QA checklist - v2.3 overhaul (2026-12-20)

The v1.7 rows above reference files that no longer exist (`Components.kt`, old `ui/theme`); they are kept for history and superseded by this list. Screenshot evidence: `docs/screenshots/`.

## Verified on emulator (Medium_Phone_API_37.0)

- [x] Onboarding (light, 1.0x font)
- [x] Home empty + populated, light and dark
- [x] Insights forecast hero/chart and stats/donut/budget sections (light)
- [x] Calendar month grid, selected day, repeats, insights link (light)
- [x] Settings top + Theme Studio (8 theme previews, 11 accent swatches) light and dark
- [x] Detail (dark), Add/Edit (light)
- [x] Save flow no longer crashes (WorkManager on-demand initialization)

## Remaining device passes

- [ ] All 8 themes x light/dark on Home/Detail/Settings; accent swap spot checks
- [ ] Phone install over existing `com.nitish.renewals` (upgrade, data intact)
- [ ] Tablet/foldable two-pane: rail, detail pane selection, rotation
- [ ] Font scale 1.3x / display size large on every screen
- [ ] TalkBack on Home card, dock, switch rows, dialogs
- [ ] Reduced motion (animations off) and blur fallback (API < 31)
- [ ] Paywall/Billing with Play products; restore; purchase cancel
- [ ] Auth stub sign-in/up/forgot; Google button hidden without Firebase
- [ ] App lock: PIN setup, wrong PIN, biometric, re-lock after 15s background
- [ ] Backup export/import round trip + v1-v5 import + CSV
- [ ] Widget on launcher: theme/accent follows settings, mark paid, deep link
- [ ] Notifications: localized reminder, Mark paid/Snooze actions, permission off/on
- [ ] es/hi/pt-BR spot check on Home, Add/Edit, Settings, Paywall
- [ ] Process death: theme, accent, lock, reminders, widget intact

---

# UI QA checklist - v2.3.x polish (2026-12-20)

Additive to the v2.3 list above. New evidence in `docs/screenshots/`.

## Verified on emulator (Medium_Phone_API_37.0)

- [x] Universal Plus Jakarta Sans typography renders across Home, Settings, Calendar (no per-theme font mixing)
- [x] Settings → Surface effect picker lists all 6 effects with live previews and localized copy
- [x] All 6 surface effects × light/dark on Aurora Mint Home: `effect_glass_home_{light,dark}.png`, `effect_solid_*`, `effect_soft_*`, `effect_tinted_*`, `effect_neumorphic_*`, `effect_outline_*`
- [x] Glass renders blurred translucent surfaces over the live aurora backdrop; other effects render distinct opaque/soft/tinted/embossed/outlined treatments
- [x] Surface effect persists in DataStore (`ui_effect`) independently from theme (`app_theme_key`) and mode (`theme_mode`)
- [x] Settings picker screenshot: `surface_effect_settings_light.png`

## Remaining device passes (v2.3.x)

- [ ] Surface effect picker on physical phone + all 9 themes × 6 effects spot checks (light/dark)
- [ ] Backup v7 export/import round trip with non-default effect; v1–v6 import defaults effect to Glass
- [ ] Font scale 1.3x–2.0x and display size large across Home/Settings/Add-Edit/Detail
- [ ] High-contrast readability of Outline/Neumorphic/Solid in both light and dark palettes
- [ ] Reduced-motion and API < 31 fallback (Haze blur unavailable)
- [ ] es/hi/pt-BR spot check of surface-effect names, hints and Settings section

---

# UI QA checklist - v2.3.x physical phone QA (2026-12-20)

Device: Samsung SM-F127G (Galaxy F12), Android 13 / API 33, 720x1600, density override 320 (360dp width), en-GB, system font scale 1.1. Debug APK installed over the existing `com.nitish.renewals` with `adb install -r` (data preserved). Evidence: `docs/screenshots/phone_*.png`.

## Verified on physical phone

- [x] Upgrade-in-place over existing app; existing data, theme, mode and sessions preserved
- [x] All 9 themes x light/dark with Glass (Aurora Mint, Cobalt Current, Ember Clay, Alpine Glass, Solar Sand, Violet Nebula, Rosé Quartz, Mono Ink, Cupertino): `phone_home_<theme>_<mode>_glass.png`
- [x] All 6 surface effects x light/dark on Cobalt Current: Glass via `phone_home_ocean_{light,dark}_glass.png`; others via `phone_effect_{solid,soft,tinted,neumorphic,outline}_home_{light,dark}.png`
- [x] Effect selection persists in DataStore (`ui_effect`) independently of theme (`app_theme_key`) and mode (`theme_mode`); prefs checked after each switch
- [x] Settings surface-effect picker light/dark, Theme Studio dark, Settings top light: `phone_surface_effect_settings_{light,dark}.png`, `phone_theme_studio_dark.png`, `phone_settings_ocean_light.png`
- [x] Font scale 1.3x and 2.0x on Home/Settings/Add-Edit/Detail; floating dock labels stay complete at 1.1x/1.3x/2.0x (`phone_fontscale_*`)
- [x] Large display size (density 280 / ~411dp wide) Home + Settings: `phone_displaysize_large_{home,settings}_light.png`
- [x] es / hi / pt-BR spot checks: Home dock + Settings Surface effect section: `phone_locale_{es,hi,ptbr}_{home,surface}_light.png`
- [x] Backup v7 export/import round trip on phone (JSON with `surfaceEffectKey`, settings restored, items imported): `phone_import_success_light.png`, `phone_import_home_after_light.png`
- [x] Reminder notification posted via forced WorkManager job: `renewal_reminders` channel (IMPORTANCE_HIGH, system sound), accent colour matching ocean light primary, localized title/body, "Mark paid" and "Snooze 1 day" actions confirmed in `dumpsys notification`
- [x] Build verification: compileDebugKotlin, 62 unit tests, assembleDebug, lintDebug green on JDK 17

## Remaining device passes (after phone QA)

- [ ] API < 31 blur fallback and reduced-motion mode (no API <= 30 device available; phone is API 33)
- [ ] TalkBack pass over Home card, dock tabs, switch rows and dialogs
- [ ] Widget added to a physical launcher host (theme/accent follow, mark paid, deep link)
- [ ] Tablet/foldable two-pane layout, rotation and rail selection
- [ ] Paywall / Play Billing products, restore and purchase cancel
- [ ] Auth stub flows (sign in/up/forgot) and app lock (PIN, biometric, re-lock after 15s)
- [ ] Notification action buttons tapped live from the shade (intents verified in dumpsys only)
- [ ] Native-speaker review of es / hi / pt-BR translations

---

# UI QA checklist - v2.3.x post-QA text-fit fixes (2026-12-20)

Follow-up fixes after the phone QA pass (found while reviewing 360dp captures): fixed 15sp single-line labels/rows could ellipsize with "..." and were not effect-specific. Details in `theme.md` §3.18 item 20.

## Verified on emulator (Medium_Phone_API_37.0, 720x1600, density 320 = 360dp)

- [x] Settings → Backup: Export backup / Import backup / Export CSV render as stacked full-width buttons with complete labels (1.1x)
- [x] Settings → Notifications: Allow notifications / Open Settings / Allow detection / Check again wrap in a FlowRow at 1.1x/1.3x with full labels
- [x] Settings → Defaults: Save budget / Clear budget stack full-width at 1.3x with full labels
- [x] Settings → Surface effect: six tiles show full hints, equal heights per row, titles auto-size; accent swatch labels fit including "Default" (pre-fix phone capture `inspect_surface2.png`/`inspect_accent2.png` confirmed on the phone build containing these fixes; temp inspect files removed)
- [x] Add/Edit: quick-add buttons side-by-side at 1.1x and stacked at 1.3x/2.0x with full labels; template cards wrap titles/meta to two lines at 1.3x
- [x] Detail: info card label/value rows readable at 1.1x/1.3x (values wrap, no truncation); stacked label-above-value layout at ≥1.5x compiled and installed, visual re-check interrupted
- [x] Build: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (62 tests, 0 failures), `:app:assembleDebug`, `:app:lintDebug` green on JDK 17 (APK 66,333,341 bytes after removing the unused Bricolage/Instrument Serif/Manrope TTFs)

## Open after fixes (blocked on phone availability)

- [ ] Physical phone went offline around 17:45 (battery 4%); post-fix recapture of affected `phone_*.png` screenshots (Settings backup/notifications/budget/surface tiles, locale surface shots, 1.3x/2.0x Add/Edit/Detail/Settings)
- [ ] Post-fix es / hi / pt-BR smoke check on emulator/device (Add/Edit quick-add labels, surface-effect tiles/hints, accent labels, Detail top bar)
- [ ] 2.0x Detail top bar + stacked info card visual confirmation on a device
- [ ] Restore phone `screen_off_timeout` from 1800000 to 600000 and confirm the app opens on the restored empty Home state

# UI QA checklist - accent-aware UI, calm aurora, Home dropdowns, Settings hub, reminder presets (2026-12-20)

Details in `log.md` / `theme.md` §3.18 item 21. Code, unit tests and lint are green; device visual pass is still open.

## Build checks

- [x] `:app:compileDebugKotlin` green on JDK 17
- [x] `:app:testDebugUnitTest` green (62 tests, 0 failures)
- [x] `:app:assembleDebug` green (APK 66,337,277 bytes, 20-12-2026 20:32:17)
- [x] `:app:lintDebug` green; `MissingQuantity` warnings resolved (es/pt-BR `lead_preview_days` `many`)
- [x] String parity: 539 strings + 9 plurals (548 resources) in each of values / values-es / values-hi / values-pt-rBR

## Pending device visual checks (emulator unstable/offline after reboot, phone offline)

- [ ] Home: 2x2 grid of Status / Sort / Category dropdowns + Agenda toggle; menu opens, selects and shows checkmark; filter state reflected on trigger; readable at 360dp and 1.1x/1.3x
- [ ] Home: aurora is calm behind cards (light + dark, Ocean/Midnight/Sage and an accent swap); Glass blur visibly distinct with readable muted text
- [ ] Accent swap: helper/muted text, chips, inputs and secondary surfaces follow the chosen accent and stay readable on every opaque surface
- [ ] Settings hub: compact list with live summaries (Account, Premium, Security, Appearance, Defaults, Notifications, Backup); each opens a focused sub-page with glass top bar and back button/system back returns to hub
- [ ] Settings > Appearance: mode/theme/accent/effect selectors work from the sub-page and update the hub summary
- [ ] Settings > Defaults: reminder presets (On the day, 1, 2, 3, 5, 7, 14, 30 + legacy custom) save immediately, show saved status and live 9:00 AM preview; budget Save/Clear still work
- [ ] Add/Edit: reminder preset chips replace the slider; selection persists and validation still blocks invalid lead values
- [ ] Settings > Notifications / Backup: permission launchers, detection status, export/import/CSV still function
- [ ] Localization smoke: es / hi / pt-BR Home filters, Settings hub + sub-pages, reminder previews
- [ ] Font scale 1.3x and 2.0x stress on Home filter tiles, Settings hub rows, Defaults presets and Add/Edit picker (no clipped/ellipsized labels)
- [ ] Phone RZ8RA1ZQTTM when reconnected: install current APK, recapture stale `phone_*.png` set, restore `screen_off_timeout` to 600000


# UI QA checklist - rework round 2 (2026-12-21)

Details in `log.md`. Code, unit tests and lint are green; a fresh install was launched on the cold-booted emulator.

## Build checks

- [x] `:app:compileDebugKotlin` green on JDK 17
- [x] `:app:testDebugUnitTest` green (72 tests, 0 failures; `FormDraftOcrTest` covers draft codec/sanitizing and receipt OCR)
- [x] `:app:assembleDebug` green
- [x] `:app:lintDebug` green
- [x] String parity: 541 strings + 9 plurals (550 resources) in each of values / values-es / values-hi / values-pt-rBR
- [x] Emulator `Medium_Phone_API_37.0` fully stopped, cold-booted, app uninstalled/reinstalled fresh, onboarding -> Home launch verified with screenshots

## Pending device visual checks

- [ ] Calendar: selected day and today are perfectly round and centered at 360dp and 1.3x; dots stay inside the circle
- [ ] Insights: tap/drag the forecast graph (guide + readout follows, resets on release); tap a donut slice (thickens, others dim, center shows label + share, tap again restores)
- [ ] Home/Calendar/Insights/Detail/Settings: last list row scrolls fully above the dock + navigation bar
- [ ] Add/Edit: custom date picker (month nav, week start, today ring, out-of-month days, OK/Cancel); reminder preview pill
- [ ] Add/Edit: type a few fields, press back, reopen - draft restores with banner; Discard clears it; saving clears it
- [ ] Receipt scan: review banner auto-dismisses after 7s and via Dismiss; parsed name/amount/currency/date are sane for a real receipt
- [ ] Dock: selected capsule is symmetric and clean across all 4 tabs and both dock styles
- [ ] Font scale 1.3x/2.0x and es/hi/pt-BR smoke

## Forecast card cleanup (2026-12-21 follow-up)

- [x] Detail text lines removed from the forecast hero (amount due + charge count only)
- [x] One colored line per subscription type with legend; single-type case verified on emulator
- [ ] Multi-type forecast (2+ categories) and light theme visual check

- [x] Category donut legend shows full labels at 360dp (auto-sized, Home donut 88dp); verified on emulator

- [x] Home header title/subtitle gap, section-title-to-card gap, donut legend gap and calendar day-number centering verified on emulator

## Improvement round (2026-12-21)

- [x] PIN upgraded to PBKDF2 with transparent legacy upgrade (unit-tested)
- [x] Reminder rescheduling on timezone/time/date change and app update
- [x] Predictive back enabled
- [x] Fuzzy token/subsequence search (unit-tested)
- [x] Interactive monthly bars
- [x] Calendar month/year picker
- [x] Manage-subscription action on Detail
- [x] 77 unit tests green
- [ ] Deferred items tracked in `log.md` (history/archive, bulk actions, per-item reminder time, widget variants, templates, encrypted backups, CSV import, TalkBack, RTL audit, dynamic color)
