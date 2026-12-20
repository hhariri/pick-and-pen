import SwiftUI
import PickAndPenCore

/// Grow it into a song: the song as a timeline, its parts (each with its own chords and length),
/// and the order they play in. The loop is the verse; every other part is something you add.
/// The same screen as SongStep.kt in the Compose app.
struct SongStepView: View {
    @EnvironmentObject private var model: AppModel
    /// Opens the Bars and beats lesson, for "What is a bar?".
    let openBarsLesson: () -> Void

    @State private var adding = false
    @State private var addingBlock = false
    @State private var editing: OrderEntry?
    /// The block being dragged, by its key.
    @State private var dragging: Int32?

    var body: some View {
        let song = model.song
        if let key = song.key {
            VStack(alignment: .leading, spacing: 14) {
                GlassPanel {
                    SectionLabel(ComposeHelp.shared.timelineTitle(song: song)).padding(.bottom, 10)
                    SongTimeline(song: song, playing: nil, playhead: nil)
                }

                HStack {
                    SectionLabel("Parts")
                    Spacer()
                    SmallAction(title: "+ Add a part") { adding = true }
                }
                ForEach(song.parts, id: \.id) { part in
                    PartRow(part: part, key: key, song: song)
                }

                HStack {
                    SectionLabel("Song order")
                    Spacer()
                    SmallAction(title: "+ Add to the order") { addingBlock = true }
                }
                VStack(spacing: 8) {
                    ForEach(Array(song.order.enumerated()), id: \.element.key) { index, entry in
                        orderRow(song: song, entry: entry, index: index)
                    }
                }
                Text("Hold and drag a block to move it. Tap a block in the order to change just that one, like a longer last chorus.")
                    .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .onDisappear { model.sound.stop() }
            .sheet(isPresented: $adding, onDismiss: { model.sound.stop() }) {
                AddPartSheet(song: song, key: key,
                             onAdd: { type, progression, bars in
                                 adding = false
                                 model.flow.addPart(type: type, progression: progression, bars: bars)
                             },
                             onWhatIsABar: {
                                 adding = false
                                 openBarsLesson()
                             })
                    .environmentObject(model)
            }
            .sheet(item: Binding(get: { editing.map(IdentifiedEntry.init) }, set: { editing = $0?.entry })) { item in
                if let part = ComposeHelp.shared.part(song: song, entry: item.entry) {
                    BlockLengthSheet(part: part, bars: Int(ComposeHelp.shared.barsOf(song: song, entry: item.entry))) { bars in
                        editing = nil
                        model.flow.setBlockBars(key: item.entry.key, bars: bars.map { KotlinInt(int: Int32($0)) })
                    }
                    .presentationDetents([.height(320)])
                }
            }
            .sheet(isPresented: $addingBlock) {
                addToOrder(song: song)
                    .presentationDetents([.medium])
            }
        }
    }

    private func orderRow(song: SongDraft, entry: OrderEntry, index: Int) -> some View {
        let part = ComposeHelp.shared.part(song: song, entry: entry)
        let bars = Int(ComposeHelp.shared.barsOf(song: song, entry: entry))
        let longer = part.map { bars > Int($0.bars) } ?? false
        return HStack(spacing: 10) {
            Image(systemName: "line.3.horizontal")
                .foregroundStyle(Stage.subtleText)
                .frame(width: 36, height: 52)
                .accessibilityHidden(true)
            Circle().fill(partColour(part?.type)).frame(width: 10, height: 10)
            Button { editing = entry } label: {
                HStack {
                    Text(part?.type.label ?? "").font(AppFont.titleMedium).foregroundStyle(Stage.text)
                    Spacer()
                    Text(entry.barsOverride != nil ? "\(bars) (\(longer ? "longer" : "shorter"))" : "\(bars)")
                        .font(AppFont.bodyMedium)
                        .foregroundStyle(entry.barsOverride != nil ? Stage.link : Stage.subtleText)
                }
                .frame(maxHeight: .infinity)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            Button { model.flow.removeSection(id: entry.key) } label: {
                Image(systemName: "xmark").foregroundStyle(Stage.subtleText).frame(width: 36, height: 36)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Remove this \(part?.type.label ?? "part")")
        }
        .frame(height: 56)
        .padding(.trailing, 6)
        .background(dragging == entry.key ? Stage.glassBorder : Stage.glass, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Stage.glassBorder))
        // Hold and drag to move. Dropping on another block puts this one where that one is.
        .draggable(String(entry.key)) {
            Text(part?.type.label ?? "").font(AppFont.titleMedium).foregroundStyle(Stage.text)
                .padding(12).background(Stage.backdropBottom, in: RoundedRectangle(cornerRadius: 12))
                .onAppear { dragging = entry.key }
        }
        .dropDestination(for: String.self) { items, _ in
            dragging = nil
            guard let moved = items.first.flatMap(Int32.init),
                  let from = song.order.firstIndex(where: { $0.key == moved }) else { return false }
            model.flow.moveSection(from: Int32(from), to: Int32(index))
            return true
        }
        .accessibilityAction(named: "Move up") {
            if index > 0 { model.flow.moveSection(from: Int32(index), to: Int32(index - 1)) }
        }
        .accessibilityAction(named: "Move down") {
            if index < song.order.count - 1 { model.flow.moveSection(from: Int32(index), to: Int32(index + 1)) }
        }
    }

    private func addToOrder(song: SongDraft) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Add to the order").font(AppFont.headline).foregroundStyle(Stage.text)
            Text("It goes at the end. Drag it where you want it.").font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
            ForEach(song.parts, id: \.id) { part in
                Button {
                    addingBlock = false
                    model.flow.addBlock(partId: part.id)
                } label: {
                    Text("\(part.type.label) · \(ComposeHelp.shared.plural(n: part.bars, word: "bar"))")
                        .font(AppFont.label).foregroundStyle(Stage.text)
                        .frame(maxWidth: .infinity, minHeight: 52)
                        .overlay(Capsule().strokeBorder(Stage.glassBorder))
                }
                .buttonStyle(.plain)
            }
            Spacer(minLength: 0)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Stage.backdropBottom.ignoresSafeArea())
        .preferredColorScheme(.dark)
    }
}

