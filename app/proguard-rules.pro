# Typeway release R8 / ProGuard rules.
#
# Jetpack Compose, AndroidX, Kotlin stdlib and DataStore ship their own consumer rules, but the
# app's own kotlinx.serialization models and manifest entry points are kept explicitly so
# minified release builds never crash while reading/writing JSON or instantiating components.

-keepattributes SourceFile,LineNumberTable,*Annotation*,InnerClasses,EnclosingMethod,Signature,Exceptions
-renamesourcefileattribute SourceFile

# --- kotlinx.serialization ---------------------------------------------------------------
# Keep every @Serializable class (settings, favorites, usage, aliases, backup, weather,
# widget slots, update DTOs) with all of its fields and generated members, regardless of
# package. Also keep generated $$serializer classes, Companion.serializer() and any
# KSerializer providers so encode/decode never falls back to reflection and fails under R8.
-keep @kotlinx.serialization.Serializable class * { *; }
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers @kotlinx.serialization.Serializable class * {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.typeway.launcher.** {
    *** Companion;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-dontnote kotlinx.serialization.**
-dontwarn kotlinx.serialization.**

# --- Android manifest components ---------------------------------------------------------
# MainActivity (launcher HOME intent), FileProvider (local file/open + update APK serving) and
# the AppWidgetHost used for native home-screen widgets.
-keep class com.typeway.launcher.MainActivity { *; }
-keep class com.typeway.launcher.SettingsActivity { *; }
-keep class com.typeway.launcher.PinShortcutActivity { *; }
-keep class com.typeway.launcher.usage.UsageReminderAlarmReceiver { *; }
-keep class com.typeway.launcher.service.TypewayNotificationListenerService { *; }
-keep class com.typeway.launcher.service.TypewayAccessibilityService { *; }
-keep class androidx.core.content.FileProvider { *; }
-keep class android.appwidget.AppWidgetHost { *; }
-keep class android.appwidget.AppWidgetHostView { *; }
-keep class com.typeway.launcher.widget.LauncherWidgetHost { *; }
-keep class com.typeway.launcher.widget.** { *; }

# Keep any AccessibilityService / NotificationListenerService implementations if they are
# added to the manifest in the future; harmless no-ops while none are declared.
-keep class * extends android.accessibilityservice.AccessibilityService { *; }
-keep class * extends android.service.notification.NotificationListenerService { *; }
