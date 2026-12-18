package com.saathi.core

enum class Intent { ADVANCE, COVER, SAVE, SCAM, GRIEVANCE, STATUS, TRACK, YES, NO, UNKNOWN }

/**
 * Tiny on-device intent matcher for English, Hindi (Devanagari) and Hinglish.
 * Speech recognition turns voice into text; this turns text into an action. It is deliberately simple and
 * inspectable, and can be swapped for an LLM or Bhashini NLU behind the same function.
 */
object Intents {
    private val yes = listOf("yes", "yeah", "yep", "ok", "okay", "accept", "sure", "confirm", "haan", "han", "ha", "theek", "thik",
        "हां", "हाँ", "ठीक", "जी", "ज़रूर", "चालू", "शुरू", "लो", "लें")
    private val no = listOf("no", "nope", "later", "not", "nahi", "nahin", "nai", "baad", "cancel", "skip", "thanks", "thank",
        "नहीं", "नही", "बाद", "अभी नहीं", "रहने", "धन्यवाद", "शुक्रिया")

    private val advance = listOf("advance", "cash", "loan", "udhar", "paise", "paisa", "payday", "salary", "karz",
        "पैसे", "पैसा", "उधार", "कर्ज", "एडवांस", "तनख्वाह", "तनखा", "नकद", "लोन", "सैलरी")
    private val cover = listOf("insurance", "cover", "accident", "bima", "hospital", "bimar",
        "बीमा", "दुर्घटना", "एक्सीडेंट", "अस्पताल", "इंश्योरेंस", "कवर")
    private val save = listOf("save", "saving", "savings", "bachat", "bachana", "बचत", "बचाने", "बचाना", "जमा", "सेव")
    private val scamWords = listOf("scam", "fraud", "fake", "safe", "thag", "dhoka", "phishing", "suspicious",
        "ठग", "ठगी", "धोखा", "सुरक्षित", "फ्रॉड", "नकली", "संदिग्ध")
    private val payoutWords = listOf("payout", "payment", "salary", "पेआउट", "भुगतान", "पेमेंट")
    private val problemWords = listOf("missing", "not", "nahi", "nahin", "late", "pending", "deducted", "deduction", "wrong", "gayab",
        "नहीं", "नही", "गायब", "लंबित", "कटा", "कटौती", "गलत", "देरी", "आया")
    private val complaint = listOf("complaint", "complain", "grievance", "shikayat", "शिकायत", "समस्या")
    private val status = listOf("status", "balance", "owe", "remaining", "baaki", "baki", "बाकी", "बकाया", "कितना")
    private val track = listOf("track", "ticket", "टिकट", "ट्रैक")

    fun classify(text: String, hasPending: Boolean): Intent {
        val toks = tokens(text)
        if (toks.isEmpty()) return Intent.UNKNOWN

        // Short answers to a pending question
        if (hasPending && toks.size <= 4) {
            val n = hasAny(text, toks, no)
            val y = hasAny(text, toks, yes)
            if (n && !y) return Intent.NO
            if (y && !n) return Intent.YES
        }

        // Anything that already looks like a scam text wins: safety first.
        if (ScamShield.analyze(text).score >= ScamShield.MEDIUM_AT) return Intent.SCAM

        var gr = 0
        if (hasAny(text, toks, payoutWords) && hasAny(text, toks, problemWords)) gr += 2
        if (hasAny(text, toks, complaint)) gr += 2
        val tr = if (hasAny(text, toks, track)) 2 else 0

        val scores = listOf(
            Intent.GRIEVANCE to gr,
            Intent.TRACK to tr,
            Intent.SCAM to (if (hasAny(text, toks, scamWords)) 2 else 0),
            Intent.COVER to toks.count { hasAny(text, listOf(it), cover) } ,
            Intent.SAVE to toks.count { hasAny(text, listOf(it), save) },
            Intent.ADVANCE to toks.count { hasAny(text, listOf(it), advance) },
            Intent.STATUS to (if (hasAny(text, toks, status)) 1 else 0)
        )
        val best = scores.maxByOrNull { it.second }
        if (best == null || best.second == 0) {
            if (hasPending && toks.size <= 4) {
                if (hasAny(text, toks, yes)) return Intent.YES
                if (hasAny(text, toks, no)) return Intent.NO
            }
            return Intent.UNKNOWN
        }
        return best.first
    }
}
