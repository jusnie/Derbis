# Artist visual audit

The manual `Artist UI visual audit` workflow builds an audit-only Android debug
APK, boots an API 35 emulator, and mounts the production artist composable using
live ArtistRepository / YoutubeMusicRepository data for Kanye West. It does not
navigate onboarding or exercise playback/library callbacks; those are inert in
the debug host. No account or user library is used. Missing catalog/track data
fails the audit rather than substituting demo content.

## Running

The workflow can be triggered with a commit message beginning `[audit]` on
`arena/b05b2e2f-derbis`. Other pushes skip the expensive job. Once the workflow is
available on the default branch, workflow_dispatch is also available. The audit
never publishes an APK or creates a release. Build prerequisites, data fetching,
and image uploads run on GitHub, not on the user's phone.

`-PderbisVisualAudit=true` disables Compose source/trace metadata to avoid the
existing monolithic DerbisApp debug class-size limit. The audit APK also enables
release-style optimization to avoid an Android verifier failure in the debug
host's large DerbisUiState constructor bridge. Audit-only rules preserve the
shared Kotlin/AndroidX runtime ABI used by the separate instrumentation APK.
Normal debug and release build settings are unchanged.

## Outputs

`android-artist-audit` workflow artifact (7-day retention) contains captures,
source metadata, build log, and available test diagnostics. The sandbox cannot
follow GitHub artifact-storage redirects, so the exporter also stores small
captures/diagnostics as Git blobs and emits `ARTIST_AUDIT_BLOB filename SHA`
notices. This changes no branch tree or commit. Retrieve by SHA with:

```sh
gh api repos/jusnie/Derbis/git/blobs/SHA --jq .content | base64 -d > filename
```

The scripts collect before shutting down the emulator and bound adb commands
with timeouts. Generated screenshots should stay outside Git (e.g. `.report/`).

## Latest observed status

Run https://github.com/jusnie/Derbis/actions/runs/47816896940 successfully compiled
the app and instrumentation APK and booted the emulator, but the instrumentation
runner crashed before executing the test: `NoClassDefFoundError: kotlin.LazyKt`.
There is no artist screenshot or visual-match result from that run. The expanded
audit-only keep rules were added afterwards but have **not been rerun/verified**.
Previous attempts also exposed a pre-existing MeltPlayer Image overload error
(corrected), debug class-size overflow (metadata workaround), and a verifier
failure in the audit activity (optimization workaround, not yet independently
verified at runtime). Artist unit tests were skipped after capture failed. iOS
has not been built or captured in this audit session.

Further hosted runs were stopped to avoid consuming additional Actions minutes
without a successful capture. A successful compile is not a visual audit pass.
