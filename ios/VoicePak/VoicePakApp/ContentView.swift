import SwiftUI

struct ContentView: View {
    @AppStorage("gemini_api_key", store: UserDefaults(suiteName: "group.com.thecrasho.voicepak"))
    private var apiKey = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("VoicePak") {
                    SecureField("Gemini API key", text: $apiKey)
                    Text("Settings → General → Keyboard → Keyboards → Add New Keyboard → VoicePak")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    Text("Allow Full Access so the keyboard can use the microphone and network.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("VoicePak")
        }
    }
}
