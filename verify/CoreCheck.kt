import com.saathi.core.*

var fails = 0
fun check(name: String, ok: Boolean, detail: String = "") {
    println((if (ok) "PASS " else "FAIL ") + name + (if (detail.isNotEmpty()) "  [$detail]" else ""))
    if (!ok) fails++
}

fun main() {
    // formatting
    check("inr grouping", inr(1234567) == "₹12,34,567" && inr(3000) == "₹3,000" && inr(45) == "₹45" && inr(200000) == "₹2,00,000")

    // underwriting matches the pitch demo
    val w = Sample.worker
    val o = Underwriter.assess(w.history, DataSource.PAYOUT_FEED, true)
    check("limit 3000", o.eligible && o.limit == 3000, "limit=${o.limit} avg=${o.avgWeekly} days=${o.avgDays} var=${o.variationPct}%")
    check("avg weekly 5100", o.avgWeekly == 5100)
    val q = Underwriter.quote(3000, o.avgDays)
    check("fee 45 total 3045", q.fee == 45 && q.total == 3045, "fee=${q.fee} total=${q.total}")
    check("APR about 39%", q.aprPct in 39.0..39.3, "apr=${fmt1(q.aprPct)}")
    check("daily deduction 254", q.dailyDeduction == 254 && q.plannedDeductions == 12, "daily=${q.dailyDeduction} n=${q.plannedDeductions}")
    check("no consent -> ineligible", !Underwriter.assess(w.history, DataSource.PAYOUT_FEED, false).eligible)
    check("bank-statement source lowers limit", Underwriter.assess(w.history, DataSource.ACCOUNT_AGGREGATOR, true).limit == 1500,
        "limit=${Underwriter.assess(w.history, DataSource.ACCOUNT_AGGREGATOR, true).limit}")
    check("too little history", !Underwriter.assess(w.history.take(4), DataSource.PAYOUT_FEED, true).eligible)
    val volatile = listOf(9000, 1000, 8000, 500, 7000, 1500, 9000, 600, 8000, 700).map { WeekRecord(it, 6) }
    val ov = Underwriter.assess(volatile, DataSource.PAYOUT_FEED, true)
    check("volatile income gets smaller limit than average*0.6", ov.limit < (ov.avgWeekly * 0.6).toInt(), "limit=${ov.limit} avg=${ov.avgWeekly}")

    // forecast
    val fn = ThinWeek.forecast(w.history, 4180)
    val fs = ThinWeek.forecast(w.history, 2900)
    check("normal week not thin", !fn.thin, "pred=${fn.predicted} ratio=${fn.ratioPct}%")
    check("slow week is thin", fs.thin, "pred=${fs.predicted} ratio=${fs.ratioPct}%")

    // repayment
    var adv = Advance("T", q, 0, "SBI")
    var day = 0
    while (adv.status == AdvStatus.ACTIVE && day < 60) {
        val p = Sample.dailyPayouts[day % Sample.dailyPayouts.size]
        val before = adv
        adv = Repayment.deduct(adv, day, p, false)
        val d = adv.repaid - before.repaid
        if (d > p * 30 / 100 || d > 500) { check("deduction cap respected", false, "day=$day d=$d p=$p") }
        day++
    }
    check("advance clears exactly total", adv.status == AdvStatus.CLEARED && adv.repaid == 3045, "repaid=${adv.repaid} days=$day")
    check("clears in about 14 days of work", day in 11..15, "days=$day")
    var thinAdv = Advance("T2", q, 0, "SBI"); var td = 0
    while (thinAdv.status == AdvStatus.ACTIVE && td < 80) { thinAdv = Repayment.deduct(thinAdv, td, (Sample.dailyPayouts[td % 12] * 0.6).toInt(), true); td++ }
    check("thin weeks stretch repayment, no extra fee", thinAdv.repaid == 3045 && td > day, "thinDays=$td")
    val fresh = Advance("T3", q, 0, "SBI")
    check("cancel inside window", Repayment.cancel(fresh, 2)?.second == 3000)
    check("cancel after window refused", Repayment.cancel(fresh, 5) == null)
    check("cover weekly 42", Cover.weeklyCost(6) == 42)
    check("savings 125 this week", Savings.weeklySuggestion(4180, false) == 125 && Savings.weeklySuggestion(2900, true) == 0)

    // scam shield
    fun risk(t: String) = ScamShield.analyze(t).risk
    check("demo EN kyc -> HIGH", risk("Someone says my KYC will expire. Is it real?") == Risk.HIGH)
    check("demo HI kyc -> HIGH", risk("कोई कह रहा है KYC खत्म हो जाएगा। क्या ये सच है?") == Risk.HIGH)
    check("hinglish kyc", risk("kyc expire ho jayega bol raha hai") == Risk.HIGH)
    check("otp+anydesk+link -> HIGH", risk(ScamShield.samples[1].en) == Risk.HIGH && risk(ScamShield.samples[1].hi) == Risk.HIGH)
    check("registration fee prize -> HIGH", risk(ScamShield.samples[2].en) == Risk.HIGH)
    check("legit payout sms -> LOW", risk(ScamShield.samples[3].en) == Risk.LOW && risk(ScamShield.samples[3].hi) == Risk.LOW)
    check("official paytm link not flagged", risk("Open https://paytm.com/help for support") == Risk.LOW)
    check("look-alike link flagged", ScamShield.analyze("check https://paytm-kyc.com/x").matched.contains("link"))
    check("joining fee job scam", risk("Part time delivery job, pay joining fee 300 first") != Risk.LOW)
    check("ordinary chat -> LOW", risk("hello, what is my balance this week") == Risk.LOW)

    // intents
    fun intent(t: String, p: Boolean = false) = Intents.classify(t, p)
    check("intent cash", intent("Need cash till payday") == Intent.ADVANCE && intent("मुझे पेआउट तक पैसे चाहिए") == Intent.ADVANCE)
    check("intent cover", intent("Tell me about accident cover") == Intent.COVER && intent("दुर्घटना बीमा के बारे में बताओ") == Intent.COVER)
    check("intent save", intent("Help me save a little") == Intent.SAVE && intent("थोड़ा बचाने में मदद करो") == Intent.SAVE)
    check("intent grievance", intent("My payout for Tuesday is missing") == Intent.GRIEVANCE && intent("मंगलवार का पेआउट नहीं आया") == Intent.GRIEVANCE)
    check("intent scam", intent("Is this call safe?") == Intent.SCAM && intent("kyc expire ho jayega") == Intent.SCAM)
    check("intent hinglish loan", intent("mujhe udhar chahiye") == Intent.ADVANCE)
    check("yes/no pending", intent("haan", true) == Intent.YES && intent("हां", true) == Intent.YES && intent("nahi baad mein", true) == Intent.NO && intent("अभी नहीं", true) == Intent.NO)
    check("unknown", intent("what is the weather") == Intent.UNKNOWN)

    // engine: the pitch demo, end to end
    var s = Engine.start(Lang.EN)
    check("greeting mentions 4,180", (s.chat[0] as ChatItem.Bot).text.contains("₹4,180"), (s.chat[0] as ChatItem.Bot).text)
    s = Engine.onAction(s, Action.ADVANCE)
    check("offer pending 3000", s.pending == Pending.ADVANCE && s.pendingPrincipal == 3000)
    check("quick replies for offer", Engine.quickReplies(s).map { it.label } == listOf("Accept ₹3,000", "Maybe later"), Engine.quickReplies(s).joinToString { it.label })
    s = Engine.onAction(s, Action.ACCEPT)
    check("advance active 3045", s.advance != null && s.advance!!.remaining == 3045 && s.pending == Pending.NONE)
    s = Engine.onAction(s, Action.SCAM)
    check("scam pending", s.pending == Pending.SCAM)
    s = Engine.onAction(s, Action.REPORT)
    check("scam ticket 20418", s.tickets.size == 1 && s.tickets[0].id == "#SH-20418", s.tickets.joinToString { it.id })
    s = Engine.onAction(s, Action.GRIEVANCE)
    check("grievance ticket 20419", s.tickets.size == 2 && s.tickets[1].id == "#SH-20419")
    s = Engine.onAction(s, Action.TRACK)
    s = Engine.advanceHours(s, 8)
    check("missing payout reaches platform reply at 8h", s.tickets[1].stage == Stage.PLATFORM_REPLIED)
    s = Engine.advanceHours(s, 16)
    check("all resolved by 24h", s.tickets.all { it.stage == Stage.RESOLVED })
    check("cancel window message", run { val c = Engine.cancelAdvance(s.copy(day = 10)); (c.chat.last() as ChatItem.Bot).text.contains("ended") })

    // free text and voice path in Hindi
    var h = Engine.start(Lang.EN)
    h = Engine.onText(h, "मुझे पैसे चाहिए")
    check("hindi text switches language", h.lang == Lang.HI && h.pending == Pending.ADVANCE)
    h = Engine.onText(h, "हां")
    check("hindi yes accepts", h.advance != null)
    var e = Engine.start(Lang.EN)
    e = Engine.onText(e, "is this call safe?")
    check("vague scam question asks for details", e.pending == Pending.NONE && (e.chat.last() as ChatItem.Bot).text.contains("paste"))
    e = Engine.onText(e, "He is asking my OTP and says my account will be blocked")
    check("pasted scam text analysed", e.pending == Pending.SCAM)

    // payout day simulation, normal vs slow week
    var d = Engine.start(Lang.EN)
    d = Engine.acceptAdvance(d, 3000); d = Engine.setCover(d, true); d = Engine.setSavings(d, true)
    val (d1, r1) = Engine.nextPayoutDay(d)
    check("payout day: deduct+cover+save", r1.deducted in 200..254 && r1.premium == 7 && r1.saved == 27 && r1.takeHome == r1.payout - r1.deducted - 7 - 27,
        "payout=${r1.payout} ded=${r1.deducted} prem=${r1.premium} saved=${r1.saved} take=${r1.takeHome}")
    val slow = Engine.setScenario(d, Scenario.SLOW_WEEK)
    val (_, r2) = Engine.nextPayoutDay(slow)
    check("slow week: gentler deduction, no saving", r2.thin && r2.saved == 0 && r2.deducted <= r2.payout * 20 / 100, "payout=${r2.payout} ded=${r2.deducted}")
    val (_, r3) = Engine.nextPayoutDay(Engine.start(Lang.EN))
    check("no advance -> no reminder", r3.reminder == null && r3.deducted == 0)
    // 14 days run until cleared
    var run = d; var n = 0
    while (run.advanceActive && n < 40) { run = Engine.nextPayoutDay(run).first; n++ }
    check("full cycle clears advance", run.advance!!.status == AdvStatus.CLEARED && run.savingsBalance > 0 && run.coverPaid == 7 * n, "days=$n saved=${run.savingsBalance}")

    println(if (fails == 0) "\nALL CHECKS PASSED" else "\n$fails CHECK(S) FAILED")
    if (fails > 0) kotlin.system.exitProcess(1)
}
