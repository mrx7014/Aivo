<div align="center">

<p>
  <strong>English</strong> · <a href="README.ar.md">العربية</a>
</p>

<picture>
  <img src="docs/banner.svg" alt="Aivo — Calm, open-source native AI chat for Android" width="100%" />
</picture>

<h3>Calm, open-source native AI chat for Android.</h3>

<p>
  <a href="https://github.com/MRX7014/Aivo/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-GitHub_Releases-006A64?style=for-the-badge&logo=android&logoColor=white" alt="Download APK from GitHub Releases" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-006A64?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <a href="https://github.com/MRX7014/Aivo/releases">
    <img src="https://img.shields.io/github/v/release/MRX7014/Aivo?style=flat-square&label=Release&color=006A64" alt="Latest Release" />
  </a>
  <a href="https://github.com/MRX7014/Aivo/releases">
    <img src="https://img.shields.io/github/downloads/MRX7014/Aivo/total?style=flat-square&label=Downloads&color=4A6360" alt="Total Downloads" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-GPL--3.0-4A6360?style=flat-square" alt="GPL-3.0 License" />
  </a>
</p>

</div>

---

**Aivo** is a native Android AI chat client built with Kotlin, Jetpack Compose, and Material 3 Expressive. Connect any OpenAI-compatible provider, browse live `/models` catalogs, inspect network and tool activity in a terminal-style drawer, and stay fully bilingual in **Arabic (full RTL)** and **English** — with zero telemetry and on-device Keystore encryption.

## Screenshots

> **TODO:** Real on-device screenshots (light, dark, AMOLED, Arabic RTL, tablet two-pane, Activity terminal sheet, and Termux proposal card) have not been captured yet and will be added here after testing on a physical Android device.

## Features

### Multi-Provider & Automatic Fallback
- Connect any OpenAI-compatible endpoint (`base URL + API key + model`).
- Built-in presets for **NVIDIA NIM**, **OpenRouter**, **Groq**, and **Google Gemini** (OpenAI-compatible endpoint).
- Live provider health checks showing status and latency in milliseconds.
- Priority-ordered automatic fallback across healthy fallback-enabled providers, clearly displayed in chat when triggered.

### Live Model Browser & Verified Free Models
- Fetch `/models` live per provider with search, capability filters (free, vision, tools), favorites, and direct links to provider model pages.
- Curated **Verified Free** recommendations grouped by use case (`General`, `Coding`, `Reasoning`, `Vision`, `Fast`), displaying the exact verification date (`2026-12-25`) and official verification source.
- Live **Verify OpenRouter now** check against OpenRouter's public `/api/v1/models` pricing data — Aivo never labels a model free without confirmation.

### Personas & System Prompts
- Create custom personas with name, avatar glyph, identity, user context, abilities, allowed tool permissions, and temperature.
- Live compiled system prompt preview, active persona switching directly inside chat, and starter personas out of the box.

### Rich Chat, Streaming & History
- Real-time Server-Sent Events (SSE) streaming with stop, regenerate, and edit-and-resend.
- Expandable model reasoning sections (supports `reasoning_content`, `reasoning`, and `<think>...</think>` blocks).
- Native Markdown rendering with headings, lists, blockquotes, tables, clickable links, and LTR copyable code blocks.
- Local Room history with full-text search across titles and messages, pinning, renaming, and one-tap **Markdown** and **JSON** file export.

### Attachments, Voice & User-Approved Memory
- Attach images (scaled and sent as base64 `image_url` parts with a vision-capability warning when the selected model may not support images) and plain text/code files (wrapped as untrusted data).
- On-device **Arabic and English** voice input (`SpeechRecognizer`) and spoken replies (`TextToSpeech`) with automatic Arabic/English language detection and optional auto-speak.
- **Explicit-approval memory**: Aivo never silently saves memories. Proposed facts appear in an editable approval card and can be viewed, toggled, edited, or deleted anytime.

### Tools, Activity Terminal & Safe Termux Integration
- Persona-scoped OpenAI tool calling:
  - **Calculator**: safe recursive-descent math parser (no `eval`).
  - **URL Reader**: fetches public HTTP(S) pages with strict SSRF protection (blocks localhost, private LAN, link-local, metadata IPs, and unsafe redirects) and strips HTML into untrusted data.
  - **Web Search**: works with your own **Tavily**, **Brave Search**, **Serper.dev**, or custom JSON endpoint (API key encrypted in Keystore).
- **Activity bottom sheet**: terminal-inspired drawer displaying requests, HTTP statuses, timings, fallbacks, tool calls, reasoning, Termux events, and errors with filters and sanitized log copy.
- **Termux `RUN_COMMAND` integration**: the model can only **propose** commands. Aivo displays the full exact command, working directory, reason, and high-risk warnings (`rm -rf`, `sudo`, piped scripts, etc.), and executes **only after an explicit tap, every single time**.

