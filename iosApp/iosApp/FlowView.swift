import SwiftUI
import PickAndPenCore

/// The guided flow: one template for every step (header, progress bars, title, Back and Next),
/// with the current step's own content in the middle.
///
///   STEP 1 OF 6                Why?  (cog)
///   ▬▬ ▬▬ ▬▬ ▬▬ ▬▬ ▬▬
///   Big title
///   One-line explanation
///   ...the step's own content...
///   Back           [ Next: ... → ]
struct FlowView: View {
    @EnvironmentObject private var model: AppModel
    let open: (Route) -> Void
    /// Back to Home. Nil hides the close button (e.g. in previews).
    var onHome: (() -> Void)? = nil
    @State private var confirmingStartOver = false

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
        .startOverAlert(isPresented: $confirmingStartOver) { model.sound.stop(); model.flow.startOver() }
    }

    @ViewBuilder
    private func stepContent(_ step: Step) -> some View {
        switch step {
        case Step.feel: FeelStepView()
        case Step.progression: ProgressionStepView(onOpenNumbers: { open(.lessonPage("keys", keysNumbersPage)) })
        case Step.structure: StructureStepView()
        case Step.rhythm: RhythmStepView()
        case Step.play: PlayStepView(openSettings: { open(.settings) })
        default: ExportStepView()
        }
    }

    private func header(_ state: FlowState) -> some View {
        VStack(spacing: 12) {
            HStack {
                if let onHome {
                    CircleButton(symbol: "xmark", size: 36, action: onHome)
                        .accessibilityLabel("Back to Home")
                        .padding(.trailing, 6)
                }
                SectionLabel("Step \(state.stepNumber) of \(state.totalSteps)")
                Spacer()
                Button("Why?") { open(.why) }
                    .font(AppFont.titleMedium)
                    .foregroundStyle(Stage.subtleText)
                    .padding(.horizontal, 10)
                CircleButton(symbol: "arrow.counterclockwise", size: 36) { confirmingStartOver = true }
                    .accessibilityLabel("Start a new song")
                    .padding(.trailing, 8)
                CircleButton(symbol: "gearshape", size: 36) { open(.settings) }
                    .accessibilityLabel("Settings")
            }
            // One little bar per step; the ones you've reached are lit.
            HStack(spacing: 5) {
                ForEach(0..<Int(state.totalSteps), id: \.self) { i in
                    Capsule()
                        .fill(i < Int(state.stepNumber) ? Stage.accent : Stage.faint)
                        .frame(height: 4)
                }
            }
        }
        .padding(.top, 14)
    }

    private func footer(_ state: FlowState) -> some View {
        HStack(spacing: 8) {
            Button("Back") { model.flow.back() }
                .font(AppFont.label)
                .foregroundStyle(state.canGoBack ? Stage.subtleText : Stage.disabledText)
                .disabled(!state.canGoBack)
                .padding(.horizontal, 16)
                .padding(.vertical, 14)
            if let next = state.nextLabel {
                PrimaryButton(title: "\(next)  →", enabled: state.canGoNext) {
                    Haptics.pick()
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

extension View {
    /// Asks before throwing the current song away. "Keep my song" leaves everything as it is.
    func startOverAlert(isPresented: Binding<Bool>, onConfirm: @escaping () -> Void) -> some View {
        alert("Start a new song?", isPresented: isPresented) {
            Button("Start over", role: .destructive, action: onConfirm)
            Button("Keep my song", role: .cancel) {}
        } message: {
            Text("This clears the song you're working on and goes back to step 1.")
        }
    }
}
