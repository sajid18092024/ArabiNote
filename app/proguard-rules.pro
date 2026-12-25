# ProGuard rules for ArabiNote
-keepattributes *Annotation*
-keepclassmembers class kotlinx.serialization.** { *; }
-keep @kotlinx.serialization.Serializable class com.arabinote.app.data.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
