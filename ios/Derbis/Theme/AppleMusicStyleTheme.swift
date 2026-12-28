import SwiftUI
import Foundation

/// Native iOS implementation of the Symfonium Apple Music Style Specification 3.0.0
/// and SF Music Icon Pack 1.0.14 (`io.github.vidalwannabe.symfoniumsfmusic:sf-music`).
///
/// Fully ported into native Swift without any external JSON runtime bundle references.
enum AppleMusicStyleTheme {
    // MARK: - Style & Icon Pack Metadata
    static let styleVersion = "3.0.0"
    static let paletteName = "Ink Apple"
    static let iconPackId = "io.github.vidalwannabe.symfoniumsfmusic:sf-music"
    static let iconPackLabel = "Apple Music - Icon Pack"
    static let iconPackVersion = "1.0.14"
    static let totalIconsCount = 394

    // MARK: - Color Palette Tokens ("Ink Apple" Specification)
    // Primary Electric Blue Accent (#377AFF)
    static let primaryAccent = Color(hex: 0x377AFF)
    static let secondaryAccent = Color(hex: 0x699BFF)

    // Dark Mode Palette (Pure OLED Black Surface with Deep Plum/Charcoal Background)
    static let darkBackground = Color(hex: 0x141218)
    static let darkSurface = Color(hex: 0x000000)
    static let darkSurfaceVariant = Color(hex: 0x49454F)
    static let darkPrimaryText = Color(hex: 0xE6E0E9)
    static let darkSecondaryText = Color.white.opacity(0.70)
    static let darkMutedText = Color.white.opacity(0.48)
    static let darkBorder = Color.white.opacity(0.12)

    // Light Mode Palette (Translucent Glass with Crisp White Surfaces)
    static let lightBackground = Color(hex: 0xFEF7FF)
    static let lightSurface = Color(hex: 0xFFFFFF)
    static let lightSurfaceVariant = Color(hex: 0xE7E0EC)
    static let lightPrimaryText = Color(hex: 0x1D1B20)
    static let lightSecondaryText = Color.black.opacity(0.70)
    static let lightMutedText = Color.black.opacity(0.48)
    static let lightBorder = Color.black.opacity(0.08)

    // Dynamic semantic colors
    static var background: Color { darkSurface }
    static var inkBackground: Color { darkBackground }
    static var surface: Color { darkSurface }
    static var cardSurface: Color { darkBackground }
    static var elevatedSurface: Color { Color(hex: 0x1C1A20) }
    static var outline: Color { darkBorder }
    static var onBackground: Color { darkPrimaryText }
    static var primaryText: Color { Color.white }
    static var secondaryText: Color { darkSecondaryText }
    static var mutedText: Color { darkMutedText }

    // MARK: - Geometry & Layout Tokens
    static let cornerRadius: CGFloat = 8.0
    static let cardCornerRadius: CGFloat = 8.0
    static let artworkCornerRadius: CGFloat = 8.0
    static let buttonCornerRadius: CGFloat = 20.0

    // Mini Player floating dock specification (48dp height, 24dp continuous corner radius, 16dp margin)
    static let miniPlayerHeight: CGFloat = 48.0
    static let miniPlayerCornerRadius: CGFloat = 24.0
    static let miniPlayerHorizontalMargin: CGFloat = 16.0
    static let miniPlayerBottomMargin: CGFloat = 8.0
    static let miniPlayerGlassBlur: CGFloat = 24.0
    static let miniPlayerGlassTintOpacity: Double = 0.35
    static let miniPlayerGlassGrainPercent: Double = 0.15

    // MARK: - Primary SF Symbol Resolver
    /// Resolves any Symfonium icon key or UI action to the canonical Apple SF Symbol
    /// mapped directly from the official Apple Music icon pack APK.
    static func sfSymbol(for key: String) -> String {
        if let mapped = iconMappings[key] {
            return mapped
        }

        let normalized = normalizeKey(key)
        if let mapped = iconMappings[normalized] {
            return mapped
        }

        return fallbackIcon(for: normalized)
    }

