# Changelog

All notable changes to **Aivo** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/).

## [Unreleased]

- _No unreleased changes yet._

## [3.1.0] - 2026-12-31

## What's Changed

### ✨ New
- UI/UX overhaul for easier use
- Model logo in the chat list, with the model name under each chat title
- Winner animation in Arena
- Attach any file type

### 🛠 Improved & Fixed
- Better Arabic voice input
- Fixed read-aloud
- Scroll freely while a reply is streaming
- Uncensored replies keep generating after you leave the chat
- In-chat search now uses Google only

### 🗑 Removed
- Termux RUN_COMMAND setting
- Top Models Arena button

## [3.0.0] - 2026-12-27

### Highlights
- **Top Models Leaderboard & Side-by-Side Arena Mode**: Replaced the Coming Soon placeholder with a live **Top Models** leaderboard ranked across 6 categories (`All`, `Coding`, `Reasoning`, `Arabic`, `Vision`, `Fast`) with one-tap Chat launch and a parallel **Arena** split-screen comparator streaming two models side by side with latency / `tok/s` stats and **Continue with Winner**.
- **Non-Destructive Message Branching & Live Token Telemetry**: Regenerating any reply saves a new sibling branch (`< 1/N >`) instead of overwriting previous answers; every assistant message displays live generation speed (`tok/s`) and token count alongside latency.
- **Slash `/` Prompt Templates & Sandboxed Live Code Preview**: Type `/` in the composer to access built-in and custom reusable prompt templates (`/summarize`, `/translate`, `/fix`, `/explain`, `/review`, `/bullets`, plus `+ New`); HTML, SVG, and Mermaid code blocks now render live inside an offline, network-blocked sandboxed WebView preview.
- **On-Device PDF Reading, Markdown Image Viewer, Share Target & Quick Settings Tile**: Added zero-dependency on-device PDF text extraction (including `/FlateDecode` and Arabic `ToUnicode` CMaps), inline Markdown image rendering with fullscreen Save/Share viewer, Android **Share to Aivo** (text, images, PDFs) & **Ask Aivo** text-selection (`PROCESS_TEXT`), and a Quick Settings Tile.
- **Biometric Unlock, Auto-Lock on Background, Ghost Chat & Quick Wipe**: Added fingerprint/face unlock (`BiometricPrompt`) and automatic re-lock on app backgrounding for **Aivo Dark**, a RAM-only **Ghost (Incognito) Chat** mode that never writes to Room, and one-tap **Quick Wipe** for all Aivo Dark conversations.
- **Chat Folders, Encrypted `.aivo-backup` & Local LAN Auto-Discovery**: Upgraded Room to v3 (`MIGRATION_2_3`) with custom colored **Chat Folders**; added passphrase-encrypted (`PBKDF2-SHA256` + `AES-256-GCM`) `.aivo-backup` export/restore (strictly excluding API keys & password hashes) and automatic **LAN Auto-Discovery** (mDNS + parallel subnet probes) for local **Ollama**, **LM Studio**, **llama.cpp**, and **vLLM** servers.
- **Aivo Dark Rebrand & Cleaner Uncensored UX**: Renamed the active Uncensored mode identity across top bars, activation boot overlays, settings lock banners, and New Chat headers to **Aivo Dark** (`Uncensored Mode On`), displayed the active model's actual name in the New Chat hero banner, removed the New Chat warning box and `Remote web search` toggle, removed hardcoded `.space` URLs from warnings, and moved the **Delete** button onto each custom model card's outer action row.
- **Full Hugging Face Support & Built-in Provider Preset**: Added **Hugging Face** as a first-class provider preset in both Normal Settings and Uncensored Add Model, supporting all Hugging Face link formats — **Spaces** (`huggingface.co/spaces/...` with live Gradio `/gradio_api/info` & streaming), **Blogs** (`huggingface.co/blog/...` with live embedded OpenAI API/model discovery), direct `.hf.space` hosts, model repos (`router.huggingface.co/v1`), and any OpenAI-compatible API.
- **Multi-Provider Uncensored Models & Live Endpoint Tester**: Unlocked all providers (NVIDIA NIM, OpenRouter, Groq, Google Gemini, Hugging Face, Custom OpenAI) inside Uncensored **Add/Edit Model** with Keystore-encrypted API keys, realistic example placeholders in every field, and a live **Test** button with detailed copyable diagnostic output before saving.
- **Chat Search & Thinking Toggles (Normal & Aivo Dark)**: Added icon-labeled **Search** and **Thinking** toggle chips directly in both Normal and Uncensored chat composers with automatic graceful fallback (live search fallback + HTTP 400/422 retry without `reasoning_effort`/tools) so unsupported models keep replying smoothly without errors.
- **Randomized Aivo Dark Boot Animations**: Added 5 distinct randomized crimson boot sequences (`Radar Lock`, `Neural Lattice`, `Cipher Oscilloscope`, `Hex Matrix Breach`, `Abyss Eye`) that cycle without repeating each time Aivo Dark is activated.
- **Real Official Brand Logos & Full UI Audit**: Replaced all hand-drawn provider and model badges with official brand logos (dynamically theme-tinted in Light/Dark mode), added provider logos to the Chat switcher dropdown, unified Aivo Dark headers across About/Memory/Settings/Chats, and fixed Floating Navigation Bar bottom padding across Models, Chats, and Settings.

## [2.1.0] - 2026-12-26

