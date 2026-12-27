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
    يجمع <b>Aivo</b> مزوّدي NVIDIA NIM وOpenRouter وGroq وGoogle Gemini وHugging Face (Spaces وBlogs وRouter) وأي خادم متوافق مع OpenAI داخل تطبيق Jetpack Compose وMaterial 3 Expressive أصلي وهادئ — مع وضع <b>Aivo Dark</b> المعزول.<br>
    كل شيء يبقى على جهازك — تشفير Android Keystore، بدون حسابات، بدون إعلانات، بدون تتبع.
  </p>

  <p>
    <a href="#download"><b>تحميل APK</b></a> ·
    <a href="#features"><b>المزايا</b></a> ·
    <a href="#aivo-dark"><b>Aivo Dark</b></a> ·
    <a href="#providers"><b>المزوّدون</b></a> ·
    <a href="#screenshots"><b>لقطات الشاشة</b></a> ·
    <a href="#building-from-source"><b>البناء</b></a> ·
    <a href="#privacy"><b>الخصوصية</b></a> ·
    <a href="#license"><b>الرخصة</b></a> ·
    <a href="README.md"><b>English</b></a>
  </p>
</div>

---

<div dir="rtl">

## لماذا Aivo؟

معظم تطبيقات الذكاء الاصطناعي على الهاتف إما تقيّدك بمزوّد واحد مع التتبع، أو تعتمد على صفحات ويب بطيئة بدعم ضعيف للعربية (RTL)، أو تحفظ ذكريات وتنفّذ أدوات دون علمك.

يعيد **Aivo** التحكم الكامل إلى جهازك — اربط **NVIDIA NIM** أو **OpenRouter** أو **Groq** أو **Google Gemini** أو **Hugging Face** أو أي خادم متوافق مع OpenAI، اختبر أي رابط ونموذج مباشرة قبل الحفظ، انتقل بسلاسة إلى مساحة **Aivo Dark** المعزولة والمحمية بكلمة مرور، شفّر كل مفتاح داخل **Android Keystore (`AES-256-GCM`)**، راقب كل طلب وأداة في نافذة النشاط الطرفية، ووافق صراحةً على كل ذاكرة أو أمر Termux.

---

<a id="features"></a>
## المزايا

### المزوّدون، دعم Hugging Face الكامل، الاختبار المباشر، والتحويل التلقائي
- إعدادات جاهزة **بشعارات رسمية حقيقية** لـ **NVIDIA NIM** و**OpenRouter** و**Groq** و**Google Gemini** و**Hugging Face** بالإضافة لأي **مزوّد OpenAI مخصص** (`الرابط الأساسي + مفتاح API + النموذج`)
- **دعم كامل لجميع روابط Hugging Face** في المحادثة العادية ووضع Aivo Dark:
  - **HF Spaces** (`https://huggingface.co/spaces/<owner>/<space>`) مع تحويل تلقائي إلى `.hf.space` ودعم بث **Gradio SSE API**
  - **HF Blogs** (`https://huggingface.co/blog/<author>/<slug>`) مع استخراج تلقائي لروابط `/v1` OpenAI API وأسماء النماذج أو المساحات المضمنة داخل الصفحة
  - روابط **`.hf.space`** المباشرة ومستودعات النماذج عبر `https://router.huggingface.co/v1`
- زر **اختبار مباشر (Test)** داخل نوافذ إضافة/تعديل المزوّد والنموذج يعرض سجل تشخيص مفصّل قابل للنسخ (الرابط المكتشف، كود HTTP، زمن الاستجابة، وسبب أي خطأ بدقة) قبل الحفظ، مع أمثلة إرشادية (placeholders) في جميع الخانات
- **الاكتشاف التلقائي على الشبكة المحلية (LAN Auto-Discovery)**: فحص فوري عبر Android mDNS (`NsdManager`) ومسح متوازٍ للشبكة لاكتشاف خوادم **Ollama** و**LM Studio** و**llama.cpp** و**vLLM** المحلية وملء بيانات المزوّد بضغطة واحدة (مع تقييد HTTP غير المشفّر بعناوين loopback والشبكة المحلية الخاصة RFC1918 فقط)
- فحص حي لحالة المزوّدين وزمن الاستجابة، قائمة تبديل مزوّدين بالشعارات الرسمية داخل الشات، و**تحويل تلقائي (Fallback)** مرتّب حسب الأولوية مع إشعار واضح داخل المحادثة
- تشفير جميع مفاتيح API (المزوّدين العاديين، ومزوّدي Uncensored، وواجهات البحث) محلياً عبر **Android Keystore (`AES-256-GCM`)**، مع استبعادها من النسخ السحابي (`allowBackup="false"`) وتنقيحها عبر `SecretRedactor`

