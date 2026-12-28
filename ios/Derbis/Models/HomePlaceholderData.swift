import SwiftUI

/// Data models and placeholder fixtures for the Home screen updated for the latest specification.
/// Kept completely separate from UI code per specification rules.

struct HomeMediaItem: Identifiable, Equatable {
    let id: String
    let title: String
    let subtitle: String
    let gradientColors: [Color]
    let symbol: String
    var imageName: String? = nil
    var artistImageName: String? = nil // Separate artistImage field per specification
    var isExplicit: Bool = false
    var topBadgeText: String? = nil
    var showRoundBadgeTopRight: Bool = false
    var showRoundBadgeTopLeft: Bool = false

    init(
        id: String,
        title: String,
        subtitle: String,
        gradientColors: [Color],
        symbol: String,
        imageName: String? = nil,
        artistImageName: String? = nil,
        isExplicit: Bool = false,
        topBadgeText: String? = nil,
        showRoundBadgeTopRight: Bool = false,
        showRoundBadgeTopLeft: Bool = false
    ) {
        self.id = id
        self.title = title
        self.subtitle = subtitle
        self.gradientColors = gradientColors
        self.symbol = symbol
        self.imageName = imageName
        self.artistImageName = artistImageName
        self.isExplicit = isExplicit
        self.topBadgeText = topBadgeText
        self.showRoundBadgeTopRight = showRoundBadgeTopRight
        self.showRoundBadgeTopLeft = showRoundBadgeTopLeft
    }
}

struct HomeSongItem: Identifiable, Equatable {
    let id: String
    let title: String
    let artist: String
    let year: String
    var isExplicit: Bool = false
    let gradientColors: [Color]
    let symbol: String
    var imageName: String? = nil

    var subtitleText: String {
        "\(artist) • \(year)"
    }
}

struct HomeSectionSpec: Identifiable {
    let id: Int
    let title: String
    var subtitle: String? = nil
    let artWidth: CGFloat
    let artHeight: CGFloat
    let rows: Int
    let maxItems: Int
    var labelsOnArt: Bool = false
    var isSongList: Bool = false
    var hasPlayButtonOnArt: Bool = false // Section 5: Liquid glass play button bottom-left ON art
    var isCenteredText: Bool = false
    var isCircularArt: Bool = false      // Section 13: 107 circle
    var hasNoSubtitle: Bool = false      // Section 13: name below, centered, no subtitle
    var isTitleBold: Bool = false        // Section 5 title bold
    var isArtistSection: Bool = false    // Sections 8 & 13 use artistImage field
    var hideIfEmpty: Bool = true
    var layoutCodeNote: String? = nil
    var mediaItems: [HomeMediaItem] = []
    var songItems: [HomeSongItem] = []
}

enum HomePlaceholderData {
    // MARK: - Mini Player Fixture (Fictional)
    static let miniPlayerTitle = "Starlight Drift"
    static let miniPlayerArtist = "Aria Vance"
    static let miniPlayerArtColors = [Color(hex: 0x2A3D66), Color(hex: 0x0D1B2A)]
    static let miniPlayerImageName = "fictional-album-1"

    // MARK: - Color Palettes for Placeholder Artwork
    private static let gradients: [[Color]] = [
        [Color(hex: 0x377AFF), Color(hex: 0x1D3E8F)],
        [Color(hex: 0xEE2A55), Color(hex: 0x820D28)],
        [Color(hex: 0xFD8235), Color(hex: 0x9B3B04)],
        [Color(hex: 0x8C44FF), Color(hex: 0x47169A)],
        [Color(hex: 0x10B981), Color(hex: 0x065F46)],
        [Color(hex: 0xF59E0B), Color(hex: 0xB45309)],
        [Color(hex: 0x06B6D4), Color(hex: 0x0E7490)],
        [Color(hex: 0xEC4899), Color(hex: 0x9D174D)]
    ]

