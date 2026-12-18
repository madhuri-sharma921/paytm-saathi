package com.saathi.core

enum class Risk { LOW, MEDIUM, HIGH }

class ScamResult(
    val score: Int,
    val risk: Risk,
    val reasons: List<Msg>,
    val matched: List<String>,
    val actions: List<Msg>
)

private class Signal(
    val id: String,
    val weight: Int,
    val anyOf: List<String>,
    val alsoAnyOf: List<String>? = null,
    val unlessAny: List<String> = emptyList(),
    val why: Msg
)

/**
 * Scam Shield: explainable, on-device screening of a call transcript, SMS or WhatsApp text, in English,
 * Hindi and Hinglish. It reports and advises; it does NOT block calls or numbers.
 * Gig workers are targeted by fake-KYC calls, fake loan apps and "joining fee" job offers, so those are first-class signals.
 */
object ScamShield {
    const val HIGH_AT = 50
    const val MEDIUM_AT = 25
    const val HELPLINE = "1930"

    private val askVerbs = listOf(
        "share", "send", "tell", "give", "read out", "ask", "asks", "asking", "asked", "want", "wants", "need", "needs", "batao", "bata", "bhejo", "bhej", "dedo", "de do",
        "बताओ", "बताइए", "बताएं", "बता", "दो", "भेजो", "भेजें", "दीजिए", "दे दो", "बताना"
    )
    private val warnPhrases = listOf(
        "do not share", "don't share", "never share", "dont share", "never asks",
        "साझा न", "कभी साझा", "किसी को न बताएं"
    )

    private val signals = listOf(
        Signal("kyc", 55,
            listOf("kyc", "केवाईसी", "know your customer"),
            listOf("expire", "expired", "expiry", "block", "blocked", "suspend", "suspended", "band", "बंद", "ब्लॉक",
                "खत्म", "समाप्त", "update", "अपडेट", "pending", "लंबित"),
            why = Msg("Says your KYC will expire or your account will be blocked. This is the most common scam against wallet users.",
                "कहता है कि KYC खत्म होगा या खाता बंद होगा। वॉलेट यूज़र्स के साथ यही सबसे आम ठगी है।")),
        Signal("otp", 45,
            listOf("otp", "ओटीपी", "pin", "पिन", "cvv", "password", "पासवर्ड"),
            askVerbs, warnPhrases,
            why = Msg("Asks you to share an OTP, PIN or password. No real bank or Paytm agent will ever ask for these.",
                "OTP, पिन या पासवर्ड मांगता है। असली बैंक या Paytm का कोई एजेंट ये कभी नहीं मांगता।")),
        Signal("acctthreat", 30,
            listOf("account will be blocked", "account blocked", "account suspended", "account will be closed", "sim will be blocked",
                "खाता बंद", "खाता ब्लॉक", "खाता सस्पेंड"),
            why = Msg("Threatens to block or close your account unless you act now.",
                "अभी कदम न उठाने पर खाता बंद या ब्लॉक करने की धमकी देता है।")),
        Signal("remote", 50,
            listOf("anydesk", "teamviewer", "quicksupport", "screen share", "screen sharing", "apk", "install app",
                "download app", "एनीडेस्क", "ऐप डाउनलोड", "ऐप इंस्टॉल", "स्क्रीन शेयर"),
            why = Msg("Wants you to install an app or share your screen. That lets a stranger see your OTPs and empty your account.",
                "ऐप इंस्टॉल कराना या स्क्रीन शेयर कराना चाहता है। इससे अजनबी आपके OTP देख सकता है और खाता खाली कर सकता है।")),
        Signal("upfront", 40,
            listOf("processing fee", "registration fee", "advance fee", "fee in advance", "joining fee", "security deposit",
                "id card fee", "uniform fee", "pehle fee", "पहले फीस", "प्रोसेसिंग फीस", "जॉइनिंग फीस", "रजिस्ट्रेशन फीस"),
            why = Msg("Asks for money first (a fee or deposit) before giving a loan or a job. Real lenders and platforms deduct fees from the amount, they do not ask you to pay first.",
                "लोन या नौकरी देने से पहले पैसे (फीस या डिपॉज़िट) मांगता है। असली कंपनियां फीस रकम में से काटती हैं, पहले जमा नहीं करातीं।")),
        Signal("qr", 40,
            listOf("scan qr", "scan this qr", "qr scan", "collect request", "approve the request", "accept the request",
                "request accept", "क्यू आर", "कलेक्ट रिक्वेस्ट", "रिक्वेस्ट एक्सेप्ट"),
            why = Msg("Asks you to scan a QR or approve a request to 'receive' money. Receiving money never needs your PIN or a scan.",
                "पैसे 'लेने' के लिए QR स्कैन या रिक्वेस्ट मंज़ूर करने को कहता है। पैसे पाने के लिए कभी पिन या स्कैन नहीं लगता।")),
        Signal("prize", 35,
            listOf("lottery", "prize", "you won", "winner", "lucky draw", "inaam", "इनाम", "लॉटरी", "जीते", "जीता"),
            why = Msg("Promises a prize or lottery you never entered.",
                "ऐसा इनाम या लॉटरी बताता है जिसमें आपने हिस्सा ही नहीं लिया।")),
        Signal("loanapp", 25,
            listOf("instant loan", "loan approved", "pre-approved", "guaranteed loan", "no cibil", "bina cibil", "बिना सिबिल",
                "लोन अप्रूव्ड", "तुरंत लोन"),
            why = Msg("Pushes an 'instant, no-check' loan. These are often unregulated apps with very high charges.",
                "'तुरंत, बिना जांच' लोन का लालच देता है। ऐसे ऐप अक्सर बिना लाइसेंस के और बहुत महंगे होते हैं।")),
        Signal("impersonate", 20,
            listOf("calling from", "paytm officer", "paytm executive", "bank officer", "rbi", "customer care", "paytm se bol",
                "bank se bol", "पेटीएम से बोल", "बैंक से बोल", "अधिकारी", "कस्टमर केयर"),
            why = Msg("Claims to be from Paytm, a bank or the RBI. Anyone can say that on a call.",
                "खुद को Paytm, बैंक या RBI का बताता है। फोन पर कोई भी ऐसा कह सकता है।")),
        Signal("urgency", 15,
            listOf("urgent", "urgently", "immediately", "right now", "within 24 hours", "today only", "last chance",
                "abhi", "turant", "जल्दी", "तुरंत", "अभी", "फौरन"),
            why = Msg("Rushes you so you cannot think or ask someone.",
                "जल्दबाज़ी कराता है ताकि आप सोच या किसी से पूछ न सकें।")),
        Signal("secret", 15,
            listOf("don't tell anyone", "do not tell anyone", "keep it secret", "किसी को मत बताना", "किसी को न बताएं", "गोपनीय"),
            why = Msg("Tells you to keep it secret from family or friends.",
                "इसे परिवार या दोस्तों से छुपाने को कहता है।"))
    )