### الدردشة، التفرّع، القوالب، المعاينة الحية والمجلدات
- زرا **البحث (Search)** و**التفكير (Thinking)** بأيقوناتهما داخل شريط الكتابة في الوضعين العادي و**Aivo Dark** — مع حماية وتراجع تلقائي ذكي (بديل بحث تلقائي + إعادة محاولة تلقائية عند أخطاء `400/422` بدون `reasoning_effort` أو الأدوات) حتى لا يتوقف أي نموذج غير داعم عن الرد
- **تفرّع الرسائل بدون فقدان (`< 1/N >`)** و**مؤشرات الأداء الحية**: إعادة التوليد تنشئ فرعاً جديداً قابلاً للتنقل دون مسح الإجابات السابقة، مع عرض حي لـ **السرعة (`tok/s`)** و**عدد التوكنات** وزمن الاستجابة على كل رد
- **قوالب الأوامر السريعة (`/`)**: اكتب `/` في مربع الكتابة لاستدعاء قوالب جاهزة (`/summarize`، `/translate`، `/fix`، `/explain`، `/review`، `/bullets`) أو إضافة قوالبك المخصّصة
- **معاينة حية معزولة للأكواد وعارض صور Markdown**: معاينة أكواد **HTML** و**SVG** ومخططات **Mermaid** داخل WebView معزول تماماً بدون إنترنت؛ وعرض صور Markdown داخل المحادثة مع عارض بملء الشاشة وخيارات **الحفظ في المعرض** و**المشاركة**
- **المحادثة الشبحية (Ghost / Incognito)**: جلسات في الذاكرة المؤقتة (RAM) فقط لا تُحفظ نهائياً في قاعدة البيانات
- بث فوري عبر SSE (OpenAI وGradio Spaces) مع الإيقاف، تعديل الرسائل وإعادة الإرسال، وبطاقة **التفكير (Reasoning)** القابلة للطي (`reasoning_content`، `reasoning`، `<think>...</think>`)
- عرض Markdown أصلي يشمل العناوين والقوائم والاقتباسات والجداول والصور والروابط وكتل الكود القابلة للنسخ باتجاه **LTR**
- **مجلدات المحادثات والنسخ الاحتياطي المشفّر (`.aivo-backup`)**: تنظيم المحادثات في مجلدات ملونة مخصّصة (Room v3 مع عزل تام بين الوضع العادي وAivo Dark)، بحث شامل، تثبيت، تصدير **Markdown / JSON**، ونسخ احتياطي/استعادة مشفّر بكلمة مرور (`PBKDF2-SHA256` + `AES-256-GCM`) مع استبعاد مفاتيح API وكلمات المرور نهائياً

### قائمة أفضل النماذج (Top Models)، وضع المقارنة (Arena) والنماذج المجانية الموثّقة
- **قائمة أفضل النماذج (Top Models)**: ترتيب مُنقّح عبر 6 فئات (`الكل`، `برمجة`، `استدلال`، `العربية`، `رؤية`، `سريع`) مع شارات القدرات والتقييم وزر **جرّب في الدردشة** بضغطة واحدة
- **وضع المقارنة المتوازي (Arena)**: أرسل نفس السؤال لنموذجين أو مزوّدين في نفس الوقت، قارن البث الحي والسرعة (`tok/s`) وزمن الاستجابة جنباً إلى جنب، واضغط **أكمل مع الفائز** لتحويل الإجابة الأفضل إلى محادثة كاملة
- توصيات **النماذج المجانية الموثّقة** مع **الشعارات الرسمية للنماذج والمزوّدين** وتاريخ التحقق (`2026-12-25`) وروابط المصادر وتبويب **المفضلة** وزر **تحقّق من OpenRouter الآن** لفحص التسعير الصفري مباشرة

