# Bahía Radio Online — R8 / ProGuard Rules

# Keep kotlinx.serialization models and generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.bahiaradio.online.data.**$$serializer { *; }
-keepclassmembers class com.bahiaradio.online.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.bahiaradio.online.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Application, Services, Receivers, and Widget Provider
-keep class com.bahiaradio.online.BahiaRadioApplication { *; }
-keep class com.bahiaradio.online.player.RadioPlaybackService { *; }
-keep class com.bahiaradio.online.tile.RadioQuickTileService { *; }
-keep class com.bahiaradio.online.widget.BahiaRadioWidgetProvider { *; }
-keep class com.bahiaradio.online.alarm.RadioAlarmReceiver { *; }
-keep class com.bahiaradio.online.alarm.BootRescheduleReceiver { *; }
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep Kyant0 Backdrop runtime shader classes
-keep class com.kyant.backdrop.** { *; }
-dontwarn com.kyant.backdrop.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
