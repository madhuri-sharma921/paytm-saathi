package com.saathi.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fast JVM tests of the product logic. Run with: ./gradlew :app:testDebugUnitTest */
class CoreTest {
    private val w = Sample.worker

    @Test fun pitchDemoOfferMatches() {
        val o = Underwriter.assess(w.history, DataSource.PAYOUT_FEED, true)
        assertTrue(o.eligible)
        assertEquals(3000, o.limit)
        assertEquals(5100, o.avgWeekly)
        val q = Underwriter.quote(3000, o.avgDays)
        assertEquals(45, q.fee)
        assertEquals(3045, q.total)
        assertEquals(39.1, q.aprPct, 0.2)
    }

    @Test fun noConsentNoOffer() {
        assertFalse(Underwriter.assess(w.history, DataSource.PAYOUT_FEED, false).eligible)
    }

    @Test fun bankStatementGivesLowerLimit() {
        assertEquals(1500, Underwriter.assess(w.history, DataSource.ACCOUNT_AGGREGATOR, true).limit)
    }

    @Test fun slowWeekIsThinAndNormalIsNot() {
        assertFalse(ThinWeek.forecast(w.history, 4180).thin)
        assertTrue(ThinWeek.forecast(w.history, 2900).thin)
    }

    @Test fun repaymentClearsExactlyAndNeverExceedsShare() {
        val q = Underwriter.quote(3000, 6.08)
        var adv = Advance("T", q, 0, "SBI")
        var day = 0
        while (adv.status == AdvStatus.ACTIVE && day < 60) {
            val payout = Sample.dailyPayouts[day % Sample.dailyPayouts.size]
            val before = adv.repaid
            adv = Repayment.deduct(adv, day, payout, false)
            assertTrue(adv.repaid - before <= payout * 30 / 100)
            day++
        }
        assertEquals(AdvStatus.CLEARED, adv.status)
        assertEquals(3045, adv.repaid)
    }

    @Test fun coolingOffWaivesFee() {
        val adv = Advance("T", Underwriter.quote(3000, 6.08), 0, "SBI")
        assertEquals(3000, Repayment.cancel(adv, 2)?.second)
        assertEquals(null, Repayment.cancel(adv, 5))
    }

    @Test fun scamShieldCatchesKycAndSparesRealSms() {
        assertEquals(Risk.HIGH, ScamShield.analyze("Someone says my KYC will expire. Is it real?").risk)
        assertEquals(Risk.HIGH, ScamShield.analyze("कोई कह रहा है KYC खत्म हो जाएगा। क्या ये सच है?").risk)
        assertEquals(Risk.LOW, ScamShield.analyze("Your Paytm payout of 640 was credited. Do not share this OTP with anyone.").risk)
        assertTrue(ScamShield.analyze("open https://paytm-kyc.com/x").matched.contains("link"))
    }

    @Test fun hindiVoiceFlowWorksEndToEnd() {
        var s = Engine.start(Lang.EN)
        s = Engine.onText(s, "मुझे पैसे चाहिए")
        assertEquals(Lang.HI, s.lang)
        assertEquals(Pending.ADVANCE, s.pending)
        s = Engine.onText(s, "हां")
        assertTrue(s.advanceActive)
    }

    @Test fun ticketsProgressAndResolveWithin24h() {
        var s = Engine.start(Lang.EN)
        s = Engine.onAction(s, Action.GRIEVANCE)
        s = Engine.advanceHours(s, 8)
        assertEquals(Stage.PLATFORM_REPLIED, s.tickets[0].stage)
        s = Engine.advanceHours(s, 16)
        assertEquals(Stage.RESOLVED, s.tickets[0].stage)
    }
}
