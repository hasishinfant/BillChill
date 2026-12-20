"""Writes docs/img/architecture.svg: the whole app in one picture.

Usage: python3 tools/make_architecture.py   (run from the repo root)
"""
from xml.sax.saxutils import escape

W, H = 1600, 1040
PAPER, PANEL, INK, GREY, ORANGE, LCD, SAFE = "#ECEDF0", "#FFFFFF", "#1C1D21", "#5E6168", "#F59A28", "#FFE2BC", "#1E7B4A"
FONT = "Helvetica Neue, Helvetica, Arial, sans-serif"

COLS = {"A": 40, "B": 430, "C": 830, "D": 1230}
CW = 330
ROW0, PITCH, BH = 150, 140, 112

out = []
def text(x, y, s, size=14, weight="normal", fill=INK, anchor="start", mono=False):
    fam = "SF Mono, Menlo, monospace" if mono else FONT
    out.append(f'<text x="{x}" y="{y}" font-family="{fam}" font-size="{size}" font-weight="{weight}" fill="{fill}" text-anchor="{anchor}">{escape(s)}</text>')

def box(x, y, w, h, title, lines, fill=PANEL, dashed=False, tag=None, stroke=None):
    dash = ' stroke-dasharray="7 5"' if dashed else ""
    st = stroke or ("#9A9DA4" if dashed else "none")
    out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="16" fill="{fill}" stroke="{st}" stroke-width="1.6"{dash}/>')
    text(x + 16, y + 28, title, 16, "bold")
    if tag: text(x + w - 14, y + 28, tag, 11, "bold", GREY, "end")
    for i, l in enumerate(lines):
        text(x + 16, y + 50 + i * 19, l, 13.2, fill=GREY)

