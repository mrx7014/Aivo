# Changelog

All notable changes to **Aivo** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/).

## [Unreleased]

- **Uncensored Darkweb Mode & Isolated History**: Reversible toggle in Settings routing chat to `darkc0de-chat.hf.space/v1/chat/completions`, crimson Darkweb UI with Matrix rain & CRT scanlines, glowing red-eye boot animation, redesigned two-row bottom composer, and strict Room DB isolation (`MIGRATION_1_2`) separating normal and uncensored conversations.
- **Material 3 Expressive Customization**: 6 built-in Material 3 Expressive palettes (`Aivo Teal`, `Violet Pulse`, `Coral Rose`, `Solar Amber`, `Emerald`, `Ocean Cobalt`) alongside Material You Dynamic Color, optional **Floating Navigation Bar**, live **App Font Size** slider, and **Display DPI** slider with explicit `Apply` / `Reset`.
- **Material You & Custom App Icons**: Android 13+ Material You monochrome theming on the default launcher icon plus 5 alternate custom launcher icon shapes (`Neo Spark`, `Obsidian`, `Solar Coral`, `Terminal`, `Crimson Eye`) selectable in Settings.
- **Startup Animation, Home Brand Header, Navigation & About**: Material 3 Expressive startup boot animation, Aivo logo + version badge in the Home header, new **Top Models** (`Coming Soon`) and **Uncensored** (`Coming Soon`, custom crest icon) tabs, and a full **About Aivo** screen with developer & GitHub links.

## [1.0.0] - 2026-12-25

### Highlights
- **Multi-Provider & Automatic Fallback**: Connect any OpenAI-compatible endpoint (`base URL + API key + model`) with built-in presets for **NVIDIA NIM**, **OpenRouter**, **Groq**, and **Google Gemini**, live health & latency checks, priority-ordered automatic fallback shown inline in chat, and on-device **Android Keystore (`AES-256-GCM`)** encryption with `SecretRedactor`.
- **Live Model Browser & Verified Free Models**: Live `/models` fetching with search, capability filters (`Free`, `Vision`, `Tools`), favorites, provider model-page links, curated **Verified Free** recommendations across 5 use cases (`General`, `Coding`, `Reasoning`, `Vision`, `Fast`) dated `2026-12-25`, and live OpenRouter `$0` verification.
- **Chat, Personas & Local History**: Real-time SSE streaming with stop, regenerate, edit-and-resend, expandable reasoning (`reasoning_content`, `reasoning`, `<think>...</think>`), native Markdown with LTR copyable code blocks, custom **Personas** with live compiled system prompt preview, and Room history with search, pin, rename, and **Markdown / JSON** file export.
- **Attachments, Bilingual Voice & User-Approved Memory**: Image attachments (downscaled + base64 with vision warning) and safe text/code file attachments, on-device **Arabic & English** voice input (`SpeechRecognizer`) and spoken replies (`TextToSpeech`), plus explicit-approval local memory management.
- **Tools, Activity Terminal & Safe Termux Integration**: Persona-scoped **Calculator**, SSRF-protected **URL Reader**, and user-configured **Web Search** (Tavily, Brave, Serper, or custom JSON), terminal-style **Activity bottom sheet**, and explicit-tap **Termux `RUN_COMMAND`** integration with full command display and high-risk warnings.
- **Material 3 Expressive & Bilingual RTL**: Dynamic Color, Light, Dark, and **AMOLED pure black**, expressive motion and wavy progress indicators, adaptive phone/tablet layout, and full **Arabic (RTL)** & **English** support.
