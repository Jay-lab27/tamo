# Preserve JNI native callbacks for llama.cpp on-device Tamo AI bridge
-keep class com.example.tamo.ai.AndroidLlamaGgufBridge {
    native <methods>;
    <methods>;
}
-keep class com.example.tamo.ai.AndroidLlamaGgufBridge$* {
    *;
}
-keepnames class com.example.tamo.ai.AndroidLlamaGgufBridge**

# Preserve osmdroid map tiles & reflection helpers
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Preserve AndroidManifest components
-keep class com.example.tamo.MainActivity { *; }
-keep class com.example.tamo.ui.TrainingReminderReceiver { *; }
-keep class com.example.tamo.ui.LocationTrackingService { *; }

# Keep readable line numbers for Play Console stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
