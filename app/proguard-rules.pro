# Project-specific R8 rules.
# Room, Media3, Compose, WorkManager, ProfileInstaller and AndroidX ship consumer rules;
# the rules below protect manifest components, reflective entry points and serialized data.

# Keep readable stack traces mapped back to source lines (mapping.txt is retained by AGP).
-keepattributes SourceFile,LineNumberTable

# Manifest components instantiated by the system or launchers.
-keep class com.liyifan.oneframe.OneFrameApplication { *; }
-keep class com.liyifan.oneframe.MainActivity { *; }
-keep class com.liyifan.oneframe.playback.PlaybackService { *; }
-keep class com.liyifan.oneframe.recording.ScreenRecordingService { *; }
-keep class com.liyifan.oneframe.system.PlaybackTileService { *; }
-keep class com.liyifan.oneframe.widget.ContinueWatchingWidgetProvider { *; }

# WorkManager instantiates workers reflectively by class name and constructor.
-keep class com.liyifan.oneframe.update.UpdateCheckWorker { *; }
-keep class com.liyifan.oneframe.update.UpdateDownloadWorker { *; }

# Room entities, DAOs, converters and generated database implementations.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class * {
    @androidx.room.TypeConverter <methods>;
}

# Parcelable and Serializable payloads accessed by framework serialization.
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
