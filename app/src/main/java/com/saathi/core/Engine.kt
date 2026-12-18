package com.saathi.core

enum class CardKind { OK, WARN, INFO }

sealed class ChatItem {
    data class Bot(val text: String) : ChatItem()
    data class User(val text: String) : ChatItem()
    data class Card(val title: String, val lines: List<String>, val kind: CardKind) : ChatItem()
}

enum class Pending { NONE, ADVANCE, COVER, SAVE, SCAM, GRIEVANCE }

enum class Action { ADVANCE, COVER, SAVE, SCAM, GRIEVANCE, ACCEPT, DECLINE, REPORT, TRACK }

data class QuickReply(val action: Action, val label: String)

/** What happened on one simulated payout day. */
data class DayResult(
    val day: Int,
    val payout: Int,
    val deducted: Int,
    val premium: Int,
    val saved: Int,
    val takeHome: Int,
    val remaining: Int,
    val thin: Boolean,
    val reminder: Msg?
)

/** The whole app state. Immutable: every Engine call returns a new State. */
data class State(
    val lang: Lang = Lang.EN,
    val scenario: Scenario = Scenario.NORMAL,
    val consent: Boolean = true,
    val source: DataSource = DataSource.PAYOUT_FEED,
    val day: Int = 0,
    val advance: Advance? = null,
    val pending: Pending = Pending.NONE,
    val pendingPrincipal: Int = 0,
    val coverOn: Boolean = false,
    val coverDays: Int = 0,
    val coverPaid: Int = 0,
    val savingsOn: Boolean = false,
    val savingsBalance: Int = 0,
    val tickets: List<Ticket> = emptyList(),
    val nextTicketNo: Int = 20418,
    val lastScamText: String = "",
    val chat: List<ChatItem> = emptyList(),
    val log: List<Msg> = emptyList()
)

val State.worker: Worker get() = Sample.worker
val State.workerName: Msg get() = Msg(worker.name, worker.nameHi)
val State.thisWeek: WeekRecord get() = if (scenario == Scenario.SLOW_WEEK) worker.slowWeek else worker.normalWeek
val State.forecast: Forecast get() = ThinWeek.forecast(worker.history, thisWeek.earnings)
val State.offer: Offer get() = Underwriter.assess(worker.history, source, consent)
val State.advanceActive: Boolean get() = advance?.status == AdvStatus.ACTIVE
val State.openTickets: List<Ticket> get() = tickets.filter { it.open }

/** The conversation and product logic. Pure functions: easy to unit test, shared by the Android app and the web demo. */
object Engine {

    // ---------- construction ----------

    fun start(lang: Lang, prev: State? = null): State {
        val base = (prev ?: State()).copy(lang = lang, pending = Pending.NONE, chat = emptyList())
        return base.say(ChatItem.Bot(greeting(base)))
    }

    fun greeting(s: State): String = T.hello(s.workerName, s.thisWeek.earnings, s.forecast.gapThisWeek).get(s.lang)

    fun setLang(s: State, lang: Lang): State = if (s.lang == lang) s else start(lang, s)

    fun quickReplies(s: State): List<QuickReply> {
        val l = s.lang
        return when (s.pending) {
            Pending.ADVANCE -> listOf(QuickReply(Action.ACCEPT, T.accept(s.pendingPrincipal).get(l)), QuickReply(Action.DECLINE, T.maybeLater.get(l)))
            Pending.COVER -> listOf(QuickReply(Action.ACCEPT, T.turnOnCover.get(l)), QuickReply(Action.DECLINE, T.notNow.get(l)))
            Pending.SAVE -> listOf(QuickReply(Action.ACCEPT, T.startSaving.get(l)), QuickReply(Action.DECLINE, T.notNow.get(l)))
            Pending.SCAM -> listOf(QuickReply(Action.REPORT, T.reportIt.get(l)), QuickReply(Action.DECLINE, T.okay.get(l)))
            Pending.GRIEVANCE -> listOf(QuickReply(Action.TRACK, T.trackTicket.get(l)), QuickReply(Action.DECLINE, T.thanks.get(l)))
            Pending.NONE -> listOf(
                QuickReply(Action.ADVANCE, T.menuAdvance.get(l)),
                QuickReply(Action.COVER, T.menuCover.get(l)),
                QuickReply(Action.SAVE, T.menuSave.get(l)),
                QuickReply(Action.SCAM, T.menuScam.get(l)),
                QuickReply(Action.GRIEVANCE, T.menuGrievance.get(l))
            )
        }
    }