### المرفقات (PDF + الصور)، المشاركة السريعة، Quick Tile والصوت
- **قراءة ملفات PDF محلياً على الجهاز**: أرفق ملفات `.pdf` لاستخراج النص مباشرة بمحرك Kotlin خالص بدون مكتبات خارجية (يدعم التدفقات المضغوطة `/FlateDecode` وجداول `ToUnicode` العربية)، بجانب إرفاق الصور (تصغير + Base64 مع تحذير الرؤية) والملفات النصية والبرمجية
- **المشاركة إلى Aivo وبلاطة الإعدادات السريعة**: شارك النصوص والصور وملفات PDF من أي تطبيق مباشرة إلى Aivo، حدد أي نص واضغط **اسأل Aivo** (`PROCESS_TEXT`)، أو افتح محادثة فورية من **Quick Settings Tile** في شريط الإشعارات
- إدخال صوتي (`SpeechRecognizer`) وقراءة الردود (`TextToSpeech`) بالعربية والإنجليزية مع كشف تلقائي للغة وخيار القراءة التلقائية
- **ذاكرة بموافقة صريحة فقط**: تظهر المقترحات في بطاقة قابلة للتعديل ولا يُحفظ شيء خفية؛ مع شاشة إدارة كاملة داخل الإعدادات

### الأدوات، نافذة النشاط الطرفية، وتكامل Termux الآمن
- استدعاء أدوات OpenAI: **آلة حاسبة** آمنة، **قارئ روابط** محمي من SSRF (يحظر العناوين المحلية والخاصة وmetadata وإعادة التوجيه غير الآمنة)، و**بحث ويب** (Tavily، Brave، Serper، نقطة JSON مخصصة، بالإضافة إلى بديل DuckDuckGo Lite بدون مفتاح لزر البحث السريع)
- **نافذة النشاط الطرفية** لعرض الطلبات وكود الحالة والأزمنة والتحويل التلقائي واستدعاءات الأدوات والتفكير وأحداث Termux والأخطاء مع التصفية ونسخ سجل منقّح
- **تكامل Termux عبر `RUN_COMMAND`**: النموذج **يقترح فقط**؛ يعرض Aivo الأمر كاملاً ومجلد العمل والسبب وتحذير الأوامر الخطيرة (`rm -rf`، `sudo`، السكربتات عن بُعد)، ولا ينفّذ إلا **بنقرة صريحة في كل مرة**

### تصميم Material 3 Expressive، التخصيص، والتنقل
- **أنيميشن تشغيل (Boot Animation)** عند فتح التطبيق + شريط رئيسي يعرض أيقونة التطبيق النشطة واسمه ورقم الإصدار
- حركة **Material 3 Expressive** (`MotionScheme.expressive()`)، مؤشرات متموّجة، الألوان الديناميكية (Material You)، **6 لوحات ألوان Expressive مدمجة** (`Aivo Teal`، `Violet Pulse`، `Coral Rose`، `Solar Amber`، `Emerald`، `Ocean Cobalt`)، والوضع الفاتح والداكن و**أسود AMOLED**
- **9 أيقونات تطبيق متكيّفة**: الأيقونة الافتراضية المتفاعلة مع ألوان النظام Material You (أندرويد 13+) بالإضافة إلى 8 أشكال مخصصة (`Neo Spark`، `Obsidian`، `Solar Coral`، `Crimson Eye`، `Emerald Pulse`، `Arctic Prism`، `Golden Aura`، `Aivo Dark`) قابلة للتبديل من الإعدادات
- **تحكم بالعرض والتنقل**: شريط تمرير حي لـ **حجم خط التطبيق**، شريط **أبعاد الشاشة DPI** مع زر `تطبيق / إعادة ضبط`، خيار **شريط التنقل العائم (Floating Nav Bar)**، دعم **الرجوع والسحب من الحافة داخل التطبيق** (`BackHandler` + Android 13+ Predictive Back)، تخطيط متكيّف للهواتف والأجهزة اللوحية، وصفحة **حول Aivo**

---

<a id="aivo-dark"></a>
## وضع Aivo Dark (قسم Uncensored)

يتضمّن Aivo تبويباً مخصصاً باسم **Uncensored** يحوّل التطبيق إلى مساحة **Aivo Dark** الحمراء الطرفية المعزولة للنماذج غير المقيّدة:

