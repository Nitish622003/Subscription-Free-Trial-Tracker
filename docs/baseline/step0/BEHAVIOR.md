# Step 0 baseline behavior notes

Captured from commit `922ae11` (branch `practical`, app version `1.1.0`, versionCode `2`) before any Material 3 changes. These are the current behaviors that later steps must preserve.

Related sources already in the repository:

- `UI.md` §24 (screen deep dives) and §25 (localization boundary)
- `docs/UI_QA_CHECKLIST.md` (device pass history, including open follow-ups)
- `app/src/main/java/com/app/myapplication/ui/design/theme/**` (tokens, palettes, effects)
- `app/src/main/java/com/app/myapplication/data/Backup.kt` and `SettingsRepository.kt`

## 1. Home card stack and large-text stacking

Current Home is a single vertically scrolling `LazyColumn` (`HomeScreen.kt`) that stacks, in order:

1. Header (title, subtitle, Share action when items exist).
2. Pending-drafts banner when detection has produced drafts (opens Drafts).
3. Trials-ending banner when trials end within 7 days (opens Insights).
4. Spend hero (`HeroSurface` with animated monthly total, yearly/next-30-day summary, secondary-currency chips, optional budget `BudgetGauge`).
5. Next-renewal strip for the nearest active renewal.
6. Filters: search field plus 2x2 grid of Status, Sort, Categories and Agenda toggle, kept equal-height per row with `IntrinsicSize.Min` + `weight(1f)`.
7. Notification-permission banner when POST_NOTIFICATIONS is missing.
8. Spending-by-category glance (`GlassCard` with 100dp donut and up to three category rows).
9. Agenda-section groups or flat Upcoming card list. Each renewal is a `RenewalListCard` with category tile, name, one wrapping `Recurrence · amount` meta line, urgency pill, optional Mark paid action, and (in the Cupertino family) the grouped iOS-style row. Cards use the active surface effect; selected/urgent/paused states get explicit fills and borders.
10. Free-limit hint when the active-item threshold is reached.

Adaptive/large-text behavior in the current baseline:

- 360dp compact layout uses the floating glass dock (`useRail = maxWidth >= 600.dp`; two-pane starts at `840.dp`).
- Add/Edit quick-add buttons (Scan receipt, custom templates, Custom entry) are side-by-side below `fontScale 1.2` and stacked full-width at `fontScale >= 1.2` (`AddEditScreen.kt`). Template cards wrap titles/meta to two lines.
- Settings > Backup actions are stacked full-width buttons; Notifications actions and reminder/budget actions use `FlowRow`/stacked layouts so labels are not clipped.
- Renewal card meta wraps to two lines rather than clipping the trailing Mark paid action.
- Detail info rows keep label/value readable and switch to label-above-value at large font scales.
- Navigation chrome clears the dock using `dockClearanceWithInsets()` so the last list row can scroll above the dock and system navigation bar.
- The step-1+ Material 3 shell must keep all of these cards/content/actions reachable. The approved compact-phone decision replaces the floating dock with a 4-tab `NavigationBar` + separate FAB; it does not fall back to a rail on 360dp phones.

## 2. Bulk selection

- State lives in `BulkSelectionState` (`BulkActions.kt`): `active`, `selectedIds`, `start`, `toggle`, `toggleAll`, `prune`, `clear`. `toggle`/`toggleAll`/`prune` exit selection automatically when the selection becomes empty, so the bar can never sit disabled at "0 selected".
- On both Home and Calendar, long-pressing any `RenewalListCard` enters selection mode and selects that item. While active:
  - Card tap toggles selection instead of opening detail.
  - Cards show leading selection circles and selected styling; the inline Mark paid action is hidden.
  - Selection is pruned when the underlying item list changes.
  - `BulkSelectionBar` is a floating glass card aligned `TopCenter` below the status bar. It shows the localized plural selected count, Select all/Clear toggle, Close icon, and `FlowRow` actions: Mark paid (tonal), Pause (outline), Cancel (outline), Delete (danger). Action enabled states are derived from the selected items.
- Every bulk action calls the same undoable ViewModel methods as single-item actions (`vm.markPaidMany`, `vm.pauseMany`, `vm.cancelMany`, `vm.deleteMany`) and clears selection after dispatch. The shell shows a localized snackbar with Undo (bulk templates, long duration); undoing restores items/payments/price history as appropriate.
- Baseline QA notes in `docs/UI_QA_CHECKLIST.md`: Home multi-select, Select all -> Clear exit, bulk Pause + Undo are verified on the phone; bulk Mark paid/Cancel/Delete, bulk bar at 1.3x and new-language smoke remain open items to re-check during the rework.

## 3. Detected drafts

