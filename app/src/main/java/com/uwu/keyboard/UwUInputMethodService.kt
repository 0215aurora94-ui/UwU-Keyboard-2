package com.uwu.keyboard

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.SuperscriptSpan
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import kotlin.random.Random

class UwUInputMethodService : InputMethodService() {

    private var uwuEnabled = true
    private var shiftOn = false
    private var capsLock = false
    private var mode = "ABC" // "ABC", "SYM", "EMOJI"
    private var currentSentence = StringBuilder()

    private lateinit var rootLayout: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var uwuButton: Button

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var isDeleting = false
    private val deleteRunnable = object : Runnable {
        override fun run() {
            if (isDeleting) {
                deleteOneChar()
                repeatHandler.postDelayed(this, 50)
            }
        }
    }

    private val prefs by lazy {
        getSharedPreferences("uwu_prefs", Context.MODE_PRIVATE)
    }

    private val topRowNumbers = mapOf(
        "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
        "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0"
    )

    private val ignoreWords = setOf(
        "lmao", "lmfao", "rofl", "ngl", "tbh", "fr", "frfr", "imo", "irl", "idk", "idc",
        "brb", "gtg", "omg", "wtf", "wth", "bro", "bruh", "rn", "afk", "gg", "wp", "np",
        "ty", "tysm", "yw", "smh", "fyi", "btw", "nvm", "ik", "ikr", "ily", "rip",
        "sus", "bet", "cap", "yo", "mb", "fym", "sybau", "icl", "pmo", "ok", "okay",
        "lua", "luau", "roblox", "robux", "script", "local", "discord", "youtube", "google"
    )

    private val customWordMap = mapOf(
        "look" to "wook", "looks" to "wooks", "looked" to "wooked", "looking" to "wooking",
        "work" to "wokk", "works" to "wokks", "worked" to "wokked", "working" to "wokking",
        "right" to "wite", "alright" to "awwite", "light" to "wight",
        "the" to "da", "this" to "dis", "that" to "dat", "these" to "dese", "those" to "dose",
        "there" to "dere", "their" to "deir", "they" to "dey", "them" to "dem",
        "with" to "wif", "without" to "widout", "nothing" to "nuffin", "something" to "sumfin",
        "everything" to "ebewyfin", "together" to "togedda",
        "hello" to "hewwo", "hi" to "hai", "bye" to "bai", "please" to "pwease",
        "sorry" to "sowwi", "love" to "wuv", "cute" to "kyoot", "cutie" to "kyootie",
        "boy" to "boi", "boys" to "bois", "femboy" to "femboi", "friend" to "fwiend",
        "friends" to "fwiends", "bestie" to "besti", "little" to "wittwe", "small" to "smol",
        "sleepy" to "eepy", "tired" to "eepy", "angry" to "angy", "mad" to "angy",
        "what" to "wut", "yes" to "yus", "yeah" to "yuh", "no" to "nu", "now" to "nao",
        "have" to "hab", "give" to "gib", "for" to "fow", "more" to "moar",
        "very" to "vewi", "really" to "weawwi", "actually" to "actuawwi", "every" to "ebewi"
    )

    override fun onCreate() {
        super.onCreate()
        uwuEnabled = prefs.getBoolean("uwu_enabled", true)
    }

    override fun onCreateInputView(): View {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // Exact Material You Gboard light lavender-white background
            setBackgroundColor(Color.parseColor("#EFF1F8"))
            // Lifted bottom padding so bottom row sits at Gboard's exact screen height
            setPadding(dp(4), dp(6), dp(4), dp(42))
        }