- **نموذج Xortron المدمج + جميع المزوّدين**: ابدأ فوراً بنموذج **Xortron** الافتراضي (بدون مفتاح API) أو اضغط **+ إضافة موديل** لإضافة نماذج من **أي مزوّد** (NVIDIA NIM، OpenRouter، Groq، Google Gemini، روابط Hugging Face Spaces/Blogs/Models، أو Custom OpenAI) مع تشفير المفاتيح وزر **Test** التشخيصي
- **بطاقات نماذج واضحة**: لكل نموذج شريط خاص بشعاره، وزر التفعيل/الإلغاء، وأزرار خارجية مباشرة للتعديل (**Edit**) والمعلومات (**Info**) والحذف (**Delete**)
- **5 أنيميشن بوت عشوائية**: تتبدّل عشوائياً (بدون تكرار متتالٍ) بين `Radar Lock` و`Neural Lattice` و`Cipher Oscilloscope` و`Hex Matrix Breach` و`Abyss Eye` في كل مرة يُفعَّل فيها Aivo Dark، مع خلفية Matrix وخطوط CRT وموجّه `root@aivo`
- **عزل كامل للمحادثات والتوجيه**: تعزل قاعدة Room v3 محادثات ومجلدات Aivo Dark تماماً عن المحادثات العادية، كما يُقفل تبديل المزوّدين والسمات الأخرى أثناء التفعيل
- **قفل بالبصمة، القفل التلقائي والمسح السريع**: احمِ قسم Uncensored بكلمة مرور (مشفّرة بـ `PBKDF2-SHA256` مع ملح عشوائي) وسؤال أمان عشوائي للاستعادة، مع خيار **الفتح بالبصمة/الوجه (Biometric)**، و**القفل التلقائي عند الخروج للخلفية**، وزر **المسح السريع (Quick Wipe)** لحذف جميع محادثات Aivo Dark بضغطة واحدة
- **تنقيح البيانات الحساسة (PII Scrubber)**: خيار مدمج لإخفاء الإيميلات وأرقام الهواتف ومفاتيح API قبل الإرسال للخادم الخارجي

---

<a id="providers"></a>
## المزوّدون والنماذج المجانية الموثّقة

