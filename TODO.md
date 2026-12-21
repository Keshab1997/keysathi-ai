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
- [x] Implement usable QWERTY/symbol layouts, number-row toggle, shift, delete, editor-action enter, punctuation/space keys, quick actions, and spacebar cursor control.
- [x] Add emoji quick insert, explicit clipboard paste, long-press accented-character/punctuation variants, and a lightweight local completion strip.
- [ ] Add predictive multilingual dictionary, swipe typing, voice typing (with explicit mic permission UX), and configurable themes/haptics.
- [x] Build onboarding that opens Android's input-method settings, shows the Android keyboard picker, and verifies selected/enabled state (never claim activation without OS confirmation).
- [x] Choose Bangla phonetic transliteration as the first input mode (Keshab's choice).
- [x] Replace the starter transliterator with an offline Avro-rule parser and keep MPL-1.1 notices/source obligations.
- [x] Add 412 upstream Avro conformance vectors to the preflight validation.
- [ ] Compile and verify the native IME on Android; compare a real-device typing session and candidate behavior against the Avro reference corpus.
- [ ] Add system dark mode, font scaling, landscape/tablet and small-screen behavior.
- [ ] Add native IME tests/manual verification on real Android devices; no sensitive-field text collection.

## Batch 3 — AI Key Hub integration
- [x] Use the documented native `/functions/v1/ai-chat` contract (same Hub endpoint as the Dart SDK) for the Android IME.
- [x] Add an Android Keystore-encrypted Hub credential screen; never save the provider API key in the app.
- [x] Wire Reply, Rewrite, Fix, and English↔Bangla Translate with explicit actions, result preview, Insert/Discard, and loading/error feedback.
- [x] Send only requested text, disable AI in password fields, and set `cache: false` for user text.
- [ ] Revoke the app token exposed in chat; configure a newly rotated app token in KeySathi Settings and validate a live request.
- [ ] Add native Android build/device tests and integration verification against the registered `keysathi` Hub app.
- [ ] Review Hub per-app quotas/rate limits and refine safe retry behavior.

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
