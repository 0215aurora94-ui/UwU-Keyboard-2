package com.uwu.keyboard

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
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
    private var symbolsMode = false
    private var currentSentence = StringBuilder()

    private lateinit var rootLayout: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var uwuButton: Button
    private val letterButtons = mutableListOf<Button>()

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var isDeleting = false
    private val deleteRunnable = object : Runnable {
        override fun run() {
            if (isDeleting) {
                deleteOneChar()
                repeatHandler.postDelayed(this, 55)
            }
        }
    }

    private val prefs by lazy {
        getSharedPreferences("uwu_prefs", Context.MODE_PRIVATE)
    }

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
            setBackgroundColor(Color.parseColor("#181825"))
            // Extra bottom padding (46dp) lifts the bottom row safely above Android's hide-keyboard arrow!
            setPadding(dp(4), dp(8), dp(4), dp(46))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(8))
        }

        uwuButton = Button(this).apply {
            text = if (uwuEnabled) "UwU: ON :3" else "UwU: OFF"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            isAllCaps = false
            background = makeKeyBg(if (uwuEnabled) "#F5C2E7" else "#313244")
            setTextColor(if (uwuEnabled) Color.parseColor("#11111B") else Color.WHITE)
            setPadding(dp(10), 0, dp(10), 0)
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                uwuEnabled = !uwuEnabled
                prefs.edit().putBoolean("uwu_enabled", uwuEnabled).apply()
                text = if (uwuEnabled) "UwU: ON :3" else "UwU: OFF"
                background = makeKeyBg(if (uwuEnabled) "#F5C2E7" else "#313244")
                setTextColor(if (uwuEnabled) Color.parseColor("#11111B") else Color.WHITE)
            }
        }
        topBar.addView(uwuButton, LinearLayout.LayoutParams(0, dp(38), 1.6f).apply {
            setMargins(dp(2), 0, dp(3), 0)
        })

        val quickFaces = listOf(":3", "UwU", "T_T", "<3", ">w<")
        for (face in quickFaces) {
            val fBtn = Button(this).apply {
                text = face
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                isAllCaps = false
                background = makeKeyBg("#262637")
                setTextColor(Color.parseColor("#CDD6F4"))
                setPadding(0, 0, 0, 0)
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    currentInputConnection?.commitText(face, 1)
                    currentSentence.append(face)
                }
            }
            topBar.addView(fBtn, LinearLayout.LayoutParams(0, dp(38), 1.0f).apply {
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
        letterButtons.clear()

        val rows = if (!symbolsMode) {
            listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"),
                listOf("?123", ",", "SPACE", ".", "ENTER")
            )
        } else {
            listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
                listOf("*", "\"", "'", ":", ";", "!", "?", "~", "DEL"),
                listOf("ABC", ",", "SPACE", ".", "ENTER")
            )
        }

        for ((rowIndex, rowKeys) in rows.withIndex()) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            if (!symbolsMode && rowIndex == 1) {
                rowLayout.setPadding(dp(14), 0, dp(14), 0)
            }

            for (key in rowKeys) {
                val isActionKey = key in listOf("SHIFT", "DEL", "?123", "ABC", "ENTER")
                val btnColor = when {
                    key == "ENTER" -> "#89B4FA"
                    key == "SHIFT" && shiftOn -> "#F5C2E7"
                    isActionKey -> "#313244"
                    else -> "#45475A"
                }
                val txtColor = when {
                    key == "ENTER" || (key == "SHIFT" && shiftOn) -> "#11111B"
                    else -> "#FFFFFF"
                }

                val btn = Button(this).apply {
                    text = when (key) {
                        "SHIFT" -> "⇧"
                        "DEL" -> "⌫"
                        "SPACE" -> "space"
                        "ENTER" -> "↵"
                        else -> if (shiftOn && key.length == 1 && key[0].isLetter()) key.uppercase() else key
                    }
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (key.length > 1 && key != "?123" && key != "ABC") 18f else 18f)
                    isAllCaps = false
                    background = makeKeyBg(btnColor)
                    setTextColor(Color.parseColor(txtColor))
                    setPadding(0, 0, 0, 0)
                }

                if (key == "DEL") {
                    btn.setOnTouchListener { v, event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                deleteOneChar()
                                isDeleting = true
                                repeatHandler.postDelayed(deleteRunnable, 350)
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
                }

                if (!symbolsMode && key.length == 1 && key[0].isLetter()) {
                    letterButtons.add(btn)
                }

                val weight = when (key) {
                    "SPACE" -> 4.2f
                    "SHIFT", "DEL" -> 1.45f
                    "?123", "ABC", "ENTER" -> 1.35f
                    else -> 1.0f
                }

                // Increased key height to 50dp for easier, Gboard-like thumb accuracy
                val params = LinearLayout.LayoutParams(0, dp(50), weight).apply {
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
                shiftOn = !shiftOn
                renderKeys()
            }
            "?123", "ABC" -> {
                symbolsMode = !symbolsMode
                shiftOn = false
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
                var out = if (shiftOn && key.length == 1 && key[0].isLetter()) key.uppercase() else key
                if (uwuEnabled && out.length == 1) {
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

                if (shiftOn) {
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
            cornerRadius = dp(7).toFloat()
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
