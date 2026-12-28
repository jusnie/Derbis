import SwiftUI

// MARK: - Explicit Badge
/// Spec: Explicit songs get a small "E" badge before the title.
struct HomeExplicitBadge: View {
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        Text("E")
            .font(.system(size: 8.5, weight: .bold))
            .foregroundColor(HomeColorTokens.onSurfaceVariant(for: colorScheme))
            .frame(width: 14, height: 14)
            .background(
                RoundedRectangle(cornerRadius: 2.5, style: .continuous)
                    .fill(HomeColorTokens.onSurfaceVariant(for: colorScheme).opacity(0.18))
            )
    }
}

// MARK: - Liquid Glass Modifiers
/// Spec:
/// - iOS 26+: .glassEffect(.clear.interactive(), in: Circle or Capsule).
/// - Older iOS: .ultraThinMaterial with a thin white 25% border.
/// - No solid fills. White icons on images, primary color for the gear. Tap area at least 44x44 where tappable.
struct HomeLiquidGlassCircle: ViewModifier {
    var isInteractive: Bool = false
    let size: CGFloat

    func body(content: Content) -> some View {
        #if canImport(LiquidGlass)
        if #available(iOS 26.0, *) {
            content
                .frame(width: size, height: size)
                .glassEffect(.clear.interactive(isInteractive), in: Circle())
                .contentShape(Circle())
        } else {
            fallbackGlass(content: content)
        }
        #else
        fallbackGlass(content: content)
        #endif
    }

    @ViewBuilder
    private func fallbackGlass(content: Content) -> some View {
        content
            .frame(width: size, height: size)
            .background(.ultraThinMaterial, in: Circle())
            .overlay(
                Circle()
                    .strokeBorder(Color.white.opacity(0.25), lineWidth: 1)
            )
            .contentShape(Circle())
    }
}

struct HomeLiquidGlassCapsule: ViewModifier {
    var isInteractive: Bool = true
    let width: CGFloat
    let height: CGFloat

    func body(content: Content) -> some View {
        #if canImport(LiquidGlass)
        if #available(iOS 26.0, *) {
            content
                .frame(width: width, height: height)
                .glassEffect(.clear.interactive(isInteractive), in: Capsule())
                .contentShape(Capsule())
        } else {
            fallbackGlass(content: content)
        }
        #else
        fallbackGlass(content: content)
        #endif
    }

    @ViewBuilder
    private func fallbackGlass(content: Content) -> some View {
        content
            .frame(width: width, height: height)
            .background(.ultraThinMaterial, in: Capsule())
            .overlay(
                Capsule()
                    .strokeBorder(Color.white.opacity(0.25), lineWidth: 1)
            )
            .contentShape(Capsule())
    }
}

// MARK: - App Top Bar
/// Spec:
/// - Left: Replace the blue music note at the top left with attached PNG "AppLogo", 43pt high, scaledToFit, .renderingMode(.original).
/// - Right: outline "gearshape", inside liquid glass pill about 70x45, right margin 16. Tap area at least 44x44. Primary color for gear.
/// - Large Title: "Home", 32 bold.
struct HomeTopBar: View {
    @Environment(\.colorScheme) private var colorScheme
    var onSettingsTap: (() -> Void)? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            // Icon + Settings Row
            HStack {
                // Left: AppLogo PNG, 43pt high, scaledToFit, .renderingMode(.original)
                if let uiImg = UIImage(named: "AppLogo") ?? HomeArtFixture.image(named: "AppLogo") {
                    Image(uiImage: uiImg)
                        .renderingMode(.original)
                        .resizable()
                        .scaledToFit()
                        .frame(height: 43)
                } else {
                    Image("AppLogo")
                        .renderingMode(.original)
                        .resizable()
                        .scaledToFit()
                        .frame(height: 43)
                }

                Spacer()

                // Right: outline gearshape, inside liquid glass capsule (70x45), primary color, margin 16
                Button {
                    onSettingsTap?()
                } label: {
                    Image(systemName: "gearshape")
                        .font(.system(size: 20, weight: .regular))
                        .foregroundColor(.primary)
                        .modifier(HomeLiquidGlassCapsule(isInteractive: true, width: 70, height: 45))
                }
                .buttonStyle(.plain)
            }
            .padding(.top, 4)

