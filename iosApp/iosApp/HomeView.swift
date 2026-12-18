import SwiftUI
import SketchpadCore

/// Home: what to do next, and every skill as a card. New skills become new cards, so the app can grow
/// without new tabs. Compose is one of the cards: it's where you use what you've learned.
/// The same screen as HomeScreen.kt in the Compose app.
struct HomeView: View {
    @EnvironmentObject private var model: AppModel
    let open: (Route) -> Void

    var body: some View {
        let done = model.done
        let lessons = learning.lessons()
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Text("What's next").font(AppFont.display).foregroundStyle(Stage.text)
                    Spacer()
                    CircleButton(symbol: "gearshape", size: 44) { open(.settings) }
                        .accessibilityLabel("Settings")
                }
                .padding(.top, 14)

                upNext(done: done, lessons: lessons)

                SectionLabel("Your skills")
                skillRow(
                    SkillCard(symbol: "ruler", title: lessons[0].title, blurb: lessons[0].subtitle, colour: Stage.root,
                              done: done.contains(lessons[0].id)) { open(.lesson(lessons[0].id)) },
                    SkillCard(symbol: "square.grid.3x3", title: lessons[1].title, blurb: lessons[1].subtitle, colour: Stage.flatThird,
                              done: done.contains(lessons[1].id)) { open(.lesson(lessons[1].id)) }
                )
                skillRow(
                    SkillCard(symbol: "pianokeys", title: lessons[2].title, blurb: lessons[2].subtitle, colour: Stage.third,
                              done: done.contains(lessons[2].id)) { open(.lesson(lessons[2].id)) },
                    SkillCard(symbol: "music.note.list", title: "Compose", blurb: "Put what you know into a real song", colour: Stage.fifth) { open(.compose) }
                )
                skillRow(
                    SkillCard(symbol: "metronome", title: "Rhythm", blurb: "Strum and fingerpick patterns", colour: Stage.flatThird),
                    SkillCard(symbol: "chart.bar", title: "Scales", blurb: "Where the good notes live", colour: Stage.third)
                )
                HStack(alignment: .top, spacing: 10) {
                    SkillCard(symbol: "arrow.up.right", title: "Bends", blurb: "Hit the right pitch every time", colour: Stage.flatSeventh)
                    Color.clear.frame(maxWidth: .infinity)
                }
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 16)
        }
        .stageBackground()
        .toolbar(.hidden, for: .navigationBar)
    }

    @ViewBuilder
    private func upNext(done: Set<String>, lessons: [LearnLesson]) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            if let next = learning.nextLesson(done: done) {
                SectionLabel("Up next · Lesson \(learning.number(lesson: next)) of \(lessons.count)")
                Text(next.title).font(AppFont.headline).foregroundStyle(Stage.text)
                Text(next.subtitle).font(AppFont.bodyMedium).foregroundStyle(Stage.text.opacity(0.9))
                    .fixedSize(horizontal: false, vertical: true)
                PrimaryButton(title: done.isEmpty ? "Start" : "Continue") { open(.lesson(next.id)) }
                    .frame(width: 160)
                    .padding(.top, 4)
            } else {
                SectionLabel("Up next")
                Text("Use what you know").font(AppFont.headline).foregroundStyle(Stage.text)
                Text("You've done every lesson so far. Put them to work in a song, or go back to any lesson from below.")
                    .font(AppFont.bodyMedium).foregroundStyle(Stage.text.opacity(0.9))
                    .fixedSize(horizontal: false, vertical: true)
                PrimaryButton(title: "Open Compose") { open(.compose) }
                    .frame(width: 180)
                    .padding(.top, 4)
            }
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            LinearGradient(colors: [Color(hex: 0xFF6A5AE0), Color(hex: 0xFFC2304F)], startPoint: .topLeading, endPoint: .bottomTrailing),
            in: RoundedRectangle(cornerRadius: 24, style: .continuous)
        )
    }

    /// Two cards side by side, both as tall as the taller one.
    private func skillRow(_ first: SkillCard, _ second: SkillCard) -> some View {
        HStack(alignment: .top, spacing: 10) {
            first.frame(maxHeight: .infinity, alignment: .top)
            second.frame(maxHeight: .infinity, alignment: .top)
        }
        .fixedSize(horizontal: false, vertical: true)
    }
}

/// One skill. A nil [action] means it isn't built yet: the card shows "Soon" and is faded.
private struct SkillCard: View {
    let symbol: String
    let title: String
    let blurb: String
    let colour: Color
    /// nil: no progress to show.
    var done: Bool? = nil
    var action: (() -> Void)? = nil

    var body: some View {
        Button { action?() } label: {
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 10) {
                    Image(systemName: symbol)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(.white)
                        .frame(width: 32, height: 32)
                        .background(colour, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                    Text(title).font(AppFont.titleMedium).foregroundStyle(Stage.text)
                        .lineLimit(1).minimumScaleFactor(0.75)
                    Spacer(minLength: 0)
                    if action == nil {
                        Text("Soon").font(AppFont.labelMedium).foregroundStyle(Stage.subtleText)
                            .fixedSize()
                    }
                }
                Text(blurb).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                    .fixedSize(horizontal: false, vertical: true)
                if done == true {
                    Text("Done ✓").font(AppFont.labelMedium).foregroundStyle(Stage.success)
                }
                Spacer(minLength: 0)
            }
            .padding(14)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .background(Stage.glass, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(Stage.glassBorder))
            .opacity(action == nil ? 0.55 : 1)
        }
        .buttonStyle(.plain)
        .disabled(action == nil)
    }
}

struct HomeView_Previews: PreviewProvider {
    static var previews: some View {
        NavigationStack { HomeView(open: { _ in }) }
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