    // ---------- chat entry points ----------

    /** A tap on a quick reply. */
    fun onAction(s0: State, a: Action): State {
        val l = s0.lang
        return when (a) {
            Action.ADVANCE -> advanceFlow(s0.say(ChatItem.User(T.youAdvance.get(l))))
            Action.COVER -> coverFlow(s0.say(ChatItem.User(T.youCover.get(l))))
            Action.SAVE -> saveFlow(s0.say(ChatItem.User(T.youSave.get(l))))
            Action.SCAM -> {
                val text = ScamShield.samples[0].get(l)
                scamFlow(s0.say(ChatItem.User(text)), text)
            }
            Action.GRIEVANCE -> grievanceFlow(s0.say(ChatItem.User(T.youGrievance.get(l))), TicketKind.MISSING_PAYOUT, 640)
            Action.ACCEPT -> {
                val label = quickReplies(s0).firstOrNull { it.action == Action.ACCEPT }?.label ?: ""
                confirm(s0.say(ChatItem.User(label)))
            }
            Action.DECLINE -> {
                val label = quickReplies(s0).firstOrNull { it.action == Action.DECLINE }?.label ?: ""
                s0.say(ChatItem.User(label), ChatItem.Bot(T.later.get(l))).copy(pending = Pending.NONE)
            }
            Action.REPORT -> {
                val label = quickReplies(s0).firstOrNull { it.action == Action.REPORT }?.label ?: ""
                reportScam(s0.say(ChatItem.User(label)), s0.lastScamText)
            }
            Action.TRACK -> {
                val label = quickReplies(s0).firstOrNull { it.action == Action.TRACK }?.label ?: ""
                trackFlow(s0.say(ChatItem.User(label)))
            }
        }
    }

    /** Typed or spoken text. */
    fun onText(s00: State, raw: String): State {
        val text = raw.trim()
        if (text.isEmpty()) return s00
        val s0 = if (looksHindi(text) && s00.lang == Lang.EN) s00.copy(lang = Lang.HI) else s00
        val s = s0.say(ChatItem.User(text))
        return when (Intents.classify(text, s.pending != Pending.NONE)) {
            Intent.YES -> when (s.pending) {
                Pending.NONE -> unknown(s)
                Pending.SCAM -> reportScam(s, s.lastScamText)
                Pending.GRIEVANCE -> trackFlow(s)
                else -> confirm(s)
            }
            Intent.NO -> if (s.pending == Pending.NONE) unknown(s) else s.say(ChatItem.Bot(T.later.get(s.lang))).copy(pending = Pending.NONE)
            Intent.ADVANCE -> advanceFlow(s)
            Intent.COVER -> coverFlow(s)
            Intent.SAVE -> saveFlow(s)
            Intent.SCAM -> {
                val r = ScamShield.analyze(text)
                if (r.score < ScamShield.MEDIUM_AT) s.say(ChatItem.Bot(T.scamAskDetails.get(s.lang))).copy(pending = Pending.NONE)
                else scamFlow(s, text)
            }
            Intent.GRIEVANCE -> {
                val low = text.lowercase()
                val deduction = listOf("deduct", "कटौती", "कटा", "गलत", "wrong").any { low.contains(it) }
                val n = firstNumber(text)
                val amt = if (n >= 100) n else 640
                grievanceFlow(s, if (deduction) TicketKind.WRONG_DEDUCTION else TicketKind.MISSING_PAYOUT, amt)
            }
            Intent.TRACK, Intent.STATUS -> {
                if (s.advanceActive && Intents.classify(text, false) == Intent.STATUS) statusFlow(s) else trackFlow(s)
            }
            Intent.UNKNOWN -> unknown(s)
        }
    }