/// OrderEntry isn't Identifiable in Swift, so the length sheet wraps it in this.
private struct IdentifiedEntry: Identifiable {
    let entry: OrderEntry
    var id: Int32 { entry.key }
}

/// Each part type keeps one colour everywhere it shows.
func partColour(_ type: SectionType?) -> Color {
    switch type {
    case SectionType.verse: return Stage.inKey
    case SectionType.chorus: return Stage.third
    case SectionType.intro: return Stage.fifth
    case SectionType.solo: return Stage.flatSeventh
    case SectionType.outro: return Stage.root
    default: return Stage.faint
    }
}

/// The song from start to end, each block as wide as it is long. [playing] lights one block, and
/// [playhead] (0 to 1 through that block) draws a line where the music is now.
struct SongTimeline: View {
    let song: SongDraft
    let playing: Int?
    let playhead: Double?
    var onTap: ((Int) -> Void)? = nil

    var body: some View {
        let lengths = ComposeHelp.shared.lengths(song: song).map { Int(truncating: $0) }
        // Short parts still get room for their name.
        let least = max(Double(lengths.reduce(0, +)) / 6, 1)
        let weights = lengths.map { max(Double($0), least) }
        let total = weights.reduce(0, +)
        GeometryReader { geo in
            let gap: CGFloat = 4
            let room = geo.size.width - gap * CGFloat(max(lengths.count - 1, 0))
            HStack(spacing: gap) {
                ForEach(Array(song.order.enumerated()), id: \.element.key) { i, entry in
                    let part = ComposeHelp.shared.part(song: song, entry: entry)
                    let lit = i == playing
                    let colour = lit ? Stage.onAccent : Stage.text
                    VStack(alignment: .leading) {
                        Text(part?.type.label ?? "").font(AppFont.labelSmall).foregroundStyle(colour).lineLimit(1)
                        Spacer(minLength: 0)
                        Text("\(lengths[i])").font(AppFont.labelSmall).foregroundStyle(colour.opacity(0.75))
                    }
                    .padding(.horizontal, 4)
                    .padding(.vertical, 6)
                    .frame(width: total > 0 ? room * CGFloat(weights[i] / total) : 0, alignment: .leading)
                    .frame(maxHeight: .infinity)
                    .background(lit ? Stage.accent : partColour(part?.type).opacity(0.55), in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                    .overlay(alignment: .leading) {
                        if lit, let playhead {
                            GeometryReader { block in
                                Rectangle().fill(Stage.onAccent).frame(width: 2)
                                    .offset(x: block.size.width * min(max(playhead, 0.02), 1) - 1)
                            }
                        }
                    }
                    .contentShape(Rectangle())
                    .onTapGesture { onTap?(i) }
                    .accessibilityElement(children: .combine)
                    .accessibilityAddTraits(onTap != nil ? .isButton : [])
                }
            }
        }
        .frame(height: 52)
    }
}

private struct SmallAction: View {
    let title: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title).font(AppFont.label).foregroundStyle(Stage.text)
                .padding(.horizontal, 14).padding(.vertical, 8)
                .overlay(Capsule().strokeBorder(Stage.glassBorder))
        }
        .buttonStyle(.plain)
    }
}

