import SwiftUI
import UIKit

struct PlayerAuditView: View {
    @EnvironmentObject private var theme: ThemeManager
    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var library: LibraryStore
    @EnvironmentObject private var subsonic: SubsonicService

    enum AuditMode {
        case nowPlaying(showingLyrics: Bool)
        case root(tab: MainTab)
        case home(scrollTo: Int?)
        case album(Track)
        case artist(String)
        case queue
        case receipt
        case replay
        case importCloud
        case lyricShare(Track)
    }

    @State private var isReady: Bool = false
    @State private var auditMode: AuditMode = .nowPlaying(showingLyrics: false)

    var body: some View {
        Group {
            if isReady {
                switch auditMode {
                case .nowPlaying(let lyrics):
                    NowPlayingView(initialShowingLyrics: lyrics)
                case .root(let tab):
                    RootView(initialTab: tab)
                case .home(let scrollTo):
                    HomeView(showsOverlayChrome: true, scrollToSectionId: scrollTo)
                case .album(let track):
                    AlbumDetailSheet(albumTitle: track.album, artistName: track.artist, seedTracks: [track])
                case .artist(let name):
                    GlassArtistView(artistName: name)
                case .queue:
                    UpNextQueueSheet()
                case .receipt:
                    ListeningReceiptSheet()
                case .replay:
                    ListeningStatsSheet()
                case .importCloud:
                    GoogleAccountSheet()
                case .lyricShare(let track):
                    LyricShareCardSheet(track: track)
                }
            } else {
                Color.black.ignoresSafeArea()
            }
        }
        .task {
            configureAuditFixture()
        }
    }

