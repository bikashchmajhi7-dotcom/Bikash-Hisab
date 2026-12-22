# Keep Room entities, DAOs, and generated database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Preserve annotations, generic signatures, and data/preference models
-keepattributes *Annotation*, Signature, InnerClasses, Exceptions
-keep class com.example.data.** { *; }

# Keep Application and BroadcastReceivers
-keep class com.example.BikashApplication { *; }
-keep class com.example.util.DailyReminderReceiver { *; }
-keep class com.example.util.ReminderRescheduleReceiver { *; }

# OkHttp / TLS optional platform warnings
-dontwarn javax.annotation.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
