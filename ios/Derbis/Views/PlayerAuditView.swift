import SwiftUI
import UIKit

struct PlayerAuditView: View {
    @EnvironmentObject private var theme: ThemeManager
    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var library: LibraryStore
    @EnvironmentObject private var subsonic: SubsonicService

    @State private var isReady: Bool = false
    @State private var showingLyrics: Bool = false

    var body: some View {
        Group {
            if isReady {
                NowPlayingView(initialShowingLyrics: showingLyrics)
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

        let isApple13Lyrics = requestedSkin == "deck-apple13-lyrics"
        let isApple13 = requestedSkin == "deck-apple13" || isApple13Lyrics

        if isApple13 {
            theme.skin = .appleMusic13
            theme.playerDeck = .appleMusic13
        } else if requestedSkin == "poster" {
            theme.skin = .derbisDefault
            theme.playerDeck = .poster
        } else if requestedSkin == "vinyl" {
            theme.skin = .derbisDefault
            theme.playerDeck = .vinyl
        } else {
            theme.skin = .derbisDefault
            theme.playerDeck = .flow
        }

        self.showingLyrics = isApple13Lyrics

        let track = Track(
            id: "audit-blank-space",
            title: "Blank Space",
            artist: "Taylor Swift",
            album: "1989",
            durationSec: 231,
            thumbnailURL: "",
            largeThumbnailURL: "",
            source: .localFile,
            codecBadge: "FLAC 24-bit/96kHz"
        )

        player.currentTrack = track
        player.queue = [track]
        player.currentIndex = 0
        player.isPlaying = false
        player.activeCodecBadge = "FLAC 24-bit/96kHz"
        player.ambientPrimary = Color(hex: 0x1A56C4)
        player.ambientSecondary = Color(hex: 0x0A2B68)

        PlaybackClock.shared.currentTime = 22.0
        PlaybackClock.shared.duration = 231.0

        let size = CGSize(width: 720, height: 720)
        let renderer = UIGraphicsImageRenderer(size: size)
        let artworkImage = renderer.image { ctx in
            let cgContext = ctx.cgContext
            let colors = [
                UIColor(red: 0.10, green: 0.34, blue: 0.77, alpha: 1.0).cgColor,
                UIColor(red: 0.04, green: 0.17, blue: 0.41, alpha: 1.0).cgColor
            ]
            let colorSpace = CGColorSpaceCreateDeviceRGB()
            if let gradient = CGGradient(colorsSpace: colorSpace, colors: colors as CFArray, locations: [0.0, 1.0]) {
                cgContext.drawLinearGradient(gradient, start: .zero, end: CGPoint(x: 720, y: 720), options: [])
            }
            let attrs: [NSAttributedString.Key: Any] = [
                .font: UIFont.systemFont(ofSize: 52, weight: .black),
                .foregroundColor: UIColor.white.withAlphaComponent(0.85)
            ]
            let str = NSAttributedString(string: "1989", attributes: attrs)
            str.draw(at: CGPoint(x: 60, y: 580))
        }
        player.currentArtworkImage = artworkImage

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

        isReady = true

        publishAuditStatus(requestedSkin: requestedSkin, track: track)
    }

    private func publishAuditStatus(requestedSkin: String, track: Track) {
        guard let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first else { return }
        let status = "ready"
        try? status.write(to: documents.appendingPathComponent("player-audit-status.txt"), atomically: true, encoding: .utf8)
        let source = """
        Production iOS NowPlayingView visual audit fixture.
        Skin/Deck: \(requestedSkin)
        Track: \(track.title)
        Artist: \(track.artist)
        Album: \(track.album)
        Lyrics lines: 8
        Status: ready
        """
        try? source.write(to: documents.appendingPathComponent("player-audit-source.txt"), atomically: true, encoding: .utf8)
    }
}
