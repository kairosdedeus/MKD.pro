import SwiftUI
import UniformTypeIdentifiers

private struct DemoTrack: Identifiable {
    let id = UUID()
    let title: String
    var selected = true
    var progress = 0
    var state = "Na fila"
}

struct ContentView: View {
    @State private var mode = 0
    @State private var videoURL = ""
    @State private var playlistURL = ""
    @State private var destination = "Music/YouMp3Tube"
    @State private var tracks: [DemoTrack] = []
    @State private var loadingPlaylist = false
    @State private var downloadingSingle = false
    @State private var downloadingPlaylist = false
    @State private var showFolderPicker = false
    @State private var folderForSingle = false
    @State private var showCompletion = false
    @State private var statusMessage = ""

    private let demoTitles = [
        "Canção de demonstração — faixa 1",
        "Canção de demonstração — faixa 2",
        "Canção de demonstração — faixa 3",
        "Canção de demonstração — faixa 4",
        "Canção de demonstração — faixa 5"
    ]

    private var selectedCount: Int { tracks.filter(\.selected).count }
    private var overallProgress: Int {
        let chosen = tracks.filter(\.selected)
        guard !chosen.isEmpty else { return 0 }
        return chosen.map(\.progress).reduce(0, +) / chosen.count
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                header
                VStack(alignment: .leading, spacing: 18) {
                    Label("Protótipo interativo", systemImage: "hand.tap")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(Color.greenAccent)
                    Text("Como deseja baixar?").font(.title2.bold())
                    Picker("Modo", selection: $mode) {
                        Text("Uma música").tag(0)
                        Text("Playlist").tag(1)
                    }
                    .pickerStyle(.segmented)
                    if mode == 0 { singleMusicForm } else { playlistForm }
                }
                .padding(20)
                .background(Color.card, in: RoundedRectangle(cornerRadius: 22))
                Text("Modo de demonstração: títulos e progresso são simulados; nenhum arquivo MP3 real é baixado.")
                    .font(.footnote).foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .center)
                    .multilineTextAlignment(.center)
                Text("YouMp3Tube iOS v1.0.1 · UX de teste")
                    .font(.caption).foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity)
            }
            .padding(.horizontal, 18)
            .padding(.top, 16)
            .padding(.bottom, 28)
        }
        .background(Color.canvas.ignoresSafeArea())
        .foregroundStyle(.white)
        .preferredColorScheme(.dark)
        .fileImporter(isPresented: $showFolderPicker, allowedContentTypes: [.folder], allowsMultipleSelection: false) { result in
            switch result {
            case .success(let urls):
                guard let url = urls.first else { return }
                destination = url.lastPathComponent
                statusMessage = "Pasta escolhida para a demonstração: \(url.lastPathComponent)"
            case .failure(let error):
                statusMessage = "Não foi possível escolher a pasta: \(error.localizedDescription)"
            }
        }
        .alert("Demonstração concluída", isPresented: $showCompletion) {
            Button("Abrir pasta", systemImage: "folder") {
                folderForSingle = mode == 0
                showFolderPicker = true
            }
            Button("OK", role: .cancel) { }
        } message: {
            Text("O fluxo de download terminou. Nenhum MP3 foi criado. Pasta selecionada: \(destination).")
        }
    }

    private var header: some View {
        HStack(spacing: 14) {
            Image(systemName: "music.note")
                .font(.system(size: 25, weight: .bold))
                .foregroundStyle(.yellow)
                .frame(width: 54, height: 54)
                .background(.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 15))
            VStack(alignment: .leading, spacing: 3) {
                Text("CONVERSOR DE ÁUDIO").font(.caption2.bold()).tracking(1.5).foregroundStyle(.yellow)
                Text("YouMp3Tube").font(.title.bold())
            }
        }
    }

    private var singleMusicForm: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("Cole o link da música").font(.headline)
            urlField("https://youtube.com/watch?v=…", text: $videoURL)
            folderPicker(title: "Pasta para salvar")
            Button {
                runSingleDemo()
            } label: {
                HStack {
                    if downloadingSingle { ProgressView().tint(.white) }
                    Text(downloadingSingle ? "Baixando… \(singleProgress)%" : "Baixar música")
                }.frame(maxWidth: .infinity)
            }
            .buttonStyle(PrimaryButtonStyle())
            .disabled(downloadingSingle || videoURL.isEmpty)
            if downloadingSingle {
                ProgressView(value: Double(singleProgress), total: 100).tint(.blueAccent)
                Text("\(singleProgress)% · \(singleProgress == 100 ? "Concluído" : "Preparando arquivo de demonstração")")
                    .font(.caption).foregroundStyle(.secondary)
            }
            if !statusMessage.isEmpty { Text(statusMessage).font(.footnote).foregroundStyle(Color.greenAccent) }
        }
    }

    @State private var singleProgress = 0

    private var playlistForm: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("Cole o link da playlist").font(.headline)
            urlField("https://youtube.com/playlist?list=…", text: $playlistURL)
            Button {
                openDemoPlaylist()
            } label: {
                HStack {
                    if loadingPlaylist { ProgressView().tint(.white) }
                    Text(loadingPlaylist ? "Abrindo músicas…" : "Abrir músicas")
                }.frame(maxWidth: .infinity)
            }
            .buttonStyle(PrimaryButtonStyle())
            .disabled(loadingPlaylist || playlistURL.isEmpty)

            if !tracks.isEmpty {
                HStack {
                    Text("\(tracks.count) músicas").font(.headline)
                    Spacer()
                    Button(selectedCount == tracks.count ? "Desmarcar todas" : "Selecionar todas") {
                        let select = selectedCount != tracks.count
                        for index in tracks.indices { tracks[index].selected = select }
                    }.font(.subheadline.weight(.semibold)).foregroundStyle(Color.blueAccent)
                }
                ForEach($tracks) { $track in
                    trackRow(track: $track)
                }
                folderPicker(title: "Pasta de destino")
                if downloadingPlaylist || overallProgress > 0 {
                    VStack(alignment: .leading, spacing: 7) {
                        HStack { Text("Progresso da playlist").font(.subheadline.weight(.semibold)); Spacer(); Text("\(overallProgress)%").monospacedDigit() }
                        ProgressView(value: Double(overallProgress), total: 100).tint(.blueAccent)
                    }
                    .padding(14)
                    .background(Color.canvas, in: RoundedRectangle(cornerRadius: 12))
                }
                Button { runPlaylistDemo() } label: {
                    Text(downloadingPlaylist ? "Baixando selecionadas…" : "Baixar selecionadas (\(selectedCount))")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(PrimaryButtonStyle())
                .disabled(downloadingPlaylist || selectedCount == 0)
            }
            if !statusMessage.isEmpty { Text(statusMessage).font(.footnote).foregroundStyle(Color.greenAccent) }
        }
    }

    private func urlField(_ placeholder: String, text: Binding<String>) -> some View {
        TextField(placeholder, text: text)
            .textInputAutocapitalization(.never)
            .autocorrectionDisabled()
            .keyboardType(.URL)
            .padding(14)
            .background(Color.canvas, in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(.white.opacity(0.12)))
    }

    private func folderPicker(title: String) -> some View {
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text(title).font(.subheadline.weight(.semibold))
                Text(destination).font(.caption).foregroundStyle(.secondary).lineLimit(1)
            }
            Spacer(minLength: 4)
            Button("Escolher", systemImage: "folder") {
                folderForSingle = mode == 0
                showFolderPicker = true
            }
            .font(.subheadline.weight(.semibold))
            .buttonStyle(.bordered)
            .tint(.white.opacity(0.8))
            .disabled(downloadingPlaylist || downloadingSingle)
        }
        .padding(13)
        .background(Color.canvas, in: RoundedRectangle(cornerRadius: 12))
    }

    private func trackRow(track: Binding<DemoTrack>) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Toggle(isOn: track.selected) {
                Text(track.wrappedValue.title).font(.subheadline.weight(.medium)).fixedSize(horizontal: false, vertical: true)
            }
            .tint(Color.blueAccent)
            .disabled(downloadingPlaylist)
            if track.wrappedValue.progress > 0 || track.wrappedValue.state != "Na fila" {
                ProgressView(value: Double(track.wrappedValue.progress), total: 100).tint(.blueAccent)
                HStack { Text(track.wrappedValue.state); Spacer(); Text("\(track.wrappedValue.progress)%").monospacedDigit() }
                    .font(.caption).foregroundStyle(.secondary)
            }
        }
        .padding(13)
        .background(Color.canvas, in: RoundedRectangle(cornerRadius: 12))
    }

    private func openDemoPlaylist() {
        loadingPlaylist = true
        statusMessage = "Buscando as músicas da playlist…"
        Task {
            try? await Task.sleep(for: .seconds(1.1))
            tracks = demoTitles.map { DemoTrack(title: $0) }
            loadingPlaylist = false
            statusMessage = "Playlist de demonstração carregada: 5 faixas."
        }
    }

    private func runSingleDemo() {
        downloadingSingle = true
        singleProgress = 0
        statusMessage = "Simulando download individual…"
        Task {
            for value in stride(from: 10, through: 100, by: 10) {
                try? await Task.sleep(for: .milliseconds(240))
                singleProgress = value
            }
            downloadingSingle = false
            statusMessage = "Demonstração finalizada. Nenhum MP3 foi salvo."
            showCompletion = true
        }
    }

    private func runPlaylistDemo() {
        let indices = tracks.indices.filter { tracks[$0].selected }
        guard !indices.isEmpty else { return }
        downloadingPlaylist = true
        statusMessage = "Simulando downloads…"
        Task {
            for index in indices {
                tracks[index].state = "Baixando"
                for value in stride(from: 0, through: 100, by: 10) {
                    try? await Task.sleep(for: .milliseconds(120))
                    tracks[index].progress = value
                }
                tracks[index].state = "Concluída (simulação)"
            }
            downloadingPlaylist = false
            statusMessage = "Fluxo concluído: \(indices.count) faixas simuladas. Nenhum MP3 foi salvo."
            showCompletion = true
        }
    }
}

private struct PrimaryButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(.white)
            .padding(.vertical, 14)
            .background(Color.blueAccent.opacity(configuration.isPressed ? 0.75 : 1), in: RoundedRectangle(cornerRadius: 12))
    }
}

private extension Color {
    static let canvas = Color(red: 0.04, green: 0.08, blue: 0.15)
    static let card = Color(red: 0.075, green: 0.11, blue: 0.18)
    static let blueAccent = Color(red: 0.31, green: 0.49, blue: 1)
    static let greenAccent = Color(red: 0.4, green: 0.9, blue: 0.65)
}