def arrow(x1, y1, x2, y2, dashed=False, color=INK, label=None):
    dash = ' stroke-dasharray="7 5"' if dashed else ""
    out.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{color}" stroke-width="2"{dash} marker-end="url(#a)"/>')
    if label: text((x1 + x2) / 2, min(y1, y2) - 7, label, 11, "bold", GREY, "middle")

def row(i): return ROW0 + i * PITCH

out.append(f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">')
out.append(f'<defs><marker id="a" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 z" fill="{INK}"/></marker></defs>')
out.append(f'<rect width="{W}" height="{H}" fill="{PAPER}"/>')
text(40, 52, "BillChill architecture: everything runs on the phone", 30, "bold")
text(40, 82, "Sense with the phone's hardware, understand the request, let tested arithmetic decide, then act. Solid = built and checked on a Galaxy M35. Dashed = built, not yet proven on hardware.", 14.5, fill=GREY)

heads = [("A", "1 · SENSE", "phone hardware"), ("B", "2 · UNDERSTAND", "turn signals into facts"),
         ("C", "3 · DECIDE", "tested arithmetic, no model"), ("D", "4 · ACT", "what the family sees and hears")]
for k, h, sub in heads:
    text(COLS[k], 128, h, 14, "bold", ORANGE if k == "C" else INK)
    text(COLS[k] + 8 + len(h) * 10.5, 128, sub, 13, fill=GREY)

# 1 · Sense
A = COLS["A"]
box(A, row(0), CW, BH, "Camera → ML Kit OCR", ["Scan meter: reads the kWh digits,", "offline. MeterText picks the number;", "far-from-last readings are flagged."], tag="CameraX")
box(A, row(1), CW, BH, "Camera → PulseDetector", ["Watt Check: counts the meter's LED", "blinks for 60 s, AC off then AC on.", "Tap-on-blink fallback."], tag="CameraX")
box(A, row(2), CW, BH, "Microphone → speech to text", ["Android SpeechRecognizer, on-device", "recognizer when the phone has one."])
box(A, row(3), CW, BH, "Keyboard and example chips", ["\"Free bill chahiye, par neend kharab", "nahi\" · \"Amma ku kulirudhu\" ·", "\"4 gantege off maadi\""])
box(A, row(4), CW, BH, "AlarmManager at bedtime", ["15 minutes before bed, and again", "after a reboot too."])

# 2 · Understand
B = COLS["B"]
box(B, row(0), CW, BH, "Household", ["Meter readings → units used so far,", "day of cycle, and everything-else", "per day (CEEW 3.15 until learned)."])
box(B, row(1), CW, BH, "AC cost curve", ["Watts at each °C from Watt Check.", "Rated power and BEE's 6% per °C", "fill in until it is measured."])
box(B, row(2), CW, BH + PITCH - 6, "KeywordParser → Constraints", ["English, Hinglish, Tamil-English,", "Kannada-English. Out comes:", "temperature range · sleep mode ·", "off time (\"off at 4\" = exactly 04:00,", "\"till morning\" = at least 05:30).", "", "96% of 198 tuned requests, 97% of 44", "fresh ones. Tamil-English: 60% on fresh", "phrasings before fixes, 100% after."])
box(B, row(4), CW, BH, "Qwen2.5 0.5B via MediaPipe", ["Optional, imported in Settings. Reads", "the same request and only checks the", "parser (36% alone vs parser 96%)."], dashed=True, tag="CHECK ONLY")

# 3 · Decide (the core)
C = COLS["C"]
top, bottom = row(0), row(4) + BH
out.append(f'<rect x="{C - 10}" y="{top - 10}" width="{CW + 20}" height="{bottom - top + 20}" rx="22" fill="{LCD}" stroke="{ORANGE}" stroke-width="2"/>')
inner = (bottom - top - 3 * 14) / 4
items = [
    ("Schemes", ["Karnataka Gruha Jyothi (30 days, own", "entitlement ≤ 200), Tamil Nadu (60 days,", "500-unit cliff), or your own limit.", "Each rule carries its source."]),
    ("Calculator", ["Tries every plan: 24-27 °C × sleep ramp", "× 13 off times. Keeps those 5+ units", "under the limit, or the smallest change.", "Every number on screen comes from here."]),
    ("Money", ["TNERC slab rates and free units; your", "own price in Karnataka. Crossing day,", "rupees saved, tonight's unit budget.", "TN: 500 → 501 units costs about ₹504 more."]),
    ("PlanWords", ["Says the plan back in the request's", "language: Tamil, Kannada, Hindi or", "English script. Read aloud speaks the", "same words with the phone's own voice."]),
]
for i, (t, ls) in enumerate(items):
    box(C, top + i * (inner + 14), CW, inner, t, ls)

# 4 · Act
D = COLS["D"]
box(D, row(0), CW, BH, "Remote-style screens", ["Compose: Home LCD with units and", "crossing day, Ask with checked plans,", "AC remote, Scan, Watt Check, Settings."], tag="COMPOSE")
box(D, row(1), CW, BH, "AcLink → simulated AC", ["Today: SimulatedAcLink on screen,", "with a beep (the M35 has no IR).", "Same interface for real IR below."])
box(D, row(2), CW, BH, "IrAcLink → real AC over IR", ["Hitachi AC1 encoder (:ir, LGPL port,", "byte-checked) → ConsumerIrManager.", "Not yet tried on a real AC (iQOO 16)."], dashed=True)
box(D, row(3), CW, BH, "Read aloud and share", ["TextToSpeech in the request's language;", "Share sends the plan to whoever holds", "the remote (WhatsApp)."])
box(D, row(4), CW, BH, "Bedtime notification", ["\"Tonight: 24°C, sleep mode, off 04:30\"", "with an Apply button: the plan reaches", "the AC without opening the app."])

# Arrows: sense → understand
for r in (0, 1):
    arrow(A + CW + 4, row(r) + BH / 2, B - 6, row(r) + BH / 2)
arrow(A + CW + 4, row(2) + BH / 2, B - 6, row(2) + BH / 2, label="text")
arrow(A + CW + 4, row(3) + BH / 2, B - 6, row(3) + BH / 2, label="text")
arrow(B + CW / 2, row(3) + BH + 2, B + CW / 2, row(4) - 6, dashed=True)
# understand → decide
arrow(B + CW + 4, row(0) + BH / 2, C - 16, row(0) + BH / 2, label="units")
arrow(B + CW + 4, row(1) + BH / 2, C - 16, row(1) + BH / 2, label="W/°C")
arrow(B + CW + 4, row(2) + BH, C - 16, row(2) + BH, label="wishes")
arrow(B + CW + 4, row(4) + BH / 2, C - 16, row(4) + BH / 2, dashed=True, label="agrees?")
# bedtime goes straight to the core, under the Understand column
out.append(f'<path d="M{A + CW / 2},{row(4) + BH + 2} V{row(4) + BH + 30} H{C - 30} V{row(4) + BH - 20} H{C - 16}" fill="none" stroke="{INK}" stroke-width="2" marker-end="url(#a)"/>')
text((A + C) / 2, row(4) + BH + 24, "tonight's plan, computed in the background", 11, "bold", GREY, "middle")
# decide → act
for r in (0, 1, 3, 4):
    arrow(C + CW + 14, row(r) + BH / 2, D - 6, row(r) + BH / 2)
arrow(C + CW + 14, row(2) + BH / 2, D - 6, row(2) + BH / 2, dashed=True)

# Bottom band
y = 900
out.append(f'<rect x="40" y="{y}" width="{W - 80}" height="104" rx="18" fill="{INK}"/>')
band = [("No INTERNET permission", "Readings show when a home is empty, so", "nothing leaves the phone."),
        ("Stored on the phone", "SharedPreferences: setup, readings,", "the AC cost curve, the bedtime switch."),
        ("Public numbers, cited", "TNERC tariff order, Gruha Jyothi rule,", "BEE (6%/°C), CEEW smart-meter data."),
        ("Language picks, maths decides", "No number on screen comes from a model;", "every one comes from tested code.")]
for i, (t, a, b) in enumerate(band):
    x = 64 + i * 382
    text(x, y + 34, t, 16, "bold", "#FFB653")
    text(x, y + 59, a, 13.2, fill="#E4E5E8"); text(x, y + 79, b, 13.2, fill="#E4E5E8")

out.append("</svg>")
open("docs/img/architecture.svg", "w").write("\n".join(out))
print("docs/img/architecture.svg")
