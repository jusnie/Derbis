import SwiftUI
import UIKit

struct DerbisGlassContainer<Content: View>: View {
    var spacing: CGFloat = 16
    let content: Content

    init(spacing: CGFloat = 16, @ViewBuilder content: () -> Content) {
        self.spacing = spacing
        self.content = content()
    }

    var body: some View {
        content
    }
}

struct DerbisGlassCapsuleModifier: ViewModifier {
    @EnvironmentObject private var theme: ThemeManager
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    var prominent: Bool = false
    var tint: Color? = nil
    var interactive: Bool = true
    var forceGlassOverBackdrop: Bool = false

    func body(content: Content) -> some View {
        let usePixel = theme.isPixelSkin && !forceGlassOverBackdrop

        let useGlass = (theme.usesLiquidGlass || forceGlassOverBackdrop) && !usePixel

        if usePixel {
            content
                .background(
                    ZStack {
                        Rectangle()
                            .fill(Color(hex: 0x5B2338, opacity: 0.22))
                            .offset(x: 2, y: 2)
                        Rectangle()
                            .fill(prominent ? (tint ?? theme.accent) : theme.surface)
                            .overlay(Rectangle().stroke(theme.border, lineWidth: 2))
                    }
                )
                .contentShape(Rectangle())
        } else if !useGlass {
            content
                .background(
                    Capsule()
                        .fill(prominent ? (tint ?? theme.accent) : theme.elevatedSurface)
                        .overlay(
                            Capsule().stroke(
                                prominent ? Color.white.opacity(0.22) : theme.border,
                                lineWidth: 1
                            )
                        )
                )
                .contentShape(Capsule())
        } else if reduceTransparency {
            content
                .background(
                    Capsule()
                        .fill(prominent ? (tint ?? theme.accent) : Color.white.opacity(0.16))
                        .overlay(Capsule().stroke(Color.white.opacity(0.24), lineWidth: 0.8))
                )
                .contentShape(Capsule())
        } else {
            systemOrSpecularCapsule(content: content)
        }
    }

    @ViewBuilder
    private func systemOrSpecularCapsule(content: Content) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            let base: SwiftUI.Glass = {
                var g: SwiftUI.Glass = theme.skin == .liquidGlass ? .clear : .regular
                if prominent {
                    g = g.tint(tint ?? theme.accent)
                } else if let tint = tint {
                    g = g.tint(tint)
                }
                if interactive {
                    g = g.interactive()
                }
                return g
            }()
            content
                .glassEffect(base, in: Capsule())
                .contentShape(Capsule())
        } else {
            fallbackSpecularCapsule(content: content)
        }
        #else
        fallbackSpecularCapsule(content: content)
        #endif
    }

    private func fallbackSpecularCapsule(content: Content) -> some View {
        content
            .background {
                DerbisOpticalMaterial(
                    shape: AnyShape(Capsule()),
                    intensity: .control,
                    prominent: prominent,
                    tint: tint
                )
            }
            .contentShape(Capsule())
    }
}

struct DerbisGlassCircleModifier: ViewModifier {
    @EnvironmentObject private var theme: ThemeManager
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    let size: CGFloat
    var prominent: Bool = false
    var tint: Color? = nil
    var interactive: Bool = true
    var forceGlassOverBackdrop: Bool = false

    func body(content: Content) -> some View {
        let usePixel = theme.isPixelSkin && !forceGlassOverBackdrop

        let useGlass = (theme.usesLiquidGlass || forceGlassOverBackdrop) && !usePixel

        if usePixel {
            content
                .frame(width: size, height: size)
                .background(
                    ZStack {
                        Rectangle()
                            .fill(Color(hex: 0x5B2338, opacity: 0.22))
                            .offset(x: 2, y: 2)
                        Rectangle()
                            .fill(prominent ? (tint ?? theme.accent) : theme.elevatedSurface)
                            .overlay(Rectangle().stroke(theme.border, lineWidth: 2))
                    }
                )
                .contentShape(Rectangle())
        } else if !useGlass {
            content
                .frame(width: size, height: size)
                .background(
                    Circle()
                        .fill(prominent ? (tint ?? theme.accent) : theme.elevatedSurface)
                        .overlay(Circle().stroke(theme.border, lineWidth: 1))
                )
                .contentShape(Circle())
        } else if reduceTransparency {
            content
                .frame(width: size, height: size)
                .background(
                    Circle()
                        .fill(prominent ? (tint ?? theme.accent) : Color.white.opacity(0.16))
                        .overlay(Circle().stroke(Color.white.opacity(0.24), lineWidth: 0.8))
                )
                .contentShape(Circle())
        } else {
            systemOrSpecularCircle(content: content)
        }
    }

