# BillChill: technical design

Companion to [PRD.md](PRD.md). Covers the prototype built for December 20, 2026, and what changes for the iQOO 16.

## As built, 20 December 2026

This document was written before the build. Where the build differs, this section is right and the rest is the original plan:

| Planned | Built | Why |
|---|---|---|
| Gemma 3 1B decides constraints and calls tools | A keyword parser decides; an optional Qwen2.5 0.5B model (MediaPipe) reads the same request as a visible check | Measured on the request sets: parser 96% fully right, 0.5B model 36%, 1.5B model 60%. Every policy that let the model decide scored below the parser alone (`tools/eval_llm.py`) |
| Room database | SharedPreferences (settings, readings, Watt Check points) | Small data, one household; Room adds nothing for the prototype |
| Fixed 30-day month, Bengaluru defaults | State presets with sources: Karnataka (30 days), Tamil Nadu (60 days, 500-unit line), Other (`core/Schemes.kt`) | The test home is in Tamil Nadu |
| Non-AC use = (units so far − AC units) ÷ days, at least 1.0 | Learned from two meter readings on different days; until then 3.15 units/day from CEEW smart-meter data (`core/Household.kt`, `tools/ceew_baseline.py`) | A sourced start instead of a guess |
| Watt Check: one count with the AC on | Two counts: AC off (rest of the house), then AC on; the AC is the difference | The first version counted the whole house as the AC |
| Off times {03:00, 04:30, 05:30, 06:30} | Every half hour from 01:00 to 07:00 | "4 baje" was snapped to 04:30 |
| When nothing fits: least-overrun plan | The plan that gives up the fewest wishes and still stays under (`closestFreePlan`), shown as "smallest change" | A dead end is useless at night |
| Requests in Hinglish, English, Kannada-English | Also Tamil-English, scored on its own labelled sets | The test home is in Tamil Nadu |

## 1. Architecture

```
 camera ──► MeterOcr ──────┐
 camera ──► PulseCounter ──┤                      ┌──► AcLink ──► SimulatedAcLink (prototype)
 mic ─────► Speech ──► KeywordParser (+ optional on-device model as a check) ──► Calculator      └─► ConsumerIrAcLink (iQOO 16)
                           │           ▲          │
                           └──► Room ◄─┴──────────┘
```

Everything runs on the phone. There is no server and the app does not request the INTERNET permission.

The rule that holds the design together: **words become constraints, the calculator counts.** The parser (with the model as an optional check) only turns words into constraints. All numbers shown to the user come from tested Kotlin code.

## 2. Code layout

Gradle root: `android/`.

```
android/
  core/                 pure Kotlin (JVM) module: builds and tests without the Android SDK
    Models.kt           Plan, Status, WattPoint, Constraints, PlanResult
    Calculator.kt       watts, units per night, projection, plan search
    PulseDetector.kt    blink detection on a luminance series, watts from blinks
    KeywordParser.kt    Hinglish/English request -> Constraints (fallback path)
    ToolCall.kt         parse the model's JSON tool call
    MeterText.kt        pick the kWh value out of OCR text
    AcLink.kt           AcLink, AcState, SimulatedAcLink
  app/                  Android app module
    ac/                 AcScreen (draws the simulated AC); ConsumerIrAcLink later
    data/               Room: AppDb, entities, DAOs, StatusRepository
    capture/            MeterScanner (CameraX + ML Kit), PulseAnalyzer (CameraX)
    agent/              LlmEngine (MediaPipe), Agent, Prompt
    voice/              Speech (SpeechRecognizer on-device)
    ui/                 Setup, Home, Scan, WattCheck, Ask, Ac screens; theme
```

Keeping the logic in `core` means the tests run in seconds on a laptop, and the Android layer stays thin.

## 3. Data model (Room)

| Table | Columns |
|---|---|
| `household` | id, ratedWatts, limitUnits, tariffAbove, cycleStartEpochDay, bedtimeMinutes, impPerKwh |
| `meter_reading` | id, takenAt, kwh, source (`scan` or `typed`) |
| `watt_sample` | id, takenAt, setpointC, blinks, seconds, impPerKwh, watts, method (`camera` or `tap`) |
| `plan_log` | id, sentAt, setpointC, sleepRamp, offMinutes, projectedUnits, link |

`StatusRepository.status()` builds a `Status` from the household row and the meter readings:
- `unitsSoFar` = latest reading − first reading in the current cycle
- `dayOfCycle` from the cycle start date
- `baseDailyUnits` = non-AC use per day, estimated as (units so far − AC units logged) ÷ days so far, never below 1.0

## 4. Calculator

All functions are pure and covered by `CalculatorTest`.

- `acWatts(setpoint, curve, rated)`: linear interpolation on the measured curve when it has two or more points; otherwise `rated × 0.7 × (1 − 0.06 × (setpoint − 24))`, floored at 30% (about 6% per degree, the BEE figure).
- `hoursOn(bedtime, offMinutes)`: hours across midnight.
- `acUnitsPerNight(plan, …)`: with sleep ramp, the setpoint rises 1°C after the first hour and 2°C after the second.
- `project(status, acUnitsPerNight)` = units so far + days left × (base daily + AC per night).
- `searchPlans(…)`: every setpoint in the allowed range × sleep on/off × off times every half hour from 01:00 to 07:00 (a named clock time such as "off at 4" keeps only that time, `exactOff`; "till morning" keeps that time and later); keeps plans that end the cycle at least 5 units under the limit; sorts coolest, then latest off, then no ramp first.
- `leastOverrun(…)`: when nothing fits, the plan with the smallest overrun, shown with a warning.

## 5. Watt Check

