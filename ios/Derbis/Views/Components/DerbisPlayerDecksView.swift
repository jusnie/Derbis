import SwiftUI

struct DerbisDeckArtworkStage: View {
    let deck: DerbisPlayerDeck
    let track: Track
    let side: CGFloat
    let activeMotionAsset: MotionCanvasAsset?
    let isPlaying: Bool
    let accent: Color

    @EnvironmentObject private var theme: ThemeManager

    var body: some View {
        switch deck {
        case .flow:
            flowLeafStage
        case .poster:
            classicStage
        case .vinyl:
            vinylTurntableStage
        case .sleeve:
            sleeveCardStage
        case .frost:
            frostFrameStage
        case .pixel:
            pixelBlockStage
        case .appleMusic13:
            appleMusic13Stage
        }
    }

    private var flowLeafStage: some View {
        let isDefaultFlat = theme.skin == .derbisDefault
        let leafRBig = isDefaultFlat ? 12 : min(52, side * 0.17)
        let leafRSmall = isDefaultFlat ? 12 : min(20, side * 0.065)
        let leaf = AsymmetricLeafShape(
            topLeading: leafRBig,
            bottomLeading: leafRSmall,
            bottomTrailing: leafRBig,
            topTrailing: leafRSmall
        )

        return ZStack {
            if !isDefaultFlat {
                leaf
                    .fill(
                        LinearGradient(
                            colors: [accent.opacity(0.28), theme.secondaryAccent.opacity(0.20)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .frame(width: side + 8, height: side + 8)
                    .blur(radius: isPlaying ? 12 : 5)
            }

            ZStack {
                AsyncImage(url: track.displayArtworkURL) { phase in
                    switch phase {
                    case .success(let img):
                        img.resizable().scaledToFill()
                    default:
                        ZStack {
                            theme.elevatedSurface
                            DerbisDiamondMark(color: accent, size: side * 0.24)
                        }
                    }
                }
                .frame(width: side, height: side)

                if theme.backdropStyle == .animated,
                   theme.motionCanvasStyle == .framed,
                   let motion = activeMotionAsset {
                    LoopingMotionVideoView(url: motion.playbackURL)
                        .id(motion.playbackURL.absoluteString)
                        .frame(width: side, height: side)
                }
            }
            .clipShape(leaf)
            .overlay(
                Group {
                    if !isDefaultFlat {
                        leaf.stroke(
                            LinearGradient(
                                colors: [
                                    Color.white.opacity(0.32),
                                    accent.opacity(0.45),
                                    theme.secondaryAccent.opacity(0.28)
                                ],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            ),
                            lineWidth: 1.3
                        )
                    }
                }
            )
            .shadow(color: Color.black.opacity(isDefaultFlat ? 0.52 : 0.46), radius: isDefaultFlat ? 24 : (isPlaying ? 22 : 12), x: 0, y: isDefaultFlat ? 12 : 10)
            .scaleEffect(isDefaultFlat ? 1.0 : (isPlaying ? 1.0 : 0.94))
            .animation(isDefaultFlat ? nil : .spring(response: 0.42, dampingFraction: 0.78), value: isPlaying)
        }
    }

    private var vinylTurntableStage: some View {
        let platter = side
        let labelSize = platter * 0.44

        return TimelineView(.animation(minimumInterval: 1.0 / 30.0, paused: !isPlaying)) { timeline in
            let angle = isPlaying ? (timeline.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 9.0) / 9.0) * 360.0 : 0.0

            ZStack(alignment: .topTrailing) {
                ZStack {
                    Circle()
                        .fill(
                            RadialGradient(
                                colors: [
                                    Color(hex: 0x22232A),
                                    Color(hex: 0x0C0D12),
                                    Color(hex: 0x1A1B22),
                                    Color(hex: 0x08080B)
                                ],
                                center: .center,
                                startRadius: labelSize * 0.45,
                                endRadius: platter * 0.5
                            )
                        )
                        .frame(width: platter, height: platter)
                        .overlay(
                            ZStack {
                                ForEach([0.56, 0.66, 0.76, 0.86, 0.94], id: \.self) { ratio in
                                    Circle()
                                        .stroke(Color.white.opacity(0.065), lineWidth: 0.7)
                                        .frame(width: platter * ratio, height: platter * ratio)
                                }
                                Circle()
                                    .stroke(
                                        AngularGradient(
                                            colors: [
                                                Color.white.opacity(0.02),
                                                Color.white.opacity(0.18),
                                                Color.white.opacity(0.02),
                                                accent.opacity(0.16),
                                                Color.white.opacity(0.02)
                                            ],
                                            center: .center
                                        ),
                                        lineWidth: platter * 0.22
                                    )
                                    .frame(width: platter * 0.72, height: platter * 0.72)
                            }
                        )
                        .shadow(color: Color.black.opacity(0.55), radius: 20, x: 0, y: 12)

                    TrackArtworkView(
                        url: track.displayArtworkURL,
                        size: labelSize,
                        cornerRadius: labelSize * 0.5
                    )
                    .overlay(Circle().stroke(accent.opacity(0.6), lineWidth: 2))

                    Circle()
                        .fill(Color(hex: 0x050507))
                        .frame(width: 12, height: 12)
                        .overlay(Circle().stroke(Color.white.opacity(0.45), lineWidth: 1))
                }
                .rotationEffect(.degrees(angle))

                RoundedRectangle(cornerRadius: 4, style: .continuous)
                    .fill(
                        LinearGradient(
                            colors: [Color.white.opacity(0.85), Color(hex: 0x64748B)],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    )
                    .frame(width: 5, height: platter * 0.36)
                    .rotationEffect(.degrees(isPlaying ? 22 : 6), anchor: .top)
                    .offset(x: -10, y: 8)
                    .animation(.spring(response: 0.45, dampingFraction: 0.76), value: isPlaying)
            }
        }
    }

    private var sleeveCardStage: some View {
        let artSide = max(112, side - 26)
        return VStack(spacing: 8) {
            ZStack(alignment: .bottomLeading) {
                TrackArtworkView(
                    url: track.displayArtworkURL,
                    size: artSide,
                    cornerRadius: 16
                )
                HStack(spacing: 5) {
                    DerbisDiamondMark(color: accent, size: 11)
                    Text(track.codecBadge)
                        .font(.system(size: 9.5, weight: .black, design: .monospaced))
                        .foregroundColor(.white)
                }
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(Capsule().fill(Color.black.opacity(0.65)))
                .padding(10)
            }
        }
        .padding(12)
        .background(
            RoundedRectangle(cornerRadius: 24, style: .continuous)
                .fill(Color.white.opacity(0.08))
                .overlay(
                    RoundedRectangle(cornerRadius: 24, style: .continuous)
                        .stroke(Color.white.opacity(0.18), lineWidth: 1)
                )
        )
        .shadow(color: Color.black.opacity(0.42), radius: 18, x: 0, y: 10)
    }

    private var frostFrameStage: some View {
        ZStack {
            TrackArtworkView(
                url: track.displayArtworkURL,
                size: side,
                cornerRadius: 28
            )
            .overlay(
                RoundedRectangle(cornerRadius: 28, style: .continuous)
                    .strokeBorder(
                        LinearGradient(
                            colors: [Color.white.opacity(0.46), Color.white.opacity(0.08), accent.opacity(0.32)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: 1.2
                    )
            )
            .shadow(color: accent.opacity(0.24), radius: 22, x: 0, y: 10)
        }
    }

    private var pixelBlockStage: some View {
        ZStack {
            Rectangle()
                .fill(Color(hex: 0x5B2338, opacity: 0.34))
                .frame(width: side, height: side)
                .offset(x: 6, y: 6)

            TrackArtworkView(
                url: track.displayArtworkURL,
                size: side,
                cornerRadius: 0
            )
            .overlay(
                Rectangle()
                    .stroke(theme.isPixelSkin ? theme.border : Color.white, lineWidth: 2.5)
            )
        }
    }

    private var classicStage: some View {
        TrackArtworkView(
            url: track.displayArtworkURL,
            size: side,
            cornerRadius: 20
        )
        .shadow(color: Color.black.opacity(0.45), radius: isPlaying ? 22 : 11, x: 0, y: isPlaying ? 12 : 6)
        .scaleEffect(isPlaying ? 1.0 : 0.91)
        .animation(.spring(response: 0.42, dampingFraction: 0.78), value: isPlaying)
    }

    private var appleMusic13Stage: some View {
        classicStage
            .offset(y: 40)
    }
}

struct DerbisFlowStudioChipBar: View {
    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var theme: ThemeManager
    @ObservedObject private var fx = AudioEffectsEngine.shared

    let fgPrimary: Color
    let fgSecondary: Color
    let forceGlass: Bool
    let onOpenStudioFX: () -> Void
    let onOpenSimilar: () -> Void

    var body: some View {
        let pixel = theme.isPixelSkin
        return HStack(spacing: pixel ? 6 : 8) {
            studioChip(
                icon: "infinity",
                label: pixel ? "Radio" : (player.endlessListeningEnabled ? "Endless" : "Radio Off"),
                active: player.endlessListeningEnabled
            ) {
                HapticsAndGesturesService.shared.playSelectionTick()
                let next = !player.endlessListeningEnabled
                player.setEndlessListeningEnabled(next)
                theme.endlessRadioEnabled = next
            }

            studioChip(
                icon: "speedometer",
                label: String(format: "%.2gx", fx.playbackSpeed),
                active: abs(fx.playbackSpeed - 1.0) > 0.01
            ) {
                HapticsAndGesturesService.shared.playSelectionTick()
                let presets: [Double] = [1.0, 1.10, 1.25, 0.90]
                if let idx = presets.firstIndex(where: { abs($0 - fx.playbackSpeed) < 0.03 }) {
                    fx.playbackSpeed = presets[(idx + 1) % presets.count]
                } else {
                    fx.playbackSpeed = 1.0
                }
            }

            studioChip(
                icon: fx.singEnabled ? "mic.slash.fill" : "mic.fill",
                label: pixel ? "Vocal" : (fx.singEnabled ? "Sing \(Int((fx.singVocalLevel * 100).rounded()))%" : "Vocal Cut"),
                active: fx.singEnabled
            ) {
                HapticsAndGesturesService.shared.playControlTap(style: .light)
                fx.singEnabled.toggle()
            }

            Menu {
                Section("Sleep Timer") {
                    ForEach(SleepTimerOption.allCases) { opt in
                        Button(opt.label) {
                            player.setSleepTimer(opt)
                        }
                    }
                }
                Section("More") {
                    Button {
                        onOpenSimilar()
                    } label: {
                        Label("Similar Songs (\(player.similarTracks.count))", systemImage: "sparkles")
                    }
                    Button {
                        onOpenStudioFX()
                    } label: {
                        Label("32-bit Mix Lab & EQ", systemImage: "slider.vertical.3")
                    }
                }
            } label: {
                let timerActive = player.sleepTimerRemainingSec != nil
                HStack(spacing: 4) {
                    Image(systemName: timerActive ? "moon.zzz.fill" : "sparkles")
                        .font(.system(size: pixel ? 10 : 10.5, weight: .bold))
                    Text(
                        player.sleepTimerRemainingSec.map { "\(max(1, $0 / 60))m" }
                            ?? (pixel ? "Audio" : "Similar")
                    )
                    .font(theme.font(size: pixel ? 10 : 11, weight: .bold))
                    .lineLimit(1)
                }
                .foregroundColor(pixel ? (timerActive ? Color.white : theme.primaryText) : (timerActive ? theme.onAccentText : fgPrimary.opacity(0.92)))
                .frame(maxWidth: .infinity)
                .padding(.vertical, pixel ? 6.5 : 7.5)
                .background(
                    Group {
                        if pixel {
                            Rectangle()
                                .fill(timerActive ? theme.accent : theme.surface)
                                .overlay(Rectangle().stroke(theme.border, lineWidth: 1.5))
                        }
                    }
                )
                .modifier(DerbisChipGlassIfNotPixel(isPixel: pixel, prominent: timerActive, forceGlass: forceGlass))
            }
        }
    }

    private func studioChip(
        icon: String,
        label: String,
        active: Bool,
        action: @escaping () -> Void
    ) -> some View {
        let pixel = theme.isPixelSkin
        return Button(action: action) {
            HStack(spacing: 4) {
                Image(systemName: icon)
                    .font(.system(size: pixel ? 10 : 10.5, weight: .bold))
                Text(label)
                    .font(theme.font(size: pixel ? 10 : 11, weight: .bold))
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
            }
            .foregroundColor(pixel ? (active ? Color.white : theme.primaryText) : (active ? theme.onAccentText : fgPrimary.opacity(0.90)))
            .frame(maxWidth: .infinity)
            .padding(.vertical, pixel ? 6.5 : 7.5)
            .background(
                Group {
                    if pixel {
                        Rectangle()
                            .fill(active ? theme.accent : theme.surface)
                            .overlay(Rectangle().stroke(theme.border, lineWidth: 1.5))
                    }
                }
            )
            .modifier(DerbisChipGlassIfNotPixel(isPixel: pixel, prominent: active, forceGlass: forceGlass))
        }
        .buttonStyle(.plain)
    }
}

private struct DerbisChipGlassIfNotPixel: ViewModifier {
    let isPixel: Bool
    let prominent: Bool
    let forceGlass: Bool

    func body(content: Content) -> some View {
        if isPixel {
            content
        } else {
            content.derbisGlassCapsule(prominent: prominent, forceGlassOverBackdrop: forceGlass)
        }
    }
}

struct DerbisDeckScrubberView<CenterAccessory: View>: View {
    @ObservedObject private var clock = PlaybackClock.shared
    private let haptics = HapticsAndGesturesService.shared

    let deck: DerbisPlayerDeck
    let trackId: String
    @Binding var isScrubbing: Bool
    @Binding var scrubTime: Double
    @Binding var lastScrubNotch: Int
    let accentColor: Color
    let railColor: Color
    let fgSecondary: Color
    let labelFont: Font
    let onSeekCommit: (Double) -> Void
    @ViewBuilder let centerAccessory: () -> CenterAccessory

    private func pseudoBarHeight(index: Int, count: Int) -> CGFloat {
        var hash = trackId.utf8.reduce(2166136261 as UInt64) { ($0 ^ UInt64($1)) &* 16777619 }
        hash ^= UInt64(index &* 1315423911)
        let norm = Double(hash % 100) / 100.0
        let envelope = sin(Double(index) / Double(max(1, count - 1)) * .pi)
        return CGFloat(0.28 + 0.72 * (0.45 * norm + 0.55 * envelope))
    }

    var body: some View {
        let total = max(1.0, clock.duration)
        let displayed = isScrubbing ? scrubTime : min(clock.currentTime, total)
        let progress = min(1.0, max(0.0, displayed / total))

        VStack(spacing: 7) {
            if deck == .appleMusic13 {
                Slider(
                    value: Binding(
                        get: { displayed },
                        set: { newVal in
                            scrubTime = newVal
                            if isScrubbing {
                                haptics.playScrubberNotchIfNeeded(
                                    progress: newVal / total,
                                    lastNotch: &lastScrubNotch
                                )
                            }
                        }
                    ),
                    in: 0...total,
                    onEditingChanged: { editing in
                        isScrubbing = editing
                        if editing {
                            scrubTime = displayed
                            lastScrubNotch = Int(((displayed / total) * 10.0).rounded(.down))
                            haptics.playControlTap(style: .soft, scale: 0.6)
                        } else {
                            lastScrubNotch = -1
                            haptics.playControlTap(style: .light, scale: 0.75)
                            onSeekCommit(scrubTime)
                        }
                    }
                )
                .tint(accentColor)
            } else {
                GeometryReader { geo in
                    let width = max(1, geo.size.width)
                    ZStack(alignment: .leading) {
                        if deck == .pixel {
                            let segCount = 24
                            HStack(spacing: 3) {
                                ForEach(0..<segCount, id: \.self) { idx in
                                    let lit = Double(idx + 1) / Double(segCount) <= progress + 0.02
                                    Rectangle()
                                        .fill(lit ? accentColor : railColor)
                                        .frame(maxWidth: .infinity, maxHeight: isScrubbing ? 14 : 11)
                                }
                            }
                        } else if deck == .flow || deck == .sleeve {
                            let barCount = 38
                            HStack(alignment: .center, spacing: 3) {
                                ForEach(0..<barCount, id: \.self) { idx in
                                    let ratio = Double(idx) / Double(max(1, barCount - 1))
                                    let lit = ratio <= progress
                                    let h = pseudoBarHeight(index: idx, count: barCount) * (isScrubbing ? 24 : 20)
                                    Capsule()
                                        .fill(lit ? accentColor : railColor)
                                        .frame(maxWidth: .infinity)
                                        .frame(height: max(4, h))
                                }
                            }
                        } else {
                            Capsule()
                                .fill(railColor)
                                .frame(height: isScrubbing ? 10 : 7)
                            Capsule()
                                .fill(accentColor)
                                .frame(width: width * progress, height: isScrubbing ? 10 : 7)
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .contentShape(Rectangle())
                    .gesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { value in
                                let pct = min(1.0, max(0.0, Double(value.location.x / width)))
                                if !isScrubbing {
                                    isScrubbing = true
                                    lastScrubNotch = Int((pct * 10.0).rounded(.down))
                                    haptics.playControlTap(style: .soft, scale: 0.6)
                                }
                                scrubTime = pct * total
                                haptics.playScrubberNotchIfNeeded(progress: pct, lastNotch: &lastScrubNotch)
                            }
                            .onEnded { value in
                                let pct = min(1.0, max(0.0, Double(value.location.x / width)))
                                let target = pct * total
                                scrubTime = target
                                isScrubbing = false
                                lastScrubNotch = -1
                                haptics.playControlTap(style: .light, scale: 0.75)
                                onSeekCommit(target)
                            }
                    )
                }
                .frame(height: 26)
                .animation(.easeOut(duration: 0.16), value: isScrubbing)
            }

            HStack {
                Text(TimeFormatting.clockString(seconds: displayed))
                    .font(labelFont)
                    .foregroundColor(fgSecondary)
                    .monospacedDigit()

                Spacer()

                centerAccessory()

                Spacer()

                Text("-\(TimeFormatting.clockString(seconds: max(0, total - displayed)))")
                    .font(labelFont)
                    .foregroundColor(fgSecondary)
                    .monospacedDigit()
            }
        }
    }
}

struct SimilarSongsSheet: View {
    let seedTrack: Track

    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var library: LibraryStore
    @EnvironmentObject private var theme: ThemeManager
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                PixelGraphPaperBackground()

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 16) {
                        HStack(spacing: 12) {
                            TrackArtworkView(url: seedTrack.displayArtworkURL, size: 54, cornerRadius: theme.artworkRadius)
                            VStack(alignment: .leading, spacing: 3) {
                                Text("SEED TRACK")
                                    .font(theme.font(size: 10, weight: .bold))
                                    .tracking(1.1)
                                    .foregroundColor(theme.accent)
                                Text(seedTrack.title)
                                    .font(theme.font(size: 15, weight: .bold))
                                    .foregroundColor(theme.primaryText)
                                    .lineLimit(1)
                                Text(seedTrack.artist)
                                    .font(theme.font(size: 12.5))
                                    .foregroundColor(theme.secondaryText)
                                    .lineLimit(1)
                            }
                            Spacer()
                            Button {
                                HapticsAndGesturesService.shared.playControlTap(style: .medium)
                                player.startSongRadio(from: seedTrack)
                                dismiss()
                            } label: {
                                Label("Start Radio", systemImage: "infinity")
                                    .font(theme.font(size: 12.5, weight: .bold))
                                    .foregroundColor(theme.onAccentText)
                                    .padding(.horizontal, 13)
                                    .padding(.vertical, 8)
                                    .derbisGlassCapsule(prominent: true)
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(14)
                        .derbisCard(elevated: true)

                        if player.isLoadingSimilarTracks && player.similarTracks.isEmpty {
                            HStack {
                                Spacer()
                                ProgressView().tint(theme.accent).padding(.vertical, 28)
                                Spacer()
                            }
                        } else if player.similarTracks.isEmpty {
                            Text("Play a song with an active connection to surface similar cuts.")
                                .font(theme.font(size: 13))
                                .foregroundColor(theme.secondaryText)
                                .frame(maxWidth: .infinity, alignment: .center)
                                .padding(24)
                                .derbisCard()
                        } else {
                            VStack(spacing: 2) {
                                ForEach(player.similarTracks) { item in
                                    TrackRowView(track: item, contextQueue: [seedTrack] + player.similarTracks)
                                }
                            }
                            .padding(.vertical, 6)
                            .derbisCard()
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 10)
                    .padding(.bottom, 32)
                }
            }
            .navigationTitle("Similar Songs")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                        .font(theme.font(size: 15, weight: .bold))
                        .foregroundColor(theme.accent)
                }
            }
        }
    }
}

struct DerbisPosterArcShape: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: .zero)
        path.addLine(to: CGPoint(x: rect.width, y: 0))
        path.addLine(to: CGPoint(x: rect.width, y: rect.height * 0.74))
        path.addQuadCurve(
            to: CGPoint(x: 0, y: rect.height * 0.98),
            control: CGPoint(x: rect.width * 0.56, y: rect.height * 0.96)
        )
        path.closeSubpath()
        return path
    }
}

