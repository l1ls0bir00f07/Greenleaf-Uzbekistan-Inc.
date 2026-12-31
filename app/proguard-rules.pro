# TAVEN Release Obfuscation, Shrinking & Compatibility Rules
-repackageclasses 'o'
-allowaccessmodification

# Preserve generic signatures, annotations, and nested class info required by
# Firestore reflection (@DocumentId, @ServerTimestamp, @IgnoreExtraProperties, @Keep),
# Kotlin coroutines, and Retrofit/OkHttp/Coil internals.
-keepattributes Signature,InnerClasses,EnclosingMethod,Exceptions
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeInvisibleAnnotations,AnnotationDefault
-keepattributes SourceFile,LineNumberTable

# Keep @Keep-annotated classes and members (models & reflection entrypoints)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Strip verbose/debug/info logs completely in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
-assumenosideeffects class com.example.security.SafeLogger {
    public final void d(java.lang.String, java.lang.String);
}

# Preserve Firestore data models, no-arg constructors, fields, getters/setters & enums
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** {
    <init>(...);
    *;
}
-keepclassmembers enum com.example.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Firebase & Cloud Firestore (annotations, serializers, timestamps, auth)
-keep class com.google.firebase.firestore.PropertyName { *; }
-keep class com.google.firebase.firestore.DocumentId { *; }
-keep class com.google.firebase.firestore.ServerTimestamp { *; }
-keep class com.google.firebase.firestore.IgnoreExtraProperties { *; }
-keep class com.google.firebase.firestore.Exclude { *; }
-keep class com.google.firebase.Timestamp { *; }
-keep class com.google.firebase.firestore.GeoPoint { *; }
-keep class com.google.firebase.firestore.Blob { *; }
-keep class com.google.firebase.firestore.DocumentReference { *; }
-keep class com.google.firebase.firestore.FieldValue { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.firestore.Exclude *;
}
-keep class com.google.firebase.auth.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Preserve Coil 2.x image loader, decoders, fetchers & OkHttp networking
-keep class coil.** { *; }
-keepclassmembers class coil.** { *; }
-keep interface coil.** { *; }
-dontwarn coil.**
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn java.lang.invoke.**
-dontwarn org.slf4j.**

# Preserve Kotlin reflection/coroutines metadata used by Firestore KTX & Compose
-keepclassmembers class kotlinx.coroutines.internal.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
-dontwarn kotlin.**

# Preserve org.json parsing helpers
-keep class org.json.** { *; }

# Preserve Yandex MapKit SDK JNI bindings
-keep class com.yandex.mapkit.** { *; }
-keep class com.yandex.runtime.** { *; }
-dontwarn com.yandex.mapkit.**
-dontwarn com.yandex.runtime.**

# Preserve Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**