            // Large Title: "Home", 32 bold
            Text("Home")
                .font(.system(size: 32, weight: .bold))
                .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.bottom, 10)
    }
}

// MARK: - Section Header
/// Section headers stay as they are (22px, bold for Unfinished Business, semibold for others).
struct HomeSectionHeader: View {
    let spec: HomeSectionSpec
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(spec.title)
                .font(.system(size: 22, weight: spec.isTitleBold ? .bold : .semibold))
                .tracking(-0.88)
                .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))
                .lineLimit(1)

            if let subtitle = spec.subtitle {
                Text(subtitle)
                    .font(.system(size: 15, weight: .regular))
                    .tracking(-0.5)
                    .foregroundColor(HomeColorTokens.onSurfaceVariant(for: colorScheme))
                    .lineLimit(1)
            }
        }
        .padding(.vertical, 8)
        .padding(.bottom, 2)
    }
}

// MARK: - Placeholder Artwork View
struct HomePlaceholderArtView: View {
    let colors: [Color]
    let symbol: String
    var isCircular: Bool = false

    var body: some View {
        ZStack {
            LinearGradient(
                colors: colors.count >= 2 ? colors : [Color.gray, Color.black],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            if symbol == "heart.fill" {
                // Concentric circles for Favorites playlist (matching target UI Image 4 & 7)
                Circle()
                    .fill(Color.white.opacity(0.12))
                    .scaleEffect(0.85)
                Circle()
                    .fill(Color.white.opacity(0.18))
                    .scaleEffect(0.65)
                Circle()
                    .fill(Color.white.opacity(0.25))
                    .scaleEffect(0.45)
                Circle()
                    .fill(Color.white.opacity(0.35))
                    .scaleEffect(0.28)
                Image(systemName: "heart.fill")
                    .font(.system(size: 32, weight: .bold))
                    .foregroundColor(.white)
            } else if !symbol.isEmpty {
                Image(systemName: symbol)
                    .font(.system(size: 30, weight: .medium))
                    .foregroundColor(.white.opacity(0.85))
            }
        }
        .clipShape(isCircular ? AnyShape(Circle()) : AnyShape(RoundedRectangle(cornerRadius: 4, style: .continuous)))
    }
}

// Helper AnyShape wrapper
struct AnyShape: Shape {
    private let _path: (CGRect) -> Path

    init<S: Shape>(_ shape: S) {
        _path = { rect in
            shape.path(in: rect)
        }
    }

    func path(in rect: CGRect) -> Path {
        _path(rect)
    }
}

// MARK: - Base Artwork Loader Helper
struct HomeCardArtBase: View {
    let item: HomeMediaItem
    let width: CGFloat
    let height: CGFloat
    let isCircular: Bool
    var showCenterSymbol: Bool = true
    var useArtistImage: Bool = false

    var body: some View {
        let nameToLoad = useArtistImage ? (item.artistImageName ?? item.imageName) : (item.imageName ?? item.artistImageName)
        let uiImage = nameToLoad.flatMap { HomeArtFixture.image(named: $0) }

        Group {
            if let img = uiImage {
                Image(uiImage: img)
                    .resizable()
                    .aspectRatio(contentMode: .fill)
                    .frame(width: width, height: height)
                    .clipped()
            } else {
                HomePlaceholderArtView(
                    colors: item.gradientColors,
                    symbol: showCenterSymbol ? item.symbol : "",
                    isCircular: isCircular
                )
                .frame(width: width, height: height)
            }
        }
    }
}

// MARK: - Progressive Glass Card Art
/// Spec:
/// - One shared component: a blurred copy of the image (radius 20, opaque), clipped to the card.
/// - Vertical mask: clear until 65% height, ramping smoothly to solid at the bottom. No hard line or visible sharp edge.
/// - Tint inside the mask: light mode white 0 to 55% with black text; dark mode black 0 to 55% with white text.
struct HomeProgressiveGlassArtView: View {
    let item: HomeMediaItem
    let width: CGFloat
    let height: CGFloat
    let cornerRadius: CGFloat
    var useArtistImage: Bool = false
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let nameToLoad = useArtistImage ? (item.artistImageName ?? item.imageName) : (item.imageName ?? item.artistImageName)
        let uiImage = nameToLoad.flatMap { HomeArtFixture.image(named: $0) }