struct DerbisPosterPlayerView: View {
    let track: Track
    let onDismiss: () -> Void
    let onOpenLyrics: () -> Void
    let onOpenQueue: () -> Void
    let onOpenPipeline: () -> Void
    let onOpenMore: () -> Void

    @EnvironmentObject private var theme: ThemeManager
    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var library: LibraryStore
    @State private var dragFraction: Double? = nil

    private var liveFraction: Double {
        if let dragFraction { return dragFraction }
        guard player.duration > 0 else { return 0 }
        return min(1, max(0, player.currentTime / player.duration))
    }

    private var lyricLines: [LyricLine] {
        player.currentLyrics?.lines ?? []
    }

    private var activeLyricIndex: Int? {
        if let active = player.activeLyricIndex, lyricLines.indices.contains(active) {
            return active
        }
        guard !lyricLines.isEmpty else { return nil }
        let t = player.currentTime
        return lyricLines.lastIndex(where: { $0.startTimeSec <= t + 0.15 })
    }

    var body: some View {
        GeometryReader { geo in
            let artHeight = min(420, max(240, geo.size.height * 0.45))
            let pastelAccent = theme.accent.opacity(0.95)
            let pillFill = Color.white.opacity(0.14)

            ZStack {
                LinearGradient(
                    colors: [
                        player.ambientPrimary.opacity(0.45),
                        Color(hex: 0x18232B),
                        Color(hex: 0x0A0F14)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .ignoresSafeArea()

                VStack(spacing: 0) {
                    ZStack(alignment: .bottom) {
                        ZStack(alignment: .topLeading) {
                            AsyncImage(url: track.displayArtworkURL) { phase in
                                switch phase {
                                case .success(let image):
                                    image.resizable().scaledToFill()
                                default:
                                    theme.elevatedSurface
                                }
                            }
                            .frame(width: geo.size.width, height: artHeight)
                            .clipped()
                            .clipShape(DerbisPosterArcShape())

                            LinearGradient(
                                colors: [Color.black.opacity(0.45), .clear],
                                startPoint: .top,
                                endPoint: .bottom
                            )
                            .frame(height: 88)

                            Button(action: onDismiss) {
                                Image(systemName: "chevron.down")
                                    .font(.system(size: 16, weight: .bold))
                                    .foregroundColor(.white)
                                    .frame(width: 36, height: 36)
                                    .background(Color.black.opacity(0.32), in: Circle())
                            }
                            .padding(.top, max(12, geo.safeAreaInsets.top + 4))
                            .padding(.leading, 16)
                        }

                        posterArcScrubber(width: geo.size.width, accent: pastelAccent)
                            .frame(height: 98)
                    }
                    .frame(height: artHeight)

                    HStack(alignment: .bottom, spacing: 12) {
                        VStack(alignment: .leading, spacing: 10) {
                            posterLyricsBlock
                            Spacer(minLength: 4)
                            VStack(alignment: .leading, spacing: 3) {
                                Text(track.title)
                                    .font(theme.font(size: 26, weight: .heavy))
                                    .foregroundColor(pastelAccent)
                                    .lineLimit(2)
                                Text(track.artist)
                                    .font(theme.font(size: 15, weight: .medium))
                                    .foregroundColor(Color.white.opacity(0.74))
                                    .lineLimit(1)
                                Text("Playing from \(track.source.rawValue.capitalized)")
                                    .font(theme.font(size: 11.5, weight: .semibold))
                                    .foregroundColor(pastelAccent.opacity(0.85))
                                    .lineLimit(1)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)

                        VStack(spacing: 10) {
                            posterRailButton(icon: "ellipsis", tint: pastelAccent, fill: pillFill, action: onOpenMore)
                            posterRailButton(
                                icon: library.isLiked(track) ? "heart.fill" : "heart",
                                tint: library.isLiked(track) ? pastelAccent : Color.white.opacity(0.88),
                                fill: pillFill
                            ) {
                                library.toggleLike(track)
                            }
                            posterRailButton(icon: "backward.fill", tint: pastelAccent, fill: pillFill) {
                                player.skipPrevious()
                            }
                            Button {
                                player.togglePlayPause()
                            } label: {
                                Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                                    .font(.system(size: 20, weight: .bold))
                                    .foregroundColor(pastelAccent)
                                    .frame(width: 48, height: 48)
                                    .background(pillFill, in: Circle())
                            }
                            .buttonStyle(.plain)
                            posterRailButton(icon: "forward.fill", tint: pastelAccent, fill: pillFill) {
                                player.skipNext()
                            }
                        }
                    }
                    .padding(.horizontal, 18)
                    .padding(.top, 8)
                    .frame(maxHeight: .infinity, alignment: .bottom)

                    VStack(spacing: 10) {
                        Button(action: onOpenPipeline) {
                            HStack(spacing: 6) {
                                Image(systemName: "waveform")
                                    .font(.system(size: 10, weight: .bold))
                                Text(track.codecBadge)
                                    .font(.system(size: 10.5, weight: .bold, design: .monospaced))
                            }
                            .foregroundColor(Color.white.opacity(0.90))
                            .padding(.horizontal, 10)
                            .padding(.vertical, 4)
                            .background(pillFill, in: RoundedRectangle(cornerRadius: 6))
                        }
                        .buttonStyle(.plain)

                        HStack {
                            Button(action: onOpenLyrics) {
                                Image(systemName: "quote.bubble")
                                    .font(.system(size: 20))
                                    .foregroundColor(Color.white.opacity(0.78))
                            }
                            Spacer()
                            Button(action: onOpenPipeline) {
                                Image(systemName: "airplayaudio")
                                    .font(.system(size: 20))
                                    .foregroundColor(Color.white.opacity(0.78))
                            }
                            Spacer()
                            Button(action: onOpenQueue) {
                                Image(systemName: "list.bullet")
                                    .font(.system(size: 20))
                                    .foregroundColor(Color.white.opacity(0.78))
                            }
                        }
                        .padding(.horizontal, 36)
                    }
                    .padding(.top, 10)
                    .padding(.bottom, max(16, geo.safeAreaInsets.bottom + 8))
                }
            }
        }
    }

    @ViewBuilder
    private var posterLyricsBlock: some View {
        Button(action: onOpenLyrics) {
            VStack(alignment: .leading, spacing: 5) {
                if let idx = activeLyricIndex {
                    let current = lyricLines[idx]
                    Text(current.text)
                        .font(theme.font(size: 22, weight: .heavy))
                        .foregroundColor(.white)
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)

                    let upcoming = lyricLines.dropFirst(idx + 1).prefix(2)
                    ForEach(Array(upcoming), id: \.id) { line in
                        Text(line.text)
                            .font(theme.font(size: 19, weight: .bold))
                            .foregroundColor(Color.white.opacity(0.34))
                            .lineLimit(1)
                    }

                    if let sub = current.pronunciation ?? current.translation, !sub.isEmpty {
                        Text(sub)
                            .font(theme.font(size: 12.5, weight: .medium))
                            .foregroundColor(Color.white.opacity(0.68))
                            .lineLimit(1)
                            .padding(.top, 2)
                    }
                } else {
                    Text("Tap for synced lyrics")
                        .font(theme.font(size: 18, weight: .bold))
                        .foregroundColor(Color.white.opacity(0.42))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .buttonStyle(.plain)
    }

    private func posterArcScrubber(width: CGFloat, accent: Color) -> some View {
        let elapsed: Double = {
            if let drag = dragFraction, player.duration > 0 {
                return drag * player.duration
            }
            return player.currentTime
        }()
        let remaining = max(0, player.duration - elapsed)
        return ZStack {
            Canvas { context, size in
                let start = CGPoint(x: size.width * 0.09, y: size.height * 0.90)
                let control = CGPoint(x: size.width * 0.56, y: size.height * 0.82)
                let end = CGPoint(x: size.width * 0.91, y: size.height * 0.14)
                var full = Path()
                full.move(to: start)
                full.addQuadCurve(to: end, control: control)
                context.stroke(full, with: .color(Color.white.opacity(0.24)), style: StrokeStyle(lineWidth: 4, lineCap: .round))

                let frac = CGFloat(liveFraction)
                if frac > 0.002 {
                    let active = full.trimmedPath(from: 0, to: frac)
                    context.stroke(active, with: .color(accent), style: StrokeStyle(lineWidth: 4.5, lineCap: .round))
                }
            }
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let frac = Double((value.location.x - 16) / max(1, width - 32))
                        dragFraction = min(1, max(0, frac))
                    }
                    .onEnded { value in
                        let frac = min(1, max(0, Double((value.location.x - 16) / max(1, width - 32))))
                        dragFraction = nil
                        if player.duration > 0 {
                            player.seek(to: frac * player.duration)
                        }
                    }
            )

            VStack {
                HStack {
                    Spacer()
                    Text("-\(formatPosterClock(remaining))")
                        .font(.system(size: 11, weight: .semibold, design: .monospaced))
                        .foregroundColor(Color.white.opacity(0.74))
                }
                Spacer()
                HStack {
                    Text(formatPosterClock(elapsed))
                        .font(.system(size: 11, weight: .semibold, design: .monospaced))
                        .foregroundColor(Color.white.opacity(0.74))
                    Spacer()
                }
            }
            .padding(.horizontal, 12)
        }
    }

    private func posterRailButton(icon: String, tint: Color, fill: Color, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 18, weight: .semibold))
                .foregroundColor(tint)
                .frame(width: 44, height: 44)
                .background(fill, in: Circle())
        }
        .buttonStyle(.plain)
    }

