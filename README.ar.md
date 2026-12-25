<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/banner-ar-dark.svg">
    <img alt="Aivo — تطبيق محادثة ذكاء اصطناعي هادئ ومفتوح المصدر لأندرويد" src="docs/banner-ar-light.svg" width="100%">
  </picture>

  <h3>تطبيق محادثة ذكاء اصطناعي هادئ وأصلي يحترم الخصوصية لأندرويد — بالعربية (RTL كامل) والإنجليزية.</h3>

  <p>
    <a href="https://github.com/MRX7014/Aivo/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-get-github-dark.svg"><img alt="إصدارات GitHub" src="docs/badges/pill/ar-get-github-light.svg" height="56"></picture></a>
    <a href="#build-from-source"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-build-source-dark.svg"><img alt="البناء من المصدر" src="docs/badges/pill/ar-build-source-light.svg" height="56"></picture></a>
    <a href="https://github.com/MRX7014/Aivo/actions/workflows/ci.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-ci-builds-dark.svg"><img alt="تقارير وملفات CI" src="docs/badges/pill/ar-ci-builds-light.svg" height="56"></picture></a>
    <a href="README.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/lang-en-dark.svg"><img alt="English README" src="docs/badges/pill/lang-en-light.svg" height="56"></picture></a>
  </p>

  <p>
    <picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/android-dark.svg"><img alt="أندرويد 8.0+" src="docs/badges/split/android-light.svg" height="32"></picture>
    <picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/m3-dark.svg"><img alt="Material 3 Expressive" src="docs/badges/split/m3-light.svg" height="32"></picture>
    <a href="LICENSE"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/license-dark.svg"><img alt="رخصة GPL-3.0" src="docs/badges/split/license-light.svg" height="32"></picture></a>
    <a href="#privacy"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/privacy-dark.svg"><img alt="بدون أي تتبع" src="docs/badges/split/privacy-light.svg" height="32"></picture></a>
    <a href="#privacy"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/keystore-dark.svg"><img alt="تشفير Keystore AES-256" src="docs/badges/split/keystore-light.svg" height="32"></picture></a>
    <a href="README.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/split/rtl-dark.svg"><img alt="العربية RTL والإنجليزية" src="docs/badges/split/rtl-light.svg" height="32"></picture></a>
  </p>

  <p>
    <a href="https://github.com/MRX7014/Aivo/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/MRX7014/Aivo/ci.yml?branch=main&style=flat-square&label=CI&color=006A64&labelColor=1B2827" alt="حالة CI"></a>
    <a href="https://github.com/MRX7014/Aivo/releases"><img src="https://img.shields.io/github/v/release/MRX7014/Aivo?style=flat-square&label=Release&color=006A64&labelColor=1B2827" alt="أحدث إصدار"></a>
    <a href="https://github.com/MRX7014/Aivo/releases"><img src="https://img.shields.io/github/downloads/MRX7014/Aivo/total?style=flat-square&label=Downloads&color=47607A&labelColor=1B2827" alt="التحميلات"></a>
    <a href="https://github.com/MRX7014/Aivo/stargazers"><img src="https://img.shields.io/github/stars/MRX7014/Aivo?style=flat-square&label=Stars&color=4A6360&labelColor=1B2827" alt="نجوم GitHub"></a>
  </p>

  <p dir="rtl">
    تطبيق <b>Aivo</b> مبني أصلياً بلغة Kotlin وJetpack Compose وتصميم Material 3 Expressive.<br>
    اربط أي مزوّد متوافق مع OpenAI مع تشفير المفاتيح محلياً عبر Keystore، تحويل تلقائي عند الفشل، متصفح <code>/models</code> مباشر، أدوات، وتكامل Termux بموافقة يدوية صريحة — بدون أي تتبع.
  </p>

  <p>
    <a href="#download"><b>التحميل</b></a> ·
    <a href="#features"><b>المزايا</b></a> ·
    <a href="#providers"><b>المزوّدون</b></a> ·
    <a href="#privacy"><b>الخصوصية</b></a> ·
    <a href="#build-from-source"><b>البناء من المصدر</b></a> ·
    <a href="#contributing"><b>المساهمة</b></a> ·
    <a href="README.md"><b>English</b></a>
  </p>
</div>

---

<div dir="rtl">

## لماذا Aivo؟

معظم تطبيقات المحادثة بالذكاء الاصطناعي إما تقيّدك بسحابة مزوّد واحد مع التتبع، أو تعتمد على صفحات ويب بطيئة بدعم ضعيف للغة العربية (RTL)، أو تحفظ الذاكرة وتنفّذ الأدوات دون شفافية.

