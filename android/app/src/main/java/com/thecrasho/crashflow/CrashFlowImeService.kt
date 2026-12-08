package com.thecrasho.crashflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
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
    private var keysContainer: LinearLayout? = null
    private var busy = false
    private var job: Job? = null
    private var shiftOn = false
    private var symbolsMode = false

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
    }

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.ime_keyboard, null)
        statusView = root.findViewById(R.id.statusText)
        keysContainer = root.findViewById(R.id.keysContainer)

        bindHold(root.findViewById(R.id.holdMyButton), translate = false)
        bindHold(root.findViewById(R.id.holdEnButton), translate = true)

        rebuildKeys()
        setStatus(getString(R.string.ready))
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!prefs.hasApiKey()) {
            setStatus(getString(R.string.need_key))
        } else if (!busy) {
            setStatus(getString(R.string.ready))
        }
    }

    private fun rebuildKeys() {
        val container = keysContainer ?: return
        container.removeAllViews()
        val gap = dp(4)

        if (symbolsMode) {
            addRow(container, listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), gap)
            addRow(container, listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\""), gap)
            addRow(container, listOf(".", ",", "?", "!", "'", "#", "%", "+", "=", "_"), gap)
            addActionRow(container, gap, lettersLabel = "ABC")
        } else {
            val row1 = "qwertyuiop".map { letter(it) }
            val row2 = "asdfghjkl".map { letter(it) }
            val row3 = "zxcvbnm".map { letter(it) }
            addRow(container, row1, gap)
            addRow(container, row2, gap, sidePad = true)
            addLetterBottomRow(container, row3, gap)
            addActionRow(container, gap, lettersLabel = "?123")
        }
    }

    private fun letter(c: Char): String {
        val s = c.toString()
        return if (shiftOn) s.uppercase() else s
    }

    private fun addRow(
        parent: LinearLayout,
        keys: List<String>,
        gap: Int,
        sidePad: Boolean = false,
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46),
            ).also { it.topMargin = gap }
            if (sidePad) {
                setPadding(dp(12), 0, dp(12), 0)
            }
        }
        keys.forEachIndexed { index, label ->
            row.addView(
                makeKey(label, weight = 1f) { commitChars(label) }.also { key ->
                    if (index > 0) {
                        (key.layoutParams as LinearLayout.LayoutParams).marginStart = gap
                    }
                },
            )
        }
        parent.addView(row)
    }

    private fun addLetterBottomRow(parent: LinearLayout, letters: List<String>, gap: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46),
            ).also { it.topMargin = gap }
        }
        row.addView(
            makeKey("⇧", weight = 1.3f, action = true) {
                shiftOn = !shiftOn
                rebuildKeys()
            },
        )
        letters.forEach { label ->
            row.addView(
                makeKey(label, weight = 1f) { commitChars(label) }.also { key ->
                    (key.layoutParams as LinearLayout.LayoutParams).marginStart = gap
                },
            )
        }
        row.addView(
            makeKey("⌫", weight = 1.3f, action = true) { deleteChar() }.also { key ->
                (key.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        parent.addView(row)
    }

    private fun addActionRow(parent: LinearLayout, gap: Int, lettersLabel: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48),
            ).also { it.topMargin = gap }
        }
        row.addView(
            makeKey(lettersLabel, weight = 1.4f, action = true) {
                symbolsMode = !symbolsMode
                shiftOn = false
                rebuildKeys()
            },
        )
        row.addView(
            makeKey(",", weight = 1f) { commitChars(",") }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey("Space", weight = 4f) { commitChars(" ") }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey(".", weight = 1f) { commitChars(".") }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey("⏎", weight = 1.4f, action = true) { sendEnter() }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey("⚙", weight = 1.2f, action = true) { openSettings() }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        parent.addView(row)
    }

    private fun makeKey(
        label: String,
        weight: Float,
        action: Boolean = false,
        onClick: () -> Unit,
    ): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(this@CrashFlowImeService, R.color.cf_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label.length > 2) 13f else 16f)
            setBackgroundResource(if (action) R.drawable.bg_key_action else R.drawable.bg_key)
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight)
            setOnClickListener { onClick() }
        }
    }

    private fun commitChars(text: String) {
        currentInputConnection?.commitText(text, 1)
        if (shiftOn && !symbolsMode && text.length == 1 && text[0].isLetter()) {
            shiftOn = false
            rebuildKeys()
        }
    }

    private fun deleteChar() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        // Prefer key event so Myanmar combining marks delete more naturally.
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
    }

    private fun sendEnter() {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val inputType = info?.inputType ?: 0
        val multiLine = (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        val noEnterAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (multiLine || noEnterAction) {
            ic.commitText("\n", 1)
            return
        }
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            if (!ic.performEditorAction(action)) {
                ic.commitText("\n", 1)
            }
            return
        }
        ic.commitText("\n", 1)
    }

    private fun openSettings() {
        val intent = Intent(this, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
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
            openSettings()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            setStatus(getString(R.string.need_mic))
            Toast.makeText(this, R.string.need_mic, Toast.LENGTH_SHORT).show()
            openSettings()
            return
        }
        try {
            recorder?.stop()
            recorder = WavRecorder().also { it.start() }
            setStatus(getString(R.string.listening))
        } catch (e: Exception) {
            setStatus(friendlyError(e))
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
                if (wav.size < 1000) {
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
                setStatus(friendlyError(e))
            } finally {
                busy = false
            }
        }
    }

    private fun friendlyError(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            msg.contains("API key", ignoreCase = true) ||
                msg.contains("401") ||
                msg.contains("403") -> getString(R.string.api_error)
            msg.contains("စကားမကြား") -> getString(R.string.no_speech)
            msg.contains("Mic") || msg.contains("permission", ignoreCase = true) ->
                getString(R.string.need_mic)
            msg.isBlank() -> getString(R.string.api_error)
            else -> msg.take(72)
        }
    }

    private fun setStatus(msg: String) {
        statusView?.text = msg
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()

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