        ZStack {
            // Layer 1: Base sharp image
            if let img = uiImage {
                Image(uiImage: img)
                    .resizable()
                    .aspectRatio(contentMode: .fill)
                    .frame(width: width, height: height)
                    .clipped()
            } else {
                HomePlaceholderArtView(
                    colors: item.gradientColors,
                    symbol: item.symbol,
                    isCircular: false
                )
                .frame(width: width, height: height)
            }

            // Layer 2: Progressive Frosted Glass Material Blur (authentic liquid glass blur)
            Rectangle()
                .fill(.ultraThinMaterial)
                .mask(
                    LinearGradient(
                        stops: [
                            .init(color: .clear, location: 0.0),
                            .init(color: .clear, location: 0.52),
                            .init(color: .black.opacity(0.5), location: 0.72),
                            .init(color: .black, location: 1.0)
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )

            // Layer 3: Blurred copy of image (radius 22) for vibrant color diffusion through the glass
            Group {
                if let img = uiImage {
                    Image(uiImage: img)
                        .resizable()
                        .aspectRatio(contentMode: .fill)
                        .frame(width: width, height: height)
                        .clipped()
                        .blur(radius: 22)
                } else {
                    HomePlaceholderArtView(
                        colors: item.gradientColors,
                        symbol: "",
                        isCircular: false
                    )
                    .frame(width: width, height: height)
                    .blur(radius: 22)
                }
            }
            .mask(
                LinearGradient(
                    stops: [
                        .init(color: .clear, location: 0.0),
                        .init(color: .clear, location: 0.58),
                        .init(color: .black, location: 1.0)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
            )

            // Layer 4: Subtle translucent liquid glass depth scrim (instead of flat opaque gradient)
            LinearGradient(
                stops: [
                    .init(color: .clear, location: 0.0),
                    .init(color: .clear, location: 0.62),
                    .init(color: (colorScheme == .dark ? Color.black.opacity(0.32) : Color.white.opacity(0.18)), location: 1.0)
                ],
                startPoint: .top,
                endPoint: .bottom
            )
        }
        .frame(width: width, height: height)
        .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }
}

// MARK: - Individual Card View
/// Spec:
/// - Made by You: 255x340, radius 4. Progressive glass blur fade. Bottom-left labels (8pt inset): "Smart playlist" (grey 13) and name (regular 15, black light / white dark). Top-right liquid glass badge (28pt) with white music note.
/// - Artist Spotlight: 255x340, radius 4. Uses artistImage field (fictional artist portrait). Name centered ~18pt above bottom (regular 15/16). Top-left liquid glass badge (28pt) with white down arrow.
/// - New Releases: 255x255, radius 4. Progressive glass blur fade. Centered album title (regular 15) and artist (grey 13 regular) at bottom.
/// - Unfinished Business: only play button bottom left on art (44x44 liquid glass circle, white play icon). Artist name as subtitle.
/// - Card title 15 regular, subtitle 13 regular grey.
struct HomeCardView: View {
    let item: HomeMediaItem
    let width: CGFloat
    let height: CGFloat
    let labelsOnArt: Bool
    var hasPlayButtonOnArt: Bool = false
    var isCenteredText: Bool = false
    var isCircularArt: Bool = false
    var hasNoSubtitle: Bool = false
    var isArtistSection: Bool = false
    var onPlayTap: (() -> Void)? = nil

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        VStack(alignment: isCenteredText ? .center : .leading, spacing: 6) {
            // Artwork Container
            ZStack(alignment: .bottomLeading) {
                if labelsOnArt {
                    // Shared progressive glass blur component
                    HomeProgressiveGlassArtView(
                        item: item,
                        width: width,
                        height: height,
                        cornerRadius: 4,
                        useArtistImage: isArtistSection
                    )

                    // Labels on Artwork
                    if isCenteredText {
                        // Section 8 (Artist Spotlight) or Section 11 (New Releases)
                        VStack(spacing: 2) {
                            if !item.subtitle.isEmpty {
                                Text(item.title)
                                    .font(.system(size: 15, weight: .regular))
                                    .foregroundColor(colorScheme == .dark ? Color.white : Color.black)
                                    .lineLimit(1)
                                Text(item.subtitle)
                                    .font(.system(size: 13, weight: .regular))
                                    .foregroundColor(colorScheme == .dark ? Color.white.opacity(0.7) : Color.black.opacity(0.7))
                                    .lineLimit(1)
                            } else {
                                // Artist Spotlight: Name centered about 18pt above bottom, regular weight
                                Text(item.title)
                                    .font(.system(size: 16, weight: .regular))
                                    .foregroundColor(colorScheme == .dark ? Color.white : Color.black)
                                    .lineLimit(1)
                                    .padding(.bottom, 18)
                            }
                        }
                        .frame(maxWidth: width - 24)
                        .frame(maxWidth: .infinity, alignment: .center)
                        .padding(.bottom, item.subtitle.isEmpty ? 0 : 12)
                    } else {
                        // Section 1 (Made by You): Bottom-left 8pt side inset
                        VStack(alignment: .leading, spacing: 2) {
                            Text(item.subtitle)
                                .font(.system(size: 13, weight: .regular))
                                .foregroundColor(colorScheme == .dark ? Color.white.opacity(0.7) : Color.black.opacity(0.7))
                                .lineLimit(1)

                            Text(item.title)
                                .font(.system(size: 15, weight: .regular))
                                .foregroundColor(colorScheme == .dark ? Color.white : Color.black)
                                .lineLimit(1)
                        }
                        .padding(.horizontal, 8) // 8pt side inset
                        .padding(.bottom, 10)
                    }
                } else {
                    // Standard Sharp Card Artwork
                    HomeCardArtBase(
                        item: item,
                        width: width,
                        height: height,
                        isCircular: isCircularArt,
                        showCenterSymbol: !hasPlayButtonOnArt,
                        useArtistImage: isArtistSection
                    )
                    .clipShape(isCircularArt ? AnyShape(Circle()) : AnyShape(RoundedRectangle(cornerRadius: 4, style: .continuous)))

                    // Section 5 (Unfinished Business): ONLY play button bottom-left on art.
                    // Liquid glass button: 44x44, white play icon, no solid fills
                    if hasPlayButtonOnArt {
                        Button {
                            onPlayTap?()
                        } label: {
                            Image(systemName: "play.fill")
                                .font(.system(size: 16, weight: .bold))
                                .foregroundColor(.white)
                                .offset(x: 1.5)
                                .modifier(HomeLiquidGlassCircle(isInteractive: true, size: 44))
                        }
                        .buttonStyle(.plain)
                        .padding(10)
                    }
                }

                // Top Badges
                // Section 1: Made by You top-right liquid glass badge with white music note
                if item.showRoundBadgeTopRight {
                    VStack {
                        HStack {
                            Spacer()
                            Image(systemName: "music.note")
                                .font(.system(size: 13, weight: .semibold))
                                .foregroundColor(.white)
                                .modifier(HomeLiquidGlassCircle(size: 28))
                                .padding(12)
                        }
                        Spacer()
                    }
                    .frame(width: width, height: height)
                }

                // Section 8: Artist Spotlight top-left liquid glass badge with white down arrow
                if item.showRoundBadgeTopLeft {
                    VStack {
                        HStack {
                            Image(systemName: "arrow.down")
                                .font(.system(size: 13, weight: .bold))
                                .foregroundColor(.white)
                                .modifier(HomeLiquidGlassCircle(size: 28))
                                .padding(12)
                            Spacer()
                        }
                        Spacer()
                    }
                    .frame(width: width, height: height)
                }
            }
            .frame(width: width, height: height)

            // Labels Below Artwork (When labelsOnArt == false)
            if !labelsOnArt {
                VStack(alignment: isCenteredText ? .center : .leading, spacing: 3) {
                    HStack(spacing: 4) {
                        if item.isExplicit {
                            HomeExplicitBadge()
                        }
                        Text(item.title)
                            .font(.system(size: isCircularArt ? 13 : 15, weight: .regular))
                            .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))
                            .lineLimit(1)
                    }

                    if !hasNoSubtitle && !item.subtitle.isEmpty {
                        Text(item.subtitle)
                            .font(.system(size: 13, weight: .regular))
                            .foregroundColor(HomeColorTokens.onSurfaceVariant(for: colorScheme))
                            .lineLimit(1)
                    }
                }
                .frame(width: width, alignment: isCenteredText ? .center : .leading)
            }
        }
    }
}

// MARK: - Song Row Component
/// Spec:
/// - 5 rows per column, row height 60, art 48x48 with 4 corner radius.
/// - Song title 16 regular.
/// - Subtitle "Artist • Year" 14 regular grey.
/// - Explicit badge: small "E" badge before the title.
/// - Right accessories: black/primary star, then "...".
/// - Next column peeking horizontally.
struct HomeSongRowView: View {
    let song: HomeSongItem
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        HStack(spacing: 12) {
            // Artwork 48x48, radius 4
            let uiImage = song.imageName.flatMap { HomeArtFixture.image(named: $0) }
            Group {
                if let img = uiImage {
                    Image(uiImage: img)
                        .resizable()
                        .aspectRatio(contentMode: .fill)
                        .frame(width: 48, height: 48)
                        .clipped()
                } else {
                    HomePlaceholderArtView(
                        colors: song.gradientColors,
                        symbol: song.symbol,
                        isCircular: false
                    )
                    .frame(width: 48, height: 48)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))

            // Title + "Artist • Year"
            VStack(alignment: .leading, spacing: 3) {
                HStack(spacing: 4) {
                    if song.isExplicit {
                        HomeExplicitBadge()
                    }
                    Text(song.title)
                        .font(.system(size: 16, weight: .regular))
                        .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))
                        .lineLimit(1)
                }

