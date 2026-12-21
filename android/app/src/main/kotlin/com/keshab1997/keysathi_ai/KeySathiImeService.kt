package com.keshab1997.keysathi_ai

import android.content.ClipboardManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** Native Android keyboard. AI requests are explicit, review-first, and never logged. */
class KeySathiImeService : InputMethodService() {
    private var caps = false
    private var symbols = false
    private var numberRow = true
    private var emojiPanel = false
    private var bengaliMode = false
    private var pendingRoman = ""
    private var pendingResult: PendingResult? = null
    private var requestInProgress = false
    private var destroyed = false
    private lateinit var transliterator: BanglaTransliterator
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val ink = Color.rgb(24, 38, 32)
    private val page = Color.rgb(237, 241, 235)
    private val COMMON_WORDS = listOf(
        "about", "after", "again", "also", "always", "and", "are", "because", "before", "best",
        "can", "come", "could", "day", "dear", "do", "don’t", "for", "from", "get", "good",
        "hello", "help", "here", "how", "have", "i", "is", "just", "know", "like", "love",
        "make", "message", "more", "my", "need", "nice", "not", "now", "of", "on", "one",
        "please", "really", "see", "should", "some", "thank", "thanks", "that", "the", "there",
        "this", "time", "today", "was", "we", "welcome", "what", "when", "will", "with", "would",
        "you", "your",
    )

    private data class PendingResult(
        val action: String,
        val text: String,
        val selectedSource: String,
        val beforeSnapshot: String,
    )

    override fun onCreate() {
        super.onCreate()
        transliterator = BanglaTransliterator.load(this)
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        pendingRoman = ""
        pendingResult = null
        val inputType = attribute?.inputType ?: 0
        val capsFlags = inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        caps = capsFlags != 0
        emojiPanel = false
        symbols = false
    }