    @ViewBuilder
    private func systemOrSpecularCircle(content: Content) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            let base: SwiftUI.Glass = {
                var g: SwiftUI.Glass = theme.skin == .liquidGlass ? .clear : .regular
                if prominent {
                    g = g.tint(tint ?? theme.accent)
                } else if let tint = tint {
                    g = g.tint(tint)
                }
                if interactive {
                    g = g.interactive()
                }
                return g
            }()
            content
                .frame(width: size, height: size)
                .glassEffect(base, in: Circle())
                .contentShape(Circle())
        } else {
            fallbackSpecularCircle(content: content)
        }
        #else
        fallbackSpecularCircle(content: content)
        #endif
    }

    private func fallbackSpecularCircle(content: Content) -> some View {
        content
            .frame(width: size, height: size)
            .background {
                DerbisOpticalMaterial(
                    shape: AnyShape(Circle()),
                    intensity: .control,
                    prominent: prominent,
                    tint: tint
                )
            }
            .contentShape(Circle())
    }
}

struct DerbisGlassPanelModifier: ViewModifier {
    @EnvironmentObject private var theme: ThemeManager
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    var cornerRadius: CGFloat = 24
    var tint: Color? = nil
    var interactive: Bool = false
    var forceGlassOverBackdrop: Bool = false

    func body(content: Content) -> some View {
        let usePixel = theme.isPixelSkin && !forceGlassOverBackdrop
        let useGlass = (theme.usesLiquidGlass || forceGlassOverBackdrop) && !usePixel
        let resolvedRadius = cornerRadius

        if usePixel {
            content
                .background(
                    ZStack {
                        Rectangle()
                            .fill(Color(hex: 0x5B2338, opacity: 0.24))
                            .offset(x: 3, y: 3)
                        Rectangle()
                            .fill(tint?.opacity(0.22) ?? theme.elevatedSurface)
                            .background(theme.surface)
                            .overlay(Rectangle().stroke(theme.border, lineWidth: 2))
                    }
                )
        } else if !useGlass {
            let shape = RoundedRectangle(cornerRadius: resolvedRadius, style: .continuous)
            content
                .background(
                    ZStack {
                        shape.fill(theme.elevatedSurface)
                        if let tint = tint {
                            shape.fill(
                                LinearGradient(
                                    colors: [tint.opacity(theme.isLightSkin ? 0.86 : 0.34), tint.opacity(theme.isLightSkin ? 0.68 : 0.12)],
                                    startPoint: .topLeading,
                                    endPoint: .bottomTrailing
                                )
                            )
                        }
                        shape.stroke(theme.border, lineWidth: 1)
                    }
                )
        } else if reduceTransparency {
            content
                .background(
                    RoundedRectangle(cornerRadius: resolvedRadius, style: .continuous)
                        .fill(Color(hex: 0x1A1A22))
                        .overlay(
                            RoundedRectangle(cornerRadius: resolvedRadius, style: .continuous)
                                .stroke(Color.white.opacity(0.22), lineWidth: 0.8)
                        )
                )
        } else {
            systemOrSpecularPanel(content: content, radius: resolvedRadius)
        }
    }

    @ViewBuilder
    private func systemOrSpecularPanel(content: Content, radius: CGFloat) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            let base: SwiftUI.Glass = {
                var g: SwiftUI.Glass = theme.skin == .liquidGlass ? .clear : .regular
                if let tint = tint {
                    g = g.tint(tint)
                }
                if interactive {
                    g = g.interactive()
                }
                return g
            }()
            content
                .glassEffect(base, in: RoundedRectangle(cornerRadius: radius, style: .continuous))
                .contentShape(RoundedRectangle(cornerRadius: radius, style: .continuous))
        } else {
            fallbackSpecularPanel(content: content, radius: radius)
        }
        #else
        fallbackSpecularPanel(content: content, radius: radius)
        #endif
    }

    private func fallbackSpecularPanel(content: Content, radius: CGFloat) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        return content
            .background {
                DerbisOpticalMaterial(
                    shape: AnyShape(shape),
                    intensity: .chrome,
                    prominent: false,
                    tint: tint
                )
            }
            .contentShape(shape)
    }
}

extension View {
    func derbisGlassCapsule(
        prominent: Bool = false,
        tint: Color? = nil,
        interactive: Bool = true,
        forceGlassOverBackdrop: Bool = false
    ) -> some View {
        modifier(
            DerbisGlassCapsuleModifier(
                prominent: prominent,
                tint: tint,
                interactive: interactive,
                forceGlassOverBackdrop: forceGlassOverBackdrop
            )
        )
    }

