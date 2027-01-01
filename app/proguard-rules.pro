# CleanScan Release R8 / ProGuard Rules

# Preserve Kotlin metadata & kotlinx.serialization serializers
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.arijeet.cleanscan.core.domain.model.**$$serializer { *; }
-keepclassmembers class com.arijeet.cleanscan.core.domain.model.** {
    *** Companion;
}

# Room & WorkManager / HiltWorker
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters, ...);
}

# ML Kit (Document Scanner, Bundled Text Recognition v2, Barcode Scanning) under R8 full mode
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.firebase.components.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.mlkit_**

# Preserve JNI bridge class & native methods matching libcleanscan_core.so symbol names
-keep class com.arijeet.cleanscan.core.engine.nativecore.NativeKernelBridge {
    native <methods>;
}

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
