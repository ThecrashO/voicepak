package com.thecrasho.crashflow

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

/**
 * 16 kHz mono PCM recorder that returns a WAV byte array (Crash Flow desktop parity).
 */
class WavRecorder {
    @Volatile
    private var recording = false
    private var thread: Thread? = null
    private val pcm = ByteArrayOutputStream()

    fun start() {
        stopInternal(join = true)
        pcm.reset()
        recording = true
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(SAMPLE_RATE / 5)
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2,
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recording = false
            recorder.release()
            throw IllegalStateException("Mic မဖွင့်နိုင်ပါ")
        }
        thread = thread(name = "crash-flow-rec", isDaemon = true) {
            val buf = ByteArray(minBuf)
            try {
                recorder.startRecording()
                while (recording) {
                    val n = recorder.read(buf, 0, buf.size)
                    if (n > 0) {
                        synchronized(pcm) { pcm.write(buf, 0, n) }
                    }
                }
            } finally {
                try {
                    recorder.stop()
                } catch (_: Exception) {
                }
                recorder.release()
            }
        }
    }

    fun stop(): ByteArray {
        recording = false
        thread?.join(1500)
        thread = null
        val raw = synchronized(pcm) { pcm.toByteArray() }
        pcm.reset()
        if (raw.isEmpty()) return ByteArray(0)
        return pcmToWav(raw)
    }

    private fun stopInternal(join: Boolean) {
        recording = false
        if (join) thread?.join(500)
        thread = null
    }

    companion object {
        const val SAMPLE_RATE = 16_000

        fun pcmToWav(pcm: ByteArray): ByteArray {
            val out = ByteArrayOutputStream(44 + pcm.size)
            val channels = 1
            val bits = 16
            val byteRate = SAMPLE_RATE * channels * bits / 8
            val data = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            data.put("RIFF".toByteArray(Charsets.US_ASCII))
            data.putInt(36 + pcm.size)
            data.put("WAVE".toByteArray(Charsets.US_ASCII))
            data.put("fmt ".toByteArray(Charsets.US_ASCII))
            data.putInt(16)
            data.putShort(1)
            data.putShort(channels.toShort())
            data.putInt(SAMPLE_RATE)
            data.putInt(byteRate)
            data.putShort((channels * bits / 8).toShort())
            data.putShort(bits.toShort())
            data.put("data".toByteArray(Charsets.US_ASCII))
            data.putInt(pcm.size)
            out.write(data.array())
            out.write(pcm)
            return out.toByteArray()
        }
    }
}