جاء **Aivo** ليكون هادئاً وشفافاً وأصلياً بالكامل: استخدم مفاتيحك الخاصة (أو ابدأ بالفئات المجانية الموثّقة)، واحتفظ بجميع المفاتيح مشفّرة داخل Android Keystore، وراقب كل طلب وأداة عبر نافذة النشاط الطرفية، واحتفظ دائماً بالتحكم الكامل في الذاكرة وأوامر Termux.

---

<a id="features"></a>
## المزايا

### مزوّدون متعددون وتحويل تلقائي عند الفشل
- دعم أي نقطة نهاية متوافقة مع OpenAI (`الرابط الأساسي + مفتاح API + معرّف النموذج`).
- إعدادات جاهزة لكل من **NVIDIA NIM** و**OpenRouter** و**Groq** و**Google Gemini** (نقطة النهاية المتوافقة مع OpenAI).
- فحص حي لحالة المزوّدين مع عرض كود HTTP وزمن الاستجابة بالملي ثانية.
- تحويل تلقائي مرتّب حسب الحالة الصحية والأولوية مع إشعار واضح داخل المحادثة عند حدوث التحويل.

### متصفح النماذج والنماذج المجانية الموثّقة
- جلب قائمة `/models` مباشرة من كل مزوّد مع البحث والتصفية (مجاني، رؤية، أدوات) والمفضلة وروابط صفحات النماذج الرسمية.
- توصيات **النماذج المجانية الموثّقة** مصنّفة حسب الاستخدام (`عام`، `برمجة`، `استدلال`، `رؤية`، `سريع`) مع إظهار تاريخ التحقق (`2026-12-25`) ورابط المصدر الرسمي.
- زر **تحقّق من OpenRouter الآن** لفحص التسعير الصفري مباشرة من `/api/v1/models` — لا يصنّف Aivo أي نموذج كمجاني دون تأكيد.

### الشخصيات وموجّهات النظام
- إنشاء شخصيات مخصصة تشمل الاسم، الرمز، الهوية، معلومات المستخدم، القدرات، الأدوات المسموح بها، ودرجة الإبداع (Temperature).
- معاينة فورية لموجّه النظام الكامل (متضمّناً قاعدة أمان البيانات غير الموثوقة) وتبديل الشخصية مباشرة من شاشة الدردشة.

### الدردشة والبث الفوري والسجل المحلي
- بث فوري للردود عبر SSE مع الإيقاف، إعادة التوليد، وتعديل الرسائل وإعادة الإرسال.
- أقسام قابلة للطي لخطوات التفكير (يدعم `reasoning_content` و`reasoning` ووسوم `<think>...</think>`).
- عرض Markdown أصلي (عناوين، قوائم، اقتباسات، جداول، روابط) وكتل كود قابلة للنسخ باتجاه **LTR** حتى مع واجهة RTL العربية.
- سجل Room محلي يدعم البحث الشامل في العناوين والرسائل، التثبيت، إعادة التسمية، وتصدير المحادثات كملفات **Markdown** و**JSON**.

### المرفقات، الصوت بالعربية والإنجليزية، والذاكرة بالموافقة
- إرفاق الصور (تُصغَّر وتُشفَّر بـ Base64 مع تحذير عند استخدام نموذج قد لا يدعم الرؤية) والملفات النصية والبرمجية (مع رفض الملفات الثنائية وتغليف المحتوى كبيانات غير موثوقة).
- إدخال صوتي (`SpeechRecognizer`) وقراءة الردود (`TextToSpeech`) بالعربية والإنجليزية مع كشف تلقائي للغة كل رسالة وخيار القراءة التلقائية.
- **ذاكرة بموافقة صريحة فقط**: لا يُحفظ أي شيء خفية؛ تظهر المقترحات في بطاقة قابلة للتعديل للموافقة أو التجاهل مع شاشة إدارة كاملة للعرض والتعديل والتعطيل والحذف.

### الأدوات، نافذة النشاط الطرفية، وتكامل Termux الآمن
- استدعاء أدوات مقيّد بصلاحيات الشخصية النشطة:
  - **الآلة الحاسبة**: محلّل رياضي آمن (بدون `eval`).
  - **قارئ الروابط**: يجلب صفحات HTTP(S) العامة مع حماية صارمة من SSRF (حظر العناوين المحلية والخاصة وmetadata وإعادة التوجيه غير الآمنة) وتغليف النص كبيانات غير موثوقة.
  - **بحث الويب**: يعمل مع مفتاحك الخاص لـ **Tavily** أو **Brave Search** أو **Serper.dev** أو نقطة JSON مخصصة (مشفّر عبر Keystore).
