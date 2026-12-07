# Keep the instrumentation-facing audit host API, but allow release-style
# optimization of its very large DerbisUiState default constructor/copy calls.
-keep,allowoptimization class com.yasuda.derbis.ui.ArtistAuditActivity { *; }
