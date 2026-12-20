import SwiftUI
import PickAndPenCore

/// The flow: one template for every step (header, title, Back and Next), with the current step's
/// own content in the middle. The first four steps are guided and show progress bars; from Your loop
/// on, the header names the song instead.
///
///   (x) STEP 1 OF 4            Why?  (cog)        (<) COMPOSE · UNTITLED IN A MINOR   Why? (cog)
///   ▬▬ ▬▬ ▬▬ ▬▬
///   Big title
///   One-line explanation
///   ...the step's own content...
///   Back           [ Next: ... → ]
struct FlowView: View {
    @EnvironmentObject private var model: AppModel
    let open: (Route) -> Void
    /// Back to Your songs (or Home). Nil hides the close button (e.g. in previews).
    var onHome: (() -> Void)? = nil

    var body: some View {
        let state = model.state
        VStack(spacing: 0) {
            header(state)
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    Text(state.step.title).font(AppFont.display).foregroundStyle(Stage.text)
                    Text(state.step.subtitle).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.top, 6)
                        .padding(.bottom, 20)
                    stepContent(state.step)
                }
                .padding(.top, 22)
                .padding(.bottom, 16)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            // Each step starts at the top, not wherever the last one was scrolled to.
            .id(state.step)
            footer(state)
        }
        .padding(.horizontal, 20)
        .stageBackground()
        .toolbar(.hidden, for: .navigationBar)
        .animation(.easeInOut(duration: 0.2), value: state.step)
    }

    @ViewBuilder
    private func stepContent(_ step: Step) -> some View {
        switch step {
        case Step.feel: FeelStepView()
        case Step.progression: ProgressionStepView(onOpenNumbers: { open(.lessonPage("keys", keysNumbersPage)) })
        case Step.rhythm: RhythmStepView()
        case Step.loop: LoopStepView(openSettings: { open(.settings) })
        case Step.song: SongStepView(openBarsLesson: { open(.lessonPage("bars", 0)) })
        case Step.playSong: PlaySongStepView(openSettings: { open(.settings) })
        default: ExportStepView()
        }
    }

    private func header(_ state: FlowState) -> some View {
        // Steps before Your loop show where you are in the steps; from Your loop on, the header names the song.
        let guided = state.step.ordinal < Step.loop.ordinal
        return VStack(spacing: 12) {
            HStack {
                if let onHome {
                    CircleButton(symbol: guided ? "xmark" : "chevron.left", size: 36) { onHome() }
                        .accessibilityLabel("Your songs")
                        .padding(.trailing, 6)
                }
                if guided {
                    SectionLabel("Step \(state.stepNumber) of \(state.totalSteps)")
                } else {
                    SectionLabel("Compose · \(model.songName)").lineLimit(1)
                }
                Spacer()
                Button("Why?") { open(.why) }
                    .font(AppFont.titleMedium)
                    .foregroundStyle(Stage.subtleText)
                    .padding(.horizontal, 10)
                CircleButton(symbol: "gearshape", size: 36) { open(.settings) }
                    .accessibilityLabel("Settings")
            }
            if guided {
                // One little bar per guided step; the ones you've reached are lit.
                HStack(spacing: 5) {
                    ForEach(0..<Int(state.totalSteps), id: \.self) { i in
                        Capsule()
                            .fill(i < Int(state.stepNumber) ? Stage.accent : Stage.faint)
                            .frame(height: 4)
                    }
                }
            }
        }
        .padding(.top, 14)
    }

    private func footer(_ state: FlowState) -> some View {
        HStack(spacing: 8) {
            Button("Back") { model.sound.stop(); model.flow.back() }
                .font(AppFont.label)
                .foregroundStyle(state.canGoBack ? Stage.subtleText : Stage.disabledText)
                .disabled(!state.canGoBack)
                .padding(.horizontal, 16)
                .padding(.vertical, 14)
            // Your loop could be where you stay; growing it into a song is the next thing, not the last.
            if let next = state.step == Step.loop ? "Grow it into a song" : state.nextLabel {
                PrimaryButton(title: "\(next)  →", enabled: state.canGoNext) {
                    Haptics.pick()
                    model.sound.stop()
                    model.flow.next()
                }
            } else {
                Spacer()
            }
        }
        .padding(.bottom, 8)
    }
}

struct FlowView_Previews: PreviewProvider {
    static var previews: some View {
        NavigationStack { FlowView(open: { _ in }) }
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
