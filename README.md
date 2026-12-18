# Paytm Saathi: working prototype

Voice-first credit and protection for gig workers (Team MS, Paytm hackathon finale).
A worker speaks in Hindi or English and gets: an earnings-backed cash advance with the price shown upfront, pay-per-day accident cover,
a scam check, and a complaint ticket with a 24-hour promise. Auto-save is shown as a phase 2 preview, as in the pitch.

Everything runs on **sample data** (worker "Ravi", 12 weeks of payouts, average ₹5,100). Platform replies, lender and insurer are simulated.

## Three ways to see it

| | What | How |
|---|---|---|
| **A. Browser demo (fastest, no install)** | Same engine as the app, compiled to JavaScript, one file | Open `web/dist/Saathi-demo.html` in **Chrome or Edge** |
| **B. Android app (Kotlin + Jetpack Compose)** | The real prototype: mic, spoken replies, 4 tabs | Open this folder in Android Studio, press Run (steps below) |
| **C. Engine checks** | 56 checks on the product logic | `./verify/run.sh` (needs only `kotlinc`) |

## A. Browser demo

1. Double-click `web/dist/Saathi-demo.html` (Chrome or Edge recommended, for the mic).
2. Allow the microphone when asked, press 🎤, say **"mujhe paise chahiye"** or **"I need cash till payday"**.
   Firefox and Safari have no speech recognition: the mic then plays a scripted phrase so the demo never stalls.
3. Follow the 5 steps in the right-hand panel. A full 3-minute stage script is in `docs/DEMO-SCRIPT.md`.

Rebuild after changing the Kotlin engine: `web/build.sh` (needs `kotlinc` 2.0.x).

## B. Android app

**You need:** Android Studio (any recent version), JDK 17 or newer (the bundled one is fine), internet for the first Gradle sync.

1. Android Studio > **Open** > select this folder (`Saathi`). Wait for Gradle sync. If it offers an "AGP upgrade", you can decline.
2. Pick a device: a real phone (USB debugging on) or an emulator with **Google Play** images (API 26+).
3. Press **Run ▶**. First launch asks for the microphone.
4. Command line instead: `./gradlew :app:assembleDebug` then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
5. Unit tests: `./gradlew :app:testDebugUnitTest`.

**Voice notes (Android):**
- Speech input uses the phone's Google speech service, so the phone needs internet for Hindi. The emulator may not have it: type instead, the text box works the same.
- Spoken replies use Android text-to-speech. If Hindi is silent: Settings > System > Languages > Text-to-speech > install **Hindi (India)** voice data.
- 🔊 / 🔇 in the header turns spoken replies on or off.

**What to try (same on both):**
1. **Saathi tab:** tap the mic and say *"mujhe paise chahiye"*. The app switches to Hindi, makes the offer, and reads it aloud. Say *"haan"* to accept.
2. **Money tab:** the earnings chart, next-week forecast, and *why* the limit is ₹3,000. **Review & accept** shows the key fact statement (fee ₹45, APR 39.1%) and can read it aloud.
   Press **Next payout day** a few times: deductions come out of each payout, never more than 30%. Switch on **slow week** and watch deductions drop to 20% and auto-save pause.
3. **Shield tab:** try the four examples, or paste any message. You get a score, plain-language reasons, a one-tap report and the 1930 helpline.
4. **Help tab:** raise a complaint, press **+8 hours**, **+24 hours**: the ticket moves to resolved inside the promised 24 hours.

## How it maps to the pitch

| Pitch promise | Where it lives |
|---|---|
| Voice agent in the worker's language | `VoiceIO.kt` (speech in/out), `Intents.kt` (Hindi, English, Hinglish), `Texts.kt` (all copy in both languages) |
| Underwrites from consented payout data, no payslip or bureau | `Underwriting.kt`: limit from average earnings, days worked, stability and data source; every factor is shown to the worker |
| Visible APR and reasons, key fact statement | Offer card and key-fact dialog: ₹3,000 · fee ₹45 · repay ₹3,045 · 39.1% a year · about 14 days |
| Predicts thin weeks and adjusts repayment | `ThinWeek` forecast; `Repayment.deduct` takes 30% of a payout, 20% in a thin week; slow days stretch repayment with no penalty fee |
| Cooling-off | Cancel within 3 days: fee waived |
| Pay-per-day accident cover | ₹7 only on days worked (`Cover`, charged in the payout-day simulator) |
| Scam shield: flags links and KYC calls, explains, reports, points to 1930, does not block calls | `ScamShield.kt` |
| Grievance with a 24-hour promise and human fallback | `Grievance.kt` and the Help tab |
| DPDP consent, lower limit on bank-statement data | Consent switch and "bank statement" switch in the Money tab |
| Auto-savings (phase 2) | Shown as a preview: 3% of each payout, skipped in thin weeks |

## What is real and what is simulated (say this out loud on stage)

- **Real and tested:** the underwriting maths, price and APR, repayment rules, thin-week forecast, scam scoring, intent matching, ticket timeline. They are plain Kotlin in `app/src/main/java/com/saathi/core/`, shared by the app and the browser demo.
- **Real on Android:** microphone input, spoken replies, Hindi/English switching.
- **Simulated:** payout feed and bank, the lender (NBFC), the insurer and broker, platform replies to tickets, money movement, time (the "next payout day" and "+hours" buttons).
- **The "AI" is transparent statistics and rules on purpose** (every decision must be explainable to a worker). `Underwriter.assess`, `ThinWeek.forecast`, `ScamShield.analyze` and `Intents.classify` are single functions you can swap for a learned model, an LLM or Bhashini without touching the UI.

## Two corrections to the earlier prototype (so the demo matches the pitch)

1. The old screens showed a **₹90 fee** on ₹3,000. The pitch says **₹45 fee, about 39% APR**. ₹90 would be about 78% APR. The app now computes ₹45 and 39.1%.
2. The old Scam Shield said it would **"block the number"**. The pitch says Saathi reports to Paytm's fraud team and points to 1930 and **does not block calls**. The app now says exactly that.

Have your compliance reading checked before the finale: the cooling-off wording and the key fact statement fields are product design here, not legal text.

## Project layout

```
app/src/main/java/com/saathi/core/   pure Kotlin engine (no Android imports)
app/src/main/java/com/saathi/app/    Compose UI, ViewModel, voice
app/src/test/                        JUnit tests of the engine
verify/                              CoreCheck.kt + run.sh (56 checks, kotlinc only)
web/                                 browser demo: template, Kotlin/JS facade, build.sh, e2e-test.py, dist/Saathi-demo.html
docs/                                pitch, demo script, screenshots of the browser demo
```