    private val trustedHosts = listOf("paytm.com", "paytm.in", "paytmbank.com")
    private val shorteners = listOf("bit.ly", "tinyurl.", "cutt.ly", "rb.gy", "shorturl", "t.me", "wa.me")

    private fun hostOf(token: String): String =
        token.removePrefix("https://").removePrefix("http://").substringBefore('/').substringBefore('?').lowercase()

    /** Any link whose host is not a Paytm domain counts as suspicious. Look-alikes like paytm-kyc.com fail this check. */
    private fun suspiciousLink(text: String): Boolean {
        val raw = text.lowercase().split(' ', '\n', '\t')
        for (t0 in raw) {
            val t = t0.trim(',', '.', ')', '(', '"', '\'')
            val isLink = t.startsWith("http") || t.startsWith("www.") || shorteners.any { t.contains(it) }
            if (!isLink) continue
            val h = hostOf(t)
            val trusted = trustedHosts.any { h == it || h.endsWith(".$it") }
            if (!trusted) return true
        }
        return false
    }

    fun analyze(text: String): ScamResult {
        val toks = tokens(text)
        var score = 0
        val reasons = mutableListOf<Msg>()
        val matched = mutableListOf<String>()
        for (s in signals) {
            if (!hasAny(text, toks, s.anyOf)) continue
            if (s.alsoAnyOf != null && !hasAny(text, toks, s.alsoAnyOf)) continue
            if (s.unlessAny.isNotEmpty() && hasAny(text, toks, s.unlessAny)) continue
            score += s.weight
            reasons.add(s.why)
            matched.add(s.id)
        }
        if (suspiciousLink(text)) {
            score += 25
            matched.add("link")
            reasons.add(Msg("Contains a link that is not an official Paytm address. Look-alike links steal logins and OTPs.",
                "ऐसा लिंक है जो Paytm का आधिकारिक पता नहीं है। नकली लिंक लॉगिन और OTP चुराते हैं।"))
        }
        if (score > 100) score = 100
        val risk = if (score >= HIGH_AT) Risk.HIGH else if (score >= MEDIUM_AT) Risk.MEDIUM else Risk.LOW

        val actions = mutableListOf<Msg>()
        actions.add(Msg("Never share an OTP, UPI PIN or card details with anyone, even someone who says they are from Paytm or a bank.",
            "OTP, UPI पिन या कार्ड की जानकारी किसी को न दें, चाहे वो खुद को Paytm या बैंक का बताए।"))
        if (risk != Risk.LOW) {
            actions.add(Msg("Do not click their links or install any app they send.",
                "उनके भेजे लिंक न खोलें और कोई ऐप इंस्टॉल न करें।"))
            actions.add(Msg("Report it here in one tap: I send it to Paytm's fraud team. You can also call the cyber-crime helpline $HELPLINE.",
                "यहीं एक टैप में रिपोर्ट करें: मैं इसे Paytm की फ्रॉड टीम को भेजूंगी। आप साइबर-क्राइम हेल्पलाइन $HELPLINE पर भी कॉल कर सकते हैं।"))
        } else {
            actions.add(Msg("I found no scam signs in this text, but if anything feels off, stop and ask me again.",
                "इस टेक्स्ट में ठगी के संकेत नहीं मिले, फिर भी कुछ अजीब लगे तो रुकें और मुझसे फिर पूछें।"))
        }
        return ScamResult(score, risk, reasons, matched, actions)
    }

    /** Sample messages for the demo. */
    val samples: List<Msg> = listOf(
        Msg("Someone says my KYC will expire. Is it real?", "कोई कह रहा है KYC खत्म हो जाएगा। क्या ये सच है?"),
        Msg("Dear partner your account will be blocked. Share OTP now and install AnyDesk to update. http://paytm-kyc-update.xyz/login",
            "प्रिय पार्टनर आपका खाता बंद हो जाएगा। अभी OTP बताओ और अपडेट के लिए AnyDesk इंस्टॉल करो। http://paytm-kyc-update.xyz/login"),
        Msg("Congratulations, you won a lucky draw! Pay a registration fee of 500 to claim your prize.",
            "बधाई हो, आपने लकी ड्रॉ जीता है! इनाम पाने के लिए 500 रुपये रजिस्ट्रेशन फीस दें।"),
        Msg("Your Paytm payout of 640 was credited. Do not share this OTP with anyone.",
            "आपका 640 रुपये का पेआउट आ गया है। इस OTP को किसी से साझा न करें।")
    )
}
