import SwiftUI
import PickAndPenCore

/// Home: every skill as a card. The first time, a welcome points you at Intervals; after that a slim
/// "Continue" bar takes you back to where you were, and each card shows how far you've got.
/// New skills become new cards, so the app can grow without new tabs. Compose is one of the cards.
/// The same screen as HomeScreen.kt in the Compose app.
struct HomeView: View {
    @EnvironmentObject private var model: AppModel
    let open: (Route) -> Void

    var body: some View {
        let progress = model.progress
        let lessons = learning.lessons()
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Text("Pick & Pen").font(AppFont.display).foregroundStyle(Stage.text)
                        .lineLimit(1).minimumScaleFactor(0.7)
                    Spacer()
                    CircleButton(symbol: "gearshape", size: 44) { open(.settings) }
                        .accessibilityLabel("Settings")
                }
                .padding(.top, 14)

                if progress.isFirstLaunch {
                    welcome(lessons[0])
                } else {
                    continueBar(progress)
                }

                SectionLabel("Your skills")
                skillRow(
                    card(lessons[0], symbol: "ruler", colour: Stage.root, progress: progress),
                    card(lessons[1], symbol: "square.grid.3x3", colour: Stage.flatThird, progress: progress)
                )
                skillRow(
                    card(lessons[2], symbol: "pianokeys", colour: Stage.third, progress: progress),
                    SkillCard(symbol: "metronome", title: "Rhythm", blurb: lessons[3].subtitle, colour: Stage.flatThird,
                              status: progress.status(lesson: lessons[3]), done: progress.isDone(lesson: lessons[3])) { open(.lesson(lessons[3].id)) }
                )
                skillRow(
                    SkillCard(symbol: "chart.bar", title: "Scales", blurb: "Where the good notes live", colour: Stage.third),
                    SkillCard(symbol: "music.note.list", title: "Compose", blurb: "Put what you know into a real song", colour: Stage.fifth,
                              status: PickAndPenCore.Progress.companion.COMPOSE_STATUS) { open(.compose) }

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

    private func card(_ lesson: LearnLesson, symbol: String, colour: Color, progress: PickAndPenCore.Progress) -> SkillCard {
        SkillCard(symbol: symbol, title: lesson.title, blurb: lesson.subtitle, colour: colour,
                  status: progress.status(lesson: lesson), done: progress.isDone(lesson: lesson)) { open(.lesson(lesson.id)) }
    }

    /// The first time: what the app is for, and one clear place to start.
    @ViewBuilder
    private func welcome(_ first: LearnLesson) -> some View {
        Text(PickAndPenCore.Progress.companion.WELCOME).font(AppFont.body).foregroundStyle(Stage.subtleText)
            .fixedSize(horizontal: false, vertical: true)
        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(PickAndPenCore.Progress.companion.START_HERE)
            Text(first.title).font(AppFont.headline).foregroundStyle(Stage.text)
            Text("\(first.subtitle). \(PickAndPenCore.Progress.companion.FIRST_LESSON_NOTE)")
                .font(AppFont.bodyMedium).foregroundStyle(Stage.text.opacity(0.9))
                .fixedSize(horizontal: false, vertical: true)
            PrimaryButton(title: "Start with \(first.title)") { open(.lesson(first.id)) }
                .frame(width: 220)
                .padding(.top, 4)
            Button { open(.compose) } label: {
                Text(PickAndPenCore.Progress.companion.JUMP_TO_COMPOSE).font(AppFont.bodyMedium).underline()
                    .foregroundStyle(Stage.text.opacity(0.9))
            }
            .buttonStyle(.plain)
            .padding(.top, 4)
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            LinearGradient(colors: [Color(hex: 0xFF6A5AE0), Color(hex: 0xFFC2304F)], startPoint: .topLeading, endPoint: .bottomTrailing),
            in: RoundedRectangle(cornerRadius: 24, style: .continuous)
        )
    }

    /// After the first time: one slim bar back to where you were, or to Compose once every lesson's done.
    private func continueBar(_ progress: PickAndPenCore.Progress) -> some View {
        let lesson = progress.current
        return Button {
            if let lesson { open(.lesson(lesson.id)) } else { open(.compose) }
        } label: {
            HStack(spacing: 12) {
                Image(systemName: "play.fill").font(.system(size: 14, weight: .bold))
                    .foregroundStyle(Stage.onRoot)
                    .frame(width: 40, height: 40)
                    .background(Stage.root, in: Circle())
                VStack(alignment: .leading, spacing: 3) {
                    Text(progress.continueTitle ?? PickAndPenCore.Progress.companion.ALL_DONE_TITLE)
                        .font(AppFont.titleMedium).foregroundStyle(Stage.text)
                    Text(progress.continueDetail ?? PickAndPenCore.Progress.companion.ALL_DONE)
                        .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                    if let lesson {
                        GeometryReader { geo in
                            ZStack(alignment: .leading) {
                                Capsule().fill(Stage.faint)
                                Capsule().fill(Stage.root).frame(width: geo.size.width * CGFloat(progress.fraction(lesson: lesson)))
                            }
                        }
                        .frame(height: 4)
                        .padding(.top, 4)
                    }
                }
                Spacer(minLength: 0)
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Stage.glass, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Stage.glassBorder))
        }
        .buttonStyle(.plain)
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
    /// The small progress line, e.g. "Page 3 of 8". Nil for skills that aren't built yet.
    var status: String? = nil
    var done: Bool = false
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
                if let status {
                    Text(status).font(AppFont.labelMedium).foregroundStyle(done ? Stage.success : Stage.subtleText)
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
