# Typeway release R8 / ProGuard rules.
#
# Jetpack Compose, AndroidX, Kotlin stdlib and DataStore ship their own consumer rules.
# kotlinx.serialization serializers are generated at compile time; keep them so release builds
# can encode/decode favorites, weather cache, widget slots and settings JSON safely.

-keepattributes SourceFile,LineNumberTable,*Annotation*,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

-dontnote kotlinx.serialization.**
-keepclassmembers class com.typeway.launcher.**$$serializer { *; }
-keep,includedescriptorclasses class com.typeway.launcher.**$$serializer { *; }
-keepclasseswithmembers class com.typeway.launcher.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.typeway.launcher.** {
    *** Companion;
}