    private static func normalizeKey(_ key: String) -> String {
        switch key.lowercased() {
        case "play": return "playback.play"
        case "pause": return "playback.pause"
        case "next": return "playback.next"
        case "previous": return "playback.previous"
        case "shuffle": return "playback.shuffle"
        case "repeat": return "playback.repeat"
        case "repeatone", "repeat.one", "repeat_one": return "playback.repeat.one"
        case "lyrics": return "playback.lyrics"
        case "queue": return "playback.queue"
        case "equalizer", "eq": return "playback.equalizer"
        case "home": return "navigation.home"
        case "library": return "navigation.library"
        case "search", "explore": return "navigation.search"
        case "settings": return "navigation.settings"
        case "star", "favorite", "like": return "action.favorite"
        case "starfilled", "star.fill", "favorite.filled", "liked": return "action.favorite.filled"
        case "heart": return "action.favorite"
        case "heartfilled", "heart.fill": return "action.favorite.filled"
        case "download": return "action.download"
        case "share": return "action.share"
        case "more", "ellipsis": return "action.more"
        case "edit": return "action.edit"
        case "add", "plus": return "action.add"
        case "close", "xmark": return "action.close"
        case "back", "chevron.left": return "navigation.back"
        case "dolby", "dolbyatmos": return "custom.0"
        case "lossless": return "custom.1"
        case "bars", "equalizer.bars": return "custom.2"
        default: return key
        }
    }

    private static func fallbackIcon(for key: String) -> String {
        if key.contains("play") { return "play.fill" }
        if key.contains("pause") { return "pause.fill" }
        if key.contains("star") || key.contains("favorite") { return "star.fill" }
        if key.contains("heart") { return "heart.fill" }
        if key.contains("search") { return "magnifyingglass" }
        if key.contains("home") { return "house.fill" }
        if key.contains("library") { return "square.stack.fill" }
        if key.contains("setting") { return "gearshape.fill" }
        return "music.note"
    }