    private func formatPosterClock(_ seconds: Double) -> String {
        let s = max(0, Int(seconds))
        return String(format: "%d:%02d", s / 60, s % 60)
    }
}

struct DerbisAudioPipelineSheet: View {
    let track: Track
    let onOpenAudioStudio: () -> Void

    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var theme: ThemeManager

    var body: some View {
        NavigationStack {
            ZStack {
                theme.background.ignoresSafeArea()
                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 14) {
                        VStack(alignment: .leading, spacing: 10) {
                            HStack {
                                Text("AUDIO PIPELINE")
                                    .font(.system(size: 11, weight: .bold, design: .monospaced))
                                    .foregroundColor(theme.accent)
                                Spacer()
                                Text(track.codecBadge)
                                    .font(.system(size: 10.5, weight: .bold, design: .monospaced))
                                    .foregroundColor(theme.accent)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .background(theme.accent.opacity(0.15), in: RoundedRectangle(cornerRadius: 5))
                            }

                            pipelineRow(stage: "SOURCE", value: "\(track.source.rawValue.capitalized) · \(theme.wifiQuality.label) (Uncapped)")
                            pipelineRow(stage: "DECODER", value: theme.dolbyAtmosEnabled ? "AVAudioEngine · Dolby Atmos Unlocked" : "AVAudioEngine · Bit-Exact PCM")
                            pipelineRow(stage: "DSP", value: "32-bit Float Mix Lab · Zero Bitrate Cap")
                            pipelineRow(stage: "OUTPUT", value: "CoreAudio Hardware Route")
                        }
                        .padding(16)
                        .derbisCard()

                        Button {
                            dismiss()
                            onOpenAudioStudio()
                        } label: {
                            Label("Open Audio Studio & EQ", systemImage: "slider.vertical.3")
                                .font(theme.font(size: 14, weight: .bold))
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 12)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(theme.accent)
                    }
                    .padding(16)
                }
            }
            .navigationTitle("Audio Pipeline")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                        .foregroundColor(theme.accent)
                }
            }
        }
    }

    private func pipelineRow(stage: String, value: String) -> some View {
        HStack {
            Text(stage)
                .font(.system(size: 10.5, weight: .bold, design: .monospaced))
                .foregroundColor(theme.secondaryText)
                .frame(width: 72, alignment: .leading)
            Text(value)
                .font(theme.font(size: 13, weight: .semibold))
                .foregroundColor(theme.primaryText)
            Spacer()
        }
        .padding(.vertical, 4)
    }
}

