import SwiftUI
import SwiftData
import PhotosUI
import UserNotifications
import Combine
import UIKit

@Model
final class MobileMessage {
    var id: UUID
    var nickname: String
    var body: String
    var photoData: Data?
    var createdAt: Date
    var reactionsJSON: String

    init(nickname: String, body: String, photoData: Data? = nil) {
        self.id = UUID()
        self.nickname = nickname
        self.body = body
        self.photoData = photoData
        self.createdAt = Date()
        self.reactionsJSON = "{}"
    }

    var reactions: [String: Int] {
        guard let data = reactionsJSON.data(using: .utf8),
              let object = try? JSONSerialization.jsonObject(with: data),
              let value = object as? [String: Int] else { return [:] }
        return value
    }
}

struct SeasonTheme {
    let key: String
    let title: String
    let decorations: String
    let background: Color
    let surface: Color
    let accent: Color
    let text: Color

    static func from(key: String) -> SeasonTheme {
        switch key {
        case "noel": return SeasonTheme(key: key, title: "Noël enchanté", decorations: "🎄  ✨  🎅  ❄️", background: Color(hex: "0B3D2E"), surface: Color(hex: "135C43"), accent: Color(hex: "E7B84B"), text: Color(hex: "FFF8E7"))
        case "paques": return SeasonTheme(key: key, title: "Pâques fleuries", decorations: "🐣  🌷  🐰  🌼", background: Color(hex: "FFF4D6"), surface: .white, accent: Color(hex: "D27A55"), text: Color(hex: "3C2C24"))
        case "rose": return SeasonTheme(key: key, title: "Octobre rose", decorations: "🎀  🌸  💗  ✨", background: Color(hex: "FFF0F6"), surface: .white, accent: Color(hex: "D84C88"), text: Color(hex: "51263C"))
        case "bleu": return SeasonTheme(key: key, title: "Novembre bleu", decorations: "💙  🌌  🔷  ✨", background: Color(hex: "EAF4FF"), surface: .white, accent: Color(hex: "246BCE"), text: Color(hex: "162A47"))
        case "ete": return SeasonTheme(key: key, title: "Été solaire", decorations: "☀️  🌴  🌊  🍉", background: Color(hex: "FFF4C7"), surface: .white, accent: Color(hex: "E27634"), text: Color(hex: "44321A"))
        case "printemps": return SeasonTheme(key: key, title: "Printemps", decorations: "🌱  🌸  🦋  🌼", background: Color(hex: "EAF8ED"), surface: .white, accent: Color(hex: "4B9B66"), text: Color(hex: "233B2B"))
        case "automne": return SeasonTheme(key: key, title: "Automne chaleureux", decorations: "🍂  🍁  ☕  🧡", background: Color(hex: "FFF0DE"), surface: .white, accent: Color(hex: "C76232"), text: Color(hex: "4A291D"))
        default: return SeasonTheme(key: "classique", title: "Mur lumineux", decorations: "💬  ✨  🤍", background: Color(hex: "F4F1ED"), surface: .white, accent: Color(hex: "725B45"), text: Color(hex: "2C2824"))
        }
    }

    static func automatic() -> SeasonTheme {
        let month = Calendar.current.component(.month, from: Date())
        switch month {
        case 12: return from(key: "noel")
        case 10, 11: return from(key: month == 10 ? "rose" : "bleu")
        case 6...8: return from(key: "ete")
        case 3...5: return from(key: "printemps")
        default: return from(key: "automne")
        }
    }
}

struct ContentView: View {
    @Environment(\.modelContext) private var modelContext
    @Query private var storedMessages: [MobileMessage]
    @AppStorage("mur_theme") private var themeKey = "auto"
    @State private var draft = ""
    @State private var selectedPhoto: PhotosPickerItem?
    @State private var photoData: Data?
    @State private var showWallLibrary = false
    @StateObject private var screenPrivacy = ScreenPrivacyMonitor()

