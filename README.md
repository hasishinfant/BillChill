# BillChill

Your phone reads the electricity meter, learns what your AC really costs, and plans each night so your bill stays inside the free limit.

Built solo for the iQOO Builders Cup, India Edition, Smart Living track. The prototype runs on a Samsung Galaxy M35.

## The problem

In Karnataka, families on the Gruha Jyothi scheme pay nothing for electricity as long as they stay under a free-unit limit of up to 200 units a month. The limit comes from each family's past usage, so a family that buys its first AC is judged against a year without one.

The AC is usually what pushes them over. Nobody in the house can see halfway through the month where the bill is heading, and an ordinary AC knows nothing about units or limits. Families find out when the bill arrives, when nothing is left to change.

## What the prototype does today

1. **Home** shows units used so far, the month-end projection and the limit.
2. **Scan meter** reads the kWh value with the camera (ML Kit, offline). You confirm or correct it, and the app warns if the reading looks implausible.
3. **Watt Check** counts the blinking pulse LED on the meter for 60 seconds and computes the household's real power draw: `watts = 3,600,000 × intervals ÷ (pulses per kWh × seconds)`. Results are saved as a point on your AC's cost curve. A Blink button lets you tap along if the camera can't see the LED.
4. **Ask** takes a request in English or Hinglish, typed or spoken, such as "free bill chahiye, par neend kharab nahi honi chahiye". It turns the request into constraints (temperature, sleep mode, earliest off time), has the calculator check every candidate plan, and shows up to three that keep the month under the limit. The steps are visible, so you can see what was asked and what was calculated.
5. **Apply** sends the chosen plan to a **simulated AC** on screen, with a beep when the command arrives.

The language side only chooses. Every number you see comes from the calculator, which is tested code.

## What is real and what is not

| Part | State |
|---|---|
| Calculator: plan search, sleep ramp, month projection | Working. 54 unit tests pass across the calculator, parser, pulse detector, meter text and IR encoder |
| Request understanding, English and Hinglish | Working, keyword parser. Fully correct on 191 of 198 labelled requests (96%), a set it was tuned on. On 44 fresh phrasings written afterwards it scored 86% before fixes, so expect roughly that on new requests |
| Scan meter | Built, not yet tested on a real meter |
| Watt Check | Built, pulse detector unit-tested on synthetic signals, not yet tested on a real meter |
| Voice input | Built on Android's speech recognizer, not yet tested on the phone |
| AC control | **Simulated on this phone.** The Galaxy M35 has no IR blaster. An IR path exists (`android/ir`, a Kotlin port of the Hitachi AC1 encoder from IRremoteESP8266, checked byte for byte against its upstream test frames), and the app uses it automatically on a phone that has an IR emitter. The test AC is a York 2-ton, whose remote protocol is not identified yet, so this has never moved a real AC |
| On-device language model | **Built, never run on a phone yet, and it does not decide.** Qwen2.5 0.5B through MediaPipe; the model file (about 550 MB) is imported once in Settings. Measured on a Mac with the 4-bit build of the same model and prompt (`tools/eval_llm.py`), it got all three fields right on 36% of the 198 tuned requests and 25% of the 44 fresh ones, against 96% and 97% for the keyword parser. Letting it override the parser, or fill gaps the parser left, scored below the parser alone. So the parser decides, and the model reads each request as a visible check: the plan screen says whether they agree. Qwen2.5 1.5B did better (60% and 50%) but still below the parser on every field and every policy, so the app keeps the 0.5B model as an optional check |
| Database | Not built. Settings and readings are kept in SharedPreferences |
| Thermal checks, ESP32 demo prop | Not built |

Planned for the Final round on an iQOO 16: real IR control (`ConsumerIrManager`, with AC encoders ported from IRremoteESP8266), and an on-device model for requests the keyword parser can't read. The app talks to the AC through an `AcLink` interface, so swapping the simulator for IR does not touch the planner.

## Why a phone, and why on-device

The job needs a camera at the meter and a microphone at bedtime, and later an IR blaster to act as the AC's remote. A website can't do that.

The app has no INTERNET permission. Meter readings taken over weeks show when a family is home and when the house is empty, so they never leave the phone.

## Built with

Kotlin, Jetpack Compose (Material 3), CameraX, Google ML Kit text recognition (bundled, offline), MediaPipe LLM Inference (optional on-device model), Android SpeechRecognizer, JUnit. The calculator, parser, pulse detector and meter-text logic live in a pure Kotlin module (`android/core`) with no Android dependencies, so they are tested on a laptop.

## Run it

Needs Android Studio (or JDK 17+ and the Android SDK, API 37) and an Android 12+ phone.

```
cd android
./gradlew :ir:test :core:test   # 54 tests
./gradlew :app:assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
```

A debug APK is also attached to the latest GitHub Release, once published.

## Repository

```
android/ir     Hitachi AC1 IR encoder, ported from IRremoteESP8266 (LGPL-2.1), own module
android/core   calculator, parser, pulse detector, meter text, AcLink (pure Kotlin, tested)
android/app    Compose app: home, scan, Watt Check, ask, simulated AC, settings
tools/eval_llm.py  scores a local language model against the request sets
PRD.md         problem, users, targets, constraints, business
DESIGN.md      architecture, calculator, Watt Check, agent, test plan
NOTICE.md      third-party code and licences
BillChill.pdf  original design document
```

## Credits

BillChill builds on open-source work, listed with licences in [NOTICE.md](NOTICE.md).