struct DerbisSpotifyPlayerView: View {
    let track: Track
    let onDismiss: () -> Void
    let onOpenLyrics: () -> Void
    let onOpenQueue: () -> Void
    let onOpenPipeline: () -> Void
    let onOpenMore: () -> Void

    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var library: LibraryStore
    @State private var dragFrac: Double? = nil

    private var frac: Double {
        if let dragFrac { return dragFrac }
        guard player.duration > 0 else { return 0 }
        return min(1, max(0, player.currentTime / player.duration))
    }

    var body: some View {
        GeometryReader { geo in
            let artSide = min(geo.size.width - 48, max(220, geo.size.height * 0.40))
            ZStack {
                LinearGradient(
                    colors: [player.ambientPrimary.opacity(0.55), Color(hex: 0x121212), Color(hex: 0x0A0A0A)],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .ignoresSafeArea()

                VStack(spacing: 16) {
                    HStack {
                        Button(action: onDismiss) {
                            Image(systemName: "chevron.down")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                                .frame(width: 40, height: 40)
                        }
                        Spacer()
                        VStack(spacing: 2) {
                            Text("PLAYING FROM")
                                .font(.system(size: 10, weight: .bold))
                                .tracking(1.1)
                                .foregroundColor(Color.white.opacity(0.65))
                            Text(track.source.rawValue.capitalized)
                                .font(.system(size: 12.5, weight: .bold))
                                .foregroundColor(.white)
                        }
                        Spacer()
                        Button(action: onOpenMore) {
                            Image(systemName: "ellipsis")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                                .frame(width: 40, height: 40)
                        }
                    }
                    .padding(.top, max(8, geo.safeAreaInsets.top))

                    Spacer(minLength: 4)

                    TrackArtworkView(url: track.displayArtworkURL, size: artSide, cornerRadius: 8)
                        .shadow(color: .black.opacity(0.45), radius: 22, y: 12)

                    Spacer(minLength: 4)

                    HStack(alignment: .center) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(track.title)
                                .font(.system(size: 22, weight: .bold))
                                .foregroundColor(.white)
                                .lineLimit(1)
                            Text(track.artist)
                                .font(.system(size: 15, weight: .medium))
                                .foregroundColor(Color.white.opacity(0.68))
                                .lineLimit(1)
                            Button(action: onOpenPipeline) {
                                HStack(spacing: 5) {
                                    Circle().fill(Color(hex: 0x1DB954)).frame(width: 6, height: 6)
                                    Text(track.codecBadge)
                                        .font(.system(size: 10.5, weight: .bold, design: .monospaced))
                                        .foregroundColor(Color(hex: 0x1DB954))
                                }
                            }
                            .buttonStyle(.plain)
                            .padding(.top, 2)
                        }
                        Spacer()
                        Button { library.toggleLike(track) } label: {
                            Image(systemName: library.isLiked(track) ? "checkmark.circle.fill" : "plus.circle")
                                .font(.system(size: 26))
                                .foregroundColor(library.isLiked(track) ? Color(hex: 0x1DB954) : .white)
                        }
                    }

                    VStack(spacing: 6) {
                        Slider(
                            value: Binding(
                                get: { frac },
                                set: { dragFrac = $0 }
                            ),
                            in: 0...1,
                            onEditingChanged: { editing in
                                if !editing, let target = dragFrac, player.duration > 0 {
                                    player.seek(to: target * player.duration)
                                    dragFrac = nil
                                }
                            }
                        )
                        .tint(.white)

                        HStack {
                            Text(formatSimpleClock(player.currentTime))
                            Spacer()
                            Text("-\(formatSimpleClock(max(0, player.duration - player.currentTime)))")
                        }
                        .font(.system(size: 11, weight: .medium, design: .monospaced))
                        .foregroundColor(Color.white.opacity(0.62))
                    }

                    HStack {
                        Button { player.isShuffleEnabled.toggle() } label: {
                            Image(systemName: "shuffle")
                                .font(.system(size: 19))
                                .foregroundColor(player.isShuffleEnabled ? Color(hex: 0x1DB954) : .white)
                        }
                        Spacer()
                        Button { player.skipPrevious() } label: {
                            Image(systemName: "backward.end.fill")
                                .font(.system(size: 28))
                                .foregroundColor(.white)
                        }
                        Spacer()
                        Button { player.togglePlayPause() } label: {
                            Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                                .font(.system(size: 26, weight: .bold))
                                .foregroundColor(.black)
                                .frame(width: 64, height: 64)
                                .background(Color.white, in: Circle())
                        }
                        Spacer()
                        Button { player.skipNext() } label: {
                            Image(systemName: "forward.end.fill")
                                .font(.system(size: 28))
                                .foregroundColor(.white)
                        }
                        Spacer()
                        Button { cycleRepeat(player) } label: {
                            Image(systemName: player.repeatMode == .one ? "repeat.1" : "repeat")
                                .font(.system(size: 19))
                                .foregroundColor(player.repeatMode == .off ? .white : Color(hex: 0x1DB954))
                        }
                    }

                    HStack {
                        Button(action: onOpenPipeline) {
                            Image(systemName: "hifispeaker.fill")
                                .font(.system(size: 18))
                                .foregroundColor(Color(hex: 0x1DB954))
                        }
                        Spacer()
                        Button(action: onOpenLyrics) {
                            Image(systemName: "quote.bubble")
                                .font(.system(size: 18))
                                .foregroundColor(.white.opacity(0.85))
                        }
                        Spacer()
                        Button(action: onOpenQueue) {
                            Image(systemName: "list.bullet")
                                .font(.system(size: 19))
                                .foregroundColor(.white.opacity(0.85))
                        }
                    }
                    .padding(.top, 4)
                    .padding(.bottom, max(14, geo.safeAreaInsets.bottom + 4))
                }
                .padding(.horizontal, 24)
            }
        }
    }
}

