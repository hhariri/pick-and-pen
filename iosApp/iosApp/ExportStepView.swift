import SwiftUI
import UIKit
import PickAndPenCore

/// Step 6: save the song as a MIDI file and take it into GarageBand.
/// The file is built by the shared Kotlin code (MidiWriter). Handing it over is iOS's job:
/// the share sheet, where you can Save to Files, AirDrop it to your Mac, or open it in GarageBand.
struct ExportStepView: View {
    @EnvironmentObject private var model: AppModel
    @State private var sharing: SharedFile?
    @State private var result: String?

    var body: some View {
        let song = model.song
        if let key = song.key {
            VStack(alignment: .leading, spacing: 14) {
                GlassPanel {
                    SectionLabel("Your song").padding(.bottom, 8)
                    Text("\(key.name) · \(song.tempo) BPM").font(AppFont.title).foregroundStyle(Stage.text)
                    Text(summary(song)).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                }

                GlassPanel {
                    SectionLabel("What's in the file").padding(.bottom, 8)
                    fileRow("Guitar", "Your chords, played with your rhythm")
                    fileRow("Bass", "The root of each chord on beats 1 and 3")
                    fileRow("Markers", "Your tempo and where each section starts")
                }

                PrimaryButton(title: "Share MIDI file") { share(song) }
                if let result {
                    Text(result).font(AppFont.bodyMedium).foregroundStyle(Stage.text)
                }

                GlassPanel {
                    SectionLabel("Finish it in GarageBand").padding(.bottom, 10)
                    let steps = [
                        "Tap Share MIDI file. AirDrop it to your Mac, or Save to Files and pick it up from iCloud Drive.",
                        "Open GarageBand, start an empty project, and drag the file in.",
                        "If GarageBand asks about tempo, say yes. If not, set it to \(song.tempo) BPM at the top of the window.",
                        "GarageBand doesn't read the key from the file. Set it to \(key.name) at the top of the window too.",
                        "You'll get a guitar track and a bass track. Pick any sound you like for them from the Library.",
                        "Add a Drummer track, then record your own part over the top.",
                    ]
                    ForEach(Array(steps.enumerated()), id: \.offset) { i, text in
                        NumberedLine(number: i + 1, text: text)
                    }
                }
            }
            .sheet(item: $sharing) { file in
                ShareSheet(url: file.url) { completed, error in
                    if let error {
                        result = "Couldn't share it: \(error.localizedDescription)"
                    } else if completed {
                        result = "Shared \(file.url.lastPathComponent)"
                    }
                }
                .presentationDetents([.medium, .large])
                .ignoresSafeArea()
            }
        }
    }

    private func summary(_ song: SongDraft) -> String {
        let sections = song.layout.map { $0.type.label }.joined(separator: " · ")
        let bars = Music.shared.totalBars(song: song)
        let length = Music.shared.lengthText(song: song)
        return "\(sections)\n\(bars) bars, about \(length)\nRhythm: \(Music.shared.rhythm(song: song).name)"
    }

    private func fileRow(_ title: String, _ detail: String) -> some View {
        HStack(alignment: .firstTextBaseline) {
            Text(title).font(AppFont.titleMedium).foregroundStyle(Stage.text).frame(width: 90, alignment: .leading)
            Text(detail).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(.vertical, 4)
    }

    /// Writes the file to the app's temporary folder, then opens the share sheet on it.
    private func share(_ song: SongDraft) {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent(Music.shared.midiFileName(song: song))
        do {
            try Music.shared.midiFile(song: song).write(to: url)
            result = nil
            sharing = SharedFile(url: url)
        } catch {
            result = "Couldn't write the file: \(error.localizedDescription)"
        }
    }
}

/// A file waiting to be shared. `Identifiable` so SwiftUI can show a sheet for it.
private struct SharedFile: Identifiable {
    let url: URL
    var id: URL { url }
}

/// iOS's share sheet (UIActivityViewController), wrapped so SwiftUI can show it.
/// SwiftUI's own ShareLink can't tell us whether you finished sharing, and we want to say so.
private struct ShareSheet: UIViewControllerRepresentable {
    let url: URL
    let onDone: (Bool, Error?) -> Void

    func makeUIViewController(context: Context) -> UIActivityViewController {
        let sheet = UIActivityViewController(activityItems: [url], applicationActivities: nil)
        sheet.completionWithItemsHandler = { _, completed, _, error in onDone(completed, error) }
        return sheet
    }

    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}

struct ExportStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { ExportStepView().padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
