# Add project specific ProGuard rules here.
-keep class ir.darsnegar.ai.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
