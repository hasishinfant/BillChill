# BillChill

Keeps a family's free electricity free, using the phone they already own.

BillChill is a native Android app for families on Karnataka's Gruha Jyothi scheme, who pay nothing for electricity as long as they stay inside a free-unit limit of up to 200 units a month. The phone reads the electricity meter, measures what the family's AC really draws at each temperature, and sends the AC a night plan that keeps the month inside the limit. Everything runs on the device, with no login and no server.

Built for the iQOO Builders Cup, India Edition, in the Smart Living track.

> **Status:** design complete, app build starts on December 16, 2026. The table under [Progress](#progress) says what works and what doesn't yet.

![BillChill system architecture](docs/diagrams/architecture.svg)

## The problem

A household's free limit is set from its past usage. A family that buys its first AC is judged against a year without one, and the AC is usually what pushes them over. Nobody in the house can see mid-month where the bill is heading, and an ordinary remote-controlled AC knows nothing about units or limits. Families find out when the bill arrives.

## What the app does

1. **Reads the house.** The camera reads the meter's kWh display, the bill (free limit and tariff) and the AC's BEE star sticker. The family confirms every value.
2. **Measures the AC (Watt Check).** The phone sets the AC through its IR blaster, then the camera counts the meter's pulse LED to work out the real watts at that setting. Two or three setpoints give the family a cost curve for their own AC.
3. **Plans the night.** The family says what they want in Hinglish or English. A small language model on the phone turns that into constraints, and a tested calculator finds a plan (temperature, sleep mode, off-time) that ends the month under the limit.
4. **Sends it to the AC.** One tap on Apply sends the plan over IR. The AC's own sleep mode and off-timer carry out the rest of the night.

The language model never produces a number the family sees. Every figure comes from the calculator.

## Tech stack

| Part | Choice |
|---|---|
| App | Kotlin, Jetpack Compose, ViewModel with StateFlow |
| Camera | CameraX |
| Text reading | Google ML Kit Text Recognition v2 (bundled, offline) |
| Pulse counting | Own Kotlin code on CameraX frames |
| Speech | Android on-device `SpeechRecognizer` (Android 12+), whisper.cpp as fallback |
| Language model | Qwen3 1.7B or a Gemma model via LiteRT-LM (picked by testing on day 1), keyword parser as fallback |
| Storage | Room (SQLite) |
| IR | `ConsumerIrManager`, with AC protocol encoders ported from IRremoteESP8266 |
| Heat | `PowerManager.getThermalHeadroom()` |
| Demo prop | ESP32, VS1838B IR receiver, SSD1306 OLED, buzzer |

## Repository layout

```
docs/
  BillChill.pdf      full design document: problem, architecture, plan, risks
  diagrams/          the diagrams as SVG
  source/            HTML and Python that rebuild the PDF and diagrams
  evidence/          measurements and user research
NOTICE.md            third-party code and licences
```

The Android app (`app/`) and the ESP32 prop (`prop/`) are added as they're built.

## Progress

| Part | State |
|---|---|
| Design document and architecture | Done |
| IR control of the test AC, ESP32 prop | Not started |
| On-device LLM trial | Not started |
| Meter, bill and sticker reading | Not started |
| Ledger and calculator with tests | Not started |
| Watt Check | Not started |
| Voice, agent tools, plan card | Not started |
| Failure handling and heat checks | Not started |

## Requirements

An Android phone running Android 12 or later, with an IR blaster, and a remote-controlled AC from a brand with a ported protocol (Daikin, Hitachi or Panasonic first). Build steps and the model download step will be added with the app.

## Rebuilding the design document

```bash
python3 docs/source/build.py
```

This needs Python 3 and Google Chrome on macOS. It regenerates the SVGs in `docs/diagrams/` and writes `docs/BillChill.pdf`.

## Credits

See [NOTICE.md](NOTICE.md) for third-party code, models and their licences.