    private fun firstNumber(text: String): Int {
        var i = 0
        while (i < text.length) {
            if (text[i] in '0'..'9') {
                var j = i
                while (j < text.length && (text[j] in '0'..'9' || text[j] == ',')) j++
                val v = text.substring(i, j).replace(",", "").toIntOrNull()
                if (v != null) return v
                i = j
            } else i++
        }
        return 0
    }

    private fun unknown(s: State) = s.say(ChatItem.Bot(T.unknown.get(s.lang))).copy(pending = Pending.NONE)

    // ---------- flows ----------

    private fun confirm(s: State): State = when (s.pending) {
        Pending.ADVANCE -> acceptAdvance(s, s.pendingPrincipal)
        Pending.COVER -> setCover(s, true)
        Pending.SAVE -> setSavings(s, true)
        else -> unknown(s)
    }

    private fun advanceFlow(s: State): State {
        val l = s.lang
        if (s.advanceActive) {
            return s.say(ChatItem.Bot(T.advActive(s.advance!!.remaining).get(l))).copy(pending = Pending.NONE)
        }
        val o = s.offer
        if (!o.eligible) {
            return s.say(ChatItem.Bot((o.reason ?: T.consentOff).get(l)), ChatItem.Card(T.advTitle.get(l), o.factors.map { it.label.get(l) + ": " + it.value.get(l) }, CardKind.WARN))
                .copy(pending = Pending.NONE)
        }
        val q = Underwriter.quote(o.limit, o.avgDays)
        return s.say(
            ChatItem.Bot(T.advIntro(o.limit, s.worker.history.size).get(l)),
            ChatItem.Card(T.advTitle.get(l), T.advLines(q, o).map { it.get(l) }, CardKind.OK)
        ).copy(pending = Pending.ADVANCE, pendingPrincipal = o.limit)
    }

    private fun coverFlow(s: State): State {
        val l = s.lang
        if (s.coverOn) return s.say(ChatItem.Bot(T.coverAlready.get(l))).copy(pending = Pending.NONE)
        return s.say(
            ChatItem.Bot(T.coverIntro.get(l)),
            ChatItem.Card(T.coverTitle.get(l), T.coverLines(Cover.weeklyCost(s.thisWeek.daysWorked)).map { it.get(l) }, CardKind.OK)
        ).copy(pending = Pending.COVER)
    }

    private fun saveFlow(s: State): State {
        val l = s.lang
        if (s.savingsOn) return s.say(ChatItem.Bot(T.saveAlready.get(l))).copy(pending = Pending.NONE)
        val thin = s.forecast.thin
        val amt = Savings.weeklySuggestion(s.thisWeek.earnings, thin)
        val intro = if (thin) T.saveThinIntro else T.saveIntro(amt)
        return s.say(ChatItem.Bot(intro.get(l)), ChatItem.Card(T.saveTitle.get(l), T.saveLines.map { it.get(l) }, CardKind.OK))
            .copy(pending = Pending.SAVE)
    }

    private fun scamFlow(s: State, text: String): State {
        val l = s.lang
        val r = ScamShield.analyze(text)
        val lines = mutableListOf<String>()
        T.scamPatternLine(r)?.let { lines.add(it.get(l)) }
        r.reasons.forEach { lines.add(it.get(l)) }
        r.actions.forEach { lines.add(it.get(l)) }
        val kind = if (r.risk == Risk.LOW) CardKind.OK else CardKind.WARN
        val next = s.say(ChatItem.Bot(T.scamHeadline(r.risk).get(l)), ChatItem.Card(T.scamTitle.get(l), lines, kind))
        return if (r.risk == Risk.LOW) next.copy(pending = Pending.NONE) else next.copy(pending = Pending.SCAM, lastScamText = text)
    }

