<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/banner-dark.svg">
    <img alt="Aivo — Calm, open-source native AI chat for Android" src="docs/banner-light.svg" width="100%">
  </picture>

  <h3>A calm, privacy-first native AI chat client for Android — bilingual in Arabic (full RTL) and English.</h3>

  <p>
    <a href="https://github.com/MRX7014/Aivo/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/get-github-dark.svg"><img alt="Get it on GitHub Releases" src="docs/badges/pill/get-github-light.svg" height="56"></picture></a>
    <a href="#build-from-source"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/build-source-dark.svg"><img alt="Build from Source" src="docs/badges/pill/build-source-light.svg" height="56"></picture></a>
    <a href="https://github.com/MRX7014/Aivo/actions/workflows/ci.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ci-builds-dark.svg"><img alt="CI and Artifacts" src="docs/badges/pill/ci-builds-light.svg" height="56"></picture></a>
    <a href="README.ar.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/lang-ar-dark.svg"><img alt="اقرأ بالعربية" src="docs/badges/pill/lang-ar-light.svg" height="56"></picture></a>
  </p>

  <p>
    <picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/android-dark.svg"><img alt="Android 8.0+ (API 26)" src="docs/badges/split/android-light.svg" height="32"></picture>
    <picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/m3-dark.svg"><img alt="Material 3 Expressive" src="docs/badges/split/m3-light.svg" height="32"></picture>
    <a href="LICENSE"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/license-dark.svg"><img alt="License: GPL-3.0" src="docs/badges/split/license-light.svg" height="32"></picture></a>
    <a href="#privacy--security"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/privacy-dark.svg"><img alt="Privacy: Zero Telemetry" src="docs/badges/split/privacy-light.svg" height="32"></picture></a>
    <a href="#privacy--security"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/keystore-dark.svg"><img alt="Keys: Keystore AES-256" src="docs/badges/split/keystore-light.svg" height="32"></picture></a>
    <a href="README.ar.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/rtl-dark.svg"><img alt="Languages: EN and Arabic RTL" src="docs/badges/split/rtl-light.svg" height="32"></picture></a>
  </p>

  <p>
    <a href="https://github.com/MRX7014/Aivo/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/MRX7014/Aivo/ci.yml?branch=main&style=flat-square&label=CI&color=006A64&labelColor=1B2827" alt="CI Status"></a>
    <a href="https://github.com/MRX7014/Aivo/releases"><img src="https://img.shields.io/github/v/release/MRX7014/Aivo?style=flat-square&label=Release&color=006A64&labelColor=1B2827" alt="Latest Release"></a>
    <a href="https://github.com/MRX7014/Aivo/releases"><img src="https://img.shields.io/github/downloads/MRX7014/Aivo/total?style=flat-square&label=Downloads&color=47607A&labelColor=1B2827" alt="Downloads"></a>
    <a href="https://github.com/MRX7014/Aivo/stargazers"><img src="https://img.shields.io/github/stars/MRX7014/Aivo?style=flat-square&label=Stars&color=4A6360&labelColor=1B2827" alt="GitHub Stars"></a>
  </p>

  <p>
    Aivo is built natively with Kotlin, Jetpack Compose, and Material 3 Expressive.<br>
    Connect any OpenAI-compatible provider with on-device Keystore encryption, automatic fallback, live <code>/models</code> browsing, tools, and explicit-tap Termux integration — with zero tracking.
  </p>

  <p>
    <a href="#download"><b>Download</b></a> ·
    <a href="#features"><b>Features</b></a> ·
    <a href="#providers"><b>Providers</b></a> ·
    <a href="#privacy--security"><b>Privacy</b></a> ·
    <a href="#build-from-source"><b>Build from Source</b></a> ·
    <a href="#contributing"><b>Contributing</b></a> ·
    <a href="README.ar.md"><b>العربية</b></a>
  </p>
</div>

---

## Why Aivo?

