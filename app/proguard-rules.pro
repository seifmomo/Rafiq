# RAFIQ release build (R8 / ProGuard) rules

# --- Gson ---------------------------------------------------------------
# Retrofit DTOs are serialized/deserialized by Gson via reflection, so field
# names must survive shrinking/obfuscation.
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes Exceptions,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keep class com.rafiq.app.data.remote.dto.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# --- Retrofit / OkHttp ----------------------------------------------------
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# --- MediaPipe (Tasks Vision) --------------------------------------------
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**

# --- osmdroid -------------------------------------------------------------
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# --- Annotation processors that leak onto the runtime classpath ------------
# AutoValue/JavaPoet (pulled in transitively by a library) are compile-time
# code generators and reference javax.lang.model, which is not on Android.
# R8 only warns about these unreachable references, so suppress them.
-dontwarn javax.lang.model.**
-dontwarn javax.annotation.processing.**

# --- App models kept for safe reflection / debugging ----------------------
-keep class com.rafiq.app.domain.model.** { *; }
