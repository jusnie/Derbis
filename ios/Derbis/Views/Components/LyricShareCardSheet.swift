import SwiftUI
import UIKit

enum LyricShareCardTheme: String, CaseIterable, Identifiable {
    case liquidGlass = "Liquid Glass"
    case artworkBloom = "Artwork Bloom"
    case pitchBlack = "OLED Black"
    case cleanWhite = "Clean White"

    var id: String { rawValue }
}

struct LyricShareCardSheet: View {
    let track: Track
    var selectedLines: [String] = [
        "Oh my God, look at that face",
        "You look like my next mistake",
        "Love's a game, wanna play?",
        "New money, suit and tie"
    ]

    @EnvironmentObject private var theme: ThemeManager
    @Environment(\.dismiss) private var dismiss
    @State private var cardTheme: LyricShareCardTheme = .liquidGlass
    @State private var sharePayload: LyricShareActivityPayload?

    var body: some View {
        NavigationStack {
            ZStack {
                PixelGraphPaperBackground()

                ScrollView(showsIndicators: false) {
                    VStack(spacing: 20) {
                        // Theme selector chips
                        HStack(spacing: 8) {
                            ForEach(LyricShareCardTheme.allCases) { t in
                                let active = cardTheme == t
                                Button {
                                    HapticsAndGesturesService.shared.playSelectionTick()
                                    cardTheme = t
                                } label: {
                                    Text(t.rawValue)
                                        .font(theme.font(size: 12.5, weight: active ? .bold : .semibold))
                                        .foregroundColor(active ? theme.onAccentText : theme.primaryText)
                                        .padding(.horizontal, 14)
                                        .padding(.vertical, 8)
                                        .derbisGlassCapsule(prominent: active)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.top, 8)

                        // Renderable Card Preview
                        LyricShareRenderableCard(
                            track: track,
                            lines: selectedLines,
                            theme: cardTheme
                        )
                        .frame(width: 320)
                        .shadow(color: Color.black.opacity(0.35), radius: 24, y: 12)

                        // Action Buttons
                        VStack(spacing: 12) {
                            Button {
                                HapticsAndGesturesService.shared.playControlTap(style: .medium)
                                renderAndShare()
                            } label: {
                                Label("Share Lyric Card", systemImage: "square.and.arrow.up")
                                    .font(theme.font(size: 15, weight: .bold))
                                    .foregroundColor(theme.onAccentText)
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 50)
                                    .background(theme.accent, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                            }
                            .buttonStyle(.plain)

                            Text("Export high-resolution image ready for Instagram Stories, Messages & Photos")
                                .font(theme.font(size: 11.5, weight: .regular))
                                .foregroundColor(theme.secondaryText)
                                .multilineTextAlignment(.center)
                        }
                        .padding(.horizontal, 24)
                        .padding(.bottom, 24)
                    }
                }
            }
            .navigationTitle("Share Lyrics to Image")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Done") { dismiss() }
                        .font(theme.font(size: 15, weight: .semibold))
                        .foregroundColor(theme.accent)
                }
            }
            .sheet(item: $sharePayload) { item in
                LyricShareActivitySheet(image: item.image)
            }
        }
    }

    private func renderAndShare() {
        let viewToRender = LyricShareRenderableCard(
            track: track,
            lines: selectedLines,
            theme: cardTheme
        )
        .frame(width: 1080 / 3, height: 1350 / 3) // standard 4:5 Instagram story/feed export scale

        let renderer = ImageRenderer(content: viewToRender)
        renderer.scale = 3.0
        if let rendered = renderer.uiImage {
            sharePayload = LyricShareActivityPayload(image: rendered)
        }
    }
}