/// One part: its chords and length, − and + a round at a time, and × to take it out.
/// Tapping its name plays it. The loop is the verse and can't be taken out.
private struct PartRow: View {
    @EnvironmentObject private var model: AppModel
    let part: Part
    let key: Key
    let song: SongDraft

    var body: some View {
        let isLoop = ComposeHelp.shared.isLoop(song: song, part: part)
        let chords = ComposeHelp.shared.partChords(song: song, part: part)
        let round = Int(part.roundLength)
        let bars = Int(part.bars)
        HStack(spacing: 4) {
            Circle().fill(partColour(part.type)).frame(width: 10, height: 10).padding(.trailing, 6)
            Button {
                model.sound.loop(chords: Music.shared.chords(progression: part.progression, key: key), tempo: song.tempo, pattern: song.rhythm)
            } label: {
                VStack(alignment: .leading, spacing: 2) {
                    Text(part.type.label).font(AppFont.titleMedium).foregroundStyle(Stage.text)
                    Text(isLoop ? "\(chords) · your loop" : chords).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText).lineLimit(1)
                    Text("\(ComposeHelp.shared.plural(n: part.bars, word: "bar")) · \(ComposeHelp.shared.lengthText(bars: part.bars, roundLength: part.roundLength))")
                        .font(AppFont.bodySmall).foregroundStyle(Stage.link)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityHint("Plays this part")
            StepButton(symbol: "minus", enabled: part.rounds > 1) { model.flow.setPartBars(partId: part.id, bars: Int32(bars - round)) }
                .accessibilityLabel("Shorter")
            StepButton(symbol: "plus", enabled: bars + round <= Int(ComposeHelp.shared.maxBars(roundLength: part.roundLength))) {
                model.flow.setPartBars(partId: part.id, bars: Int32(bars + round))
            }
            .accessibilityLabel("Longer")
            if isLoop {
                Color.clear.frame(width: 36, height: 36)
            } else {
                Button { model.flow.removePart(partId: part.id) } label: {
                    Image(systemName: "xmark").foregroundStyle(Stage.subtleText).frame(width: 36, height: 36)
                }
                .buttonStyle(.plain)
                .accessibilityLabel("Remove \(part.type.label)")
            }
        }
        .padding(.leading, 14).padding(.trailing, 6).padding(.vertical, 8)
        .background(Stage.glass, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Stage.glassBorder))
    }
}

private struct StepButton: View {
    let symbol: String
    let enabled: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: symbol).font(.system(size: 13, weight: .bold)).foregroundStyle(Stage.text)
                .frame(width: 36, height: 36)
                .overlay(Circle().strokeBorder(Stage.glassBorder))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.35)
    }
}

/// − 8 bars + with "4 chords, round twice" under it. Lengths move a whole round at a time.
struct LengthStepper: View {
    let bars: Int
    let roundLength: Int
    let onChange: (Int) -> Void

    var body: some View {
        let max = Int(ComposeHelp.shared.maxBars(roundLength: Int32(roundLength)))
        HStack {
            CircleButton(symbol: "minus", size: 44) { if bars > roundLength { onChange(bars - roundLength) } }
                .accessibilityLabel("Shorter")
            VStack(spacing: 2) {
                Text(ComposeHelp.shared.plural(n: Int32(bars), word: "bar")).font(AppFont.headline).foregroundStyle(Stage.text)
                Text(ComposeHelp.shared.lengthText(bars: Int32(bars), roundLength: Int32(roundLength)))
                    .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
            }
            .frame(maxWidth: .infinity)
            .accessibilityElement(children: .combine)
            CircleButton(symbol: "plus", size: 44) { if bars + roundLength <= max { onChange(bars + roundLength) } }
                .accessibilityLabel("Longer")
        }
    }
}

/// Pick a part type, chords for it (each with why), and how long it lasts.
struct AddPartSheet: View {
    @EnvironmentObject private var model: AppModel
    let song: SongDraft
    let key: Key
    let onAdd: (SectionType, Progression, Int32) -> Void
    let onWhatIsABar: () -> Void

    @State private var type: SectionType?
    @State private var picked: Progression?
    @State private var bars = 8