- **نافذة النشاط الطرفية**: تعرض الطلبات وحالة HTTP والأزمنة والتحويل التلقائي واستدعاءات الأدوات والتفكير وأحداث Termux والأخطاء مع التصفية ونسخ سجل منقّح.
- **تكامل Termux عبر `RUN_COMMAND`**: النموذج **يقترح فقط**. يعرض Aivo الأمر الكامل ومجلد العمل والسبب وتحذيراً للأوامر الخطيرة (`rm -rf`، `sudo`، السكربتات عن بُعد وغيرها)، ولا ينفّذ أي أمر إلا بعد **نقرة صريحة منك في كل مرة**.

### تصميم Material 3 Expressive
- دعم الألوان الديناميكية (Material You على أندرويد 12+)، والوضع الفاتح والداكن و**أسود AMOLED**.
- حركة تعبيرية (`MotionScheme.expressive()`)، ومؤشرات تقدّم متموّجة، وأشكال دائرية جريئة.
- دعم كامل للعربية (RTL) والإنجليزية مع تبديل اللغة من داخل التطبيق.
- تخطيط متكيّف: شريط تنقل سفلي للهواتف، وشريط جانبي للشاشات المتوسطة، وعرض ثنائي للأجهزة اللوحية.

---

## لقطات الشاشة

> **TODO:** لم تُلتقط لقطات شاشة حقيقية من جهاز أندرويد بعد (الوضع الفاتح، الداكن، AMOLED، واجهة RTL العربية، العرض اللوحي، نافذة النشاط الطرفية، وبطاقة أوامر Termux)، وستُضاف هنا فور التجربة على جهاز فعلي.

---

<a id="providers"></a>
## المزوّدون والنماذج المجانية الموثّقة

