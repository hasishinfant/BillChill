# BillChill

Your phone reads the electricity meter, learns what your AC really costs, and sets the AC each night so your bill stays at zero.

Built for the iQOO Builders Cup, India Edition, in the Smart Living track.

## The problem

In Karnataka, families on the Gruha Jyothi scheme pay nothing for electricity as long as they stay under a free-unit limit of up to 200 units a month. That limit is set from each family's past usage, so a family that buys its first AC is judged against a year without one.

The AC is usually what pushes them over. Nobody in the house can see halfway through the month where the bill is heading, and an ordinary remote-controlled AC knows nothing about units or limits. Families find out when the bill arrives, after there is nothing left to change.

## How BillChill works

1. Point the camera at the meter, the bill and the AC's star sticker. The app reads the units used, the free limit and the AC's rating, and you confirm each one.
2. Run Watt Check once. The phone sets the AC to a temperature through its IR blaster, then the camera counts the blinking LED on the meter to measure the real watts. A few temperatures give you the cost curve of your own AC.
3. At bedtime, say what you want in Hinglish or English, for example "free bill chahiye, par neend kharab nahi honi chahiye". A small AI model on the phone turns that into a night plan: temperature, sleep mode and an off-time before dawn.
4. Tap Apply. The plan goes to the AC over IR, and the AC's own sleep mode and timer handle the rest of the night.

The AI never makes up a number. It understands the request and explains the plan, while a tested calculator works out every unit and rupee you see.

## Why a phone, and why on-device

The job needs a camera at the meter, an IR blaster to act as the AC's remote and a microphone at bedtime. A website can't do it.

Everything runs on the phone, with no account and no server. Meter readings taken over weeks show when a family is home and when the house is empty, so they never leave the device. The whole app works in airplane mode.

## Built with

| Part | Technology |
|---|---|
| App | Kotlin, Jetpack Compose |
| Camera | CameraX |
| Reading the meter and bill | Google ML Kit Text Recognition v2, offline |
| Watt Check | Own pulse-counting code on camera frames |
| Voice | Android on-device speech recognition, whisper.cpp as fallback |
| AI agent | Qwen3 1.7B or a Gemma model on LiteRT-LM, with tool calls into the calculator |
| Storage | Room (SQLite) |
| AC control | Android `ConsumerIrManager` with AC protocols ported from IRremoteESP8266 |
| Phone health | Android thermal headroom API, so the model only loads when the phone is cool |
| Demo prop | ESP32 with an IR receiver and OLED screen that shows what the AC received |

## Status

The design is done. The Android app is built from December 16, 2026, and this table changes as each part starts working.

| Part | State |
|---|---|
| Design and architecture | Done |
| IR control of the test AC, demo prop | Not started |
| On-device AI model trial | Not started |
| Meter, bill and sticker reading | Not started |
| Calculator with tests | Not started |
| Watt Check | Not started |
| Voice, agent and plan card | Not started |
| Error handling and heat checks | Not started |

## What you need

An Android phone running Android 12 or later with an IR blaster, and a remote-controlled split AC. Daikin, Hitachi and Panasonic are supported first. Build steps will be added with the app.

## Repository

```
BillChill.pdf   full design: problem, architecture, build plan, risks
NOTICE.md       third-party code and licences
```

The Android app and the ESP32 demo prop are added here as they're built.

## Credits

BillChill builds on open-source work, listed with licences in [NOTICE.md](NOTICE.md).
