import com.saathi.core.*

/**
 * JavaScript facade over the same Kotlin engine that the Android app uses.
 * Every call returns the full app snapshot as JSON, so the browser UI is a pure renderer.
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
object SaathiJs {
    private var state: State = Engine.start(Lang.EN)
    private var lastDay: DayResult? = null
    private var lastScan: ScamResult? = null
    private var lastScanText: String = ""
    private var reportedId: String = ""

    // ---------- JSON helpers ----------
    private fun q(s: String): String {
        val sb = StringBuilder("\"")
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') sb.append(' ') else sb.append(c)
            }
        }
        return sb.append('"').toString()
    }
    private fun arr(items: List<String>) = items.joinToString(",", "[", "]")
    private fun obj(vararg kv: Pair<String, String>) = kv.joinToString(",", "{", "}") { q(it.first) + ":" + it.second }
    private fun b(v: Boolean) = if (v) "true" else "false"

    private fun quoteJson(qt: Quote) = obj(
        "principal" to qt.principal.toString(), "fee" to qt.fee.toString(), "total" to qt.total.toString(),
        "apr" to q(fmt1(qt.aprPct)), "tenorDays" to qt.tenorDays.toString(), "dailyDeduction" to qt.dailyDeduction.toString(),
        "dailyCap" to qt.dailyCap.toString(), "sharePct" to qt.sharePct.toString(), "coolingDays" to qt.coolingDays.toString()
    )

    private fun scanJson(r: ScamResult, l: Lang) = obj(
        "score" to r.score.toString(), "risk" to q(r.risk.name),
        "reasons" to arr(r.reasons.map { q(it.get(l)) }),
        "actions" to arr(r.actions.map { q(it.get(l)) })
    )

    private fun snapshot(): String {
        val s = state
        val l = s.lang
        val o = s.offer
        val fc = s.forecast
        val chat = s.chat.map {
            when (it) {
                is ChatItem.Bot -> obj("t" to q("bot"), "text" to q(it.text))
                is ChatItem.User -> obj("t" to q("user"), "text" to q(it.text))
                is ChatItem.Card -> obj("t" to q("card"), "title" to q(it.title), "lines" to arr(it.lines.map { x -> q(x) }), "kind" to q(it.kind.name))
            }
        }
        val quick = Engine.quickReplies(s).map { obj("action" to q(it.action.name), "label" to q(it.label)) }
        val adv = s.advance
        val advJson = if (adv == null) "null" else obj(
            "status" to q(adv.status.name), "repaid" to adv.repaid.toString(), "remaining" to adv.remaining.toString(),
            "cancelOpen" to b(adv.cancelWindowOpen(s.day)), "quote" to quoteJson(adv.quote)
        )
        val offerJson = obj(
            "eligible" to b(o.eligible), "limit" to o.limit.toString(), "avgWeekly" to o.avgWeekly.toString(),
            "avgDays" to q(fmt1(o.avgDays)), "reason" to q(o.reason?.get(l) ?: ""),
            "amounts" to arr(if (o.eligible) Underwriter.amounts(o.limit).map { it.toString() } else emptyList()),
            "factors" to arr(o.factors.map { f -> obj("label" to q(f.label.get(l)), "value" to q(f.value.get(l)), "effect" to q(f.effect.name)) })
        )
        val tickets = s.tickets.reversed().map { t ->
            val steps = Grievances.steps(t.kind)
            obj(
                "id" to q(t.id), "kind" to q(Grievances.kindLabel(t.kind).get(l)), "amount" to t.amount.toString(),
                "hours" to t.hours.toString(), "open" to b(t.open), "sla" to Grievances.SLA_HOURS.toString(),
                "current" to steps.indexOf(t.stage).toString(),
                "steps" to arr(steps.map { st -> q(Grievances.stageName(t.kind, st).get(l)) }),
                "status" to q(Grievances.statusLine(t).get(l))
            )
        }
        val day = lastDay
        val dayJson = if (day == null) "null" else obj(
            "day" to day.day.toString(), "payout" to day.payout.toString(), "deducted" to day.deducted.toString(),
            "premium" to day.premium.toString(), "saved" to day.saved.toString(), "takeHome" to day.takeHome.toString(),
            "remaining" to day.remaining.toString(), "thin" to b(day.thin)
        )
        val scan = lastScan
        return obj(
            "lang" to q(if (l == Lang.HI) "hi" else "en"),
            "pending" to q(s.pending.name),
            "slow" to b(s.scenario == Scenario.SLOW_WEEK),
            "consent" to b(s.consent),
            "bankSource" to b(s.source == DataSource.ACCOUNT_AGGREGATOR),
            "day" to s.day.toString(),
            "chat" to arr(chat),
            "quick" to arr(quick),
            "history" to arr(s.worker.history.map { it.earnings.toString() }),
            "thisWeek" to s.thisWeek.earnings.toString(),
            "daysThisWeek" to s.thisWeek.daysWorked.toString(),
            "forecast" to obj("predicted" to fc.predicted.toString(), "avg" to fc.avg.toString(), "ratio" to fc.ratioPct.toString(), "thin" to b(fc.thin)),
            "offer" to offerJson,
            "advance" to advJson,
            "cover" to obj("on" to b(s.coverOn), "days" to s.coverDays.toString(), "paid" to s.coverPaid.toString(),
                "weekly" to Cover.weeklyCost(s.thisWeek.daysWorked).toString(), "daily" to Cover.PREMIUM_PER_DAY.toString()),
            "savings" to obj("on" to b(s.savingsOn), "balance" to s.savingsBalance.toString()),
            "tickets" to arr(tickets),
            "log" to arr(s.log.takeLast(6).reversed().map { q(it.get(l)) }),
            "lastDay" to dayJson,
            "scan" to (if (scan == null) "null" else scanJson(scan, l)),
            "scanText" to q(lastScanText),
            "reportedId" to q(reportedId),
            "bank" to q(s.worker.bank),
            "name" to q(if (l == Lang.HI) s.worker.nameHi else s.worker.name)
        )
    }

    // ---------- API ----------
    fun get(): String = snapshot()
    fun reset(lang: String): String { state = Engine.start(if (lang == "hi") Lang.HI else Lang.EN); lastDay = null; lastScan = null; reportedId = ""; return snapshot() }
    fun setLang(lang: String): String { state = Engine.setLang(state, if (lang == "hi") Lang.HI else Lang.EN); return snapshot() }
    fun act(name: String): String { state = Engine.onAction(state, Action.valueOf(name)); return snapshot() }
    fun say(text: String): String { state = Engine.onText(state, text); return snapshot() }
    fun quote(principal: Int): String {
        val o = state.offer
        return quoteJson(Underwriter.quote(principal, if (o.avgDays > 0) o.avgDays else 6.0))
    }
    fun accept(principal: Int): String { state = Engine.acceptAdvance(state, principal); return snapshot() }
    fun cancelAdvance(): String { state = Engine.cancelAdvance(state); return snapshot() }
    fun setCover(on: Boolean): String { state = Engine.setCover(state, on); return snapshot() }
    fun setSavings(on: Boolean): String { state = Engine.setSavings(state, on); return snapshot() }
    fun setConsent(on: Boolean): String { state = Engine.setConsent(state, on); return snapshot() }
    fun setBankSource(on: Boolean): String { state = Engine.setSource(state, if (on) DataSource.ACCOUNT_AGGREGATOR else DataSource.PAYOUT_FEED); return snapshot() }
    fun setSlow(on: Boolean): String { state = Engine.setScenario(state, if (on) Scenario.SLOW_WEEK else Scenario.NORMAL); return snapshot() }
    fun nextDay(): String { val r = Engine.nextPayoutDay(state); state = r.first; lastDay = r.second; return snapshot() }
    fun scan(text: String): String { lastScan = ScamShield.analyze(text); lastScanText = text; reportedId = ""; return snapshot() }
    fun report(): String {
        state = Engine.reportScam(state, lastScanText)
        reportedId = state.tickets.last().id
        return snapshot()
    }
    fun raise(kind: String, amount: Int): String { state = Engine.raiseTicket(state, TicketKind.valueOf(kind), amount); return snapshot() }
    fun hours(h: Int): String { state = Engine.advanceHours(state, h); return snapshot() }
    fun sample(i: Int): String = ScamShield.samples[i % ScamShield.samples.size].get(state.lang)
    fun speechText(text: String): String = text
}
