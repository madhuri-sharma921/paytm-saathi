package com.saathi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.saathi.core.AdvStatus
import com.saathi.core.Cover
import com.saathi.core.DataSource
import com.saathi.core.Effect
import com.saathi.core.Scenario
import com.saathi.core.Underwriter
import com.saathi.core.advanceActive
import com.saathi.core.fmt1
import com.saathi.core.forecast
import com.saathi.core.inr
import com.saathi.core.offer
import com.saathi.core.thisWeek
import com.saathi.core.worker

@Composable
fun MoneyScreen(vm: SaathiViewModel, voice: VoiceIO) {
    val s = vm.state
    val lang = s.lang
    val fc = s.forecast
    val offer = s.offer
    var showKfs by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().background(Brand.Bg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---------- Earnings + forecast ----------
        item {
            Panel {
                PanelTitle(
                    tr(lang, "Your earnings", "आपकी कमाई"),
                    tr(lang, "Last ${s.worker.history.size} weeks and this week", "पिछले ${s.worker.history.size} हफ्ते और यह हफ्ता")
                )
                EarningsChart(s.worker.history.map { it.earnings } + s.thisWeek.earnings, fc.avg)
                Spacer(Modifier.height(8.dp))
                KeyValue(tr(lang, "This week", "यह हफ्ता"), inr(s.thisWeek.earnings), bold = true)
                KeyValue(tr(lang, "Usual week (dashed line)", "सामान्य हफ्ता (बिंदु रेखा)"), inr(fc.avg))
                KeyValue(tr(lang, "Next week forecast", "अगले हफ्ते का अनुमान"), "${inr(fc.predicted)} (${fc.ratioPct}%)")
                Spacer(Modifier.height(6.dp))
                if (fc.thin) {
                    Pill(tr(lang, "Thin week ahead: gentler deductions, auto-save paused", "कम कमाई का हफ्ता: कम कटौती, ऑटो-सेव रुका"), Brand.Amber)
                } else {
                    Pill(tr(lang, "On track", "सही रास्ते पर"), Brand.Ok)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr(lang, "Demo: simulate a slow week", "डेमो: धीमा हफ्ता चलाएं"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(tr(lang, "Rain or a strike. Watch Saathi go gentler.", "बारिश या हड़ताल। देखें साथी कैसे नरम पड़ती है।"), fontSize = 11.sp, color = Brand.Muted)
                    }
                    Switch(checked = s.scenario == Scenario.SLOW_WEEK, onCheckedChange = {
                        vm.setScenario(if (it) Scenario.SLOW_WEEK else Scenario.NORMAL)
                    })
                }
            }
        }

        // ---------- Advance ----------
        item {
            Panel {
                val adv = s.advance
                PanelTitle(tr(lang, "Cash advance", "कैश एडवांस"), tr(lang, "Earnings-backed, no payslip needed", "कमाई पर आधारित, पेस्लिप नहीं चाहिए"))
                if (adv != null && adv.status == AdvStatus.ACTIVE) {
                    val q = adv.quote
                    KeyValue(tr(lang, "Advance", "एडवांस"), inr(q.principal), bold = true)
                    KeyValue(tr(lang, "Repaid so far", "अब तक चुकाया"), "${inr(adv.repaid)} / ${inr(q.total)}")
                    Spacer(Modifier.height(4.dp))
                    ProgressBar(adv.repaid.toFloat() / q.total)
                    Spacer(Modifier.height(6.dp))
                    KeyValue(tr(lang, "Still to repay", "बाकी"), inr(adv.remaining), bold = true)
                    KeyValue(tr(lang, "Deduction rule", "कटौती का नियम"),
                        tr(lang, "max ${inr(q.dailyDeduction)}/day, ≤${q.sharePct}% of payout", "रोज़ अधिकतम ${inr(q.dailyDeduction)}, पेआउट का ≤${q.sharePct}%"))
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(tr(lang, "Next payout day", "अगला पेआउट दिन"), modifier = Modifier.weight(1f)) { vm.nextPayoutDay() }
                        if (adv.cancelWindowOpen(s.day)) {
                            GhostButton(tr(lang, "Cancel (no fee)", "रद्द करें (बिना फीस)")) { vm.cancelAdvance() }
                        }
                    }
                } else if (!offer.eligible) {
                    Text(offer.reason?.get(lang) ?: "", fontSize = 13.sp, color = Brand.Warn)
                } else {
                    var amount by remember(offer.limit) { mutableStateOf(offer.limit) }
                    val amounts = Underwriter.amounts(offer.limit)
                    val q = Underwriter.quote(amount, offer.avgDays)
                    Text(
                        tr(lang, "You can take up to ${inr(offer.limit)}", "आप ${inr(offer.limit)} तक ले सकते हैं"),
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                    )
                    Text(inr(amount), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Brand.Navy)
                    if (amounts.size > 1) {
                        Slider(
                            value = amount.toFloat(),
                            onValueChange = { v -> amount = ((v / Underwriter.STEP).roundToInt() * Underwriter.STEP).coerceIn(Underwriter.MIN_LIMIT, offer.limit) },
                            valueRange = Underwriter.MIN_LIMIT.toFloat()..offer.limit.toFloat(),
                            steps = amounts.size - 2
                        )
                    }
                    KeyValue(tr(lang, "Fee", "फीस"), inr(q.fee))
                    KeyValue(tr(lang, "You repay", "आप चुकाएंगे"), inr(q.total), bold = true)
                    KeyValue(tr(lang, "Cost per year (APR)", "सालाना खर्च (APR)"), "${fmt1(q.aprPct)}%")
                    KeyValue(tr(lang, "Repaid over about", "चुकौती करीब"), tr(lang, "${q.tenorDays} days", "${q.tenorDays} दिन"))
                    Spacer(Modifier.height(8.dp))
                    Text(tr(lang, "Why this limit", "लिमिट क्यों"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Brand.Navy)
                    offer.factors.forEach { f ->
                        val mark = when (f.effect) { Effect.POSITIVE -> "✓"; Effect.NEGATIVE -> "↓"; Effect.NEUTRAL -> "•" }
                        val c = when (f.effect) { Effect.POSITIVE -> Brand.Ok; Effect.NEGATIVE -> Brand.Amber; Effect.NEUTRAL -> Brand.Muted }
                        Row(Modifier.padding(top = 3.dp)) {
                            Text(mark, color = c, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 6.dp))
                            Text("${f.label.get(lang)}: ${f.value.get(lang)}", fontSize = 12.sp, color = Color(0xFF26324D))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(tr(lang, "Review & accept", "देखें और लें"), modifier = Modifier.weight(1f)) { showKfs = true }
                    }
                    if (showKfs) {
                        KfsDialog(
                            lang = lang,
                            principal = amount,
                            avgDays = offer.avgDays,
                            bank = s.worker.bank,
                            voice = voice,
                            onAccept = { showKfs = false; vm.acceptAdvance(amount) },
                            onDismiss = { showKfs = false }
                        )
                    }
                }
                if (adv != null && adv.status != AdvStatus.ACTIVE) {
                    Spacer(Modifier.height(6.dp))
                    Pill(
                        if (adv.status == AdvStatus.CLEARED) tr(lang, "Last advance: fully repaid", "पिछला एडवांस: पूरा चुका") else tr(lang, "Last advance: cancelled, no fee", "पिछला एडवांस: रद्द, बिना फीस"),
                        Brand.Ok
                    )
                }
            }
        }

        // ---------- Last payout day ----------
        item {
            val d = vm.lastDay
            if (d != null) {
                Panel {
                    PanelTitle(tr(lang, "Payout day ${d.day}", "पेआउट दिन ${d.day}"))
                    KeyValue(tr(lang, "Payout", "पेआउट"), inr(d.payout))
                    KeyValue(tr(lang, "Advance deduction", "एडवांस कटौती"), "- ${inr(d.deducted)}")
                    KeyValue(tr(lang, "Daily cover", "रोज़ का बीमा"), "- ${inr(d.premium)}")
                    KeyValue(tr(lang, "Auto-saved", "ऑटो-सेव"), "- ${inr(d.saved)}")
                    KeyValue(tr(lang, "You keep", "आपके पास"), inr(d.takeHome), bold = true)
                    if (d.thin) Pill(tr(lang, "Thin week: I took less and skipped saving", "कम कमाई का हफ्ता: कम काटा, बचत छोड़ी"), Brand.Amber)
                }
            } else if (!s.advanceActive) {
                PrimaryButton(tr(lang, "Simulate a payout day", "एक पेआउट दिन चलाएं"), modifier = Modifier.fillMaxWidth()) { vm.nextPayoutDay() }
            }
        }

        // ---------- Cover ----------
        item {
            Panel {
                PanelTitle(tr(lang, "Daily accident cover", "रोज़ का दुर्घटना बीमा"), tr(lang, "${inr(Cover.PREMIUM_PER_DAY)} only on days you work", "${inr(Cover.PREMIUM_PER_DAY)} सिर्फ काम वाले दिन"))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr(lang, "Accident up to ₹2 lakh · Hospital ${inr(Cover.HOSPITAL)}", "दुर्घटना ₹2 लाख तक · अस्पताल ${inr(Cover.HOSPITAL)}"), fontSize = 13.sp)
                        Text(tr(lang, "This week it would cost ${inr(Cover.weeklyCost(s.thisWeek.daysWorked))}", "इस हफ्ते का खर्च ${inr(Cover.weeklyCost(s.thisWeek.daysWorked))}"), fontSize = 12.sp, color = Brand.Muted)
                    }
                    Switch(checked = s.coverOn, onCheckedChange = { vm.setCover(it) })
                }
                if (s.coverOn) {
                    Spacer(Modifier.height(4.dp))
                    KeyValue(tr(lang, "Days covered", "बीमा वाले दिन"), "${s.coverDays}")
                    KeyValue(tr(lang, "Premium paid", "प्रीमियम दिया"), inr(s.coverPaid))
                }
            }
        }

        // ---------- Savings ----------
        item {
            Panel {
                PanelTitle(tr(lang, "Rainy-day pot", "बरसात का खाता"), tr(lang, "Phase 2 preview · 3% of each payout, skipped in thin weeks", "फेज़ 2 झलक · हर पेआउट का 3%, कम कमाई वाले हफ्ते में नहीं"))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(inr(s.savingsBalance), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Brand.Navy)
                        Text(tr(lang, "Withdraw any time, arrives in 1 working day", "कभी भी निकालें, 1 कार्य-दिवस में"), fontSize = 12.sp, color = Brand.Muted)
                    }
                    Switch(checked = s.savingsOn, onCheckedChange = { vm.setSavings(it) })
                }
            }
        }

        // ---------- Privacy ----------
        item {
            Panel {
                PanelTitle(tr(lang, "Your data, your control", "आपका डेटा, आपका नियंत्रण"), tr(lang, "DPDP consent · you can withdraw any time", "DPDP सहमति · कभी भी वापस ले सकते हैं"))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(lang, "Let Saathi read my payouts", "साथी को मेरे पेआउट देखने दें"), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(checked = s.consent, onCheckedChange = { vm.setConsent(it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr(lang, "Income from bank statement instead", "आमदनी बैंक स्टेटमेंट से"), fontSize = 13.sp)
                        Text(tr(lang, "Lower starting limit (no platform feed)", "शुरुआती लिमिट कम (प्लेटफॉर्म फीड नहीं)"), fontSize = 11.sp, color = Brand.Muted)
                    }
                    Switch(checked = s.source == DataSource.ACCOUNT_AGGREGATOR, onCheckedChange = {
                        vm.setSource(if (it) DataSource.ACCOUNT_AGGREGATOR else DataSource.PAYOUT_FEED)
                    })
                }
            }
        }

        // ---------- Activity ----------
        item {
            if (s.log.isNotEmpty()) {
                Panel {
                    PanelTitle(tr(lang, "Activity", "गतिविधि"))
                    s.log.takeLast(6).reversed().forEach { Text("• " + it.get(lang), fontSize = 12.sp, color = Color(0xFF26324D), modifier = Modifier.padding(top = 2.dp)) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Key Fact Statement: everything the worker must see before accepting. Can be read aloud in their language. */
@Composable
fun KfsDialog(
    lang: com.saathi.core.Lang,
    principal: Int,
    avgDays: Double,
    bank: String,
    voice: VoiceIO,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    val q = Underwriter.quote(principal, avgDays)
    var agreed by remember { mutableStateOf(false) }
    val spoken = tr(
        lang,
        "You get ${inr(q.principal)}. You repay ${inr(q.total)}, that is a fee of ${inr(q.fee)}. The cost is ${fmt1(q.aprPct)} percent a year. " +
            "Up to ${inr(q.dailyDeduction)} is taken from each payout, never more than ${q.sharePct} percent of a day's payout. You can cancel within ${q.coolingDays} days with no fee.",
        "आपको ${inr(q.principal)} मिलेंगे। आप ${inr(q.total)} चुकाएंगे, यानी ${inr(q.fee)} की फीस। सालाना खर्च ${fmt1(q.aprPct)} प्रतिशत है। " +
            "हर पेआउट से ज़्यादा से ज़्यादा ${inr(q.dailyDeduction)} कटेंगे, किसी दिन के पेआउट के ${q.sharePct} प्रतिशत से ज़्यादा नहीं। ${q.coolingDays} दिन में बिना फीस रद्द कर सकते हैं।"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Key fact statement", "मुख्य जानकारी"), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                KeyValue(tr(lang, "Amount you get", "आपको मिलेगा"), inr(q.principal), bold = true)
                KeyValue(tr(lang, "Fee (one time)", "फीस (एक बार)"), inr(q.fee))
                KeyValue(tr(lang, "Total to repay", "कुल चुकाना"), inr(q.total), bold = true)
                KeyValue(tr(lang, "Annual cost (APR)", "सालाना खर्च (APR)"), "${fmt1(q.aprPct)}%")
                KeyValue(tr(lang, "Repaid over about", "चुकौती करीब"), tr(lang, "${q.tenorDays} days", "${q.tenorDays} दिन"))
                KeyValue(tr(lang, "Taken per payout", "हर पेआउट से"), tr(lang, "≤ ${inr(q.dailyDeduction)} and ≤ ${q.sharePct}%", "≤ ${inr(q.dailyDeduction)} और ≤ ${q.sharePct}%"))
                KeyValue(tr(lang, "Cancel within", "रद्द करें"), tr(lang, "${q.coolingDays} days, no fee", "${q.coolingDays} दिन में, बिना फीस"))
                KeyValue(tr(lang, "Paid to", "रकम जाएगी"), bank)
                KeyValue(tr(lang, "Lender", "ऋणदाता"), tr(lang, "Partner NBFC (sample)", "साझेदार NBFC (नमूना)"))
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(lang, "No penalty fee if a day is slow: repayment simply stretches.", "कमाई कम वाले दिन कोई जुर्माना नहीं: चुकौती बस लंबी हो जाती है।"),
                    fontSize = 12.sp, color = Brand.Muted
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = agreed, onCheckedChange = { agreed = it })
                    Text(
                        tr(lang, "I have read this and agree", "मैंने पढ़ लिया और सहमत हूं"),
                        fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp)
                    )
                }
                TextButton(onClick = { voice.speak(spoken, lang) }) { Text("🔊 " + tr(lang, "Read aloud", "बोलकर सुनाएं")) }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept, enabled = agreed) { Text(tr(lang, "Accept ${inr(q.principal)}", "${inr(q.principal)} लें")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(lang, "Not now", "अभी नहीं")) } }
    )
}
