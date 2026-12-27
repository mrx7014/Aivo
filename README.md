<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/banner-dark.svg">
    <img alt="Aivo — Calm, open-source native AI chat for Android" src="docs/banner-light.svg" width="100%">
  </picture>

  <h3>A calm, privacy-first native AI chat client for Android with Arabic (RTL) &amp; English support.</h3>

  <p>
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/get-github-dark.svg"><img alt="Get it on GitHub" src="docs/badges/pill/get-github-light.svg" height="56"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/actions/workflows/android-build.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/get-actions-dark.svg"><img alt="Latest Actions APKs" src="docs/badges/pill/get-actions-light.svg" height="56"></picture></a>
  <a href="#features"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/features-dark.svg"><img alt="Explore Features" src="docs/badges/pill/features-light.svg" height="56"></picture></a>
  <a href="#building-from-source"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/docs-dark.svg"><img alt="Read Docs" src="docs/badges/pill/docs-light.svg" height="56"></picture></a>
  </p>
  <p>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/android-dark.svg"><img alt="Android 8.0+" src="docs/badges/split/android-light.svg" height="32"></picture>
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/release-dark.svg"><img alt="Latest Release" src="docs/badges/split/release-light.svg" height="32"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/downloads-dark.svg"><img alt="Downloads" src="docs/badges/split/downloads-light.svg" height="32"></picture></a>
  <a href="LICENSE"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/license-dark.svg"><img alt="License: GPL-3.0" src="docs/badges/split/license-light.svg" height="32"></picture></a>
  </p>

  <p>
    Aivo brings NVIDIA NIM, OpenRouter, Groq, Google Gemini, Hugging Face (Spaces, Blogs &amp; Router), and any OpenAI-compatible server into a native Jetpack Compose &amp; Material 3 Expressive app — complete with an isolated <b>Aivo Dark</b> mode.<br>
    Everything stays on your device — Android Keystore encryption, no accounts, no ads, no tracking.
  </p>

  <p>
    <a href="#download"><b>Download APK</b></a> ·
    <a href="#features"><b>Features</b></a> ·
    <a href="#aivo-dark"><b>Aivo Dark</b></a> ·
    <a href="#providers"><b>Providers</b></a> ·
    <a href="#screenshots"><b>Screenshots</b></a> ·
    <a href="#building-from-source"><b>Build</b></a> ·
    <a href="#privacy"><b>Privacy</b></a> ·
    <a href="#license"><b>License</b></a> ·
    <a href="README.ar.md"><b>العربية</b></a>
  </p>
</div>

---

## Why Aivo?

Most mobile AI chat apps either lock you into a single vendor with telemetry, wrap a sluggish web view with broken Arabic RTL layout, or save memory and execute tools behind your back.

**Aivo** puts full control back on your phone — connect **NVIDIA NIM**, **OpenRouter**, **Groq**, **Google Gemini**, **Hugging Face**, or any custom OpenAI-compatible server, test any endpoint live before saving, switch seamlessly to an isolated password-locked **Aivo Dark** uncensored terminal workspace, encrypt every API key in **Android Keystore (`AES-256-GCM`)**, inspect every request and tool call in a terminal-style Activity sheet, and approve every memory save or Termux command explicitly.

---

<a id="features"></a>
## Features

### Providers, Full Hugging Face Support, Live Test & Fallback
- Built-in presets with **official brand logos** for **NVIDIA NIM**, **OpenRouter**, **Groq**, **Google Gemini**, **Hugging Face**, and **Custom OpenAI-Compatible** endpoints (`base URL + API key + model`)
- **Full Hugging Face link support** in both Normal Chat and Aivo Dark:
  - **HF Spaces** (`https://huggingface.co/spaces/<owner>/<space>`) with automatic `.hf.space` resolution and live **Gradio SSE API** streaming
  - **HF Blogs** (`https://huggingface.co/blog/<author>/<slug>`) with automatic live extraction of embedded `/v1` OpenAI APIs, model IDs, or Spaces
  - **Direct `.hf.space` hosts** and **HF Model repos** routed through `https://router.huggingface.co/v1`
