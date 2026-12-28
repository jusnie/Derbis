import SwiftUI

/// Semantic color tokens matching Section 1 of `home_section_ui_spec.md` and v2 update.
/// Automatically supports Light and Dark mode using exact spec hex and alpha values.
enum HomeColorTokens {
    /// --primary: #377AFF
    static let primary = Color(hex: 0x377AFF)

    /// --surface: #FFFFFF (light), #000000 (dark)
    static func surface(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x000000) : Color(hex: 0xFFFFFF)
    }

    /// --on-surface: #000000 (light), #FFFFFF (dark)
    static func onSurface(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0xFFFFFF) : Color(hex: 0x000000)
    }

    /// --on-surface-variant: rgba(0,0,0,.75) (light), #FFFFFF (dark)
    static func onSurfaceVariant(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0xFFFFFF).opacity(0.85) : Color.black.opacity(0.75)
    }

    /// --outline-variant: #B3B3B3 (light), #000000 (dark)
    static func outlineVariant(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x000000) : Color(hex: 0xB3B3B3)
    }

    /// Tonal container color for play buttons (opacity 85%)
    static func tonalContainer(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color.white.opacity(0.85) : Color.black.opacity(0.85)
    }

    /// Tonal icon color for play buttons
    static func tonalOnContainer(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color.black : Color.white
    }

    /// Active tab pill background: light grey pill per v2 spec
    static func activeTabPill(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color.white.opacity(0.14) : Color.black.opacity(0.08)
    }

    /// Settings button pill background (52x40 pill, very light background per v2 spec)
    static func settingsPill(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color.white.opacity(0.12) : Color.black.opacity(0.06)
    }

    /// Mini player background
    static func miniPlayerBackground(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x1C1C1E) : Color(hex: 0xF2F2F7)
    }

    /// Tab bar background
    static func tabBarBackground(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x1C1C1E).opacity(0.85) : Color(hex: 0xF2F2F7).opacity(0.85)
    }

    /// Active tab pill background
    static func tabActivePill(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color.white.opacity(0.14) : Color.black.opacity(0.08)
    }
}
