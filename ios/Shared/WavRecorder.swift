import AVFoundation
import Foundation

/// 16 kHz mono PCM → WAV bytes (Android / desktop VoicePak parity).
final class WavRecorder {
    private let engine = AVAudioEngine()
    private var buffers: [Data] = []
    private let queue = DispatchQueue(label: "voicepak.wavrecorder")
    private(set) var isRecording = false

    func start() throws {
        queue.sync {
            buffers.removeAll(keepingCapacity: true)
        }
        let session = AVAudioSession.sharedInstance()
        try session.setCategory(.playAndRecord, mode: .measurement, options: [.duckOthers, .allowBluetooth])
        try session.setActive(true, options: .notifyOthersOnDeactivation)

        let input = engine.inputNode
        let inputFormat = input.outputFormat(forBus: 0)
        guard let target = AVAudioFormat(commonFormat: .pcmFormatInt16, sampleRate: 16_000, channels: 1, interleaved: true) else {
            throw RecorderError.badFormat
        }
        guard let converter = AVAudioConverter(from: inputFormat, to: target) else {
            throw RecorderError.badFormat
        }

        input.removeTap(onBus: 0)
        input.installTap(onBus: 0, bufferSize: 2048, format: inputFormat) { [weak self] buffer, _ in
            guard let self else { return }
            let ratio = target.sampleRate / inputFormat.sampleRate
            let outCapacity = AVAudioFrameCount(Double(buffer.frameLength) * ratio) + 32
            guard let out = AVAudioPCMBuffer(pcmFormat: target, frameCapacity: outCapacity) else { return }
            var error: NSError?
            let inputBlock: AVAudioConverterInputBlock = { _, outStatus in
                outStatus.pointee = .haveData
                return buffer
            }
            converter.convert(to: out, error: &error, withInputFrom: inputBlock)
            if error == nil, let channel = out.int16ChannelData?[0] {
                let byteCount = Int(out.frameLength) * MemoryLayout<Int16>.size
                let data = Data(bytes: channel, count: byteCount)
                self.queue.sync { self.buffers.append(data) }
            }
        }

        engine.prepare()
        try engine.start()
        isRecording = true
    }

    func stop() -> Data {
        isRecording = false
        engine.inputNode.removeTap(onBus: 0)
        engine.stop()
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)

        let pcm = queue.sync { buffers.reduce(into: Data()) { $0.append($1) } }
        buffers.removeAll()
        return Self.wav(fromPCM16Mono: pcm, sampleRate: 16_000)
    }

    private static func wav(fromPCM16Mono pcm: Data, sampleRate: Int) -> Data {
        var data = Data()
        let channels: UInt16 = 1
        let bitsPerSample: UInt16 = 16
        let byteRate = UInt32(sampleRate * Int(channels) * Int(bitsPerSample) / 8)
        let blockAlign = UInt16(channels * bitsPerSample / 8)
        let dataSize = UInt32(pcm.count)
        let riffSize = UInt32(36 + pcm.count)

        func append(_ s: String) { data.append(contentsOf: s.utf8) }
        func appendU16(_ v: UInt16) {
            var le = v.littleEndian
            withUnsafeBytes(of: &le) { data.append(contentsOf: $0) }
        }
        func appendU32(_ v: UInt32) {
            var le = v.littleEndian
            withUnsafeBytes(of: &le) { data.append(contentsOf: $0) }
        }

        append("RIFF")
        appendU32(riffSize)
        append("WAVE")
        append("fmt ")
        appendU32(16)
        appendU16(1)
        appendU16(channels)
        appendU32(UInt32(sampleRate))
        appendU32(byteRate)
        appendU16(blockAlign)
        appendU16(bitsPerSample)
        append("data")
        appendU32(dataSize)
        data.append(pcm)
        return data
    }

    enum RecorderError: Error {
        case badFormat
    }
}