                Text(song.subtitleText)
                    .font(.system(size: 14, weight: .regular))
                    .foregroundColor(HomeColorTokens.onSurfaceVariant(for: colorScheme))
                    .lineLimit(1)
            }

            Spacer()

            // Trailing Accessories: star then "..."
            HStack(spacing: 18) {
                Image(systemName: "star")
                    .font(.system(size: 17, weight: .regular))
                    .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))

                Image(systemName: "ellipsis")
                    .font(.system(size: 17, weight: .regular))
                    .foregroundColor(HomeColorTokens.onSurfaceVariant(for: colorScheme))
            }
        }
        .frame(height: 60)
        .contentShape(Rectangle())
    }
}

// MARK: - Section Row (Horizontal Scroller)
struct HomeSectionRow: View {
    let spec: HomeSectionSpec
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HomeSectionHeader(spec: spec)

            if spec.isSongList {
                // Song list with 5 rows per column, peeking next column
                let columnWidth: CGFloat = 345
                let chunkedSongs = spec.songItems.chunked(into: 5)

                ScrollView(.horizontal, showsIndicators: false) {
                    LazyHStack(alignment: .top, spacing: 16) {
                        ForEach(0..<chunkedSongs.count, id: \.self) { chunkIndex in
                            VStack(spacing: 0) {
                                ForEach(chunkedSongs[chunkIndex]) { song in
                                    HomeSongRowView(song: song)
                                }
                            }
                            .frame(width: columnWidth)
                        }
                    }
                }
            } else if spec.rows == 2 {
                // 2-row horizontal grid (Albums You Love, Rediscover) - 107x107
                let gridRows = [
                    GridItem(.fixed(spec.artHeight + 46), spacing: 12),
                    GridItem(.fixed(spec.artHeight + 46), spacing: 12)
                ]

                ScrollView(.horizontal, showsIndicators: false) {
                    LazyHGrid(rows: gridRows, spacing: 14) {
                        ForEach(spec.mediaItems) { item in
                            HomeCardView(
                                item: item,
                                width: spec.artWidth,
                                height: spec.artHeight,
                                labelsOnArt: spec.labelsOnArt,
                                hasPlayButtonOnArt: spec.hasPlayButtonOnArt,
                                isCenteredText: spec.isCenteredText,
                                isCircularArt: spec.isCircularArt,
                                hasNoSubtitle: spec.hasNoSubtitle,
                                isArtistSection: spec.isArtistSection
                            )
                        }
                    }
                }
            } else {
                // 1-row horizontal scroller
                ScrollView(.horizontal, showsIndicators: false) {
                    LazyHStack(spacing: 14) {
                        ForEach(spec.mediaItems) { item in
                            HomeCardView(
                                item: item,
                                width: spec.artWidth,
                                height: spec.artHeight,
                                labelsOnArt: spec.labelsOnArt,
                                hasPlayButtonOnArt: spec.hasPlayButtonOnArt,
                                isCenteredText: spec.isCenteredText,
                                isCircularArt: spec.isCircularArt,
                                hasNoSubtitle: spec.hasNoSubtitle,
                                isArtistSection: spec.isArtistSection
                            )
                        }
                    }
                }
            }
        }
        .padding(.bottom, 24)
    }
}