### Highlights
- **Xortron & Custom Hugging Face Models in Uncensored Tab**: Moved Uncensored Darkweb Mode out of Settings into the dedicated **Uncensored** tab under **Xortron**, added a **+ Add Model** Hugging Face importer that auto-detects model names and Space endpoints, and gave every model its own bar featuring a custom or fixed crimson logo, Activate/Deactivate button, pencil **Edit** button (name, link, logo), and `!` **Info** dialog with clickable/copyable source & endpoint links.
- **Uncensored Password Lock with Random Security Question Recovery**: Added a standout **Uncensored Password** control in Settings supporting alphanumeric passwords (salted PBKDF2-SHA256) paired with a randomly selected security question (with shuffle option) for self-service password reset on the Uncensored lock gate.
- **Models & Providers Brand Logos (Live Browser Removed)**: Removed the Live Browser tab from Models, added crisp vector brand logos for every model family in **Models**, and replaced `+` prefixes with provider logos beside each provider in **Settings**.
- **Uncensored Chat Polish**: Rendered message action icons (Copy, Edit, Bookmark, Speak, Regenerate) in crisp white in Uncensored mode and updated the terminal prompt prefix from `root@you` to `root@aivo`.
- **Native In-App Back & Edge Swipe-Back Navigation**: Added Compose `BackHandler` with tab history and Android 13+ `enableOnBackInvokedCallback` so swiping back from the screen edge or pressing Back returns cleanly across chats, Settings subpages (`About`, `Memory`), overlays, and tabs instead of exiting the app.
- **Expanded Custom App Icons (Terminal Removed)**: Removed the `Terminal` launcher icon and added 4 new adaptive icon styles (`Emerald Pulse`, `Arctic Prism`, `Golden Aura`, and `Xortron`), bringing the picker to 9 total icons including the Material You default.

## [2.0.0] - 2026-12-26

### Highlights
- **Startup Boot Animation & Home Brand Header**: Material 3 Expressive animated boot splash on app launch, plus the Aivo brand logo, app name, and live version badge in the Home top bar.
- **Isolated Uncensored History & Redesigned Darkweb Composer**: Room v2 migration (`MIGRATION_1_2`) isolating normal and Uncensored conversations so neither mode leaks into the other's history, redesigned two-row Darkweb bottom composer with full gesture-bar clearance, and removed `[web]` / `[scrub]` top bar buttons.
- **Material 3 Expressive Color Palettes**: 6 built-in Material 3 Expressive palettes (`Aivo Teal`, `Violet Pulse`, `Coral Rose`, `Solar Amber`, `Emerald`, `Ocean Cobalt`) selectable alongside Material You Dynamic Color.
- **Material You Monochrome & 5 Custom App Icons**: Adaptive Material You monochrome theming on the default launcher icon (Android 13+) plus 5 selectable custom icon shapes (`Neo Spark`, `Obsidian`, `Solar Coral`, `Terminal`, `Crimson Eye`) in Settings.
- **Display Scaling, Typography & Floating Nav Bar**: Live **App Font Size** slider, **Display DPI** slider with explicit `Apply` / `Reset`, and an optional **Floating Navigation Bar** toggle in Settings.
- **Updated Navigation & About Screen**: Replaced Personas with **Top Models** (`Coming Soon`) and **Uncensored** (`Coming Soon`, custom crest icon) tabs, and added a dedicated **About Aivo** page in Settings with developer info, version/build details, and GitHub links.
- **Automated Release Versioning & Changelog CI**: Choosing a release version in GitHub Actions automatically syncs `versionName`, `versionCode`, `BuildConfig`, `README` APK links, `CHANGELOG.md`, M3 release badges, and GitHub Release Notes before building.

## [1.1.0] - 2026-12-25

### Highlights
- **Uncensored Darkweb Mode**: Reversible toggle in Settings routing chat directly to `darkc0de-chat.hf.space/v1/chat/completions` with live SSE streaming & queue status, crimson Darkweb UI with Matrix rain & CRT scanlines, glowing red-eye boot animation, and locked routing that prevents switching to external providers, models, or themes while active.

## [1.0.0] - 2026-12-25

### Highlights
- **Multi-Provider & Automatic Fallback**: Connect any OpenAI-compatible endpoint (`base URL + API key + model`) with built-in presets for **NVIDIA NIM**, **OpenRouter**, **Groq**, and **Google Gemini**, live health & latency checks, priority-ordered automatic fallback shown inline in chat, and on-device **Android Keystore (`AES-256-GCM`)** encryption with `SecretRedactor`.
- **Live Model Browser & Verified Free Models**: Live `/models` fetching with search, capability filters (`Free`, `Vision`, `Tools`), favorites, provider model-page links, curated **Verified Free** recommendations across 5 use cases (`General`, `Coding`, `Reasoning`, `Vision`, `Fast`) dated `2026-12-25`, and live OpenRouter `$0` verification.
- **Chat, Personas & Local History**: Real-time SSE streaming with stop, regenerate, edit-and-resend, expandable reasoning (`reasoning_content`, `reasoning`, `<think>...</think>`), native Markdown with LTR copyable code blocks, custom **Personas** with live compiled system prompt preview, and Room history with search, pin, rename, and **Markdown / JSON** file export.
- **Attachments, Bilingual Voice & User-Approved Memory**: Image attachments (downscaled + base64 with vision warning) and safe text/code file attachments, on-device **Arabic & English** voice input (`SpeechRecognizer`) and spoken replies (`TextToSpeech`), plus explicit-approval local memory management.
- **Tools, Activity Terminal & Safe Termux Integration**: Persona-scoped **Calculator**, SSRF-protected **URL Reader**, and user-configured **Web Search** (Tavily, Brave, Serper, or custom JSON), terminal-style **Activity bottom sheet**, and explicit-tap **Termux `RUN_COMMAND`** integration with full command display and high-risk warnings.
- **Material 3 Expressive & Bilingual RTL**: Dynamic Color, Light, Dark, and **AMOLED pure black**, expressive motion and wavy progress indicators, adaptive phone/tablet layout, and full **Arabic (RTL)** & **English** support.
