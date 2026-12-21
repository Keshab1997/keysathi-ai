# KeySathi AI

**A friendlier keyboard for better conversations.** KeySathi is an Android-first AI keyboard: type normally, then ask AI to draft a reply, rewrite a message, fix wording, or translate—without leaving the app you're writing in.

> Early development preview. The Flutter companion screen and a basic native Android IME skeleton are in place. AI actions, Bengali input/layout support, production privacy disclosures, and Play Store readiness are still on the roadmap.

## Product direction

- Android-first, built with Flutter for the companion/onboarding experience and Kotlin `InputMethodService` for the actual system keyboard.
- AI requests will go through Keshab1997's existing **AI Key Hub** and its Dart client. No model-provider key should ship in the APK.
- The keyboard must not transmit typed text by itself. AI features should only run after an explicit action, with clear consent and an opportunity to review the generated text before insertion.
- Initial audience: people who switch between English and Bangla and want polished replies quickly.

## Current preview

The app home has a polished dark-green/mint brand direction, keyboard mock, four AI action chips, privacy note, setup checklist, settings sheet, and navigation placeholders. The Android IME currently accepts basic English QWERTY key taps; its AI toolbar is intentionally a non-networking placeholder.

## Run locally

```bash
flutter pub get
flutter run
```

For web-based UI review only (does not represent the Android system keyboard):

```bash
flutter run -d web-server --web-hostname 0.0.0.0 --web-port 4173
```

## Checks

```bash
flutter analyze
flutter test --fail-fast
```

## Milestones

See [`TODO.md`](TODO.md) for the implementation plan and acceptance criteria. Never commit AI Hub app tokens, Supabase service-role keys, or provider keys. Supply runtime values through local ignored configuration or CI secrets.