        // Clean Gboard-style Top Utility Strip
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(8))
        }

        uwuButton = Button(this).apply {
            text = if (uwuEnabled) "UwU: ON :3" else "UwU: OFF"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            background = makePillBg(if (uwuEnabled) "#D3E3FD" else "#E1E4EE")
            setTextColor(Color.parseColor("#1F1F1F"))
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                uwuEnabled = !uwuEnabled
                prefs.edit().putBoolean("uwu_enabled", uwuEnabled).apply()
                text = if (uwuEnabled) "UwU: ON :3" else "UwU: OFF"
                background = makePillBg(if (uwuEnabled) "#D3E3FD" else "#E1E4EE")
            }
        }
        topBar.addView(uwuButton, LinearLayout.LayoutParams(0, dp(34), 1.65f).apply {
            setMargins(dp(2), 0, dp(4), 0)
        })

        val quickFaces = listOf(":3", "UwU", "T_T", "<3", ">w<")
        for (face in quickFaces) {
            val fBtn = Button(this).apply {
                text = face
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                isAllCaps = false
                background = makePillBg("#E4E7F1")
                setTextColor(Color.parseColor("#3C4043"))
                setPadding(0, 0, 0, 0)
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    currentInputConnection?.commitText(face, 1)
                    currentSentence.append(face)
                }
            }
            topBar.addView(fBtn, LinearLayout.LayoutParams(0, dp(34), 1.0f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
        }

        rootLayout.addView(topBar)

        keysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        rootLayout.addView(keysContainer)

        renderKeys()
        return rootLayout
    }

    private fun renderKeys() {
        keysContainer.removeAllViews()

        val rows = when (mode) {
            "SYM" -> listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
                listOf("* ", "\"", "'", ":", ";", "!", "?", "~", "DEL"),
                listOf("ABC", ",", "EMOJI", "SPACE", ".", "ENTER")
            )
            "EMOJI" -> listOf(
                listOf(":3", "UwU", "OwO", ">w<", "^w^", ":D", ":P", "x3"),
                listOf(":c", ":(", "T_T", ";-;", "QwQ", "TwT", ";w;", ">.<"),
                listOf("<3", "o.O", "O_o", "._.", "'-'", ">///<", "zzZ", "DEL"),
                listOf("ABC", ",", "SPACE", ".", "ENTER")
            )
            else -> listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"),
                listOf("?123", ",", "EMOJI", "SPACE", ".", "ENTER")
            )
        }

        for ((rowIndex, rowKeys) in rows.withIndex()) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            // Gboard's exact 9-key middle row side inset
            if (mode == "ABC" && rowIndex == 1) {
                rowLayout.setPadding(dp(16), 0, dp(16), 0)
            }

            for (rawKey in rowKeys) {
                val key = rawKey.trim()
                val isActionKey = key in listOf("SHIFT", "DEL", "?123", "ABC", "EMOJI")

                // Exact Material You Gboard light palette
                val btnBg = when {
                    key == "ENTER" -> makePillBg("#C2E7FF")
                    key == "SHIFT" && (shiftOn || capsLock) -> makeKeyBg("#C2E7FF")
                    isActionKey -> makeKeyBg("#DCE1EE")
                    key == "SPACE" -> makeKeyBg("#FFFFFF")
                    else -> makeKeyBg("#FFFFFF")
                }

                val txtColor = when {
                    key == "ENTER" -> "#001D35"
                    isActionKey -> "#1F1F1F"
                    else -> "#1F1F1F"
                }

                val btn = Button(this).apply {
                    isAllCaps = false
                    background = btnBg
                    setTextColor(Color.parseColor(txtColor))
                    setPadding(0, 0, 0, 0)
                    stateListAnimator = null // Flat crisp Material You elevation like Gboard
                }

                // Format label (with tiny superscript number hints on top row just like Gboard!)
                if (mode == "ABC" && rowIndex == 0 && topRowNumbers.containsKey(key)) {
                    val letter = if (shiftOn || capsLock) key.uppercase() else key
                    val num = topRowNumbers[key]!!
                    val spannable = SpannableString("$letter$num").apply {
                        setSpan(SuperscriptSpan(), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        setSpan(RelativeSizeSpan(0.55f), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        setSpan(ForegroundColorSpan(Color.parseColor("#6E7480")), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    btn.text = spannable
                    btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                } else {
                    btn.text = when (key) {
                        "SHIFT" -> if (capsLock) "⇪" else "⇧"
                        "DEL" -> "⌫"
                        "EMOJI" -> "☺"
                        "SPACE" -> ""
                        "ENTER" -> "↵"
                        else -> if ((shiftOn || capsLock) && mode == "ABC" && key.length == 1 && key[0].isLetter()) key.uppercase() else key
                    }
                    btn.setTextSize(
                        TypedValue.COMPLEX_UNIT_SP,
                        when (key) {
                            "?123", "ABC" -> 14f
                            "EMOJI", "SHIFT", "DEL", "ENTER" -> 19f
                            else -> if (mode == "EMOJI") 15f else 20f
                        }
                    )
                }

                // Hold-to-delete on Backspace
                if (key == "DEL") {
                    btn.setOnTouchListener { v, event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                deleteOneChar()
                                isDeleting = true
                                repeatHandler.postDelayed(deleteRunnable, 340)
                                true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                isDeleting = false
                                repeatHandler.removeCallbacks(deleteRunnable)
                                true
                            }
                            else -> false
                        }
                    }
                } else {
                    btn.setOnClickListener {
                        it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        handleKey(key)
                    }

                    // Long-press top row letters to type numbers 1-0 just like Gboard!
                    if (mode == "ABC" && rowIndex == 0 && topRowNumbers.containsKey(key)) {
                        btn.setOnLongClickListener {
                            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            val num = topRowNumbers[key]!!
                            currentInputConnection?.commitText(num, 1)
                            currentSentence.append(num)
                            true
                        }
                    }
                }

                // Gboard's exact bottom row & key weights
                val weight = when {
                    mode == "EMOJI" && key == "SPACE" -> 3.8f
                    mode == "EMOJI" && key in listOf("ABC", "ENTER") -> 1.4f
                    key == "SPACE" -> 3.8f
                    key in listOf("SHIFT", "DEL") -> 1.45f
                    key in listOf("?123", "ABC", "ENTER") -> 1.35f
                    key in listOf(",", ".", "EMOJI") -> 0.95f
                    else -> 1.0f
                }

                val params = LinearLayout.LayoutParams(0, dp(48), weight).apply {
                    setMargins(dp(2), dp(3), dp(2), dp(3))
                }
                rowLayout.addView(btn, params)
            }
            keysContainer.addView(rowLayout)
        }
    }

    private fun handleKey(key: String) {
        val ic = currentInputConnection ?: return

        when (key) {
            "SHIFT" -> {
                if (shiftOn) {
                    capsLock = true
                    shiftOn = false
                } else if (capsLock) {
                    capsLock = false
                } else {
                    shiftOn = true
                }
                renderKeys()
            }
            "?123" -> {
                mode = "SYM"
                shiftOn = false
                capsLock = false
                renderKeys()
            }
            "ABC" -> {
                mode = "ABC"
                renderKeys()
            }
            "EMOJI" -> {
                mode = if (mode == "EMOJI") "ABC" else "EMOJI"
                renderKeys()
            }
            "SPACE" -> {
                transformLastWordBeforeCursor()
                ic.commitText(" ", 1)
                currentSentence.append(" ")
            }
            "ENTER" -> {
                transformLastWordBeforeCursor()
                if (uwuEnabled && currentSentence.length >= 3 && Random.nextInt(100) < 40) {
                    val face = detectMoodFace(currentSentence.toString())
                    if (face.isNotEmpty()) {
                        ic.commitText(" $face", 1)
                    }
                }
                currentSentence.clear()
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
            else -> {
                var out = if ((shiftOn || capsLock) && mode == "ABC" && key.length == 1 && key[0].isLetter()) key.uppercase() else key
                if (uwuEnabled && mode == "ABC" && out.length == 1) {
                    out = when (out) {
                        "l" -> "w"
                        "L" -> "W"
                        "r" -> "w"
                        "R" -> "W"
                        "v" -> "b"
                        "V" -> "B"
                        else -> out
                    }
                }
                ic.commitText(out, 1)
                currentSentence.append(out)

                if (shiftOn && !capsLock) {
                    shiftOn = false
                    renderKeys()
                }
            }
        }
    }

    private fun deleteOneChar() {
        currentInputConnection?.deleteSurroundingText(1, 0)
        if (currentSentence.isNotEmpty()) {
            currentSentence.deleteCharAt(currentSentence.length - 1)
        }
    }

    private fun transformLastWordBeforeCursor() {
        if (!uwuEnabled) return
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(32, 0)?.toString() ?: return
        val match = Regex("([a-zA-Z']+)$").find(before) ?: return
        val word = match.groupValues[1]
        val lower = word.lowercase()

        val fixedSlang = when (lower) {
            "bwo" -> "bro"
            "bwuh" -> "bruh"
            "ngw" -> "ngl"
            "wmao" -> "lmao"
            "wip" -> "rip"
            "nbm" -> "nvm"
            "wua" -> "lua"
            "wuau" -> "luau"
            "wobwox" -> "roblox"
            else -> null
        }

        val replacement = fixedSlang
            ?: if (ignoreWords.contains(lower)) word
            else customWordMap[lower]
            ?: applyPhoneticRules(lower)

        val cased = applyOriginalCase(word, replacement)
        if (cased != word) {
            ic.deleteSurroundingText(word.length, 0)
            ic.commitText(cased, 1)
        }
    }

    private fun applyPhoneticRules(lower: String): String {
        var res = lower
        if (res.endsWith("th")) res = res.dropLast(2) + "f"
        res = res.replace("th", "d")
        if (res.length > 3 && res.endsWith("y")) {
            res = res.dropLast(1) + "i"
        }
        return res
    }

    private fun applyOriginalCase(original: String, target: String): String {
        if (original.length > 1 && original == original.uppercase()) return target.uppercase()
        if (original.first().isUpperCase()) return target.replaceFirstChar { it.uppercase() }
        return target.lowercase()
    }

    private fun detectMoodFace(sentence: String): String {
        val s = sentence.lowercase()
        val sad = listOf(":c", ":(", "T_T", ";-;", "QwQ", "TwT")
        val love = listOf("<3", ":3", "UwU", ">w<", "x3")
        val confused = listOf("o.O", "O_o", "._.", "OwO?")
        val playful = listOf(":3", "^w^", "UwU", ">w<", ":P", "OwO")

        return when {
            Regex("\\b(sob|sowwi|sorry|sad|bad|cwy|cry|huwt|hurt|died|wip|rip|miss|hate|ugh|sick|bwoke|wost|faiw|mad|angy|smh|oof|damn|hell|shit|fuck|bwuh|bruh|fah+)\\b").containsMatchIn(s) -> sad.random()
            Regex("\\b(wuv|love|kyoot|cute|adowabwe|sweet|hug|thanks|dank|ty|tysm|besti|bestie|iwy)\\b").containsMatchIn(s) -> love.random()
            s.contains("?") || Regex("\\b(wut|what|why|hao|how|huh|weiwd|idk)\\b").containsMatchIn(s) -> confused.random()
            s.split(" ").size >= 3 -> playful.random()
            else -> ""
        }
    }

    private fun makeKeyBg(hexColor: String): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.parseColor(hexColor))
        }
    }

    private fun makePillBg(hexColor: String): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(24).toFloat()
            setColor(Color.parseColor(hexColor))
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        currentSentence.clear()
    }
}
