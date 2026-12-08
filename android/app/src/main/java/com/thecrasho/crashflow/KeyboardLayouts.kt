package com.thecrasho.crashflow

/** English + Myanmar Unicode phone layouts for Crash Flow IME. */
object KeyboardLayouts {
    enum class Lang { ENGLISH, MYANMAR }

    val englishPrimary = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m"),
    )

    val englishSymbols = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\""),
        listOf(".", ",", "?", "!", "'", "#", "%", "+", "=", "_"),
    )

    /** Common Myanmar Unicode smartphone layout (consonants + vowels/medials). */
    val myanmarPrimary = listOf(
        listOf("ဆ", "တ", "န", "မ", "အ", "ပ", "က", "င", "စ", "ည"),
        listOf("ေ", "ျ", "ိ", "်", "ါ", "့", "ြ", "ု", "ူ", "ွ"),
        listOf("ဖ", "ထ", "ခ", "လ", "ဘ", "ယ", "သ", "ဝ", "ဟ"),
    )

    /** Shift layer: rarer consonants, kinzi/virama, independent vowels, stacked marks. */
    val myanmarShift = listOf(
        listOf("ဇ", "ဌ", "ဃ", "ဠ", "ဥ", "ဦ", "ဧ", "ဤ", "ဉ", "ဈ"),
        listOf("္", "ံ", "ဲ", "ှု", "ှူ", "ှိ", "ှီ", "ှ", "ဲံ", "ါ်"),
        listOf("ဍ", "ဎ", "ဏ", "ဠ", "ဗ", "ဌ", "ၐ", "ၑ", "ဩ"),
    )

    val myanmarSymbols = listOf(
        listOf("၁", "၂", "၃", "၄", "၅", "၆", "၇", "၈", "၉", "၀"),
        listOf("၊", "။", "(", ")", "/", "-", ":", ";", "@", "\""),
        listOf("!", "?", "'", "#", "%", "+", "=", "_", "*", "…"),
    )

    fun englishLetter(c: String, shift: Boolean): String =
        if (shift) c.uppercase() else c
}
