import SwiftUI
import UIKit
import CoreText
import PickAndPenCore

/// The "Stage" look, the same one the Compose apps use: a deep navy-to-purple backdrop,
/// frosted glass panels, and a bold gradient per feel. Every colour lives here.
enum Stage {
    static let backdropTop = Color(hex: 0xFF0E1030)
    static let backdropBottom = Color(hex: 0xFF241245)
    static let backdrop = LinearGradient(colors: [backdropTop, backdropBottom], startPoint: .top, endPoint: .bottom)

    /// See-through white for panels and buttons, so the backdrop shows through ("glass").
    static let glass = Color(hex: 0x1FFFFFFF)
    static let glassBorder = Color(hex: 0x33FFFFFF)
    static let faint = Color(hex: 0x26FFFFFF)

    static let text = Color.white
    static let subtleText = Color(hex: 0xB3FFFFFF)
    static let disabledText = Color(hex: 0x59FFFFFF)

    /// Main buttons are solid white with dark text.
    static let accent = Color.white
    static let onAccent = Color(hex: 0xFF15102E)

    // The circle of fifths and the fretboard.
    static let tonic = Color(hex: 0xFFF7B24A)
    static let onTonic = Color(hex: 0xFF241245)
    static let inKey = Color(hex: 0xFF6A5AE0)
    static let onInKey = Color.white
    static let majorRing = Color(hex: 0x24FFFFFF)
    static let minorRing = Color(hex: 0x14FFFFFF)
    static let centre = Color(hex: 0xFF1A1440)

    // The lessons: one colour per job a note does in a chord, the same everywhere it appears.
    static let root = Color(hex: 0xFFF7B24A)
    static let onRoot = Color(hex: 0xFF241245)
    static let third = Color(hex: 0xFF2FA38A)
    static let flatThird = Color(hex: 0xFF6A5AE0)
    static let fifth = Color(hex: 0xFF2F6AB0)
    static let flatSeventh = Color(hex: 0xFFC2304F)
    /// A note that isn't in the chord.
    static let wrongNote = Color(hex: 0xFF8A8499)
    /// A plain note with no job yet, e.g. the note names on the first Intervals page.
    static let hiddenNote = Color(hex: 0xE6FFFFFF)
    static let success = Color(hex: 0xFF2FA38A)
    /// Links and the small status lines under songs.
    static let link = Color(hex: 0xFFC9D8FF)
    /// Delete, and other things you can't take back (or can only undo for a moment).
    static let danger = Color(hex: 0xFFFF8A9B)
    /// The Undo bar.
    static let snackbar = Color(hex: 0xFF2E2752)

    /// The colour for a distance label ("R", "3", "b3", "5", "b7" or "8"), and the text colour on top of it.
    static func colours(forLabel label: String) -> (Color, Color) {
        switch label {
        case "R", "8": return (root, onRoot)
        case "3": return (third, .white)
        case "b3": return (flatThird, .white)
        case "5": return (fifth, .white)
        case "b7": return (flatSeventh, .white)
        default: return (wrongNote, .white)
        }
    }

    /// Each feel's two gradient colours (bright, then deep).
    static func colours(for feel: Feel) -> [Color] {
        if feel == Feel.sad { return [Color(hex: 0xFF3F7CC4), Color(hex: 0xFF1B2A55)] }
        if feel == Feel.bluesy { return [Color(hex: 0xFF6A5AE0), Color(hex: 0xFF2A1F73)] }
        if feel == Feel.uplifting { return [Color(hex: 0xFFF7B24A), Color(hex: 0xFFE5603B)] }
        return [Color(hex: 0xFFD23A5A), Color(hex: 0xFF4A0E25)] // epic
    }

    static func gradient(for feel: Feel) -> LinearGradient {
        LinearGradient(colors: colours(for: feel), startPoint: .topLeading, endPoint: .bottomTrailing)
    }

    /// An SF Symbol for each feel: a teardrop, a note, a sun, mountains.
    static func symbol(for feel: Feel) -> String {
        if feel == Feel.sad { return "drop" }
        if feel == Feel.bluesy { return "music.note" }
        if feel == Feel.uplifting { return "sun.max" }
        return "mountain.2"
    }
}

extension Color {
    /// A colour written the same way as in the Kotlin code: 0xAARRGGBB.
    init(hex: UInt32) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: Double((hex >> 24) & 0xFF) / 255
        )
    }
}

/// Space Grotesk, the app's font. It's one "variable" font file that covers every weight,
/// so instead of picking a file per weight we ask for a point on its weight axis (300 to 700).
enum AppFont {
    private static let registered: Bool = {
        // The build copies the font into the app bundle (see the "Compile Kotlin" build phase).
        guard let url = Bundle.main.url(forResource: "space_grotesk", withExtension: "ttf") else { return false }
        return CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
    }()

    static func make(_ size: CGFloat, weight: CGFloat = 400) -> Font {
        _ = registered
        let wght = 0x77676874 // the four letters "wght" packed into a number: the weight axis
        let attributes: [UIFontDescriptor.AttributeName: Any] = [
            .family: "Space Grotesk",
            UIFontDescriptor.AttributeName(rawValue: kCTFontVariationAttribute as String): [wght: weight],
        ]
        let font = UIFont(descriptor: UIFontDescriptor(fontAttributes: attributes), size: size)
        return Font(font as CTFont)
    }

    // The same text styles as the Compose theme.
    static let display = make(34, weight: 700)
    static let headline = make(24, weight: 700)
    static let title = make(22, weight: 700)
    static let titleMedium = make(16, weight: 500)
    static let body = make(16)
    static let bodyMedium = make(15)
    static let bodySmall = make(12)
    static let label = make(16, weight: 600)
    static let labelMedium = make(12, weight: 500)
    static let labelSmall = make(11, weight: 600)
}

/// A small tap you feel, for picking things. The kind of detail that makes an app feel native.
enum Haptics {
    static func pick() {
        UISelectionFeedbackGenerator().selectionChanged()
    }
}
