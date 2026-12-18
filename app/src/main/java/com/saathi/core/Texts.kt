package com.saathi.core

/** All user-facing copy for the chat agent, in English and Hindi. Kept in one place so it is easy to review and localise. */
internal object T {
    fun hello(name: Msg, earned: Int, gap: Int): Msg =
        if (gap >= 100)
            Msg("Namaste ${name.en}! I am Saathi. I see you earned ${inr(earned)} this week, ${inr(gap)} less than usual. How can I help?",
                "नमस्ते ${name.hi}! मैं साथी हूं। इस हफ्ते आपकी कमाई ${inr(earned)} रही, सामान्य से ${inr(gap)} कम। मैं कैसे मदद करूं?")
        else
            Msg("Namaste ${name.en}! I am Saathi. You earned ${inr(earned)} this week, about your usual. How can I help?",
                "नमस्ते ${name.hi}! मैं साथी हूं। इस हफ्ते आपकी कमाई ${inr(earned)} रही, करीब सामान्य जितनी। मैं कैसे मदद करूं?")

    val menuAdvance = Msg("Need cash till payday", "तनख्वाह तक नकद चाहिए")
    val menuCover = Msg("Daily accident cover", "रोज़ का दुर्घटना बीमा")
    val menuSave = Msg("Auto-save", "ऑटो-सेव")
    val menuScam = Msg("Is this call safe?", "क्या ये कॉल सही है?")
    val menuGrievance = Msg("My payout is missing", "मेरा पेआउट नहीं आया")

    val youAdvance = Msg("I need cash till payday", "मुझे पेआउट तक पैसे चाहिए")
    val youCover = Msg("Tell me about accident cover", "दुर्घटना बीमा के बारे में बताओ")
    val youSave = Msg("Help me save a little", "थोड़ा बचाने में मदद करो")
    val youGrievance = Msg("My payout for Tuesday is missing", "मंगलवार का पेआउट नहीं आया")

    fun accept(p: Int) = Msg("Accept ${inr(p)}", "${inr(p)} लें")
    val maybeLater = Msg("Maybe later", "बाद में")
    val turnOnCover = Msg("Turn on cover", "बीमा चालू करें")
    val notNow = Msg("Not now", "अभी नहीं")
    val startSaving = Msg("Start saving", "बचत शुरू करें")
    val reportIt = Msg("Report to Paytm", "Paytm को रिपोर्ट करें")
    val okay = Msg("Okay", "ठीक है")
    val trackTicket = Msg("Track ticket", "टिकट देखें")
    val thanks = Msg("Thanks", "धन्यवाद")
    val later = Msg("No problem. I am here whenever you need me.", "कोई बात नहीं। जब चाहें, मैं यहीं हूं।")

    // ---- Advance ----
    fun advIntro(limit: Int, weeks: Int) = Msg(
        "Based on your last $weeks weeks of payouts (shared with your consent), I can offer a ${inr(limit)} advance.",
        "पिछले $weeks हफ्तों के पेआउट (आपकी सहमति से) देखकर मैं ${inr(limit)} का एडवांस दे सकती हूं।")
    val advTitle = Msg("Advance offer", "एडवांस ऑफर")
    fun advLines(q: Quote, o: Offer): List<Msg> = listOf(
        Msg("Amount ${inr(q.principal)} · fee ${inr(q.fee)} · repay ${inr(q.total)} over about ${q.tenorDays} days.",
            "राशि ${inr(q.principal)} · फीस ${inr(q.fee)} · वापसी ${inr(q.total)}, करीब ${q.tenorDays} दिन में।"),
        Msg("Cost shown upfront: ${fmt1(q.aprPct)}% a year (APR).",
            "खर्च पहले ही दिखाया: ${fmt1(q.aprPct)}% सालाना (APR)।"),
        Msg("Taken from payouts: ${inr(q.dailyDeduction)} a day at most, never more than ${q.sharePct}% of a day's payout (cap ${inr(q.dailyCap)}).",
            "पेआउट से कटौती: रोज़ अधिकतम ${inr(q.dailyDeduction)}, किसी दिन के पेआउट का ${q.sharePct}% से ज़्यादा नहीं (सीमा ${inr(q.dailyCap)})।"),
        Msg("Why this limit: your average weekly earning is ${inr(o.avgWeekly)} and you worked ${roundHalfUp(o.avgDays)} of 7 days.",
            "लिमिट क्यों: आपकी औसत साप्ताहिक कमाई ${inr(o.avgWeekly)} है और आपने 7 में से ${roundHalfUp(o.avgDays)} दिन काम किया।"),
        Msg("You can cancel within ${q.coolingDays} days with no fee.", "${q.coolingDays} दिन में बिना फीस रद्द कर सकते हैं।")
    )
    fun advDone(q: Quote, bank: String) = Msg(
        "Done. ${inr(q.principal)} is on its way to your bank account ($bank). Repayment starts from your next payout. I will remind you before each deduction.",
        "हो गया। ${inr(q.principal)} आपके बैंक खाते ($bank) में आ रहे हैं। कटौती से पहले मैं हर बार याद दिलाऊंगी।")
    fun advActive(rem: Int) = Msg(
        "You already have an advance running: ${inr(rem)} is still to repay. I will remind you before each deduction. Once it is cleared I can offer a new one.",
        "आपका एक एडवांस चल रहा है: ${inr(rem)} अभी चुकाना बाकी है। हर कटौती से पहले मैं याद दिलाऊंगी। चुकता होने पर नया एडवांस दे सकती हूं।")
    val advCancelled = Msg("Cancelled with no fee. The principal will be taken back from your next payout.",
        "रद्द हो गया, कोई फीस नहीं। मूल रकम अगले पेआउट से वापस ली जाएगी।")
    val advCancelClosed = Msg("The ${Underwriter.COOLING_DAYS}-day cancel window has ended. The advance continues as planned.",
        "${Underwriter.COOLING_DAYS} दिन की रद्द करने की अवधि खत्म हो चुकी है। एडवांस योजना के अनुसार चलेगा।")
    fun reminder(name: Msg, amt: Int, payout: Int, left: Int) = Msg(
        "${name.en}, ${inr(amt)} will be taken from today's ${inr(payout)} payout for your advance. ${inr(left)} will remain.",
        "${name.hi}, आज के ${inr(payout)} के पेआउट से आपके एडवांस के ${inr(amt)} कटेंगे। ${inr(left)} बाकी रहेंगे।")
    val advCleared = Msg("Your advance is fully repaid. Well done! You can ask for a new one anytime.",
        "आपका एडवांस पूरा चुक गया। शाबाश! जब चाहें नया एडवांस मांग सकते हैं।")

