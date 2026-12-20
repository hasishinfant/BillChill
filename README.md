# BillChill

Your phone reads the electricity meter, learns what your AC really costs, and plans each night so your bill stays inside the free limit.

Built solo for the iQOO Builders Cup, India Edition, Smart Living track. The prototype runs on a Samsung Galaxy M35.

## The problem

BillChill is built for Gruha Jyothi homes in Karnataka. The scheme makes the bill free up to each family's own entitlement, at most 200 units a month, and charges all of it once the family goes over. The entitlement comes from the family's past use, so a family that buys its first AC is judged against a year without one.

The same app works with other states' rules. It was tested in a home in Tamil Nadu, which has the same kind of cliff: bills come every two months, homes using up to 500 units get 200 units free and homes above 500 get only 100, and units above 500 cost Rs 9.10 instead of Rs 6.90 (TNERC Tariff Order No. 7 of 2026; free units as reported by DT Next). Setup asks for the state, and the cycle and the line to stay under follow from it.

The AC is usually what pushes a family over the line. Nobody in the house can see halfway through the cycle where the bill is heading, and an ordinary AC knows nothing about units or limits. Families find out when the bill arrives, when nothing is left to change.

## What the prototype does today

1. **Setup** asks where you live (Karnataka, Tamil Nadu or your own limit), which sets the billing cycle (60 or 30 days), then the meter reading on your last bill, how many days ago it was taken, and your usual AC night. A made-up sample home is there for trying the app, and is labelled wherever it shows.
2. **Home** shows units used so far, the end-of-cycle projection and the limit. Each meter scan on a new day lets the app learn how much everything except the AC uses.
3. **Scan meter** reads the kWh value with the camera (ML Kit, offline). You confirm or correct it, and the app warns if the reading looks implausible.
4. **Watt Check** counts the blinking pulse LED on the meter for 60 seconds and computes the power draw: `watts = 3,600,000 × intervals ÷ (pulses per kWh × seconds)`. It counts twice, once with the AC off and once with it on, and saves the difference as the AC's own draw at that temperature, a point on its cost curve. A Blink button lets you tap along if the camera can't see the LED.
5. **Ask** takes a request in English, Hinglish, Kannada-English or Tamil-English, typed or spoken, such as "free bill chahiye, par neend kharab nahi honi chahiye" or, in Tamil-English, "bill 500 units kulla irukkanum, nalla thoonganum" (keep the bill under 500 units, and let us sleep well). It turns the request into constraints (temperature, sleep mode, earliest off time), has the calculator check every candidate plan, and shows up to three that keep the cycle under the limit. The steps are visible, so you can see what was asked and what was calculated.
6. **Apply** sends the chosen plan to a **simulated AC** on screen, with a beep when the command arrives.
7. **Rupees and tonight's budget.** Home shows the date the family crosses the line at the usual pace, the bill in rupees, and how many AC units a night still keep them under. Tamil Nadu uses the official slab rates and the 200/100 free-unit rule (going from 500 to 501 units costs about Rs 504 more); Karnataka uses the price per unit the family types from their bill. Each plan says how many rupees it saves.
8. **Bedtime nudge.** Fifteen minutes before bedtime the phone shows tonight's plan with an Apply button, so nobody has to open the app.
9. **Read aloud and share.** The plan is read aloud in the language the request was written in (Tamil, Kannada, Hindi or English, with the phone's own voices) and can be shared on WhatsApp to whoever holds the remote.

The language side only chooses. Every number you see comes from the calculator, which is tested code.

## What is real and what is not

| Part | State |
|---|---|
| Calculator: plan search, sleep ramp, end-of-cycle projection | Working. 85 unit tests pass across the calculator, parser, pulse detector, meter text and IR encoder |
| Request understanding, English, Hinglish and Tamil-English | Working, keyword parser. Fully correct on 191 of 198 labelled requests (96%), a set it was tuned on. On 44 fresh phrasings written afterwards it scored 86% before fixes, so expect roughly that on new requests. Tamil-English: it scored 25% on 40 hand-written requests (`tamil.tsv`) before Tamil words were added, then 100%; on 20 fresh ones written afterwards (`tamil_fresh.tsv`) it scored 60% before fixes and 100% after. All Tamil requests were written by the developer, not by Tamil Nadu families, so the real rate on new phrasings is closer to the 60% |
| Scan meter | Built, not yet tested on a real meter |
| Watt Check | Built, pulse detector unit-tested on synthetic signals, not yet tested on a real meter |
| Voice input | Built on Android's speech recognizer, not yet tested on the phone |
| Rupees, bedtime nudge, read aloud, share | Rupee and budget arithmetic is unit-tested. On the phone: the bedtime notification posted ("Tonight: 24°C, sleep mode, off 04:30") and its Apply button reached the AC, and plans showed in Tamil and Kannada script. Read aloud started speaking Kannada with the phone's own voice (the phone was muted, so not heard). Share is not tested |
| Look | Every screen is drawn like an AC remote: grey body, round labelled keys, an orange LCD with seven-segment digits drawn on a Canvas (no image assets). Checked on the phone for Home, Ask, the AC screen, Scan meter (including the far-from-last-reading warning), Watt Check (start, restart, manual blinks), Settings and Setup, with no crashes |
| AC control | **Simulated on this phone.** The Galaxy M35 has no IR blaster. An IR path exists (`android/ir`, a Kotlin port of the Hitachi AC1 encoder from IRremoteESP8266, checked byte for byte against its upstream test frames), and the app uses it automatically on a phone that has an IR emitter. The test AC is a York 2-ton, whose remote protocol is not identified yet, so this has never moved a real AC |
| On-device language model | **Built, never run on a phone yet, and it does not decide.** Qwen2.5 0.5B through MediaPipe; the model file (about 550 MB) is imported once in Settings. Measured on a Mac with the 4-bit build of the same model and prompt (`tools/eval_llm.py`), it got all three fields right on 36% of the 198 tuned requests and 25% of the 44 fresh ones, against 96% and 97% for the keyword parser. Letting it override the parser, or fill gaps the parser left, scored below the parser alone. So the parser decides, and the model reads each request as a visible check: the plan screen says whether they agree. Qwen2.5 1.5B did better (60% and 50%) but still below the parser on every field and every policy, so the app keeps the 0.5B model as an optional check |
| Database | Not built. Settings and readings are kept in SharedPreferences |
| Thermal checks, ESP32 demo prop | Not built |

Planned for the Final round on an iQOO 16: real IR control (`ConsumerIrManager`, with AC encoders ported from IRremoteESP8266), and an on-device model for requests the keyword parser can't read. The app talks to the AC through an `AcLink` interface, so swapping the simulator for IR does not touch the planner.

## Where the numbers come from

| Number | Value | Source |
|---|---|---|
| Tamil Nadu cycle and slab line | 60 days; 0-400, 401-500, 501-600 kWh slabs at Rs 5.10, 6.90, 9.10 (before subsidy) | [TNERC Tariff Order No. 7 of 2026, 07-12-2026](https://tnerc.tn.gov.in/Orders/files/TO-Suo-motu%20O071220261822.pdf), LT-IA Domestic. The order says domestic tariffs are partly subsidised by the state; free units come from a separate government subsidy (next row) |
| Tamil Nadu free units | 200 free up to 500 units every two months, 100 above 500, from 10 May 2026 | [DT Next](https://www.dtnext.in/news/tamilnadu/free-power-supply-up-to-200-units-to-benefit-146-cr-domestic-consumers), [SolarQuarter](https://solarquarter.com/2026/05/29/tnerc-approves-%e2%82%b91545-14-crore-subsidy-as-tamil-nadu-expands-free-electricity-benefit-up-to-500-units/) (news reports; the government order was not found) |
| Karnataka Gruha Jyothi | 30 days; free up to the family's 2022-23 average + 10%, at most 200 units | [Deccan Herald](https://www.deccanherald.com/india/karnataka/enrolment-for-gruha-jyoti-free-power-scheme-to-start-on-june-15-karnataka-energy-minister-1225628.html). A news report: no official order was found, so the family types the entitlement printed on their bill |
| AC energy per degree | about 6% less per °C warmer | Bureau of Energy Efficiency, via [Ministry of Power (PIB)](https://pib.gov.in/PressReleasePage.aspx?PRID=1537124). Used only until Watt Check measures the family's own AC |
| Everything except the AC, per day | 3.15 units, until two meter scans on different days replace it | Median over 84 homes of each home's November-February daily use, [CEEW smart-meter data](https://dataverse.harvard.edu/dataset.xhtml?persistentId=doi:10.7910/DVN/GOCHJH), Mathura and Bareilly (UP), 2019-21. Summer months run near 10 units a day in the same homes. Recompute with `tools/ceew_baseline.py`. These are UP homes, not Tamil Nadu ones; no public Tamil Nadu or Karnataka household dataset was found |
| AC rated draw | 2,200 W for a 2-ton split | A starting value; Watt Check replaces it with a measurement |

No model is trained on this data. The plan comes from arithmetic on the family's own meter, and the public numbers above are only where it starts.

## Why a phone, and why on-device

The job needs a camera at the meter and a microphone at bedtime, and later an IR blaster to act as the AC's remote. A website can't do that.

The app has no INTERNET permission. Meter readings taken over weeks show when a family is home and when the house is empty, so they never leave the phone.

## Built with

Kotlin, Jetpack Compose (Material 3), CameraX, Google ML Kit text recognition (bundled, offline), MediaPipe LLM Inference (optional on-device model), Android SpeechRecognizer, JUnit. The calculator, parser, pulse detector and meter-text logic live in a pure Kotlin module (`android/core`) with no Android dependencies, so they are tested on a laptop.

## Run it

Needs Android Studio (or JDK 17+ and the Android SDK, API 37) and an Android 12+ phone.

```
cd android
./gradlew :ir:test :core:test   # 85 tests
./gradlew :app:assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
```

A debug APK is also attached to the latest GitHub Release, once published.

## Repository

```
android/ir     Hitachi AC1 IR encoder, ported from IRremoteESP8266 (LGPL-2.1), own module
android/core   calculator, parser, schemes and sources, pulse detector, meter text, AcLink (pure Kotlin, tested)
android/app    Compose app: setup, home, scan, Watt Check, ask, simulated AC, settings
tools/eval_llm.py  scores a local language model against the request sets
tools/ceew_baseline.py  recomputes the non-AC daily use from CEEW smart-meter data
PRD.md         problem, users, targets, constraints, business
DESIGN.md      architecture, calculator, Watt Check, agent, test plan
NOTICE.md      third-party code and licences
BillChill.pdf  original design document
```

## Credits

BillChill builds on open-source work, listed with licences in [NOTICE.md](NOTICE.md).
