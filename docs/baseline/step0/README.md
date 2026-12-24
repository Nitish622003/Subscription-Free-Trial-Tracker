# Step 0 Baseline and Guardrails

Date: 2026-12-22 (emulator captures finished early 2026-12-23)
Branch / commit: `practical` at `922ae11318a1459c3b759479bf78c1767a68ab4e`
App under test: `com.nitish.renewals`, `versionCode 2`, `versionName 1.1.0`

Scope: baseline evidence, behavior notes, and regression guardrails **only**. No app source,
resources, Gradle files, manifest, or UI behavior were changed in Step 0.

## Environment and capture method

- Physical phone (`RZ8RA1ZQTTM`) was not available for this pass.
- Fresh screenshots were captured from a debug build of `922ae11` installed on the
  Android emulator AVD `Medium_Phone_API_37.0` (Android API 37, x86_64).
- Overrides for every capture:
  - `wm size 720x1600`, `wm density 320` -> **360dp wide** viewport
  - `settings put system font_scale 1.3` -> **1.3x font scale**
  - Portrait, animations disabled for deterministic capture
  - Light system theme unless the file name says `dark`
- App data: 3 active items (`Spotify` yearly $11.99, `Spotify free trial` free, `Vehicle warranty`
  yearly $250.00), so the captures exercise a populated hero, category glance, cards, calendar,
  and backup fixture preview.
- For the Drafts captures only, two pending rows were inserted into the emulator's
  `detected_drafts` table (Netflix and YouTube Premium) using SQLite offline; the original
  database was restored after capturing and the temporary import file was removed from
  `/sdcard/Download`. Nothing in the app or repository data changed.
- Locale captures used `cmd locale set-app-locales` (`es`, `hi`, `pt-BR`, then reset to the
  default/English). Spanish is the primary long-copy locale.
- Historical images under `docs/screenshots/` were **not** reused as the Step 0 baseline because
  they were captured on 2026-12-20 or earlier, before the token/glass rebuild (`99884c0`) and the
  typography pass (`922ae11`).

## Deliverables in this folder

- `README.md` - this file: environment, test/guardrail record, screenshot index.
- `BEHAVIOR.md` - current behavior that later UI steps must preserve, with source references:
  Home card stack and large-text stacking, bulk selection, detected drafts, receipt OCR, backup
  export/import preview, custom charts, persistence/localization/theme guardrails.
- `screenshots/` - 24 fresh 360dp / 1.3x baseline captures listed below.

## New Step 0 guardrail tests (14 tests, 4 classes)

All test files are new; the 92 pre-existing tests were left untouched.

| Test class | Tests | What it locks |
|---|---:|---|
| `BackupFixturesTest` | 5 | `v1`..`v8` fixtures import with version, skipped count, item fields, settings presence/defaults, cancellation metadata, v8 payments/templates, and v9 rejection (`Unsupported backup version 9`). |
| `ThemeGuardrailTest` | 5 | The 9 persisted theme keys, 11 accent keys and 6 legacy effect keys agree across enums, `SettingsRepository`, `AccentDefaults`/`SurfaceEffectDefaults`, and `Backup`; unknown/blank/case-mismatched values fall back to defaults; older backups missing appearance keys default to `sage`/`default`/`glass`; all 198 theme x accent x light/dark token sets resolve with opaque core tokens. |
| `ThemeContrastTest` | 2 | Baseline guaranteed contrast pairs across all 198 token sets (see below), plus `contrastRatio` WCAG endpoints, `ensureContrast` repairs, and `blendArgb` alpha/rounding behavior. |
| `LocalizationParityTest` | 2 | `values`, `values-es`, `values-hi`, `values-pt-rBR` have identical 600 string names and 13 plural names, no duplicate/empty entries, every base plural quantity translated plus `other` (es/pt-BR additionally include CLDR `many` for 9 count plurals), and matching format arguments. |

