# Instrumentation is compiled separately from the optimized app. Preserve its
# shared library ABI and the debug host (including Companion) so the test runner
# does not reference classes renamed/removed by app-only shrinking. These rules
# are used ONLY with -PderbisVisualAudit=true, never in distributed builds.
-keep,allowoptimization class com.yasuda.derbis.ui.ArtistAuditActivity** { *; }
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
-keep class androidx.** { *; }

-keep,allowoptimization class com.yasuda.derbis.ui.PlayerAuditActivity** { *; }
