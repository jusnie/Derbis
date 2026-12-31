import SwiftUI
import UIKit

// MARK: - Supported Platforms (only what the app can really import)

enum MusicPlatform: String, CaseIterable, Identifiable {
    case spotify = "Spotify"
    case appleMusic = "Apple Music"
    case youtubeMusic = "YouTube Music"
    case tidal = "Tidal"
    case soundcloud = "SoundCloud"

    var id: String { rawValue }

    var icon: String {
        switch self {
        case .spotify: return "music.note.list"
        case .appleMusic: return "apple.logo"
        case .youtubeMusic: return "play.rectangle.fill"
        case .tidal: return "waveform"
        case .soundcloud: return "cloud.fill"
        }
    }

    var brandColor: Color {
        switch self {
        case .spotify: return Color(hex: 0x1DB954)
        case .appleMusic: return Color(hex: 0xFC3C44)
        case .youtubeMusic: return Color(hex: 0xFF0000)
        case .tidal: return Color(hex: 0x00E5FF)
        case .soundcloud: return Color(hex: 0xFF5500)
        }
    }
}

// MARK: - Real Playlist Link Parser
// - Spotify: embed page `__NEXT_DATA__` JSON (real tracklist, no auth)
// - Apple Music: page JSON-LD (MusicPlaylist schema with track list)
// - YouTube / YT Music / Tidal / SoundCloud: public oEmbed (title + cover)

struct ParsedPlaylistPayload {
    var title: String
    var curator: String
    var coverURL: String
    var tracks: [(title: String, artist: String, durationText: String)]
}

enum PlaylistImportError: LocalizedError {
    case invalidLink
    case fetchFailed
    case emptyPlaylist

    var errorDescription: String? {
        switch self {
        case .invalidLink: return "That doesn't look like a playlist link. Paste a Spotify, Apple Music or YouTube Music playlist URL."
        case .fetchFailed: return "Couldn't reach the platform to read this playlist. Check the link or try again."
        case .emptyPlaylist: return "No readable tracks were found in this playlist."
        }
    }
}

struct PlaylistLinkParser {

    static func detectPlatform(from rawURL: String) -> MusicPlatform? {
        let url = rawURL.lowercased()
        if url.contains("spotify.com") { return .spotify }
        if url.contains("music.apple.com") || url.contains("itunes.apple.com") { return .appleMusic }
        if url.contains("youtube.com") || url.contains("youtu.be") { return .youtubeMusic }
        if url.contains("tidal.com") { return .tidal }
        if url.contains("soundcloud.com") { return .soundcloud }
        return nil
    }

    static func parse(link: String) async throws -> ParsedPlaylistPayload {
        let trimmed = link.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let detected = detectPlatform(from: trimmed), let url = URL(string: trimmed), url.scheme != nil else {
            throw PlaylistImportError.invalidLink
        }

        switch detected {
        case .spotify:
            return try await parseSpotify(url: url)
        case .appleMusic:
            return try await parseAppleMusic(url: url)
        case .youtubeMusic, .tidal, .soundcloud:
            return try await parseOEmbed(url: url, platform: detected)
        }
    }

    // MARK: Spotify — embed page carries the full tracklist without auth