- Data path: `BillingNotificationListener` (notification-listener service, allowlisted prefixes + strong-phrase gate, truncates title/text, 10-minute dedupe) -> pure `NotificationParser` -> Room `detected_drafts` -> `pendingDrafts`/`pendingDraftCount` StateFlows in `AppViewModel`.
- Home shows a drafts banner with the localized plural detected count; Settings > Notifications also exposes the count and opens Drafts. Nothing auto-saves.
- `DraftsScreen`:
  - Null until the first Room emission -> `SkeletonList` (3 rows), never a false empty state.
  - Empty state with localized title/body and Scan icon.
  - Pending cards show source package, title (2 lines), notification text (3 lines), parsed name/amount/date rows inside an inset surface, created label (Today/Yesterday/date), and Add / Dismiss buttons.
  - Add (`confirmDraft`): checks free limit, cleans name (fallback "Subscription"), clamps cost, validates/sanitizes currency, accepts parsed date in `2000-01-01 .. today+3650`, otherwise today+30; detects trial wording in title+text to choose Trial/One-time vs Subscription/Monthly; applies default lead days; stores the notification text as cleaned notes; marks the draft `confirmed`. Dismiss marks it `dismissed`.
- Draft generation/parsing and `DetectedDraft` codec/sanitizing are covered by existing tests (`FormDraftOcrTest` and related suites).

## 4. Receipt OCR

- Entry point: Add/Edit quick-add "Scan receipt" button (`GetContent` image picker), disabled while scanning with a loading state. The chosen bitmap is loaded/downscaled by `BitmapLoader` and passed to `MlKitTextRecognizer` (Play Services on-device text recognition), then recycled.
- Parsing is pure `OcrParser.parse(lines)`:
  - Masks dates, times and 16-digit card numbers before looking for amounts.
  - Supports Unicode currency symbols and prefixed variants (`US$`, `CA$`, `R$`, etc.) plus ISO currency codes.
  - Scores candidate amounts by nearby receipt wording: positive for grand total/amount due/charged/payment/price, medium for subtotal/monthly/plan, negative for tax/VAT/tip/discount/shipping/card/qty/etc.; prefers the last amount on multi-amount total lines and rejects years/implausible values.
  - Parses both `1,299.00` and `1299,00` conventions; merchant name skips receipt/invoice/total noise; dates support ISO, dd/mm with mm/dd fallback, `Aug 26, 2026`, and `26 Aug 2026`, preferring renewal wording and rejecting card-expiry dates.
- UI behavior on success: fills parsed name (trimmed to max name length), cost (clears free toggle), currency and date when present; closes template picker; shows a success `InfoBanner` with review message and Dismiss action. Failure shows an error banner with failure message. Both banners auto-dismiss after 7 seconds.
- OCR cannot silently overwrite validation errors from a previous attempt: fields with parsed values have their errors cleared.
- OCR accuracy/fuzz behavior is covered by existing unit tests; the rework must keep the Play Services ML Kit dependency (no bundled OCR model/native libraries) and preserve review feedback.
- Add/Edit also persists in-progress form drafts: debounced 500ms while editing, saved on dispose when there is unsaved input and not finished, restored next time for the same item with a "draft restored" banner and Discard action (resets fields + clears stored draft). Saving clears the draft and marks form finished.

## 5. Backup export and import preview

- Backup format is **v8** (`Backup.VERSION = 8`); import accepts v1..v8. Export includes settings (currency, default lead, theme mode, theme key, accent key, surface effect key, monthly budget), items, and optional payments and custom templates.
- Step 0 fixtures lock the supported versions: `app/src/test/resources/backup-fixtures/v1.json` .. `v8.json`, asserted by `BackupFixturesTest`.
  - v1: items only; missing clientId/updatedAt/cancellation/reminder-time/extra leads default safely.
  - v2: sync fields clientId + updatedAt.
  - v3: notes/templateKey and yearly recurrence coverage.
  - v4: settings block (theme mode/theme key/budget); missing accent/effect default to `default`/`glass`.
  - v5: cancellation metadata survives and item is treated as cancelled/inactive.
  - v6: accent key persisted/sanitized.
  - v7: surface effect persisted/sanitized.
  - v8: rich items (reminder time, extra leads), payments, custom templates.
  - Version 9+ is rejected with `Unsupported backup version 9`.
- Import UI in Settings > Backup:
  - Export backup (SAF `CreateDocument`, filename `renewal-tracker-backup.json`), Export CSV, Export Excel; status text reports success/failure locally.
  - Import backup (`OpenDocument` JSON/text) reads text; blank file -> empty-file status; parse failure -> import-failed status; success opens the preview dialog.
  - Scheduled local backups: enable switch, interval chips 1/3/7/14/30 days, last-run text, Back up now writes an encrypted `RNWB1` file under `files/backups`, Restore latest local backup reads it and opens the same preview dialog. Local backup hint explains the behavior.
  - Import preview dialog: title/hint plus summary lines for new items, duplicates, payments, templates, skipped rows (only when > 0) and settings present (only when present). Primary action **Merge** (calls `vm.applyImport(preview, replace = false)`), a full-width danger **Replace all** action (`replace = true`), and Cancel/dismiss.
  - `buildImportPreview` parses with `Backup.importJsonDetailed` and counts duplicates against current data by matching non-blank `clientId` or `duplicateKey` (lowercased name + cost + next date + currency). `applyImport` replaces or merges, applies imported settings when present, and reports `ImportComplete(count, skipped)` / `ImportFailed`.
