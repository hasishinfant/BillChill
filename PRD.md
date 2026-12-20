# BillChill: product requirements

Status: prototype, December 2026. Track: Smart Living, iQOO Builders Cup India Edition.

## 1. Problem

Karnataka's Gruha Jyothi scheme gives about 1.74 crore households free electricity up to a monthly limit: the household's average use from the previous year plus 10%, capped at 200 units. Under the limit the bill is ₹0. Over it, the family pays.

The first AC is what pushes a family over. An AC run all night at 18°C uses several units a night, and the family cannot see it happening:

- The meter shows a running total. Nobody reads it mid-month, and nobody knows what a single night adds.
- Nobody knows what their own AC draws at 18°C compared with 24°C. The star label is a lab figure.
- The bill arrives after the month closes, when nothing can be changed.
- Today's tools each cover one piece. Wi-Fi ACs and smart plugs need new hardware. IR remote apps control the AC but know nothing about the limit. Meter-LED apps measure but do not act. Cloud assistants need the internet and send household data away.

## 2. Users

**Primary:** a household in the BESCOM area on Gruha Jyothi, in its first or second summer with an AC, using roughly 150 to 200 units a month.

**Person holding the phone:** whoever pays the bill or bought the AC, usually aged 22 to 40, comfortable with an Android phone, speaks Hinglish, Kannada-English or English.

**Later:** Telangana's 200-unit scheme, then any home on slab tariffs.

## 3. Goal

Keep the family's free electricity free, without making them uncomfortable at night, using only the phone they already own.

Success for the prototype:

| Measure | Target |
|---|---|
| Full flow (scan, projection, ask, plan, apply) in airplane mode | 10 runs in a row without a crash |
| Agent picks a correct plan on the 200-request Hinglish/English test set | 85% or better, fully offline |
| Watt Check against a stopwatch count on the same meter | within 10% |
| Meter reading by camera on the real meter | correct, or corrected by the user in one tap |
| Ask screen, speech end to plan on screen | under 8 seconds on a Galaxy M35 |

## 4. What the app does

### 4.1 Setup (once)
The user types the AC's rated watts, the household's free limit, tariff above the limit, billing cycle start date and usual bedtime. Defaults are filled in for a typical Bengaluru home.

### 4.2 Scan the meter
The user points the camera at the meter. The app reads the kWh value, asks the user to confirm or correct it, and saves it. Home then shows units used so far, the projected month-end total and the limit, for example "Heading for 303. Your limit is 200."

### 4.3 Watt Check
The user sets the AC to a temperature with its own remote, waits five minutes, then points the camera at the meter's pulse LED for 60 seconds. The app counts blinks and computes real watts:

`watts = 3,600,000 × blinks ÷ (imp/kWh × seconds)`

Example: 10 blinks in 8 seconds on a 3200 imp/kWh meter is 1,406 W. Each result is saved against its temperature. Two or more points form the AC's own power curve. A tap-on-each-blink mode is the fallback.

### 4.4 Ask
The user speaks or types a request in Hinglish or English, for example "Free bill chahiye, par neend kharab nahi honi chahiye." An on-device language model turns the request into constraints and calls the calculator's tools. The screen shows each step it took and up to three plans, each with setpoint, sleep mode, off time, units per night and projected month-end total.

The model never does arithmetic. Every number on screen comes from the calculator.

### 4.5 Apply
One tap sends the chosen plan to the AC through the `AcLink` interface and logs it. In this prototype the link is a simulated split-AC AC on screen, clearly labelled "Simulated AC". On a phone with an IR blaster, an IR link replaces it with no other change.

## 5. Requirements

### Must have (prototype)
- Runs fully offline after the model file is on the phone. No network permission is used.
- Meter reading by camera with confirm-and-correct.
- Watt Check with automatic blink counting and a manual fallback.
- Calculator with unit tests: watts at a setpoint, units per night, month projection, plan search under the limit with a 5-unit safety margin, least-overrun plan when nothing fits.
- Agent with four tools (`get_status`, `list_plans`, `explain_plan`, `apply_plan`), a keyword parser fallback, and an 8-second timeout that falls back to the calculator's top plan.
- On-device speech with typed input always available.
- Simulated AC behind `AcLink`.
- Model loaded only on the Ask screen and released when leaving; skipped if the phone is hot.

### Should have
- Hindi speech recognition as well as en-IN.
- Plan history on Home.

### Not in the prototype
- Real IR sending (a Hitachi AC1 encoder exists and is tested against upstream frames, but the user's AC is a York 2-ton and its protocol is not identified yet) (the Galaxy M35 has no IR blaster; planned for the iQOO 16).
- Reading the bill or the AC's sticker by camera (typed in Setup).
- Kannada and Telugu.
- Any server, account or cloud AI call.

## 6. Constraints

- Device: Samsung Galaxy M35 (Exynos 1380, 6 or 8 GB RAM, Android 14 or later). Final: iQOO 16.
- Model: Gemma 3 1B instruct, int4, about 550 MB, run through MediaPipe LLM Inference.
- Deadline: prototype video, repository and APK on December 20, 2026.
- Every figure shown to a judge must be either measured or labelled as an example.

## 7. Business

Free for households, and running costs are close to zero because everything runs on the user's phone.

Who could pay:
- **Phone makers with IR blasters** (iQOO, vivo, Xiaomi): a reason to choose a phone with IR, as a preinstalled or partner app.
- **Electricity companies:** night AC load drives peak demand; an opt-in programme with anonymous summaries helps them plan.
- **AC brands and service companies:** Watt Check shows an AC drawing far more than its label, which is a service lead.

Open before the Final: interviews with five Bengaluru families and one real crossed-limit bill (blurred).

## 8. Risks

| Risk | Response |
|---|---|
| Camera cannot read the meter's LCD digits | Typed entry, with the scan as an assist |
| Model too slow or wrong on the M35 | Keyword parser picks the plan; the model only explains it |
| Camera misses LED blinks | Tap-on-each-blink mode |
| Judges want a real AC | Say plainly the AC is simulated in this round; show the `AcLink` seam and the iQOO 16 plan |
| Seasonality (December) | Present it as ready for summer 2027 |