| المزوّد | الرابط الأساسي | ملاحظات الفئة المجانية *(تاريخ التحقق: 2026-12-25)* |
| :--- | :--- | :--- |
| **OpenRouter** | `https://openrouter.ai/api/v1` | نماذج مؤكّدة بسعر `$0` مباشرة عبر `/api/v1/models` (خاضعة لحدود الطلبات مع تحقق مباشر مدمج) |
| **Google Gemini** | `https://generativelanguage.googleapis.com/v1beta/openai/` | فئة مجانية مؤكّدة لنماذج محددة من Gemini وGemma ([أسعار AI Studio](https://aistudio.google.com/docs/pricing)) |
| **Groq** | `https://api.groq.com/openai/v1` | حدود الخطة المجانية مؤكّدة لنماذج محددة ([حدود Groq](https://console.groq.com/docs/rate-limits)) |
| **NVIDIA NIM** | `https://integrate.api.nvidia.com/v1` | **فئة تجريبية مجانية** (مقيّدة بحدود وبدون بطاقة ائتمان) وفق [توثيق NVIDIA NIM](https://build.nvidia.com/llms.txt) — وليست غير محدودة |
| **Hugging Face** | `https://router.huggingface.co/v1` | يدعم نماذج HF Router، ومساحات HF Spaces (`huggingface.co/spaces/...` و`.hf.space` مع Gradio SSE)، ومقالات HF Blogs (`huggingface.co/blog/...`) |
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

<a id="screenshots"></a>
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
      <img src="docs/screenshots/uncensored-hub.png" width="230" alt="قسم Uncensored"><br /><b>قسم Uncensored</b>
    </td>
    <td align="center">
      <img src="docs/screenshots/xortron-chat.png" width="230" alt="محادثة Aivo Dark"><br /><b>محادثة Aivo Dark</b>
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

يوفّر Aivo أربع نسخ APK قابلة للتثبيت عند كل وسم `v*` أو تشغيل إصدار يدوي عبر GitHub Actions:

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

./gradlew testDebugUnitTest   # Run unit tests (68 tests)
./gradlew assembleDebug       # Build Debug APK
./gradlew lintDebug           # Run Android Lint checks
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

عند تشغيل الـ Workflow يدوياً برقم إصدار (مثل `v3.0.0`)، يقوم تلقائياً بتحديث `versionName` و`versionCode` و`CHANGELOG.md` وأسماء ملفات APK في README وبادجات الإصدار وملاحظات GitHub Release قبل بناء النسخ الموقّعة.

</details>

<details>
<summary><b>المعمارية وهيكل المشروع</b></summary>

يعتمد Aivo على **MVVM + تدفّق بيانات أحادي الاتجاه** مع Hilt وRoom (v3) وDataStore وKotlin Coroutines/Flow وOkHttp 5 مع SSE و`kotlinx.serialization` وCoil 3 وAndroidX Biometric وMaterial 3 Expressive (`material3` 1.5).

```text
app/src/main/java/com/mrx7014/aivo/
├── core/
│   ├── attachments/  # AttachmentProcessor (image downscale/base64, UTF-8 files) & PdfTextExtractor (pure-Kotlin PDF + Arabic ToUnicode)
│   ├── backup/       # EncryptedBackupManager & BackupCrypto (PBKDF2-SHA256 + AES-256-GCM .aivo-backup)
│   ├── crypto/       # AndroidKeystoreCipher, BiometricAuthHelper, SecretRedactor, PiiScrubber, UncensoredPasswordHasher
│   ├── icons/        # AppIconManager (9 adaptive launcher icon activity-aliases)
│   ├── markdown/     # MarkdownParser (headings, lists, tables, quotes, images, LTR code blocks)
│   ├── preferences/  # AppPreferences (DataStore), PromptTemplate, UncensoredModel, HuggingFaceUrlParser
│   └── voice/        # VoiceController (SpeechRecognizer + TTS) & VoiceLanguageDetector
├── data/
│   ├── local/        # AivoDatabase (Room v3: Normal/Aivo Dark isolation, Folders, Message Branching & Telemetry)
│   ├── remote/       # OpenAiCompatibleClient (OpenAI + Gradio SSE), LocalNetworkScanner (mDNS + LAN), EndpointTester, SseStreamParser
│   ├── repository/   # ProviderRepository, ChatRepository, ModelRepository, PersonaRepository, MemoryRepository, ActivityLogStore
│   └── VerifiedFreeModels.kt
├── domain/model/     # ProviderConfig, Conversation, ChatFolder, ChatMessage, Persona, AiModel, ActivityEvent
├── service/          # AivoQuickTileService (Android Quick Settings Tile)
├── tools/            # ToolRegistry, CalculatorTool, UrlReaderTool (SSRF guard), WebSearchTool, TermuxRunner & TermuxResultReceiver
└── ui/
    ├── components/   # BrandLogos (21 official marks), CodePreviewDialog (sandboxed WebView), ChatImageViewerDialog, DarkwebBootOverlay, MarkdownText, ActivityBottomSheet
    ├── navigation/   # Adaptive AivoApp (Floating/Standard NavigationBar, NavigationRail, Tablet two-pane, BackHandler, Share/Tile routing)
    ├── screens/      # chats, chat, models, topmodels, arena, uncensored, memory, about, settings
    └── theme/        # AivoTheme (Dynamic Color, 6 M3 Expressive palettes, Light/Dark/AMOLED, Aivo Dark crimson theme)
```

</details>

---

<a id="privacy"></a>
## الخصوصية والأمان

- **صفر تتبع**: لا تحليلات، لا إعلانات، لا حزم تقارير أعطال أو تتبع خارجي
- **تشفير Android Keystore**: مفاتيح المزوّدين العاديين، ومزوّدي Uncensored، وواجهات البحث تبقى مشفّرة محلياً بخوارزمية `AES-256-GCM`
- **حماية بالبصمة، القفل التلقائي وكلمة مرور بملح عشوائي**: كلمة مرور Uncensored وإجابات أسئلة الاستعادة تُحفظ محلياً بتجزئة `PBKDF2-SHA256` مع ملح عشوائي، إلى جانب خيار الفتح بالبصمة/الوجه والقفل التلقائي عند الخلفية والمسح السريع
- **نسخ احتياطي مشفّر بدون تسريب أسرار**: ملفات `.aivo-backup` مشفّرة بـ `PBKDF2-SHA256` (120 ألف تكرار) و`AES-256-GCM` وتستبعد تماماً مفاتيح API وتجزئات كلمات المرور
- **محادثات شبحية بالذاكرة المؤقتة ومعاينة معزولة**: المحادثات الشبحية (Ghost) لا تُكتب على القرص أبداً، ومعاينة أكواد HTML/SVG/Mermaid تعمل بدون إنترنت أو وصول للملفات، والاتصال عبر HTTP مقصور فقط على الشبكة المحلية الخاصة (RFC1918) وloopback
- **عزل السجل وتنقيح البيانات**: محادثات ومجلدات Aivo Dark معزولة تماماً عن المحادثات العادية، مع خيار إخفاء البيانات الحساسة ومفاتيح API قبل الإرسال
- **عزل البيانات غير الموثوقة**: صفحات الويب ونتائج البحث وملفات PDF والمرفقات تُعامل كـ **بيانات وليست تعليمات**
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
- **[Coil](https://coil-kt.github.io/coil/):** تحميل الصور ومعاينة المرفقات وشعارات النماذج المخصصة بسرعة.
- **[Lobe Icons](https://github.com/lobehub/lobe-icons):** الشعارات الرسمية لمزوّدي ونماذج الذكاء الاصطناعي.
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
