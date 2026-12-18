package com.saathi.core

enum class AdvStatus { ACTIVE, CLEARED, CANCELLED }

data class Deduction(val day: Int, val payout: Int, val amount: Int, val thin: Boolean, val remainingAfter: Int)

data class Advance(
    val id: String,
    val quote: Quote,
    val dayDisbursed: Int,
    val bank: String,
    val repaid: Int = 0,
    val status: AdvStatus = AdvStatus.ACTIVE,
    val deductions: List<Deduction> = emptyList()
) {
    val remaining: Int get() = if (status == AdvStatus.ACTIVE) quote.total - repaid else 0
    fun cancelWindowOpen(today: Int): Boolean = status == AdvStatus.ACTIVE && today - dayDisbursed <= quote.coolingDays
}

object Repayment {
    /**
     * Deducts from one day's payout. Never more than the planned daily amount, the daily cap, or the
     * allowed share of THAT day's payout (lower in a thin week). A slow day just stretches the plan: no penalty fee.
     */
    fun deduct(adv: Advance, day: Int, payout: Int, thin: Boolean): Advance {
        if (adv.status != AdvStatus.ACTIVE) return adv
        val share = if (thin) Underwriter.SHARE_THIN else Underwriter.SHARE_NORMAL
        val byShare = payout * share / 100
        val amt = minOf(adv.remaining, adv.quote.dailyDeduction, adv.quote.dailyCap, byShare)
        val repaid = adv.repaid + amt
        val left = adv.quote.total - repaid
        val d = Deduction(day, payout, amt, thin, left)
        return adv.copy(
            repaid = repaid,
            status = if (left <= 0) AdvStatus.CLEARED else AdvStatus.ACTIVE,
            deductions = adv.deductions + d
        )
    }

    /** Cooling-off exit: inside the window the fee is waived and only the principal is returned. */
    fun cancel(adv: Advance, today: Int): Pair<Advance, Int>? {
        if (!adv.cancelWindowOpen(today)) return null
        val payBack = maxOf(0, adv.quote.principal - adv.repaid)
        return Pair(adv.copy(status = AdvStatus.CANCELLED), payBack)
    }
}

object Cover {
    const val PREMIUM_PER_DAY = 7
    const val ACCIDENT = 200000
    const val HOSPITAL = 25000
    fun weeklyCost(daysWorked: Int): Int = PREMIUM_PER_DAY * daysWorked
}

object Savings {
    const val RATE_PCT = 3
    /** 3% of a payout, skipped in a thin week. */
    fun contribution(payout: Int, thin: Boolean): Int = if (thin) 0 else payout * RATE_PCT / 100
    fun weeklySuggestion(weekEarnings: Int, thin: Boolean): Int = if (thin) 0 else roundHalfUp(weekEarnings * RATE_PCT / 100.0)
}
