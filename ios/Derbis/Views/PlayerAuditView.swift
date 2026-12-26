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
            title: "Blank Space (Taylor's Version)",
            artist: "Taylor Swift",
            album: "1989 (Taylor's Version)",
            durationSec: 231,
            thumbnailURL: "https://yt3.googleusercontent.com/gj8tAERbPzlAoLI6knG2Yv1JiB9kv_pFwckfFHWUS6RcnQonszeMyxTdDEdOxCRNFmMezvwEBeRPwNSy3Q=w720-h720-l90-rj",
            largeThumbnailURL: "https://yt3.googleusercontent.com/gj8tAERbPzlAoLI6knG2Yv1JiB9kv_pFwckfFHWUS6RcnQonszeMyxTdDEdOxCRNFmMezvwEBeRPwNSy3Q=w720-h720-l90-rj",
            source: .youtubeMusic,
            codecBadge: "FLAC · Hi-Fi"
        )

        player.currentTrack = track
        player.queue = [track]
        player.currentIndex = 0
        player.isPlaying = false
        player.activeCodecBadge = "FLAC · Hi-Fi"
        player.ambientPrimary = Color(hex: 0x8A6D56)
        player.ambientSecondary = Color(hex: 0x3E2D22)

        PlaybackClock.shared.currentTime = 1.0
        PlaybackClock.shared.duration = 231.0

        if let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first {
            let artPath = documents.appendingPathComponent("audit-art.jpg")
            if let image = UIImage(contentsOfFile: artPath.path) {
                player.currentArtworkImage = image
            }
        }

        if player.currentArtworkImage == nil {
            let size = CGSize(width: 720, height: 720)
            let renderer = UIGraphicsImageRenderer(size: size)
            let artworkImage = renderer.image { ctx in
                let cgContext = ctx.cgContext
                let colors = [
                    UIColor(red: 0.48, green: 0.64, blue: 0.76, alpha: 1.0).cgColor,
                    UIColor(red: 0.62, green: 0.76, blue: 0.86, alpha: 1.0).cgColor
                ]
                let colorSpace = CGColorSpaceCreateDeviceRGB()
                if let gradient = CGGradient(colorsSpace: colorSpace, colors: colors as CFArray, locations: [0.0, 1.0]) {
                    cgContext.drawLinearGradient(gradient, start: .zero, end: CGPoint(x: 0, y: 720), options: [])
                }
                let attrs: [NSAttributedString.Key: Any] = [
                    .font: UIFont.systemFont(ofSize: 58, weight: .black),
                    .foregroundColor: UIColor.white.withAlphaComponent(0.92)
                ]
                let str = NSAttributedString(string: "1989", attributes: attrs)
                str.draw(at: CGPoint(x: 280, y: 80))

                let subAttrs: [NSAttributedString.Key: Any] = [
                    .font: UIFont.systemFont(ofSize: 22, weight: .bold),
                    .foregroundColor: UIColor.white.withAlphaComponent(0.85)
                ]
                let sub = NSAttributedString(string: "TAYLOR'S VERSION", attributes: subAttrs)
                sub.draw(at: CGPoint(x: 250, y: 150))
            }
            player.currentArtworkImage = artworkImage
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

        if isApple13Lyrics {
            player.activeLyricIndex = 0
            PlaybackClock.shared.currentTime = 3.0
        }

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
