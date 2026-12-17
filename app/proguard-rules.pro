# Preserve line number information for debugging stack traces.
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*, Signature, EnclosingMethod

-dontwarn java.lang.invoke.*
-dontwarn **$$Lambda$*
-dontwarn javax.annotation.**
-dontwarn org.commonmark.ext.gfm.strikethrough.**

# Ktor / OkHttp optional platform engines
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.slf4j.impl.StaticLoggerBinder

# Jaudiotagger relies on reflection for audio tag frame classes
-dontwarn org.jaudiotagger.**
-keep class org.jaudiotagger.** { *; }

# Keep Serializable class names for Navigation / Bundle serialization
-keepnames class * extends java.io.Serializable

# Prevent R8 from merging Glance widget classes and mixing their IDs
-keepnames class com.ttop.audiodeck.core.appwidgets.widget.**

# Preserve @JavascriptInterface methods for the embedded YouTube IFrame Player bridge
-keepclassmembers class com.ttop.audiodeck.ui.screen.video.AudioDeckYouTubeBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve reflectively instantiated Media3 audio extensions (FFmpeg, MIDI)
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class androidx.media3.decoder.midi.** { *; }