    // MARK: - Compiled 394-Icon Pack Map
    /// Exact 1:1 compiled mapping of all 394 Symfonium keys to canonical SF Symbols
    /// from `icon_pack_apple_music_icon_pack_1.0.14.apk`
    static let iconMappings: [String: String] = [
        "action.add": "plus",
        "action.archive": "archivebox",
        "action.cancel": "xmark.circle",
        "action.check": "checkmark",
        "action.checklist": "checklist",
        "action.clear.all": "clear",
        "action.close": "xmark",
        "action.copy": "document.on.document",
        "action.delete": "trash",
        "action.delete.forever": "trash.fill",
        "action.delete.missing": "trash.slash",
        "action.delete.sweep": "trash.circle",
        "action.details": "info.square",
        "action.download": "arrow.down.circle",
        "action.download.file": "arrow.down.document",
        "action.drag.handle": "line.3.horizontal",
        "action.duplicates.remove": "rectangle.on.rectangle.slash",
        "action.edit": "square.and.pencil",
        "action.edit.note": "pencil.and.list.clipboard",
        "action.export": "square.and.arrow.up",
        "action.favorite": "star",
        "action.favorite.filled": "star.fill",
        "action.help": "questionmark.circle",
        "action.hide": "eye.slash",
        "action.home.add": "house.circle",
        "action.import": "square.and.arrow.down",
        "action.info": "info.circle",
        "action.lock": "lock",
        "action.more": "ellipsis",
        "action.more.horizontal": "ellipsis",
        "action.open.externally": "arrow.up.right.square",
        "action.pin": "pin",
        "action.play.history.reset": "clock.arrow.trianglehead.counterclockwise.rotate.90",
        "action.played.mark": "checkmark.circle",
        "action.playlist.add": "text.badge.plus",
        "action.playlist.add.button": "text.badge.plus",
        "action.playlist.create": "plus",
        "action.playlist.import": "ic_modern_action_playlist_import",
        "action.playlist.open": "music.note.list",
        "action.queue.add": "text.append",
        "action.queue.next": "text.insert",
        "action.refresh": "arrow.clockwise",
        "action.remove": "minus.circle",
        "action.reorder": "ic_modern_action_reorder",
        "action.reset": "arrow.counterclockwise",
        "action.restore": "arrow.uturn.backward",
        "action.save": "square.and.arrow.down",
        "action.search": "magnifyingglass",
        "action.search.off": "magnifyingglass.circle",
        "action.select.all": "checkmark.square",
        "action.selection.remove": "minus.square",
        "action.share": "square.and.arrow.up",
        "action.share.file": "square.and.arrow.up",
        "action.shortcut.add": "plus.square",
        "action.shuffle": "shuffle",
        "action.skip.history.reset": "arrow.counterclockwise.circle",
        "action.sort": "arrow.up.arrow.down",
        "action.sort.alpha": "textformat",
        "action.sort.direction.down": "arrow.down",
        "action.sort.direction.up": "arrow.up",
        "action.swap": "arrow.left.arrow.right",
        "action.sync": "arrow.trianglehead.2.clockwise.rotate.90",
        "action.sync.disabled": "arrow.trianglehead.2.clockwise.rotate.90.circle",
        "action.unlock": "lock.open",
        "action.upload": "arrow.up.circle",
        "action.visibility": "eye",
        "action.visibility.filled": "eye.fill",
        "action.visibility.off": "eye.slash",
        "action.visibility.off.filled": "eye.slash.fill",
        "custom.0": "ic_modern_custom_0_dolbyatmos",
        "custom.1": "am_lossless_left",
        "custom.2": "am_lossless_right",
        "custom.3": "am_bar",
        "custom.4": "am_bar_center",
        "custom.5": "am_bar_right",
        "interface.align.left": "text.alignleft",
        "interface.black.mode": "circle.fill",
        "interface.chevron.right": "chevron.right",
        "interface.collapse.down": "chevron.down",
        "interface.collapse.up": "chevron.up",
        "interface.color.fill": "paintbrush",
        "interface.color.picker": "eyedropper",
        "interface.contrast": "circle.lefthalf.filled",
        "interface.corner.shape": "square.dashed",
        "interface.crop.square": "crop",
        "interface.dark.mode": "moon",
        "interface.display.cutout": "iphone",
        "interface.display.foldable": "ipad.landscape",
        "interface.dropdown": "chevron.down",
        "interface.eink": "book",
        "interface.expand": "arrow.up.left.and.arrow.down.right",
        "interface.filter": "line.3.horizontal.decrease.circle",
        "interface.filter.filled": "line.3.horizontal.decrease.circle.fill",
        "interface.filter.list": "line.3.horizontal.decrease",
        "interface.font.size": "textformat.size",
        "interface.gradient": "circle.dotted",
        "interface.grid": "square.grid.2x2",
        "interface.icon.size": "square.resize",
        "interface.image.aspect.ratio": "aspectratio",
        "interface.light.mode": "sun.max",
        "interface.list": "list.bullet",
        "interface.list.numbered": "list.number",
        "interface.night.auto": "moon.stars",
        "interface.overscan": "rectangle.dashed",
        "interface.palette": "paintpalette",
        "interface.screen.on": "sun.max.fill",
        "interface.screen.rotation": "lock.rotation",
        "interface.search.recent": "clock",
        "interface.space": "arrow.left.and.right",
        "interface.swipe.left": "hand.point.left",
        "interface.swipe.right": "hand.point.right",
        "interface.swipe.up": "hand.point.up",
        "interface.tab": "rectangle.on.rectangle",
        "interface.theme": "paintbrush.pointed",
        "interface.touch": "hand.tap",
        "interface.transition": "rectangle.2.swap",
        "interface.view.module": "square.grid.3x2",
        "library.album.artists": "person.2",
        "library.album.artists.selected": "person.2.fill",
        "library.album.artists.shortcut": "person.2.circle",
        "library.album.tags": "tag",
        "library.album.tags.selected": "tag.fill",
        "library.albums": "square.stack",
        "library.albums.all": "square.stack",
        "library.albums.all.selected": "square.stack.fill",
        "library.albums.selected": "square.stack.fill",
        "library.artist.tags": "person.crop.circle",
        "library.artist.tags.selected": "person.crop.circle.fill",
        "library.artists": "music.microphone",
        "library.artists.selected": "music.microphone.circle.fill",
        "library.artists.shortcut": "music.microphone.circle",
        "library.compilation.artists": "person.3",
        "library.compilation.artists.selected": "person.3.fill",
        "library.compilations": "square.stack.3d.up",
        "library.compilations.selected": "square.stack.3d.up.fill",
        "library.composers": "music.quarternote.3",
        "library.composers.selected": "music.quarternote.3",
        "library.countries": "flag",
        "library.countries.selected": "flag.fill",
        "library.files": "folder",
        "library.genres": "guitars",
        "library.genres.selected": "guitars.fill",
        "library.grouping": "rectangle.3.group",
        "library.grouping.selected": "rectangle.3.group.fill",
        "library.internet.radios": "dot.radiowaves.left.and.right",
        "library.internet.radios.selected": "dot.radiowaves.left.and.right",
        "library.labels": "building.2",
        "library.labels.selected": "building.2.fill",
        "library.languages": "globe",
        "library.languages.selected": "globe",
        "library.main": "library.note",
        "library.media.types": "film",
        "library.media.types.selected": "film.fill",
        "library.mix.decade": "clock.arrow.trianglehead.counterclockwise.rotate.90",
        "library.moods": "face.smiling",
        "library.moods.selected": "face.smiling.inverse",
        "library.occasions": "party.popper",
        "library.occasions.selected": "party.popper.fill",
        "library.playlists": "music.note.list",
        "library.playlists.selected": "music.note.list",
        "library.recently.added": "clock",
        "library.song.moods": "face.smiling",
        "library.song.moods.selected": "face.smiling.inverse",
        "library.song.styles": "paintpalette",
        "library.song.styles.selected": "paintpalette.fill",
        "library.song.tags": "tag",
        "library.song.tags.selected": "tag.fill",
        "library.styles": "paintbrush",
        "library.styles.selected": "paintbrush.fill",
        "library.tracks": "music.note",
        "library.tracks.selected": "music.note",
        "library.years": "calendar",
        "library.years.selected": "calendar.circle.fill",
        "media.album": "square.stack",
        "media.album.filled": "square.stack.fill",
        "media.artist": "music.microphone",
        "media.artist.image": "person.crop.square",
        "media.bpm": "metronome",
        "media.composer": "music.quarternote.3",
        "media.file": "document",
        "media.file.present": "document.fill",
        "media.folder": "folder",
        "media.genre": "guitars",
        "media.grouping": "rectangle.3.group",
        "media.image": "photo",
        "media.image.none": "photo.badge.exclamationmark",
        "media.internet.radio": "dot.radiowaves.left.and.right",
        "media.label": "building.2",
        "media.lyrics": "quote.bubble",
        "media.metadata.tag": "tag",
        "media.mood": "face.smiling",
        "media.occasion": "party.popper",
        "media.photo.filter": "camera.filters",
        "media.playlist": "music.note.list",
        "media.playlist.tag": "tag",
        "media.style": "paintbrush",
        "media.track": "music.note",
        "media.track.filled": "music.note",
        "media.type": "film",
        "navigation.back": "chevron.left",
        "navigation.files": "folder",
        "navigation.files.selected": "folder.fill",
        "navigation.home": "ic_modern_navigation_home",
        "navigation.home.selected": "ic_modern_navigation_home_selected",
        "navigation.library": "ic_modern_navigation_library",
        "navigation.library.selected": "ic_modern_navigation_library_selected",
        "navigation.now.playing": "waveform",
        "navigation.now.playing.selected": "waveform.circle.fill",
        "navigation.search": "ic_modern_navigation_search",
        "navigation.search.selected": "ic_modern_navigation_search_selected",
        "navigation.settings": "gearshape",
        "navigation.settings.selected": "gearshape.fill",
        "output.bluetooth": "airpods",
        "output.cast": "airplay.audio",
        "output.cast.connected": "airplay.audio.circle.fill",
        "output.cast.warning": "airplay.audio.badge.exclamationmark",
        "output.devices": "hifispeaker.and.homepod",
        "output.headphones": "headphones",
        "output.local.device": "iphone",
        "output.speaker": "hifispeaker",
        "output.speaker.group": "hifispeaker.2",
        "output.tv": "tv",
        "output.usb": "cable.connector",
        "output.volume.down": "speaker.wave.1.fill",
        "output.volume.mute": "speaker.slash.fill",
        "output.volume.off": "speaker.fill",
        "output.volume.up": "speaker.wave.3.fill",
        "playback.autoplay": "infinity",
        "playback.chapter.next": "forward.end.fill",
        "playback.chapter.previous": "backward.end.fill",
        "playback.chapters": "list.number",
        "playback.current.track": "waveform",
        "playback.equalizer": "slider.horizontal.3",
        "playback.equalizer.expert": "slider.vertical.3",
        "playback.forward.10": "10.arrow.trianglehead.clockwise",
        "playback.forward.30": "30.arrow.trianglehead.clockwise",
        "playback.forward.5": "5.arrow.trianglehead.clockwise",
        "playback.forward.media": "forward.fill",
        "playback.lyrics": "quote.bubble",
        "playback.lyrics.filled": "quote.bubble.fill",
        "playback.lyrics.overlay": "quote.bubble",
        "playback.lyrics.overlay.filled": "quote.bubble.fill",
        "playback.next": "forward.fill",
        "playback.pause": "pause.fill",
        "playback.pause.filled": "pause.fill",
        "playback.personal.mix": "person.crop.circle",
        "playback.play": "play.fill",
        "playback.play.circle": "play.circle.fill",
        "playback.play.filled": "play.fill",
        "playback.playlist.play": "play.fill",
        "playback.previous": "backward.fill",
        "playback.queue": "list.bullet",
        "playback.queue.active": "list.bullet.circle.fill",
        "playback.queue.add": "text.append",
        "playback.queue.chevron": "chevron.up",
        "playback.queue.next": "text.insert",
        "playback.radio.mix": "dot.radiowaves.left.and.right",
        "playback.radio.mix.button": "dot.radiowaves.left.and.right",
        "playback.repeat": "repeat",
        "playback.repeat.on": "repeat",
        "playback.repeat.one": "repeat.1",
        "playback.repeat.one.on": "repeat.1",
        "playback.replay": "arrow.counterclockwise",
        "playback.replay.10": "10.arrow.trianglehead.counterclockwise",
        "playback.replay.30": "30.arrow.trianglehead.counterclockwise",
        "playback.replay.5": "5.arrow.trianglehead.counterclockwise",
        "playback.resume": "play.fill",
        "playback.resume.point.remove": "bookmark.slash",
        "playback.shuffle": "shuffle",
        "playback.shuffle.on": "shuffle",
        "playback.sleep.timer": "moon",
        "playback.sleep.timer.filled": "moon.fill",
        "playback.smart.flow": "infinity",
        "playback.smart.flow.button": "infinity",
        "playback.smart.flow.filled": "infinity.circle.fill",
        "playback.speed": "gauge.with.dots.needle.50percent",
        "playback.stop": "stop.fill",
        "provider.audiobookshelf": "ic_modern_provider_audiobookshelf",
        "provider.box": "ic_modern_provider_box",
        "provider.cloud": "cloud",
        "provider.dropbox": "ic_modern_provider_dropbox",
        "provider.emby": "ic_modern_provider_emby",
        "provider.google.drive": "ic_modern_provider_google_drive",
        "provider.jellyfin": "ic_modern_provider_jellyfin",
        "provider.kodi": "ic_modern_provider_kodi",
        "provider.local.device": "internaldrive",
        "provider.onedrive": "ic_modern_provider_onedrive",
        "provider.pcloud": "ic_modern_provider_pcloud",
        "provider.plex": "ic_modern_provider_plex",
        "provider.smb": "network",
        "provider.subsonic": "ic_modern_provider_subsonic",
        "provider.webdav": "server.rack",
        "rating.half": "star.leadinghalf.filled",
        "rating.sentiment.dissatisfied": "hand.thumbsdown",
        "rating.sentiment.neutral": "face.dashed",
        "rating.sentiment.satisfied": "face.smiling",
        "rating.star": "star",
        "rating.star.filled": "star.fill",
        "rating.star.rate": "star.circle",
        "rating.stars": "star.square",
        "rating.thumb.down": "hand.thumbsdown",
        "rating.thumb.up": "hand.thumbsup",
        "rating.thumbs.up.down": "hand.thumbsup.circle",
        "settings.advanced": "gearshape.2",
        "settings.auto": "car",
        "settings.auto.recent": "clock",
        "settings.backup": "externaldrive",
        "settings.cache": "internaldrive",
        "settings.cache.general": "externaldrive",
        "settings.cache.image": "photo",
        "settings.cache.media": "film",
        "settings.cache.playback": "play.rectangle",
        "settings.cache.transcoding": "waveform",
        "settings.crash.reporting": "ladybug",
        "settings.database": "cylinder",
        "settings.donation": "heart",
        "settings.http": "globe",
        "settings.icon.pack": "square.grid.2x2",
        "settings.interface": "rectangle.3.group",
        "settings.interface.advanced": "slider.horizontal.3",
        "settings.interface.album": "square.stack",
        "settings.interface.artist": "music.microphone",
        "settings.interface.home": "house",
        "settings.interface.library": "library.note",
        "settings.interface.media": "film",
        "settings.interface.navigation": "rectangle.bottomhalf.filled",
        "settings.library": "books.vertical",
        "settings.lyrics": "quote.bubble",
        "settings.main": "gearshape",
        "settings.manage.files": "folder.badge.gearshape",
        "settings.manage.providers": "server.rack",
        "settings.manage.space": "internaldrive",
        "settings.now.playing": "play.circle",
        "settings.output.device": "airplay.audio",
        "settings.playback": "play.fill",
        "settings.playback.advanced": "slider.horizontal.3",
        "settings.playback.automatic": "infinity",
        "settings.playback.buttons": "hand.tap",
        "settings.playback.buttons.click.one": "1.circle",
        "settings.playback.buttons.click.three": "3.circle",
        "settings.playback.buttons.click.two": "2.circle",
        "settings.playback.buttons.slow": "tortoise",
        "settings.playback.decoding": "waveform",
        "settings.playback.focus": "scope",
        "settings.playback.general": "gearshape",
        "settings.playback.history": "clock.arrow.trianglehead.counterclockwise.rotate.90",
        "settings.playback.last.played": "clock",
        "settings.playback.progress": "chart.bar",
        "settings.playback.session": "rectangle.stack",
        "settings.playback.transitions": "arrow.left.arrow.right",
        "settings.playback.transitions.smart": "sparkles",
        "settings.restore.default": "arrow.counterclockwise",
        "settings.sync.manager": "arrow.trianglehead.2.clockwise.rotate.90",
        "settings.theme": "paintbrush",
        "settings.theme.custom": "paintpalette",
        "settings.theme.import": "square.and.arrow.down",
        "settings.translation": "character.bubble",
        "settings.waveform": "waveform",
        "settings.widgets": "rectangle.grid.2x2",
        "settings.widgets.shortcut.type": "square.grid.2x2",
        "status.check.circle": "checkmark.circle.fill",
        "status.download.done": "arrow.down.circle.fill",
        "status.downloading": "arrow.down.circle",
        "status.error": "exclamationmark.circle.fill",
        "status.favorite.filled": "star.fill",
        "status.offline.available": "checkmark.circle",
        "status.offline.download": "arrow.down.circle",
        "status.offline.missing": "exclamationmark.icloud",
        "status.offline.sync": "arrow.trianglehead.2.clockwise.rotate.90",
        "status.unselected": "circle",
        "status.warning": "exclamationmark.triangle",
        "system.architecture": "cpu",
        "system.bug.report": "ladybug",
        "system.contact.support": "person.crop.circle.badge.questionmark",
        "system.credit.card": "creditcard",
        "system.face": "face.smiling",
        "system.feed": "dot.radiowaves.right",
        "system.forum": "bubble.left.and.bubble.right",
        "system.high.quality": "waveform.circle",
        "system.insights": "chart.bar",
        "system.leaderboard": "bubble.left",
        "system.live.help": "trophy",
        "system.mail": "envelope",
        "system.network": "network",
        "system.public": "globe",
        "system.question": "questionmark.circle",
        "system.security": "lock.shield",
        "system.shield": "shield",
        "system.signal": "antenna.radiowaves.left.and.right",
        "system.support.agent": "person.wave.2",
        "system.toast": "text.bubble",
        "system.version": "info.circle",
        "system.wifi": "wifi",
        "system.wifi.signal": "wifi"
    ]
}