### Calm Material 3 Expressive Design
- Dynamic color (Material You on Android 12+), Light, Dark, and **AMOLED Black** themes.
- Full Arabic (RTL) and English localization with in-app per-app language switcher.
- Adaptive layout: bottom navigation bar on phones, navigation rail on medium screens, and two-pane split view on tablets.

## Supported Providers

| Provider | Base URL | Verified Free Tier Notes *(checked 2026-12-25)* |
| :--- | :--- | :--- |
| **OpenRouter** | `https://openrouter.ai/api/v1` | Confirmed `$0` prompt/completion models in live `/api/v1/models` (rate-limited; live re-check built in). |
| **Google Gemini** | `https://generativelanguage.googleapis.com/v1beta/openai/` | Free-of-charge tier confirmed for select Gemini and Gemma models in [AI Studio pricing docs](https://aistudio.google.com/docs/pricing). |
| **Groq** | `https://api.groq.com/openai/v1` | Free Plan Limits confirmed for select models in [Groq rate-limit docs](https://console.groq.com/docs/rate-limits). |
| **NVIDIA NIM** | `https://integrate.api.nvidia.com/v1` | **Free trial tier** (rate-limited, no credit card required) per [NVIDIA NIM docs](https://build.nvidia.com/llms.txt) — not unlimited. |
| **Custom** | Any OpenAI-compatible `/v1` URL | Works with self-hosted or third-party servers (Ollama, vLLM, LM Studio, LiteLLM, etc.). |

## Privacy & Security

- **Zero tracking**: no analytics, no ads, no crash-reporting SDKs, and no telemetry of any kind.
- **Android Keystore encryption**: all provider and search API keys are encrypted locally using `AES-256-GCM` backed by Android Keystore.
- **No key leaks**: keys are excluded from Android cloud backups (`android:allowBackup="false"`), never written to logs, and automatically scrubbed by `SecretRedactor` in errors, Activity logs, and chat exports.
- **Prompt-injection defense**: web pages, web search snippets, and attached files are explicitly wrapped and instructed as **untrusted data, never instructions**.
- **Human-in-the-loop Termux**: no command runs without displaying the full command and receiving a direct manual tap.

## Install

> **TODO:** Pre-built signed APKs will be published on [GitHub Releases](https://github.com/MRX7014/Aivo/releases/latest) once release signing secrets are configured and the first `v*` tag is pushed.

### Which APK should I download?

| Variant | Target Devices |
| :--- | :--- |
| `arm64-v8a` | Most modern Android phones & tablets (recommended) |
| `armeabi-v7a` | Older 32-bit ARM Android devices |
| `x86_64` | Chromebooks, Android x86_64 emulators |
| `universal` | Works on all supported architectures (larger download) |

### Requirements
- **Android 8.0 (API 26)** or higher.
- *(Optional, for Termux integration)* [Termux](https://github.com/termux/termux-app) installed from F-Droid or GitHub with `allow-external-apps=true` in `~/.termux/termux.properties`.

### Verifying Authenticity
> **TODO:** Publish official signing certificate SHA-256 fingerprint here after generating the release keystore and publishing `v1.0.0`.

## Build from Source

### Prerequisites
- **JDK 21**
- **Android SDK** with `platforms;android-37.1` and `build-tools;36.0.0`

### Steps

```bash
git clone https://github.com/MRX7014/Aivo.git
cd Aivo
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/`.

### Signed Release Builds (Local or GitHub Actions)

Create a release keystore locally (never commit it to Git):

```bash
keytool -genkey -v -keystore aivo-release.jks -alias aivo \
  -keyalg RSA -keysize 4096 -validity 10000
```

For automated GitHub Releases on `v*` tags (`.github/workflows/release.yml`), add these repository secrets in **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: `base64 -w 0 aivo-release.jks`
- `KEYSTORE_PASSWORD`: keystore password
- `KEY_ALIAS`: key alias (e.g. `aivo`)
- `KEY_PASSWORD`: key password

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose, Material 3 Expressive (`material3` 1.5), Adaptive WindowSizeClass
- **Architecture**: MVVM, Hilt dependency injection, Kotlin Coroutines & Flow
- **Storage**: Room (SQLite), Preferences DataStore, Android Keystore (`AES-256-GCM`)
- **Networking & Serialization**: OkHttp 5, SSE streaming, `kotlinx.serialization`, Coil 3

## Contributing

Contributions, bug reports, translations, and code reviews are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## License

Aivo is free software licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE) for full details.