// Array chunking helper
extension Array {
    func chunked(into size: Int) -> [[Element]] {
        stride(from: 0, to: count, by: size).map {
            Array(self[$0..<Swift.min($0 + size, count)])
        }
    }
}

// MARK: - Mini Player
struct HomeMiniPlayer: View {
    @Environment(\.colorScheme) private var colorScheme
    @State private var isPlaying: Bool = true

    var body: some View {
        HStack(spacing: 12) {
            // Album art with 4 corner radius
            let uiImage = HomeArtFixture.image(named: HomePlaceholderData.miniPlayerImageName)
            Group {
                if let img = uiImage {
                    Image(uiImage: img)
                        .resizable()
                        .aspectRatio(contentMode: .fill)
                        .frame(width: 44, height: 44)
                        .clipped()
                } else {
                    HomePlaceholderArtView(
                        colors: HomePlaceholderData.miniPlayerArtColors,
                        symbol: "music.note",
                        isCircular: false
                    )
                    .frame(width: 44, height: 44)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))

            // Song & Artist Info
            VStack(alignment: .leading, spacing: 2) {
                Text(HomePlaceholderData.miniPlayerTitle)
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))
                    .lineLimit(1)

                Text(HomePlaceholderData.miniPlayerArtist)
                    .font(.system(size: 12, weight: .regular))
                    .foregroundColor(HomeColorTokens.onSurfaceVariant(for: colorScheme))
                    .lineLimit(1)
            }