struct DerbisYouTubeMusicPlayerView: View {
    let track: Track
    let onDismiss: () -> Void
    let onOpenLyrics: () -> Void
    let onOpenQueue: () -> Void
    let onOpenPipeline: () -> Void
    let onOpenMore: () -> Void

    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var library: LibraryStore
    @State private var dragFrac: Double? = nil

    private var frac: Double {
        if let dragFrac { return dragFrac }
        guard player.duration > 0 else { return 0 }
        return min(1, max(0, player.currentTime / player.duration))
    }

    var body: some View {
        GeometryReader { geo in
            let artSide = min(geo.size.width - 44, max(220, geo.size.height * 0.40))
            ZStack {
                LinearGradient(
                    colors: [player.ambientPrimary.opacity(0.42), Color(hex: 0x0B0B0B), Color(hex: 0x030303)],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .ignoresSafeArea()

                VStack(spacing: 14) {
                    HStack {
                        Button(action: onDismiss) {
                            Image(systemName: "chevron.down")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                                .frame(width: 40, height: 40)
                        }
                        Spacer()
                        HStack(spacing: 0) {
                            Text("Song")
                                .font(.system(size: 12.5, weight: .bold))
                                .foregroundColor(.white)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 6)
                                .background(Color.white.opacity(0.18), in: Capsule())
                            Button(action: onOpenLyrics) {
                                Text("Lyrics")
                                    .font(.system(size: 12.5, weight: .semibold))
                                    .foregroundColor(Color.white.opacity(0.72))
                                    .padding(.horizontal, 14)
                                    .padding(.vertical, 6)
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(2)
                        .background(Color.white.opacity(0.08), in: Capsule())
                        Spacer()
                        Button(action: onOpenMore) {
                            Image(systemName: "ellipsis")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                                .frame(width: 40, height: 40)
                        }
                    }
                    .padding(.top, max(8, geo.safeAreaInsets.top))

                    Spacer(minLength: 4)

                    TrackArtworkView(url: track.displayArtworkURL, size: artSide, cornerRadius: 12)
                        .shadow(color: .black.opacity(0.5), radius: 22, y: 12)

                    Spacer(minLength: 4)

                    VStack(alignment: .leading, spacing: 4) {
                        Text(track.title)
                            .font(.system(size: 23, weight: .bold))
                            .foregroundColor(.white)
                            .lineLimit(1)
                        Text(track.artist)
                            .font(.system(size: 15, weight: .medium))
                            .foregroundColor(Color.white.opacity(0.70))
                            .lineLimit(1)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            Button { library.toggleLike(track) } label: {
                                Label(library.isLiked(track) ? "Liked" : "Like", systemImage: library.isLiked(track) ? "hand.thumbsup.fill" : "hand.thumbsup")
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundColor(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 7)
                                    .background(Color.white.opacity(0.12), in: Capsule())
                            }
                            Button(action: onOpenPipeline) {
                                Label(track.codecBadge, systemImage: "waveform")
                                    .font(.system(size: 11.5, weight: .bold, design: .monospaced))
                                    .foregroundColor(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 7)
                                    .background(Color.white.opacity(0.12), in: Capsule())
                            }
                            Button(action: onOpenMore) {
                                Label("More", systemImage: "ellipsis")
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundColor(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 7)
                                    .background(Color.white.opacity(0.12), in: Capsule())
                            }
                        }
                    }

                    VStack(spacing: 4) {
                        Slider(
                            value: Binding(get: { frac }, set: { dragFrac = $0 }),
                            in: 0...1,
                            onEditingChanged: { editing in
                                if !editing, let target = dragFrac, player.duration > 0 {
                                    player.seek(to: target * player.duration)
                                    dragFrac = nil
                                }
                            }
                        )
                        .tint(.white)

                        HStack {
                            Text(formatSimpleClock(player.currentTime))
                            Spacer()
                            Text(formatSimpleClock(player.duration))
                        }
                        .font(.system(size: 11, weight: .medium, design: .monospaced))
                        .foregroundColor(Color.white.opacity(0.65))
                    }

                    HStack {
                        Button { player.isShuffleEnabled.toggle() } label: {
                            Image(systemName: "shuffle")
                                .font(.system(size: 18))
                                .foregroundColor(player.isShuffleEnabled ? .white : Color.white.opacity(0.55))
                        }
                        Spacer()
                        Button { player.skipPrevious() } label: {
                            Image(systemName: "backward.end.fill")
                                .font(.system(size: 28))
                                .foregroundColor(.white)
                        }
                        Spacer()
                        Button { player.togglePlayPause() } label: {
                            Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                                .font(.system(size: 28, weight: .bold))
                                .foregroundColor(.black)
                                .frame(width: 68, height: 68)
                                .background(Color.white, in: Circle())
                        }
                        Spacer()
                        Button { player.skipNext() } label: {
                            Image(systemName: "forward.end.fill")
                                .font(.system(size: 28))
                                .foregroundColor(.white)
                        }
                        Spacer()
                        Button { cycleRepeat(player) } label: {
                            Image(systemName: player.repeatMode == .one ? "repeat.1" : "repeat")
                                .font(.system(size: 18))
                                .foregroundColor(player.repeatMode == .off ? Color.white.opacity(0.55) : .white)
                        }
                    }

                    HStack {
                        Button(action: onOpenQueue) {
                            Text("UP NEXT")
                                .font(.system(size: 11.5, weight: .bold))
                                .foregroundColor(Color.white.opacity(0.82))
                        }
                        Spacer()
                        Button(action: onOpenLyrics) {
                            Text("LYRICS")
                                .font(.system(size: 11.5, weight: .bold))
                                .foregroundColor(Color.white.opacity(0.82))
                        }
                        Spacer()
                        Button(action: onOpenPipeline) {
                            Text("PIPELINE")
                                .font(.system(size: 11.5, weight: .bold))
                                .foregroundColor(Color.white.opacity(0.82))
                        }
                    }
                    .padding(.horizontal, 14)
                    .padding(.top, 6)
                    .padding(.bottom, max(14, geo.safeAreaInsets.bottom + 4))
                }
                .padding(.horizontal, 22)
            }
        }
    }
}

struct DerbisTidalPlayerView: View {
    let track: Track
    let onDismiss: () -> Void
    let onOpenLyrics: () -> Void
    let onOpenQueue: () -> Void
    let onOpenPipeline: () -> Void
    let onOpenMore: () -> Void