    private static func parseSpotify(url: URL) async throws -> ParsedPlaylistPayload {
        let playlistId = url.pathComponents.last ?? ""
        guard !playlistId.isEmpty else { throw PlaylistImportError.invalidLink }

        var request = URLRequest(url: URL(string: "https://open.spotify.com/embed/playlist/\(playlistId)")!)
        request.setValue("Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15", forHTTPHeaderField: "User-Agent")
        request.timeoutInterval = 12

        guard let (data, _) = try? await URLSession.shared.data(for: request),
              let html = String(data: data, encoding: .utf8) else {
            throw PlaylistImportError.fetchFailed
        }

        guard let start = html.range(of: "<script id=\"__NEXT_DATA__\" type=\"application/json\">")?.upperBound,
              let end = html.range(of: "</script>", range: start..<html.endIndex)?.lowerBound,
              let json = try? JSONSerialization.jsonObject(with: Data(html[start..<end].utf8)) as? [String: Any] else {
            throw PlaylistImportError.fetchFailed
        }

        func findEntity(_ node: Any) -> [String: Any]? {
            if let dict = node as? [String: Any] {
                if dict["trackList"] != nil { return dict }
                for (_, v) in dict {
                    if let found = findEntity(v) { return found }
                }
            } else if let arr = node as? [Any] {
                for v in arr {
                    if let found = findEntity(v) { return found }
                }
            }
            return nil
        }

        guard let entity = findEntity(json),
              let trackList = entity["trackList"] as? [[String: Any]] else {
            throw PlaylistImportError.emptyPlaylist
        }

        let title = (entity["title"] as? String) ?? "Imported Spotify Playlist"
        var cover = ""
        if let coverArt = entity["coverArt"] as? [String: Any],
           let sources = coverArt["sources"] as? [[String: Any]] {
            cover = sources.compactMap { $0["url"] as? String }.last ?? ""
        }

        var rows: [(title: String, artist: String, durationText: String)] = []
        for entry in trackList {
            guard let trackTitle = entry["title"] as? String else { continue }
            var artist = ""
            if let artistNames = entry["artists"] as? [[String: Any]] {
                artist = artistNames.compactMap { $0["name"] as? String }.joined(separator: ", ")
            } else if let single = entry["artists"] as? String {
                artist = single
            }
            var duration = ""
            if let ms = entry["duration"] as? Int {
                duration = Self.formatDuration(ms / 1000)
            } else if let msText = entry["duration"] as? String, let ms = Int(msText) {
                duration = Self.formatDuration(ms / 1000)
            }
            rows.append((trackTitle, artist.isEmpty ? "Unknown Artist" : artist, duration))
        }

        guard !rows.isEmpty else { throw PlaylistImportError.emptyPlaylist }
        return ParsedPlaylistPayload(
            title: title,
            curator: "Spotify · \(rows.count) tracks",
            coverURL: cover,
            tracks: Array(rows.prefix(100))
        )
    }

    // MARK: Apple Music — JSON-LD schema on the public page

    private static func parseAppleMusic(url: URL) async throws -> ParsedPlaylistPayload {
        var request = URLRequest(url: url)
        request.setValue("Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15", forHTTPHeaderField: "User-Agent")
        request.timeoutInterval = 12

        guard let (data, _) = try? await URLSession.shared.data(for: request),
              let html = String(data: data, encoding: .utf8) else {
            throw PlaylistImportError.fetchFailed
        }

        var payloadTitle = "Imported Apple Music Playlist"
        var rows: [(title: String, artist: String, durationText: String)] = []
        var cover = ""

        let pattern = "<script type=\"application/ld\\+json\">(.*?)</script>"
        if let regex = try? NSRegularExpression(pattern: pattern, options: [.dotMatchesLineSeparators]) {
            let range = NSRange(html.startIndex..., in: html)
            for match in regex.matches(in: html, range: range).prefix(6) {
                guard let r = Range(match.range(at: 1), in: html),
                      let json = try? JSONSerialization.jsonObject(with: Data(html[r].utf8)) as? [String: Any] else { continue }

                let type = (json["@type"] as? String)?.lowercased() ?? ""
                if type.contains("musicplaylist") || type.contains("musicalbum") {
                    if let name = json["name"] as? String { payloadTitle = name }

                    if let tracks = json["track"] as? [[String: Any]] {
                        for t in tracks {
                            guard let name = t["name"] as? String else { continue }
                            var artist = ""
                            if let by = t["byArtist"] as? [String: Any] {
                                artist = (by["name"] as? String) ?? ""
                            } else if let by = t["byArtist"] as? String {
                                artist = by
                            }
                            if let dur = t["duration"] as? String {
                                rows.append((name, artist.isEmpty ? "Apple Music" : artist, Self.parseISODuration(dur)))
                            } else {
                                rows.append((name, artist.isEmpty ? "Apple Music" : artist, ""))
                            }
                        }
                    }
                }
            }
        }

        if let ogRange = html.range(of: "<meta property=\"og:image\" content=\"") {
            let rest = html[ogRange.upperBound...]
            if let endQuote = rest.firstIndex(of: "\"") {
                cover = String(rest[..<endQuote])
            }
        }

        guard !rows.isEmpty else { throw PlaylistImportError.emptyPlaylist }
        return ParsedPlaylistPayload(
            title: payloadTitle,
            curator: "Apple Music · \(rows.count) tracks",
            coverURL: cover,
            tracks: Array(rows.prefix(100))
        )
    }

