package com.keshab1997.keysathi_ai

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Lightweight first-pass Android IME. AI actions are wired in a later milestone. */
class KeySathiImeService : InputMethodService() {
    private var caps = false
    private var symbols = false
    private var bengaliMode = false
    private var pendingRoman = ""
    private lateinit var transliterator: BanglaTransliterator
    private val ink = Color.rgb(24, 38, 32)
    private val page = Color.rgb(237, 241, 235)

    override fun onCreate() {
        super.onCreate()
        transliterator = BanglaTransliterator.load(this)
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
            setPadding(dp(5), 0, dp(5), dp(5))
        }
        val brand = TextView(this).apply {
            text = "✦  KeySathi AI"
            textSize = 13f
            setTextColor(ink)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
        }
        toolbar.addView(brand, LinearLayout.LayoutParams(0, dp(38), 1f))
        toolbar.addView(toolButton("Reply") { performAiAction("Reply") })
        toolbar.addView(toolButton("Rewrite") { performAiAction("Rewrite") })
        root.addView(toolbar)

        val rows = if (symbols) listOf("1234567890", "@#\$%&*-+", "()!?:;'")
        else listOf("qwertyuiop", "asdfghjkl", "⇧zxcvbnm⌫")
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
        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        val languageLabel = if (bengaliMode) "বাংলা" else "EN · BN"
        listOf("?123", "☻", languageLabel, "space", "↵").forEach { label ->
            val weight = when (label) {
                "space" -> 4f
                languageLabel -> 1.5f
                else -> 1f
            }
            bottom.addView(keyButton(label) {
                when (label) {
                    "?123" -> { symbols = !symbols; setInputView(onCreateInputView()) }
                    "space" -> { finishComposition(); currentInputConnection?.commitText(" ", 1) }
                    "↵" -> sendEnter()
                    languageLabel -> {
                        finishComposition()
                        bengaliMode = !bengaliMode
                        caps = false
                        setInputView(onCreateInputView())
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

    private fun performAiAction(action: String) {
        // Safe preview behavior: never transmit typed text until the hub integration
        // milestone adds explicit consent and the user has configured their app token.
        val before = currentInputConnection?.getTextBeforeCursor(500, 0)?.toString().orEmpty()
        if (before.isBlank()) {
            Toast.makeText(this, "Type a draft first, then try $action", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "$action AI · Hub setup coming next", Toast.LENGTH_SHORT).show()
    }

    private fun toolButton(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(ink)
        gravity = Gravity.CENTER
        background = rounded(Color.WHITE, 16)
        setPadding(dp(10), 0, dp(10), 0)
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
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
