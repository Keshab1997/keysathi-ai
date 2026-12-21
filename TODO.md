# KeySathi AI — delivery checklist

## Batch 1 — foundation & visual direction
- [x] Create a standalone public Android-first Flutter repo.
- [x] Establish product name, app shell, premium visual direction, and responsive home UI.
- [x] Add basic Android `InputMethodService` registration and English QWERTY key entry.
- [x] Add first-run keyboard setup checklist and privacy-first messaging.
- [x] Install Flutter Builder workflows for manual CI, build/release, web preview, screenshots, and widget diagnostics (pinned to `v1.19.2`).
- [ ] Configure GitHub Pages for public branch previews (requires repo Settings permission).
- [ ] Review the name for Play Store/trademark clearance before release; name availability is not a guarantee of commercial success.

## Batch 2 — real keyboard experience
- [ ] Implement robust QWERTY layouts, symbols/numbers, shift, delete, enter/action keys, haptics, cursor control, and keyboard switching.
- [x] Build onboarding that opens Android's input-method settings, shows the Android keyboard picker, and verifies selected/enabled state (never claim activation without OS confirmation).
- [x] Choose Bangla phonetic transliteration as the first input mode (Keshab's choice).
- [x] Replace the starter transliterator with an offline Avro-rule parser and keep MPL-1.1 notices/source obligations.
- [x] Add 412 upstream Avro conformance vectors to the preflight validation.
- [ ] Compile and verify the native IME on Android; compare a real-device typing session and candidate behavior against the Avro reference corpus.
- [ ] Add system dark mode, font scaling, landscape/tablet and small-screen behavior.
- [ ] Add native IME tests/manual verification on real Android devices; no sensitive-field text collection.

## Batch 3 — AI Key Hub integration
- [ ] Inspect and use the existing `ai_key_hub/client_dart` contract; register the app in the Hub and configure runtime app credentials outside source control.
- [ ] Implement reply, rewrite, grammar, translate and tone actions with editable result preview, insert/undo, loading/error/retry states.
- [ ] Require a deliberate user action before sending text; send only the minimum requested text, redact sensitive fields, and never retain raw keystrokes.
- [ ] Define per-app quotas, rate limits, model fallback, and offline/basic typing behavior.
- [ ] Add mocked tests for AI states plus integration verification against a configured test Hub app.

## Batch 4 — release quality
- [ ] Add accessibility semantics, localization (English/Bangla), privacy policy, data-safety disclosures, and support links.
- [ ] Add analytics only with clear disclosure/consent; avoid logging typed content.
- [ ] Create screenshots, Play Store listing assets, pricing/free-tier experiments, and onboarding funnel.
- [ ] Run full Flutter analyze/tests and Android device QA; prepare release artifacts only after explicit release approval.

## Acceptance checklist for MVP
- [ ] Basic typing is reliable and stays on device.
- [ ] AI text is sent only after an explicit action and is reviewable before insertion.
- [ ] No API provider secrets are bundled in the app.
- [ ] Keyboard can be enabled/selected with clear instructions and disabled without losing access to other keyboards.
- [ ] English and Bangla behavior is clearly defined and tested.
