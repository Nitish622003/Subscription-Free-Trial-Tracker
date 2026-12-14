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
