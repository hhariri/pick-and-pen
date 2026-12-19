import SwiftUI
import PickAndPenCore

// Small building blocks every screen shares. Change one here and the whole app follows.

/// A frosted-glass card.
struct GlassPanel<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) { content }
            .padding(18)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Stage.glass, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous).strokeBorder(Stage.glassBorder))
    }
}

/// Small capitals label, e.g. "YOUR STARTING POINT".
struct SectionLabel: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text.uppercased())
            .font(AppFont.labelSmall)
            .tracking(1.5)
            .foregroundStyle(Stage.subtleText)
    }
}

/// The big white pill button.
struct PrimaryButton: View {
    let title: String
    var enabled: Bool = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(AppFont.label)
                .frame(maxWidth: .infinity, minHeight: 56)
                .foregroundStyle(enabled ? Stage.onAccent : Stage.disabledText)
                .background(enabled ? Stage.accent : Stage.faint, in: Capsule())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

/// A round glass button holding an SF Symbol, e.g. play, stop or the settings cog.
struct CircleButton: View {
    let symbol: String
    var size: CGFloat = 40
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: size * 0.36, weight: .semibold))
                .foregroundStyle(Stage.text)
                .frame(width: size, height: size)
                .background(Stage.glass, in: Circle())
                .overlay(Circle().strokeBorder(Stage.glassBorder))
        }
        .buttonStyle(.plain)
    }
}

/// Play when stopped, stop when playing.
struct PlayStopButton: View {
    let isPlaying: Bool
    var size: CGFloat = 44
    let action: () -> Void

    var body: some View {
        CircleButton(symbol: isPlaying ? "stop.fill" : "play.fill", size: size, action: action)
            .accessibilityLabel(isPlaying ? "Stop" : "Play")
    }
}

/// A pill-shaped outlined button, e.g. "Hear it".
struct PillButton: View {
    let title: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(AppFont.titleMedium)
                .foregroundStyle(Stage.text)
                .padding(.horizontal, 16)
                .padding(.vertical, 9)
                .overlay(Capsule().strokeBorder(Stage.glassBorder))
        }
        .buttonStyle(.plain)
    }
}

/// A card you pick by tapping: glass when it isn't picked, tinted with the feel's colours when it is.
struct ChoiceCard<Content: View>: View {
    let selected: Bool
    let accent: [Color]
    let action: () -> Void
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) { content }
            .padding(18)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background {
                let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)
                ZStack {
                    if selected {
                        shape.fill(LinearGradient(colors: accent.map { $0.opacity(0.35) }, startPoint: .topLeading, endPoint: .bottomTrailing))
                        shape.strokeBorder(LinearGradient(colors: accent, startPoint: .topLeading, endPoint: .bottomTrailing), lineWidth: 2)
                    } else {
                        shape.fill(Stage.glass)
                        shape.strokeBorder(Stage.glassBorder)
                    }
                }
            }
            .contentShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
            .onTapGesture(perform: action)
            .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

/// A progression as a card: name, play button, its chords four bars to a line, and why it works.
/// Used for the verse picks (step 2) and the chorus suggestions (step 3).
struct ProgressionCard: View {
    let progression: Progression
    let key: Key
    let selected: Bool
    let accent: [Color]
    /// The bar that's sounding, if this card is the one playing.
    let playingBar: Int?
    let isPlaying: Bool
    let onPick: () -> Void
    let onStop: () -> Void

    var body: some View {
        let chords = Music.shared.chords(progression: progression, key: key)
        ChoiceCard(selected: selected, accent: accent, action: onPick) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(progression.name).font(AppFont.title).foregroundStyle(Stage.text)
                    Text("\(progression.bars.count) bars").font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                }
                Spacer()
                PlayStopButton(isPlaying: isPlaying, action: isPlaying ? onStop : onPick)
            }
            // Four bars to a line, the way chord charts are written, so a 12-bar reads as three lines.
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 6), count: 4), alignment: .leading, spacing: 6) {
                ForEach(Array(chords.enumerated()), id: \.offset) { bar, chord in
                    ChordChip(symbol: chord.shortSymbol, numeral: progression.bars[bar], lit: bar == playingBar)
                }
            }
            .padding(.vertical, 14)
            Text(progression.why).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

/// One bar: the chord name, with its Roman numeral underneath. White while it's sounding.
struct ChordChip: View {
    let symbol: String
    let numeral: String
    let lit: Bool

    var body: some View {
        let colour = lit ? Stage.onAccent : Stage.text
        VStack(spacing: 0) {
            Text(symbol).font(AppFont.titleMedium).foregroundStyle(colour)
            Text(numeral).font(AppFont.bodySmall).foregroundStyle(colour.opacity(0.7))
        }
        .padding(.vertical, 8)
        .frame(maxWidth: .infinity)
        .background(lit ? Stage.accent : Stage.faint, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .animation(.easeOut(duration: 0.12), value: lit)
    }
}

/// A numbered line in a list of steps, e.g. "1  Open GarageBand".
struct NumberedLine: View {
    let number: Int
    let text: String

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Text("\(number)")
                .font(AppFont.labelMedium)
                .foregroundStyle(Stage.text)
                .frame(width: 24, height: 24)
                .background(Stage.faint, in: Circle())
            Text(text).font(AppFont.bodyMedium).foregroundStyle(Stage.text)
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(.vertical, 5)
    }
}

/// The backdrop gradient, edge to edge. Every screen sits on it.
struct StageBackground: ViewModifier {
    func body(content: Content) -> some View {
        content.background(Stage.backdrop.ignoresSafeArea())
    }
}

extension View {
    func stageBackground() -> some View { modifier(StageBackground()) }
}
