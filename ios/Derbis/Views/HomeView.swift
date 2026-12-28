import SwiftUI

/// The Home screen built strictly to specification.
///
/// Structure:
/// 1. Fixed Status Bar Background matching page (content never shows through clock)
/// 2. Top Bar: Left blue music note icon (#377AFF) ~34 tall, right outline gear inside very light 70x45 pill (margin 16), then "Home" 32 bold
/// 3. All 14 content sections in exact order
/// 4. Bottom clearance: last section scrolls fully above mini player and tab bar
/// 5. Floating mini player (art, title, artist, pause, next, no progress bar)
/// 6. Floating tab bar (Home, Playlists, Library, Search; active tab HAS light grey pill and is blue)
struct HomeView: View {
    @Environment(\.colorScheme) private var colorScheme
    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var theme: ThemeManager

    var showsOverlayChrome: Bool = true
    var scrollToSectionId: Int? = nil
    var onTabSelected: ((Int) -> Void)? = nil
    var onSettingsTap: (() -> Void)? = nil

    @State private var selectedTab: Int = 0
    @State private var sections: [HomeSectionSpec] = []

    var body: some View {
        NavigationStack {
            ZStack(alignment: .bottom) {
                // Adaptive surface background
                HomeColorTokens.surface(for: colorScheme)
                    .ignoresSafeArea()

                // Content sections, vertical scroll
                ScrollViewReader { scrollProxy in
                    ScrollView(showsIndicators: false) {
                        VStack(alignment: .leading, spacing: 0) {
                            // Top Bar: Blue music note, settings gear pill (70x45), "Home" 32 bold
                            HomeTopBar(onSettingsTap: onSettingsTap)
                                .id("home-top-bar")

                            // All 14 sections in exact order
                            ForEach(sections) { spec in
                                HomeSectionRow(spec: spec)
                                    .id(spec.id)
                            }

                            // Bottom clearance: last section must scroll fully above mini player and tab bar
                            Spacer(minLength: showsOverlayChrome ? 180 : 90)
                        }
                        .padding(.horizontal, 16) // Side margin 16
                    }
                    .task {
                        if let target = scrollToSectionId {
                            try? await Task.sleep(nanoseconds: 350_000_000)
                            withAnimation(nil) {
                                scrollProxy.scrollTo(target, anchor: .top)
                            }
                        }
                    }
                }

                // Fixed status bar background matching the page, so content never shows through the clock
                VStack(spacing: 0) {
                    HomeColorTokens.surface(for: colorScheme)
                        .frame(height: 52)
                        .frame(maxWidth: .infinity)
                        .ignoresSafeArea(edges: .top)
                    Spacer()
                }
                .allowsHitTesting(false)

                // Floating mini player & Bottom navigation
                if showsOverlayChrome {
                    VStack(spacing: 0) {
                        HomeMiniPlayer()
                        HomeBottomNavBar(selectedTab: Binding(
                            get: { selectedTab },
                            set: { newValue in
                                selectedTab = newValue
                                onTabSelected?(newValue)
                            }
                        ))
                    }
                }
            }
            .navigationBarTitleDisplayMode(.inline)
            .toolbar(.hidden, for: .navigationBar)
            .onAppear {
                if sections.isEmpty {
                    sections = HomePlaceholderData.buildAllSections()
                }
            }
        }
    }
}
