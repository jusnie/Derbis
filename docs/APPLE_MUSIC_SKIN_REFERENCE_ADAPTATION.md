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

Production build, 111-test isolated regression suite (expected), and 40-check native capture matrix: pending CI. No final visual-match claim until those results and screenshots are inspected.


## First native review and bounded follow-up

Application `929ad88d`, [run 49542356148](https://github.com/jusnie/Derbis/actions/runs/49542356148): **110 JVM tests**, **40/40 native checks**, **46 PNG/XML capture pairs**, all passing. Reviewed the rendered Home, Explore, Library, Search, album and collection scenes. Found Library still falling back to global gray `DerbisInk` and the separate collection header retaining the earlier smaller title/artwork. The follow-up changes only the Apple Library background branch and Apple collection header sizing. The global ink/theme and other Library branches remain identical. Final build/native recheck pending.
