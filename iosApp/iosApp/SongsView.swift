import SwiftUI
import PickAndPenCore

/// Compose opens here: every song you've started, newest first, and a button for a new one.
/// Tapping a song carries on where you left off; ··· renames, copies or deletes it. Deleting asks
/// nothing: an Undo bar shows for a few seconds instead.
/// The same screen as SongsScreen.kt in the Compose app.
struct SongsView: View {
    @EnvironmentObject private var model: AppModel
    let onBack: () -> Void
    /// Opens the flow on the song that's now current.
    let openFlow: () -> Void

    @State private var menuFor: SavedSong?
    @State private var renaming: SavedSong?
    @State private var newName = ""

    /// How long Undo stays up after a delete.
    private let undoSeconds: UInt64 = 6

    var body: some View {
        let songs = ComposeHelp.shared.songs(library: model.library)
        ZStack(alignment: .bottom) {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    CircleButton(symbol: "chevron.left", size: 44, action: onBack)
                        .accessibilityLabel("Home")
                        .padding(.top, 14)
                    Text("Compose").font(AppFont.display).foregroundStyle(Stage.text)
                    Text("Write a song by playing it. Start with one loop, and grow it into a song when you're ready.")
                        .font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                    if songs.isEmpty {
                        emptySongs
                    } else {
                        PrimaryButton(title: "Start a new song", action: newSong)
                        SectionLabel("Your songs")
                        ForEach(songs, id: \.id) { song in
                            row(song)
                        }
                        Text("Songs save as you go. Tap a song to carry on where you left off. Tap ··· to rename, copy or delete it.")
                            .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    Spacer().frame(height: model.lastDeleted != nil ? 80 : 16)
                }
                .padding(.horizontal, 20)
            }

            if let deleted = model.lastDeleted {
                undoBar(deleted)
                    .padding(16)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    // Each delete restarts the clock; when it runs out, Undo goes for good.
                    .task(id: deleted.id) {
                        try? await Task.sleep(nanoseconds: undoSeconds * 1_000_000_000)
                        if !Task.isCancelled { model.flow.forgetDeleted() }
                    }
            }
        }
        .animation(.easeOut(duration: 0.2), value: model.lastDeleted?.id)
        .stageBackground()
        .toolbar(.hidden, for: .navigationBar)
        .sheet(item: Binding(get: { menuFor.map(Identified.init) }, set: { menuFor = $0?.song })) { item in
            menu(item.song)
                .presentationDetents([.height(340)])
                .presentationDragIndicator(.visible)
        }
        .alert("Rename", isPresented: Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })) {
            TextField("Song name", text: $newName)
            Button("Cancel", role: .cancel) { renaming = nil }
            Button("Save name") {
                if let song = renaming, !newName.trimmingCharacters(in: .whitespaces).isEmpty {
                    model.flow.renameSong(id: song.id, name: newName)
                }
                renaming = nil
            }
        }
    }

    private var emptySongs: some View {
        GlassPanel {
            VStack(alignment: .leading, spacing: 10) {
                Text("No songs yet").font(AppFont.headline).foregroundStyle(Stage.text)
                Text("Pick a feel and some chords, and you'll be playing over your own loop in about a minute. It saves as you go.")
                    .font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                    .fixedSize(horizontal: false, vertical: true)
                PrimaryButton(title: "Start a new song", action: newSong).padding(.top, 4)
            }
        }
    }

    private func row(_ song: SavedSong) -> some View {
        let name = ComposeHelp.shared.displayName(song: song)
        return HStack(spacing: 0) {
            Button { open(song) } label: {
                VStack(alignment: .leading, spacing: 4) {
                    Text(name).font(AppFont.titleMedium).foregroundStyle(Stage.text)
                    Text(ComposeHelp.shared.detail(song: song)).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                    Text(ComposeHelp.shared.status(song: song)).font(AppFont.bodySmall).foregroundStyle(Stage.link)
                }
                .padding(.vertical, 8)
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            Button { menuFor = song } label: {
                Image(systemName: "ellipsis").font(.system(size: 18, weight: .bold)).foregroundStyle(Stage.text)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("More options for \(name)")
        }
        .padding(.leading, 14)
        .padding(.trailing, 6)
        .padding(.vertical, 6)
        .background(Stage.glass, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Stage.glassBorder))
    }

    private func menu(_ song: SavedSong) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(ComposeHelp.shared.displayName(song: song)).font(AppFont.headline).foregroundStyle(Stage.text)
                .padding(.bottom, 8)
            menuItem("Open", song.state.song.isSong ? "Carry on with the song" : "Carry on from the loop") {
                menuFor = nil
                open(song)
            }
            menuItem("Rename", "Give it a name you will recognise") {
                menuFor = nil
                newName = song.name.isEmpty ? ComposeHelp.shared.displayName(song: song) : song.name
                renaming = song
            }
            menuItem("Make a copy", "Try a different idea without losing this one") {
                menuFor = nil
                // Kotlin's copySong; Objective-C keeps names starting with "copy" for itself, so it arrives as doCopySong.
                _ = model.flow.doCopySong(id: song.id)
            }
            menuItem("Delete", "You can undo for a few seconds", danger: true) {
                menuFor = nil
                model.flow.deleteSong(id: song.id)
            }
            Spacer(minLength: 0)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Stage.backdropBottom.ignoresSafeArea())
        .preferredColorScheme(.dark)
    }

    private func menuItem(_ title: String, _ detail: String, danger: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(AppFont.titleMedium).foregroundStyle(danger ? Stage.danger : Stage.text)
                Text(detail).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 10)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private func undoBar(_ song: SavedSong) -> some View {
        HStack {
            Text("Deleted \"\(ComposeHelp.shared.displayName(song: song))\"")
                .font(AppFont.bodyMedium).foregroundStyle(Stage.text)
            Spacer(minLength: 8)
            Button("Undo") { _ = model.flow.restoreDeleted() }
                .font(AppFont.label).foregroundStyle(Stage.link)
                .padding(.horizontal, 12).padding(.vertical, 10)
        }
        .padding(.leading, 16)
        .padding(.trailing, 6)
        .padding(.vertical, 6)
        .background(Stage.snackbar, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
    }

    private func newSong() {
        Haptics.pick()
        model.flow.createSong()
        openFlow()
    }

    private func open(_ song: SavedSong) {
        model.flow.openSong(id: song.id)
        openFlow()
    }
}

/// SavedSong isn't Identifiable in Swift, so the menu sheet wraps it in this.
private struct Identified: Identifiable {
    let song: SavedSong
    var id: String { song.id }
}

struct SongsView_Previews: PreviewProvider {
    static var previews: some View {
        NavigationStack { SongsView(onBack: {}, openFlow: {}) }
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
