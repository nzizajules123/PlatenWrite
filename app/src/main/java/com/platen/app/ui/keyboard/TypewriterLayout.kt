package com.platen.app.ui.keyboard

/**
 * Semantic actions emitted by the custom brass-rimmed typewriter keyboard.
 * Shared between the in-app writing screen and [com.platen.app.ime.PlatenInputMethodService].
 */
sealed interface KeyAction {
    data class Character(val text: String, val keyIndex: Int = 15) : KeyAction
    data object Space : KeyAction
    data object Backspace : KeyAction
    data object DeleteWord : KeyAction
    data class MoveCursor(val delta: Int) : KeyAction
    data object Return : KeyAction
    data object Modifier : KeyAction
    data object SwitchIme : KeyAction
}

enum class ShiftMode {
    OFF,
    ONCE,
    LOCKED,
}

enum class KeyboardLayer {
    LETTERS,
    SYMBOLS,
    EMOJI,
}

data class KeySpec(
    val primary: String,
    val shifted: String = primary.uppercase(),
    val subLabel: String? = null,
    val alternates: List<String> = emptyList(),
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    /** Horizontal basket index (0..32) used to pick which type-bar swings up. */
    val barIndex: Int = 16,
)

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    SPACE,
    RETURN,
    LAYER_TOGGLE,
    IME_SWITCH,
}

object TypewriterLayout {

    val numberRow = listOf(
        KeySpec("1", "!", "!", alternates = listOf("¹", "½", "⅓"), barIndex = 2),
        KeySpec("2", "@", "@", alternates = listOf("²", "⅔"), barIndex = 5),
        KeySpec("3", "#", "#", alternates = listOf("³", "¾"), barIndex = 8),
        KeySpec("4", "$", "$", alternates = listOf("€", "£", "¥"), barIndex = 11),
        KeySpec("5", "%", "%", alternates = listOf("‰"), barIndex = 14),
        KeySpec("6", "^", "^", barIndex = 17),
        KeySpec("7", "&", "&", alternates = listOf("§"), barIndex = 20),
        KeySpec("8", "*", "*", alternates = listOf("×", "•"), barIndex = 23),
        KeySpec("9", "(", "(", alternates = listOf("[", "{"), barIndex = 26),
        KeySpec("0", ")", ")", alternates = listOf("°", "]", "}"), barIndex = 29),
    )

    val qwertyRow1 = listOf(
        KeySpec("q", "Q", barIndex = 3),
        KeySpec("w", "W", barIndex = 6),
        KeySpec("e", "E", alternates = listOf("é", "è", "ê", "ë"), barIndex = 9),
        KeySpec("r", "R", barIndex = 12),
        KeySpec("t", "T", barIndex = 15),
        KeySpec("y", "Y", alternates = listOf("ÿ"), barIndex = 18),
        KeySpec("u", "U", alternates = listOf("ú", "ù", "û", "ü"), barIndex = 21),
        KeySpec("i", "I", alternates = listOf("í", "ì", "î", "ï"), barIndex = 24),
        KeySpec("o", "O", alternates = listOf("ó", "ò", "ô", "ö", "ø"), barIndex = 27),
        KeySpec("p", "P", barIndex = 30),
    )

    val qwertyRow2 = listOf(
        KeySpec("a", "A", alternates = listOf("á", "à", "â", "ä", "å", "æ"), barIndex = 4),
        KeySpec("s", "S", alternates = listOf("ß", "š"), barIndex = 7),
        KeySpec("d", "D", barIndex = 10),
        KeySpec("f", "F", barIndex = 13),
        KeySpec("g", "G", barIndex = 16),
        KeySpec("h", "H", barIndex = 19),
        KeySpec("j", "J", barIndex = 22),
        KeySpec("k", "K", barIndex = 25),
        KeySpec("l", "L", barIndex = 28),
        KeySpec("'", "\"", "\"", alternates = listOf("'", "\"", ";", ":"), barIndex = 31),
    )