- Built-in **Live Endpoint Test** button inside every Add/Edit Provider & Model dialog showing a copyable monospace diagnostic log (resolved URL, HTTP status, latency, and exact error diagnostics) before saving, with realistic example placeholders on every input
- Live provider health & latency checks, quick provider switcher with official logos inside Chat, and priority-ordered **automatic fallback** shown inline when triggered
- All API keys (Normal providers, Uncensored providers, and Search API) encrypted on-device with **Android Keystore (`AES-256-GCM`)**, excluded from cloud backups (`allowBackup="false"`), never logged, and scrubbed by `SecretRedactor`

### Chat, Search & Thinking Toggles, & Local History
- **Search & Thinking composer toggles** in both Normal and **Aivo Dark** modes — toggle live web grounding and deep reasoning with one tap, featuring automatic graceful fallback (live search fallback + automatic HTTP `400/422` retry without `reasoning_effort`/tools) so unsupported models never break
- Real-time SSE streaming (OpenAI & Gradio Spaces) with stop, regenerate, edit-and-resend, and an expandable **Reasoning / Thinking** card (`reasoning_content`, `reasoning`, `<think>...</think>`)
- Native Markdown renderer with headings, lists, blockquotes, tables, clickable links, and copyable **LTR** code blocks
- Local Room history (strictly isolated between Normal and Aivo Dark) with full-text search across titles and messages, pinning, renaming, and **Markdown** / **JSON** file export

### Verified Free Models & Favorites
- Curated **Verified Free** recommendations grouped by use case (`General`, `Coding`, `Reasoning`, `Vision`, `Fast`) with **official model & provider logos**, verification date (`2026-12-25`), clickable model-page & source links, and instant search
- Dedicated **Favorites** tab and one-tap **Verify OpenRouter now** live `$0` check — Aivo never labels a model free without confirmation
- Dedicated **Top Models** tab *(Coming Soon)* planned for curated benchmarks & leaderboards

### Attachments, Bilingual Voice & User-Approved Memory
- Image attachments (downscaled + base64 with vision-capability warning when needed) and plain text/code file attachments (binary files rejected; content wrapped as untrusted data)
- On-device **Arabic & English** voice input (`SpeechRecognizer`) and spoken replies (`TextToSpeech`) with automatic Arabic/English detection and optional auto-speak
- **Explicit-approval memory**: proposed facts appear in an editable approval card and are never saved silently; view, edit, toggle, or delete memories anytime in Settings

### Tools, Activity Terminal & Safe Termux Integration
- OpenAI tool calling with a safe recursive-descent **Calculator**, SSRF-protected **URL Reader** (blocks localhost, private LAN, link-local, metadata IPs, and unsafe redirects), and **Web Search** (Tavily, Brave, Serper, custom JSON API, plus zero-key DuckDuckGo Lite fallback for the Chat Search toggle)
- **Activity bottom sheet** (terminal look) displaying requests, status codes, timings, fallbacks, tool calls, reasoning, Termux events, and errors with filters and sanitized copy
- **Termux `RUN_COMMAND` integration**: the model only **proposes** commands; Aivo displays the full command, working directory, reason, and high-risk warnings (`rm -rf`, `sudo`, piped scripts), running **only after an explicit tap, every time**

### Material 3 Expressive Design, Customization & Navigation
- **Startup Boot Animation** + branded Home header displaying the active app icon, name, and live version badge
- **Material 3 Expressive** motion (`MotionScheme.expressive()`), wavy progress indicators, Dynamic Color (Material You), **6 built-in expressive color palettes** (`Aivo Teal`, `Violet Pulse`, `Coral Rose`, `Solar Amber`, `Emerald`, `Ocean Cobalt`), Light, Dark, and **AMOLED pure black**
- **9 Adaptive App Icons**: Material You monochrome-aware default icon (Android 13+) plus 8 selectable custom launcher icons (`Neo Spark`, `Obsidian`, `Solar Coral`, `Crimson Eye`, `Emerald Pulse`, `Arctic Prism`, `Golden Aura`, `Aivo Dark`) switchable inside Settings
- **Display & Navigation Controls**: Live **App Font Size** slider, **Display DPI** slider with explicit `Apply` / `Reset`, optional **Floating Navigation Bar**, native **in-app Back & edge swipe-back** (`BackHandler` + Android 13+ predictive back), adaptive phone/rail/tablet two-pane layout, and a dedicated **About Aivo** screen

---

<a id="aivo-dark"></a>
## Aivo Dark (Uncensored Mode)

Aivo includes a dedicated **Uncensored** tab that transforms the app into **Aivo Dark** — an isolated crimson terminal workspace designed for unfiltered models:

- **Built-in Xortron + Any Provider**: Start immediately with the built-in **Xortron** model (no API key required) or tap **+ Add Model** to add custom models from **any provider** (NVIDIA NIM, OpenRouter, Groq, Google Gemini, Hugging Face Spaces/Blogs/Models, or Custom OpenAI) with Keystore-encrypted keys and live **Test** diagnostics
- **Clean Model Cards**: Every model bar includes its logo, Activate/Deactivate toggle, and direct outer **Edit**, **Info**, and **Delete** controls
- **5 Randomized Boot Animations**: Cycles randomly (without repeating) through `Radar Lock`, `Neural Lattice`, `Cipher Oscilloscope`, `Hex Matrix Breach`, and `Abyss Eye` every time Aivo Dark is activated, paired with Matrix rain, CRT scanlines, and `root@aivo` terminal prompts
- **Strict Conversation & Routing Isolation**: Room v2 isolates Aivo Dark chats completely from Normal chats; activating Aivo Dark locks normal providers, models, and themes until deactivated
- **Uncensored Password Lock**: Protect the Uncensored tab from Settings with an alphanumeric password (salted `PBKDF2-SHA256`), randomized security questions for self-service recovery, and one-tap manual Lock
- **Built-in PII Scrubber**: Optional toggle to scrub emails, phone numbers, and API keys before sending to external servers

---

<a id="providers"></a>
## Providers & Verified Free Models

