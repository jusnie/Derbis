import SwiftUI

enum MainTab: String, CaseIterable, Identifiable {
    case home = "Home"
    case search = "Explore"
    case library = "Library"
    case settings = "Studio"

    var id: String { rawValue }

    var icon: String {
        switch self {
        case .home: return "sparkles.rectangle.stack.fill"
        case .search: return "safari.fill"
        case .library: return "square.stack.3d.up.fill"
        case .settings: return "slider.horizontal.3"
        }
    }
}

struct RootView: View {
    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var theme: ThemeManager
    @ObservedObject private var jam = JamService.shared

    @Namespace private var dockTabNamespace
    @AppStorage("derbis.onboardingCompleted") private var onboardingCompleted: Bool = false
    @State private var activeTab: MainTab = .home
    @State private var showingFullPlayer: Bool = false
    @State private var showingJamSheetFromRoot: Bool = false
    @State private var isTabBarMinimized: Bool = false
    /// Video-app-style chrome: status bar and home indicator hidden by default in every skin,
    /// brought back by scrolling down the other way (mirrors the Android immersive mode).
    @State private var systemChromeHidden: Bool = true
    @State private var miniDragOffset: CGFloat = 0
    /// Bumped on every tab-bar dispatch so the lens bar's selection re-resolves to the builtin
    /// slot even when the action did not change the visible tab (e.g. Jam, Now Playing).
    @State private var dispatchNonce: Int = 0

    private var activeBottomOverlayInset: CGFloat {
        if player.currentTrack != nil {
            if isTabBarMinimized && theme.tabBarMinimizesOnScroll {
                return 80
            }
            return 146
        }
        return 82
    }