    val qwertyRow3 = listOf(
        KeySpec("⇧", "⇧", type = KeyType.SHIFT, weight = 1.25f, barIndex = 1),
        KeySpec("z", "Z", barIndex = 5),
        KeySpec("x", "X", barIndex = 9),
        KeySpec("c", "C", alternates = listOf("ç", "ć"), barIndex = 12),
        KeySpec("v", "V", barIndex = 15),
        KeySpec("b", "B", barIndex = 18),
        KeySpec("n", "N", alternates = listOf("ñ"), barIndex = 21),
        KeySpec("m", "M", barIndex = 24),
        KeySpec(",", "?", "?", alternates = listOf("?", "!", ";", ":"), barIndex = 27),
        KeySpec(".", "!", "!", alternates = listOf("!", "?", "…", "—", "-", "/"), barIndex = 29),
        KeySpec("⌫", "⌫", type = KeyType.BACKSPACE, weight = 1.25f, barIndex = 31),
    )

    val symbolRow1 = listOf(
        KeySpec("-", "_", "_", barIndex = 3),
        KeySpec("/", "\\", "\\", barIndex = 6),
        KeySpec(":", ";", ";", barIndex = 9),
        KeySpec("(", "[", "[", barIndex = 12),
        KeySpec(")", "]", "]", barIndex = 15),
        KeySpec("$", "£", "£", barIndex = 18),
        KeySpec("&", "§", "§", barIndex = 21),
        KeySpec("@", "~", "~", barIndex = 24),
        KeySpec("\"", "«", "«", barIndex = 27),
        KeySpec("'", "»", "»", barIndex = 30),
    )

    val symbolRow2 = listOf(
        KeySpec("—", "–", "–", barIndex = 4),
        KeySpec("?", "¿", "¿", barIndex = 7),
        KeySpec("!", "¡", "¡", barIndex = 10),
        KeySpec("+", "=", "=", barIndex = 13),
        KeySpec("*", "×", "×", barIndex = 16),
        KeySpec("%", "‰", "‰", barIndex = 19),
        KeySpec("#", "№", "№", barIndex = 22),
        KeySpec("<", "{", "{", barIndex = 25),
        KeySpec(">", "}", "}", barIndex = 28),
        KeySpec("|", "`", "`", barIndex = 31),
    )

    val symbolRow3 = listOf(
        KeySpec("⇧", "⇧", type = KeyType.SHIFT, weight = 1.25f, barIndex = 1),
        KeySpec("€", "¢", "¢", barIndex = 5),
        KeySpec("©", "®", "®", barIndex = 9),
        KeySpec("™", "°", "°", barIndex = 12),
        KeySpec("•", "·", "·", barIndex = 15),
        KeySpec("…", "†", "†", barIndex = 18),
        KeySpec("^", "±", "±", barIndex = 21),
        KeySpec("_", "÷", "÷", barIndex = 24),
        KeySpec(",", ";", ";", barIndex = 27),
        KeySpec(".", ":", ":", barIndex = 29),
        KeySpec("⌫", "⌫", type = KeyType.BACKSPACE, weight = 1.25f, barIndex = 31),
    )

    val emojiCategories: List<Pair<String, List<String>>> = listOf(
        "SMILE" to listOf(
            "😀", "😃", "😄", "😁", "😅", "😂", "🤣", "😊",
            "😉", "😍", "🥰", "😘", "😎", "🤔", "🤗", "😌",
            "😔", "😢", "😭", "😤", "😡", "🤯", "😴", "🙏",
        ),
        "HANDS" to listOf(
            "👍", "👎", "👏", "🙌", "🤝", "✌️", "🤞", "👌",
            "👋", "🤙", "💪", "🫶", "✍️", "👀", "🔥", "✨",
            "💯", "🎉", "🎊", "🏆", "⭐", "🌟", "⚡", "☀️",
        ),
        "HEART" to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💔", "❤️‍🔥", "💕", "💞", "💓", "💗", "💖",
            "🌹", "🌷", "💐", "🍷", "☕", "🕯️", "🌙", "💌",
        ),
        "DESK" to listOf(
            "🖋️", "✒️", "📝", "📜", "📄", "📖", "📚", "✉️",
            "📮", "🕰️", "⏳", "🔑", "🧭", "🎩", "🕶️", "📷",
            "🎵", "🎶", "🎧", "📞", "💼", "✈️", "🚗", "🏠",
        ),
    )
}
