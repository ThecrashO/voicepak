import SwiftUI
import AVFoundation

struct ContentView: View {
    @State private var apiKey = Prefs.apiKey
    @State private var polish = Prefs.polish
    @State private var saved = false
    @State private var micStatus = ""

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text("VoicePak")
                        .font(.largeTitle.bold())
                    Text("မြန်မာလို ဖိပြော → စာဝင် (EN လည်းရ)")
                        .foregroundStyle(.secondary)
                }

                Section("Gemini API key") {
                    SecureField("AIza…", text: $apiKey)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    Toggle("AI စာပြင် (quota သုံး)", isOn: $polish)
                    Button("သိမ်းမယ်") {
                        Prefs.apiKey = apiKey
                        Prefs.polish = polish
                        saved = true
                    }
                    .buttonStyle(.borderedProminent)
                    if saved {
                        Text("သိမ်းပြီးပါပြီ")
                            .foregroundStyle(.green)
                    }
                }

                Section("Mic") {
                    Button("Mic ခွင့်တောင်းမယ်") {
                        AVAudioSession.sharedInstance().requestRecordPermission { ok in
                            DispatchQueue.main.async {
                                micStatus = ok ? "Mic ခွင့်ပြုပြီး" : "Mic ငြင်းထားသည်"
                            }
                        }
                    }
                    if !micStatus.isEmpty {
                        Text(micStatus)
                    }
                }

                Section("Keyboard ဖွင့်နည်း") {
                    Text("1. Settings → General → Keyboard → Keyboards")
                    Text("2. Add New Keyboard… → VoicePak")
                    Text("3. VoicePak → Allow Full Access = ON")
                    Text("4. မည်သည့် app မဆို စာရိုက်ကွက် နှိပ် → 🌐 နဲ့ VoicePak ရွေး")
                    Text("5. မြန်မာ / EN ခလုတ် ဖိထားပြီး ပြော")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }

                Section("သိထားရန်") {
                    Text("iPhone custom keyboard မှာ Full Access မဖွင့်ရင် mic / network မရပါ။ Play Store / App Store sideload လို APK မဟုတ် — TestFlight သို့မဟုတ် Xcode install လိုပါတယ်။")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("VoicePak")
            .onAppear {
                apiKey = Prefs.apiKey
                polish = Prefs.polish
            }
        }
    }
}

#Preview {
    ContentView()
}