    private func configureAuditFixture() {
        let args = ProcessInfo.processInfo.arguments
        let requestedSkin: String
        if let skinIndex = args.firstIndex(of: "--skin"), skinIndex + 1 < args.count {
            requestedSkin = args[skinIndex + 1]
        } else {
            requestedSkin = "deck-apple13"
        }

        UserDefaults.standard.set(true, forKey: "derbis.onboardingCompleted")

        let isApple13Lyrics = requestedSkin == "deck-apple13-lyrics"
        let isApple13 = requestedSkin == "deck-apple13" || isApple13Lyrics

        theme.skin = .appleMusic13
        theme.playerDeck = .appleMusic13

        let track = Track(
            id: "audit-track-1",
            title: "Starlight Drift",
            artist: "Aria Vance",
            album: "Echoes of Dawn",
            durationSec: 231,
            thumbnailURL: "",
            largeThumbnailURL: "",
            source: .youtubeMusic,
            codecBadge: "FLAC · Hi-Fi"
        )

        let extraTrack1 = Track(
            id: "audit-track-2",
            title: "Midnight Highway",
            artist: "Julian Sol",
            album: "Neon Reverie",
            durationSec: 231,
            thumbnailURL: "",
            source: .youtubeMusic,
            codecBadge: "FLAC · Hi-Fi"
        )

        let extraTrack2 = Track(
            id: "audit-track-3",
            title: "Amber Glow",
            artist: "Elena Frost",
            album: "Quiet Oceans",
            durationSec: 219,
            thumbnailURL: "",
            source: .youtubeMusic,
            codecBadge: "FLAC · Hi-Fi"
        )

        let trackList = [track, extraTrack1, extraTrack2]

        player.currentTrack = track
        player.queue = trackList
        player.currentIndex = 0
        player.isPlaying = true
        player.activeCodecBadge = "FLAC · Hi-Fi"
        player.ambientPrimary = Color(hex: 0x8A6D56)
        player.ambientSecondary = Color(hex: 0x3E2D22)

        library.localTracks = trackList
        library.likedTracks = [track, extraTrack1]

        PlaybackClock.shared.currentTime = 1.0
        PlaybackClock.shared.duration = 231.0

        if let bundleArt = Bundle.main.url(forResource: "fictional-album-1", withExtension: "jpg"),
           let img = UIImage(contentsOfFile: bundleArt.path) {
            player.currentArtworkImage = img
        } else if let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first,
                  let img = UIImage(contentsOfFile: documents.appendingPathComponent("fictional-album-1.jpg").path) {
            player.currentArtworkImage = img
        } else if let fixtureImg = AuditArtFixture.image {
            player.currentArtworkImage = fixtureImg
        }

        let auditLyricLines = [
            LyricLine(id: 0, startTimeSec: 0, endTimeSec: 9.999, text: "Nice to meet you, where you been?"),
            LyricLine(id: 1, startTimeSec: 10.0, endTimeSec: 19.999, text: "I could show you incredible things"),
            LyricLine(id: 2, startTimeSec: 20.0, endTimeSec: 29.999, text: "Magic, madness, heaven, sin"),
            LyricLine(id: 3, startTimeSec: 30.0, endTimeSec: 39.999, text: "Saw you there and I thought"),
            LyricLine(id: 4, startTimeSec: 40.0, endTimeSec: 49.999, text: "Oh my God, look at that face"),
            LyricLine(id: 5, startTimeSec: 50.0, endTimeSec: 59.999, text: "You look like my next mistake"),
            LyricLine(id: 6, startTimeSec: 60.0, endTimeSec: 69.999, text: "Love's a game, wanna play?"),
            LyricLine(id: 7, startTimeSec: 70.0, endTimeSec: 79.999, text: "New money, suit and tie")
        ]

        player.currentLyrics = LyricsPayload(
            trackId: track.id,
            synced: true,
            wordSynced: false,
            provider: "Original visual-audit fixture",
            lines: auditLyricLines
        )

        if requestedSkin.hasPrefix("app-home") {
            let scrollTo: Int?
            if requestedSkin.contains("mid1") {
                scrollTo = 4
            } else if requestedSkin.contains("mid2") {
                scrollTo = 7
            } else if requestedSkin.contains("bottom") {
                scrollTo = 11
            } else {
                scrollTo = nil
            }
            auditMode = .home(scrollTo: scrollTo)
        } else if requestedSkin == "app-library" {
            auditMode = .root(tab: .library)
        } else if requestedSkin == "app-explore" || requestedSkin == "app-search" {
            auditMode = .root(tab: .search)
        } else if requestedSkin == "app-settings" {
            auditMode = .root(tab: .settings)
        } else if requestedSkin == "app-album" {
            auditMode = .album(track)
        } else if requestedSkin == "app-artist" {
            auditMode = .artist(track.artist)
        } else if requestedSkin == "app-queue" {
            auditMode = .queue
        } else if requestedSkin == "app-receipt" {
            auditMode = .receipt
        } else if requestedSkin == "app-replay" || requestedSkin == "app-wrapped" {
            auditMode = .replay
        } else if requestedSkin == "app-import" {
            auditMode = .importCloud
        } else if requestedSkin == "app-lyric-share" {
            auditMode = .lyricShare(track)
        } else if isApple13Lyrics {
            player.activeLyricIndex = 0
            PlaybackClock.shared.currentTime = 3.0
            auditMode = .nowPlaying(showingLyrics: true)
        } else {
            auditMode = .nowPlaying(showingLyrics: false)
        }

        isReady = true

        publishAuditStatus(requestedSkin: requestedSkin, track: track)
    }

    private func publishAuditStatus(requestedSkin: String, track: Track) {
        guard let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first else { return }
        let status = "ready"
        try? status.write(to: documents.appendingPathComponent("player-audit-status.txt"), atomically: true, encoding: .utf8)
        let source = """
        Production iOS visual audit fixture.
        Skin/View: \(requestedSkin)
        Track: \(track.title)
        Artist: \(track.artist)
        Album: \(track.album)
        Status: ready
        """
        try? source.write(to: documents.appendingPathComponent("player-audit-source.txt"), atomically: true, encoding: .utf8)
    }
}