            Spacer()

            // Playback Controls
            HStack(spacing: 20) {
                Button {
                    isPlaying.toggle()
                } label: {
                    Image(systemName: isPlaying ? "pause.fill" : "play.fill")
                        .font(.system(size: 19, weight: .medium))
                        .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))
                }
                .buttonStyle(.plain)

                Button {
                    // Next track
                } label: {
                    Image(systemName: "forward.fill")
                        .font(.system(size: 19, weight: .medium))
                        .foregroundColor(HomeColorTokens.onSurface(for: colorScheme))
                }
                .buttonStyle(.plain)
            }
            .padding(.trailing, 4)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 8)
        .frame(height: 58)
        .background(
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(.ultraThinMaterial)
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(
                        colorScheme == .dark
                            ? Color(hex: 0x1C1C1E).opacity(0.48)
                            : Color.white.opacity(0.55)
                    )
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .strokeBorder(
                        LinearGradient(
                            colors: [
                                Color.white.opacity(colorScheme == .dark ? 0.32 : 0.65),
                                Color.white.opacity(colorScheme == .dark ? 0.08 : 0.18)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        ),
                        lineWidth: 0.8
                    )
            }
            .shadow(
                color: Color.black.opacity(colorScheme == .dark ? 0.40 : 0.08),
                radius: 12,
                y: 4
            )
        )
        .padding(.horizontal, 16)
        .padding(.bottom, 6)
    }
}

