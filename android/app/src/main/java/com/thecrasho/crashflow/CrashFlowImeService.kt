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
    private var lang: KeyboardLayouts.Lang = KeyboardLayouts.Lang.MYANMAR

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        lang = if (prefs.keyboardLang == "en") {
            KeyboardLayouts.Lang.ENGLISH
        } else {
            KeyboardLayouts.Lang.MYANMAR
        }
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
            val rows = if (lang == KeyboardLayouts.Lang.MYANMAR) {
                KeyboardLayouts.myanmarSymbols
            } else {
                KeyboardLayouts.englishSymbols
            }
            rows.forEach { addRow(container, it, gap) }
            addActionRow(container, gap, symbolsLabel = lettersReturnLabel())
            return
        }

        when (lang) {
            KeyboardLayouts.Lang.ENGLISH -> {
                val rows = KeyboardLayouts.englishPrimary
                addRow(container, rows[0].map { KeyboardLayouts.englishLetter(it, shiftOn) }, gap)
                addRow(container, rows[1].map { KeyboardLayouts.englishLetter(it, shiftOn) }, gap, sidePad = true)
                addLetterBottomRow(
                    container,
                    rows[2].map { KeyboardLayouts.englishLetter(it, shiftOn) },
                    gap,
                )
            }
            KeyboardLayouts.Lang.MYANMAR -> {
                val rows = if (shiftOn) KeyboardLayouts.myanmarShift else KeyboardLayouts.myanmarPrimary
                addRow(container, rows[0], gap)
                addRow(container, rows[1], gap)
                addLetterBottomRow(container, rows[2], gap)
            }
        }
        addActionRow(container, gap, symbolsLabel = "?123")
    }

    private fun lettersReturnLabel(): String =
        if (lang == KeyboardLayouts.Lang.MYANMAR) "ကခဂ" else "ABC"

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

    private fun addActionRow(parent: LinearLayout, gap: Int, symbolsLabel: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48),
            ).also { it.topMargin = gap }
        }

        // Language switch: EN ↔ မြန်မာ
        val langLabel = if (lang == KeyboardLayouts.Lang.MYANMAR) "EN" else "မြန်မာ"
        row.addView(
            makeKey(langLabel, weight = 1.6f, action = true) {
                lang = if (lang == KeyboardLayouts.Lang.MYANMAR) {
                    KeyboardLayouts.Lang.ENGLISH
                } else {
                    KeyboardLayouts.Lang.MYANMAR
                }
                prefs.keyboardLang = if (lang == KeyboardLayouts.Lang.ENGLISH) "en" else "my"
                symbolsMode = false
                shiftOn = false
                rebuildKeys()
                setStatus(
                    if (lang == KeyboardLayouts.Lang.MYANMAR) {
                        getString(R.string.kb_my)
                    } else {
                        getString(R.string.kb_en)
                    },
                )
            },
        )

        row.addView(
            makeKey(symbolsLabel, weight = 1.3f, action = true) {
                symbolsMode = !symbolsMode
                shiftOn = false
                rebuildKeys()
            }.also { (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap },
        )

        val comma = if (lang == KeyboardLayouts.Lang.MYANMAR) "၊" else ","
        val period = if (lang == KeyboardLayouts.Lang.MYANMAR) "။" else "."

        row.addView(
            makeKey(comma, weight = 1f) { commitChars(comma) }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey("Space", weight = 3.2f) { commitChars(" ") }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey(period, weight = 1f) { commitChars(period) }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey("⏎", weight = 1.3f, action = true) { sendEnter() }.also {
                (it.layoutParams as LinearLayout.LayoutParams).marginStart = gap
            },
        )
        row.addView(
            makeKey("⚙", weight = 1.1f, action = true) { openSettings() }.also {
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
        val sizeSp = when {
            label == "မြန်မာ" -> 12f
            label.length > 2 -> 13f
            label.length > 1 -> 15f
            else -> 17f
        }
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(this@CrashFlowImeService, R.color.cf_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            setBackgroundResource(if (action) R.drawable.bg_key_action else R.drawable.bg_key)
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight)
            setOnClickListener { onClick() }
        }
    }

    private fun commitChars(text: String) {
        currentInputConnection?.commitText(text, 1)
        // One-shot shift for English letters only.
        if (shiftOn && !symbolsMode && lang == KeyboardLayouts.Lang.ENGLISH &&
            text.length == 1 && text[0].isLetter()
        ) {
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