Backup fixtures: `app/src/test/resources/backup-fixtures/v1.json` .. `v8.json`.

New test files:
- `app/src/test/java/com/app/myapplication/BackupFixturesTest.kt`
- `app/src/test/java/com/app/myapplication/ThemeGuardrailTest.kt`
- `app/src/test/java/com/app/myapplication/ThemeContrastTest.kt`
- `app/src/test/java/com/app/myapplication/LocalizationParityTest.kt`

### Baseline contrast contract (locked in `ThemeContrastTest`)

Checked for every one of the 9 themes x 11 accents x light/dark (198 sets):

| Foreground / background | Minimum ratio |
|---|---:|
| `onBackground` vs `background`, `surface`, `surfaceHigh` | 7.0 |
| `onSurface` vs `surface` | 7.0 |
| `muted` vs `background`, `surface`, `surfaceHigh` | 4.5 |
| `onPrimaryContainer` / `primaryContainer` | 4.5 |
| `onSecondaryContainer` / `secondaryContainer` | 4.5 |
| `onTertiaryContainer` / `tertiaryContainer` | 4.5 |
| `onHero` / `heroStart` | 4.5 |
| `onHeroMuted` / `heroEnd` | 4.5 |
| `onSuccess` / `success` | 4.5 |
| `onWarning` / `warning` | 4.5 |

Known **current** gaps documented but intentionally not enforced at baseline (strict role-pair
enforcement is a Step 1 requirement):

| Pair | Worst-case ratio across 198 sets |
|---|---:|
| `onHero` vs `heroEnd` | 4.05 |
| `onHeroMuted` vs `heroStart` | 1.43 |
| `onPrimary` vs `primary` | 3.23 |
| `onSecondary` vs `secondary` | 2.52 |
| `onTertiary` vs `tertiary` | 2.39 |
| `onError` vs `error` | 1.71 |

## Screenshot index

All images are 720x1600 px (360dp at density 320), portrait.

### English (default locale)

| File | Screen / state |
|---|---|
| `screenshots/en_360dp_1.3x_home_light.png` | Home top: header, spend hero, Next strip, search/filters, category glance, bottom dock |
| `screenshots/en_360dp_1.3x_home_dark.png` | Home top in dark appearance |
| `screenshots/en_360dp_1.3x_home_drafts_banner_light.png` | Home with the 2 detected-drafts banner |
| `screenshots/en_360dp_1.3x_home_list_light.png` | Home scrolled: Upcoming renewal cards with meta wrapping and Mark paid actions |
| `screenshots/en_360dp_1.3x_home_bulk_select_light.png` | Home bulk-selection bar after long-press on Spotify (1 selected, FlowRow actions) |
| `screenshots/en_360dp_1.3x_insights_top_light.png` | Insights top: range chips, forecast hero chart, 30/90/180-day selector |
| `screenshots/en_360dp_1.3x_insights_mid_light.png` | Insights forecast chart close-up, category legend, trial-ending and price-rise sections |
| `screenshots/en_360dp_1.3x_insights_lower_light.png` | Insights bottom: trials, price rises, saved by cancelling, payment history |
| `screenshots/en_360dp_1.3x_calendar_light.png` | Calendar month grid with busy-day dots, selected day, agenda list |
| `screenshots/en_360dp_1.3x_addedit_light.png` | Add item: quick-add actions stacked at 1.3x, service template grid |
| `screenshots/en_360dp_1.3x_detail_light.png` | Detail for Spotify: hero, info rows, payment history empty state |
| `screenshots/en_360dp_1.3x_drafts_light.png` | Detected subscriptions: two pending draft cards with Add/Dismiss |
| `screenshots/en_360dp_1.3x_settings_light.png` | Settings section list: Account, Premium, Security, Appearance, Defaults, Notifications |
| `screenshots/en_360dp_1.3x_settings_sections_light.png` | Settings scrolled: Appearance, Defaults, Notifications, Backup, privacy note |
| `screenshots/en_360dp_1.3x_backup_light.png` | Settings > Backup: export, import, CSV/Excel, scheduled encrypted backup |
| `screenshots/en_360dp_1.3x_backup_import_preview_light.png` | Import preview dialog for `v8.json` fixture (1 new, 0 duplicates, 1 payment, 1 template, settings update; Merge / Replace all / Cancel) |
| `screenshots/en_360dp_1.3x_appearance_dark.png` | Settings > Appearance with Dark selected (used while capturing the dark Home shot) |