// MARK: - Lyric Share Renderable Card View
struct LyricShareRenderableCard: View {
    let track: Track
    let lines: [String]
    let theme: LyricShareCardTheme

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            // Card Header: Track & Artist Info
            HStack(spacing: 12) {
                // Album Art
                let fixtureArt = HomeArtFixture.image(named: "art-fictional-1")
                Group {
                    if let img = fixtureArt {
                        Image(uiImage: img)
                            .resizable()
                            .aspectRatio(contentMode: .fill)
                    } else {
                        Color.blue
                    }
                }
                .frame(width: 46, height: 46)
                .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
                .shadow(color: Color.black.opacity(0.2), radius: 6, y: 3)

                VStack(alignment: .leading, spacing: 2) {
                    Text(track.title)
                        .font(.system(size: 14.5, weight: .bold))
                        .foregroundColor(textColor)
                        .lineLimit(1)

                    Text(track.artist)
                        .font(.system(size: 12.5, weight: .medium))
                        .foregroundColor(subtextColor)
                        .lineLimit(1)
                }

                Spacer()

                // Apple Lossless / Derbis capsule tag
                HStack(spacing: 4) {
                    Image(systemName: "waveform")
                        .font(.system(size: 9, weight: .bold))
                    Text("Lossless")
                        .font(.system(size: 9.5, weight: .bold))
                }
                .foregroundColor(textColor.opacity(0.85))
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(
                    Capsule()
                        .fill(textColor.opacity(0.12))
                )
            }

            // Lyric Lines Body
            VStack(alignment: .leading, spacing: 10) {
                ForEach(lines, id: \.self) { line in
                    Text(line)
                        .font(.system(size: 19, weight: .bold, design: .rounded))
                        .foregroundColor(textColor)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.vertical, 8)

            Spacer(minLength: 12)

            // Card Footer Watermark
            HStack(spacing: 6) {
                DerbisDiamondMark(color: textColor.opacity(0.75), size: 14)
                Text("Derbis Music")
                    .font(.system(size: 11, weight: .bold, design: .monospaced))
                    .foregroundColor(textColor.opacity(0.75))
                Spacer()
                Text("Lyrics by Musixmatch")
                    .font(.system(size: 9.5, weight: .medium))
                    .foregroundColor(subtextColor)
            }
        }
        .padding(22)
        .frame(minHeight: 380)
        .background(cardBackground)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 24, style: .continuous)
                .strokeBorder(
                    LinearGradient(
                        colors: [
                            Color.white.opacity(theme == .cleanWhite ? 0.6 : 0.28),
                            Color.white.opacity(0.06)
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    ),
                    lineWidth: 1
                )
        )
    }

    private var textColor: Color {
        switch theme {
        case .cleanWhite: return Color(hex: 0x111111)
        default: return Color.white
        }
    }

    private var subtextColor: Color {
        switch theme {
        case .cleanWhite: return Color(hex: 0x666666)
        default: return Color.white.opacity(0.70)
        }
    }

    @ViewBuilder
    private var cardBackground: some View {
        switch theme {
        case .liquidGlass:
            ZStack {
                Color(hex: 0x12141A)
                LinearGradient(
                    colors: [
                        Color(hex: 0x2A3B5C).opacity(0.85),
                        Color(hex: 0x1A2234).opacity(0.92),
                        Color(hex: 0x0E1118)
                    ],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
                Circle()
                    .fill(Color(hex: 0x377AFF).opacity(0.35))
                    .blur(radius: 45)
                    .offset(x: -60, y: -60)
            }
        case .artworkBloom:
            ZStack {
                Color(hex: 0x2D1B36)
                RadialGradient(
                    colors: [
                        Color(hex: 0x9B30FF).opacity(0.65),
                        Color(hex: 0x4A154B).opacity(0.85),
                        Color(hex: 0x180A20)
                    ],
                    center: .topLeading,
                    startRadius: 20,
                    endRadius: 360
                )
            }
        case .pitchBlack:
            Color.black
        case .cleanWhite:
            Color.white
        }
    }
}

// MARK: - Activity Sheet Helper
private struct LyricShareActivityPayload: Identifiable {
    let id = UUID()
    let image: UIImage
}

private struct LyricShareActivitySheet: UIViewControllerRepresentable {
    let image: UIImage

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: [image], applicationActivities: nil)
    }

    func updateUIViewController(_ uiViewController: UIActivityViewController, context: Context) {}
}
