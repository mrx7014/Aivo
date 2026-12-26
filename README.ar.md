<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/banner-ar-dark.svg">
    <img alt="Aivo — تطبيق محادثة ذكاء اصطناعي هادئ ومفتوح المصدر لأندرويد" src="docs/banner-ar-light.svg" width="100%">
  </picture>

  <h3>تطبيق محادثة ذكاء اصطناعي هادئ وأصلي يحترم الخصوصية لأندرويد — بالعربية (RTL) والإنجليزية.</h3>

  <p>
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-get-github-dark.svg"><img alt="احصل عليه من GitHub" src="docs/badges/pill/ar-get-github-light.svg" height="56"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/actions/workflows/android-build.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-get-actions-dark.svg"><img alt="أحدث بناءات Actions APKs" src="docs/badges/pill/ar-get-actions-light.svg" height="56"></picture></a>
  <a href="#features"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-features-dark.svg"><img alt="استكشف المزايا" src="docs/badges/pill/ar-features-light.svg" height="56"></picture></a>
  <a href="#building-from-source"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-docs-dark.svg"><img alt="اقرأ التوثيق" src="docs/badges/pill/ar-docs-light.svg" height="56"></picture></a>
  </p>
  <p>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/android-dark.svg"><img alt="أندرويد 8.0+" src="docs/badges/split/android-light.svg" height="32"></picture>
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/release-dark.svg"><img alt="أحدث إصدار" src="docs/badges/split/release-light.svg" height="32"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/downloads-dark.svg"><img alt="التحميلات" src="docs/badges/split/downloads-light.svg" height="32"></picture></a>
  <a href="LICENSE"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/license-dark.svg"><img alt="رخصة GPL-3.0" src="docs/badges/split/license-light.svg" height="32"></picture></a>
  </p>

  <p dir="rtl">
    يجمع <b>Aivo</b> أي مزوّد ذكاء اصطناعي متوافق مع OpenAI داخل تطبيق Jetpack Compose وMaterial 3 Expressive أصلي وهادئ.<br>
    كل شيء يبقى على جهازك — تشفير Android Keystore، بدون حسابات، بدون إعلانات، بدون تتبع.
  </p>

  <p>
    <a href="#download"><b>تحميل APK</b></a> ·
    <a href="#features"><b>المزايا</b></a> ·
    <a href="#providers"><b>المزوّدون</b></a> ·
    <a href="#building-from-source"><b>البناء</b></a> ·
    <a href="#languages"><b>اللغات</b></a> ·
    <a href="#license"><b>الرخصة</b></a> ·
    <a href="README.md"><b>English</b></a>
  </p>
</div>

---

<div dir="rtl">

## لماذا Aivo؟

معظم تطبيقات الذكاء الاصطناعي على الهاتف إما تقيّدك بمزوّد واحد مع التتبع، أو تعتمد على صفحات ويب بطيئة بدعم ضعيف للعربية (RTL)، أو تحفظ ذكريات وتنفّذ أدوات دون علمك.

يعيد **Aivo** التحكم الكامل إلى جهازك — اربط NVIDIA NIM أو OpenRouter أو Groq أو Google Gemini أو أي خادم متوافق مع OpenAI، مع تشفير كل مفتاح داخل **Android Keystore (`AES-256-GCM`)**، ومراقبة كل طلب وأداة عبر نافذة النشاط الطرفية، والموافقة الصريحة على كل ذاكرة أو أمر Termux.

---

<a id="features"></a>
## المزايا

### المزوّدون، الفحص الحي، والتحويل التلقائي
- ربط أي نقطة نهاية متوافقة مع OpenAI (`الرابط الأساسي + مفتاح API + النموذج`) مع إعدادات جاهزة لـ **NVIDIA NIM** و**OpenRouter** و**Groq** و**Google Gemini**
- فحص حي للحالة مع عرض كود HTTP وزمن الاستجابة بالملي ثانية
- **تحويل تلقائي (Fallback)** مرتّب حسب الحالة الصحية والأولوية مع إشعار واضح داخل المحادثة عند حدوثه
- تشفير جميع مفاتيح API محلياً عبر **Android Keystore (`AES-256-GCM`)**، واستبعادها من النسخ السحابي (`allowBackup="false"`)، وتنقيحها تلقائياً عبر `SecretRedactor`

