package com.ridgecast.core.text

// Pasted text often has one of these in place of "-": hyphen, non-breaking hyphen, figure dash,
// en dash, em dash, minus sign
private const val DASHES = "\u2010\u2011\u2012\u2013\u2014\u2212"

// Pasted text often has one of these in place of a space: tab, line breaks, non-breaking space,
// thin space, line separator, narrow non-breaking space
private const val SPACES = "\t\n\r\u00A0\u2009\u2028\u202F"

internal val spaceRun = Regex(" +")

/** The text with any dash as "-" and any space as " ". The length does not change. */
internal fun plainText(text: String): String = text.map(::plainCharacter).joinToString("")

private fun plainCharacter(char: Char): Char = when (char) {
    in DASHES -> '-'
    in SPACES -> ' '
    else -> char
}

/** The first character not in [allowed], whole even when it takes two Chars, as an emoji does. */
internal fun firstCharacterNotIn(allowed: String, text: String): String? {
    val index = text.indexOfFirst { it !in allowed }
    return if (index == -1) null else String(Character.toChars(text.codePointAt(index)))
}
