# BillChill: product requirements

Status: prototype, December 2026. Track: Smart Living, iQOO Builders Cup India Edition.

## 1. Problem

Karnataka's Gruha Jyothi scheme gives households free electricity up to a monthly entitlement: the household's average use from 2022-23 plus 10%, capped at 200 units. Under it the bill is ₹0; over it, the family pays. About 1.42 crore households had registered by August 2023 ([Telangana Today/PTI](https://telanganatoday.com/karnataka-govt-formally-launches-gruha-jyothi-free-power-scheme)).

Tamil Nadu has the same kind of cliff on a two-month cycle. Since 10 May 2026 a home that uses up to 500 units gets 200 units free; above 500 it gets 100 free, and every unit above 500 costs ₹8.80 or more instead of ₹6.65 (the rates consumers pay, para 2.3) ([DT Next](https://www.dtnext.in/news/tamilnadu/free-power-supply-up-to-200-units-to-benefit-146-cr-domestic-consumers); [TNERC Tariff Order No. 7 of 2026](https://tnerc.tn.gov.in/Orders/files/TO-Suo-motu%20O071220261822.pdf)). Tamil Nadu has about 2.46 crore domestic consumers (TNPDCL figures as reported by DT Next).

The first AC is what pushes a family over. An AC run all night at 18°C uses several units a night, and the family cannot see it happening:

- The meter shows a running total. Nobody reads it mid-cycle, and nobody knows what a single night adds.
- Nobody knows what their own AC draws at 18°C compared with 24°C. The star label is a lab figure.
- The bill arrives after the cycle closes, when nothing can be changed.
- Today's tools each cover one piece. Wi-Fi ACs and smart plugs need new hardware. IR remote apps control the AC but know nothing about the limit. Meter-LED apps measure but do not act. Cloud assistants need the internet and send household data away.

## 2. Users

**Primary:** a household on Gruha Jyothi in Karnataka, in its first or second summer with an AC, using roughly 150 to 200 units a month.

**Second, tested:** a Tamil Nadu household near the 500-unit line every two months. The prototype was tested in one.

**Person holding the phone:** whoever pays the bill or bought the AC, usually aged 22 to 40, comfortable with an Android phone, speaks Hinglish, Kannada-English, Tamil-English or English.

**Later:** Telangana's 200-unit Gruha Jyothi (about 52.8 lakh beneficiaries, [Hans India](https://assets.thehansindia.com/telangana/gruha-jyothi-scheme-benefits-over-52-lakh-households-1036202)), then any home on slab tariffs. Setup already has an "Other" option with its own limit and cycle length.

## 3. Goal

Keep the family's free electricity free, without making them uncomfortable at night, using only the phone they already own.

Success for the prototype:

| Measure | Target |
|---|---|
| Full flow (scan, projection, ask, plan, apply) in airplane mode | 10 runs in a row without a crash |
| Request understood fully right on the labelled request sets | 85% or better, fully offline (measured: 96% of 198, 97% of 44 fresh, 60% of 20 fresh Tamil-English before fixes) |
| Watt Check against a stopwatch count on the same meter | within 10% |
| Meter reading by camera on the real meter | correct, or corrected by the user in one tap |
| Ask screen, speech end to plan on screen | under 8 seconds on a Galaxy M35 |

## 4. What the app does

### 4.1 Setup (once)
The user picks the state (Karnataka, Tamil Nadu or Other), which sets the billing cycle (30 or 60 days) and the starting limit, then types the meter reading on the last bill, how many days ago it was taken, and the usual AC night (temperature, switch-off time, bedtime). A made-up Gruha Jyothi sample home is available and labelled wherever it shows.

### 4.2 Scan the meter
The user points the camera at the meter. The app reads the kWh value, asks the user to confirm or correct it, and saves it. Home then shows units used so far, the projected end-of-cycle total and the limit, for example "Heading for 256 units. That is 56 units over." Readings on two different days let the app learn what everything except the AC uses each day.

### 4.3 Watt Check
The user first counts with the AC off, to get the rest of the house. Then they set the AC to a temperature with its own remote, wait five minutes, and count again. The camera watches the meter's pulse LED for 60 seconds, counts blinks and computes watts; the AC's own draw is the difference:

`watts = 3,600,000 × blinks ÷ (imp/kWh × seconds)`

Example: 10 blinks in 8 seconds on a 3200 imp/kWh meter is 1,406 W. Each result is saved against its temperature. Two or more points form the AC's own power curve. A tap-on-each-blink mode is the fallback.

### 4.4 Ask
The user speaks or types a request in English, Hinglish, Kannada-English or Tamil-English, for example "Free bill chahiye, par neend kharab nahi honi chahiye" or "Amma ku kulirudhu". A keyword parser turns it into constraints (temperature, sleep mode, off time: exactly the time named, or at least until morning). An optional on-device language model reads the same request as a check and the screen says whether they agree; it never decides, because measured on the request sets it was far less accurate than the parser (README). The calculator checks every candidate plan. The screen shows each step and up to three plans, each with setpoint, sleep mode, off time, units per night and projected end-of-cycle total. When no plan fits the wishes, it shows the smallest change that does.

The model never does arithmetic. Every number on screen comes from the calculator.

### 4.5 Apply
One tap sends the chosen plan to the AC through the `AcLink` interface and logs it. In this prototype the link is a simulated split-AC AC on screen, clearly labelled "Simulated AC". On a phone with an IR blaster, an IR link replaces it with no other change.

## 5. Requirements

### Must have (prototype)
- Runs fully offline. The APK has no network permission.
- Meter reading by camera with confirm-and-correct.
- Watt Check with automatic blink counting and a manual fallback.
- Calculator with unit tests: watts at a setpoint, units per night, end-of-cycle projection, plan search under the limit with a 5-unit safety margin, least-overrun plan when nothing fits.
- Visible steps (`get_status`, `list_plans`, calculator) from request to plan; the keyword parser decides, the optional model checks, with a 20-second timeout.
- On-device speech with typed input always available.
- Simulated AC behind `AcLink`.

### Should have
- Hindi speech recognition as well as en-IN.
- Plan history on Home.

### Not in the prototype
- Real IR sending (a Hitachi AC1 encoder exists and is tested against upstream frames, but the user's AC is a York 2-ton and its protocol is not identified yet) (the Galaxy M35 has no IR blaster; planned for the iQOO 16).
- Reading the bill or the AC's sticker by camera (typed in Setup).
- Kannada and Tamil script, and Telugu (Kannada-English and Tamil-English in Latin letters work).
- Any server, account or cloud AI call.

## 6. Constraints

- Device: Samsung Galaxy M35 (Exynos 1380, Android 17). Final: iQOO 16.
- Optional model: Qwen2.5 0.5B instruct, about 550 MB, through MediaPipe LLM Inference, imported in Settings.
- Deadline: prototype video, repository and APK on December 20, 2026.
- Every figure shown to a judge must be either measured or labelled as an example.

## 7. Business

Free for households, and running costs are close to zero because everything runs on the user's phone: no servers, no accounts.

**Why now.** Fewer than one in five Indian households owns an AC, and the IEA expects India to add about 200 million household ACs by 2035 ([IEA World Energy Outlook 2026, via Hans India](https://www.thehansindia.com/amp/business/india-to-add-200-million-in-next-decade-driving-global-energy-demand-growth-iea-1144677)). Each first AC lands in a home that a free-unit scheme judges against its AC-free past.

**Where the users are.** Gruha Jyothi in Karnataka (about 1.42 crore registered households), Gruha Jyothi in Telangana (about 52.8 lakh), and Tamil Nadu's 200-free-units rule (about 2.46 crore domestic consumers). These are the headline figures reported by the press, not a count of AC owners; the AC-owning share is the market.

Who could pay:
- **Phone makers with IR blasters** (iQOO, vivo, Xiaomi): a reason to choose a phone with IR, as a preinstalled or partner app.
- **Electricity companies:** night AC load drives peak demand; an opt-in programme with anonymous summaries helps them plan.
- **AC brands and service companies:** Watt Check shows an AC drawing far more than its label, which is a service lead.

**What we heard so far (20 December 2026, WhatsApp, Tamil Nadu, names removed).**

| Home | AC | What they said |
|---|---|---|
| Developer's own home (Tamil Nadu) | York 2-ton, about 10 years | 200 units are free; since the AC the home uses about 400 to 500 units, at the 500-unit line. Would use a free app that warns mid-cycle and gives AC settings that keep the bill under the limit |

Three to four other AC-owning families replied too, with AC ages of about 5 to 10 years (2-ton and 1.5-ton, including Hitachi and York); their answers on the bill and the app are not recorded yet.

Small and informal: the only full answer is from the developer's own home. It shows the target is real (ACs owned 5 to 10 years, homes at the line), not that families will pay or keep using the app.

Open before the Final: interviews with five Gruha Jyothi families in Bengaluru and one real crossed-limit bill (blurred).

## 8. Risks

| Risk | Response |
|---|---|
| Camera cannot read the meter's LCD digits | Typed entry, with the scan as an assist |
| Model too slow or wrong on the M35 | Keyword parser picks the plan; the model only explains it |
| Camera misses LED blinks | Tap-on-each-blink mode |
| Judges want a real AC | Say plainly the AC is simulated in this round; show the `AcLink` seam and the iQOO 16 plan |
| Seasonality (December) | Present it as ready for summer 2027 |
