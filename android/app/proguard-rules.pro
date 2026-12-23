-keep class com.google.android.filament.** { *; }

-keep class * extends androidx.room.RoomDatabase { <init>(); }

-keepnames class * extends androidx.glance.appwidget.GlanceAppWidget
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