- Sanitization/limits in `Backup`: max import chars/items/payments/templates, name/notes/template length caps, epoch-day bounds, update-timestamp guard, theme mode/theme/accent/effect key allow-lists. Hostile input handling is covered by existing tests and must remain intact.

## 6. Charts and their interaction model

All charts are custom Compose `Canvas`/layout components in `ui/design/charts/Charts.kt`, not a third-party chart library. The approved rework keeps custom charts and the calendar grid; Step 1+ may restyle their colors/type but must preserve interaction and semantics.

- **Reveal animation:** every chart uses `rememberChartReveal()` (850ms ease-out) and respects `AppTheme.reducedMotion` (instant when reduced motion is on).
- **ForecastChart** (Insights hero):
  - Receives 28-bucket forecast data from `buildForecastBuckets` (evenly divides selected 30/90/180/365-day window; active items only; repeats via `RenewalAnchor`; max 400 occurrences per item).
  - Draws 3 horizontal guides, smooth cubic area with vertical gradient, single total line or per-category colored lines sharing the total scale, peak bucket dot, and optional legend `FlowRow`.
  - Tap or horizontal drag selects a bucket: dashed guide + highlighted point + readout row with localized date range and formatted amount. Without a selection, shows first/mid/last date labels.
  - Semantics content description comes from the host (`a11y_chart_summary`).
- **CategoryDonutChart**:
  - 156dp donut on Insights (18dp stroke) and 100dp on Home (11dp stroke); animated sweep with gaps between slices; track + center slot.
  - Tapping a slice selects it: arc thickens, other arcs dim to 32% alpha, center swaps to selected slice label + integer percentage; tapping the same slice clears selection and restores the host center content. Hit testing accepts taps within the ring band only.
  - Home center total uses step-based auto-size inside a 62dp column; Insights legend is stacked below with dot + category label (up to 2 lines) + right-aligned amount.
- **MonthlyBarsChart** (Insights "Next 90 days" budget forecast block):
  - One bar per calendar month in the forecast window, animated heights with rounded caps, gradient highlight for peak/selected, label under each bar.
  - Host-driven single selection: tapping a bar calls `onBarSelected(index)` and updates the selected month header, total and tappable charge rows below; selected bar label swaps to formatted amount. First month is preselected. Standalone mode (no callback) toggles off on second tap.
  - Labels stay visible when bars are tall; axis labels use `labelSmall`; charge rows use the documented `titleSmall`/`bodySmall` typography split.
- **BudgetGauge**: open 270-degree ring with animated progress, gradient stroke, custom center content; used small in Home hero (54dp) and large in Insights budget card (132dp); over-budget swaps progress color to error.
- **PriceSparkline** (Detail price summary): gradient-filled line with end dot over price-history points; empty data draws nothing.
- **CategorySpendRow**: static horizontal progress row used in Stats/Home glance (label, amount, proportional fill, category color).
- **Other Insights visualizations:** trial-ending exposure rows, price-rise rows, cancellation savings card, payment history list (latest 8 + older count), year-recap share, Excel export.

## 7. Persistence, localization and theme guardrails to keep

- Persisted keys with fallback parsing:
  - Themes (9): `sage` (default), `ocean`, `clay`, `forest`, `sand`, `midnight`, `rose`, `mono`, `cupertino`.
  - Accents (11): `default` (default), `mint`, `cyan`, `cobalt`, `violet`, `magenta`, `rose`, `coral`, `amber`, `lime`, `mono`.
  - Effects (6): `glass` (default), `solid`, `soft`, `tinted`, `neumorphic`, `outline`.
  - Unknown/blank/case-mismatched values resolve to the defaults across `AppThemeId.fromKey`, `AccentId.fromKey`, `SurfaceEffectId.fromKey`, Settings sanitizers and Backup import/sanitization. Locked by `ThemeGuardrailTest`.
- Locales: `values`, `values-es`, `values-hi`, `values-pt-rBR`; 600 strings + 13 plurals each, identical names, all base plural quantities present (es/pt-BR add `many` for 9 plural resources), non-blank values, matching format specifiers. Locked by `LocalizationParityTest`.
- Contrast baseline: locked pairs and known current gaps are listed in `docs/baseline/step0/README.md`; `ThemeContrastTest` pins the currently guaranteed pairs for all 9 x 11 x light/dark combinations, leaving stricter M3 role-pair enforcement to Step 1.
