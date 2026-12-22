# Typeway release R8 / ProGuard rules.
#
# Jetpack Compose, AndroidX, Kotlin stdlib and DataStore ship their own consumer rules.
# Milestone 1 uses no reflection-based serialization, so only keep readable stack traces here.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