### متصفح النماذج والنماذج المجانية الموثّقة
- جلب قائمة `/models` مباشرة من كل مزوّد مع البحث والتصفية (`مجاني`، `رؤية`، `أدوات`) والمفضلة وروابط صفحات النماذج الرسمية
- توصيات **النماذج المجانية الموثّقة** مصنّفة حسب الاستخدام (`عام`، `برمجة`، `استدلال`، `رؤية`، `سريع`) مع تاريخ التحقق (`2026-12-25`) وروابط المصادر
- زر **تحقّق من OpenRouter الآن** لفحص التسعير الصفري مباشرة — لا يصنّف Aivo أي نموذج كمجاني دون تأكيد

### الدردشة، الشخصيات، والسجل المحلي
- بث فوري عبر SSE مع الإيقاف، إعادة التوليد، تعديل الرسائل وإعادة الإرسال، وعرض خطوات التفكير (`reasoning_content`، `reasoning`، `<think>...</think>`)
- عرض Markdown أصلي يشمل العناوين والقوائم والاقتباسات والجداول والروابط وكتل الكود القابلة للنسخ باتجاه **LTR**
- **شخصيات مخصصة** (الاسم، الرمز، الهوية، معلومات المستخدم، القدرات، الأدوات المسموح بها، درجة الإبداع) مع معاينة فورية لموجّه النظام الكامل
- سجل Room محلي يدعم البحث الشامل، التثبيت، إعادة التسمية، وتصدير المحادثات بصيغة **Markdown** و**JSON**

### المرفقات، الصوت بالعربية والإنجليزية، والذاكرة بالموافقة
- إرفاق الصور (تصغير + Base64 مع تحذير دعم الرؤية) والملفات النصية والبرمجية (رفض الملفات الثنائية وتغليف النص كبيانات غير موثوقة)
- إدخال صوتي (`SpeechRecognizer`) وقراءة الردود (`TextToSpeech`) بالعربية والإنجليزية مع كشف تلقائي للغة وخيار القراءة التلقائية
- **ذاكرة بموافقة صريحة فقط**: تظهر المقترحات في بطاقة قابلة للتعديل ولا يُحفظ شيء خفية؛ مع شاشة إدارة كاملة للعرض والتعديل والتعطيل والحذف

### الأدوات، نافذة النشاط الطرفية، وتكامل Termux الآمن
- استدعاء أدوات وفق صلاحيات الشخصية: **آلة حاسبة** آمنة، **قارئ روابط** محمي من SSRF (يحظر العناوين المحلية والخاصة وmetadata وإعادة التوجيه غير الآمنة)، و**بحث ويب** بمفتاحك الخاص (Tavily، Brave، Serper، أو نقطة JSON مخصصة)
- **نافذة النشاط الطرفية** لعرض الطلبات وكود الحالة والأزمنة والتحويل التلقائي واستدعاءات الأدوات والتفكير وأحداث Termux والأخطاء مع التصفية ونسخ سجل منقّح
- **تكامل Termux عبر `RUN_COMMAND`**: النموذج **يقترح فقط**؛ يعرض Aivo الأمر كاملاً ومجلد العمل والسبب وتحذير الأوامر الخطيرة (`rm -rf`، `sudo`، السكربتات عن بُعد)، ولا ينفّذ إلا **بنقرة صريحة في كل مرة**

### التصميم والتخطيط المتكيّف
- حركة Material 3 Expressive (`MotionScheme.expressive()`)، مؤشرات متموّجة، الألوان الديناميكية، الوضع الفاتح والداكن و**أسود AMOLED**
- شريط تنقل سفلي للهواتف، شريط جانبي للشاشات المتوسطة، وعرض ثنائي الأجزاء للأجهزة اللوحية

---

<a id="providers"></a>
## المزوّدون والنماذج المجانية الموثّقة

