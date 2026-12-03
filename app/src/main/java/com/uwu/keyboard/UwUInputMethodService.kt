package com.uwu.keyboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.graphics.Color
import android.view.Gravity
import android.util.TypedValue

class UwUInputMethodService : InputMethodService() {

    private var uwuEnabled = true
    private var shiftOn = false
    private lateinit var uwuButton: Button

    private val prefs by lazy {
        getSharedPreferences("uwu_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate() {
        super.onCreate()
        uwuEnabled = prefs.getBoolean("uwu_enabled", true)
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1E1E"))
            setPadding(6, 10, 6, 10)
        }

        val toggleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }

        uwuButton = Button(this).apply {
            text = if (uwuEnabled) "UwU: ON  :3" else "UwU: OFF"
            setBackgroundColor(if (uwuEnabled) Color.parseColor("#FF69B4") else Color.parseColor("#555555"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                uwuEnabled = !uwuEnabled
                prefs.edit().putBoolean("uwu_enabled", uwuEnabled).apply()
                text = if (uwuEnabled) "UwU: ON  :3" else "UwU: OFF"
                setBackgroundColor(if (uwuEnabled) Color.parseColor("#FF69B4") else Color.parseColor("#555555"))
            }
        }
        toggleRow.addView(uwuButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        root.addView(toggleRow)

        val rows = listOf(
            listOf("1","2","3","4","5","6","7","8","9","0"),
            listOf("q","w","e","r","t","y","u","i","o","p"),
            listOf("a","s","d","f","g","h","j","k","l"),
            listOf("⇧","z","x","c","v","b","n","m","⌫"),
            listOf(" ",".","Enter")
        )

        for (rowKeys in rows) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            for (key in rowKeys) {
                val btn = Button(this).apply {
                    text = key
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    setBackgroundColor(Color.parseColor("#333333"))
                    setTextColor(Color.WHITE)
                    setPadding(0, 18, 0, 18)
                    setOnClickListener { handleKey(key) }
                }

                val weight = when (key) {
                    " " -> 5f
                    "Enter", "⇧", "⌫" -> 1.6f
                    else -> 1f
                }

                row.addView(btn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
                    setMargins(3, 3, 3, 3)
                })
            }
            root.addView(row)
        }

        return root
    }

    private fun handleKey(key: String) {
        val ic = currentInputConnection ?: return

        when (key) {
            "⌫" -> ic.deleteSurroundingText(1, 0)
            " " -> {
                ic.commitText(" ", 1)
                shiftOn = false
            }
            "Enter" -> ic.performEditorAction(EditorInfo.IME_ACTION_DONE)
            "⇧" -> shiftOn = !shiftOn
            else -> {
                var text = key
                if (shiftOn) {
                    text = text.uppercase()
                    shiftOn = false
                }
                if (uwuEnabled) {
                    text = transform(text)
                }
                ic.commitText(text, 1)
            }
        }
    }

    private fun transform(input: String): String {
        val sb = StringBuilder()
        for (c in input) {
            sb.append(
                when (c.lowercaseChar()) {
                    'l', 'r' -> if (c.isUpperCase()) 'W' else 'w'
                    'v' -> if (c.isUpperCase()) 'B' else 'b'
                    else -> c
                }
            )
        }
        return sb.toString()
    }
}
