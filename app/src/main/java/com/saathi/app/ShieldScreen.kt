package com.saathi.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saathi.core.CardKind
import com.saathi.core.Risk
import com.saathi.core.ScamResult
import com.saathi.core.ScamShield
import com.saathi.core.Stage
import com.saathi.core.Ticket
import com.saathi.core.TicketKind
import com.saathi.core.Grievances
import com.saathi.core.inr

private fun dial(ctx: Context, number: String) {
    ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
fun ShieldScreen(vm: SaathiViewModel) {
    val s = vm.state
    val lang = s.lang
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<ScamResult?>(null) }
    var checked by remember { mutableStateOf("") }
    var reportedId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().background(Brand.Bg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Panel {
                PanelTitle(
                    tr(lang, "Scam Shield", "स्कैम शील्ड"),
                    tr(lang, "Paste a message or type what the caller said. Checked on your phone.", "मैसेज चिपकाएं या कॉल करने वाले की बात लिखें। जांच आपके फोन पर होती है।")
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    placeholder = { Text(tr(lang, "e.g. \"Your KYC will expire today, share OTP\"", "जैसे \"आपका KYC आज खत्म होगा, OTP बताएं\""), fontSize = 13.sp) }
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScamShield.samples.forEachIndexed { i, m ->
                        val label = tr(lang, "Example ${i + 1}", "उदाहरण ${i + 1}")
                        GhostButton(label) { text = m.get(lang) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton(tr(lang, "Check it", "जांचें"), enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    result = ScamShield.analyze(text)
                    checked = text
                    reportedId = null
                }
            }
        }

        item {
            val r = result
            if (r != null) {
                val kind = if (r.risk == Risk.LOW) CardKind.OK else CardKind.WARN
                val headline = when (r.risk) {
                    Risk.HIGH -> tr(lang, "Likely scam", "ठगी होने की आशंका")
                    Risk.MEDIUM -> tr(lang, "Be careful", "सावधान रहें")
                    Risk.LOW -> tr(lang, "No scam signs found", "ठगी के संकेत नहीं मिले")
                }
                val color = when (r.risk) { Risk.HIGH -> Brand.Warn; Risk.MEDIUM -> Brand.Amber; Risk.LOW -> Brand.Ok }
                Panel {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(headline, color)
                        Text(tr(lang, "Risk score ${r.score}/100", "जोखिम स्कोर ${r.score}/100"), fontSize = 12.sp, color = Brand.Muted)
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar(r.score / 100f, color)
                    Spacer(Modifier.height(8.dp))
                    if (r.reasons.isNotEmpty()) {
                        Text(tr(lang, "Why I think so", "मुझे ऐसा क्यों लगा"), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Brand.Navy)
                        r.reasons.forEach { Text("• " + it.get(lang), fontSize = 13.sp, color = Color(0xFF26324D), modifier = Modifier.padding(top = 3.dp)) }
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(tr(lang, "What to do", "क्या करें"), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Brand.Navy)
                    r.actions.forEach { Text("• " + it.get(lang), fontSize = 13.sp, color = Color(0xFF26324D), modifier = Modifier.padding(top = 3.dp)) }
                    Spacer(Modifier.height(10.dp))
                    if (r.risk != Risk.LOW) {
                        val rid = reportedId
                        if (rid == null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryButton(tr(lang, "Report to Paytm", "Paytm को रिपोर्ट करें"), modifier = Modifier.weight(1f)) {
                                    vm.reportScam(checked)
                                    reportedId = vm.state.tickets.lastOrNull()?.id
                                }
                                GhostButton(tr(lang, "Call ${ScamShield.HELPLINE}", "${ScamShield.HELPLINE} पर कॉल")) { dial(ctx, ScamShield.HELPLINE) }
                            }
                        } else {
                            AccentCard(
                                tr(lang, "Reported", "रिपोर्ट हो गई"),
                                listOf(tr(lang, "Ticket $rid created. A human agent will update you within 24 hours. Track it in the Help tab.",
                                    "टिकट $rid बना। 24 घंटे में इंसानी एजेंट आपको बताएगा। Help टैब में देखें।")),
                                CardKind.OK
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                tr(lang, "Saathi reports and advises. It does not block calls or numbers.", "साथी रिपोर्ट करती और सलाह देती है। वो कॉल या नंबर ब्लॉक नहीं करती।"),
                fontSize = 11.sp, color = Brand.Muted
            )
        }
    }
}

@Composable
fun HelpScreen(vm: SaathiViewModel) {
    val s = vm.state
    val lang = s.lang
    var amount by remember { mutableStateOf("640") }

    LazyColumn(
        Modifier.fillMaxSize().background(Brand.Bg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Panel {
                PanelTitle(
                    tr(lang, "Something wrong?", "कुछ गड़बड़ है?"),
                    tr(lang, "Every complaint gets a ticket and a ${Grievances.SLA_HOURS}-hour promise.", "हर शिकायत पर टिकट और ${Grievances.SLA_HOURS} घंटे का वादा।")
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { v -> amount = v.filter { it.isDigit() }.take(6) },
                    label = { Text(tr(lang, "Amount involved (₹)", "रकम (₹)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val amt = amount.toIntOrNull() ?: 0
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GhostButton(Grievances.kindLabel(TicketKind.MISSING_PAYOUT).get(lang)) { vm.raiseTicket(TicketKind.MISSING_PAYOUT, amt) }
                    GhostButton(Grievances.kindLabel(TicketKind.WRONG_DEDUCTION).get(lang)) { vm.raiseTicket(TicketKind.WRONG_DEDUCTION, amt) }
                    GhostButton(Grievances.kindLabel(TicketKind.ACCOUNT_BLOCKED).get(lang)) { vm.raiseTicket(TicketKind.ACCOUNT_BLOCKED, amt) }
                }
            }
        }

        if (s.tickets.isNotEmpty()) {
            item {
                Panel {
                    PanelTitle(tr(lang, "Demo: move time forward", "डेमो: समय आगे बढ़ाएं"), tr(lang, "Watch tickets move through the timeline", "देखें टिकट कैसे आगे बढ़ते हैं"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GhostButton("+8 " + tr(lang, "hours", "घंटे")) { vm.advanceHours(8) }
                        GhostButton("+12 " + tr(lang, "hours", "घंटे")) { vm.advanceHours(12) }
                        GhostButton("+24 " + tr(lang, "hours", "घंटे")) { vm.advanceHours(24) }
                    }
                }
            }
        }

        items(s.tickets.reversed().size) { idx ->
            val t = s.tickets.reversed()[idx]
            TicketCard(t, lang)
        }
        if (s.tickets.isEmpty()) {
            item { Text(tr(lang, "No tickets yet.", "अभी कोई टिकट नहीं।"), fontSize = 13.sp, color = Brand.Muted) }
        }
    }
}

@Composable
fun TicketCard(t: Ticket, lang: com.saathi.core.Lang) {
    Panel {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("${t.id} · ${Grievances.kindLabel(t.kind).get(lang)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Brand.Navy)
            Pill(if (t.open) tr(lang, "Open", "खुला") else tr(lang, "Closed", "बंद"), if (t.open) Brand.Amber else Brand.Ok)
        }
        if (t.amount > 0) Text(inr(t.amount), fontSize = 12.sp, color = Brand.Muted)
        Spacer(Modifier.height(8.dp))
        val steps = Grievances.steps(t.kind)
        val current = steps.indexOf(t.stage).coerceAtLeast(0)
        steps.forEachIndexed { i, st ->
            val done = i <= current
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Dot(done, if (st == Stage.RESOLVED) Brand.Ok else Brand.Cyan)
                Text(
                    Grievances.stageName(t.kind, st).get(lang),
                    fontSize = 13.sp,
                    fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal,
                    color = if (done) Color(0xFF14213D) else Brand.Muted,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(Grievances.statusLine(t).get(lang), fontSize = 12.sp, color = Brand.Muted)
        Text(
            tr(lang, "${t.hours}h of ${Grievances.SLA_HOURS}h promise used", "${Grievances.SLA_HOURS} घंटे के वादे में से ${t.hours} घंटे बीते"),
            fontSize = 11.sp, color = Brand.Muted
        )
    }
}
