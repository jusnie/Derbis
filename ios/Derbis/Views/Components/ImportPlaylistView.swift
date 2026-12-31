import SwiftUI
import UIKit

struct Song: Identifiable {
    let id = UUID()
    let title: String
    let artist: String
    let runtime: String?      // nil = not found
    var selected: Bool

    init(_ title: String, _ artist: String, _ runtime: String?) {
        self.title = title
        self.artist = artist
        self.runtime = runtime
        self.selected = runtime != nil
    }
}

struct Playlist {
    let name: String
    let source: String
    let matched: Int
    let total: Int
    let songs: [Song]
}

private let accent = Color(red: 10/255, green: 132/255, blue: 1)
private let card = Color(white: 23/255)
private let line = Color(red: 44/255, green: 44/255, blue: 46/255)
private let warning = Color(red: 240/255, green: 167/255, blue: 60/255)
private let success = Color(red: 31/255, green: 157/255, blue: 85/255)

private enum TransferStep { case idle, busy, check, done }

struct ImportPlaylistView: View {
    let checkPlaylist: (URL) async throws -> Playlist
    let transferSongs: ([Song]) async throws -> Void
    let onCancel: () -> Void
    let onDone: () -> Void

    @State private var link = ""
    @State private var playlist: Playlist?
    @State private var songs: [Song] = []
    @State private var checking = false
    @State private var editing = false
    @State private var step = TransferStep.idle
    @State private var errorText: String?
    @State private var attempt = 0

    // Explicit init so other files can create this view
    init(checkPlaylist: @escaping (URL) async throws -> Playlist,
         transferSongs: @escaping ([Song]) async throws -> Void,
         onCancel: @escaping () -> Void = {},
         onDone: @escaping () -> Void = {}) {
        self.checkPlaylist = checkPlaylist
        self.transferSongs = transferSongs
        self.onCancel = onCancel
        self.onDone = onDone
    }

    private var platform: String {
        let l = link.lowercased()
        if l.contains("spotify.com") { return "Spotify" }
        if l.contains("music.apple.com") { return "Apple Music" }
        if l.contains("music.youtube.com") { return "YouTube Music" }
        return "Playlist"
    }

