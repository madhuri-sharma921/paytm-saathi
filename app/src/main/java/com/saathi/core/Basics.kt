package com.saathi.core

import kotlin.math.abs
import kotlin.math.roundToInt

/** Supported languages. Hindi is first-class, not an afterthought. */
enum class Lang(val tag: String) { EN("en-IN"), HI("hi-IN") }

/** A bilingual message. */
class Msg(val en: String, val hi: String) {
    fun get(l: Lang): String = if (l == Lang.HI) hi else en
}

/** Rupee formatting with Indian digit grouping: 1234567 -> ₹12,34,567 */
fun inr(n: Int): String = inr(n.toLong())

fun inr(n: Long): String {
    val neg = n < 0
    val s = abs(n).toString()
    val grouped = if (s.length <= 3) s else {
        val last3 = s.takeLast(3)
        var rest = s.dropLast(3)
        val parts = mutableListOf<String>()
        while (rest.length > 2) {
            parts.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) parts.add(0, rest)
        parts.joinToString(",") + "," + last3
    }
    return (if (neg) "-" else "") + "₹" + grouped
}

/** One decimal place, for non-negative numbers. */
fun fmt1(x: Double): String {
    val r = (x * 10).roundToInt()
    return "${r / 10}.${r % 10}"
}

fun roundHalfUp(x: Double): Int = kotlin.math.floor(x + 0.5).toInt()

/** True if the text contains Devanagari characters (used to auto-switch to Hindi on voice input). */
fun looksHindi(text: String): Boolean = text.any { it in '\u0900'..'\u097F' }

/**
 * Splits text into lowercase tokens. Whitespace and ASCII punctuation separate tokens.
 * We deliberately do NOT use isLetterOrDigit because Devanagari vowel signs are not "letters".
 */
internal fun tokens(text: String): List<String> {
    val seps = " \t\n\r.,;:!?()[]{}\"'<>/\\|-_=+*&^%$#@~`।॥?"
    val out = mutableListOf<String>()
    val sb = StringBuilder()
    for (ch in text.lowercase()) {
        if (ch in seps) {
            if (sb.isNotEmpty()) { out.add(sb.toString()); sb.clear() }
        } else sb.append(ch)
    }
    if (sb.isNotEmpty()) out.add(sb.toString())
    return out
}

/** Keyword match: whole-token for short keys, prefix for keys of 5+ chars, substring for phrases. */
internal fun hasKey(text: String, toks: List<String>, key: String): Boolean {
    val k = key.lowercase()
    if (k.contains(' ')) return text.lowercase().contains(k)
    return toks.any { it == k || (k.length >= 5 && it.startsWith(k)) }
}

internal fun hasAny(text: String, toks: List<String>, keys: List<String>): Boolean =
    keys.any { hasKey(text, toks, it) }

internal fun mean(xs: List<Int>): Double = if (xs.isEmpty()) 0.0 else xs.sum().toDouble() / xs.size

internal fun stddev(xs: List<Int>): Double {
    if (xs.size < 2) return 0.0
    val m = mean(xs)
    var s = 0.0
    for (x in xs) s += (x - m) * (x - m)
    return kotlin.math.sqrt(s / xs.size)
}