| Provider | Base URL | Verified Free Tier & Notes *(checked 2026-12-25)* |
| :--- | :--- | :--- |
| **OpenRouter** | `https://openrouter.ai/api/v1` | Verified `$0` prompt & completion models via live `/api/v1/models` (rate-limited; live re-check built in) |
| **Google Gemini** | `https://generativelanguage.googleapis.com/v1beta/openai/` | Confirmed Free of Charge tier for select Gemini & Gemma models ([AI Studio pricing](https://aistudio.google.com/docs/pricing)) |
| **Groq** | `https://api.groq.com/openai/v1` | Confirmed Free Plan Limits for select models ([Groq rate limits](https://console.groq.com/docs/rate-limits)) |
| **NVIDIA NIM** | `https://integrate.api.nvidia.com/v1` | **Free trial tier** (rate-limited, no credit card required) per [NVIDIA NIM docs](https://build.nvidia.com/llms.txt) — not unlimited |
| **Hugging Face** | `https://router.huggingface.co/v1` | Supports HF Router models, HF Spaces (`huggingface.co/spaces/...` & `.hf.space` Gradio SSE), and HF Blogs (`huggingface.co/blog/...`) |
| **Custom** | Any OpenAI-compatible `/v1` URL | Works with Ollama, vLLM, LM Studio, LiteLLM, or any OpenAI-compatible server |

<details>
<summary><b>Verified Free Models Snapshot (checked 2026-12-25)</b></summary>

| Use Case | Example Models | Providers |
| :--- | :--- | :--- |
| **General** | `openrouter/free`, `particle-ai/particle-1:free`, `gemini-helium`, `openai/gpt-oss-120b` | OpenRouter, Google, Groq |
| **Coding** | `z-ai/glm-5.3:free`, `nvidia/nemotron-3-ultra-550b-a55b:free`, `qwen/qwen3.8-27b`, `qwen/qwen4-35b-a3b` | OpenRouter, Groq, NVIDIA NIM *(trial)* |
| **Reasoning** | `prime-intellect/intellect-4:free`, `gemini-4-hydrogen`, `openai/gpt-oss-120b`, `nvidia/nemotron-3-ultra-550b-a55b` | OpenRouter, Google, Groq, NVIDIA NIM *(trial)* |
| **Vision** | `nvidia/nemotron-3.5-super-vl:free`, `google/gemma-4-31b-it:free`, `gemini-3.8-flash`, `nvidia/nemotron-3.5-super-vl-120b-a12b` | OpenRouter, Google, NVIDIA NIM *(trial)* |
| **Fast** | `nvidia/nemotron-3.5-lightning:free`, `gemini-3.5-flash-lite`, `openai/gpt-oss-20b`, `z-ai/glm-5.3-flash` | OpenRouter, Google, Groq, NVIDIA NIM *(trial)* |

</details>

---

<a id="screenshots"></a>
## Screenshots

<div align="center">

<table>
  <tr>
    <td align="center" width="33%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/home-dark.png">
        <img src="docs/screenshots/home-light.png" width="230" alt="Home Screen">
      </picture>
      <br /><b>Home Screen</b>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/chat.png" width="230" alt="AI Chat"><br /><b>AI Chat</b>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/models.png" width="230" alt="Models"><br /><b>Models</b>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/uncensored-hub.png" width="230" alt="Uncensored Hub"><br /><b>Uncensored Hub</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/xortron-chat.png" width="230" alt="Aivo Dark Chat"><br /><b>Aivo Dark Chat</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/settings-providers.png" width="230" alt="Settings &amp; Providers"><br /><b>Settings &amp; Providers</b>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/settings-icons.png" width="230" alt="App Icons"><br /><b>App Icons</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/settings-password.png" width="230" alt="Uncensored Password"><br /><b>Uncensored Password</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/arabic-rtl-home.png" width="230" alt="Arabic RTL"><br /><b>Arabic RTL</b>
    </td>
  </tr>
</table>

</div>

---

<a id="download"></a>
## Download

<div align="center">
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/get-github-dark.svg"><img alt="Get it on GitHub" src="docs/badges/pill/get-github-light.svg" height="56"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/actions/workflows/android-build.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/get-actions-dark.svg"><img alt="Latest Actions APKs" src="docs/badges/pill/get-actions-light.svg" height="56"></picture></a>
</div>

#### Which APK should I download?

Aivo ships four installable release APKs on every `v*` tag or manual GitHub Actions release run:

| Your device | APK file |
| :--- | :--- |
| Most modern phones and tablets (64-bit, `arm64-v8a`) | `Aivo-v2.1.0-arm64-v8a.apk` |
| Older 32-bit ARM phones (`armeabi-v7a`) | `Aivo-v2.1.0-armeabi-v7a.apk` |
| Chromebooks & x86_64 emulators (`x86_64`) | `Aivo-v2.1.0-x86_64.apk` |
| Any device (universal, larger download) | `Aivo-v2.1.0-universal.apk` |

- **Not sure?** Choose `arm64-v8a` for almost all modern phones, or `universal` if unsure.
- Every release includes `checksums.txt` (SHA-256) and full release notes in [CHANGELOG.md](CHANGELOG.md).

### Requirements
**Minimum Requirement:** Android 8.0+ (API 26) · **Target SDK:** 36 *(Optional: [Termux](https://github.com/termux/termux-app) with `allow-external-apps=true` in `~/.termux/termux.properties`)*

---

<a id="building-from-source"></a>
## Building from Source

Requires **JDK 21** and Android SDK **`platforms;android-37.1`** + **`build-tools;36.0.0`**.

```bash
git clone https://github.com/MRX7014/Aivo.git
cd Aivo

./gradlew testDebugUnitTest   # Run unit tests (60 tests)
./gradlew assembleDebug       # Build Debug APK
./gradlew lintDebug           # Run Android Lint checks
./gradlew -Paivo.enableAbiSplits=true assembleRelease  # Build R8-minified Release APKs
```

<details>
<summary><b>Signed Release Setup (GitHub Secrets)</b></summary>

Generate a local release keystore (**never commit it to Git**):

```bash
keytool -genkey -v -keystore aivo-release.jks -alias aivo \
  -keyalg RSA -keysize 4096 -validity 10000
```

Add these secrets under **Settings → Secrets and variables → Actions** for `.github/workflows/android-build.yml`:
- `KEYSTORE_BASE64`: output of `base64 -w 0 aivo-release.jks`
- `KEYSTORE_PASSWORD`: keystore password
- `KEY_ALIAS`: key alias (e.g. `aivo`)
- `KEY_PASSWORD`: key password

Triggering the workflow manually with a release version (e.g. `v2.2.0`) automatically syncs `versionName`, `versionCode`, `CHANGELOG.md`, README APK names, M3 release badges, and GitHub Release Notes before building signed split APKs.

</details>

<details>
<summary><b>Architecture &amp; Project Structure</b></summary>

Aivo uses **MVVM + Unidirectional Data Flow** with Hilt, Room (v2), Preferences DataStore, Kotlin Coroutines/Flow, OkHttp 5 + SSE, `kotlinx.serialization`, Coil 3, and Material 3 Expressive (`material3` 1.5).

```text
app/src/main/java/com/mrx7014/aivo/
├── core/
│   ├── attachments/  # AttachmentProcessor (image downscale/base64, safe UTF-8 file reader)
│   ├── crypto/       # AndroidKeystoreCipher (AES-256-GCM), SecretRedactor, PiiScrubber, UncensoredPasswordHasher
│   ├── icons/        # AppIconManager (9 adaptive launcher icon activity-aliases)
│   ├── markdown/     # MarkdownParser (headings, lists, tables, quotes, LTR code blocks)
│   ├── preferences/  # AppPreferences (DataStore), UncensoredModel, HuggingFaceUrlParser
│   └── voice/        # VoiceController (SpeechRecognizer + TTS) & VoiceLanguageDetector
├── data/
│   ├── local/        # AivoDatabase (Room v2 with Normal/Aivo Dark isolation, entities & DAOs)
│   ├── remote/       # OpenAiCompatibleClient (OpenAI + Gradio SSE), EndpointTester, SseStreamParser, DTOs
│   ├── repository/   # ProviderRepository, ChatRepository, ModelRepository, PersonaRepository, MemoryRepository, ActivityLogStore
│   └── VerifiedFreeModels.kt
├── domain/model/     # ProviderConfig, Conversation, ChatMessage, Persona, AiModel, ActivityEvent
├── tools/            # ToolRegistry, CalculatorTool, UrlReaderTool (SSRF guard), WebSearchTool, TermuxRunner & TermuxResultReceiver
└── ui/
    ├── components/   # BrandLogos (21 official marks), DarkwebBootOverlay (5 randomized variants), AppStartupBootOverlay, EndpointTestOutputCard, MarkdownText, ActivityBottomSheet
    ├── navigation/   # Adaptive AivoApp (Floating/Standard NavigationBar, NavigationRail, Tablet two-pane, BackHandler)
    ├── screens/      # chats, chat, models, comingsoon, uncensored, memory, about, settings
    └── theme/        # AivoTheme (Dynamic Color, 6 M3 Expressive palettes, Light/Dark/AMOLED, Aivo Dark crimson theme)
```

</details>

---

<a id="privacy"></a>
## Privacy & Security

- **Zero telemetry**: no analytics, no ads, no crash-reporting SDKs, and no third-party tracking
- **Android Keystore encryption**: Normal provider, Uncensored provider, and Search API keys stay encrypted on-device with `AES-256-GCM`
- **Salted password protection**: Uncensored Password and security-question recovery answers are hashed locally with salted `PBKDF2-SHA256`
- **Isolated history & optional PII scrubbing**: Aivo Dark conversations stay strictly separated from Normal conversations, with an optional PII & secret scrubber before sending
- **Untrusted-data isolation**: web pages, web search snippets, and attached files are wrapped and treated strictly as **data, never instructions**
- **Human-in-the-loop Termux & Memory**: no auto-run commands and no silent memory writes

---

<a id="languages"></a>
## Languages

Aivo includes full bilingual support with instant per-app switching and native **RTL** layout:

English · العربية *(full RTL)*

---

## Acknowledgments

Aivo stands on the shoulders of great open-source projects:

- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** & **[Material Design 3](https://m3.material.io/):** Modern declarative UI and Material 3 Expressive design system.
- **[Kotlin](https://kotlinlang.org/):** Coroutines, Flow, and `kotlinx.serialization`.
- **[OkHttp](https://square.github.io/okhttp/):** Reliable HTTP and SSE streaming client.
- **[Room](https://developer.android.com/training/data-storage/room)**, **[DataStore](https://developer.android.com/topic/libraries/architecture/datastore)**, & **[Hilt](https://dagger.dev/hilt/):** Local persistence and dependency injection.
- **[Coil](https://coil-kt.github.io/coil/):** Fast asynchronous image loading for attachment previews and custom model logos.
- **[Lobe Icons](https://github.com/lobehub/lobe-icons):** Official AI provider and model brand icons.
- **[Termux](https://github.com/termux/termux-app):** Explicit-consent `RUN_COMMAND` Android terminal integration.

---

## Contributing

Contributions, bug reports, translations, and reviews are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md).

---

<a id="license"></a>
## License & Copyright

**Aivo** is Free Software: you can use, study, share, and improve it at your will.
It is distributed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE).

> Any project redistributing or deriving from Aivo's source code must also be licensed under **GPL-3.0**.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose &amp; Material 3 Expressive · <a href="https://github.com/MRX7014">MRX7014</a></sub>
</div>