    private var count: Int { songs.filter { $0.selected && $0.runtime != nil }.count }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            navBar
            Text("Import Playlist").font(.system(size: 34, weight: .bold))
            linkField
            if let errorText {
                HStack {
                    Text(errorText).foregroundColor(warning)
                    Spacer()
                    if playlist == nil { Button("Retry") { attempt += 1 } }
                }
                .font(.footnote)
            }
            ScrollView { content }
            transferButton
        }
        .padding(.horizontal, 16)
        .padding(.bottom, 12)
        .foregroundColor(.white)
        .tint(accent)
        .background(Color.black.ignoresSafeArea())
        .preferredColorScheme(.dark)
        .task(id: "\(attempt)|\(link)") { await check() }
    }

    private var navBar: some View {
        HStack {
            Button("Cancel") {
                if checking { link = "" } else { onCancel() }
            }
            Spacer()
            Button("Done", action: onDone).font(.body.bold())
        }
        .disabled(step != .idle)
        .padding(.top, 8)
    }

    private var linkField: some View {
        HStack(spacing: 12) {
            Image(systemName: "link").foregroundColor(.gray)
            TextField("Paste playlist link", text: $link)
                .keyboardType(.URL)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            Button {
                if let text = UIPasteboard.general.string { link = text }
            } label: {
                Image(systemName: "doc.on.clipboard")
            }
            .accessibilityLabel("Paste")
        }
        .padding(.horizontal, 15)
        .frame(height: 50)
        .glass(radius: 15)
        .disabled(step != .idle)
    }

    @ViewBuilder private var content: some View {
        if checking {
            checkingView
        } else if let playlist {
            results(playlist)
        } else {
            emptyView
        }
    }

    private var emptyView: some View {
        VStack(spacing: 10) {
            HStack(alignment: .top, spacing: 8) {
                Image(systemName: "info.circle").foregroundColor(accent)
                Text("Paste a playlist link from Spotify, Apple Music, YouTube Music or other platforms.")
                    .foregroundColor(.gray)
            }
            .font(.footnote)
            .frame(maxWidth: .infinity, alignment: .leading)
            Image(systemName: "music.note.list")
                .font(.system(size: 52))
                .foregroundColor(.gray)
                .padding(.top, 90)
            Text("No playlist yet").font(.title3.bold())
            Text("Paste a playlist link above\nto see your songs here.")
                .font(.subheadline)
                .foregroundColor(.gray)
                .multilineTextAlignment(.center)
        }
    }

    private var checkingView: some View {
        VStack(alignment: .leading, spacing: 18) {
            HStack(spacing: 12) {
                ProgressView()
                VStack(alignment: .leading) {
                    Text("Checking playlist…").font(.title3.bold())
                    Text("\(platform) link found · matching songs")
                        .font(.footnote)
                        .foregroundColor(.gray)
                }
            }
            SkeletonList()
        }
        .padding(.top, 8)
    }

    private func results(_ playlist: Playlist) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading) {
                    Text(playlist.name).font(.title3.bold())
                    Text("\(playlist.source) detected · \(playlist.matched) of \(playlist.total) matched")
                        .font(.footnote)
                        .foregroundColor(.gray)
                }
                Spacer()
                Button(editing ? "Save" : "Edit") { editing.toggle() }
                    .font(.footnote.bold())
                    .padding(.horizontal, 14)
                    .padding(.vertical, 6)
                    .glass(radius: 16)
                    .disabled(step != .idle)
            }
            LazyVStack(spacing: 0) {
                ForEach(songs) { song in
                    row(song)
                    if song.id != songs.last?.id {
                        Divider().overlay(line)
                    }
                }
            }
            .background(card)
            .clipShape(RoundedRectangle(cornerRadius: 15))
        }
    }

    private func row(_ song: Song) -> some View {
        Button {
            guard let i = songs.firstIndex(where: { $0.id == song.id }) else { return }
            if editing {
                songs.remove(at: i)
            } else if song.runtime != nil {
                songs[i].selected.toggle()
            }
        } label: {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(song.title).font(.callout)
                    Text("\(song.artist) · \(song.runtime ?? "Not found")")
                        .font(.footnote)
                        .foregroundColor(song.runtime == nil ? warning : .gray)
                }
                Spacer()
                if editing {
                    Image(systemName: "minus.circle.fill").foregroundColor(.red)
                } else if song.selected {
                    Image(systemName: "checkmark").foregroundColor(accent)
                }
            }
            .padding(.horizontal, 15)
            .frame(minHeight: 57)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(step != .idle)
    }

    private var transferButton: some View {
        GeometryReader { geo in
            let round = step == .busy || step == .check
            let green = step == .check || step == .done
            Button(action: transfer) {
                ZStack {
                    if step == .idle {
                        Text(checking ? "Checking…" : playlist == nil ? "Transfer Songs" : "Transfer \(count) Songs")
                    } else if step == .busy {
                        ProgressView().tint(.white)
                    } else {
                        // The check is centered alone first; adding the text slides it left
                        HStack(spacing: 8) {
                            Image(systemName: "checkmark")
                            if step == .done {
                                Text("\(count) Songs Transferred").transition(.opacity)
                            }
                        }
                    }
                }
                .font(.headline)
                .lineLimit(1)
                .frame(width: round ? 52 : geo.size.width, height: 52)
                .glass(radius: round ? 26 : 16, tint: (green ? success : accent).opacity(green ? 0.9 : 0.55))
                .shadow(color: (green ? success : accent).opacity(0.5), radius: 12)
            }
            .buttonStyle(.plain)
            .frame(width: geo.size.width)
        }
        .frame(height: 52)
        .opacity(step == .idle && (checking || editing || count == 0) ? 0.4 : 1)
        .allowsHitTesting(step == .idle && !checking && !editing && count > 0)
    }

    @MainActor private func check() async {
        playlist = nil
        songs = []
        editing = false
        errorText = nil
        checking = false

        var text = link.trimmingCharacters(in: .whitespacesAndNewlines)
        if text.isEmpty { return }
        if !text.lowercased().hasPrefix("http") { text = "https://" + text }
        guard let url = URL(string: text),
              url.host?.contains(".") == true,
              url.path.count > 1 else { return }

        do {
            try await Task.sleep(nanoseconds: 600_000_000)   // wait for typing to stop
            checking = true
            let result = try await checkPlaylist(url)
            try Task.checkCancellation()
            playlist = result
            songs = result.songs
            checking = false
        } catch {
            if Task.isCancelled { return }
            checking = false
            errorText = "Couldn't check this link."
        }
    }

    private func transfer() {
        let chosen = songs.filter { $0.selected && $0.runtime != nil }
        guard step == .idle, !chosen.isEmpty else { return }
        errorText = nil
        withAnimation(.spring(response: 0.5, dampingFraction: 0.75)) { step = .busy }

        Task { @MainActor in
            do {
                try await transferSongs(chosen)
                withAnimation(.spring()) { step = .check }
                try await Task.sleep(nanoseconds: 700_000_000)
                withAnimation(.spring(response: 0.55, dampingFraction: 0.8)) { step = .done }
                try await Task.sleep(nanoseconds: 2_300_000_000)
            } catch {
                errorText = "Transfer failed. Try again."
            }
            withAnimation(.spring()) { step = .idle }
        }
    }
}

