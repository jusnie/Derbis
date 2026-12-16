# Apple Music skin: selected Flutter reference adaptation

## Scope and plan

User-selected visual reference: [nakuldevmv/Apple-Music-Clone](https://github.com/nakuldevmv/Apple-Music-Clone), inspected at `c7aec9781379585d2216dde0c04cccc20fe20d81`.

Reimplement the reference's visual structure in Derbis's existing Compose screens, retaining production data and callbacks. No Flutter runtime, Dart implementation, sample recordings, or bundled cover assets are imported. No reuse license was found during inspection; this is an independent visual adaptation, not a source-code transplant or claim of official/current Apple fidelity.

1. Isolate page styling from player/theme tokens.
2. Adapt Home recommendations and Browse banners separately, artwork shelves, Search categories/input, Library category rows, media destination artwork/actions, and bottom navigation.
3. Keep the four existing destinations. The reference's fifth Radio destination does not justify new routing or feature work.
4. Verify normal/large/light/loading/empty states with the existing native production-screen audit, plus source contracts and scope diff checks.
5. Show fresh actual Android evidence, not the previous gallery presented as new.

## Protected surfaces

Apple Music 13 player, Queue, lyrics, playback/selection/gestures, shared theme and typography, mini-player implementation, Settings, other skins, providers, and user dirty Home/i18n/ViewModel work are unchanged. Starting baseline: `8831a62b`.

`AppleMusicSkinDesign` lives outside the shared theme. No player or shared-theme source may import it; a regression contract enforces this. Shared Library code is changed only inside its preexisting Apple-only branch.

## Implemented adaptation

- Full-width flat tabs, muted inactive icons/labels, 32dp glyphs and scalable 13sp labels; no floating capsule/shadow. Existing selection semantics/callbacks and destinations retained. Content inset uses the measured scalable label budget.
- Home's editorial Hero role uses square artwork with rounded caption panel and contextual heading. Browse/Genre retains a banner treatment. Empty/loading/retry and local shelves remain intact.
- Page components use 16dp gutters, 20sp section headings, denser artwork shelves and 15sp album labels. Artist cards remain circular.
- Search uses a 12dp rounded input with a dark neutral fill and top-aligned category names. Voice, recognition, lyric-search and results callbacks remain available.
- Library categories use neutral text with pink-red icons, existing summaries/dividers/actions retained.
- Album/media destinations use larger covers, 30sp title / 23sp artist hierarchy, and 10dp rounded rectangular Play/Shuffle actions. Busy/disabled handling, 48dp targets and existing secondary actions remain.
- The existing full-width artist hero is retained rather than modifying a shared artist presentation also used by other skins.

## Validation

Local Kotlin tree-sitter parsing: all changed/new Kotlin files passed. `git diff --check` passed. Protected player/, theme/, DerbisApp.kt, MiniPlayerStyles.kt and AppleMusicDetailDock.kt compare unchanged to the starting baseline. This is not a Kotlin compiler or native visual pass.

Final production build and isolated regression suite: **111 tests passed**, zero failures/errors/skips. Native capture matrix: **40/40 checks passed**, **46 actual PNG/XML pairs**. See final verification below. These results verify the adaptation, not a pixel-perfect clone or live-provider E2E.


## First native review and bounded follow-up

Application `929ad88d`, [run 49542356148](https://github.com/jusnie/Derbis/actions/runs/49542356148): **110 JVM tests**, **40/40 native checks**, **46 PNG/XML capture pairs**, all passing. Reviewed the rendered Home, Explore, Library, Search, album and collection scenes. Found Library still falling back to global gray `DerbisInk` and the separate collection header retaining the earlier smaller title/artwork. The follow-up changes only the Apple Library background branch and Apple collection header sizing. The global ink/theme and other Library branches remain identical. The final build/native recheck passed; see below.


## Final verification and delivery

Application **`189bdab0`**, [successful run 49550644378](https://github.com/jusnie/Derbis/actions/runs/49550644378): production build, **111 isolated JVM tests**, **40/40 native scene and callback checks**, **46 PNG/XML pairs**, and local capture/provenance/callback verifier all passed.

- Evidence: `.report/apple-whole-skin/native-189bdab0/verification.json`.
- Reviewed normal Home/Explore/Library/Search/album/collection renders, then final Library/collection and large-text/light-screen renders. The Apple Library field is now black in dark mode and theme-aware in light mode; standalone collection artwork/title/actions align with the album treatment.
- Scope check: **92 protected production files byte-identical** to `8831a62b`; non-Apple Library branches unchanged. No player/theme/Queue/lyrics/mini-player implementation, Settings, data or playback changes. Unrelated dirty Home/i18n/ViewModel work remains unstaged and untouched.
- Gallery: `.report/apple-reference-skin/index.html`, live preview **4217**, **35 selected fresh native captures**. Deliberately excludes unchanged player/Queue/lyrics/Settings regression scenes, while the complete 46-pair audit remains available in evidence. Browser smoke checked all 35 image URLs, destination selection, latest-run link, and 390px page overflow.

Limits: production UI fixtures with original local data, not live-provider/account/persistence/audio E2E. Large-text tab labels and narrow metadata use ellipsis; Library counts can crowd labels at extreme text scaling. Existing mini-player and player interactions are preserved. The selected reference's five-tab routing, hardcoded content and fixed screen dimensions are not imported. Existing artist hero structure is retained; category content availability still depends on real provider data. This is an independent Compose visual adaptation, not identical Flutter code or a universal visual/accessibility certification.

## Reference-fidelity continuation (owner correction)

The owner rejected an approximate adaptation and requested continuing toward the selected reference. This pass uses its pinned Dart layouts as a dimensional checklist, not a generic Apple-inspired interpretation:

| Reference structure | Implementation target |
| --- | --- |
| Home/Browse/Library/Search toolbar | 100dp minimum toolbar, 35sp default sans title, 40dp account glyph / 48dp action |
| Navigation | Home, Browse, Radio, Library, Search; 35dp icons, 13sp labels, 80dp baseline height; Radio delegates to existing Explore radio route |
| Home | Top Picks For You heading; 250dp square covers, contextual label, centered 70dp gradient captions; 170dp artwork shelves; real recent-listening shelf |
| Radio | 100dp header and stacked station cards with 380:280 artwork / 100dp caption / 35dp play glyph; existing directory/custom-radio tools stay accessible through the account menu |
| Browse | Separate Apple-only composition: editorial title/subtitle above 370dp-wide 3:2 banners, recommendations and release shelves; extra actions remain in account menu |
| Search | Header, 50dp search field with inline microphone, two-column 1.6-aspect photographic categories with bottom-left labels; lyric-search/recognition retained in account menu |
| Library | Playlist / Artist / Album / Songs rows with 40dp accent icons and no crowded count columns; Recently Added artwork shelf; search, Offline, Device, favorites/history/insights remain in account menu |
| Album/collection | 300dp bounded covers, 30sp title / 23sp artist, rectangular 50dp Play/Shuffle targets |
| Artist | Reference 390:500 hero proportion, 30sp name, separate circular account actions, 120dp release sleeve / 25sp release title |

Apple Music 13 player, Queue, expanded lyrics, mini-player implementation, shared theme, Settings, and non-Apple skin branches remain protected. The monolithic app file now has scoped Apple-only page/radio wiring, not player/Settings edits. No Flutter source or reference media was copied into production.

**Explicit remaining constraints:** real content/artwork, working Derbis actions, large-text accessibility and light theme remain in place rather than copying hard-coded sample tracks, inactive reference buttons or clipped fixed-height containers. The protected mini-player remains visible and therefore is an intentional visual difference from reference pages that do not include one. Do not describe those constraints as pixel-identical reproduction. New compile/native checks and screen review are pending for this continuation; the 111/40 results above apply only to the previous application commit.

Reference media inspection: the author's DEV showcase reproduces the README's two contact sheets (`dev.to/nakuldevmv/apple-music-clone-with-flutter-4cg4`), visually reviewed during this continuation. They confirm the five root tabs, Home gradient captions, wide Browse art, stacked Radio cards, four Library rows and horizontal Recently Added shelf, and photographic Search grid. The protected expanded player depicted there is deliberately not ported. Direct README image redirects are blocked by the workspace's network allowlist; review used the indexed showcase images, not a claim that screenshots had already been compared earlier.

### Continuation verification — completed

Application revision: `0b7b84adb8dc72505dfa4ef053d46ddd7f2649d2`.

- Final workflow: https://github.com/jusnie/Derbis/actions/runs/49579687515 — **SUCCESS**.
- **117 JVM tests**, zero failures/errors/skips; **40/40 native scene and interaction checks**; **48 actual PNG/XML pairs**, 218 bounded evidence files.
- Covers Home/Browse/Search/Library/media/artist fixtures, five-tab navigation, Radio-card playback dispatch, search filters, independent collection overflow, mini-player actions, empty/loading/error states, large text, light theme, and protected Queue/lyrics/Settings routes. This is fixture coverage, not live-provider/account/persistence/audio end-to-end testing.
- Visually inspected the rebuilt root/media/artist montage, large-text/light-theme montage, and final full-size Search capture. Search review corrections add bounded max-resolution → standard-thumbnail → fallback recovery, 18sp bold tile labels, and the reference-style 20sp hint / 30dp search glyph.
- Scope check: **91 player/theme/mini-player files byte-identical** to `5e732397`; monolithic host diff limited to Apple account/Radio routing, artist hero sizing, recent-listen data, and Apple Search/Browse dispatch. Unrelated working-tree Home/localization/viewmodel changes were not staged.
- Preview gallery refreshed with **36 current Android captures**, including Radio. Browser smoke at 390px: Radio selector loads, correct final run link, no JavaScript errors and no horizontal page overflow. Gallery is a screenshot viewer, not an interactive Android build.
- Initial continuation run `49562962501` passed 115 tests but packaging failed on an AGP lint internal crash analyzing untouched `DerbisNowPlaying.kt`. The dedicated debug capture workflow now excludes **only `:app:lintVitalAnalyzeDebug`**; product/release build files and release lint policy remain unchanged. The final successful run is not a claim that this lint task passed.

**Fidelity boundary:** the reference's root-page structures and dimensional tokens have now been recreated rather than applied as superficial decoration. This is not an assertion of pixel equality: real artwork/catalog content, the preserved mini-player, working additional controls, adaptive/large-text layouts and light theme intentionally differ from the reference's hard-coded sample app. Very large text can ellipsize five-tab labels; full accessible semantics remain. Final visual review does not remove those differences or establish an automated pixel-diff threshold.

## Separate reference player — new owner request

The owner explicitly requested an Apple-skin-owned player while keeping Apple Music 13 untouched. Plan: independently reproduce the selected repository's `music_player.dart` presentation in a new scene; route only the Apple app skin into it; reuse existing playback callbacks and the common More sheet, not the Apple Music 13 presentation. Validate the route, controls, seek semantics, landscape/large text, and the still-independent 13 deck.

New scene: `player/AppleSkinReferencePlayer.kt`. Dimensional checklist: artwork-derived diagonal field; 350dp maximum square / 10dp corners / 10dp shadow; 60dp artwork gaps; 18sp bold title / 14sp artist; 33dp star and 29dp circular More; five-dp thumb-free timeline; 15sp elapsed/remaining labels; 70dp rewind, play/pause, forward glyphs. Controls use real Derbis actions. Reference buttons that are inert in the source remain functional here. Extra Queue/Lyrics/download/output/shuffle/repeat tools stay reachable in More. Artwork records its own expansion target; short screens scroll, landscape uses two columns, and the existing video stage is supplied when needed.

Isolation: the only existing production player file edited is `DerbisNowPlaying.kt`, for an Apple-skin-only scene arm, suppression of the duplicate artist overlay, and Apple-skin-only overflow actions. `AppleMusicPlayer.kt`, `MeltPlayer.kt`, `LiquidGlassPlayer.kt`, `PlayerDeck.kt`, `PlayerDeckSheet.kt`, and `PrismPlayer.kt` remain byte-identical. No player mode is renamed or removed; no persisted preference is migrated. Expanded lyrics and Queue implementations remain unchanged. The preceding 117-test result predates this new player; new verification is pending.

Artist continuation: remove the default Favorites dashboard from Apple artist pages (toggle remains in artist More) and replace the horizontal generic popular-song shelf with the reference's four-row, full-width Top Songs list: 50dp sleeves, 20sp titles, 15sp real album/year metadata and horizontal More controls. Other skins keep their existing Favorites/popular presentations; no sample year is invented.

First independent-player runtime verification: commit `79764c4e`, native run `49612128638` SUCCESS: 126 JVM tests, zero failures/errors/skips; 46/46 native scene/interaction checks; 56 PNG/XML pairs. New player's play/pause, previous/next, favorite, seek, More and collapse callbacks passed. Apple Music 13 regression opened separately, and reference Top Songs artist structure was visually reviewed. Fixture checks do not establish live provider/audio E2E.

Further reference correction: Apple media hero contains only Play/Shuffle, rather than an extra favorite/download toolbar. Album favorite becomes the top plus/check action; download and optional description are retained in More. Playlist download moves to the top plus. Apple-only red chevron and compact top icons replace generic filled-back/glass chrome. Shared non-Apple media presentations keep their previous paths. Add native album-download and scrolled large-player control checks before final review.

### Final independent-player / reference-media verification

- Application revision `6242d9ed`; audit driver revision `6244548f` only disambiguates top-bar More from identically labelled song overflow. No application code changed for that driver fix.
- Build/test run `49618206213`: production audit APK assembled; **127 JVM tests, 0 failures/errors/skips**. Native phase was deliberately superseded after the audit APK was retained; the run is cancelled, not an overall green run.
- Capture-only retry `49620994205`: **SUCCESS**, reuses that exact retained APK, runs the corrected driver, **48/48 checks**, **60 PNG/XML pairs**. Album top-menu Download dispatched the album-download callback. At 1.8x text / narrow viewport the independent player's scrolled transport remained reachable and Next dispatched. Normal player seek, play/pause, previous/next, favorite, More and collapse callbacks passed.
- Downloaded evidence: `.report/apple-whole-skin/build-6242d9ed` and `.report/apple-whole-skin/native-6244548f`; combined review `.report/apple-reference-skin/independent-player-verification.json`. The verifier explicitly recognizes the album dropdown's separate accessibility window rather than incorrectly requiring the underlying page marker inside that modal.
- Visual review includes own Apple player, separate Apple Music 13, artist Top Songs, album top controls, large text and landscape. Gallery contains 44 actual native captures; mobile 390x844 browser smoke passed, no JavaScript errors or horizontal overflow.
- Rechecked `AppleMusicPlayer.kt`, `MeltPlayer.kt`, `LiquidGlassPlayer.kt`, `PlayerDeck.kt`, `PlayerDeckSheet.kt`, `PrismPlayer.kt` against `6aa0da0d`: all byte-identical. Existing unrelated Home files remain unstaged and uncommitted.

Scope limits remain explicit: this recreates the selected repository's page/player presentation with real Derbis integration, not its sample catalog or a claim of pixel identity. Artwork-derived colors use Derbis's extractor; responsive sizing and accessible hit targets intentionally survive. The existing mini-player is retained. More dispatches shared Queue/Lyrics actions; its direct-host fixture does not claim to verify the full live app's Queue transition. Queue/Lyrics are also captured separately. Fixture checks do not establish live account/provider/persistence/audio E2E.

## Player fidelity correction after owner review

Owner correctly identified that the independent player was still visually adapted, not sufficiently matched. Plan before corrections: keep all Apple Music 13/shared palette implementations unchanged; correct only the new scene's vertical centering, artwork limits, dominant/muted field, metadata action geometry and timeline/transport slots; then compare fresh native captures including a 384dp-wide reference-like viewport. Investigate the bottom-right symbol separately rather than guessing.

Source investigation at reference commit `c7aec9781379585d2216dde0c04cccc20fe20d81`: no SVG files in the repository tree; `music_player.dart` renders Flutter Material icons and ends at the rewind/play/forward row. The published player crop contains no separate lower-right utility. The retained Apple Music 13 comparison screenshot does have extra tools, but that is not the Apple-skin scene and must not be edited. If the owner means another visible symbol, a crop is needed to identify it.

Corrections: portrait content centers when it fits and scrolls when necessary; artwork reaches the reference 350dp on a 384dp-wide viewport; reference metadata has a 33dp star + 5dp gap + 29dp More, end inset 22dp, instead of two 48dp layout boxes; normal text uses one-line metadata (large font may wrap); timeline is visually 20dp with 20dp preceding / 10dp following gaps and a separate 48dp interaction region; transport retains 70dp glyphs within 86dp padded controls. A skin-private 200px dominant/muted extractor uses AndroidX Palette and a separate bounded memory cache. It does not read/write the app's normalized accent cache or change any other scene's colors. Added dependency: Apache-licensed AndroidX Palette 1.0.0. The algorithms are not claimed to be bit-identical across Flutter/Android.

### Corrected player verification result

Application revision `8af09e56` assembled successfully and passed **129 JVM tests, zero failures/errors/skips** in run `49676351517`. The first native pass reported 46/49 because the new exact-gap assertion accidentally measured Android accessibility rectangles, not drawn icons. Native raster inspection established a 36.19dp drawn center gap while expanded/clipped hit regions had a different center. The driver correction at `5fec8a84` checks compact hit regions separately; it does not alter the APK or widen the actual visual layout.

Capture-only run `49681528507` reuses that exact APK and ultimately **SUCCEEDED on attempt 3: 49/49 native checks, 61 PNG/XML pairs**. Its first attempt failed in package setup (exit 100); the second failed while extracting the runner's emulator download; neither reached the app. Third attempt is the successful final runtime evidence. Build/test evidence remains in `native-8af09e56/unit-results.txt`; final captures are in `.report/apple-whole-skin/native-5fec8a84`.

Independent raster checks (`.report/apple-whole-skin/verify-player-fidelity.py`) pass on both normal and reference-sized viewports: artwork is 350.095dp (integer-pixel rounding); star/More drawn centers are 36.19dp apart; free space above/below the centered group differs by only 0.5 physical pixels; no standalone Queue/Lyrics footer control is present. Normal and 384dp reference viewport measured free-space pairs are 225.5/225.0px and 63.5/63.0px respectively. These are geometry measurements, not a claim of artwork/color pixel identity across different songs or of live playback E2E.

Reviewed side-by-side with the published repo player screenshot: `.report/apple-reference-skin/player-fidelity-comparison.jpg`. Caption explicitly identifies different content and removal of the native Android status bar only for the comparison crop. Full native captures remain available. Gallery now contains 45 actual captures; 390x844 browser smoke passes with no JS errors/overflow. The star and horizontal More glyphs on the right beneath the artwork are part of the reference. No separate lower-right SVG asset was found; a different user-observed symbol still needs a screenshot to identify.

Apple Music 13/Melt/Liquid Glass/PlayerDeck/PlayerDeckSheet/Prism source files were rechecked byte-identical to pre-correction `701169dd`. Shared artwork palette extraction remains unchanged. Unrelated Home working-tree changes remain uncommitted.