    // MARK: - Build All 14 Sections Matching Spec
    static func buildAllSections() -> [HomeSectionSpec] {
        [
            // 1. Made by You: 255x340 (3:4), 1 row, ON art bottom left: "Smart playlist" + name. Glass badge top right (white note). Subtitle: "Your Favorite Playlists"
            HomeSectionSpec(
                id: 1,
                title: "Made by You",
                subtitle: "Your Favorite Playlists",
                artWidth: 255,
                artHeight: 340, // 3:4 aspect ratio
                rows: 1,
                maxItems: 30,
                labelsOnArt: true,
                isSongList: false,
                mediaItems: [
                    HomeMediaItem(
                        id: "mby-0",
                        title: "Favorites",
                        subtitle: "Smart playlist",
                        gradientColors: [Color(hex: 0x4B52FF), Color(hex: 0x8C44FF)],
                        symbol: "heart.fill",
                        imageName: nil,
                        topBadgeText: "Smart playlist",
                        showRoundBadgeTopRight: true
                    ),
                    HomeMediaItem(
                        id: "mby-1",
                        title: "Late Night Driving",
                        subtitle: "Smart playlist",
                        gradientColors: gradients[0],
                        symbol: "music.note.list",
                        imageName: "art-night-drive",
                        topBadgeText: "Smart playlist",
                        showRoundBadgeTopRight: true
                    ),
                    HomeMediaItem(
                        id: "mby-2",
                        title: "Pure Focus",
                        subtitle: "Smart playlist",
                        gradientColors: gradients[1],
                        symbol: "brain.head.profile",
                        imageName: "art-portrait",
                        topBadgeText: "Smart playlist",
                        showRoundBadgeTopRight: true
                    ),
                    HomeMediaItem(
                        id: "mby-3",
                        title: "Acoustic Sunsets",
                        subtitle: "Smart playlist",
                        gradientColors: gradients[2],
                        symbol: "guitars.fill",
                        imageName: "art-acoustic",
                        topBadgeText: "Smart playlist",
                        showRoundBadgeTopRight: true
                    ),
                    HomeMediaItem(
                        id: "mby-4",
                        title: "Deep Vinyl Sessions",
                        subtitle: "Smart playlist",
                        gradientColors: gradients[3],
                        symbol: "opticaldisc.fill",
                        imageName: "art-unfinished",
                        topBadgeText: "Smart playlist",
                        showRoundBadgeTopRight: true
                    )
                ]
            ),

            // 2. Recently Played: 166x166, 1 row, below art (Fictional albums & artists)
            HomeSectionSpec(
                id: 2,
                title: "Recently Played",
                artWidth: 166,
                artHeight: 166,
                rows: 1,
                maxItems: 30,
                labelsOnArt: false,
                isSongList: false,
                mediaItems: [
                    HomeMediaItem(id: "rec-1", title: "Echoes of Dawn", subtitle: "Aria Vance", gradientColors: gradients[4], symbol: "square.stack.fill", imageName: "fictional-album-1"),
                    HomeMediaItem(id: "rec-2", title: "Neon Reverie", subtitle: "Julian Sol", gradientColors: gradients[5], symbol: "square.stack.fill", imageName: "art-new-release", isExplicit: true),
                    HomeMediaItem(id: "rec-3", title: "Quiet Oceans", subtitle: "Elena Frost", gradientColors: gradients[6], symbol: "square.stack.fill", imageName: "art-acoustic"),
                    HomeMediaItem(id: "rec-4", title: "Analog Nights", subtitle: "Kaelen Grey", gradientColors: gradients[7], symbol: "square.stack.fill", imageName: "art-unfinished"),
                    HomeMediaItem(id: "rec-5", title: "Prism Waves", subtitle: "Maya Lin", gradientColors: gradients[0], symbol: "square.stack.fill", imageName: "art-portrait")
                ]
            ),

            // 3. Where You've Been: 107x107, 1 row, below art
            HomeSectionSpec(
                id: 3,
                title: "Where You've Been",
                artWidth: 107,
                artHeight: 107,
                rows: 1,
                maxItems: 40,
                labelsOnArt: false,
                isSongList: false,
                mediaItems: [
                    HomeMediaItem(id: "wyb-1", title: "Acoustic Memories", subtitle: "Curated", gradientColors: gradients[1], symbol: "memories", imageName: "art-acoustic"),
                    HomeMediaItem(id: "wyb-2", title: "Retro Drift", subtitle: "Synth Vault", gradientColors: gradients[2], symbol: "clock.arrow.circlepath", imageName: "art-night-drive"),
                    HomeMediaItem(id: "wyb-3", title: "Warm Horizons", subtitle: "Summer '25", gradientColors: gradients[3], symbol: "car.fill", imageName: "fictional-album-1"),
                    HomeMediaItem(id: "wyb-4", title: "Indie Vault", subtitle: "Deep cuts", gradientColors: gradients[4], symbol: "archivebox.fill", imageName: "art-unfinished"),
                    HomeMediaItem(id: "wyb-5", title: "Midnight Echo", subtitle: "Night session", gradientColors: gradients[5], symbol: "moon.stars.fill", imageName: "art-new-release"),
                    HomeMediaItem(id: "wyb-6", title: "Coffee House", subtitle: "Unplugged", gradientColors: gradients[6], symbol: "cup.and.saucer.fill", imageName: "art-portrait")
                ]
            ),

            // 4. Songs You Might Like: column 348, 5 per column, song row (height 60, art 48x48 radius 4, Title 16, "Artist • Year" 14 grey, trailing star + ...)
            HomeSectionSpec(
                id: 4,
                title: "Songs You Might Like",
                artWidth: 348,
                artHeight: 300,
                rows: 1,
                maxItems: 45,
                isSongList: true,
                songItems: [
                    HomeSongItem(id: "syml-1", title: "Starlight Drift", artist: "Aria Vance", year: "2026", gradientColors: gradients[0], symbol: "sparkles", imageName: "fictional-album-1"),
                    HomeSongItem(id: "syml-2", title: "Midnight Highway", artist: "Julian Sol", year: "2025", gradientColors: gradients[1], symbol: "car.fill", imageName: "art-night-drive"),
                    HomeSongItem(id: "syml-3", title: "Amber Glow", artist: "Elena Frost", year: "2026", gradientColors: gradients[2], symbol: "sun.max.fill", imageName: "art-portrait"),
                    HomeSongItem(id: "syml-4", title: "Silent Echo", artist: "Kaelen Grey", year: "2024", gradientColors: gradients[3], symbol: "waveform", imageName: "art-unfinished"),
                    HomeSongItem(id: "syml-5", title: "Golden Hour Run", artist: "Maya Lin", year: "2025", isExplicit: true, gradientColors: gradients[4], symbol: "heart.fill", imageName: "art-acoustic"),
                    HomeSongItem(id: "syml-6", title: "Neon Horizon", artist: "Julian Sol", year: "2026", gradientColors: gradients[5], symbol: "sparkles", imageName: "art-new-release"),
                    HomeSongItem(id: "syml-7", title: "Velvet Rain", artist: "Aria Vance", year: "2025", gradientColors: gradients[6], symbol: "cloud.rain.fill", imageName: "fictional-album-1"),
                    HomeSongItem(id: "syml-8", title: "Echo Chamber", artist: "Elena Frost", year: "2024", isExplicit: true, gradientColors: gradients[7], symbol: "waveform", imageName: "art-portrait"),
                    HomeSongItem(id: "syml-9", title: "Silver Lining", artist: "Kaelen Grey", year: "2025", gradientColors: gradients[0], symbol: "sun.haze.fill", imageName: "art-acoustic"),
                    HomeSongItem(id: "syml-10", title: "Drift Away", artist: "Maya Lin", year: "2026", gradientColors: gradients[1], symbol: "wind", imageName: "art-night-drive")
                ]
            ),

            // 5. Unfinished Business: 210x210, 1 row, ONLY play button bottom-left on art. Subtitle is artist name
            HomeSectionSpec(
                id: 5,
                title: "Unfinished Business",
                artWidth: 210,
                artHeight: 210,
                rows: 1,
                maxItems: 30,
                labelsOnArt: false,
                isSongList: false,
                hasPlayButtonOnArt: true,
                isTitleBold: true,
                mediaItems: [
                    HomeMediaItem(id: "ub-1", title: "Discovery Mix #12", subtitle: "Julian Sol", gradientColors: gradients[2], symbol: "opticaldisc.fill", imageName: "art-unfinished"),
                    HomeMediaItem(id: "ub-2", title: "Night Chill Session", subtitle: "Aria Vance", gradientColors: gradients[3], symbol: "car.fill", imageName: "art-night-drive"),
                    HomeMediaItem(id: "ub-3", title: "Studio Rehearsal", subtitle: "Elena Frost", gradientColors: gradients[4], symbol: "mic.fill", imageName: "art-portrait"),
                    HomeMediaItem(id: "ub-4", title: "Acoustic Demos", subtitle: "Kaelen Grey", gradientColors: gradients[5], symbol: "guitars.fill", imageName: "art-acoustic")
                ]
            ),

            // 6. Heavy Rotation: 166x166, 1 row, labels below art
            HomeSectionSpec(
                id: 6,
                title: "Heavy Rotation",
                artWidth: 166,
                artHeight: 166,
                rows: 1,
                maxItems: 30,
                labelsOnArt: false,
                isSongList: false,
                mediaItems: [
                    HomeMediaItem(id: "hr-1", title: "Horizon Lines", subtitle: "Elena Frost", gradientColors: gradients[6], symbol: "flame.fill", imageName: "art-acoustic"),
                    HomeMediaItem(id: "hr-2", title: "Velvet Shadows", subtitle: "Kaelen Grey", gradientColors: gradients[7], symbol: "flame.fill", imageName: "fictional-album-1"),
                    HomeMediaItem(id: "hr-3", title: "City Lights", subtitle: "Julian Sol", gradientColors: gradients[0], symbol: "flame.fill", imageName: "art-night-drive"),
                    HomeMediaItem(id: "hr-4", title: "Starlit Path", subtitle: "Aria Vance", gradientColors: gradients[1], symbol: "flame.fill", imageName: "art-portrait"),
                    HomeMediaItem(id: "hr-5", title: "Retro Pulse", subtitle: "Maya Lin", gradientColors: gradients[2], symbol: "flame.fill", imageName: "art-new-release")
                ]
            ),

            // 7. Top Rated Tracks: column 348, 5 per column, song row (height 60, art 48x48 radius 4, Title 16, "Artist • Year" 14 grey, trailing star + ...)
            HomeSectionSpec(
                id: 7,
                title: "Top Rated Tracks",
                artWidth: 348,
                artHeight: 300,
                rows: 1,
                maxItems: 45,
                isSongList: true,
                songItems: [
                    HomeSongItem(id: "trt-1", title: "Prism Light", artist: "Sora Tanaka", year: "2026", gradientColors: gradients[3], symbol: "star.fill", imageName: "fictional-album-1"),
                    HomeSongItem(id: "trt-2", title: "Velvet Dusk", artist: "Julian Sol", year: "2025", gradientColors: gradients[4], symbol: "star.fill", imageName: "art-night-drive"),
                    HomeSongItem(id: "trt-3", title: "Neon Solitude", artist: "Aria Vance", year: "2026", isExplicit: true, gradientColors: gradients[5], symbol: "star.fill", imageName: "art-new-release"),
                    HomeSongItem(id: "trt-4", title: "Shadow Dancing", artist: "Elena Frost", year: "2025", gradientColors: gradients[2], symbol: "star.fill", imageName: "art-portrait"),
                    HomeSongItem(id: "trt-5", title: "Infinite Blue", artist: "Kaelen Grey", year: "2026", gradientColors: gradients[0], symbol: "star.fill", imageName: "art-acoustic"),
                    HomeSongItem(id: "trt-6", title: "Golden Mirage", artist: "Maya Lin", year: "2024", gradientColors: gradients[1], symbol: "star.fill", imageName: "art-unfinished"),
                    HomeSongItem(id: "trt-7", title: "Midnight Echo", artist: "Julian Sol", year: "2025", isExplicit: true, gradientColors: gradients[6], symbol: "star.fill", imageName: "art-night-drive"),
                    HomeSongItem(id: "trt-8", title: "Amber Waves", artist: "Aria Vance", year: "2026", gradientColors: gradients[7], symbol: "star.fill", imageName: "fictional-album-1"),
                    HomeSongItem(id: "trt-9", title: "Cosmic Ray", artist: "Sora Tanaka", year: "2025", gradientColors: gradients[0], symbol: "star.fill", imageName: "art-portrait"),
                    HomeSongItem(id: "trt-10", title: "Deep Horizon", artist: "Elena Frost", year: "2026", gradientColors: gradients[1], symbol: "star.fill", imageName: "art-acoustic")
                ]
            ),

            // 8. Artist Spotlight: 255x340 (3:4), radius 4, progressive glass blur, name ON art bottom center (center ~18pt above bottom). Down-arrow glass badge top left. Uses fictional artist portraits
            HomeSectionSpec(
                id: 8,
                title: "Artist Spotlight",
                artWidth: 255,
                artHeight: 340, // 3:4 aspect ratio
                rows: 1,
                maxItems: 24,
                labelsOnArt: true,
                isSongList: false,
                isCenteredText: true,
                isCircularArt: false,
                isArtistSection: true,
                mediaItems: [
                    HomeMediaItem(id: "art-1", title: "Aria Vance", subtitle: "", gradientColors: gradients[3], symbol: "mic.fill", artistImageName: "fictional-artist-1", showRoundBadgeTopLeft: true),
                    HomeMediaItem(id: "art-2", title: "Julian Sol", subtitle: "", gradientColors: gradients[4], symbol: "mic.fill", artistImageName: "fictional-artist-2", showRoundBadgeTopLeft: true),
                    HomeMediaItem(id: "art-3", title: "Elena Frost", subtitle: "", gradientColors: gradients[5], symbol: "mic.fill", artistImageName: "art-portrait", showRoundBadgeTopLeft: true)
                ]
            ),

            // 9. Stations For You: 166x166, 1 row, labels below art
            HomeSectionSpec(
                id: 9,
                title: "Stations For You",
                artWidth: 166,
                artHeight: 166,
                rows: 1,
                maxItems: 30,
                labelsOnArt: false,
                isSongList: false,
                hideIfEmpty: true,
                mediaItems: [
                    HomeMediaItem(id: "st-1", title: "Aria Vance Radio", subtitle: "Based on Aria Vance", gradientColors: gradients[1], symbol: "dot.radiowaves.left.and.right", artistImageName: "fictional-artist-1"),
                    HomeMediaItem(id: "st-2", title: "Julian Sol Mix", subtitle: "Based on Julian Sol", gradientColors: gradients[0], symbol: "dot.radiowaves.left.and.right", artistImageName: "fictional-artist-2"),
                    HomeMediaItem(id: "st-3", title: "Indie Acoustic Radio", subtitle: "Based on Elena Frost", gradientColors: gradients[2], symbol: "dot.radiowaves.left.and.right", imageName: "art-acoustic")
                ]
            ),

            // 10. Albums You Love: 107x107, 2 rows, labels below art
            HomeSectionSpec(
                id: 10,
                title: "Albums You Love",
                artWidth: 107,
                artHeight: 107,
                rows: 2,
                maxItems: 40,
                labelsOnArt: false,
                isSongList: false,
                mediaItems: [
                    HomeMediaItem(id: "ayl-1", title: "Echoes of Dawn", subtitle: "Aria Vance", gradientColors: gradients[2], symbol: "heart.fill", imageName: "fictional-album-1"),
                    HomeMediaItem(id: "ayl-2", title: "Neon Reverie", subtitle: "Julian Sol", gradientColors: gradients[4], symbol: "heart.fill", imageName: "art-new-release", isExplicit: true),
                    HomeMediaItem(id: "ayl-3", title: "Quiet Oceans", subtitle: "Elena Frost", gradientColors: gradients[0], symbol: "heart.fill", imageName: "art-acoustic"),
                    HomeMediaItem(id: "ayl-4", title: "Analog Nights", subtitle: "Kaelen Grey", gradientColors: gradients[5], symbol: "heart.fill", imageName: "art-unfinished"),
                    HomeMediaItem(id: "ayl-5", title: "Prism Waves", subtitle: "Maya Lin", gradientColors: gradients[3], symbol: "heart.fill", imageName: "art-portrait"),
                    HomeMediaItem(id: "ayl-6", title: "Solar Drift", subtitle: "Sora Tanaka", gradientColors: gradients[6], symbol: "heart.fill", imageName: "fictional-album-1"),
                    HomeMediaItem(id: "ayl-7", title: "Midnight Avenue", subtitle: "Julian Sol", gradientColors: gradients[7], symbol: "heart.fill", imageName: "art-night-drive", isExplicit: true),
                    HomeMediaItem(id: "ayl-8", title: "Velvet Shadows", subtitle: "Elena Frost", gradientColors: gradients[1], symbol: "heart.fill", imageName: "art-acoustic")
                ]
            ),

            // 11. New Releases: 255x255, 1 row, progressive glass blur, labels ON art bottom center: artist + album
            HomeSectionSpec(
                id: 11,
                title: "New Releases",
                artWidth: 255,
                artHeight: 255,
                rows: 1,
                maxItems: 30,
                labelsOnArt: true,
                isSongList: false,
                isCenteredText: true,
                mediaItems: [
                    HomeMediaItem(id: "nr-1", title: "Neon Reverie", subtitle: "Julian Sol", gradientColors: gradients[0], symbol: "", imageName: "art-new-release"),
                    HomeMediaItem(id: "nr-2", title: "Echoes of Dawn", subtitle: "Aria Vance", gradientColors: gradients[1], symbol: "", imageName: "fictional-album-1"),
                    HomeMediaItem(id: "nr-3", title: "Night Runner", subtitle: "Kaelen Grey", gradientColors: gradients[2], symbol: "", imageName: "art-night-drive")
                ]
            ),

            // 12. Recently Added: 166x166, 1 row, labels below art
            HomeSectionSpec(
                id: 12,
                title: "Recently Added",
                artWidth: 166,
                artHeight: 166,
                rows: 1,
                maxItems: 30,
                labelsOnArt: false,
                isSongList: false,
                mediaItems: [
                    HomeMediaItem(id: "ra-1", title: "Echoes of Dawn", subtitle: "Aria Vance", gradientColors: gradients[3], symbol: "plus.circle", imageName: "fictional-album-1", isExplicit: true),
                    HomeMediaItem(id: "ra-2", title: "Neon Reverie", subtitle: "Julian Sol", gradientColors: gradients[4], symbol: "plus.circle", imageName: "art-new-release"),
                    HomeMediaItem(id: "ra-3", title: "Quiet Oceans", subtitle: "Elena Frost", gradientColors: gradients[5], symbol: "plus.circle", imageName: "art-acoustic"),
                    HomeMediaItem(id: "ra-4", title: "Midnight Avenue", subtitle: "Kaelen Grey", gradientColors: gradients[2], symbol: "plus.circle", imageName: "art-night-drive")
                ]
            ),

            // 13. New Faces: 107 circle, 1 row, name below, centered, no subtitle, regular weight, uses artistImage field
            HomeSectionSpec(
                id: 13,
                title: "New Faces",
                artWidth: 107,
                artHeight: 107,
                rows: 1,
                maxItems: 30,
                labelsOnArt: false,
                isSongList: false,
                isCenteredText: true,
                isCircularArt: true,
                hasNoSubtitle: true,
                isArtistSection: true,
                mediaItems: [
                    HomeMediaItem(id: "nf-1", title: "Aria Vance", subtitle: "", gradientColors: gradients[1], symbol: "person.crop.circle.fill", artistImageName: "fictional-artist-1"),
                    HomeMediaItem(id: "nf-2", title: "Julian Sol", subtitle: "", gradientColors: gradients[0], symbol: "person.crop.circle.fill", artistImageName: "fictional-artist-2"),
                    HomeMediaItem(id: "nf-3", title: "Elena Frost", subtitle: "", gradientColors: gradients[7], symbol: "person.crop.circle.fill", artistImageName: "art-portrait"),
                    HomeMediaItem(id: "nf-4", title: "Kaelen Grey", subtitle: "", gradientColors: gradients[2], symbol: "person.crop.circle.fill", artistImageName: "fictional-artist-1"),
                    HomeMediaItem(id: "nf-5", title: "Maya Lin", subtitle: "", gradientColors: gradients[4], symbol: "person.crop.circle.fill", artistImageName: "fictional-artist-2")
                ]
            ),

            // 14. Rediscover: 107x107, 2 rows, labels below art
            HomeSectionSpec(
                id: 14,
                title: "Rediscover",
                artWidth: 107,
                artHeight: 107,
                rows: 2,
                maxItems: 40,
                labelsOnArt: false,
                isSongList: false,
                mediaItems: [
                    HomeMediaItem(id: "red-1", title: "Echoes of Dawn", subtitle: "Aria Vance", gradientColors: gradients[2], symbol: "arrow.counterclockwise", imageName: "fictional-album-1"),
                    HomeMediaItem(id: "red-2", title: "Neon Reverie", subtitle: "Julian Sol", gradientColors: gradients[1], symbol: "arrow.counterclockwise", imageName: "art-new-release", isExplicit: true),
                    HomeMediaItem(id: "red-3", title: "Analog Nights", subtitle: "Kaelen Grey", gradientColors: gradients[7], symbol: "arrow.counterclockwise", imageName: "art-unfinished"),
                    HomeMediaItem(id: "red-4", title: "Quiet Oceans", subtitle: "Elena Frost", gradientColors: gradients[0], symbol: "arrow.counterclockwise", imageName: "art-acoustic"),
                    HomeMediaItem(id: "red-5", title: "Prism Waves", subtitle: "Maya Lin", gradientColors: gradients[3], symbol: "arrow.counterclockwise", imageName: "art-portrait"),
                    HomeMediaItem(id: "red-6", title: "Late Night Driving", subtitle: "Smart playlist", gradientColors: gradients[4], symbol: "arrow.counterclockwise", imageName: "art-night-drive"),
                    HomeMediaItem(id: "red-7", title: "Solar Drift", subtitle: "Sora Tanaka", gradientColors: gradients[5], symbol: "arrow.counterclockwise", imageName: "fictional-album-1", isExplicit: true),
                    HomeMediaItem(id: "red-8", title: "Warm Horizons", subtitle: "Elena Frost", gradientColors: gradients[6], symbol: "arrow.counterclockwise", imageName: "art-acoustic")
                ]
            )
        ]
    }
}
