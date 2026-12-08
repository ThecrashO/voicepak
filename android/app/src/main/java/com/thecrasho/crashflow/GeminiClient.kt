package com.thecrasho.crashflow

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Gemini transcription matching Crash Flow desktop:
 * 1) Interactions API (`gemini-3.5-transcribe`)
 * 2) Fallback `generateContent` with Burmese prompt
 * 3) Optional polish / translate with `gemini-3.8-flash`
 */
class GeminiClient(
    private val apiKey: String,
    private val polish: Boolean = false,
) {
    fun transcribe(wavBytes: ByteArray, translateToEnglish: Boolean): String {
        if (apiKey.isBlank()) throw IllegalStateException("API key မရှိပါ")
        if (wavBytes.size < 1000) throw IllegalStateException("စကားမကြားရပါ")

        var text = try {
            transcribeInteractions(wavBytes)
        } catch (_: Exception) {
            transcribeGenerate(wavBytes)
        }.trim()

        if (text.isBlank()) throw IllegalStateException("စကားမကြားရပါ")

        if (translateToEnglish) {
            text = rewrite(text, translate = true)
        } else if (polish) {
            text = rewrite(text, translate = false)
        }
        return text.trim()
    }

    private fun transcribeInteractions(wavBytes: ByteArray): String {
        val body = JSONObject()
            .put("model", MODEL_TRANSCRIBE)
            .put(
                "input",
                JSONArray().put(
                    JSONObject()
                        .put("type", "audio")
                        .put("data", Base64.encodeToString(wavBytes, Base64.NO_WRAP))
                        .put("mime_type", "audio/wav"),
                ),
            )
            .put(
                "generation_config",
                JSONObject().put(
                    "transcription_config",
                    JSONObject()
                        .put("mode", "smart")
                        .put("language_codes", JSONArray().put("my-MM").put("en-US")),
                ),
            )

        val data = postJson("$API/v1beta/interactions", body)
        data.optString("output_text").takeIf { it.isNotBlank() }?.let { return it.trim() }

        val texts = mutableListOf<String>()
        val steps = data.optJSONArray("steps") ?: JSONArray()
        val outputs = data.optJSONArray("outputs") ?: JSONArray()
        for (arr in listOf(steps, outputs)) {
            for (i in 0 until arr.length()) {
                val step = arr.optJSONObject(i) ?: continue
                val content = step.optJSONArray("content") ?: JSONArray().put(step)
                for (j in 0 until content.length()) {
                    val c = content.optJSONObject(j) ?: continue
                    if (c.optString("type") == "text") {
                        texts += c.optString("text")
                    }
                }
            }
        }
        return texts.joinToString("").trim()
    }

    private fun transcribeGenerate(wavBytes: ByteArray): String {
        val audio = JSONObject()
            .put("mime_type", "audio/wav")
            .put("data", Base64.encodeToString(wavBytes, Base64.NO_WRAP))
        val parts = JSONArray()
            .put(JSONObject().put("text", TRANSCRIBE_PROMPT))
            .put(JSONObject().put("inline_data", audio))
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            .put("generationConfig", JSONObject().put("temperature", 0))
        return extractText(postJson("$API/v1beta/models/$MODEL_FALLBACK:generateContent", body))
    }

    private fun rewrite(text: String, translate: Boolean): String {
        val system = if (translate) TRANSLATE_PROMPT else POLISH_PROMPT
        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))),
            )
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", "<transcript>\n$text\n</transcript>")),
                    ),
                ),
            )
            .put("generationConfig", JSONObject().put("temperature", 0))
        return extractText(postJson("$API/v1beta/models/$MODEL_TEXT:generateContent", body))
            .ifBlank { text }
    }

    private fun extractText(data: JSONObject): String {
        val candidates = data.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts")
            ?: return ""
        val out = StringBuilder()
        for (i in 0 until parts.length()) {
            val p = parts.optJSONObject(i) ?: continue
            if (!p.optBoolean("thought", false)) {
                out.append(p.optString("text"))
            }
        }
        return out.toString().trim()
    }

    private fun postJson(url: String, body: JSONObject): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
            instanceFollowRedirects = false
        }
        OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(body.toString()) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
        if (code !in 200..299) {
            throw IllegalStateException("Gemini API error $code: ${raw.take(280)}")
        }
        return JSONObject(raw)
    }

    companion object {
        private const val API = "https://generativelanguage.googleapis.com"
        private const val MODEL_TRANSCRIBE = "gemini-3.5-transcribe"
        private const val MODEL_FALLBACK = "gemini-3.8-flash"
        private const val MODEL_TEXT = "gemini-3.8-flash"

        private const val TRANSCRIBE_PROMPT =
            "Transcribe this audio. The speaker mainly speaks Burmese (Myanmar), " +
                "possibly mixed with some English words. Write Burmese in standard " +
                "Myanmar Unicode script (not Zawgyi) and keep English words in English. " +
                "Remove filler sounds (e.g. အာ, အင်း, um) and false starts. Add natural " +
                "punctuation using ၊ and ။ for Burmese. Output ONLY the transcribed " +
                "text, with no explanations, quotes, or translations. If there is no " +
                "speech, output nothing."

        private const val POLISH_PROMPT =
            "You proofread voice-dictation transcripts. They are usually Burmese (Myanmar Unicode) with some " +
                "English words. Change a word only when it is certainly a speech-recognition mistake. " +
                "When unsure, keep the original. Output only the proofread text."

        private const val TRANSLATE_PROMPT =
            "Translate this voice-dictation transcript (usually Burmese) into natural clear English. " +
                "Fix obvious recognition errors from context. Output only the English text."
    }
}
