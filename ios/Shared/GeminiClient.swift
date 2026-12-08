import Foundation

/// Gemini transcription matching Android / desktop VoicePak.
struct GeminiClient {
    let apiKey: String
    var polish: Bool = false

    private let api = "https://generativelanguage.googleapis.com"
    private let modelTranscribe = "gemini-3.5-transcribe"
    private let modelFallback = "gemini-3.8-flash"
    private let modelText = "gemini-3.8-flash"

    private let transcribePrompt =
        "Transcribe this audio. The speaker mainly speaks Burmese (Myanmar), " +
        "possibly mixed with some English words. Write Burmese in standard " +
        "Myanmar Unicode script (not Zawgyi) and keep English words in English. " +
        "Remove filler sounds (e.g. အာ, အင်း, um) and false starts. Add natural " +
        "punctuation using ၊ and ။ for Burmese. Output ONLY the transcribed " +
        "text, with no explanations, quotes, or translations. If there is no " +
        "speech, output nothing."

    private let polishPrompt =
        "You proofread voice-dictation transcripts. They are usually Burmese (Myanmar Unicode) with some " +
        "English words. Change a word only when it is certainly a speech-recognition mistake. " +
        "When unsure, keep the original. Output only the proofread text."

    private let translatePrompt =
        "Translate this voice-dictation transcript (usually Burmese) into natural clear English. " +
        "Fix obvious recognition errors from context. Output only the English text."

    func transcribe(wav: Data, translateToEnglish: Bool) async throws -> String {
        guard !apiKey.isEmpty else { throw ClientError.missingKey }
        guard wav.count >= 1000 else { throw ClientError.noSpeech }

        var text: String
        do {
            text = try await transcribeInteractions(wav: wav)
        } catch {
            text = try await transcribeGenerate(wav: wav)
        }
        text = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { throw ClientError.noSpeech }

        if translateToEnglish {
            text = try await rewrite(text, translate: true)
        } else if polish {
            text = try await rewrite(text, translate: false)
        }
        return text.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private func transcribeInteractions(wav: Data) async throws -> String {
        let body: [String: Any] = [
            "model": modelTranscribe,
            "input": [[
                "type": "audio",
                "data": wav.base64EncodedString(),
                "mime_type": "audio/wav",
            ]],
            "generation_config": [
                "transcription_config": [
                    "mode": "smart",
                    "language_codes": ["my-MM", "en-US"],
                ],
            ],
        ]
        let data = try await postJSON("\(api)/v1beta/interactions", body: body)
        if let output = data["output_text"] as? String, !output.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            return output
        }
        var texts: [String] = []
        for key in ["steps", "outputs"] {
            guard let arr = data[key] as? [[String: Any]] else { continue }
            for step in arr {
                let content = (step["content"] as? [[String: Any]]) ?? [step]
                for c in content where (c["type"] as? String) == "text" {
                    if let t = c["text"] as? String { texts.append(t) }
                }
            }
        }
        return texts.joined()
    }

    private func transcribeGenerate(wav: Data) async throws -> String {
        let body: [String: Any] = [
            "contents": [[
                "parts": [
                    ["text": transcribePrompt],
                    ["inline_data": [
                        "mime_type": "audio/wav",
                        "data": wav.base64EncodedString(),
                    ]],
                ],
            ]],
            "generationConfig": ["temperature": 0],
        ]
        let data = try await postJSON("\(api)/v1beta/models/\(modelFallback):generateContent", body: body)
        return extractText(data)
    }

    private func rewrite(_ text: String, translate: Bool) async throws -> String {
        let system = translate ? translatePrompt : polishPrompt
        let body: [String: Any] = [
            "systemInstruction": ["parts": [["text": system]]],
            "contents": [[
                "parts": [["text": "<transcript>\n\(text)\n</transcript>"]],
            ]],
            "generationConfig": ["temperature": 0],
        ]
        let data = try await postJSON("\(api)/v1beta/models/\(modelText):generateContent", body: body)
        let out = extractText(data)
        return out.isEmpty ? text : out
    }

    private func extractText(_ data: [String: Any]) -> String {
        guard let candidates = data["candidates"] as? [[String: Any]],
              let first = candidates.first,
              let content = first["content"] as? [String: Any],
              let parts = content["parts"] as? [[String: Any]] else { return "" }
        var out = ""
        for p in parts {
            if (p["thought"] as? Bool) == true { continue }
            if let t = p["text"] as? String { out += t }
        }
        return out.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private func postJSON(_ urlString: String, body: [String: Any]) async throws -> [String: Any] {
        guard let url = URL(string: urlString) else { throw ClientError.badURL }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.timeoutInterval = 60
        req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
        req.setValue(apiKey, forHTTPHeaderField: "x-goog-api-key")
        req.httpBody = try JSONSerialization.data(withJSONObject: body)

        let (data, response) = try await URLSession.shared.data(for: req)
        let code = (response as? HTTPURLResponse)?.statusCode ?? 0
        let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] ?? [:]
        guard (200...299).contains(code) else {
            let snippet = String(data: data, encoding: .utf8)?.prefix(280) ?? ""
            throw ClientError.api("Gemini API error \(code): \(snippet)")
        }
        return json
    }

    enum ClientError: LocalizedError {
        case missingKey
        case noSpeech
        case badURL
        case api(String)

        var errorDescription: String? {
            switch self {
            case .missingKey: return "Settings မှာ API key ထည့်ပါ"
            case .noSpeech: return "စကားမကြားရပါ — ပြန်စမ်းပါ"
            case .badURL: return "API URL အမှား"
            case .api(let s): return s
            }
        }
    }
}