    var body: some View {
        let types = ComposeHelp.shared.addableTypes()
        let taken = Set(song.parts.map { $0.type })
        let current = type ?? types.first(where: { !taken.contains($0) }) ?? types[0]
        let ideas = ComposeHelp.shared.partSuggestions(song: song, type: current)
        let choice = picked.flatMap { p in ideas.first { $0 == p } } ?? ideas.first

        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text("Add a part").font(AppFont.headline).foregroundStyle(Stage.text)
                Text("What should come next? Each part gets its own chords and its own length.")
                    .font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                    .fixedSize(horizontal: false, vertical: true)
                HStack(spacing: 8) {
                    ForEach(types, id: \.self) { t in
                        Chip(title: t.label, selected: t == current) {
                            model.sound.stop()
                            type = t
                            picked = nil
                            if let first = ComposeHelp.shared.partSuggestions(song: song, type: t).first {
                                bars = Int(ComposeHelp.shared.startingBars(progression: first))
                            }
                        }
                    }
                }
                SectionLabel("Chords for your \(current.label.lowercased())")
                ForEach(ideas, id: \.self) { idea in
                    suggestion(chords: ComposeHelp.shared.chordsText(progression: idea, key: key), why: idea.why,
                               selected: idea == choice) {
                        picked = idea
                        bars = Int(ComposeHelp.shared.startingBars(progression: idea))
                        model.sound.loop(chords: Music.shared.chords(progression: idea, key: key), tempo: song.tempo, pattern: song.rhythm)
                    }
                }
                suggestion(chords: "Build my own", why: "Pick chords from your key, one bar at a time.", selected: false, badge: "Soon", action: nil)
                if let choice {
                    SectionLabel("How long")
                    LengthStepper(bars: bars, roundLength: choice.bars.count) { bars = $0 }
                    Text("The chords repeat to fill it. Lengths go up a whole round at a time, so the part always ends where it started.")
                        .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                    Button("What is a bar?", action: onWhatIsABar)
                        .font(AppFont.bodyMedium).underline().foregroundStyle(Stage.link)
                    PrimaryButton(title: "Add \(current.label.lowercased())") {
                        model.sound.stop()
                        onAdd(current, choice, Int32(bars))
                    }
                    .padding(.top, 4)
                }
            }
            .padding(20)
        }
        .background(Stage.backdropBottom.ignoresSafeArea())
        .preferredColorScheme(.dark)
        .onAppear {
            if let first = ideas.first { bars = Int(ComposeHelp.shared.startingBars(progression: first)) }
        }
    }

    private func suggestion(chords: String, why: String, selected: Bool, badge: String? = nil, action: (() -> Void)?) -> some View {
        Button { action?() } label: {
            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(chords).font(AppFont.titleMedium).foregroundStyle(Stage.text)
                    Spacer()
                    if let badge { Text(badge).font(AppFont.labelMedium).foregroundStyle(Stage.subtleText) }
                }
                Text(why).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                    .fixedSize(horizontal: false, vertical: true)
                    .multilineTextAlignment(.leading)
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(selected ? Stage.glassBorder : Stage.glass, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(selected ? Stage.accent : Stage.glassBorder, lineWidth: selected ? 2 : 1))
            .opacity(action == nil ? 0.55 : 1)
        }
        .buttonStyle(.plain)
        .disabled(action == nil)
        .accessibilityAddTraits(selected ? [.isSelected] : [])
    }
}

/// Give one block of the order its own length, like a longer last chorus.
private struct BlockLengthSheet: View {
    let part: Part
    @State var bars: Int
    let onDone: (Int?) -> Void

    var body: some View {
        let name = part.type.label.lowercased()
        VStack(alignment: .leading, spacing: 14) {
            Text("Just this \(name)").font(AppFont.headline).foregroundStyle(Stage.text)
            Text("Make this one block longer or shorter. The \(name) everywhere else stays \(ComposeHelp.shared.plural(n: part.bars, word: "bar")).")
                .font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                .fixedSize(horizontal: false, vertical: true)
            LengthStepper(bars: bars, roundLength: Int(part.roundLength)) { bars = $0 }
            HStack(spacing: 10) {
                Button { onDone(nil) } label: {
                    Text("Same as the part").font(AppFont.label).foregroundStyle(Stage.text)
                        .frame(maxWidth: .infinity, minHeight: 56)
                        .overlay(Capsule().strokeBorder(Stage.glassBorder))
                }
                .buttonStyle(.plain)
                PrimaryButton(title: "Done") { onDone(bars) }
            }
            Spacer(minLength: 0)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Stage.backdropBottom.ignoresSafeArea())
        .preferredColorScheme(.dark)
    }
}

struct SongStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { SongStepView(openBarsLesson: {}).padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
