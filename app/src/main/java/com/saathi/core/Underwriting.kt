package com.saathi.core

enum class Effect { POSITIVE, NEUTRAL, NEGATIVE }

/** One line of the "why this limit" explanation. Every decision Saathi makes is explainable. */
class Factor(val label: Msg, val value: Msg, val effect: Effect)

class Offer(
    val eligible: Boolean,
    val limit: Int,
    val avgWeekly: Int,
    val avgDays: Double,
    val variationPct: Int,
    val source: DataSource,
    val factors: List<Factor>,
    val reason: Msg?
)

/** The numbers a worker must see BEFORE accepting (a key fact statement). */
data class Quote(
    val principal: Int,
    val fee: Int,
    val total: Int,
    val aprPct: Double,
    val tenorDays: Int,
    val plannedDeductions: Int,
    val dailyDeduction: Int,
    val dailyCap: Int,
    val sharePct: Int,
    val coolingDays: Int
)

/**
 * Cash-flow underwriting from consented payout data. No payslip, no bureau score.
 * It is a transparent statistical model on purpose: every factor can be shown to the worker.
 * A learned model can replace [assess] later without changing anything else.
 */
object Underwriter {
    const val BASE_FACTOR = 0.60          // fraction of average weekly earnings
    const val FEE_RATE = 0.015            // flat fee for a ~14 day advance
    const val TENOR_DAYS = 14
    const val STEP = 500
    const val MIN_LIMIT = 500
    const val PILOT_CAP = 5000
    const val DAILY_CAP = 500
    const val SHARE_NORMAL = 30           // % of a day's payout we may deduct
    const val SHARE_THIN = 20             // gentler in a thin week
    const val COOLING_DAYS = 3
    const val MIN_WEEKS = 8

    private fun clamp(x: Double, lo: Double, hi: Double) = if (x < lo) lo else if (x > hi) hi else x

    fun assess(history: List<WeekRecord>, source: DataSource, consent: Boolean): Offer {
        if (!consent) {
            return Offer(false, 0, 0, 0.0, 0, source, emptyList(),
                Msg("I need your consent to read your payout data before I can offer an advance.",
                    "एडवांस देने से पहले मुझे आपका पेआउट डेटा देखने की सहमति चाहिए।"))
        }
        if (history.size < MIN_WEEKS) {
            return Offer(false, 0, 0, 0.0, 0, source, emptyList(),
                Msg("I need at least $MIN_WEEKS weeks of payouts to size an advance safely.",
                    "सुरक्षित एडवांस तय करने के लिए कम से कम $MIN_WEEKS हफ्तों का पेआउट चाहिए।"))
        }
        val e = history.map { it.earnings }
        val avg = mean(e)
        val avgDays = mean(history.map { it.daysWorked })
        val cv = if (avg > 0) stddev(e) / avg else 1.0
        val consistency = avgDays / 7.0
        val adj = clamp(consistency / 0.85, 0.70, 1.10)
        val volPenalty = clamp((cv - 0.10) * 2.0, 0.0, 0.40)
        val raw = avg * BASE_FACTOR * adj * (1.0 - volPenalty) * source.multiplier
        var limit = (kotlin.math.floor(raw / STEP).toInt()) * STEP
        if (limit > PILOT_CAP) limit = PILOT_CAP

        val avgRounded = roundHalfUp(avg)
        val daysRounded = roundHalfUp(avgDays)
        val varPct = roundHalfUp(cv * 100)

        val f = mutableListOf<Factor>()
        f.add(Factor(
            Msg("Average weekly earning", "औसत साप्ताहिक कमाई"),
            Msg("${inr(avgRounded)} over ${history.size} weeks", "${history.size} हफ्तों में ${inr(avgRounded)}"),
            Effect.NEUTRAL))
        f.add(Factor(
            Msg("Days worked", "काम के दिन"),
            Msg("$daysRounded of 7 days a week", "हफ्ते में 7 में से $daysRounded दिन"),
            if (consistency >= 0.78) Effect.POSITIVE else Effect.NEGATIVE))
        f.add(Factor(
            Msg("Income stability", "आमदनी की स्थिरता"),
            Msg("weekly ups and downs about $varPct%", "हफ्ते-दर-हफ्ते उतार-चढ़ाव करीब $varPct%"),
            if (cv <= 0.10) Effect.POSITIVE else Effect.NEGATIVE))
        f.add(Factor(
            Msg("Data source", "डेटा स्रोत"),
            if (source == DataSource.PAYOUT_FEED)
                Msg("platform payout feed (full limit)", "प्लेटफॉर्म पेआउट फीड (पूरी लिमिट)")
            else Msg("bank statement (lower starting limit)", "बैंक स्टेटमेंट (शुरुआती लिमिट कम)"),
            if (source == DataSource.PAYOUT_FEED) Effect.POSITIVE else Effect.NEGATIVE))
        f.add(Factor(
            Msg("Safety rails", "सुरक्षा सीमाएं"),
            Msg("pilot cap ${inr(PILOT_CAP)}, never more than $SHARE_NORMAL% of a day's payout",
                "पायलट सीमा ${inr(PILOT_CAP)}, किसी दिन के पेआउट का $SHARE_NORMAL% से ज़्यादा नहीं"),
            Effect.NEUTRAL))

        if (limit < MIN_LIMIT) {
            return Offer(false, 0, avgRounded, avgDays, varPct, source, f,
                Msg("Your recent earnings are too low for a safe advance right now.",
                    "अभी आपकी कमाई इतनी कम है कि सुरक्षित एडवांस नहीं दे सकते।"))
        }
        return Offer(true, limit, avgRounded, avgDays, varPct, source, f, null)
    }

    /** Price and repayment plan for a chosen amount. APR is computed, not marketed. */
    fun quote(principal: Int, avgDays: Double): Quote {
        val fee = roundHalfUp(principal * FEE_RATE)
        val total = principal + fee
        val apr = fee.toDouble() / principal * 365.0 / TENOR_DAYS * 100.0
        val planned = maxOf(1, roundHalfUp(TENOR_DAYS * avgDays / 7.0))
        val perDay = minOf(DAILY_CAP, (total + planned - 1) / planned)
        return Quote(principal, fee, total, apr, TENOR_DAYS, planned, perDay, DAILY_CAP, SHARE_NORMAL, COOLING_DAYS)
    }

    /** Selectable amounts for the slider: 500, 1000, ... up to the limit. */
    fun amounts(limit: Int): List<Int> = (MIN_LIMIT..limit step STEP).toList()
}

class Forecast(val predicted: Int, val avg: Int, val ratioPct: Int, val thin: Boolean, val gapThisWeek: Int)

/**
 * Thin-week predictor: recency-weighted average (alpha 0.6) over the weekly series including the current week.
 * "Thin" means the prediction is below 80% of the 12-week average. Used to soften repayments and pause saving.
 */
object ThinWeek {
    const val ALPHA = 0.6
    const val THIN_RATIO = 0.80

    fun forecast(history: List<WeekRecord>, thisWeek: Int): Forecast {
        val series = history.map { it.earnings.toDouble() } + thisWeek.toDouble()
        var s = series.first()
        for (i in 1 until series.size) s = ALPHA * series[i] + (1 - ALPHA) * s
        val avg = mean(history.map { it.earnings })
        val ratio = if (avg > 0) s / avg else 1.0
        return Forecast(roundHalfUp(s), roundHalfUp(avg), roundHalfUp(ratio * 100), ratio < THIN_RATIO, roundHalfUp(avg) - thisWeek)
    }
}
