# Whole existing Apple Music skin audit

The user explicitly corrected player-only scope. This pass covers the existing Apple skin across Home/editorial shelves, Explore, Search (empty/results/filters), Library/categories, albums/playlists/artists, bottom tabs and mini-player, Queue, lyrics and Settings. Preserve the existing design rather than replace it with a different Apple generation. Preserve TIDAL and unrelated dirty Home/i18n/ViewModel files.

## Verified application result

Application source **`fd5d228`** has **106 isolated JVM tests passing** (zero failures/errors/skips), **40/40 native scene/interaction checks passing**, and **46 actual Android PNG/UIAutomator XML pairs**. Evidence: [build and native run 49287294641](https://github.com/jusnie/Derbis/actions/runs/49287294641), local `.report/apple-whole-skin/native-fd5d228/verification.json` and the opened whole-skin gallery on port 4216. The native summary, all callbacks and the last Artist check were complete before this workflow was canceled: its shell was hanging in **host emulator shutdown**, not in the application tests. The launcher now bounds that teardown; the separate exact-APK native retry [49296751489](https://github.com/jusnie/Derbis/actions/runs/49296751489) completed successfully with the same **40/40** result and 46 fresh PNG/XML pairs.

| Area | Actual native coverage |
| --- | --- |
| Home | Editorial/local shelves; empty reload notice; visible editorial loading; failure/retry; large text; light theme; scrolled content |
| Explore / Genre | Production Explore with local fresh releases/tracks; Genre editorial-unavailable/retry state (not loaded provider shelves) |
| Search | Recent/empty input, results, artist results; artist/song filter callbacks; large text and light content |
| Library | Overview, Songs/Favorites, empty collection state; large text and light content |
| Media destinations | Playlist, collection, album, artist; collection loading/failure/menu callback; large album/collection/artist |
| Shared chrome | Actual Apple bottom tabs, tab navigation, selected semantics, mini Next and Play callbacks |
| Queue | Normal, large font, light-system artwork backdrop; labeled radio switch with state change; large text subtitle regression |
| Lyrics | Production Apple expanded-lyrics regression capture; prior player/seek audit remains separate |
| Settings | Production hub, Audio panel, large text and light content |

The independent collection overflow has a full 48dp target. Queue's radio target measures **137×126 physical pixels** at 420dpi and changes from checked to unchecked after the fixture callback. The verifier allows one physical pixel of density rounding. Large Queue durations no longer occupy a wrapping 34dp column; their full value remains in the single-line artist subtitle's accessibility text, with normal visual ellipsis when space is limited. Empty Home now has its existing localized reload notice; loading is visibly indicated without hiding available local content.

**Limits:** these are production composables/controllers hosted with original local fixtures, not live provider/account/persistence/audio E2E. Genre loaded shelves, every modal/scroll position, and production System UI status/navigation bar appearance are not verified. Settings' small `Ready` label belongs to a debug callback probe. The 1.8-font Queue header intentionally scrolls within a bounded area; its initial capture shows only that area's first viewport. Existing design is preserved, not certified as a pixel match to a particular Apple Music generation. TIDAL and unrelated dirty Home/i18n/ViewModel work were preserved.

## Plan before implementation

1. Inventory real production routes and Apple-specific primitives; audit touch labels/targets, large text, narrow windows, light/dark theme, loading/empty/failure handling and callback routing.
2. Fix verified problems at Apple-owned primitives first; shared files get Apple-only branches, not global restyling.
3. Extend the native host to render those actual production destinations with original local data. Stateful probes must distinguish fixture callback validation from live provider, persistence and audio E2E. Use deterministic editorial state at a production content boundary, not a replacement Home mockup.
4. Run JVM regression suites plus a native whole-skin matrix (ordinary, compact/large text, light theme, empty/loading/failure). Check fresh window identity and crashes, exercise filters, navigation, queue/settings actions and row menus where supported. Inspect screenshots and iterate on real defects.
5. Present a gallery spanning the skin, not a single player capture. Report uncovered paths honestly rather than call the app wholly verified.

## Confirmed source findings

- Shared Apple song rows force 56dp while stacking scaled title/artist text; they can clip at large accessibility fonts. Make content-driven minimum-height rows.
- Apple song/album rows use unlabeled 38/44dp overflow targets. Give them localized More labels and full 48dp targets, preserving independent row/menu callbacks.
- Apple pill actions force 44dp height, and long labels are unbounded inside equally weighted half-width rows. Allow vertical growth, bound/ellipsize labels and preserve disabled semantics.
- The Apple bottom tab bar forces 62dp height around scaled labels. Keep the ordinary minimum but let content grow.

Further findings and native verification will be recorded as the audit proceeds.

## Implementation pass

- Repaired Apple song/album overflow labels and 48dp targets; song rows use measured content height. Collection and media actions use minimum-height pills with bounded labels. Busy media primary actions no longer dispatch duplicate clicks.
- Apple tabs retain the ordinary 62dp minimum but measure their scaled content. Apple mini-player height now budgets both scaled text lines, with the same rule applied to destination bottom clearance; other mini styles retain their original heights.
- Apple Queue now opts into a bounded, scrollable header at large font scales so its list/playback rail are not displaced by the continuous-radio description. The previous TIDAL condition remains unchanged for TIDAL.
- Extracted `AppleMusicHomeBody` as a production content boundary: the live Home wrapper still owns its real editorial view model, loading, retry and collection overlays. The audit supplies deterministic editorial fixtures to that exact same content, not a parallel Home implementation.
- Added a whole-skin native host and 36 planned scene/interaction checks, including 22 ordinary destinations/states, six large-font scenes, four light-theme scenes, tab/mini navigation, collection overflow, search filters and queue radio. Production controllers and child screens are hosted with original local data; fixture callback probes are not provider/persistence/audio E2E.

At this initial stage verification was pending; a launched workflow or parser pass was not completion. See the verified application result above.

## First compiled native iteration

`a10941f` / run `49269149147` compiled and passed **99 isolated JVM tests**. Eleven production destinations captured successfully. The host emulator process then segfaulted while opening the artist scene; the remaining 25 checks failed due to the missing device. This is **not** a completed native pass and not evidence of an Android application exception. Bounded emulator bootstrap/engine logs and the explicit 11/36 summary are retained locally.

Review of the actual Search capture found generic Material expressive cookie shapes and a utility cluster consuming most of the input width. The Apple-only header now separates accessible 48dp utilities from the input, retains real voice/recognition/lyrics callbacks, and uses existing Apple colors/corners. Apple top-result artist/play shapes no longer use expressive cookies. Artist hero/header targets grow from 44dp to 48dp. Apple navigation clearance now budgets its real minimum/scaled height and outer gap rather than the generic 54dp bar.

Source inspection also found that the Apple Queue radio switch used only a click role, without a checked state or accessible label, on a 32dp target. The Apple branch now supplies a labeled toggleable 48dp hit area around the unchanged 32dp visual track; non-Apple interaction and TIDAL's dedicated Queue route remain intact. Queue's artwork backdrop is deliberately dark even with a light system theme, so white text is not automatically a contrast defect; a light-theme Queue capture was added to verify it.

The follow-up native matrix contains **40 checks** (22 ordinary, eight large-text, five light-theme, five interaction/scroll checks). Vulkan is disabled only for this audit workflow and redundant display reconfiguration is avoided to address the emulator renderer crash. Follow-up compilation and native verification remain pending.


The first album/playlist captures also exposed generic destination mini-docks (a progress-ring play button on albums/artists and a different playlist capsule). These Apple-only routes now share `AppleMusicDetailDock`, retaining their existing open/play/optional-next callbacks while using Apple chrome, artwork/type sizes, scalable row height and plain 48dp transport. Non-Apple branches are untouched. This is a scoped consistency repair, not an expanded-player redesign. The captured Genre destination was its real editorial-unavailable/retry state; loaded provider genre shelves are **not verified** by that fixture.

## Renderer diagnosis and retry

`54cffe4` / run `49275708170` passed **104 isolated JVM tests**, including the new Search/destination-dock contracts, but again captured only 11 scenes. Artist startup reproducibly brought down the **host emulator 37.3.10.0** with `Failed to find ColorBuffer`, `Failed to bind to texture: invalid color buffer`, then a host segmentation fault. Disabling guest Vulkan alone did not fix it. No application exception is available from that dead device, so application rendering is not declared verified.

The next audit pins emulator build `16428233` (37.2.12.0) and its lavapipe renderer, without modifying production rendering or excluding artist checks. Artist checks run last so a renderer loss cannot erase coverage of the remaining destinations. An APK artifact plus optional `apk_run_id` dispatch input now permits renderer-only retries against the exact compiled binary; these retries do not count as newly rerun JVM tests. Initial full verification is still pending.

## Completed native matrix and visual follow-up

`76cc7a1` / run `49280986265` succeeded: **104 JVM tests, 40/40 native checks, 46 PNG/XML pairs**, with no captured application runtime exception. The pinned 37.2.12/lavapipe emulator completed both Artist scenes; no production graphics were disabled. The local evidence verifier confirmed the independent collection overflow target and a labeled, checked Queue radio target of **137×126 physical pixels** at 420dpi. Its label is exposed as a descendant in UIAutomator's unmerged tree. The gallery now includes all planned destinations and callback states.

Manual review nevertheless found a genuine remaining large-text Queue bug: its fixed 34dp duration column wrapped `3:30` onto two lines. This is not accepted merely because the native scene passed. The Apple large-font branch now moves duration into the existing single-line, ellipsized artist subtitle and omits the redundant narrow column, reclaiming room for the title. Ordinary Apple and every non-Apple row retain their previous layout. A JVM contract and native large-Queue assertion cover this case. The updated binary is awaiting its final recheck.

Review of the six empty/loading/failure captures also showed that Home's fully empty state was blank and its editorial loading state had no visible indicator. The Apple Home body now shows the existing localized unavailable/retry notice only when there are no editorial shelves, local blocks or visible favorite-radio content; failed-state notices are not duplicated. Editorial loading gets an explicit indicator while existing local shelves remain usable. Native assertions now require the empty reload affordance and loading indicator, in addition to the Queue subtitle assertion. These follow-ups are included in the pending final recheck rather than treated as already verified.


## Host teardown follow-up

The final `fd5d228` evidence was recovered after canceling run `49287294641`; its exported native summary is **40/40**, its JVM export is **106/106**, and local PNG/XML/callback verification passed. The stall was an unbounded `wait` after the emulator had already acknowledged shutdown. Infrastructure-only commit `75160284` bounds host termination without modifying the APK or production rendering. Native-only run `49296751489` reuses the exact `apple-whole-debug-apk` artifact from `49287294641`; it does not claim to rerun JVM tests. Its overall workflow outcome is **success**: all **40/40** native checks passed again, 46 fresh PNG/XML pairs passed the local verifier against the original 106-test JVM export, and bounded emulator shutdown completed. This is the final native gallery source.


## Delivery

Final gallery: `.report/apple-whole-skin/index.html`, live preview **4216**. It contains 46 fresh actual Android captures from successful native-only run `49296751489`, with a separate link to JVM build/export `49287294641` so reused-binary validation is not misrepresented as a second JVM run. The gallery's 46 image URLs, Queue selector and 390px mobile layout were browser-smoke-tested. The final Queue duration and Home empty/loading cases were reviewed after the fixes. Remaining limitations are listed in the verified result above; no live provider or audio E2E claim is made.
