# KeySathi AI

**A friendlier keyboard for better conversations.** KeySathi is an Android-first AI keyboard: type normally, then ask AI to draft a reply, rewrite a message, fix wording, or translate—without leaving the app you're writing in.

> Early development preview. The Flutter companion screen and a basic native Android IME skeleton are in place. AI actions, Bengali input/layout support, production privacy disclosures, and Play Store readiness are still on the roadmap.

## Product direction

- Android-first, built with Flutter for the companion/onboarding experience and Kotlin `InputMethodService` for the actual system keyboard.
- AI requests will go through Keshab1997's existing **AI Key Hub** and its Dart client. No model-provider key should ship in the APK.
- The keyboard must not transmit typed text by itself. AI features should only run after an explicit action, with clear consent and an opportunity to review the generated text before insertion.
- Initial audience: people who switch between English and Bangla and want polished replies quickly.

## Current preview

The app home has a polished dark-green/mint brand direction, keyboard mock, four AI action chips, privacy note, setup checklist, settings sheet, and navigation placeholders. On Android, the setup flow opens system input-method settings and the native keyboard picker, then reads the OS-reported enabled/selected state. The Android IME has English QWERTY and Bangla phonetic composition, an optional number row, emoji strip, clipboard paste from an explicit tools action, basic local English word completions, long-press accented characters/punctuation, spacebar cursor movement, and Reply/Rewrite/Fix/Translate actions routed to AI Key Hub with a review-before-insert result strip. The Hub app token is saved encrypted with Android Keystore; provider keys stay in the Hub. The Avro asset passes 412 upstream reference vectors in local validation. Native Android compilation/device-level verification and a live Hub call with a rotated app token are still pending. This does not copy Gboard source, assets, branding, prediction models, or proprietary behavior.

## Run locally

```bash
flutter pub get
flutter run
```

For web-based UI review only (does not represent the Android system keyboard):

```bash
flutter run -d web-server --web-hostname 0.0.0.0 --web-port 4173
```

## GitHub Actions

The project uses the reusable workflows from [`flutter-builder`](https://github.com/Keshab1997/flutter-builder), pinned to `v1.19.2`:

- **Flutter CI** — manual format, analyze, and tests; it does not build an APK.
- **Manual Android Build** — manually choose an APK or AAB artifact.
- **Publish Signed Android Release** — manual only; Play upload is opt-in and requires release secrets.
- **Web Preview** — publishes branch previews to GitHub Pages on relevant pushes. One-time repository Pages configuration (`gh-pages` branch) is still needed; that setting has not been changed.
- **UI Screenshots** and **Widget-test diagnostics** — optional manual checks from the Actions tab.

No workflow has been run as part of setup. Keep signing credentials and any private dependency read token in GitHub Actions secrets, never in source control.

## Checks

```bash
flutter analyze
flutter test --fail-fast
```

## Milestones

See [`TODO.md`](TODO.md) for the implementation plan and acceptance criteria. Never commit AI Hub app tokens, Supabase service-role keys, or provider keys. Supply runtime values through local ignored configuration or CI secrets.