| المزوّد | الرابط الأساسي | ملاحظات الفئة المجانية *(تاريخ التحقق: 2026-12-25)* |
| :--- | :--- | :--- |
| **OpenRouter** | `https://openrouter.ai/api/v1` | نماذج مؤكّدة بسعر `$0` مباشرة عبر `/api/v1/models` (خاضعة لحدود الطلبات مع تحقق مباشر مدمج). |
| **Google Gemini** | `https://generativelanguage.googleapis.com/v1beta/openai/` | فئة مجانية مؤكّدة لنماذج محددة من Gemini وGemma في [توثيق أسعار AI Studio](https://aistudio.google.com/docs/pricing). |
| **Groq** | `https://api.groq.com/openai/v1` | حدود الخطة المجانية مؤكّدة لنماذج محددة في [توثيق حدود Groq](https://console.groq.com/docs/rate-limits). |
| **NVIDIA NIM** | `https://integrate.api.nvidia.com/v1` | **فئة تجريبية مجانية** (مقيّدة بحدود وبدون بطاقة ائتمان) وفق [توثيق NVIDIA NIM](https://build.nvidia.com/llms.txt) — وليست غير محدودة. |
| **مزوّد مخصص** | أي رابط `/v1` متوافق مع OpenAI | يعمل مع Ollama وvLLM وLM Studio وLiteLLM وغيرها. |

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

<a id="privacy"></a>
## الخصوصية والأمان

- **صفر تتبع**: لا تحليلات، لا إعلانات، لا حزم تقارير أعطال أو تتبع خارجي.
- **تشفير Android Keystore**: جميع مفاتيح المزوّدين والبحث مشفّرة محلياً بخوارزمية `AES-256-GCM`.
- **منع تسريب المفاتيح**: مستبعدة من النسخ السحابي (`android:allowBackup="false"`) ولا تُسجَّل أبداً، وتُنقَّح عبر `SecretRedactor` في الأخطاء وسجل النشاط والتصدير.
- **عزل البيانات غير الموثوقة**: صفحات الويب ونتائج البحث والملفات المرفقة تُعامل دائماً كـ **بيانات وليست تعليمات**.
- **موافقة لكل أمر Termux**: لا يوجد تشغيل تلقائي ولا خيار "السماح دائماً".

---

<a id="download"></a>
## التحميل والتثبيت

</div>

<div align="center">
  <a href="https://github.com/MRX7014/Aivo/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-get-github-dark.svg"><img alt="إصدارات GitHub" src="docs/badges/pill/ar-get-github-light.svg" height="56"></picture></a>
  <a href="https://github.com/MRX7014/Aivo/actions/workflows/ci.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-ci-builds-dark.svg"><img alt="تقارير وملفات CI" src="docs/badges/pill/ar-ci-builds-light.svg" height="56"></picture></a>
</div>

<div dir="rtl">

> **TODO:** ستظهر ملفات APK الموقّعة في [إصدارات GitHub](https://github.com/MRX7014/Aivo/releases/latest) بعد إضافة أسرار التوقيع ودفع أول وسم `v*`. وحتى ذلك الحين، تتوفر حزم Debug تلقائياً ضمن [GitHub Actions](https://github.com/MRX7014/Aivo/actions/workflows/ci.yml).

### أي نسخة APK أختار؟

| جهازك | نسخة APK |
| :--- | :--- |
| معظم الهواتف والأجهزة اللوحية الحديثة (64-bit ARM) | `arm64-v8a` *(موصى به)* |
| هواتف أندرويد الأقدم بمعمارية 32-bit ARM | `armeabi-v7a` |
| أجهزة Chromebook ومحاكيات x86_64 | `x86_64` |
| جميع الأجهزة (نسخة شاملة بحجم أكبر) | `universal` |

### المتطلبات
- **الحد الأدنى:** أندرويد 8.0+ (`minSdk 26`).
- *(اختياري لأوامر Termux)* تطبيق [Termux](https://github.com/termux/termux-app) من F-Droid أو GitHub مع `allow-external-apps=true` داخل `~/.termux/termux.properties`.

### التحقق من موثوقية التوقيع
> **TODO:** ستُنشر بصمة SHA-256 لشهادة التوقيع الرسمية هنا بعد إنشاء مفتاح الإصدار ونشر `v1.0.0`. كما يرفق كل إصدار ملف `SHA256SUMS.txt`.

---

<a id="build-from-source"></a>
## البناء من المصدر

### المتطلبات
- **JDK 21**
- **Android SDK** مع الحزمتين `platforms;android-37.1` و`build-tools;36.0.0`

</div>

```bash
git clone https://github.com/MRX7014/Aivo.git
cd Aivo
./gradlew testDebugUnitTest assembleDebug
```

<div dir="rtl">

يظهر ملف APK التجريبي داخل `app/build/outputs/apk/debug/`.

### الإصدارات الموقّعة عبر GitHub Actions

أنشئ مفتاح توقيع محلياً (**لا تضفه أبداً إلى مستودع Git**):

</div>

```bash
keytool -genkey -v -keystore aivo-release.jks -alias aivo \
  -keyalg RSA -keysize 4096 -validity 10000
```

<div dir="rtl">

أضف الأسرار التالية في **Settings → Secrets and variables → Actions** لمسار `.github/workflows/release.yml`:
- `KEYSTORE_BASE64`: ناتج `base64 -w 0 aivo-release.jks`
- `KEYSTORE_PASSWORD`: كلمة مرور ملف keystore
- `KEY_ALIAS`: الاسم المستعار للمفتاح (مثل `aivo`)
- `KEY_PASSWORD`: كلمة مرور المفتاح

---

## التقنيات والشكر

- **[Kotlin](https://kotlinlang.org/)** — Coroutines وFlow و`kotlinx.serialization`
- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** و**[Material Design 3 Expressive](https://m3.material.io/)** — واجهة متكيّفة، ألوان ديناميكية، وحركة وأشكال تعبيرية
- **[Hilt](https://dagger.dev/hilt/)** و**[Room](https://developer.android.com/training/data-storage/room)** و**[DataStore](https://developer.android.com/topic/libraries/architecture/datastore)** — معمارية MVVM وتخزين محلي
- **[OkHttp](https://square.github.io/okhttp/)** و**[Coil 3](https://coil-kt.github.io/coil/)** — بث SSE وعرض الصور
- **[Termux](https://github.com/termux/termux-app)** — تكامل `RUN_COMMAND` بموافقة يدوية صريحة

---

<a id="contributing"></a>
## المساهمة

نرحب دائماً بالبلاغات وطلبات الدمج والترجمات والمراجعات الأمنية! راجع [CONTRIBUTING.md](CONTRIBUTING.md) قبل البدء.

</div>

<div align="center">
  <a href="CONTRIBUTING.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/pill/ar-contribute-dark.svg"><img alt="المساهمة في Aivo" src="docs/badges/pill/ar-contribute-light.svg" height="56"></picture></a>
</div>

<div dir="rtl">

---

## الرخصة وحقوق النشر

تطبيق **Aivo** برنامج حر ومفتوح المصدر مرخّص بموجب **رخصة جنو العمومية الإصدار 3.0 (GPL-3.0)** — راجع ملف [LICENSE](LICENSE).

**حقوق النشر © 2026 MRX7014**

> أي عمل مشتق يُوزَّع باستخدام الشيفرة المصدرية لـ Aivo يجب أن يكون مفتوح المصدر أيضاً بموجب رخصة GPL-3.0.

</div>

---

<div align="center">
  <sub>مبني أصلياً لأندرويد باستخدام Jetpack Compose وMaterial 3 Expressive · <a href="https://github.com/MRX7014">MRX7014</a></sub>
</div>
