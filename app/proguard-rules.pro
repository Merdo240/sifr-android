# Keep Kotlin Serialization metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sifr.app.**$$serializer { *; }
-keepclassmembers class com.sifr.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.sifr.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