| المزوّد | الرابط الأساسي | ملاحظات الفئة المجانية *(تاريخ التحقق: 2026-12-25)* |
| :--- | :--- | :--- |
| **OpenRouter** | `https://openrouter.ai/api/v1` | نماذج مؤكّدة بسعر `$0` مباشرة عبر `/api/v1/models` (خاضعة لحدود الطلبات مع تحقق مباشر مدمج) |
| **Google Gemini** | `https://generativelanguage.googleapis.com/v1beta/openai/` | فئة مجانية مؤكّدة لنماذج محددة من Gemini وGemma ([أسعار AI Studio](https://aistudio.google.com/docs/pricing)) |
| **Groq** | `https://api.groq.com/openai/v1` | حدود الخطة المجانية مؤكّدة لنماذج محددة ([حدود Groq](https://console.groq.com/docs/rate-limits)) |
| **NVIDIA NIM** | `https://integrate.api.nvidia.com/v1` | **فئة تجريبية مجانية** (مقيّدة بحدود وبدون بطاقة ائتمان) وفق [توثيق NVIDIA NIM](https://build.nvidia.com/llms.txt) — وليست غير محدودة |
| **مزوّد مخصص** | أي رابط `/v1` متوافق مع OpenAI | يعمل مع Ollama وvLLM وLM Studio وLiteLLM وغيرها |

<details>
<summary><b>لمحة عن النماذج المجانية الموثّقة (تاريخ التحقق: 2026-12-25)</b></summary>

| الاستخدام | أمثلة للنماذج | المزوّدون |
| :--- | :--- | :--- |
| **عام** | `openrouter/free`، `particle-ai/particle-1:free`، `gemini-helium`، `openai/gpt-oss-120b` | OpenRouter، Google، Groq |
| **برمجة** | `z-ai/glm-5.3:free`، `nvidia/nemotron-3-ultra-550b-a55b:free`، `qwen/qwen3.8-27b`، `qwen/qwen4-35b-a3b` | OpenRouter، Groq، NVIDIA NIM *(تجريبي)* |
| **استدلال** | `prime-intellect/intellect-4:free`، `gemini-4-hydrogen`، `openai/gpt-oss-120b`، `nvidia/nemotron-3-ultra-550b-a55b` | OpenRouter، Google، Groq، NVIDIA NIM *(تجريبي)* |
| **رؤية** | `nvidia/nemotron-3.5-super-vl:free`، `google/gemma-4-31b-it:free`، `gemini-3.8-flash`، `nvidia/nemotron-3.5-super-vl-120b-a12b` | OpenRouter، Google، NVIDIA NIM *(تجريبي)* |
| **سريع** | `nvidia/nemotron-3.5-lightning:free`، `gemini-3.5-flash-lite`، `openai/gpt-oss-20b`، `z-ai/glm-5.3-flash` | OpenRouter، Google، Groq، NVIDIA NIM *(تجريبي)* |

</details>

---

## لقطات الشاشة

</div>

<div align="center">

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/arabic-rtl-home.png" width="230" alt="الشاشة الرئيسية"><br /><b>الشاشة الرئيسية (RTL)</b>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/arabic-rtl-chat.png" width="230" alt="المحادثة بالعربية"><br /><b>المحادثة بالعربية</b>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/models.png" width="230" alt="النماذج"><br /><b>النماذج (Models)</b>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/uncensored-hub.png" width="230" alt="Uncensored · Xortron"><br /><b>Uncensored · Xortron</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/xortron-chat.png" width="230" alt="محادثة Xortron الحمراء"><br /><b>محادثة Xortron الحمراء</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/settings-providers.png" width="230" alt="الإعدادات والمزوّدون"><br /><b>الإعدادات والمزوّدون</b>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/settings-icons.png" width="230" alt="أيقونات التطبيق"><br /><b>أيقونات التطبيق</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/settings-password.png" width="230" alt="Uncensored Password"><br /><b>Uncensored Password</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/home-light.png" width="230" alt="الوضع الفاتح"><br /><b>الوضع الفاتح</b>
    </td>
  </tr>
</table>

</div>

<div dir="rtl">

---

<a id="download"></a>
## التحميل

</div>

<div align="center">
  <a href="https://github.com/MRX7014/Aivo/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-get-github-dark.svg"><img alt="احصل عليه من GitHub" src="docs/badges/pill/ar-get-github-light.svg" height="56"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/actions/workflows/android-build.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-get-actions-dark.svg"><img alt="أحدث بناءات Actions APKs" src="docs/badges/pill/ar-get-actions-light.svg" height="56"></picture></a>
</div>

<div dir="rtl">

#### أي نسخة APK أختار؟

يوفّر Aivo أربع نسخ APK قابلة للتثبيت عند كل وسم `v*` أو تشغيل إصدار يدوي:

| جهازك | ملف APK |
| :--- | :--- |
| معظم الهواتف والأجهزة اللوحية الحديثة (64-bit, `arm64-v8a`) | `Aivo-v2.1.0-arm64-v8a.apk` |
| هواتف أندرويد الأقدم بمعمارية 32-bit ARM (`armeabi-v7a`) | `Aivo-v2.1.0-armeabi-v7a.apk` |
| أجهزة Chromebook ومحاكيات x86_64 (`x86_64`) | `Aivo-v2.1.0-x86_64.apk` |
| جميع الأجهزة (نسخة شاملة بحجم أكبر) | `Aivo-v2.1.0-universal.apk` |

- **غير متأكد؟** اختر `arm64-v8a` لمعظم الهواتف الحديثة، أو `universal` إن لم تكن متأكداً.
- يرفق كل إصدار ملف `checksums.txt` (بصمات SHA-256) وسجل التغييرات الكامل في [CHANGELOG.md](CHANGELOG.md).

### المتطلبات
**الحد الأدنى:** أندرويد 8.0+ (API 26) · **Target SDK:** 36 *(اختياري: [Termux](https://github.com/termux/termux-app) مع `allow-external-apps=true` داخل `~/.termux/termux.properties`)*

---

<a id="building-from-source"></a>
## البناء من المصدر

يتطلب **JDK 21** وحزمتَي Android SDK **`platforms;android-37.1`** و**`build-tools;36.0.0`**.

</div>

```bash
git clone https://github.com/MRX7014/Aivo.git
cd Aivo

./gradlew testDebugUnitTest   # Run unit tests (45 tests)
./gradlew assembleDebug       # Build Debug APK
./gradlew -Paivo.enableAbiSplits=true assembleRelease  # Build R8-minified Release APKs
```

<div dir="rtl">

<details>
<summary><b>إعداد الإصدارات الموقّعة (GitHub Secrets)</b></summary>

أنشئ مفتاح توقيع محلياً (**لا تضفه أبداً إلى Git**):

```bash
keytool -genkey -v -keystore aivo-release.jks -alias aivo \
  -keyalg RSA -keysize 4096 -validity 10000
```

أضف الأسرار التالية في **Settings → Secrets and variables → Actions** لمسار `.github/workflows/android-build.yml`:
- `KEYSTORE_BASE64`: ناتج `base64 -w 0 aivo-release.jks`
- `KEYSTORE_PASSWORD`: كلمة مرور ملف keystore
- `KEY_ALIAS`: الاسم المستعار للمفتاح (مثل `aivo`)
- `KEY_PASSWORD`: كلمة مرور المفتاح

</details>

<details>
<summary><b>المعمارية وهيكل المشروع</b></summary>

يعتمد Aivo على **MVVM + تدفّق بيانات أحادي الاتجاه** مع Hilt وRoom وDataStore وKotlin Coroutines/Flow وOkHttp 5 مع SSE و`kotlinx.serialization` وCoil 3 وMaterial 3 Expressive (`material3` 1.5).

```text
app/src/main/java/com/mrx7014/aivo/
├── core/
│   ├── attachments/  # AttachmentProcessor (image downscale/base64, safe UTF-8 file reader)
│   ├── crypto/       # AndroidKeystoreCipher (AES-256-GCM) & SecretRedactor
│   ├── markdown/     # MarkdownParser (headings, lists, tables, quotes, code blocks)
│   ├── preferences/  # AppPreferences (DataStore: themes, language, voice, encrypted search API)
│   └── voice/        # VoiceController (SpeechRecognizer + TTS) & VoiceLanguageDetector
├── data/
│   ├── local/        # AivoDatabase (Room entities & DAOs)
│   ├── remote/       # OpenAiCompatibleClient (OkHttp + SSE), SseStreamParser, DTOs
│   ├── repository/   # ProviderRepository, ChatRepository, ModelRepository, PersonaRepository, MemoryRepository, ActivityLogStore
│   └── VerifiedFreeModels.kt
├── domain/model/     # ProviderConfig, Conversation, ChatMessage, Persona, AiModel, ActivityEvent
├── tools/            # ToolRegistry, CalculatorTool, UrlReaderTool (SSRF guard), WebSearchTool, TermuxRunner & TermuxResultReceiver
└── ui/
    ├── components/   # MarkdownText, ActivityBottomSheet (terminal view)
    ├── navigation/   # Adaptive AivoApp (NavigationBar / NavigationRail / Tablet two-pane)
    ├── screens/      # chats, chat, models, personas, memory, settings
    └── theme/        # AivoTheme (Dynamic Color, Light, Dark, AMOLED, MotionScheme.expressive)
```

</details>

---

<a id="privacy"></a>
## الخصوصية والأمان

- **صفر تتبع**: لا تحليلات، لا إعلانات، لا حزم تقارير أعطال أو تتبع خارجي
- **تشفير Android Keystore**: مفاتيح المزوّدين والبحث تبقى مشفّرة محلياً بخوارزمية `AES-256-GCM`
- **عزل البيانات غير الموثوقة**: صفحات الويب ونتائج البحث والملفات المرفقة تُعامل كـ **بيانات وليست تعليمات**
- **موافقة صريحة للذاكرة وTermux**: لا تنفيذ تلقائي ولا حفظ صامت

---

<a id="languages"></a>
## اللغات

يدعم Aivo لغتين بالكامل مع التبديل الفوري داخل التطبيق وتخطيط **RTL** أصلي:

English · العربية *(RTL كامل)*

---

## الشكر والتقدير

يعتمد Aivo على مشاريع مفتوحة المصدر رائعة:

- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** و**[Material Design 3](https://m3.material.io/):** واجهة تصريحية حديثة ونظام تصميم Material 3 Expressive.
- **[Kotlin](https://kotlinlang.org/):** Coroutines وFlow و`kotlinx.serialization`.
- **[OkHttp](https://square.github.io/okhttp/):** عميل HTTP وبث SSE موثوق.
- **[Room](https://developer.android.com/training/data-storage/room)** و**[DataStore](https://developer.android.com/topic/libraries/architecture/datastore)** و**[Hilt](https://dagger.dev/hilt/):** التخزين المحلي وحقن الاعتماديات.
- **[Coil](https://coil-kt.github.io/coil/):** تحميل الصور ومعاينة المرفقات بسرعة.
- **[Termux](https://github.com/termux/termux-app):** تكامل `RUN_COMMAND` بموافقة يدوية صريحة.

---

## المساهمة

نرحب بالمساهمات وتقارير الأخطاء والترجمات ومراجعات الكود — راجع [CONTRIBUTING.md](CONTRIBUTING.md).

---

<a id="license"></a>
## الرخصة وحقوق النشر

تطبيق **Aivo** برنامج حر ومفتوح المصدر يمكنك استخدامه ودراسته ومشاركته وتحسينه بحرية بموجب **رخصة جنو العمومية الإصدار 3.0 (GPL-3.0)** — راجع [LICENSE](LICENSE).

> أي مشروع يعيد توزيع أو يشتق من الشيفرة المصدرية لـ Aivo يجب أن يكون مرخّصاً أيضاً بموجب **GPL-3.0**.

</div>

---

<div align="center">
  <sub>مبني باستخدام Kotlin وJetpack Compose وMaterial 3 Expressive · <a href="https://github.com/MRX7014">MRX7014</a></sub>
</div>