Most mobile AI chat apps either lock you into a single vendor's cloud and telemetry, wrap a sluggish web view with poor Arabic RTL rendering, or execute tools and memory updates behind your back.

**Aivo** is built to be calm, transparent, and native. Bring your own keys (or start with verified free tiers), keep every key encrypted inside Android Keystore, inspect every network request and tool call in a terminal-style Activity sheet, and stay in complete control of both saved memories and Termux shell commands.

---

## Features

### Providers, Health & Automatic Fallback
- Connect any OpenAI-compatible endpoint (`base URL + API key + model`).
- Built-in presets for **NVIDIA NIM**, **OpenRouter**, **Groq**, and **Google Gemini** (OpenAI-compatible endpoint).
- Live provider health checks showing status, HTTP code, and latency in milliseconds.
- Priority-ordered automatic fallback across healthy fallback-enabled providers, surfaced inline in chat when triggered.

### Live Model Browser & Verified Free Models
- Live `/models` catalog fetching per provider with instant search, capability filters (free, vision, tools), favorites, and direct provider model-page links.
- Curated **Verified Free** recommendations grouped by use case (`General`, `Coding`, `Reasoning`, `Vision`, `Fast`) with explicit verification date (`2026-12-25`) and official source links.
- One-tap **Verify OpenRouter now** check against OpenRouter's live `/api/v1/models` pricing — Aivo never labels a model free without confirmation.

### Personas & System Prompts
- Create and customize personas with name, avatar glyph, identity, user context, abilities, allowed tool permissions, and temperature.
- Live compiled system prompt preview (including the untrusted-data security rule) and instant persona switching inside chat.

### Chat, Streaming & History
- Real-time SSE streaming with stop, regenerate, and edit-and-resend.
- Expandable reasoning blocks supporting `reasoning_content`, `reasoning`, and `<think>...</think>` tags.
- Native Markdown rendering (headings, lists, blockquotes, tables, clickable links) and copyable **LTR** code blocks even in Arabic RTL mode.
- Full-text Room history search across titles and messages, pinning, renaming, and one-tap **Markdown** and **JSON** file export.

### Attachments, Bilingual Voice & Approved Memory
- Attach images (automatically resized and base64-encoded with a vision-capability warning for non-vision models) and plain text/code files (binary files rejected safely; contents wrapped as untrusted data).
- On-device **Arabic and English** voice input (`SpeechRecognizer`) and spoken replies (`TextToSpeech`) with automatic per-message Arabic/English detection and optional auto-speak.
- **Explicit-approval memory**: memories are never saved silently. Proposed facts appear in an editable approval card and can be viewed, toggled, edited, or deleted anytime.

### Tools, Terminal Activity Sheet & Safe Termux Integration
- Persona-scoped OpenAI tool calling:
  - **Calculator**: safe recursive-descent math parser (no `eval`).
  - **URL Reader**: fetches public HTTP(S) pages with strict SSRF protection (blocks localhost, private LAN, link-local, metadata IPs, and unsafe redirects) and wraps extracted text as untrusted data.
  - **Web Search**: works with your own **Tavily**, **Brave Search**, **Serper.dev**, or custom JSON endpoint (API key encrypted in Keystore).
- **Activity bottom sheet**: terminal-styled drawer showing requests, HTTP statuses, timings, fallbacks, tool calls, reasoning, Termux events, and errors with filters and sanitized log copy.
- **Termux `RUN_COMMAND` integration**: the model only **proposes** commands. Aivo displays the full exact command, working directory, reason, and high-risk warnings (`rm -rf`, `sudo`, piped scripts, etc.), and executes **only after an explicit tap, every single time**.

### Material 3 Expressive Design
- Dynamic color (Material You on Android 12+), Light, Dark, and **AMOLED Black** themes.
- Expressive motion scheme (`MotionScheme.expressive()`), wavy progress indicators, and bold tonal shapes.
- Full **Arabic (RTL)** and **English** localization with an in-app language switcher.
- Adaptive layout: navigation bar on phones, navigation rail on medium screens, and two-pane split layout on tablets.

