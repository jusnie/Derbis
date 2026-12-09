# Audit-only ABI used by a separate instrumentation APK. Never applied to release builds.
-keep,allowoptimization class com.yasuda.derbis.player.PlaybackService** { *; }
-keep,allowoptimization class com.yasuda.derbis.player.DerbisMediaItemFactory** { *; }
-keep,allowoptimization class com.yasuda.derbis.player.queue.PersistentQueueEngine** { *; }
-keep,allowoptimization class com.yasuda.derbis.player.queue.PlaybackQueueSnapshot** { *; }
-keep,allowoptimization class com.yasuda.derbis.domain.Track** { *; }
-keep,allowoptimization class com.yasuda.derbis.data.DerbisPreferences** { *; }
