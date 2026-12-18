package com.saathi.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.saathi.core.Action
import com.saathi.core.DataSource
import com.saathi.core.DayResult
import com.saathi.core.Engine
import com.saathi.core.Lang
import com.saathi.core.Scenario
import com.saathi.core.State
import com.saathi.core.TicketKind

/** Thin wrapper: all product logic lives in com.saathi.core.Engine (pure Kotlin, unit tested). */
class SaathiViewModel : ViewModel() {
    var state by mutableStateOf(Engine.start(Lang.EN))
        private set
    var lastDay by mutableStateOf<DayResult?>(null)
        private set

    fun setLang(l: Lang) { state = Engine.setLang(state, l) }
    fun act(a: Action) { state = Engine.onAction(state, a) }
    fun say(text: String) { state = Engine.onText(state, text) }

    fun acceptAdvance(principal: Int) { state = Engine.acceptAdvance(state, principal) }
    fun cancelAdvance() { state = Engine.cancelAdvance(state) }
    fun setCover(on: Boolean) { state = Engine.setCover(state, on) }
    fun setSavings(on: Boolean) { state = Engine.setSavings(state, on) }
    fun setConsent(on: Boolean) { state = Engine.setConsent(state, on) }
    fun setSource(src: DataSource) { state = Engine.setSource(state, src) }
    fun setScenario(sc: Scenario) { state = Engine.setScenario(state, sc) }

    fun nextPayoutDay() {
        val (s, r) = Engine.nextPayoutDay(state)
        state = s
        lastDay = r
    }

    fun reportScam(text: String) { state = Engine.reportScam(state, text) }
    fun raiseTicket(kind: TicketKind, amount: Int) { state = Engine.raiseTicket(state, kind, amount) }
    fun advanceHours(h: Int) { state = Engine.advanceHours(state, h) }
}