// MARK: - Bottom Navigation Bar with Interactive Glass Lens
struct HomeBottomNavBar: View {
    @Binding var selectedTab: Int
    @Environment(\.colorScheme) private var colorScheme

    private struct NavTabItem {
        let icon: String
        let title: String
    }

    private let tabs: [NavTabItem] = [
        NavTabItem(icon: "house.fill", title: "Home"),
        NavTabItem(icon: "music.note.list", title: "Playlists"),
        NavTabItem(icon: "folder.fill", title: "Library"),
        NavTabItem(icon: "magnifyingglass", title: "Search")
    ]

    @State private var isLensActive: Bool = false
    @State private var lensPositionX: CGFloat? = nil

    var body: some View {
        GeometryReader { proxy in
            let barWidth = proxy.size.width
            let contentWidth = barWidth - 16 // horizontal padding is 8 on each side
            let tabWidth = contentWidth / CGFloat(tabs.count)
            let defaultLensX = (CGFloat(selectedTab) + 0.5) * tabWidth
            let currentLensX = lensPositionX ?? defaultLensX

            ZStack(alignment: .leading) {
                // Sliding Optical Glass Lens
                glassLensView(tabWidth: tabWidth, currentLensX: currentLensX)

                // Tab items
                HStack(spacing: 0) {
                    ForEach(0..<tabs.count, id: \.self) { idx in
                        let tabCenterX = (CGFloat(idx) + 0.5) * tabWidth
                        let distance = abs(tabCenterX - currentLensX)
                        let proximity = max(0, 1.0 - (distance / (tabWidth * 1.15)))
                        let isSelected = selectedTab == idx
                        let tab = tabs[idx]

                        VStack(spacing: 4) {
                            Image(systemName: tab.icon)
                                .font(.system(size: 19, weight: isSelected ? .semibold : .medium))
                            Text(tab.title)
                                .font(.system(size: 10.5, weight: isSelected ? .semibold : .medium))
                        }
                        .foregroundColor(
                            isSelected || (isLensActive && proximity > 0.55)
                                ? Color(hex: 0x377AFF)
                                : HomeColorTokens.onSurfaceVariant(for: colorScheme)
                        )
                        .scaleEffect(1.0 + (isLensActive ? proximity * 0.22 : (isSelected ? 0.04 : 0.0)))
                        .offset(y: isLensActive ? -proximity * 3 : 0)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .contentShape(Rectangle())
                    }
                }
            }
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(
                // Liquid Frosted Glass Navigation Bar
                ZStack {
                    Capsule()
                        .fill(.ultraThinMaterial)
                    Capsule()
                        .fill(
                            colorScheme == .dark
                                ? Color(hex: 0x1C1C1E).opacity(0.48)
                                : Color.white.opacity(0.55)
                        )
                    Capsule()
                        .strokeBorder(
                            LinearGradient(
                                colors: [
                                    Color.white.opacity(colorScheme == .dark ? 0.35 : 0.72),
                                    Color.white.opacity(colorScheme == .dark ? 0.08 : 0.20)
                                ],
                                startPoint: .top,
                                endPoint: .bottom
                            ),
                            lineWidth: 0.8
                        )
                }
                .shadow(
                    color: Color.black.opacity(colorScheme == .dark ? 0.45 : 0.10),
                    radius: 16,
                    x: 0,
                    y: 6
                )
            )
            .clipShape(Capsule())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let rawX = value.location.x - 8
                        let clampedX = min(max(rawX, tabWidth * 0.5), contentWidth - tabWidth * 0.5)

                        if !isLensActive {
                            isLensActive = true
                            HapticsAndGesturesService.shared.playControlTap(style: .medium)
                        }

                        withAnimation(.interactiveSpring(response: 0.22, dampingFraction: 0.82)) {
                            lensPositionX = clampedX
                        }

                        let candidate = min(max(Int(clampedX / tabWidth), 0), tabs.count - 1)
                        if candidate != selectedTab {
                            selectedTab = candidate
                            HapticsAndGesturesService.shared.playSelectionTick()
                        }
                    }
                    .onEnded { value in
                        let rawX = value.location.x - 8
                        let clampedX = min(max(rawX, tabWidth * 0.5), contentWidth - tabWidth * 0.5)
                        let finalIndex = min(max(Int(clampedX / tabWidth), 0), tabs.count - 1)
                        selectedTab = finalIndex
                        HapticsAndGesturesService.shared.playControlTap(style: .light)

                        withAnimation(.spring(response: 0.34, dampingFraction: 0.74)) {
                            lensPositionX = (CGFloat(finalIndex) + 0.5) * tabWidth
                            isLensActive = false
                        }

                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) {
                            if !isLensActive {
                                lensPositionX = nil
                            }
                        }
                    }
            )
        }
        .frame(height: 60)
        .padding(.horizontal, 16)
        .padding(.bottom, 8)
    }

    @ViewBuilder
    private func glassLensView(tabWidth: CGFloat, currentLensX: CGFloat) -> some View {
        let lensWidth = tabWidth - 6
        let lensHeight: CGFloat = isLensActive ? 52 : 46

        ZStack {
            // Frosted optical glass base
            Capsule()
                .fill(.ultraThinMaterial)

            // Specular lens tint
            Capsule()
                .fill(
                    isLensActive
                        ? Color(hex: 0x377AFF).opacity(colorScheme == .dark ? 0.22 : 0.14)
                        : HomeColorTokens.tabActivePill(for: colorScheme)
                )

            // Dynamic optical refraction caustic reflection (top light catch)
            VStack {
                Capsule()
                    .fill(
                        LinearGradient(
                            colors: [
                                Color.white.opacity(isLensActive ? (colorScheme == .dark ? 0.55 : 0.90) : 0.20),
                                Color.white.opacity(0.0)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    )
                    .frame(height: isLensActive ? 14 : 8)
                    .padding(.horizontal, 6)
                    .padding(.top, 2)
                Spacer()
            }

            // Specular rim stroke
            Capsule()
                .strokeBorder(
                    LinearGradient(
                        colors: [
                            Color.white.opacity(isLensActive ? 0.75 : 0.30),
                            Color.white.opacity(isLensActive ? 0.18 : 0.05)
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    ),
                    lineWidth: isLensActive ? 1.2 : 0.8
                )
        }
        .frame(width: lensWidth, height: lensHeight)
        .scaleEffect(isLensActive ? 1.08 : 1.0)
        .shadow(
            color: Color.black.opacity(isLensActive ? 0.32 : 0.06),
            radius: isLensActive ? 12 : 3,
            x: 0,
            y: isLensActive ? 4 : 1
        )
        .shadow(
            color: Color(hex: 0x377AFF).opacity(isLensActive ? (colorScheme == .dark ? 0.35 : 0.20) : 0.0),
            radius: isLensActive ? 10 : 0,
            x: 0,
            y: 0
        )
        .offset(x: currentLensX - (lensWidth / 2))
        .offset(y: isLensActive ? -2 : 0)
        .allowsHitTesting(false)
    }
}

// MARK: - Derbis Brand Mark
struct DerbisDiamondMark: View {
    let color: Color
    let size: CGFloat

    var body: some View {
        Canvas { context, canvasSize in
            let s = min(canvasSize.width, canvasSize.height)
            let d = s * 0.25
            let centers = [
                CGPoint(x: s * 0.36, y: s * 0.26),
                CGPoint(x: s * 0.66, y: s * 0.50),
                CGPoint(x: s * 0.36, y: s * 0.74)
            ]
            for c in centers {
                var p = Path()
                p.move(to: CGPoint(x: c.x, y: c.y - d))
                p.addLine(to: CGPoint(x: c.x + d, y: c.y))
                p.addLine(to: CGPoint(x: c.x, y: c.y + d))
                p.addLine(to: CGPoint(x: c.x - d, y: c.y))
                p.closeSubpath()
                context.fill(p, with: .color(color))
            }
        }
        .frame(width: size, height: size)
    }
}