    private fun grievanceFlow(s: State, kind: TicketKind, amount: Int): State {
        val l = s.lang
        val withTicket = raiseTicket(s, kind, amount)
        val t = withTicket.tickets.last()
        val sorry = if (kind == TicketKind.MISSING_PAYOUT) T.grSorry(amount) else T.grSorryDeduction(amount)
        return withTicket.say(ChatItem.Bot(sorry.get(l)), ChatItem.Card(T.grTitle.get(l), T.grLines(t.id).map { it.get(l) }, CardKind.OK))
            .copy(pending = Pending.GRIEVANCE)
    }

    private fun trackFlow(s: State): State {
        val t = s.tickets.lastOrNull()
        val msg = if (t == null) T.noTickets else Grievances.statusLine(t)
        return s.say(ChatItem.Bot(msg.get(s.lang))).copy(pending = Pending.NONE)
    }

    private fun statusFlow(s: State): State {
        val adv = s.advance
        val msg = if (adv != null && adv.status == AdvStatus.ACTIVE) T.advActive(adv.remaining) else T.unknown
        return s.say(ChatItem.Bot(msg.get(s.lang))).copy(pending = Pending.NONE)
    }

    // ---------- product actions (used by chat AND by the Money / Shield / Help tabs) ----------

    fun acceptAdvance(s: State, principal: Int): State {
        val o = s.offer
        if (!o.eligible || principal < Underwriter.MIN_LIMIT || principal > o.limit || s.advanceActive) return s.copy(pending = Pending.NONE)
        val q = Underwriter.quote(principal, o.avgDays)
        val adv = Advance("ADV-${1000 + s.day}", q, s.day, s.worker.bank)
        val log = Msg("Advance ${inr(principal)} accepted", "एडवांस ${inr(principal)} स्वीकार")
        return s.say(ChatItem.Bot(T.advDone(q, s.worker.bank).get(s.lang)))
            .copy(advance = adv, pending = Pending.NONE, log = s.log + log)
    }

    fun cancelAdvance(s: State): State {
        val adv = s.advance ?: return s
        val res = Repayment.cancel(adv, s.day)
        if (res == null) return s.say(ChatItem.Bot(T.advCancelClosed.get(s.lang)))
        return s.say(ChatItem.Bot(T.advCancelled.get(s.lang)))
            .copy(advance = res.first, log = s.log + Msg("Advance cancelled, fee waived", "एडवांस रद्द, फीस माफ"))
    }

    fun setCover(s: State, on: Boolean): State {
        val l = s.lang
        val msg = if (on) T.coverDone else T.coverOff
        val log = if (on) Msg("Daily cover turned on", "रोज़ का बीमा चालू") else Msg("Daily cover turned off", "रोज़ का बीमा बंद")
        return s.say(ChatItem.Bot(msg.get(l))).copy(coverOn = on, pending = Pending.NONE, log = s.log + log)
    }

    fun setSavings(s: State, on: Boolean): State {
        val log = if (on) Msg("Auto-save turned on", "ऑटो-सेव चालू") else Msg("Auto-save turned off", "ऑटो-सेव बंद")
        val chat = if (on) s.say(ChatItem.Bot(T.saveDone.get(s.lang))).chat else s.chat
        return s.copy(savingsOn = on, pending = Pending.NONE, chat = chat, log = s.log + log)
    }

    fun setConsent(s: State, on: Boolean): State {
        val log = if (on) Msg("Data consent given", "डेटा सहमति दी") else Msg("Data consent withdrawn", "डेटा सहमति वापस ली")
        return s.copy(consent = on, log = s.log + log)
    }

    fun setSource(s: State, src: DataSource): State = s.copy(source = src)

    fun setScenario(s: State, sc: Scenario): State {
        if (s.scenario == sc) return s
        val next = s.copy(scenario = sc, pending = Pending.NONE)
        val msg = if (sc == Scenario.SLOW_WEEK) T.slowOn else T.slowOff
        return next.say(ChatItem.Bot(msg.get(s.lang)))
    }

