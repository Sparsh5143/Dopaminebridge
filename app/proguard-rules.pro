-keep class androidx.room.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.paging.**

-keep class com.dopaminebridge.app.data.** { *; }
-keep class com.dopaminebridge.app.service.** { *; }

-keepclassmembers class * {
    @androidx.room.* <methods>;
}

-keep class androidx.compose.runtime.** { *; }
-dontwarn kotlinx.coroutines.**