    // ---- Cover ----
    val coverIntro = Msg("Accident and hospital cover for ${inr(Cover.PREMIUM_PER_DAY)} a day, charged only on days you work.",
        "दुर्घटना और अस्पताल का बीमा सिर्फ ${inr(Cover.PREMIUM_PER_DAY)} रोज़, और केवल काम वाले दिन।")
    val coverTitle = Msg("Daily cover", "रोज़ का बीमा")
    fun coverLines(weekly: Int) = listOf(
        Msg("Accident: up to ₹2 lakh · Hospital: ${inr(Cover.HOSPITAL)} · No premium on days off.",
            "दुर्घटना: ₹2 लाख तक · अस्पताल: ${inr(Cover.HOSPITAL)} · छुट्टी के दिन कोई प्रीमियम नहीं।"),
        Msg("This week it would cost ${inr(weekly)}.", "इस हफ्ते का खर्च ${inr(weekly)}।"),
        Msg("Sold through an IRDAI-registered broker with an insurer partner (sample in this demo).",
            "IRDAI-पंजीकृत ब्रोकर और बीमा-साझेदार के ज़रिए (इस डेमो में नमूना)।")
    )
    val coverDone = Msg("Cover is on. You will get an SMS and a voice note with your policy.",
        "बीमा चालू है। आपको SMS और वॉइस नोट में पॉलिसी मिलेगी।")
    val coverAlready = Msg("Your daily cover is already on. I charge it only on days you work.",
        "आपका रोज़ का बीमा पहले से चालू है। मैं इसे सिर्फ काम वाले दिन काटती हूं।")
    val coverOff = Msg("Cover is off. No more premiums.", "बीमा बंद। अब कोई प्रीमियम नहीं कटेगा।")

    // ---- Savings ----
    fun saveIntro(amt: Int) = Msg(
        "Small steps help. I suggest saving ${Savings.RATE_PCT}% of every payout, about ${inr(amt)} this week. I will skip it on thin weeks.",
        "छोटी बचत बड़ी मदद है। हर पेआउट का ${Savings.RATE_PCT}%, यानी इस हफ्ते करीब ${inr(amt)}। कम कमाई वाले हफ्ते में मैं इसे छोड़ दूंगी।")
    val saveThinIntro = Msg(
        "This week looks thin, so I would not save now. If you start, I will begin from a normal week and skip thin ones.",
        "इस हफ्ते कमाई कम है, इसलिए अभी बचत नहीं करूंगी। शुरू करें तो मैं सामान्य हफ्ते से शुरू करूंगी और कम वाले हफ्ते छोड़ दूंगी।")
    val saveTitle = Msg("Rainy-day pot (phase 2 preview)", "बरसात का खाता (फेज़ 2 झलक)")
    val saveLines = listOf(
        Msg("${Savings.RATE_PCT}% of each payout → liquid fund. Withdraw any time, money arrives in 1 working day.",
            "हर पेआउट का ${Savings.RATE_PCT}% → लिक्विड फंड। कभी भी निकालें, पैसे 1 कार्य-दिवस में।")
    )
    val saveDone = Msg("Started. Your rainy-day pot will show on this screen after each payout.",
        "शुरू हो गया। हर पेआउट के बाद आपका खाता यहां दिखेगा।")
    val saveAlready = Msg("Auto-save is already on.", "ऑटो-सेव पहले से चालू है।")

