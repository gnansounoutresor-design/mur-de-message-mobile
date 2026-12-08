import SwiftUI
import SwiftData
import PhotosUI
import UserNotifications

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
        .task { await NotificationManager.shared.requestPermission() }
        .onChange(of: selectedPhoto) { _, item in
            Task { photoData = try? await item?.loadTransferable(type: Data.self) }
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
