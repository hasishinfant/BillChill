# BillChill

**Your phone reads the electricity meter, measures what your AC really draws, and plans each night so the bill stays inside the free-unit limit.**

Built solo by Hasish Infant for the iQOO Builders Cup, India Edition (Smart Living track). Native Android, fully offline, tested on a Samsung Galaxy M35.

**▶ [Watch the 1:40 live demo](docs/demo/BillChill-demo.mp4)**: the real app on a Galaxy M35, from launch to the AC, with no edits to the app.

[![BillChill live demo, 1:40](docs/demo/demo-thumbnail.jpg)](docs/demo/BillChill-demo.mp4)

[Live demo video](docs/demo/BillChill-demo.mp4) · [Download the prototype APK](https://github.com/hasishinfant/reskill/releases/tag/v0.1-prototype) · [Architecture](#architecture) · [What is real and what is not](#what-is-real-and-what-is-not) · [The numbers](#the-numbers)

![BillChill user flow: Home, Watt Check, Ask, checked plans, AC remote](docs/img/user-flow.png)

## The problem

Karnataka's Gruha Jyothi scheme makes a home's electricity free up to its own entitlement: the 2022-23 monthly average plus 10%, at most 200 units. Above that, the family pays for every unit over the line. The entitlement comes from the family's past, so a home that buys its first AC is measured against a year without one.

The AC is what pushes most of these homes over. Halfway through the month nobody can see where the bill is heading, and the AC itself knows nothing about units or limits. The family finds out when the bill arrives, when there is nothing left to change.

Tamil Nadu has the same kind of cliff on a two-month cycle. A home that uses up to 500 units gets 200 units free; above 500 it gets only 100 free, and units above 500 cost ₹8.80 or more instead of ₹6.65. Going from 500 to 501 units costs about ₹504 more. BillChill is built for Gruha Jyothi homes and was tested in the developer's own Tamil Nadu home, which has this cliff.

## The solution

BillChill turns the phone into the family's energy meter reader and AC planner:

1. It **reads the meter** with the camera, so it knows how many units are used so far and where the cycle is heading.
2. It **measures the AC's real draw** by counting the meter's pulse LED, once with the AC off and once with it on (Watt Check). No smart plug, no extra hardware.
3. The family **asks in their own words**, in English, Hinglish, Tamil-English or Kannada-English, typed or spoken: "free bill chahiye, par neend kharab nahi honi chahiye", "Amma ku kulirudhu" (Amma feels cold), "4 gantege off maadi" (switch off at 4).
4. A **calculator checks every possible night** (temperature, sleep mode, switch-off time) against the limit and offers the plans that keep the bill free, with the rupees each one saves.
5. The plan is **sent to the AC**, read back aloud in the family's language, and offered again at bedtime as a notification with an Apply button.

Language only chooses what the family wants. Every number on screen comes from tested arithmetic, never from a model.

## What we built

| | |
|---|---|
| **Remote-style app** | Every screen is drawn like an AC remote: grey body, round labelled keys, an orange LCD with seven-segment digits drawn in code |
| **Scan meter** | ML Kit reads the kWh digits on the phone; readings far from the last one are flagged before they are saved |
| **Watt Check** | The camera counts the meter's LED blinks for 60 seconds, AC off then AC on; the difference is the AC's own draw at that temperature. A Blink button is the fallback when the camera can't see the LED |
| **Ask** | A keyword parser for four ways of speaking turns the request into wishes: temperature range, sleep mode, and an off time. "Off at 4" means exactly 04:00; "let us sleep well" means on until at least 05:30 |
| **Plans** | Up to three checked plans, each with units at the end of the cycle, units under the limit, and rupees saved; when nothing fits, the smallest change that keeps the bill free |
| **Money** | Tamil Nadu from the TNERC slab rates and the 200/100 free-unit rule; Karnataka from the price on the family's own bill. The date the family crosses the line, and tonight's AC budget in units |
| **AC control** | Through one `AcLink` interface: a simulated AC on phones without IR, and a real IR path (Hitachi AC1 encoder) on phones that have an IR blaster |
| **Bedtime nudge** | Fifteen minutes before bed, a notification with tonight's plan and an Apply button |
| **Read aloud and share** | The plan in Tamil, Kannada, Hindi or English script, spoken with the phone's own voices, or shared on WhatsApp to whoever holds the remote |
| **States** | Karnataka (30-day cycle, own entitlement), Tamil Nadu (60-day cycle, 500-unit cliff), or any other limit. A labelled sample home to try the app |

## The prototype

The image at the top is the prototype on a Galaxy M35, using the sample Gruha Jyothi home (made-up numbers, labelled as such in the app):

1. **Home.** Day 18 of 30, 90 of 200 free units used. At the usual 18°C until 06:30 the home reaches 256 units, crosses the line on 28 December and pays about ₹338 (at a sample price of ₹6 a unit).
2. **Watt Check.** Two 60-second counts of the meter's LED give the AC's real watts at the current setting.
3. **Ask.** "4 gantege off maadi". The steps are shown: status read, wishes heard ("off at 04:00"), plans counted.
4. **Plans.** 8 plans checked, all 5+ units under the limit. The best fit, 24°C until 04:00, ends the cycle at 191 of 200 and saves about ₹338.
5. **AC remote.** The plan arrives on the AC's LCD and is said back in Kannada script, with Read aloud and Share.

Install: download the APK from the [release](https://github.com/hasishinfant/reskill/releases/tag/v0.1-prototype), allow installs from this source, open it. Android 12 or later. The app asks for the camera, the microphone and notifications, and has no network permission.

## Architecture

![BillChill architecture: hardware, the :app, :core and :ir modules, and the data flow between them](docs/img/architecture.png)

The source is [docs/architecture.drawio](docs/architecture.drawio): open it in [draw.io](https://app.diagrams.net) to edit it.

The app is three Gradle modules:

- **`android/core`**: pure Kotlin with no Android dependencies, so all the logic runs and is tested on a laptop. Schemes and their sources, household readings, the calculator, money, the keyword parser, the pulse detector, meter-text picking, the reply in four languages, and the `AcLink` interface.
- **`android/ir`**: the Hitachi AC1 IR encoder, a Kotlin port of IRremoteESP8266 kept in its own module under its LGPL-2.1 licence, checked byte for byte against the upstream test frames.
- **`android/app`**: the Compose screens, CameraX analysers, speech in and out, the bedtime alarm and notification, the optional on-device model, and storage.

## Tech stack

| Layer | What it uses | Why |
|---|---|---|
| Language and UI | Kotlin 2.5, Jetpack Compose with Material 3; the LCD and seven-segment digits are drawn on a Compose Canvas | Native, fast, no image assets |
| Camera | CameraX (preview and image analysis) | Meter scan and LED pulse counting from the same camera |
| Meter reading | Google ML Kit Text Recognition v2, bundled model | Reads the kWh digits on the phone, with no network |
| LED pulse counting | Own `PulseDetector` on the camera's brightness signal | Counts blinks with an adaptive threshold; `watts = 3,600,000 × intervals ÷ (pulses per kWh × seconds)` |
| Speech in | Android `SpeechRecognizer`, using the on-device recognizer when the phone has one | Speak the request |
| Understanding | Own keyword parser (English, Hinglish, Tamil-English, Kannada-English) | Measured at 96-97%; it decides |
| On-device model (optional) | Qwen2.5 0.5B through MediaPipe LLM Inference (`tasks-genai`), file imported in Settings | Reads each request as a visible check on the parser; never decides |
| Planning | Own calculator in `:core` | Tries every plan and keeps those 5+ units under the limit |
| Speech out | Android TextToSpeech | Reads the plan in the request's language |
| AC control | `AcLink` interface: `SimulatedAcLink` today, `IrAcLink` with `ConsumerIrManager` and the `:ir` encoder on IR phones | Swapping the simulator for IR does not touch the planner |
| Background | AlarmManager, a BroadcastReceiver (also after reboot), notifications with an Apply action | The plan reaches the AC without opening the app |
| Storage | SharedPreferences on the phone | Setup, readings, the AC cost curve |
| Build and tests | Gradle 9, AGP 9, compileSdk 37, minSdk 31; JUnit 4 | 87 unit tests across `:core` and `:ir` |
| Offline | No INTERNET permission in the manifest | Meter readings never leave the phone |

## What is real and what is not

| Part | State |
|---|---|
| Calculator, schemes, money | **Working and tested.** 87 unit tests pass across the calculator, parser, pulse detector, meter text, money and the IR encoder |
| Request understanding | **Working.** Keyword parser, fully right on 191 of 198 labelled requests (96%), the set it was tuned on, and on 43 of 44 written afterwards (97%; 86% before fixes, which is closer to what to expect on new phrasings). Tamil-English: 60% on 20 fresh requests before fixes, 100% after. All requests were written by the developer, not by families |
| Remote-style screens | **Checked on the phone:** Home, Ask, plans, AC remote, Scan meter (including the far-reading warning), Watt Check (start, restart, manual blinks), Settings and Setup, with no crashes |
| Bedtime nudge | **Checked on the phone:** the notification posted ("Tonight: 24°C, sleep mode, off 04:30") and its Apply button reached the AC |
| Read aloud | **Checked on the phone:** it started speaking Kannada with the phone's own voice (the phone was muted, so it was not heard) |
| Share | Built, not tested (the share sheet shows personal contacts) |
| Scan meter, Watt Check | Built and opened on the phone; the pulse detector is unit-tested on synthetic signals. **Not yet run on a real meter** |
| Voice input | Built on Android's speech recognizer, not yet tested on the phone |
| AC control | **Simulated on this phone**, because the Galaxy M35 has no IR blaster. The IR path exists and is used automatically on a phone with an IR emitter, but it has never moved a real AC. The test AC is a York 2-ton whose remote protocol is not identified yet |
| On-device language model | **Built, not run on a phone, and it does not decide.** On a Mac with the same 4-bit model and prompt (`tools/eval_llm.py`) it got all three fields right on 36% of the 198 tuned requests and 25% of the 44 fresh ones. Letting it override or fill gaps scored below the parser alone. Qwen2.5 1.5B did better (60% and 50%) but still below the parser |
| Database, thermal checks, ESP32 demo prop | Not built |

Next, on an iQOO 16 with an IR blaster: real IR control of the family's AC, Watt Check on a real meter, and requests from families rather than from the developer.

## The numbers

**Measured in this repo**

| What | Result |
|---|---|
| Unit tests | 87 pass (`./gradlew :ir:test :core:test`) |
| Parser, tuned set | 191 of 198 fully right (96%) |
| Parser, written afterwards | 43 of 44 (97%); 86% before fixes |
| Parser, Tamil-English | 40 of 40 (25% before Tamil words were added); 20 of 20 fresh ones (60% before fixes) |
| Qwen2.5 0.5B alone | 36% and 25%; 1.5B: 60% and 50% |
| Sample home | 256 units at the usual night, 191 with the best plan: 65 fewer, about ₹338 saved |

**Where the defaults come from**

| Number | Value | Source |
|---|---|---|
| Tamil Nadu tariff | 60-day cycle. Payable rates: 0-400 units ₹4.95, 401-500 ₹6.65, 501-600 ₹8.80, 601-800 ₹9.95, 801-1000 ₹11.05, above ₹12.15 | [TNERC Tariff Order No. 7 of 2026, 07-12-2026](https://tnerc.tn.gov.in/Orders/files/TO-Suo-motu%20O071220261822.pdf), LT-IA Domestic, para 2.3 |
| Tamil Nadu free units | 200 free up to 500 units a cycle, 100 above 500, from 10 May 2026 | [DT Next](https://www.dtnext.in/news/tamilnadu/free-power-supply-up-to-200-units-to-benefit-146-cr-domestic-consumers), [SolarQuarter](https://solarquarter.com/2026/05/29/tnerc-approves-%e2%82%b91545-14-crore-subsidy-as-tamil-nadu-expands-free-electricity-benefit-up-to-500-units/) (news reports; the government order was not found) |
| Karnataka Gruha Jyothi | 30 days; free up to the 2022-23 average + 10%, at most 200 units | [Deccan Herald](https://www.deccanherald.com/india/karnataka/enrolment-for-gruha-jyoti-free-power-scheme-to-start-on-june-15-karnataka-energy-minister-1225628.html). No official order was found, so the family types the entitlement printed on their bill, and their own price per unit |
| AC energy per degree | about 6% less per °C warmer | Bureau of Energy Efficiency, via [Ministry of Power (PIB)](https://pib.gov.in/PressReleasePage.aspx?PRID=1537124). Used only until Watt Check measures the family's own AC |
| Everything except the AC | 3.15 units a day, until two meter scans on different days replace it | Median over 84 homes of November-February daily use, [CEEW smart-meter data](https://dataverse.harvard.edu/dataset.xhtml?persistentId=doi:10.7910/DVN/GOCHJH), Mathura and Bareilly (UP), 2019-21. Recompute with `tools/ceew_baseline.py`. No public Karnataka or Tamil Nadu household dataset was found |

**Who it is for**

| Group | Size | Source |
|---|---|---|
| Gruha Jyothi, Karnataka | about 1.42 crore registered households | [Telangana Today/PTI](https://telanganatoday.com/karnataka-govt-formally-launches-gruha-jyothi-free-power-scheme) |
| Tamil Nadu domestic consumers | about 2.46 crore | TNPDCL figures as reported by [DT Next](https://www.dtnext.in/news/tamilnadu/free-power-supply-up-to-200-units-to-benefit-146-cr-domestic-consumers) |
| Gruha Jyothi, Telangana (later) | about 52.8 lakh | [Hans India](https://assets.thehansindia.com/telangana/gruha-jyothi-scheme-benefits-over-52-lakh-households-1036202) |
| New ACs | India expected to add about 200 million household ACs by 2035; fewer than 1 in 5 homes own one today | [IEA World Energy Outlook 2026, via Hans India](https://www.thehansindia.com/amp/business/india-to-add-200-million-in-next-decade-driving-global-energy-demand-growth-iea-1144677) |

These are scheme totals, not AC owners. The homes that matter are the ones getting their first AC. More detail is in [PRD.md](PRD.md).

No model is trained on any of this. The plan comes from arithmetic on the family's own meter, and the public numbers are only where it starts.

## Why a phone, and why on-device

**A phone, because the job needs its hardware.** A camera to read the meter and count its LED, a microphone at bedtime, a speaker to say the plan back, notifications at the right minute, and on phones like the iQOO 16 an IR blaster to act as the AC's remote. A website or a cloud service can't do any of that, and a smart plug only sees one socket.

**On-device, because the data is private and the homes are not always online.** A month of meter readings shows when a family is home and when the house is empty. BillChill has no INTERNET permission at all, so none of it can leave the phone. OCR, speech, planning and the optional language model all run locally, and the app works the same with no signal.

## Run it

Needs Android Studio (or JDK 17+ and the Android SDK, API 37) and an Android 12+ phone.

```
cd android
./gradlew :ir:test :core:test   # 87 tests
./gradlew :app:assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
```

The images in this README are rebuilt with `python3 tools/make_flow.py` (from screenshots in `android/shots/`) and `python3 tools/make_architecture.py`.

## Repository

```
android/core   calculator, schemes and sources, money, parser, pulse detector, meter text, AcLink (pure Kotlin, tested)
android/ir     Hitachi AC1 IR encoder, ported from IRremoteESP8266 (LGPL-2.1), own module
android/app    Compose app: setup, home, scan, Watt Check, ask, AC remote, settings, bedtime nudge
tools/         eval_llm.py (scores a local model on the request sets), ceew_baseline.py, README image scripts
docs/          architecture.drawio (editable diagram); img/ with the README images; demo/ with the live demo video
PRD.md         problem, users, market, what families said, business
DESIGN.md      architecture, calculator, Watt Check, agent, test plan
NOTICE.md      third-party code and licences
BillChill.pdf  original design document
```

## Credits

BillChill was designed and built by **Hasish Infant**.

It stands on open-source work: Jetpack Compose and CameraX (Apache-2.0), Google ML Kit text recognition, MediaPipe and the Qwen2.5 model (Apache-2.0), and the AC protocol work of [IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266) (LGPL-2.1), ported to Kotlin in `android/ir`. Public data from TNERC, the Bureau of Energy Efficiency and CEEW. Licences and details are in [NOTICE.md](NOTICE.md).