    // ---- Scam ----
    val scamAskDetails = Msg("Tell me what they said, or paste the message, and I will check it for scam signs. Never share an OTP while we check.",
        "बताइए उन्होंने क्या कहा, या मैसेज यहां चिपकाइए, मैं ठगी के संकेत जांचूंगी। जांच के दौरान कोई OTP न बताएं।")
    fun scamHeadline(r: Risk) = when (r) {
        Risk.HIGH -> Msg("Please do not share any OTP, PIN or details. This looks like a scam.",
            "कृपया कोई OTP, पिन या जानकारी साझा न करें। ये ठगी जैसा लगता है।")
        Risk.MEDIUM -> Msg("Be careful. This has some scam signs. Do not share any OTP or details until you are sure.",
            "सावधान रहें। इसमें ठगी के कुछ संकेत हैं। पक्का होने तक कोई OTP या जानकारी साझा न करें।")
        Risk.LOW -> Msg("I did not find scam signs in this text.", "इस टेक्स्ट में मुझे ठगी के संकेत नहीं मिले।")
    }
    val scamTitle = Msg("Scam Shield", "स्कैम शील्ड")
    fun scamPatternLine(r: ScamResult) =
        if (r.matched.contains("kyc"))
            Msg("This looks like a known KYC scam pattern.", "ये जाना-पहचाना KYC ठगी का तरीका लगता है।")
        else null
    fun scamReported(id: String) = Msg(
        "Reported to Paytm's fraud team. Ticket $id created. A human agent will update you within 24 hours. You can also call the cyber-crime helpline ${ScamShield.HELPLINE}.",
        "Paytm की फ्रॉड टीम को रिपोर्ट हो गई। टिकट $id बना। 24 घंटे में इंसानी एजेंट आपको बताएगा। आप साइबर-क्राइम हेल्पलाइन ${ScamShield.HELPLINE} पर भी कॉल कर सकते हैं।")

    // ---- Grievance ----
    fun grSorry(amt: Int) = Msg(
        "I am sorry about that. I checked: the payout for Tuesday ${inr(amt)} is pending at the platform, not lost.",
        "माफ़ कीजिए। मैंने देखा: मंगलवार का ${inr(amt)} का पेआउट प्लेटफॉर्म पर लंबित है, खोया नहीं है।")
    fun grSorryDeduction(amt: Int) = Msg(
        "I am sorry about that. I have noted the deduction of ${inr(amt)} as wrong and sent it for review.",
        "माफ़ कीजिए। मैंने ${inr(amt)} की कटौती को गलत दर्ज करके जांच के लिए भेज दिया है।")
    val grTitle = Msg("Grievance ticket", "शिकायत टिकट")
    fun grLines(id: String) = listOf(
        Msg("Ticket $id opened. Promise: resolved in ${Grievances.SLA_HOURS} hours, with a human agent if the platform does not confirm.",
            "टिकट $id खुल गया। वादा: ${Grievances.SLA_HOURS} घंटे में समाधान, प्लेटफॉर्म न माने तो इंसानी एजेंट।"),
        Msg("I will message you here when it changes.", "बदलाव होने पर मैं यहीं संदेश दूंगी।")
    )
    val noTickets = Msg("You have no tickets yet.", "अभी आपका कोई टिकट नहीं है।")
    fun ticketUpdate(id: String, line: Msg) = Msg("Update on $id. ${line.en}", "$id का अपडेट। ${line.hi}")

    // ---- General ----
    val unknown = Msg(
        "I can help with cash till payday, daily accident cover, saving, checking a suspicious call, or a missing payout. Tap one below or tell me.",
        "मैं तनख्वाह तक नकद, रोज़ का दुर्घटना बीमा, बचत, संदिग्ध कॉल की जांच या पेआउट की शिकायत में मदद कर सकती हूं। नीचे चुनें या बोलें।")
    val consentOff = Msg("Data consent is off, so I cannot read your payouts. You can turn it on in the Money tab.",
        "डेटा सहमति बंद है, इसलिए मैं आपके पेआउट नहीं देख सकती। Money टैब में इसे चालू कर सकते हैं।")
    val slowOn = Msg("Slow week simulated. Watch how I go gentler: lower deductions, no auto-save.",
        "धीमा हफ्ता चालू। देखिए मैं कैसे नरम पड़ती हूं: कम कटौती, ऑटो-सेव बंद।")
    val slowOff = Msg("Back to a normal week.", "सामान्य हफ्ते पर वापस।")
}
