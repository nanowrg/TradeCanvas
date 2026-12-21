# TradeCanvas ProGuard / R8 optimization rules

# Preserve line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Room entities and DAOs
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Firebase Auth, Firestore, Credential Manager & Google Sign-In
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# Keep DataStore & BroadcastReceiver / Service entry points referenced in manifest
-keep class com.example.service.** { *; }
-keep class com.example.MainActivity { *; }