    override fun onDestroy() {
        destroyed = true
        executor.shutdownNow()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(7), dp(8), dp(7), dp(9))
            setBackgroundColor(page)
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(4))
        }
        toolbar.addView(toolButton("☰") { showTools() })
        val brand = TextView(this).apply {
            text = if (bengaliMode) "বাংলা · KeySathi" else "✦ KeySathi"
            textSize = 12f
            setTextColor(ink)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), 0, dp(5), 0)
        }
        toolbar.addView(brand, LinearLayout.LayoutParams(0, dp(38), 1f))
        listOf("Reply", "Rewrite", "Fix", "Translate").forEach { action ->
            toolbar.addView(toolButton(action) { performAiAction(action) })
        }
        root.addView(toolbar)

        if (!emojiPanel) root.addView(candidateStrip()) else root.addView(emojiStrip())
        pendingResult?.let { result -> root.addView(resultPreview(result)) }
        if (requestInProgress) {
            root.addView(TextView(this).apply {
                text = "✦  Preparing a suggestion…"
                textSize = 11f
                setTextColor(ink)
                setPadding(dp(12), dp(8), dp(12), dp(8))
            })
        }

        val rows = if (emojiPanel) emptyList() else if (symbols) {
            listOf("1234567890", "@#\$%&*-+", "()!?:;'")
        } else if (numberRow) {
            listOf("1234567890", "qwertyuiop", "asdfghjkl", "⇧zxcvbnm⌫")
        } else listOf("qwertyuiop", "asdfghjkl", "⇧zxcvbnm⌫")
        rows.forEach { row ->
            val line = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                orientation = LinearLayout.HORIZONTAL
            }
            row.forEach { char ->
                val label = if (caps && char.isLetter()) char.uppercaseChar().toString() else char.toString()
                val weight = if (char == '⇧' || char == '⌫') 1.35f else 1f
                val key = keyButton(label) { handleKey(char) }
                line.addView(key, LinearLayout.LayoutParams(0, dp(42), weight).apply {
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                })
            }
            root.addView(line)
        }

        val bottom = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }
        val languageLabel = if (bengaliMode) "বাংলা" else "EN · BN"
        listOf(",", if (symbols) "ABC" else "?123", if (emojiPanel) "ABC" else "☻", languageLabel, "space", ".", "↵").forEach { label ->
            val weight = when (label) {
                "space" -> 4f
                languageLabel -> 1.5f
                else -> 1f
            }
            bottom.addView(keyButton(label) {
                when (label) {
                    "?123" -> { symbols = true; emojiPanel = false; setInputView(onCreateInputView()) }
                    "ABC" -> { symbols = false; emojiPanel = false; setInputView(onCreateInputView()) }
                    "☻" -> { emojiPanel = true; symbols = false; setInputView(onCreateInputView()) }
                    "space" -> {
                        finishComposition()
                        val before = currentInputConnection?.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                        if (before.length == 2 && before.last() == ' ' && !before.first().isWhitespace()) {
                            currentInputConnection?.deleteSurroundingText(1, 0)
                            currentInputConnection?.commitText(". ", 1)
                        } else currentInputConnection?.commitText(" ", 1)
                    }
                    "↵" -> sendEnter()
                    languageLabel -> {
                        finishComposition()
                        bengaliMode = !bengaliMode
                        caps = false
                        setInputView(onCreateInputView())
                    }
                    ",", "." -> {
                        finishComposition()
                        currentInputConnection?.commitText(label, 1)
                    }
                    else -> currentInputConnection?.commitText(label, 1)
                }
            }, LinearLayout.LayoutParams(0, dp(40), weight).apply {
                setMargins(dp(2), dp(2), dp(2), 0)
            })
        }
        root.addView(bottom)
        return root
    }

    private fun candidateStrip(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), 0, dp(5), dp(4))
        }
        val before = currentInputConnection?.getTextBeforeCursor(48, 0)?.toString().orEmpty()
        val prefix = before.takeLastWhile { it.isLetter() }
        val candidates = if (prefix.length >= 2 && !bengaliMode) {
            COMMON_WORDS.asSequence().filter { it.startsWith(prefix, ignoreCase = true) && !it.equals(prefix, true) }
                .take(2).toList()
        } else emptyList()
        val options = candidates.ifEmpty { listOf("☰ Tools", if (numberRow) "123 ✓" else "123 +") }
        options.forEach { option ->
            val item = TextView(this).apply {
                text = option
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(ink)
                setPadding(dp(12), 0, dp(12), 0)
                setOnClickListener {
                    if (option == "☰ Tools") showTools()
                    else if (option.startsWith("123")) {
                        numberRow = !numberRow
                        setInputView(onCreateInputView())
                    } else replaceCurrentWord(prefix, option)
                }
            }
            row.addView(item, LinearLayout.LayoutParams(0, dp(34), 1f))
        }
        if (candidates.isNotEmpty()) {
            val typed = TextView(this).apply {
                text = prefix
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(ink)
                setTypeface(typeface, Typeface.BOLD)
            }
            row.addView(typed, 0, LinearLayout.LayoutParams(0, dp(34), 1f))
        }
        return row
    }

    private fun replaceCurrentWord(prefix: String, candidate: String) {
        val connection = currentInputConnection ?: return
        if (prefix.isEmpty()) return
        connection.deleteSurroundingText(prefix.length, 0)
        connection.commitText(candidate, 1)
        if (bengaliMode) pendingRoman = ""
        setInputView(onCreateInputView())
    }

    private fun emojiStrip(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, 0, 0, dp(5))
        listOf("😀", "😂", "🥰", "👍", "🙏", "❤️", "🎉", "😊").forEach { emoji ->
            addView(toolButton(emoji) {
                currentInputConnection?.commitText(emoji, 1)
            }, LinearLayout.LayoutParams(0, dp(38), 1f))
        }
    }

    private fun showTools() {
        val options = arrayOf(
            if (numberRow) "Hide number row" else "Show number row",
            "Emoji & symbols",
            "Paste from clipboard",
            "Reply with AI",
            "Rewrite with AI",
            "Fix text with AI",
            "Translate with AI",
        )
        android.app.AlertDialog.Builder(this)
            .setTitle("KeySathi tools")
            .setItems(options) { _, index ->
                when (index) {
                    0 -> { numberRow = !numberRow; setInputView(onCreateInputView()) }
                    1 -> { emojiPanel = !emojiPanel; setInputView(onCreateInputView()) }
                    2 -> {
                        val clip = clipboardText()
                        if (clip.isNotEmpty()) currentInputConnection?.commitText(clip, 1)
                        else toast("Clipboard is empty")
                    }
                    else -> performAiAction(listOf("", "", "", "Reply", "Rewrite", "Fix", "Translate")[index])
                }
            }
            .show()
    }

    private fun resultPreview(result: PendingResult): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), dp(5), dp(5), dp(6))
        background = rounded(Color.WHITE, 14)
        val suggestion = TextView(this@KeySathiImeService).apply {
            text = result.text
            textSize = 12f
            setTextColor(ink)
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
        }
        addView(suggestion, LinearLayout.LayoutParams(0, dp(44), 1f))
        addView(toolButton("Insert") { insertSuggestion(result) })
        addView(toolButton("×") {
            pendingResult = null
            setInputView(onCreateInputView())
        })
    }

    private fun performAiAction(action: String) {
        if (isSensitiveField()) {
            toast("AI is disabled in password and secure fields")
            return
        }
        val connection = currentInputConnection ?: return
        val selected = connection.getSelectedText(0)?.toString().orEmpty()
        val before = connection.getTextBeforeCursor(1600, 0)?.toString().orEmpty()
        val clipboard = if (action == "Reply" && selected.isBlank() && before.isBlank()) {
            clipboardText()
        } else ""
        val source = when (action) {
            "Reply" -> selected.ifBlank { clipboard.ifBlank { before } }
            else -> selected.ifBlank { before }
        }.trim()
        if (source.isBlank()) {
            toast(if (action == "Reply") "Copy a message first, then tap Reply" else "Type or select a draft first")
            return
        }
        val config = HubCredentialStore.read(this)
        if (config == null) {
            toast("Connect AI Key Hub in KeySathi settings first")
            return
        }
        val snapshot = PendingResult(action, "", selected, before)
        requestInProgress = true
        pendingResult = null
        setInputView(onCreateInputView())
        executor.execute {
            try {
                val generated = requestHub(config, action, source)
                mainHandler.post {
                    if (!destroyed) {
                        requestInProgress = false
                        pendingResult = snapshot.copy(text = generated)
                        setInputView(onCreateInputView())
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    if (!destroyed) {
                        requestInProgress = false
                        pendingResult = null
                        setInputView(onCreateInputView())
                        toast("AI request failed. Check Hub connection and try again.")
                    }
                }
            }
        }
    }

    private fun requestHub(config: HubCredentialStore.Config, action: String, source: String): String {
        val systemPrompt = when (action) {
            "Reply" -> "Write one concise, natural reply to the supplied message. Do not invent facts. Return only the reply."
            "Rewrite" -> "Rewrite the draft to sound clear and natural while preserving meaning. Return only the rewritten text."
            "Fix" -> "Correct spelling, grammar, and punctuation while preserving the author's voice. Return only the corrected text."
            "Translate" -> "Translate naturally between English and Bengali, choosing the other language from the source. Preserve meaning and tone. Return only the translation."
            else -> "Help improve this text. Return only the result."
        }
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", source))
        val body = JSONObject()
            .put("messages", messages)
            .put("feature", "keysathi_${action.lowercase()}")
            .put("tier", "fast")
            .put("max_tokens", 320)
            .put("temperature", 0.25)
            .put("eco", true)
            .put("cache", false)
        val endpoint = URL("${config.hubUrl.trimEnd('/')}/functions/v1/ai-chat")
        val connection = endpoint.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 12_000
            connection.readTimeout = 35_000
            connection.doOutput = true
            connection.useCaches = false
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("x-app-id", config.appId)
            connection.setRequestProperty("x-app-token", config.appToken)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = runCatching { JSONObject(responseText) }.getOrNull()
            if (status !in 200..299) {
                val message = response?.optJSONObject("error")?.optString("message").orEmpty()
                throw IllegalStateException(message.ifBlank { "Hub returned HTTP $status" })
            }
            return response?.optString("text")?.trim()?.takeIf { it.isNotEmpty() }
                ?: throw IllegalStateException("Hub returned an empty response")
        } finally {
            connection.disconnect()
        }
    }

    private fun insertSuggestion(result: PendingResult) {
        val connection = currentInputConnection ?: return
        finishComposition()
        val selectedNow = connection.getSelectedText(0)?.toString().orEmpty()
        val beforeNow = connection.getTextBeforeCursor(result.beforeSnapshot.length, 0)?.toString().orEmpty()
        val mayReplaceSelection = result.action != "Reply" &&
            result.selectedSource.isNotEmpty() && selectedNow == result.selectedSource
        val mayReplaceDraft = result.action != "Reply" &&
            result.selectedSource.isEmpty() && result.beforeSnapshot.isNotEmpty() &&
            beforeNow == result.beforeSnapshot
        when {
            mayReplaceSelection -> connection.commitText(result.text, 1)
            mayReplaceDraft -> {
                connection.deleteSurroundingText(result.beforeSnapshot.length, 0)
                connection.commitText(result.text, 1)
            }
            else -> connection.commitText(result.text, 1)
        }
        pendingResult = null
        setInputView(onCreateInputView())
    }

    private fun isSensitiveField(): Boolean {
        val inputType = currentInputEditorInfo?.inputType ?: return false
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return (inputClass == InputType.TYPE_CLASS_TEXT && variation in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        )) || (inputClass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
    }

    private fun clipboardText(): String = try {
        val manager = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        if (!manager.hasPrimaryClip()) "" else manager.primaryClip
            ?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
    } catch (_: Exception) {
        ""
    }

    private fun handleKey(char: Char) {
        when (char) {
            '⇧' -> { caps = !caps; setInputView(onCreateInputView()) }
            '⌫' -> deleteBack()
            else -> {
                if (bengaliMode && char.isLetter()) {
                    val value = if (char in listOf('T', 'D', 'N', 'S', 'R')) char else char.lowercaseChar()
                    pendingRoman += value
                    currentInputConnection?.setComposingText(transliterator.convert(pendingRoman), 1)
                } else {
                    if (bengaliMode) finishComposition()
                    val value = if (caps && char.isLetter()) char.uppercaseChar().toString() else char.toString()
                    currentInputConnection?.commitText(value, 1)
                }
                if (caps) { caps = false; setInputView(onCreateInputView()) }
            }
        }
    }

    private fun deleteBack() {
        if (bengaliMode && pendingRoman.isNotEmpty()) {
            pendingRoman = pendingRoman.dropLast(1)
            currentInputConnection?.setComposingText(transliterator.convert(pendingRoman), 1)
            if (pendingRoman.isEmpty()) currentInputConnection?.finishComposingText()
        } else {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
    }

    private fun finishComposition() {
        if (pendingRoman.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            pendingRoman = ""
        }
    }

    private fun sendEnter() {
        finishComposition()
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        if (action != null && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(action)
        } else currentInputConnection?.commitText("\n", 1)
    }

    private fun toolButton(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 9f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(ink)
        gravity = Gravity.CENTER
        background = rounded(Color.WHITE, 15)
        setPadding(dp(5), 0, dp(5), 0)
        setOnClickListener { onClick() }
    }

    private fun keyButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = if (label.length > 2) 10f else 15f
        isAllCaps = false
        setTextColor(ink)
        minWidth = 0
        minimumWidth = 0
        minHeight = 0
        minimumHeight = 0
        stateListAnimator = null
        background = rounded(if (label == "space") Color.rgb(222, 229, 219) else Color.WHITE, 7)
        setOnClickListener { onClick() }
        if (label == "space") {
            var downX = 0f
            setOnTouchListener { view, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        true
                    }
                    android.view.MotionEvent.ACTION_UP -> {
                        val delta = event.x - downX
                        if (kotlin.math.abs(delta) > dp(24)) {
                            finishComposition()
                            val direction = if (delta < 0) android.view.KeyEvent.KEYCODE_DPAD_LEFT else android.view.KeyEvent.KEYCODE_DPAD_RIGHT
                            val count = (kotlin.math.abs(delta) / dp(24)).toInt().coerceIn(1, 12)
                            repeat(count) {
                                currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, direction))
                                currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, direction))
                            }
                        } else {
                            view.performClick()
                        }
                        true
                    }
                    android.view.MotionEvent.ACTION_CANCEL -> true
                    else -> true
                }
            }
        }
        val variants = keyVariants(label)
        if (variants.isNotEmpty()) {
            setOnLongClickListener {
                showKeyVariants(this, variants)
                true
            }
        }
    }

    private fun keyVariants(label: String): List<String> {
        if (label.length != 1) return emptyList()
        return when (label.lowercase()) {
            "a" -> listOf("á", "à", "ä", "â", "ã", "å", "ā")
            "e" -> listOf("é", "è", "ë", "ê", "ē")
            "i" -> listOf("í", "ì", "ï", "î", "ī")
            "o" -> listOf("ó", "ò", "ö", "ô", "õ", "ø")
            "u" -> listOf("ú", "ù", "ü", "û", "ū")
            "n" -> listOf("ñ")
            "c" -> listOf("ç")
            "s" -> listOf("ß", "ś", "š")
            "." -> listOf("…", "?", "!", "।")
            "," -> listOf(";", ":", "—", "–")
            else -> emptyList()
        }.map { if (label.first().isUpperCase()) it.uppercase() else it }
    }

    private fun showKeyVariants(anchor: View, variants: List<String>) {
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(5), dp(4), dp(5), dp(4))
            setBackgroundColor(Color.WHITE)
        }
        val popup = android.widget.PopupWindow(
            strip,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(48),
            true,
        ).apply { elevation = dp(8).toFloat() }
        variants.forEach { variant ->
            strip.addView(TextView(this).apply {
                text = variant
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(ink)
                setPadding(dp(9), 0, dp(9), 0)
                setOnClickListener {
                    finishComposition()
                    currentInputConnection?.commitText(variant, 1)
                    popup.dismiss()
                }
            }, LinearLayout.LayoutParams(dp(48), -1))
        }
        popup.contentView = strip
        popup.width = LinearLayout.LayoutParams.WRAP_CONTENT
        popup.showAsDropDown(anchor, 0, -dp(60))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
