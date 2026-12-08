import UIKit
import AVFoundation

final class KeyboardViewController: UIInputViewController {
    private let status = UILabel()
    private let myButton = UIButton(type: .system)
    private let enButton = UIButton(type: .system)
    private let nextKeyboard = UIButton(type: .system)
    private let deleteButton = UIButton(type: .system)
    private let spaceButton = UIButton(type: .system)
    private let returnButton = UIButton(type: .system)

    private var recorder: WavRecorder?
    private var busy = false
    private var activeMode: String?

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor(red: 0.07, green: 0.09, blue: 0.14, alpha: 1)

        status.text = Prefs.hasApiKey ? "VoicePak · ဖိပြော" : "Settings မှာ API key ထည့်ပါ"
        status.textColor = .white
        status.font = .systemFont(ofSize: 13, weight: .medium)
        status.textAlignment = .center
        status.numberOfLines = 2

        style(myButton, title: "မြန်မာ · ဖိပြော", color: UIColor.systemCyan)
        style(enButton, title: "EN · ဖိပြော", color: UIColor.systemTeal)
        style(nextKeyboard, title: "🌐", color: UIColor.darkGray)
        style(deleteButton, title: "⌫", color: UIColor.darkGray)
        style(spaceButton, title: "Space", color: UIColor.darkGray)
        style(returnButton, title: "⏎", color: UIColor.darkGray)

        myButton.addTarget(self, action: #selector(myDown), for: .touchDown)
        myButton.addTarget(self, action: #selector(myUp), for: [.touchUpInside, .touchUpOutside, .touchCancel])
        enButton.addTarget(self, action: #selector(enDown), for: .touchDown)
        enButton.addTarget(self, action: #selector(enUp), for: [.touchUpInside, .touchUpOutside, .touchCancel])
        nextKeyboard.addTarget(self, action: #selector(handleInputModeList(from:with:)), for: .allTouchEvents)
        deleteButton.addTarget(self, action: #selector(deleteTapped), for: .touchUpInside)
        spaceButton.addTarget(self, action: #selector(spaceTapped), for: .touchUpInside)
        returnButton.addTarget(self, action: #selector(returnTapped), for: .touchUpInside)

        let row = UIStackView(arrangedSubviews: [nextKeyboard, spaceButton, deleteButton, returnButton])
        row.axis = .horizontal
        row.spacing = 8
        row.distribution = .fillEqually

        let stack = UIStackView(arrangedSubviews: [status, myButton, enButton, row])
        stack.axis = .vertical
        stack.spacing = 10
        stack.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(stack)

        NSLayoutConstraint.activate([
            stack.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 12),
            stack.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -12),
            stack.topAnchor.constraint(equalTo: view.topAnchor, constant: 10),
            stack.bottomAnchor.constraint(equalTo: view.bottomAnchor, constant: -10),
            myButton.heightAnchor.constraint(equalToConstant: 48),
            enButton.heightAnchor.constraint(equalToConstant: 48),
            row.heightAnchor.constraint(equalToConstant: 40),
        ])
    }

    private func style(_ button: UIButton, title: String, color: UIColor) {
        button.setTitle(title, for: .normal)
        button.setTitleColor(.white, for: .normal)
        button.titleLabel?.font = .systemFont(ofSize: 15, weight: .semibold)
        button.backgroundColor = color.withAlphaComponent(0.4)
        button.layer.cornerRadius = 12
    }

    @objc private func myDown() { start(mode: "my") }
    @objc private func enDown() { start(mode: "en") }
    @objc private func myUp() { stop(mode: "my") }
    @objc private func enUp() { stop(mode: "en") }

    @objc private func deleteTapped() {
        textDocumentProxy.deleteBackward()
    }

    @objc private func spaceTapped() {
        textDocumentProxy.insertText(" ")
    }

    @objc private func returnTapped() {
        textDocumentProxy.insertText("\n")
    }

    private func start(mode: String) {
        guard !busy else { return }
        guard Prefs.hasApiKey else {
            status.text = "VoicePak app ဖွင့်ပြီး Gemini API key ထည့်ပါ"
            return
        }
        if !hasFullAccess {
            status.text = "Keyboard → Allow Full Access ဖွင့်ပါ"
            return
        }
        activeMode = mode
        status.text = "နားထောင်နေသည်…"
        do {
            let rec = WavRecorder()
            try rec.start()
            recorder = rec
        } catch {
            status.text = "Mic စမရပါ — Full Access / Mic ခွင့် စစ်ပါ"
            recorder = nil
            activeMode = nil
        }
    }

    private func stop(mode: String) {
        guard activeMode == mode, let rec = recorder else { return }
        activeMode = nil
        recorder = nil
        let wav = rec.stop()
        busy = true
        status.text = "စာထုတ်နေသည်…"
        let translate = mode == "en"
        let key = Prefs.apiKey
        let polish = Prefs.polish
        Task {
            defer { busy = false }
            do {
                let client = GeminiClient(apiKey: key, polish: polish)
                let text = try await client.transcribe(wav: wav, translateToEnglish: translate)
                await MainActor.run {
                    textDocumentProxy.insertText(text)
                    status.text = "VoicePak · ဖိပြော"
                }
            } catch {
                await MainActor.run {
                    status.text = error.localizedDescription
                }
            }
        }
    }
}
