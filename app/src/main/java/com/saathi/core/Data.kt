package com.saathi.core

data class WeekRecord(val earnings: Int, val daysWorked: Int)

/** Where the income signal comes from. Bank statements (Account Aggregator) get a lower starting limit. */
enum class DataSource(val multiplier: Double) { PAYOUT_FEED(1.0), ACCOUNT_AGGREGATOR(0.6) }

/** Demo lever: a rainy / strike week shows how Saathi adapts. */
enum class Scenario { NORMAL, SLOW_WEEK }

data class Worker(
    val name: String,
    val nameHi: String,
    val role: String,
    val city: String,
    val bank: String,
    val history: List<WeekRecord>,
    val normalWeek: WeekRecord,
    val slowWeek: WeekRecord
)

/** All numbers are sample data. They are chosen to match the pitch demo (avg weekly ₹5,100, 6 of 7 days). */
object Sample {
    private val earnings = listOf(5300, 4900, 5200, 4800, 5400, 5100, 4950, 5350, 5250, 5000, 5150, 4800)
    private val days = listOf(6, 6, 7, 6, 6, 6, 5, 7, 6, 6, 6, 6)

    val worker = Worker(
        name = "Ravi",
        nameHi = "रवि",
        role = "Delivery partner",
        city = "Delhi NCR",
        bank = "SBI ••3109",
        history = earnings.indices.map { WeekRecord(earnings[it], days[it]) },
        normalWeek = WeekRecord(4180, 6),
        slowWeek = WeekRecord(2900, 4)
    )

    /** Typical daily payouts used by the "next payout day" simulator. */
    val dailyPayouts = listOf(920, 780, 850, 610, 900, 700, 880, 820, 760, 940, 690, 870)
}