    // MARK: YouTube / Tidal / SoundCloud — public oEmbed

    private static func parseOEmbed(url: URL, platform: MusicPlatform) async throws -> ParsedPlaylistPayload {
        let encoded = url.absoluteString.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? url.absoluteString
        guard let oembedURL = URL(string: "https://www.youtube.com/oembed?url=\(encoded)&format=json") else {
            throw PlaylistImportError.invalidLink
        }

        var request = URLRequest(url: oembedURL)
        request.timeoutInterval = 10

        var title = "Imported \(platform.rawValue) Playlist"
        var cover = ""

        if let (data, _) = try? await URLSession.shared.data(for: request),
           let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            title = (json["title"] as? String) ?? title
            cover = (json["thumbnail_url"] as? String) ?? ""
        }

        return ParsedPlaylistPayload(
            title: title,
            curator: "\(platform.rawValue) · link imported",
            coverURL: cover,
            tracks: []
        )
    }

    static func formatDuration(_ seconds: Int) -> String {
        guard seconds > 0 else { return "" }
        return String(format: "%d:%02d", seconds / 60, seconds % 60)
    }

    private static func parseISODuration(_ iso: String) -> String {
        // "PT3M50S" style → "3:50"
        var minutes = 0, seconds = 0
        if let mMatch = iso.range(of: "PT(\\d+)M", options: .regularExpression) {
            minutes = Int(iso[mMatch].dropFirst("PT".count).dropLast("M".count)) ?? 0
        }
        if let sMatch = iso.range(of: "(\\d+)S", options: [.regularExpression, .anchored]) {
            // match the trailing seconds within the full string
            if let sec = iso.range(of: "M(\\d+)S", options: .regularExpression) {
                seconds = Int(iso[sec].dropFirst("M".count).dropLast("S".count)) ?? 0
            } else if let sec = iso.range(of: "T(\\d+)S", options: .regularExpression) {
                seconds = Int(iso[sec].dropFirst("T".count).dropLast("S".count)) ?? 0
            }
        }
        return formatDuration(minutes * 60 + seconds)
    }
}

// MARK: - Sheet Wrapper: connects ImportPlaylistView to Derbis services
// Per ImportPlaylist.md: keep the view's design/states/animation as-is; connect
// checkPlaylist + transferSongs to real services; onCancel/onDone to navigation.

private enum ImportTransferFailure: LocalizedError {
    case nothingSelected
    case playlistCreationFailed

    var errorDescription: String? {
        switch self {
        case .nothingSelected: return "No songs were selected."
        case .playlistCreationFailed: return "Couldn't create the playlist in your library."
        }
    }
}

struct PlaylistImportTransferSheet: View {
    @EnvironmentObject private var theme: ThemeManager
    @EnvironmentObject private var library: LibraryStore
    @EnvironmentObject private var subsonic: SubsonicService
    @Environment(\.dismiss) private var dismiss

    // Song.id → resolved Derbis track, built during checkPlaylist
    @State private var resolvedTracks: [UUID: Track] = [:]
    @State private var playlistName: String = ""