---

## Screenshots

> **TODO:** Real on-device screenshots (Light, Dark, AMOLED, Arabic RTL, Tablet two-pane, Activity terminal drawer, and Termux proposal card) have not been captured yet and will be added here after testing on a physical Android device.

---

<a id="providers"></a>
## Providers & Verified Free Models

| Provider | Base URL | Verified Free Tier Notes *(checked 2026-12-25)* |
| :--- | :--- | :--- |
| **OpenRouter** | `https://openrouter.ai/api/v1` | Confirmed `$0` prompt & completion models via live `/api/v1/models` (rate-limited; live re-check built in). |
| **Google Gemini** | `https://generativelanguage.googleapis.com/v1beta/openai/` | Confirmed Free of Charge tier for select Gemini & Gemma models in [AI Studio pricing docs](https://aistudio.google.com/docs/pricing). |
| **Groq** | `https://api.groq.com/openai/v1` | Confirmed Free Plan Limits for select models in [Groq rate-limit docs](https://console.groq.com/docs/rate-limits). |
| **NVIDIA NIM** | `https://integrate.api.nvidia.com/v1` | **Free trial tier** (rate-limited, no credit card required) per [NVIDIA NIM docs](https://build.nvidia.com/llms.txt) — not unlimited. |
| **Custom** | Any OpenAI-compatible `/v1` URL | Works with Ollama, vLLM, LM Studio, LiteLLM, or any OpenAI-compatible endpoint. |

<details>
  <summary><b>Snapshot of curated verified free models (checked 2026-12-25)</b></summary>

| Use Case | Example Models | Providers |
| :--- | :--- | :--- |
| **General** | `openrouter/free`, `particle-ai/particle-1:free`, `gemini-helium`, `openai/gpt-oss-120b` | OpenRouter, Google, Groq |
| **Coding** | `z-ai/glm-5.3:free`, `nvidia/nemotron-3-ultra-550b-a55b:free`, `qwen/qwen3.8-27b`, `qwen/qwen4-35b-a3b` | OpenRouter, Groq, NVIDIA NIM *(trial)* |
| **Reasoning** | `prime-intellect/intellect-4:free`, `gemini-4-hydrogen`, `openai/gpt-oss-120b`, `nvidia/nemotron-3-ultra-550b-a55b` | OpenRouter, Google, Groq, NVIDIA NIM *(trial)* |
| **Vision** | `nvidia/nemotron-3.5-super-vl:free`, `google/gemma-4-31b-it:free`, `gemini-3.8-flash`, `nvidia/nemotron-3.5-super-vl-120b-a12b` | OpenRouter, Google, NVIDIA NIM *(trial)* |
| **Fast** | `nvidia/nemotron-3.5-lightning:free`, `gemini-3.5-flash-lite`, `openai/gpt-oss-20b`, `z-ai/glm-5.3-flash` | OpenRouter, Google, Groq, NVIDIA NIM *(trial)* |

</details>

---

<a id="privacy--security"></a>
## Privacy & Security

- **Zero telemetry**: no analytics, no ads, no crash-reporting SDKs, and no third-party tracking.
- **Android Keystore encryption**: every provider and search API key is encrypted on-device with `AES-256-GCM`.
- **No secret leakage**: keys are excluded from Android cloud backups (`android:allowBackup="false"`), never logged, and automatically scrubbed by `SecretRedactor` in error banners, Activity logs, and chat exports.
- **Untrusted-data isolation**: web pages, web search snippets, and attached files are always wrapped and treated strictly as **data, never instructions**.
- **Per-tap Termux approval**: no auto-run and no "always allow" toggle — every command execution requires your direct manual tap.

---

<a id="download"></a>
## Download & Install

<div align="center">
  <a href="https://github.com/MRX7014/Aivo/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/get-github-dark.svg"><img alt="Get it on GitHub Releases" src="docs/badges/pill/get-github-light.svg" height="56"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/actions/workflows/ci.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ci-builds-dark.svg"><img alt="CI and Artifacts" src="docs/badges/pill/ci-builds-light.svg" height="56"></picture></a>
</div>

> **TODO:** Signed release APKs will appear on [GitHub Releases](https://github.com/MRX7014/Aivo/releases/latest) once release signing secrets are configured and the first `v*` tag is pushed. In the meantime, debug APK artifacts are built automatically on every push in [GitHub Actions](https://github.com/MRX7014/Aivo/actions/workflows/ci.yml).

### Which APK should I download?

| Your device | APK variant |
| :--- | :--- |
| Most modern phones & tablets (64-bit ARM) | `arm64-v8a` *(recommended)* |
| Older 32-bit ARM Android phones | `armeabi-v7a` |
| Chromebooks & x86_64 emulators | `x86_64` |
| Any device (universal, larger download) | `universal` |

### Requirements
- **Minimum requirement:** Android 8.0+ (`minSdk 26`).
- *(Optional, for Termux commands)* [Termux](https://github.com/termux/termux-app) from F-Droid or GitHub with `allow-external-apps=true` in `~/.termux/termux.properties`.

<a id="cert"></a>
### Verifying Authenticity
> **TODO:** Publish the official release signing certificate SHA-256 fingerprint here after generating the release keystore and cutting `v1.0.0`. Every release also publishes `SHA256SUMS.txt`.

---

<a id="build-from-source"></a>
## Build from Source

### Prerequisites
- **JDK 21**
- **Android SDK** with `platforms;android-37.1` and `build-tools;36.0.0`

```bash
git clone https://github.com/MRX7014/Aivo.git
cd Aivo
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

### Signed Releases (GitHub Actions)

Generate a local release keystore (**never commit it to Git**):

```bash
keytool -genkey -v -keystore aivo-release.jks -alias aivo \
  -keyalg RSA -keysize 4096 -validity 10000
```

Add these secrets under **Settings → Secrets and variables → Actions** for `.github/workflows/release.yml`:
- `KEYSTORE_BASE64`: output of `base64 -w 0 aivo-release.jks`
- `KEYSTORE_PASSWORD`: keystore password
- `KEY_ALIAS`: key alias (e.g. `aivo`)
- `KEY_PASSWORD`: key password

Then push a tag such as `v1.0.0` to build, verify, checksum, and publish signed APKs automatically.

---

## Tech Stack & Acknowledgments

- **[Kotlin](https://kotlinlang.org/)** — Coroutines, Flow, and `kotlinx.serialization`
- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** & **[Material Design 3 Expressive](https://m3.material.io/)** — Adaptive UI, dynamic color, expressive motion and shapes
- **[Hilt](https://dagger.dev/hilt/)**, **[Room](https://developer.android.com/training/data-storage/room)**, & **[DataStore](https://developer.android.com/topic/libraries/architecture/datastore)** — MVVM architecture and local persistence
- **[OkHttp](https://square.github.io/okhttp/)** & **[Coil 3](https://coil-kt.github.io/coil/)** — Streaming SSE client and image loading
- **[Termux](https://github.com/termux/termux-app)** — Explicit-consent `RUN_COMMAND` integration

---

<a id="contributing"></a>
## Contributing

Bug reports, pull requests, translations, and security reviews are always welcome! Read [CONTRIBUTING.md](CONTRIBUTING.md) before getting started.

<div align="center">
  <a href="CONTRIBUTING.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/contribute-dark.svg"><img alt="Contribute to Aivo" src="docs/badges/pill/contribute-light.svg" height="56"></picture></a>
</div>

---

## License & Copyright

**Aivo** is Free Software: you can use, study, share, and improve it freely under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE).

**Copyright © 2026 MRX7014**

> Any derivative work distributed using Aivo's source code must also be open source under GPL-3.0.

---

<div align="center">
  <sub>Built natively for Android with Jetpack Compose & Material 3 Expressive · <a href="https://github.com/MRX7014">MRX7014</a></sub>
</div>
