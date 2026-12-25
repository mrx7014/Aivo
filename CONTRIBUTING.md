# Contributing to Aivo

Thank you for your interest in contributing to **Aivo**! Aivo is an open-source, privacy-first Android AI chat client licensed under **GPL-3.0**.

## Core Principles

Before opening a pull request, please make sure your changes uphold these non-negotiable project rules:

1. **Zero tracking or analytics**: Never add telemetry, crash reporters, ads, or third-party tracking SDKs.
2. **No secrets in the repository**: Never commit API keys, keystores (`*.jks`, `*.keystore`), `keystore.properties`, or `.env` files. All user API keys must stay encrypted via Android Keystore (`AES-256-GCM`) and pass through `SecretRedactor` before appearing in any UI log or export.
3. **Honest free-model labeling**: Never mark a model as free without verifying `$0` live pricing or an official provider free-tier policy, and always update `VerifiedFreeModels.VERIFIED_DATE` and `verificationSource` when changing curated entries.
4. **Untrusted data isolation**: Web pages (`read_url`), search snippets (`web_search`), and user-attached files must always remain wrapped as untrusted data and never be treated as instructions.
5. **Explicit Termux consent**: Models may only *propose* Termux commands. Never add automatic execution, background auto-approval, or "always allow" switches for `RUN_COMMAND`.
6. **Bilingual support**: Add both English (`app/src/main/res/values/strings.xml`) and Arabic (`app/src/main/res/values-ar/strings.xml`) strings for every user-facing label, and verify RTL layout behavior.

## Development Setup

- **JDK**: 21
- **Android SDK**: `platforms;android-37.1`, `build-tools;36.0.0`
- **Minimum Android version**: Android 8.0 (`minSdk 26`)

Run tests and a debug build locally:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Run Android Lint:

```bash
./gradlew lintDebug
```

## Pull Request Checklist

- [ ] Code compiles cleanly with `./gradlew assembleDebug`
- [ ] All unit tests pass with `./gradlew testDebugUnitTest`
- [ ] New networking, parsing, tool, or security logic includes JUnit tests
- [ ] Both English and Arabic (`values-ar`) string resources are updated
- [ ] No secrets, keystores, or analytics dependencies were introduced
- [ ] Changes follow Kotlin idioms, MVVM + Hilt architecture, and stable Material 3 Expressive APIs

## Licensing

By contributing to Aivo, you agree that your contributions will be licensed under the [GNU General Public License v3.0](LICENSE).