`PulseAnalyzer` (CameraX `ImageAnalysis`, YUV, highest frame rate offered) takes the mean of the Y plane in a 40 × 40 px box the user taps over the LED, and hands each value with its timestamp to `PulseDetector`.

`PulseDetector` keeps a rolling 2-second window. A blink is counted when the value rises above `mean + max(3σ, 12)` after having been below `mean + σ`, with at least 120 ms between blinks. Watts come from blinks between the first and last counted blink:

`watts = 3,600,000 × (blinks − 1) ÷ (impPerKwh × secondsBetweenFirstAndLast)`

Measuring between blinks, not from the start of the timer, removes the error of a partial first interval.

The flow: "Set the AC to 24°C with its remote" → 5-minute settle timer (skippable) → 60-second count → result card → save. Tap mode uses the same formula on tap timestamps.

## 6. Meter reading

`MeterScanner` runs ML Kit Text Recognition (bundled model) on preview frames. `MeterText.pick(text)` collects candidates matching `\d{4,6}(\.\d{1,2})?`, prefers one on the same line as "kWh", and the scanner keeps the value seen most often across five frames. Sanity checks against the last reading: not lower, and not more than 40 units per day higher. The confirm screen always lets the user edit the number.

## 7. Agent

### Tools
| Tool | Arguments | Returns |
|---|---|---|
| `get_status` | none | units so far, projection, limit, days left |
| `list_plans` | `minSetpoint`, `maxSetpoint`, `earliestOff` (minutes after midnight), `sleepRamp` | up to 3 plans |
| `explain_plan` | `index` | one short sentence for the user |
| `apply_plan` | `index` | sends through `AcLink` |

### Loop
1. Kotlin calls `get_status` first and puts the result in the prompt, so the model never needs to ask for it.
2. The model must answer with one JSON object, for example
   `{"tool":"list_plans","args":{"sleepRamp":true,"earliestOff":330,"maxSetpoint":26}}`.
3. `ToolCall.parse` validates it. On bad JSON, retry once; then fall back to `KeywordParser`.
4. Kotlin runs the calculator and shows the plans.
5. The model writes the one-line explanation. `apply_plan` always needs the user's tap; the model can propose but never apply by itself.
6. 8-second overall timeout → the calculator's top plan with a "quick plan" label.

Every step is shown on screen, so the judge sees the model's tool call and the calculator's answer separately.

### Model and runtime
Qwen2.5 0.5B instruct, 4-bit, through MediaPipe LLM Inference (`com.google.mediapipe:tasks-genai`). The `.task` file is imported once in Settings and is never committed or bundled. It runs as a check only: the keyword parser's reading is what gets planned, and the screen says whether the model agreed. No thermal check is built yet.

### Measuring it
A 200-request test set (Hinglish, English, Kannada-English), each with the expected constraints, lives in `android/core/src/test/resources/requests.jsonl`. `KeywordParserTest` runs it on the laptop. An instrumented test runs the same file through the model on the phone and writes a score. Target: 85% or better.

## 8. AC link

```kotlin
interface AcLink {
    val name: String
    suspend fun apply(plan: Plan): Boolean
}
```

`SimulatedAcLink` holds an `AcState` in a `StateFlow`. `AcScreen` draws a split-AC indoor unit with an LCD (setpoint, SLEEP, OFF hh:mm), plays a two-tone beep and flashes the LCD when a plan arrives, and is always labelled "Simulated AC".

For the iQOO 16: `ConsumerIrAcLink` encodes the plan with an encoder ported from IRremoteESP8266 (the Hitachi AC1 protocol is done and tested; the target is a York 2-ton whose protocol is not identified yet) (LGPL-2.1, credited in NOTICE.md) and calls `ConsumerIrManager.transmit`. The app chooses it when `hasIrEmitter()` is true.

## 9. Screens

Light theme, warm off-white background (#FBFAF7), near-black text (#141414), green for "under the limit" (#2F7D5B), soft red for "over" (#C2412D). One primary action per screen.

| Screen | Contents | Primary action |
|---|---|---|
| Setup | five fields with defaults | Save |
| Home | gauge (units so far / limit), projection line, simulated AC card, last plan | Scan meter |
| Scan | camera preview with a frame guide; detected number | Use this reading |
| Watt Check | step text, timer, preview with tapped box, blink count | Start count |
| Ask | mic button, editable transcript, agent steps, up to 3 plan cards | Apply |
| AC | the simulated AC, full screen | Back to Home |

## 10. Testing

| Layer | How |
|---|---|
| Calculator, PulseDetector, KeywordParser, ToolCall, MeterText | JUnit in `core`, run with `./gradlew :core:test` |
| Pulse counting | synthetic luminance series with known blink counts, plus noise |
| Watt Check end to end | compare with a stopwatch count on the real meter |
| Agent | 200-request file; score on the laptop (keyword path) and on the phone (model path) |
| Full flow | ten clean runs in airplane mode on the M35 before recording the video |

## 11. Build and release

- `./gradlew :core:test` then `./gradlew :app:assembleDebug`.
- Release APK signed with a local keystore that is never committed; attached to a GitHub Release.
- minSdk 31, compile and target SDK 35, Kotlin, Compose, Room with KSP.

## 12. Prototype schedule

| When | Work |
|---|---|
| Dec 19 morning | `core` module and tests; project skeleton; simulated AC |
| Dec 19 afternoon | Room, Setup and Home; meter scan; Watt Check on the real meter |
| Dec 19 night | Agent, speech, test set and scoring |
| Dec 20 morning | Apply flow, ten clean runs, APK, README |
| Dec 20 afternoon | Video and submission |
