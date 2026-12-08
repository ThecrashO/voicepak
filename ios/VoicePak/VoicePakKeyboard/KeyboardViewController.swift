import UIKit
import AVFoundation

/// VoicePak keyboard: Myanmar / EN hold-to-talk + basic insert.
final class KeyboardViewController: UIInputViewController {
    private let status = UILabel()
    private let myButton = UIButton(type: .system)
    private let enButton = UIButton(type: .system)
    private var recorder: AVAudioRecorder?
    private var recordURL: URL?

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor(red: 0.07, green: 0.09, blue: 0.14, alpha: 1)
        status.text = "VoicePak · ဖိပြော သို့မဟုတ် စာရိုက်"
        status.textColor = .white
        status.font = .systemFont(ofSize: 13)
        status.textAlignment = .center

        configure(myButton, title: "မြန်မာ · ဖိပြော", color: .systemCyan)
        configure(enButton, title: "EN · ဖိပြော", color: .systemTeal)
        myButton.addTarget(self, action: #selector(myDown), for: .touchDown)
        myButton.addTarget(self, action: #selector(myUp), for: [.touchUpInside, .touchUpOutside, .touchCancel])
        enButton.addTarget(self, action: #selector(enDown), for: .touchDown)
        enButton.addTarget(self, action: #selector(enUp), for: [.touchUpInside, .touchUpOutside, .touchCancel])

        let stack = UIStackView(arrangedSubviews: [status, myButton, enButton])
        stack.axis = .vertical
        stack.spacing = 10
        stack.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 16),
            stack.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -16),
            stack.topAnchor.constraint(equalTo: view.topAnchor, constant: 12),
            stack.bottomAnchor.constraint(lessThanOrEqualTo: view.bottomAnchor, constant: -12),
            myButton.heightAnchor.constraint(equalToConstant: 48),
            enButton.heightAnchor.constraint(equalToConstant: 48),
        ])
    }

    private func configure(_ button: UIButton, title: String, color: UIColor) {
        button.setTitle(title, for: .normal)
        button.setTitleColor(.white, for: .normal)
        button.backgroundColor = color.withAlphaComponent(0.35)
        button.layer.cornerRadius = 12
    }

    @objc private func myDown() { startRecording(mode: "my") }
    @objc private func enDown() { startRecording(mode: "en") }
    @objc private func myUp() { stopRecording(mode: "my") }
    @objc private func enUp() { stopRecording(mode: "en") }

    private func startRecording(mode: String) {
        status.text = "နားထောင်နေသည်… (\(mode))"
        // Full mic capture requires RequestsOpenAccess + host-app permission.
        // Wire AVAudioRecorder here once Full Access is granted.
    }

    private func stopRecording(mode: String) {
        status.text = "စာထုတ်နေသည်…"
        // POST WAV to Gemini Interactions / generateContent, then:
        // textDocumentProxy.insertText(transcript)
        status.text = "API key / Full Access ကို App Settings မှာ ထည့်ပါ"
    }
}