    func derbisGlassCircle(
        size: CGFloat,
        prominent: Bool = false,
        tint: Color? = nil,
        interactive: Bool = true,
        forceGlassOverBackdrop: Bool = false
    ) -> some View {
        modifier(
            DerbisGlassCircleModifier(
                size: size,
                prominent: prominent,
                tint: tint,
                interactive: interactive,
                forceGlassOverBackdrop: forceGlassOverBackdrop
            )
        )
    }

    func derbisGlassPanel(
        cornerRadius: CGFloat = 24,
        tint: Color? = nil,
        interactive: Bool = false,
        forceGlassOverBackdrop: Bool = false
    ) -> some View {
        modifier(
            DerbisGlassPanelModifier(
                cornerRadius: cornerRadius,
                tint: tint,
                interactive: interactive,
                forceGlassOverBackdrop: forceGlassOverBackdrop
            )
        )
    }
}

struct DerbisTabBarItemSpec: Equatable, Identifiable {
    /// Unique slot tag (system UITabBar index); doubles as the Int binding selector.
    let id: Int
    /// Catalog action behind the slot ("home", "playlists", ...). Shortcuts dispatch actions
    /// instead of switching tabs.
    let action: String
    /// Empty when icons-only mode blanks the label.
    let title: String
    let symbol: String
    /// Icon-picker id used to key the per-glyph keyframe motion (nil = pop fallback).
    let iconID: String?

    init(id: Int, action: String, title: String, symbol: String, iconID: String? = nil) {
        self.id = id
        self.action = action
        self.title = title
        self.symbol = symbol
        self.iconID = iconID
    }
}

struct DerbisLiquidGlassTabBar: View {
    @EnvironmentObject private var theme: ThemeManager

    let items: [DerbisTabBarItemSpec]
    @Binding var selectedId: Int?
    var onLongPressFirstItem: (() -> Void)? = nil

    var body: some View {
        HStack(spacing: 0) {
            ForEach(items) { spec in
                Button {
                    HapticsAndGesturesService.shared.playSelectionTick()
                    selectedId = spec.id
                } label: {
                    VStack(spacing: 3) {
                        Image(systemName: spec.symbol)
                            .font(.system(size: spec.title.isEmpty ? 20 : 18, weight: spec.id == selectedId ? .bold : .medium))
                        if !spec.title.isEmpty {
                            Text(spec.title)
                                .font(theme.font(size: 10.5, weight: spec.id == selectedId ? .bold : .medium))
                                .lineLimit(1)
                        }
                    }
                    .foregroundColor(spec.id == selectedId ? theme.accent : Color.white.opacity(0.68))
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .frame(height: 54)
        .derbisGlassCapsule(prominent: false, interactive: false)
    }
}

private struct DerbisBottomOverlayInsetKey: EnvironmentKey {
    static let defaultValue: CGFloat = 84
}

extension EnvironmentValues {
    var derbisBottomOverlayInset: CGFloat {
        get { self[DerbisBottomOverlayInsetKey.self] }
        set { self[DerbisBottomOverlayInsetKey.self] = newValue }
    }
}

private struct DerbisBottomClearanceModifier: ViewModifier {
    @Environment(\.derbisBottomOverlayInset) private var inset

    func body(content: Content) -> some View {
        content.padding(.bottom, inset)
    }
}

extension View {
    func derbisBottomBarClearance() -> some View {
        modifier(DerbisBottomClearanceModifier())
    }
}

extension Notification.Name {
    static let derbisScrollTabBarMinimizeChanged = Notification.Name("derbis.scrollTabBarMinimizeChanged")
}

private struct DerbisScrollMinimizeModifier: ViewModifier {
    @State private var lastDispatchedMinimized: Bool?

    func body(content: Content) -> some View {
        content.simultaneousGesture(
            DragGesture(minimumDistance: 22)
                .onChanged { value in
                    let dy = value.translation.height
                    let dx = value.translation.width
                    guard abs(dy) > abs(dx) * 1.35 else { return }
                    if dy < -34, lastDispatchedMinimized != true {
                        lastDispatchedMinimized = true
                        NotificationCenter.default.post(
                            name: .derbisScrollTabBarMinimizeChanged,
                            object: nil,
                            userInfo: ["minimized": true]
                        )
                    } else if dy > 28, lastDispatchedMinimized != false {
                        lastDispatchedMinimized = false
                        NotificationCenter.default.post(
                            name: .derbisScrollTabBarMinimizeChanged,
                            object: nil,
                            userInfo: ["minimized": false]
                        )
                    }
                }
                .onEnded { _ in
                    lastDispatchedMinimized = nil
                }
        )
    }
}

extension View {
    func derbisAutoMinimizeTabBarOnScroll() -> some View {
        modifier(DerbisScrollMinimizeModifier())
    }
}