    private var theme: SeasonTheme { themeKey == "auto" ? .automatic() : .from(key: themeKey) }
    private var messages: [MobileMessage] {
        storedMessages.sorted { reactionTotal($0) != reactionTotal($1) ? reactionTotal($0) > reactionTotal($1) : $0.createdAt > $1.createdAt }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Text(theme.decorations).font(.system(size: 25))
                    HStack(alignment: .center) {
                        Text("Mur de Messages").font(.system(size: 31, weight: .bold, design: .rounded)).foregroundStyle(theme.text)
                        Spacer()
                        Button("Mes murs") { showWallLibrary = true }
                            .buttonStyle(PillButtonStyle(background: theme.surface, foreground: theme.accent))
                        Button("Thème") { cycleTheme() }
                            .buttonStyle(PillButtonStyle(background: theme.accent, foreground: theme.text))
                    }
                    Text("\(theme.title)  •  une identité différente à chaque message")
                        .font(.subheadline).foregroundStyle(theme.text.opacity(0.68))

                    composer

                    Text("Les messages les plus appréciés apparaissent en premier")
                        .font(.caption).foregroundStyle(theme.text.opacity(0.68))
                    if messages.isEmpty {
                        Text("Le mur est prêt. Sois la première personne à laisser un message ✨")
                            .frame(maxWidth: .infinity).padding(26)
                            .background(theme.surface, in: RoundedRectangle(cornerRadius: 22))
                            .foregroundStyle(theme.text)
                    } else {
                        ForEach(messages) { message in
                            MessageCard(message: message, theme: theme) { emoji in react(to: message, with: emoji) }
                        }
                    }
                }
                .padding(.horizontal, 18)
                .padding(.top, 20)
                .padding(.bottom, 32)
            }
            .background(theme.background.ignoresSafeArea())
            .toolbarBackground(theme.background, for: .navigationBar)
            .toolbarColorScheme(theme.key == "noel" ? .dark : .light, for: .navigationBar)
        }
        .tint(theme.accent)
        .privacySensitive()
        .overlay {
            if screenPrivacy.isCaptured {
                ZStack {
                    Color.black.ignoresSafeArea()
                    Text("Contenu masqué pendant l’enregistrement d’écran")
                        .font(.headline).foregroundStyle(.white).multilineTextAlignment(.center).padding(28)
                }
            }
        }
        .task { await NotificationManager.shared.requestPermission() }
        .onChange(of: selectedPhoto) { _, item in
            Task {
                guard let raw = try? await item?.loadTransferable(type: Data.self) else { photoData = nil; return }
                photoData = Self.anonymizedJPEG(raw)
            }
        }
        .sheet(isPresented: $showWallLibrary) { WallLibraryView(theme: theme) }
        .onOpenURL { url in
            guard let wallURL = incomingWallURL(url) else { return }
            SavedWallStore.save(url: wallURL, title: wallTitle(for: wallURL))
            showWallLibrary = true
        }
    }

    private var composer: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Écrire anonymement").font(.headline).foregroundStyle(theme.text)
            TextEditor(text: $draft)
                .frame(minHeight: 92)
                .padding(8)
                .scrollContentBackground(.hidden)
                .background(theme.background.opacity(0.75), in: RoundedRectangle(cornerRadius: 14))
                .foregroundStyle(theme.text)
            if let photoData, let image = UIImage(data: photoData) {
                Image(uiImage: image).resizable().scaledToFill().frame(maxHeight: 160).clipShape(RoundedRectangle(cornerRadius: 16))
            }
            HStack(spacing: 10) {
                PhotosPicker(selection: $selectedPhoto, matching: .images) {
                    Label("Photo", systemImage: "photo")
                }
                .buttonStyle(PillButtonStyle(background: theme.background, foreground: theme.accent))
                Button("Publier") { publish() }
                    .buttonStyle(PillButtonStyle(background: theme.accent, foreground: theme.text))
            }
        }
        .padding(16)
        .background(theme.surface, in: RoundedRectangle(cornerRadius: 22))
    }

    private func publish() {
        let text = draft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty || photoData != nil else { return }
        let message = MobileMessage(nickname: randomNickname(), body: text, photoData: photoData)
        modelContext.insert(message)
        try? modelContext.save()
        draft = ""
        photoData = nil
        selectedPhoto = nil
        NotificationManager.shared.notifyPublished()
    }

    private static func anonymizedJPEG(_ data: Data) -> Data? {
        guard let source = UIImage(data: data), source.size.width > 0, source.size.height > 0 else { return nil }
        let maxSide: CGFloat = 1600
        let scale = min(1, maxSide / max(source.size.width, source.size.height))
        let size = CGSize(width: max(1, source.size.width * scale), height: max(1, source.size.height * scale))
        let renderer = UIGraphicsImageRenderer(size: size)
        let normalized = renderer.image { _ in source.draw(in: CGRect(origin: .zero, size: size)) }
        // Re-rendering into a new bitmap and exporting JPEG omits the original EXIF/GPS metadata.
        return normalized.jpegData(compressionQuality: 0.82)
    }

    private func react(to message: MobileMessage, with emoji: String) {
        var values = message.reactions
        values[emoji, default: 0] += 1
        if let data = try? JSONSerialization.data(withJSONObject: values), let json = String(data: data, encoding: .utf8) { message.reactionsJSON = json }
        try? modelContext.save()
    }

    private func reactionTotal(_ message: MobileMessage) -> Int { message.reactions.values.reduce(0, +) }

    private func cycleTheme() {
        let keys = ["auto", "classique", "noel", "paques", "rose", "bleu", "ete", "printemps", "automne"]
        themeKey = keys[(keys.firstIndex(of: themeKey).map { ($0 + 1) % keys.count }) ?? 0]
    }
}

