# CrewBid R8 Full-Mode ProGuard Rules

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.crewbid.**$$serializer { *; }
-keepclassmembers class com.northfield.crewbid.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.crewbid.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Google Play Billing Library v8
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**

# Firebase AI Logic, Auth & Firestore
-keepattributes Signature
-keep class com.google.firebase.ai.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keepclassmembers class com.northfield.crewbid.data.remote.** { *; }
-dontwarn com.google.firebase.**

# Glance AppWidget
-keep class com.northfield.crewbid.widget.** { *; }
-keep class androidx.glance.** { *; }

# Credential Manager & Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
