package org.fcitx.fcitx5.android.input.keyboard

/** Pinyin layout is independent of language/engine selection. */
internal object KeyboardLayoutPolicy {
    const val PINYIN = "pinyin"
    const val ENGLISH = "keyboard-us"

    fun textLayout(engine: String, language: String, chineseNineKey: Boolean): String? {
        val lang = language.lowercase()
        return when {
            engine == PINYIN -> if (chineseNineKey) T9Keyboard.Name else TextKeyboard.Name
            engine == ENGLISH || lang == "en" || lang.startsWith("en_") || lang.startsWith("en-") -> TextKeyboard.Name
            lang == "zh" || lang.startsWith("zh_") || lang.startsWith("zh-") -> TextKeyboard.Name
            else -> null
        }
    }

    fun oppositeEngine(engine: String): String? = when (engine) {
        PINYIN -> ENGLISH
        ENGLISH -> PINYIN
        else -> null
    }
}
