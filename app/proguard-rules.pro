# Aivo ProGuard / R8 Rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Kotlinx Serialization
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mrx7014.aivo.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.mrx7014.aivo.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.mrx7014.aivo.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Tesseract4Android / Leptonica JNI
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }

# StudyMode & NamedApiKey serializers
-keep,includedescriptorclasses class com.mrx7014.aivo.core.study.**$$serializer { *; }
-keep,includedescriptorclasses class com.mrx7014.aivo.data.repository.**$$serializer { *; }
