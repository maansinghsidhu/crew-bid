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

# Firebase AI Logic, Auth & Firestore
-keepattributes Signature
-keepclassmembers class com.northfield.crewbid.data.remote.** { *; }
-dontwarn com.google.firebase.**

# Glance AppWidget
-keep class com.northfield.crewbid.widget.** { *; }