private extension View {
    // Liquid Glass on iOS 26+, frosted material on older versions
    @ViewBuilder func glass(radius: CGFloat, tint: Color = .white.opacity(0.06)) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius)
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            self.glassEffect(.regular.tint(tint).interactive(), in: shape)
        } else {
            frosted(shape, tint)
        }
        #else
        frosted(shape, tint)
        #endif
    }

    func frosted(_ shape: RoundedRectangle, _ tint: Color) -> some View {
        self.background(tint, in: shape)
            .background(.ultraThinMaterial, in: shape)
            .overlay(shape.stroke(Color.white.opacity(0.3)))
    }
}

private struct SkeletonList: View {
    @State private var dim = false

    var body: some View {
        VStack(alignment: .leading, spacing: 26) {
            ForEach(0..<6, id: \.self) { i in
                HStack {
                    VStack(alignment: .leading, spacing: 8) {
                        Capsule().fill(line).frame(width: i % 2 == 0 ? 180 : 140, height: 11)
                        Capsule().fill(line).frame(width: 100, height: 9)
                    }
                    Spacer()
                    Circle().fill(line).frame(width: 16, height: 16)
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(card, in: RoundedRectangle(cornerRadius: 15))
        .opacity(dim ? 0.45 : 1)
        .onAppear {
            withAnimation(.easeInOut(duration: 0.8).repeatForever()) { dim = true }
        }
    }
}

// Preview with sample data
struct ImportPlaylistView_Previews: PreviewProvider {
    static var previews: some View {
        ImportPlaylistView(
            checkPlaylist: { _ in
                try await Task.sleep(nanoseconds: 1_500_000_000)
                return Playlist(name: "Today's Top Hits", source: "Spotify", matched: 44, total: 50, songs: [
                    Song("Blinding Lights", "The Weeknd", "3:20"),
                    Song("Levitating", "Dua Lipa", "3:23"),
                    Song("Midnight City", "M83", "4:03"),
                    Song("Nightcall", "Kavinsky", "4:18"),
                    Song("As It Was", "Harry Styles", "2:47"),
                    Song("Heat Waves", "Glass Animals", nil)
                ])
            },
            transferSongs: { _ in try await Task.sleep(nanoseconds: 2_000_000_000) }
        )
    }
}