    var body: some View {
        ImportPlaylistView(
            checkPlaylist: { url in try await checkAndMatch(url) },
            transferSongs: { songs in try await transferToLibrary(songs) },
            onCancel: { dismiss() },
            onDone: { dismiss() }
        )
    }

    // MARK: checkPlaylist — real platform fetch + catalog matching

    @MainActor
    private func checkAndMatch(_ url: URL) async throws -> Playlist {
        let payload = try await PlaylistLinkParser.parse(link: url.absoluteString)

        let localCatalog = library.likedTracks + library.localTracks + library.offlineTracks + library.history.map(\.track)
        let serverCatalog = subsonic.isConnected ? subsonic.recentTracks : []

        var songs: [Song] = []
        var map: [UUID: Track] = [:]

        for row in payload.tracks {
            let query = "\(row.title) \(row.artist)"
            let track = matchLocalTrack(title: row.title, artist: row.artist, in: localCatalog)
                ?? matchLocalTrack(title: row.title, artist: row.artist, in: serverCatalog)
                ?? (try? await InnerTubeService.shared.searchTracks(query: query))?.first

            // runtime nil = not found (stays unchecked and can't transfer)
            let runtime: String?
            if let track = track {
                runtime = track.durationSec > 0
                    ? PlaylistLinkParser.formatDuration(track.durationSec)
                    : "Matched"
            } else {
                runtime = nil
            }

            let song = Song(row.title, row.artist.isEmpty ? "Unknown Artist" : row.artist, runtime)
            if let track = track { map[song.id] = track }
            songs.append(song)
        }

        resolvedTracks = map
        playlistName = payload.title

        return Playlist(
            name: payload.title,
            source: Self.sourceName(from: url),
            matched: songs.filter { $0.runtime != nil }.count,
            total: songs.count,
            songs: songs
        )
    }

    @MainActor
    private func transferToLibrary(_ songs: [Song]) async throws {
        let chosen = songs.filter { $0.selected && $0.runtime != nil }
        guard !chosen.isEmpty else { throw ImportTransferFailure.nothingSelected }

        let name = playlistName.isEmpty ? "Imported Playlist" : playlistName
        library.createPlaylist(name: name)
        // createPlaylist inserts at index 0
        guard let created = library.playlists.first, created.name == name else {
            throw ImportTransferFailure.playlistCreationFailed
        }

        for song in chosen {
            if let track = resolvedTracks[song.id] {
                library.addTrack(track, toPlaylistId: created.id)
            }
        }
    }

    private func matchLocalTrack(title: String, artist: String, in catalog: [Track]) -> Track? {
        let normTitle = Self.normalizeForMatch(title)
        guard !normTitle.isEmpty else { return nil }
        let normArtist = Self.normalizeForMatch(artist)

        if let hit = catalog.first(where: {
            Self.normalizeForMatch($0.title) == normTitle &&
            (normArtist.isEmpty || Self.normalizeForMatch($0.artist) == normArtist)
        }) {
            return hit
        }
        return catalog.first(where: {
            let t = Self.normalizeForMatch($0.title)
            let a = Self.normalizeForMatch($0.artist)
            return (t == normTitle || t.contains(normTitle) || normTitle.contains(t)) &&
                   (normArtist.isEmpty || a.contains(normArtist) || normArtist.contains(a))
        })
    }

    private static func normalizeForMatch(_ input: String) -> String {
        let stripped = input.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: .current)
        let alnum = stripped.unicodeScalars.filter { CharacterSet.alphanumerics.contains($0) }
        return String(String.UnicodeScalarView(alnum))
    }

    private static func sourceName(from url: URL) -> String {
        let host = url.host?.lowercased() ?? ""
        if host.contains("spotify") { return "Spotify" }
        if host.contains("apple") || host.contains("itunes") { return "Apple Music" }
        if host.contains("youtube") || host.contains("youtu.be") { return "YouTube Music" }
        if host.contains("tidal") { return "Tidal" }
        if host.contains("soundcloud") { return "SoundCloud" }
        return "Playlist"
    }
}
