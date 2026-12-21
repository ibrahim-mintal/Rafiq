# Keep Adhan models & enums
-keep class com.batoulapps.adhan.** { *; }

# Keep BroadcastReceivers declared in manifest
-keep class com.rafiq.islamic.data.prayer.AthanReceiver { *; }
-keep class com.rafiq.islamic.data.prayer.BootReceiver { *; }
-keep class com.rafiq.islamic.RafiqApplication { *; }
-keep class com.rafiq.islamic.MainActivity { *; }

# Keep Media3 / ExoPlayer reflection hooks
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep DataStore protobuf / preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**
