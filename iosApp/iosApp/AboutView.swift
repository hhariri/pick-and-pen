import SwiftUI
import PickAndPenCore

/// About, matching AboutScreen.kt in the Compose app: what the app is, where the source lives, and
/// the credits and licences. Opened from Settings.
struct AboutView: View {
    @State private var showLicences = false
    private let about = About.shared

    var body: some View {
        Form {
            SwiftUI.Section {
                VStack(alignment: .leading, spacing: 6) {
                    Text(about.TITLE).font(AppFont.title)
                    Text("Version \(about.VERSION) · \(about.BY)").font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                    Text(about.BLURB).font(AppFont.bodyMedium).padding(.top, 4)
                }
                .padding(.vertical, 4)
                .listRowBackground(Stage.glass)
            }
            SwiftUI.Section {
                Link(about.SOURCE_LINK, destination: URL(string: about.SOURCE_URL)!)
                    .listRowBackground(Stage.glass)
            } header: {
                Text(about.SOURCE_TITLE)
            } footer: {
                Text(about.SOURCE_TEXT)
            }
            SwiftUI.Section {
                ForEach(about.credits, id: \.name) { credit in
                    VStack(alignment: .leading, spacing: 3) {
                        Text(credit.name).font(AppFont.titleMedium)
                        Text(credit.detail).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                        Link(credit.licence, destination: URL(string: credit.url)!).font(AppFont.bodyMedium)
                    }
                    .padding(.vertical, 2)
                    .listRowBackground(Stage.glass)
                }
                Link("midi-js-soundfonts", destination: URL(string: about.SOUNDS_URL)!)
                    .listRowBackground(Stage.glass)
            } header: {
                Text(about.CREDITS_TITLE)
            } footer: {
                Text(about.SAMPLES_NOTE)
            }
            SwiftUI.Section {
                Button(showLicences ? about.HIDE_LICENCES : about.SHOW_LICENCES) { showLicences.toggle() }
                    .listRowBackground(Stage.glass)
                if showLicences {
                    licence(about.APACHE_TITLE, about.APACHE)
                    licence(about.OFL_TITLE, about.OFL)
                }
            } header: {
                Text(about.LICENCES_TITLE)
            }
        }
        .scrollContentBackground(.hidden)
        .stageBackground()
        .navigationTitle("About")
    }

    private func licence(_ title: String, _ text: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title).font(AppFont.titleMedium)
            Text(text).font(.system(size: 11, design: .monospaced)).foregroundStyle(Stage.subtleText)
        }
        .listRowBackground(Stage.glass)
    }
}