    /** Simulates one working day: payout arrives, advance deduction, cover premium, auto-save. */
    fun nextPayoutDay(s: State): Pair<State, DayResult> {
        val l = s.lang
        val raw = Sample.dailyPayouts[s.day % Sample.dailyPayouts.size]
        val payout = if (s.scenario == Scenario.SLOW_WEEK) roundHalfUp(raw * 0.6) else raw
        val thin = s.forecast.thin
        var adv = s.advance
        var deducted = 0
        var reminder: Msg? = null
        var cleared = false
        if (adv != null && adv.status == AdvStatus.ACTIVE) {
            val after = Repayment.deduct(adv, s.day, payout, thin)
            deducted = after.repaid - adv.repaid
            reminder = T.reminder(s.workerName, deducted, payout, after.remaining)
            cleared = after.status == AdvStatus.CLEARED
            adv = after
        }
        val premium = if (s.coverOn) Cover.PREMIUM_PER_DAY else 0
        val afterPremium = payout - deducted - premium
        val saved = if (s.savingsOn) minOf(afterPremium, Savings.contribution(payout, thin)) else 0
        val take = afterPremium - saved
        val remaining = adv?.remaining ?: 0

        val title = Msg("Payout day ${s.day + 1}", "पेआउट का दिन ${s.day + 1}")
        val lines = Msg(
            "Payout ${inr(payout)} · advance ${inr(deducted)} · cover ${inr(premium)} · saved ${inr(saved)} · you keep ${inr(take)}",
            "पेआउट ${inr(payout)} · एडवांस ${inr(deducted)} · बीमा ${inr(premium)} · बचत ${inr(saved)} · आपके पास ${inr(take)}")
        val thinNote = if (thin) Msg("Thin week: I took less and skipped saving.", "कम कमाई का हफ्ता: मैंने कम काटा और बचत छोड़ी।") else null

        var chat = s.chat
        if (reminder != null) chat = chat + ChatItem.Bot(reminder.get(l))
        val cardLines = mutableListOf(lines.get(l))
        if (thinNote != null) cardLines.add(thinNote.get(l))
        chat = chat + ChatItem.Card(title.get(l), cardLines, CardKind.INFO)
        if (cleared) chat = chat + ChatItem.Bot(T.advCleared.get(l))

        val next = s.copy(
            day = s.day + 1,
            advance = adv,
            coverDays = s.coverDays + (if (s.coverOn) 1 else 0),
            coverPaid = s.coverPaid + premium,
            savingsBalance = s.savingsBalance + saved,
            chat = chat,
            log = s.log + Msg(lines.en, lines.hi)
        )
        return Pair(next, DayResult(s.day + 1, payout, deducted, premium, saved, take, remaining, thin, reminder))
    }

    fun raiseTicket(s: State, kind: TicketKind, amount: Int): State =
        s.copy(tickets = s.tickets + Ticket(s.nextTicketNo, kind, amount), nextTicketNo = s.nextTicketNo + 1)

    fun reportScam(s: State, text: String): State {
        val withTicket = raiseTicket(s, TicketKind.SCAM_REPORT, 0)
        val id = withTicket.tickets.last().id
        return withTicket.say(ChatItem.Bot(T.scamReported(id).get(s.lang)))
            .copy(pending = Pending.NONE, log = withTicket.log + Msg("Scam reported $id", "ठगी की रिपोर्ट $id"))
    }

    /** Fast-forward simulated time. Tells the worker in chat whenever a ticket changes stage. */
    fun advanceHours(s: State, hours: Int): State {
        var chat = s.chat
        val updated = s.tickets.map { t ->
            val n = t.copy(hours = t.hours + hours)
            if (n.stage != t.stage) chat = chat + ChatItem.Bot(T.ticketUpdate(n.id, Grievances.statusLine(n)).get(s.lang))
            n
        }
        return s.copy(tickets = updated, chat = chat)
    }

    private fun State.say(vararg items: ChatItem): State = copy(chat = chat + items)
}