@MainActor
final class ScreenPrivacyMonitor: ObservableObject {
    @Published var isCaptured = UIScreen.screens.contains(where: \.isCaptured)
    private var timer: AnyCancellable?

    init() {
        timer = Timer.publish(every: 0.5, on: .main, in: .common).autoconnect().sink { [weak self] _ in
            self?.isCaptured = UIScreen.screens.contains(where: \.isCaptured)
        }
    }
}

struct SavedWall: Codable, Identifiable, Equatable {
    let id: String
    let url: String
    let title: String
    let addedAt: Date
}

enum SavedWallStore {
    static let key = "mur_saved_walls"

    static func list(from raw: String) -> [SavedWall] {
        guard let data = raw.data(using: .utf8), let value = try? JSONDecoder().decode([SavedWall].self, from: data) else { return [] }
        return value
    }

    static func encode(_ walls: [SavedWall]) -> String {
        guard let data = try? JSONEncoder().encode(walls), let value = String(data: data, encoding: .utf8) else { return "[]" }
        return value
    }

    static func save(url: String, title: String) {
        var walls = list(from: UserDefaults.standard.string(forKey: key) ?? "[]")
        walls.removeAll { $0.url == url }
        walls.insert(SavedWall(id: url, url: url, title: title.isEmpty ? "Mur invité" : title, addedAt: Date()), at: 0)
        UserDefaults.standard.set(encode(walls), forKey: key)
    }

    static func remove(url: String) {
        var walls = list(from: UserDefaults.standard.string(forKey: key) ?? "[]")
        walls.removeAll { $0.url == url }
        UserDefaults.standard.set(encode(walls), forKey: key)
    }
}

struct WallLibraryView: View {
    let theme: SeasonTheme
    @AppStorage(SavedWallStore.key) private var rawWalls = "[]"
    @State private var link = ""
    @Environment(\.dismiss) private var dismiss

    private var walls: [SavedWall] { SavedWallStore.list(from: rawWalls) }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    Text("Enregistre le lien reçu par invitation. Il restera disponible ici après fermeture de l’application.")
                        .font(.subheadline).foregroundStyle(theme.text.opacity(0.72))
                    HStack {
                        TextField("Lien du mur invité", text: $link).textInputAutocapitalization(.never).autocorrectionDisabled()
                        Button("Ajouter") { add() }.buttonStyle(PillButtonStyle(background: theme.accent, foreground: theme.text))
                    }
                }
                if walls.isEmpty {
                    Text("Aucun mur enregistré pour le moment.").foregroundStyle(theme.text.opacity(0.72))
                } else {
                    Section("Mes invitations") {
                        ForEach(walls) { wall in
                            VStack(alignment: .leading, spacing: 7) {
                                Text(wall.title).font(.headline).foregroundStyle(theme.text)
                                Text(wall.url).font(.caption).foregroundStyle(theme.text.opacity(0.6)).lineLimit(1)
                                HStack {
                                    Link("Ouvrir le mur", destination: URL(string: wall.url)!)
                                    Spacer()
                                    Button("Retirer") { SavedWallStore.remove(url: wall.url); rawWalls = UserDefaults.standard.string(forKey: SavedWallStore.key) ?? "[]" }
                                        .font(.caption).foregroundStyle(.red)
                                }
                            }.padding(.vertical, 5)
                        }
                    }
                }
            }
            .scrollContentBackground(.hidden)
            .background(theme.background)
            .navigationTitle("Mes murs invités")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Fermer") { dismiss() } } }
        }
        .tint(theme.accent)
    }

    private func add() {
        let trimmed = link.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let url = URL(string: trimmed), ["https", "http"].contains(url.scheme?.lowercased()), url.host != nil else { return }
        SavedWallStore.save(url: trimmed, title: wallTitle(for: trimmed))
        rawWalls = UserDefaults.standard.string(forKey: SavedWallStore.key) ?? "[]"
        link = ""
    }
}