    @EnvironmentObject private var player: AudioPlayerEngine
    @EnvironmentObject private var library: LibraryStore
    @State private var dragFrac: Double? = nil

    private var frac: Double {
        if let dragFrac { return dragFrac }
        guard player.duration > 0 else { return 0 }
        return min(1, max(0, player.currentTime / player.duration))
    }

    var body: some View {
        GeometryReader { geo in
            let artSide = min(geo.size.width - 36, max(230, geo.size.height * 0.42))
            let tidalCyan = Color(hex: 0x00FFFF)
            ZStack {
                Color.black.ignoresSafeArea()

                VStack(spacing: 14) {
                    HStack {
                        Button(action: onDismiss) {
                            Image(systemName: "chevron.down")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                                .frame(width: 40, height: 40)
                        }
                        Spacer()
                        Button(action: onOpenPipeline) {
                            Text(track.codecBadge)
                                .font(.system(size: 10.5, weight: .bold, design: .monospaced))
                                .tracking(0.8)
                                .foregroundColor(tidalCyan)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 4)
                                .background(tidalCyan.opacity(0.14), in: RoundedRectangle(cornerRadius: 4))
                                .overlay(RoundedRectangle(cornerRadius: 4).stroke(tidalCyan.opacity(0.45), lineWidth: 0.8))
                        }
                        .buttonStyle(.plain)
                        Spacer()
                        Button(action: onOpenMore) {
                            Image(systemName: "ellipsis")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                                .frame(width: 40, height: 40)
                        }
                    }
                    .padding(.top, max(8, geo.safeAreaInsets.top))

                    Spacer(minLength: 4)

                    TrackArtworkView(url: track.displayArtworkURL, size: artSide, cornerRadius: 4)

                    Spacer(minLength: 4)

                    HStack(alignment: .center) {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(track.title)
                                .font(.system(size: 22, weight: .bold))
                                .foregroundColor(.white)
                                .lineLimit(1)
                            Text(track.artist)
                                .font(.system(size: 15, weight: .medium))
                                .foregroundColor(Color(hex: 0x94949E))
                                .lineLimit(1)
                        }
                        Spacer()
                        Button { library.toggleLike(track) } label: {
                            Image(systemName: library.isLiked(track) ? "heart.fill" : "heart")
                                .font(.system(size: 22))
                                .foregroundColor(library.isLiked(track) ? tidalCyan : .white)
                        }
                    }

                    VStack(spacing: 4) {
                        Slider(
                            value: Binding(get: { frac }, set: { dragFrac = $0 }),
                            in: 0...1,
                            onEditingChanged: { editing in
                                if !editing, let target = dragFrac, player.duration > 0 {
                                    player.seek(to: target * player.duration)
                                    dragFrac = nil
                                }
                            }
                        )
                        .tint(tidalCyan)

                        HStack {
                            Text(formatSimpleClock(player.currentTime))
                            Spacer()
                            Text(formatSimpleClock(player.duration))
                        }
                        .font(.system(size: 11, weight: .medium, design: .monospaced))
                        .foregroundColor(Color(hex: 0x94949E))
                    }

                    HStack {
                        Button { player.isShuffleEnabled.toggle() } label: {
                            Image(systemName: "shuffle")
                                .font(.system(size: 18))
                                .foregroundColor(player.isShuffleEnabled ? tidalCyan : Color(hex: 0x94949E))
                        }
                        Spacer()
                        Button { player.skipPrevious() } label: {
                            Image(systemName: "backward.fill")
                                .font(.system(size: 24))
                                .foregroundColor(.white)
                        }
                        Spacer()
                        Button { player.togglePlayPause() } label: {
                            Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                                .font(.system(size: 26, weight: .bold))
                                .foregroundColor(.black)
                                .frame(width: 64, height: 64)
                                .background(Color.white, in: Circle())
                        }
                        Spacer()
                        Button { player.skipNext() } label: {
                            Image(systemName: "forward.fill")
                                .font(.system(size: 24))
                                .foregroundColor(.white)
                        }
                        Spacer()
                        Button { cycleRepeat(player) } label: {
                            Image(systemName: player.repeatMode == .one ? "repeat.1" : "repeat")
                                .font(.system(size: 18))
                                .foregroundColor(player.repeatMode == .off ? Color(hex: 0x94949E) : tidalCyan)
                        }
                    }

                    HStack {
                        Button(action: onOpenLyrics) {
                            Image(systemName: "quote.bubble")
                                .font(.system(size: 19))
                                .foregroundColor(.white.opacity(0.85))
                        }
                        Spacer()
                        Button(action: onOpenPipeline) {
                            Image(systemName: "airplayaudio")
                                .font(.system(size: 19))
                                .foregroundColor(tidalCyan)
                        }
                        Spacer()
                        Button(action: onOpenQueue) {
                            Image(systemName: "list.bullet")
                                .font(.system(size: 19))
                                .foregroundColor(.white.opacity(0.85))
                        }
                    }
                    .padding(.horizontal, 24)
                    .padding(.top, 4)
                    .padding(.bottom, max(14, geo.safeAreaInsets.bottom + 4))
                }
                .padding(.horizontal, 20)
            }
        }
    }
}

private func formatSimpleClock(_ seconds: Double) -> String {
    let s = max(0, Int(seconds))
    return String(format: "%d:%02d", s / 60, s % 60)
}

@MainActor
private func cycleRepeat(_ player: AudioPlayerEngine) {
    switch player.repeatMode {
    case .off: player.repeatMode = .all
    case .all: player.repeatMode = .one
    case .one: player.repeatMode = .off
    }
}
