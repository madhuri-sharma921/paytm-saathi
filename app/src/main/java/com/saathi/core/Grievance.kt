package com.saathi.core

enum class TicketKind { MISSING_PAYOUT, WRONG_DEDUCTION, ACCOUNT_BLOCKED, OTHER, SCAM_REPORT }

enum class Stage { RAISED, FORWARDED, PLATFORM_REPLIED, HUMAN_AGENT, RESOLVED }

/**
 * A tracked complaint with a 24-hour promise. [hours] is simulated time since it was raised.
 * The timeline is scripted for the demo: in production it would be driven by platform and agent webhooks.
 */
data class Ticket(
    val no: Int,
    val kind: TicketKind,
    val amount: Int,
    val hours: Int = 0
) {
    val id: String get() = "#SH-$no"
    val stage: Stage get() = Grievances.stageAt(kind, hours)
    val open: Boolean get() = stage != Stage.RESOLVED
}

object Grievances {
    const val SLA_HOURS = 24

    fun stageAt(kind: TicketKind, h: Int): Stage = when (kind) {
        TicketKind.MISSING_PAYOUT -> when {
            h >= 12 -> Stage.RESOLVED
            h >= 8 -> Stage.PLATFORM_REPLIED
            h >= 1 -> Stage.FORWARDED
            else -> Stage.RAISED
        }
        TicketKind.SCAM_REPORT -> when {
            h >= 24 -> Stage.RESOLVED
            h >= 12 -> Stage.HUMAN_AGENT
            h >= 1 -> Stage.FORWARDED
            else -> Stage.RAISED
        }
        else -> when {   // platform does not confirm: a human agent steps in before the 24h promise ends
            h >= 24 -> Stage.RESOLVED
            h >= 20 -> Stage.HUMAN_AGENT
            h >= 1 -> Stage.FORWARDED
            else -> Stage.RAISED
        }
    }

    fun kindLabel(k: TicketKind): Msg = when (k) {
        TicketKind.MISSING_PAYOUT -> Msg("Missing payout", "पेआउट नहीं आया")
        TicketKind.WRONG_DEDUCTION -> Msg("Wrong deduction", "गलत कटौती")
        TicketKind.ACCOUNT_BLOCKED -> Msg("Account blocked", "खाता बंद")
        TicketKind.OTHER -> Msg("Other issue", "दूसरी समस्या")
        TicketKind.SCAM_REPORT -> Msg("Scam report", "ठगी की रिपोर्ट")
    }

    /** The four steps shown on a ticket's timeline. */
    fun steps(kind: TicketKind): List<Stage> =
        if (kind == TicketKind.MISSING_PAYOUT) listOf(Stage.RAISED, Stage.FORWARDED, Stage.PLATFORM_REPLIED, Stage.RESOLVED)
        else listOf(Stage.RAISED, Stage.FORWARDED, Stage.HUMAN_AGENT, Stage.RESOLVED)

    fun stageName(kind: TicketKind, stage: Stage): Msg = when (stage) {
        Stage.RAISED -> Msg("Raised", "दर्ज हुआ")
        Stage.FORWARDED -> if (kind == TicketKind.SCAM_REPORT)
            Msg("Sent to Paytm fraud team", "Paytm फ्रॉड टीम को भेजा")
        else Msg("Sent to the platform", "प्लेटफॉर्म को भेजा")
        Stage.PLATFORM_REPLIED -> Msg("Platform confirmed: payout released", "प्लेटफॉर्म ने माना: पेआउट जारी")
        Stage.HUMAN_AGENT -> Msg("With a human agent", "इंसानी एजेंट के पास")
        Stage.RESOLVED -> Msg("Resolved", "समाधान हो गया")
    }

    fun stageLabel(t: Ticket): Msg = stageName(t.kind, t.stage)

    /** Plain-language status line used by the voice agent. */
    fun statusLine(t: Ticket): Msg = when (t.stage) {
        Stage.RAISED, Stage.FORWARDED ->
            if (t.kind == TicketKind.SCAM_REPORT)
                Msg("Status: sent to Paytm's fraud team, a human agent will update you within 24 hours.",
                    "स्थिति: Paytm की फ्रॉड टीम को भेजा गया, 24 घंटे में इंसानी एजेंट आपको बताएगा।")
            else
                Msg("Status: raised with the platform, reply expected within 24 hours.",
                    "स्थिति: प्लेटफॉर्म को भेजा गया, 24 घंटे में जवाब आएगा।")
        Stage.PLATFORM_REPLIED ->
            Msg("Status: the platform confirmed your ${inr(t.amount)} payout is released. It will reach your bank soon.",
                "स्थिति: प्लेटफॉर्म ने माना कि आपका ${inr(t.amount)} का पेआउट जारी हो गया है। जल्द बैंक में आएगा।")
        Stage.HUMAN_AGENT ->
            Msg("Status: the platform did not confirm in time, so a human agent has taken over.",
                "स्थिति: प्लेटफॉर्म ने समय पर नहीं माना, इसलिए इंसानी एजेंट ने मामला ले लिया है।")
        Stage.RESOLVED ->
            Msg("Status: resolved. Thank you for your patience.", "स्थिति: समाधान हो गया। धैर्य के लिए धन्यवाद।")
    }
}