private func incomingWallURL(_ url: URL) -> String? {
    if url.scheme?.lowercased() == "murmessages" { return URLComponents(url: url, resolvingAgainstBaseURL: false)?.queryItems?.first(where: { $0.name == "url" })?.value }
    if url.scheme?.lowercased() == "https" || url.scheme?.lowercased() == "http" { return url.absoluteString }
    return nil
}

private func wallTitle(for url: String) -> String {
    let path = URL(string: url)?.path.split(separator: "/").last.map(String.init) ?? ""
    return path.isEmpty ? "Mur invité" : path.replacingOccurrences(of: "-", with: " ")
}

struct MessageCard: View {
    let message: MobileMessage
    let theme: SeasonTheme
    let onReact: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 11) {
            HStack {
                Text(message.nickname).font(.subheadline.weight(.bold)).foregroundStyle(theme.accent)
                Spacer()
                Text(message.createdAt, style: .relative).font(.caption).foregroundStyle(theme.text.opacity(0.6))
            }
            if !message.body.isEmpty { Text(message.body).font(.body).foregroundStyle(theme.text).fixedSize(horizontal: false, vertical: true) }
            if let data = message.photoData, let image = UIImage(data: data) { Image(uiImage: image).resizable().scaledToFill().frame(maxHeight: 280).clipShape(RoundedRectangle(cornerRadius: 16)) }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 7) {
                    ForEach(message.reactions.keys.sorted(), id: \.self) { emoji in
                        Button("\(emoji) \(message.reactions[emoji] ?? 0)") { onReact(emoji) }
                            .buttonStyle(PillButtonStyle(background: theme.background, foreground: theme.text))
                    }
                    Menu {
                        ForEach(["👍", "❤️", "😂", "😮", "😢", "🎉", "🔥", "👏"], id: \.self) { emoji in
                            Button(emoji) { onReact(emoji) }
                        }
                    } label: {
                        Image(systemName: "plus").frame(width: 42, height: 34)
                    }
                    .buttonStyle(PillButtonStyle(background: theme.accent, foreground: theme.text))
                }
            }
        }
        .padding(16)
        .background(theme.surface, in: RoundedRectangle(cornerRadius: 22))
    }
}

struct PillButtonStyle: ButtonStyle {
    let background: Color
    let foreground: Color
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.subheadline.weight(.semibold)).foregroundStyle(foreground).padding(.horizontal, 12).frame(minHeight: 38)
            .background(background.opacity(configuration.isPressed ? 0.72 : 1), in: Capsule())
    }
}

final class NotificationManager {
    static let shared = NotificationManager()
    private init() {}

    func requestPermission() async {
        _ = try? await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge])
    }

    func notifyPublished() {
        let content = UNMutableNotificationContent()
        content.title = "Message publié"
        content.body = "Ton message est maintenant sur le mur."
        content.sound = .default
        let request = UNNotificationRequest(identifier: UUID().uuidString, content: content, trigger: UNTimeIntervalNotificationTrigger(timeInterval: 1, repeats: false))
        UNUserNotificationCenter.current().add(request)
    }
}

private func randomNickname() -> String {
    let adjectives = ["Soleil", "Étoile", "Nuage", "Brise", "Lumière", "Cocon", "Élan", "Aube", "Rêve", "Sourire"]
    let moods = ["curieux", "serein", "rêveur", "joyeux", "discret", "créatif", "libre", "zen"]
    return "\(adjectives.randomElement()!) \(moods.randomElement()!) #\(Int.random(in: 100...999))"
}

private extension Color {
    init(hex: String) {
        let value = UInt64(hex, radix: 16) ?? 0
        self.init(.sRGB, red: Double((value >> 16) & 0xff) / 255, green: Double((value >> 8) & 0xff) / 255, blue: Double(value & 0xff) / 255, opacity: 1)
    }
}