    private var bottomScrimHeight: CGFloat {
        if player.currentTrack != nil {
            if isTabBarMinimized && theme.tabBarMinimizesOnScroll {
                return 84
            }
            return 152
        }
        return 88
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            Group {
                switch activeTab {
                case .home:
                    HomeView()
                case .search:
                    SearchView()
                case .library:
                    LibraryView()
                case .settings:
                    SettingsView()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .environment(\.derbisBottomOverlayInset, activeBottomOverlayInset)

            if !theme.isPixelSkin {
                // Skin-matched, deliberately soft fade — content stays readable under the dock.
                LinearGradient(
                    stops: [
                        .init(color: .clear, location: 0.0),
                        .init(color: theme.background.opacity(0.38), location: 0.58),
                        .init(color: theme.background.opacity(0.78), location: 1.0)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .frame(height: bottomScrimHeight)
                .ignoresSafeArea(edges: .bottom)
                .allowsHitTesting(false)
            }

            if theme.usesLiquidGlass {
                liquidGlassBottomChrome
            } else {
                derbisUnifiedBottomDock
            }
        }
        .preferredColorScheme(theme.colorScheme)
        .statusBarHidden(systemChromeHidden)
        .persistentSystemOverlays(systemChromeHidden ? .hidden : .automatic)
        .fullScreenCover(isPresented: Binding(get: { !onboardingCompleted }, set: { if !$0 { onboardingCompleted = true } })) {
            DerbisLiquidGlassOnboardingView(onComplete: { onboardingCompleted = true })
                .environmentObject(theme)
        }
        .onAppear {
            theme.dynamicCoverAccent = player.coverVibrantAccent
            refreshGlassArtwork()
            syncGlassBloom()
            player.syncEndlessListeningFromPreferences(theme.endlessRadioEnabled)
        }
        .onChange(of: player.coverVibrantAccent) { newAccent in
            theme.dynamicCoverAccent = newAccent
        }
        .onChange(of: player.currentTrack?.id) { _ in
            refreshGlassArtwork()
            syncGlassBloom()
        }
        .onChange(of: player.currentTrack?.id) { newId in
            if newId == nil && isTabBarMinimized {
                withAnimation(.spring(response: 0.34, dampingFraction: 0.84)) {
                    isTabBarMinimized = false
                }
            }
        }
        .onChange(of: activeTab) { _ in
            if isTabBarMinimized {
                withAnimation(.spring(response: 0.34, dampingFraction: 0.84)) {
                    isTabBarMinimized = false
                }
            }
        }
        .onReceive(NotificationCenter.default.publisher(for: .derbisScrollTabBarMinimizeChanged)) { note in
            guard let target = note.userInfo?["minimized"] as? Bool else { return }
            // Immersive chrome toggles with the same scroll direction in every skin, even when
            // the listener has not opted into tab-bar minimization.
            systemChromeHidden = target
            guard theme.tabBarMinimizesOnScroll,
                  player.currentTrack != nil,
                  target != isTabBarMinimized else {
                return
            }
            withAnimation(.spring(response: 0.36, dampingFraction: 0.84)) {
                isTabBarMinimized = target
            }
        }
        .fullScreenCover(isPresented: $showingFullPlayer) {
            NowPlayingView()
                .environmentObject(player)
                .environmentObject(LibraryStore.shared)
                .environmentObject(theme)
        }
        .sheet(isPresented: $showingJamSheetFromRoot) {
            JamSheet()
                .environmentObject(player)
                .environmentObject(theme)
        }
        .onReceive(NotificationCenter.default.publisher(for: .derbisPresentJamSheet)) { _ in
            showingFullPlayer = false
            showingJamSheetFromRoot = true
        }
    }

    /// Mirrors the player's extracted cover palette into the theme so glass surfaces can
    /// bloom with the current track without any of them observing playback.
    private func syncGlassBloom() {
        theme.ambientBloomOverride = player.currentTrack == nil
            ? nil
            : (player.ambientPrimary, player.ambientSecondary)
    }

    /// The glass blooms with whatever is playing, so the artwork is decoded once here at a
    /// modest size instead of by every surface that wants a colour to bloom with.
    private func refreshGlassArtwork() {
        guard let url = player.currentTrack?.displayArtworkURL else {
            theme.glassArtwork = nil
            return
        }
        if let hit = ArtworkImageCache.shared.cachedImage(for: url, pointSize: 360) {
            theme.glassArtwork = hit
            return
        }
        Task { @MainActor in
            let loaded = await ArtworkImageCache.shared.loadImage(for: url, pointSize: 360)
            guard player.currentTrack?.displayArtworkURL == url else { return }
            theme.glassArtwork = loaded
        }
    }

    private var derbisUnifiedBottomDock: some View {
        Group {
            if isTabBarMinimized, theme.tabBarMinimizesOnScroll, let current = player.currentTrack {
                HStack(spacing: 8) {
                    Menu {
                        ForEach(tabBarSpecs) { spec in
                            Button {
                                HapticsAndGesturesService.shared.playSelectionTick()
                                dispatchTabBarEntry(spec)
                            } label: {
                                Label(spec.title.isEmpty ? DerbisDockCatalog.defaultLabel(for: spec.action) : spec.title,
                                      systemImage: spec.symbol)
                            }
                        }
                    } label: {
                        Image(systemName: tabBarSpecs.first(where: { $0.action == activeTabActionKey })?.symbol ?? activeTab.icon)
                            .font(.system(size: 17, weight: .bold))
                            .foregroundColor(theme.accent)
                            .derbisGlassCircle(size: 46)
                    }

                    derbisMiniPlayerCard(track: current, compactDocked: true)

                    Button {
                        HapticsAndGesturesService.shared.playSelectionTick()
                        withAnimation(.spring(response: 0.36, dampingFraction: 0.82)) {
                            isTabBarMinimized = false
                        }
                    } label: {
                        Image(systemName: "chevron.up")
                            .font(.system(size: 15, weight: .bold))
                            .foregroundColor(theme.primaryText)
                            .derbisGlassCircle(size: 46)
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 12)
                .padding(.bottom, 6)
                .transition(.move(edge: .bottom).combined(with: .opacity))
            } else {
                VStack(spacing: 8) {
                    if let current = player.currentTrack {
                        derbisMiniPlayerCard(track: current, compactDocked: false)
                            .padding(.horizontal, 12)
                            .transition(.move(edge: .bottom).combined(with: .opacity))
                    }

                    derbisPillNavigationDock
                        .padding(.horizontal, 12)
                        .padding(.bottom, 4)
                }
            }
        }
    }

    private func derbisMiniPlayerCard(track: Track, compactDocked: Bool) -> some View {
        let barThickness = CGFloat(theme.miniPlayerProgressThickness)
        let artSize: CGFloat = compactDocked ? 36 : 44
        let useLeaf = theme.effectivePlayerDeck == .flow && !theme.isPixelSkin

        return VStack(spacing: 0) {
            HStack(spacing: compactDocked ? 9 : 12) {
                Button {
                    HapticsAndGesturesService.shared.playControlTap(style: .light)
                    showingFullPlayer = true
                } label: {
                    HStack(spacing: compactDocked ? 9 : 12) {
                        Group {
                            if useLeaf {
                                TrackArtworkView(url: track.displayArtworkURL, size: artSize, cornerRadius: 0)
                                    .clipShape(
                                        AsymmetricLeafShape(
                                            topLeading: 14,
                                            bottomLeading: 6,
                                            bottomTrailing: 14,
                                            topTrailing: 6
                                        )
                                    )
                            } else {
                                TrackArtworkView(
                                    url: track.displayArtworkURL,
                                    size: artSize,
                                    cornerRadius: theme.artworkRadius
                                )
                            }
                        }

                        VStack(alignment: .leading, spacing: 2) {
                            Text(track.title)
                                .font(theme.font(size: compactDocked ? 13 : 14, weight: .bold))
                                .foregroundColor(theme.primaryText)
                                .lineLimit(1)

                            HStack(spacing: 5) {
                                if jam.isActive {
                                    miniBadge(label: "JAM · \(max(1, jam.participantCount))", color: .green)
                                } else if player.endlessListeningEnabled && player.radioAutoTrackIds.contains(track.id) {
                                    miniBadge(label: "RADIO", color: theme.accent)
                                }

                                Text(track.artist)
                                    .font(theme.font(size: compactDocked ? 11 : 12))
                                    .foregroundColor(theme.secondaryText)
                                    .lineLimit(1)
                            }
                        }
                        Spacer(minLength: 4)
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)

                if player.isLoading {
                    ProgressView()
                        .tint(theme.accent)
                        .frame(width: 34, height: 34)
                } else {
                    Button {
                        HapticsAndGesturesService.shared.playControlTap(style: .medium)
                        player.togglePlayPause()
                    } label: {
                        let btnSize: CGFloat = compactDocked ? 32 : 36
                        ZStack {
                            if theme.isPixelSkin {
                                Rectangle()
                                    .fill(theme.accent)
                                    .frame(width: btnSize, height: btnSize)
                                    .overlay(Rectangle().stroke(theme.border, lineWidth: 2))
                            } else {
                                RoundedRectangle(
                                    cornerRadius: (player.isPlaying ? 11 : btnSize * 0.5),
                                    style: .continuous
                                )
                                .fill(theme.accent)
                                .frame(width: btnSize, height: btnSize)
                            }
                            Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                                .font(.system(size: compactDocked ? 13 : 15, weight: .bold))
                                .foregroundColor(theme.isPixelSkin ? .white : theme.onAccentText)
                                .offset(x: player.isPlaying ? 0 : 1)
                        }
                    }
                    .buttonStyle(.plain)
                }

                if !compactDocked {
                    Button {
                        HapticsAndGesturesService.shared.playControlTap(style: .light)
                        player.skipNext()
                    } label: {
                        Image(systemName: "forward.fill")
                            .font(.system(size: 15, weight: .bold))
                            .foregroundColor(theme.primaryText)
                            .frame(width: 34, height: 34)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, compactDocked ? 10 : 12)
            .padding(.vertical, compactDocked ? 7 : 9)

            if barThickness > 0 {
                DerbisDockProgressLine(
                    accent: theme.accent,
                    secondaryAccent: theme.secondaryAccent,
                    rail: theme.border.opacity(0.28),
                    thickness: barThickness
                )
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: theme.cardRadius, style: .continuous))
        .derbisCard(elevated: true)
        .shadow(color: theme.isPixelSkin ? .clear : Color.black.opacity(theme.isLightSkin ? 0.08 : 0.42), radius: 14, x: 0, y: 6)
        .offset(x: miniDragOffset)
        .simultaneousGesture(
            DragGesture(minimumDistance: 24)
                .onChanged { value in
                    let dx = value.translation.width
                    let dy = value.translation.height
                    if abs(dx) > abs(dy) {
                        miniDragOffset = dx * 0.28
                    }
                }
                .onEnded { value in
                    let dx = value.translation.width
                    let dy = value.translation.height
                    withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                        miniDragOffset = 0
                    }
                    if dy < -38 && abs(dy) > abs(dx) {
                        HapticsAndGesturesService.shared.playControlTap(style: .light)
                        showingFullPlayer = true
                        return
                    }
                    guard abs(dx) > abs(dy) else { return }
                    if dx < -50 {
                        HapticsAndGesturesService.shared.playControlTap(style: .medium)
                        player.skipNext()
                    } else if dx > 50 {
                        HapticsAndGesturesService.shared.playControlTap(style: .medium)
                        player.skipPrevious()
                    }
                }
        )
    }

    private func miniBadge(label: String, color: Color) -> some View {
        Text(label)
            .font(.system(size: 8.5, weight: .black, design: .rounded))
            .foregroundColor(color)
            .padding(.horizontal, 5)
            .padding(.vertical, 1.5)
            .background(Capsule().fill(color.opacity(0.16)))
    }

    private var derbisPillNavigationDock: some View {
        HStack(spacing: 6) {
            ForEach(tabBarSpecs) { spec in
                DerbisPillDockButton(
                    spec: spec,
                    selected: spec.action == activeTabActionKey,
                    namespace: dockTabNamespace
                ) {
                    HapticsAndGesturesService.shared.playSelectionTick()
                    withAnimation(.spring(response: 0.32, dampingFraction: 0.80)) {
                        dispatchTabBarEntry(spec)
                    }
                }
            }
        }
        .padding(6)
        .derbisCard(elevated: false)
        .shadow(color: theme.isPixelSkin ? .clear : Color.black.opacity(theme.isLightSkin ? 0.07 : 0.48), radius: 16, x: 0, y: 8)
    }

    private var liquidGlassBottomChrome: some View {
        DerbisGlassContainer(spacing: 14) {
            if isTabBarMinimized, theme.tabBarMinimizesOnScroll, let current = player.currentTrack {
                HStack(spacing: 10) {
                    Menu {
                        ForEach(tabBarSpecs) { spec in
                            Button {
                                HapticsAndGesturesService.shared.playSelectionTick()
                                dispatchTabBarEntry(spec)
                            } label: {
                                Label(spec.title.isEmpty ? DerbisDockCatalog.defaultLabel(for: spec.action) : spec.title,
                                      systemImage: spec.symbol)
                            }
                        }
                    } label: {
                        Image(systemName: tabBarSpecs.first(where: { $0.action == activeTabActionKey })?.symbol ?? activeTab.icon)
                            .font(.system(size: 18, weight: .bold))
                            .foregroundColor(theme.accent)
                            .derbisGlassCircle(size: 48)
                    }

                    liquidGlassMiniPlayer(track: current, compactDocked: true)

                    Button {
                        HapticsAndGesturesService.shared.playSelectionTick()
                        withAnimation(.spring(response: 0.36, dampingFraction: 0.82)) {
                            isTabBarMinimized = false
                        }
                    } label: {
                        Image(systemName: "chevron.up")
                            .font(.system(size: 16, weight: .bold))
                            .foregroundColor(.white)
                            .derbisGlassCircle(size: 48)
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 14)
                .padding(.bottom, 6)
                .transition(.move(edge: .bottom).combined(with: .opacity))
            } else {
                VStack(spacing: 8) {
                    if let current = player.currentTrack {
                        liquidGlassMiniPlayer(track: current, compactDocked: false)
                            .padding(.horizontal, 12)
                            .transition(.move(edge: .bottom).combined(with: .opacity))
                    }

                    liquidGlassTabBar
                        .padding(.horizontal, 12)
                        .padding(.bottom, 2)
                }
            }
        }
    }

    private func liquidGlassMiniPlayer(track: Track, compactDocked: Bool) -> some View {
        let barThickness = CGFloat(theme.miniPlayerProgressThickness)
        let cardRadius: CGFloat = 24

        return ZStack(alignment: .bottom) {
            HStack(spacing: compactDocked ? 9 : 12) {
                Button {
                    HapticsAndGesturesService.shared.playControlTap(style: .light)
                    showingFullPlayer = true
                } label: {
                    HStack(spacing: compactDocked ? 9 : 12) {
                        TrackArtworkView(
                            url: track.displayArtworkURL,
                            size: compactDocked ? 36 : 44,
                            cornerRadius: compactDocked ? 8 : 10
                        )

                        VStack(alignment: .leading, spacing: 2) {
                            Text(track.title)
                                .font(theme.font(size: compactDocked ? 13 : 14.5, weight: .bold))
                                .foregroundColor(.white)
                                .lineLimit(1)

                            HStack(spacing: 5) {
                                if jam.isActive {
                                    miniBadge(label: "JAM · \(max(1, jam.participantCount))", color: .green)
                                } else if player.endlessListeningEnabled && player.radioAutoTrackIds.contains(track.id) {
                                    miniBadge(label: "RADIO", color: theme.accent)
                                }

                                Text(track.artist)
                                    .font(theme.font(size: compactDocked ? 11 : 12))
                                    .foregroundColor(Color.white.opacity(0.68))
                                    .lineLimit(1)
                            }
                        }
                        Spacer(minLength: 2)
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)

                if player.isLoading {
                    ProgressView()
                        .tint(theme.accent)
                        .frame(width: 34, height: 34)
                } else {
                    Button {
                        HapticsAndGesturesService.shared.playControlTap(style: .medium)
                        player.togglePlayPause()
                    } label: {
                        Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                            .font(.system(size: compactDocked ? 15 : 17, weight: .bold))
                            .foregroundColor(.white)
                            .frame(width: compactDocked ? 32 : 36, height: compactDocked ? 32 : 36)
                            .background(Circle().fill(Color.white.opacity(0.11)))
                    }
                    .buttonStyle(.plain)
                }

                if !compactDocked {
                    Button {
                        HapticsAndGesturesService.shared.playControlTap(style: .light)
                        player.skipNext()
                    } label: {
                        Image(systemName: "forward.fill")
                            .font(.system(size: 15, weight: .bold))
                            .foregroundColor(.white.opacity(0.92))
                            .frame(width: 34, height: 34)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, compactDocked ? 10 : 12)
            .padding(.top, compactDocked ? 6 : 9)
            .padding(.bottom, compactDocked ? (barThickness > 0 ? 9 : 6) : (barThickness > 0 ? 12 : 9))

            if barThickness > 0 {
                MiniPlayerGlassProgressLine(barThickness: barThickness, accent: theme.accent)
            }
        }
        .offset(x: miniDragOffset)
        .derbisGlassPanel(
            cornerRadius: cardRadius,
            tint: player.ambientPrimary.opacity(0.25),
            interactive: true
        )
        .simultaneousGesture(
            DragGesture(minimumDistance: 28)
                .onChanged { value in
                    guard abs(value.translation.width) > abs(value.translation.height) else { return }
                    miniDragOffset = value.translation.width * 0.25
                }
                .onEnded { value in
                    withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                        miniDragOffset = 0
                    }
                    guard abs(value.translation.width) > abs(value.translation.height) else { return }
                    if value.translation.width < -52 {
                        HapticsAndGesturesService.shared.playControlTap(style: .medium)
                        player.skipNext()
                    } else if value.translation.width > 52 {
                        HapticsAndGesturesService.shared.playControlTap(style: .medium)
                        player.skipPrevious()
                    }
                }
        )
    }

    /// Stable selection key for the builtin tab the user is on; shortcuts never hold selection.
    private var activeTabActionKey: String {
        switch activeTab {
        case .home: return DerbisDockCatalog.home
        case .search: return DerbisDockCatalog.explore
        case .library: return DerbisDockCatalog.library
        case .settings: return DerbisDockCatalog.settings
        }
    }

    /// Resolved dock entries straight from the persisted tab bar config.
    /// Icons-only mode (and the legacy "hide tab labels" toggle) blanks the labels.
    private var tabBarSpecs: [DerbisTabBarItemSpec] {
        let config = theme.tabBarConfig
        let iconsOnly = config.mode == .iconsOnly || theme.hideTabLabels
        return config.enabledItems().enumerated().map { index, item in
            let customLabel = item.label?.trimmingCharacters(in: .whitespaces)
            let resolvedLabel = (customLabel?.isEmpty == false) ? customLabel! : DerbisDockCatalog.defaultLabel(for: item.action)
            let iconId = item.icon ?? DerbisDockCatalog.defaultIcon(for: item.action)
            return DerbisTabBarItemSpec(
                id: index,
                action: item.action,
                title: iconsOnly ? "" : resolvedLabel,
                symbol: DerbisDockIcons.symbol(for: iconId),
                iconID: iconId
            )
        }
    }

    /// Dispatch a tapped slot: builtins switch tabs; shortcuts fire real app actions.
    private func dispatchTabBarEntry(_ spec: DerbisTabBarItemSpec) {
        dispatchNonce += 1
        switch spec.action {
        case DerbisDockCatalog.home:
            activeTab = .home
        case DerbisDockCatalog.explore:
            activeTab = .search
        case DerbisDockCatalog.library:
            activeTab = .library
        case DerbisDockCatalog.settings:
            activeTab = .settings
        case DerbisDockCatalog.playlists:
            activeTab = .library
            TabBarCommandCenter.shared.requestLibrarySection(.playlists)
        case DerbisDockCatalog.favorites:
            activeTab = .library
            TabBarCommandCenter.shared.requestLibrarySection(.liked)
        case DerbisDockCatalog.downloads:
            activeTab = .library
            TabBarCommandCenter.shared.requestLibrarySection(.offline)
        case DerbisDockCatalog.stats:
            activeTab = .library
            TabBarCommandCenter.shared.requestLibrarySection(.stats)
        case DerbisDockCatalog.local:
            activeTab = .library
            TabBarCommandCenter.shared.requestLibrarySection(.local)
        case DerbisDockCatalog.jam:
            HapticsAndGesturesService.shared.playControlTap(style: .medium)
            showingJamSheetFromRoot = true
        case DerbisDockCatalog.nowPlaying:
            HapticsAndGesturesService.shared.playControlTap(style: .medium)
            showingFullPlayer = true
        default:
            break
        }
    }

    private var selectedTabIndexBinding: Binding<Int?> {
        Binding<Int?>(
            get: {
                _ = dispatchNonce
                return tabBarSpecs.firstIndex { $0.action == activeTabActionKey }
            },
            set: { newValue in
                guard let idx = newValue, tabBarSpecs.indices.contains(idx) else { return }
                dispatchTabBarEntry(tabBarSpecs[idx])
            }
        )
    }

    private var liquidGlassTabBar: some View {
        HStack(spacing: 8) {
            DerbisLiquidGlassTabBar(
                items: tabBarSpecs,
                selectedId: selectedTabIndexBinding,
                onLongPressFirstItem: {
                    HapticsAndGesturesService.shared.playControlTap(style: .medium)
                    activeTab = .settings
                }
            )

            if theme.tabBarMinimizesOnScroll, player.currentTrack != nil {
                Button {
                    HapticsAndGesturesService.shared.playSelectionTick()
                    withAnimation(.spring(response: 0.36, dampingFraction: 0.82)) {
                        isTabBarMinimized = true
                    }
                } label: {
                    Image(systemName: "arrow.down.right.and.arrow.up.left")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundColor(.white.opacity(0.88))
                        .derbisGlassCircle(size: 48, interactive: true)
                }
                .buttonStyle(.plain)
            }
        }
    }
}

private struct MiniPlayerGlassProgressLine: View {
    @ObservedObject private var clock = PlaybackClock.shared
    let barThickness: CGFloat
    let accent: Color

    var body: some View {
        let progress = clock.duration > 0 ? min(1.0, max(0.0, clock.currentTime / clock.duration)) : 0
        GeometryReader { geo in
            let inset: CGFloat = 14
            let usableWidth = max(0, geo.size.width - inset * 2)
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(Color.white.opacity(0.20))
                    .frame(width: usableWidth, height: barThickness)
                Capsule()
                    .fill(accent)
                    .frame(width: usableWidth * progress, height: barThickness)
            }
            .padding(.horizontal, inset)
            .frame(maxHeight: .infinity, alignment: .bottom)
            .padding(.bottom, 3.5)
        }
        .frame(height: barThickness + 6)
        .allowsHitTesting(false)
    }
}

private struct DerbisDockProgressLine: View {
    @ObservedObject private var clock = PlaybackClock.shared
    let accent: Color
    let secondaryAccent: Color
    let rail: Color
    let thickness: CGFloat

    var body: some View {
        let progress = clock.duration > 0 ? min(1.0, max(0.0, clock.currentTime / clock.duration)) : 0
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Rectangle()
                    .fill(rail)
                Rectangle()
                    .fill(
                        LinearGradient(
                            colors: [accent, secondaryAccent],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .frame(width: geo.size.width * progress)
            }
        }
        .frame(height: thickness)
    }
}
/// One tab in the classic pill dock. Owns its own replay counter so the mock's
/// per-glyph keyframes play on selection flip and again on same-tab re-tap.
private struct DerbisPillDockButton: View {
    @EnvironmentObject private var theme: ThemeManager
    let spec: DerbisTabBarItemSpec
    let selected: Bool
    let namespace: Namespace.ID
    let onActivate: () -> Void

    @State private var tapCount = 0

    private var showsTitle: Bool {
        !spec.title.isEmpty && (selected || !theme.isPixelSkin)
    }

    var body: some View {
        Button {
            if selected { tapCount += 1 }
            onActivate()
        } label: {
            HStack(spacing: 6) {
                Image(systemName: spec.symbol)
                    .font(.system(size: theme.hideTabLabels ? 18 : 15.5, weight: selected ? .bold : .semibold))
                    .derbisGlyphMotion(iconID: spec.iconID, trigger: tapCount)
                    .onChange(of: selected) { newValue in if newValue { tapCount += 1 } }

                if showsTitle {
                    Text(spec.title)
                        .font(theme.font(size: 11.5, weight: selected ? .bold : .semibold))
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                }
            }
            .foregroundColor(selected ? (theme.isPixelSkin ? .white : theme.accent) : theme.secondaryText)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 11)
            .background(
                ZStack {
                    if selected {
                        if theme.isPixelSkin {
                            Rectangle()
                                .fill(theme.accent)
                                .overlay(Rectangle().stroke(theme.border, lineWidth: 2))
                                .matchedGeometryEffect(id: "derbisDockActivePill", in: namespace)
                        } else {
                            Capsule()
                                .fill(
                                    LinearGradient(
                                        colors: [theme.accent.opacity(0.20), theme.secondaryAccent.opacity(0.14)],
                                        startPoint: .topLeading,
                                        endPoint: .bottomTrailing
                                    )
                                )
                                .overlay(Capsule().stroke(theme.accent.opacity(0.36), lineWidth: 0.9))
                                .matchedGeometryEffect(id: "derbisDockActivePill", in: namespace)
                        }
                    }
                }
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .derbisAppearPop()
    }
}

struct DerbisLiquidGlassOnboardingView: View {
    let onComplete: () -> Void

    @EnvironmentObject private var theme: ThemeManager
    @State private var step: Int = 0
    @State private var isDarkAppearance: Bool = true
    @State private var selectedRegion: String = "Philippines"
    @State private var profileName: String = ""
    @State private var selectedAvatarIndex: Int = 0

    private let regions = ["Philippines", "United States", "Japan", "United Kingdom", "South Korea", "Global"]
    private let avatars: [(symbol: String, label: String)] = [
        ("person.crop.circle.fill", "Listener"),
        ("cat.fill", "Cat"),
        ("dog.fill", "Dog"),
        ("bird.fill", "Bird"),
        ("hare.fill", "Rabbit"),
        ("tortoise.fill", "Turtle"),
        ("pawprint.fill", "Fox"),
        ("headphones.circle.fill", "DJ")
    ]

    var body: some View {
        let fg: Color = isDarkAppearance ? .white : .black
        let bg: Color = isDarkAppearance ? .black : .white
        let glassFill: Color = isDarkAppearance ? Color.white.opacity(0.10) : Color.black.opacity(0.06)
        let glassRim: Color = isDarkAppearance ? Color.white.opacity(0.28) : Color.black.opacity(0.18)

        ZStack {
            bg.ignoresSafeArea()

            VStack(spacing: 24) {
                HStack(spacing: 6) {
                    ForEach(0..<5, id: \.self) { idx in
                        Capsule()
                            .fill(idx <= step ? fg : fg.opacity(0.22))
                            .frame(height: 4)
                    }
                }
                .padding(.top, 16)

                Spacer(minLength: 10)

                switch step {
                case 0:
                    VStack(spacing: 14) {
                        Text("DERBIS")
                            .font(.system(size: 38, weight: .black, design: .rounded))
                            .tracking(4)
                            .foregroundColor(fg)
                        Text("Hi-Res streaming, synced lyrics & studio decks.")
                            .font(.system(size: 16, weight: .medium))
                            .foregroundColor(fg.opacity(0.70))
                            .multilineTextAlignment(.center)
                    }
                case 1:
                    VStack(alignment: .leading, spacing: 14) {
                        Text("Choose your region")
                            .font(.system(size: 26, weight: .bold))
                            .foregroundColor(fg)
                        Text("Keeps charts local while preserving English UI.")
                            .font(.system(size: 13.5))
                            .foregroundColor(fg.opacity(0.65))
                        ForEach(regions, id: \.self) { region in
                            Button { selectedRegion = region } label: {
                                HStack {
                                    Text(region)
                                        .font(.system(size: 15, weight: .semibold))
                                        .foregroundColor(fg)
                                    Spacer()
                                    if selectedRegion == region {
                                        Image(systemName: "checkmark.circle.fill").foregroundColor(fg)
                                    }
                                }
                                .padding(.horizontal, 16)
                                .padding(.vertical, 12)
                                .background(glassFill, in: RoundedRectangle(cornerRadius: 14))
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(selectedRegion == region ? fg : glassRim, lineWidth: 1))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                case 2:
                    VStack(spacing: 16) {
                        Text("Appearance")
                            .font(.system(size: 26, weight: .bold))
                            .foregroundColor(fg)
                        HStack(spacing: 12) {
                            appearancePill(title: "Dark", selected: isDarkAppearance, fg: fg, glassFill: glassFill, glassRim: glassRim) {
                                isDarkAppearance = true
                            }
                            appearancePill(title: "Light", selected: !isDarkAppearance, fg: fg, glassFill: glassFill, glassRim: glassRim) {
                                isDarkAppearance = false
                            }
                        }
                    }
                case 3:
                    VStack(spacing: 16) {
                        Text("Your profile")
                            .font(.system(size: 26, weight: .bold))
                            .foregroundColor(fg)
                        TextField("Display name", text: $profileName)
                            .font(.system(size: 16, weight: .medium))
                            .foregroundColor(fg)
                            .padding(.horizontal, 14)
                            .padding(.vertical, 12)
                            .background(glassFill, in: RoundedRectangle(cornerRadius: 14))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(glassRim, lineWidth: 1))

                        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 4), spacing: 10) {
                            ForEach(Array(avatars.enumerated()), id: \.offset) { idx, item in
                                Button { selectedAvatarIndex = idx } label: {
                                    VStack(spacing: 5) {
                                        Image(systemName: item.symbol)
                                            .font(.system(size: 22))
                                            .foregroundColor(fg)
                                        Text(item.label)
                                            .font(.system(size: 10.5, weight: .semibold))
                                            .foregroundColor(fg.opacity(0.8))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 12)
                                    .background(glassFill, in: RoundedRectangle(cornerRadius: 14))
                                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(selectedAvatarIndex == idx ? fg : glassRim, lineWidth: selectedAvatarIndex == idx ? 1.6 : 0.8))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                default:
                    VStack(spacing: 14) {
                        Image(systemName: "waveform.circle.fill")
                            .font(.system(size: 56))
                            .foregroundColor(fg)
                        Text("Ready to listen")
                            .font(.system(size: 28, weight: .bold))
                            .foregroundColor(fg)
                        Text("Uncapped Hi-Res FLAC, unlocked Dolby Atmos & custom skins are active.")
                            .font(.system(size: 14.5))
                            .foregroundColor(fg.opacity(0.68))
                            .multilineTextAlignment(.center)
                    }
                }

                Spacer(minLength: 10)

                VStack(spacing: 10) {
                    Button {
                        if step < 4 {
                            withAnimation(.easeInOut(duration: 0.22)) { step += 1 }
                        } else {
                            UserDefaults.standard.set(selectedRegion, forKey: "derbis.region")
                            UserDefaults.standard.set(selectedAvatarIndex, forKey: "derbis.avatarIndex")
                            if !profileName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                UserDefaults.standard.set(profileName, forKey: "derbis.profileName")
                            }
                            onComplete()
                        }
                    } label: {
                        Text(step < 4 ? "Continue" : "Start Listening")
                            .font(.system(size: 16, weight: .bold))
                            .foregroundColor(fg)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 15)
                            .background(.ultraThinMaterial, in: Capsule())
                            .overlay(Capsule().stroke(glassRim, lineWidth: 1))
                    }
                    .buttonStyle(.plain)

                    Button(action: onComplete) {
                        Text("Skip")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundColor(fg.opacity(0.65))
                            .padding(.vertical, 6)
                    }
                    .buttonStyle(.plain)
                }
                .padding(.bottom, 12)
            }
            .padding(.horizontal, 24)
        }
    }

    private func appearancePill(
        title: String,
        selected: Bool,
        fg: Color,
        glassFill: Color,
        glassRim: Color,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 16, weight: .bold))
                .foregroundColor(fg)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 22)
                .background(glassFill, in: RoundedRectangle(cornerRadius: 16))
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(selected ? fg : glassRim, lineWidth: selected ? 1.8 : 0.8))
        }
        .buttonStyle(.plain)
    }
}
