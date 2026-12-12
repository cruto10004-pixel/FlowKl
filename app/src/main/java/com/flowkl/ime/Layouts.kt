package com.flowkl.ime

/** Раскладки клавиатуры. Каждая строка — список символов для клавиш. */
object Layouts {

    enum class Lang { RU, EN }

    val ru = listOf(
        listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х"),
        listOf("ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э"),
        listOf("я", "ч", "с", "м", "и", "т", "ь", "б", "ю")
    )

    val en = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    /** Режим «?123»: цифры и символы. Одинаковы для обоих языков. */
    val symbols = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "₽", "&", "-", "+", "(", ")", "/", "*"),
        listOf("!", "?", "\"", "'", ":", ";", "%", "=")
    )

    fun rows(lang: Lang): List<List<String>> = if (lang == Lang.RU) ru else en
}
