# GREENLEAF Release Obfuscation & Security Rules
-repackageclasses 'o'
-allowaccessmodification

# Strip verbose/debug/info logs from release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Preserve Firestore data models (@PropertyName / reflection deserialization)
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class com.example.data.** {
    *;
}
-keep class com.example.data.** { *; }

# Preserve Yandex MapKit SDK JNI bindings
-keep class com.yandex.mapkit.** { *; }
-keep class com.yandex.runtime.** { *; }
-dontwarn com.yandex.mapkit.**
-dontwarn com.yandex.runtime.**

# Preserve Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