### Spanish (longest translations)

| File | Screen / state |
|---|---|
| `screenshots/es_360dp_1.3x_home_light.png` | Home top with Spanish copy and drafts banner |
| `screenshots/es_360dp_1.3x_home_list_light.png` | Home scrolled: Spanish category glance and renewal cards |
| `screenshots/es_360dp_1.3x_insights_light.png` | Insights top: Spanish range chips (third chip clipped at right edge at 1.3x in baseline) |
| `screenshots/es_360dp_1.3x_addedit_light.png` | Add item: "Escanear recibo" / "Entrada manual" stacked at 1.3x |
| `screenshots/es_360dp_1.3x_drafts_light.png` | Detected subscriptions in Spanish (localized parsed field labels, Add/Dismiss) |

### Hindi and Portuguese (pt-BR)

| File | Screen / state |
|---|---|
| `screenshots/hi_360dp_1.3x_home_light.png` | Home top in Hindi |
| `screenshots/ptbr_360dp_1.3x_home_light.png` | Home top in pt-BR |

Baseline observations recorded from these captures (no fixes applied in Step 0):

- At 1.3x, Home's "Next" strip truncates its trailing date/price with an ellipsis; the drafts
  banner pushes hero/filters below the fold.
- The Spanish Insights range chip row overflows the right edge (third chip only partly visible).
- Spanish filter labels wrap/shrink inside their equal-height cells; "Todas las categorías" is
  clipped by the cell width at 360dp / 1.3x.
- At >=1.2x font scale the Add/Edit quick-add actions intentionally stack full width.
- Bulk-selection mode keeps all actions visible via `FlowRow` below the selection header.

## Verification

Unit tests (JUnit 4, debug variant):

```powershell
$env:JAVA_HOME='C:\Program Files\JetBrains\PyCharm Community Edition 2023.3.4\jbr'
.\gradlew.bat :app:testDebugUnitTest --max-workers=1 --console=plain --no-configuration-cache `
  "-Dorg.gradle.jvmargs=-Xmx1536m -Dfile.encoding=UTF-8" `
  "-Dkotlin.daemon.jvmargs=-Xmx1024m" `
  "-Porg.gradle.java.installations.auto-detect=false" `
  "-Porg.gradle.java.installations.auto-download=false" `
  "-Porg.gradle.java.installations.paths=C:/Users/nitis/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2"
```

Result on `922ae11` + Step 0 additions (2026-12-23): `BUILD SUCCESSFUL`, **106 tests**
(92 pre-existing untouched + 14 new), 0 failures. XML results are written to
`app/build/test-results/testDebugUnitTest/TEST-*.xml`.

Release APK baseline (unchanged by Step 0): `app-release.apk` = 4,548,569 bytes
(4.34 MiB), SHA-256 `095B1A3472D30E958E8A9C5125AE57C2D3471C03ED8C62C599F3BC679F1644E0`.

Changed/added files in Step 0:

- added `docs/baseline/step0/{README.md,BEHAVIOR.md,screenshots/*.png}`
- added the 4 test classes above
- added `app/src/test/resources/backup-fixtures/v1.json` .. `v8.json`

No existing tracked file was modified. (Pre-existing untracked `.agents/`, `DESIGN-android.md`,
and `skills-lock.json` were left untouched.)
