package com.thecrasho.crashflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CrashFlowImeService : InputMethodService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefs: Prefs
    private var recorder: WavRecorder? = null
    private var statusView: TextView? = null
    private var busy = false
    private var job: Job? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
    }

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.ime_keyboard, null)
        statusView = root.findViewById(R.id.statusText)

        bindHold(root.findViewById(R.id.holdMyButton), translate = false)
        bindHold(root.findViewById(R.id.holdEnButton), translate = true)

        root.findViewById<View>(R.id.spaceButton).setOnClickListener {
            currentInputConnection?.commitText(" ", 1)
        }
        root.findViewById<View>(R.id.backspaceButton).setOnClickListener {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
        root.findViewById<View>(R.id.settingsButton).setOnClickListener {
            val intent = Intent(this, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        }

        setStatus(getString(R.string.ready))
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!prefs.hasApiKey()) {
            setStatus(getString(R.string.need_key))
        }
    }

    private fun bindHold(view: View, translate: Boolean) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    startListening()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    stopAndTranscribe(translate)
                    true
                }
                else -> false
            }
        }
    }

    private fun startListening() {
        if (busy) return
        if (!prefs.hasApiKey()) {
            setStatus(getString(R.string.need_key))
            Toast.makeText(this, R.string.need_key, Toast.LENGTH_SHORT).show()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            setStatus(getString(R.string.need_mic))
            Toast.makeText(this, R.string.need_mic, Toast.LENGTH_SHORT).show()
            val intent = Intent(this, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            return
        }
        try {
            recorder?.stop()
            recorder = WavRecorder().also { it.start() }
            setStatus(getString(R.string.listening))
        } catch (e: Exception) {
            setStatus(e.message ?: getString(R.string.need_mic))
            recorder = null
        }
    }

    private fun stopAndTranscribe(translate: Boolean) {
        val rec = recorder ?: return
        recorder = null
        if (busy) return
        busy = true
        setStatus(getString(R.string.working))
        job?.cancel()
        job = scope.launch {
            try {
                val wav = withContext(Dispatchers.IO) { rec.stop() }
                if (wav.isEmpty()) {
                    setStatus(getString(R.string.no_speech))
                    return@launch
                }
                val text = withContext(Dispatchers.IO) {
                    GeminiClient(prefs.apiKey, prefs.polish).transcribe(wav, translate)
                }
                if (text.isNotBlank()) {
                    currentInputConnection?.commitText(text, 1)
                    setStatus(getString(R.string.ready))
                } else {
                    setStatus(getString(R.string.no_speech))
                }
            } catch (e: Exception) {
                setStatus(e.message?.take(80) ?: getString(R.string.no_speech))
            } finally {
                busy = false
            }
        }
    }

    private fun setStatus(msg: String) {
        statusView?.text = msg
    }

    override fun onDestroy() {
        job?.cancel()
        scope.cancel()
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        recorder = null
        super.onDestroy()
    }
}
