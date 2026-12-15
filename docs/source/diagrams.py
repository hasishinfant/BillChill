"""Draws the BillChill diagrams as black-and-white SVG files.

Run: python3 docs/source/diagrams.py  (writes into docs/diagrams/)
"""
from html import escape
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "diagrams"
OUT.mkdir(exist_ok=True)

SANS = '"Helvetica Neue", Helvetica, Arial, sans-serif'
MONO = 'Menlo, "SF Mono", monospace'
HW = "#ececec"   # light grey fill for phone hardware
GREY = "#555"


class SVG:
    def __init__(self, w, h, uid):
        self.w, self.h, self.uid, self.p = w, h, uid, []

    def add(self, s):
        self.p.append(s)

    def text(self, x, y, s, size=8.8, anchor="middle", weight=400,
             italic=False, fill="#000", font=SANS, spacing=0, halo=False):
        style = f'font-family:{font};font-size:{size}px;font-weight:{weight};fill:{fill}'
        if halo:
            style += ';paint-order:stroke;stroke:#fff;stroke-width:3.5px;stroke-linejoin:round'
        if italic:
            style += ";font-style:italic"
        if spacing:
            style += f";letter-spacing:{spacing}px"
        self.add(f'<text x="{x}" y="{y}" text-anchor="{anchor}" style=\'{style}\'>{escape(s)}</text>')

    def rect(self, x, y, w, h, rx=6, fill="#fff", stroke=1.2, dash=None):
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" '
                 f'fill="{fill}" stroke="#000" stroke-width="{stroke}"{d}/>')

    def box(self, x, y, w, h, title=None, lines=(), stereo=None, fill="#fff",
            rx=6, mono=(), anchor="middle", tsize=10.3, lsize=8.7, top=15):
        self.rect(x, y, w, h, rx=rx, fill=fill)
        cx = x + w / 2 if anchor == "middle" else x + 8
        cur = y + top
        if stereo:
            self.text(cx, cur, stereo.upper(), size=7, fill=GREY, spacing=0.8, anchor=anchor)
            cur += 13
        if title:
            self.text(cx, cur, title, size=tsize, weight=700, anchor=anchor)
            cur += 13.5
        for i, ln in enumerate(lines):
            if i in mono:
                self.text(cx, cur, ln, size=7.6, font=MONO, anchor=anchor)
            else:
                self.text(cx, cur, ln, size=lsize, anchor=anchor)
            cur += 12

    def cylinder(self, x, y, w, h, title, lines=(), stereo=None):
        rx, ry = w / 2, 9
        cx = x + w / 2
        self.add(f'<path d="M{x},{y+ry} L{x},{y+h-ry} A{rx},{ry} 0 0 0 {x+w},{y+h-ry} '
                 f'L{x+w},{y+ry}" fill="#fff" stroke="#000" stroke-width="1.2"/>')
        self.add(f'<ellipse cx="{cx}" cy="{y+ry}" rx="{rx}" ry="{ry}" fill="#fff" '
                 f'stroke="#000" stroke-width="1.2"/>')
        cur = y + 2 * ry + 15
        if stereo:
            self.text(cx, cur, stereo.upper(), size=7, fill=GREY, spacing=0.8)
            cur += 13
        self.text(cx, cur, title, size=10.3, weight=700)
        cur += 13.5
        for ln in lines:
            self.text(cx, cur, ln, size=8.7)
            cur += 12

    def arrow(self, pts, dashed=False, both=False, label=None, lpos=None,
              lanchor="start", end=True, width=1.1):
        d = "M" + " L".join(f"{a},{b}" for a, b in pts)
        dash = ' stroke-dasharray="4 3"' if dashed else ""
        me = f' marker-end="url(#{self.uid}a)"' if end else ""
        ms = f' marker-start="url(#{self.uid}a)"' if both else ""
        self.add(f'<path d="{d}" fill="none" stroke="#000" stroke-width="{width}"{dash}{me}{ms}/>')
        if label:
            lx, ly = lpos
            self.text(lx, ly, label, size=8, italic=True, anchor=lanchor, halo=True)

    def line(self, x1, y1, x2, y2, w=1, dash=None, color="#000"):
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.add(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{color}" '
                 f'stroke-width="{w}"{d}/>')

    def actor(self, x, y):
        self.add(f'<circle cx="{x}" cy="{y+8}" r="7.5" fill="#fff" stroke="#000" stroke-width="1.2"/>')
        self.line(x, y + 15.5, x, y + 40, 1.2)
        self.line(x - 14, y + 24, x + 14, y + 24, 1.2)
        self.line(x, y + 40, x - 11, y + 56, 1.2)
        self.line(x, y + 40, x + 11, y + 56, 1.2)

    def save(self, name):
        defs = (f'<defs><marker id="{self.uid}a" viewBox="0 0 10 10" refX="9.5" refY="5" '
                f'markerWidth="7" markerHeight="7" orient="auto-start-reverse">'
                f'<path d="M0,0.5 L10,5 L0,9.5 z" fill="#000"/></marker></defs>')
        svg = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.w} {self.h}" '
               f'width="100%" role="img">{defs}' + "".join(self.p) + "</svg>")
        (OUT / f"{name}.svg").write_text(svg)


# ---------------------------------------------------------------- 1. system architecture
def architecture():
    s = SVG(680, 860, "ar")
    # outside the phone: inputs
    s.box(20, 12, 150, 70, "Electricity meter", ["kWh display", "pulse LED (imp/kWh)"])
    s.box(190, 12, 150, 70, "Bill and AC sticker", ["free-unit limit, tariff", "brand, tonnage, star rating"])
    s.actor(455, 14)
    s.text(478, 34, "Household member", size=10.3, weight=700, anchor="start")
    s.text(478, 48, "speaks Hinglish or English", anchor="start")
    s.text(478, 60, "confirms readings, taps Apply", anchor="start")

    # the phone
    s.rect(10, 116, 660, 594, rx=18, stroke=1.6)
    s.text(28, 135, "ANDROID PHONE", size=8.5, weight=700, anchor="start", spacing=1)
    s.text(118, 135, "Kotlin app, fully offline, no login, no server", size=8.5, anchor="start", fill=GREY)

    # input hardware
    s.box(30, 148, 310, 40, "Camera", ["CameraX: preview, still capture, frame analysis"], fill=HW, top=16)
    s.box(360, 148, 140, 40, "Microphone", ["on-device speech input"], fill=HW, top=16)
    s.box(520, 148, 140, 40, "Touchscreen", ["confirm, edit, Apply"], fill=HW, top=16)

    s.arrow([(95, 82), (95, 147)], dashed=True, label="digits and LED blinks", lpos=(101, 104))
    s.arrow([(265, 82), (265, 147)], dashed=True, label="printed text", lpos=(271, 104))
    s.arrow([(452, 72), (452, 96), (430, 96), (430, 147)], dashed=True, label="voice", lpos=(424, 108), lanchor="end")
    s.arrow([(462, 72), (462, 96), (590, 96), (590, 147)], label="tap", lpos=(596, 108))

    # modules row 1
    s.box(30, 226, 150, 96, "Meter and bill reader",
          ["ML Kit Text Recognition v2", "bundled model, offline", "kWh filter, 5-frame vote", "user confirms each value"],
          stereo="capture")
    s.box(190, 226, 150, 96, "Pulse-LED counter",
          ["CameraX frame analysis", "brightness in a small box", "counts blinks for 60 s", "AC set first, via IR"],
          stereo="watt check")
    s.box(360, 226, 140, 96, "Speech to text",
          ["SpeechRecognizer", "on-device, hi-IN and en-IN", "editable transcript", "fallback: whisper.cpp"],
          stereo="voice")
    s.box(520, 226, 140, 244, "Jetpack Compose", [], stereo="ui")
    for i, name in enumerate(["Setup", "Home gauge", "Scan meter", "Ask and plan card", "Apply"]):
        s.rect(532, 268 + i * 30, 116, 22, rx=4)
        s.text(590, 282.5 + i * 30, name, size=8.7)
    s.text(590, 432, "ViewModel", size=8.7)
    s.text(590, 444, "Kotlin StateFlow", size=8.7)

    s.arrow([(105, 188), (105, 225)])
    s.arrow([(265, 188), (265, 225)])
    s.arrow([(430, 188), (430, 225)])
    s.arrow([(590, 188), (590, 225)])

    # modules row 2
    s.cylinder(30, 362, 150, 112, "Room (SQLite)",
               ["household, readings,", "watt samples, plans,", "apply log"], stereo="ledger")
    s.box(190, 362, 310, 108, "On-device LLM agent",
          ["Qwen3 1.7B or a Gemma model, via LiteRT-LM, on NPU/GPU",
           "tools: get_status  list_plans  simulate_plan  apply_plan",
           "JSON tool calls, checked against a schema",
           "fallback: keyword intent parser",
           "writes words only; every number comes from the Calculator"],
          stereo="agent", mono=(1,))

    s.arrow([(105, 322), (105, 361)], label="readings", lpos=(99, 345), lanchor="end")
    s.arrow([(265, 322), (265, 340), (150, 340), (150, 363)], label="watts at each setpoint", lpos=(160, 354))
    s.arrow([(430, 322), (430, 361)], label="transcript", lpos=(436, 345))
    s.arrow([(500, 416), (519, 416)])
    s.text(509, 409, "plan", size=8, italic=True)

    # modules row 3
    s.box(190, 510, 150, 98, "Pure Kotlin, JUnit-tested",
          ["projects the month end", "searches 64 night plans", "keeps a 5-unit margin", "uses the Watt Check curve"],
          stereo="calculator")
    s.box(360, 510, 140, 98, "Heat check",
          ["getThermalHeadroom()", "loads the LLM only", "when the phone is cool", "else keyword parser"],
          stereo="thermal governor")
    s.box(520, 510, 140, 98, "AC protocol encoder",
          ["Daikin, Hitachi, Panasonic", "port of IRremoteESP8266", "(LGPL-2.1, credited)", "full state per command"],
          stereo="ir module")

    s.arrow([(265, 470), (265, 509)], both=True, label="tool calls", lpos=(271, 493))
    s.arrow([(105, 474), (105, 560), (189, 560)], both=True, label="reads and writes", lpos=(112, 552))
    s.arrow([(430, 509), (430, 471)], label="allow or fall back", lpos=(436, 493))
    s.arrow([(590, 470), (590, 509)], label="Apply", lpos=(596, 493))

    # hardware row
    s.box(360, 646, 140, 40, "Thermal sensors", ["PowerManager"], fill=HW, top=16)
    s.box(520, 646, 140, 40, "IR blaster", ["ConsumerIrManager.transmit()"], fill=HW, top=16, mono=())
    s.box(30, 646, 310, 40, "NPU / GPU / CPU", ["runs Voice and Agent inference in short bursts"], fill=HW, top=16)
    s.arrow([(430, 646), (430, 609)], label="headroom", lpos=(436, 630))
    s.arrow([(590, 608), (590, 645)], label="38 kHz pattern", lpos=(596, 630))

    # outside the phone: outputs
    s.arrow([(590, 686), (590, 759)], dashed=True)
    s.arrow([(590, 730), (420, 730), (420, 759)], dashed=True, label="infrared, one command per night",
            lpos=(505, 724), lanchor="middle")
    s.box(340, 760, 160, 78, "Split AC (indoor unit)",
          ["the family's existing AC", "runs the plan with its own", "sleep mode and off-timer"])
    s.box(520, 760, 150, 78, "Demo prop",
          ["ESP32 + VS1838B receiver", "OLED shows what it decoded", "LED blinks like a meter"])

    # legend
    s.rect(20, 760, 300, 78, rx=4, stroke=0.8)
    s.text(30, 776, "LEGEND", size=7, fill=GREY, anchor="start", spacing=0.8)
    s.arrow([(30, 790), (70, 790)])
    s.text(78, 793, "data and control inside the app", size=8.5, anchor="start")
    s.arrow([(30, 806), (70, 806)], dashed=True)
    s.text(78, 809, "light, sound or infrared in the room", size=8.5, anchor="start")
    s.rect(30, 816, 18, 12, rx=2, fill=HW, stroke=1)
    s.text(56, 826, "phone hardware", size=8.5, anchor="start")
    s.rect(150, 816, 18, 12, rx=2, stroke=1)
    s.text(176, 826, "app module", size=8.5, anchor="start")
    s.save("architecture")


# ---------------------------------------------------------------- 2. sequence diagram
def sequence():
    lanes = ["Family", "Compose UI", "Speech", "Agent (LLM)", "Calculator", "Room ledger", "IR module", "AC + prop"]
    W, top, step = 680, 14, 30
    s = SVG(W, 650, "sq")
    lw = W / len(lanes)
    xs = [lw * i + lw / 2 for i in range(len(lanes))]
    msgs = [
        (0, 1, "taps the mic", False),
        (1, 2, "listen (hi-IN, en-IN)", False),
        (2, 1, "transcript, editable", True),
        (1, 3, "request + tool list", False),
        (3, 4, "get_status()", False),
        (4, 5, "readings, limit, curve", False),
        (5, 4, "rows", True),
        (4, 3, "131 used, heading for 236", True),
        (3, 4, "list_plans(constraints)", False),
        (4, 3, "top 3 plans", True),
        (3, 4, "simulate_plan(25°C...)", False),
        (4, 3, "month ends at 194", True),
        (3, 1, "plan card + explanation", True),
        (0, 1, "taps Apply", False),
        (1, 6, "apply_plan(plan)", False),
        (6, 7, "IR frame: 25°C, sleep, off 05:30", False),
        (6, 5, "log what was sent", False),
        (1, 0, "\"Did the AC beep?\"", True),
    ]
    bottom = top + 44 + step * (len(msgs) + 1)
    for x, name in zip(xs, lanes):
        if name == "Family":
            s.actor(x, top - 6)
            s.text(x, top + 62, name, size=9, weight=700)
            start = top + 68
        else:
            s.rect(x - 38, top + 6, 76, 30, rx=4, fill=HW if name in ("Speech", "IR module") else "#fff")
            s.text(x, top + 25, name, size=8.8, weight=700)
            start = top + 36
        s.line(x, start, x, bottom, 0.9, dash="3 3", color="#444")
    y = top + 92
    for i, (a, b, label, ret) in enumerate(msgs, 1):
        x1, x2 = xs[a], xs[b]
        off = 4 if x2 > x1 else -4
        s.arrow([(x1 + off, y), (x2 - off, y)], dashed=ret, width=1)
        mid = (x1 + x2) / 2
        s.text(mid, y - 4, f"{i}. {label}", size=8.6, halo=True)
        y += step
    # note
    ny = y - 2
    s.rect(xs[3] - 40, ny, 300, 34, rx=0, stroke=0.9)
    s.text(xs[3] - 30, ny + 14, "Every number on the plan card comes from the Calculator.", size=8, anchor="start")
    s.text(xs[3] - 30, ny + 26, "The LLM only chooses constraints and writes the explanation.", size=8, anchor="start")
    s.h = ny + 40
    s.save("sequence")


# ---------------------------------------------------------------- 3. Watt Check flowchart
def wattcheck():
    s = SVG(680, 560, "wc")
    cx, bw = 190, 250
    steps = [
        ("Base load", "AC off: count pulses for 60 s at the meter"),
        ("Set the AC", "phone sends 24°C over IR (or the family uses the remote)"),
        ("Let it settle", "5-minute timer while the compressor steadies"),
        ("Count", "camera on the pulse LED, 60 s, blinks n"),
        ("Convert", "W = 3,600,000 × n ÷ (imp/kWh × seconds)"),
        ("Save", "(setpoint, W minus base load) into the ledger"),
    ]
    y = 14
    centers = []
    for t, d in steps:
        s.box(cx - bw / 2, y, bw, 44, t, [d], top=17)
        centers.append(y)
        y += 64
    for c in centers[:-1]:
        s.arrow([(cx, c + 44), (cx, c + 63)])
    # decision
    dy = y + 6
    s.arrow([(cx, centers[-1] + 44), (cx, dy - 1)])
    s.add(f'<path d="M{cx},{dy} L{cx+70},{dy+30} L{cx},{dy+60} L{cx-70},{dy+30} z" '
          f'fill="#fff" stroke="#000" stroke-width="1.2"/>')
    s.text(cx, dy + 28, "More", size=9.5, weight=700)
    s.text(cx, dy + 40, "setpoints?", size=9.5, weight=700)
    # yes loop back to "Set the AC"
    s.arrow([(cx - 70, dy + 30), (30, dy + 30), (30, centers[1] + 22), (cx - bw / 2 - 1, centers[1] + 22)],
            label="yes: next of 22°C, 26°C", lpos=(36, dy + 24))
    # no
    ey = dy + 84
    s.arrow([(cx, dy + 60), (cx, ey - 1)], label="no", lpos=(cx + 6, dy + 76))
    s.box(cx - bw / 2, ey, bw, 44, "Cost curve ready", ["watts at each setpoint, for this AC, in this room"], top=17)

    # side panel: worked example
    px, py, pw = 360, 14, 300
    s.rect(px, py, pw, 196, rx=4, stroke=1)
    s.text(px + 14, py + 22, "WORKED EXAMPLE", size=7.5, fill=GREY, anchor="start", spacing=0.8)
    rows = [
        ("Meter label", "3,200 imp/kWh"),
        ("Blinks counted", "10"),
        ("Time taken", "8 seconds"),
        ("Power", "3,600,000 × 10 ÷ (3,200 × 8)"),
        ("", "= 1,406 W"),
    ]
    yy = py + 44
    for k, v in rows:
        s.text(px + 14, yy, k, size=9, anchor="start", fill=GREY)
        s.text(px + 120, yy, v, size=9, anchor="start", weight=700 if v.startswith("=") else 400)
        yy += 18
    s.line(px + 14, yy - 4, px + pw - 14, yy - 4, 0.6)
    s.text(px + 14, yy + 12, "One blink is a fixed slice of energy, so the", size=8.7, anchor="start")
    s.text(px + 14, yy + 24, "time between blinks gives real power. Power", size=8.7, anchor="start")
    s.text(px + 14, yy + 36, "factor is already counted by the meter.", size=8.7, anchor="start")
    s.text(px + 14, yy + 52, "Numbers above are an example, not a measurement.", size=8, anchor="start", italic=True)

    # side panel: why it works in the room
    qy = py + 216
    s.rect(px, qy, pw, 168, rx=4, stroke=1)
    s.text(px + 14, qy + 22, "PRACTICAL LIMITS AND HOW THEY'RE HANDLED", size=7.5, fill=GREY, anchor="start", spacing=0.8)
    notes = [
        "Meter outside, AC inside: the phone sets the AC first,",
        "then the timer gives time to walk to the meter.",
        "Other appliances running: switch off big loads, and",
        "the AC-off reading is subtracted as base load.",
        "Inverter AC power drifts: count longer, repeat once,",
        "and keep the average.",
        "LED hard to see: the camera picks up faint and",
        "infrared LEDs; else time 10 blinks by hand.",
    ]
    for i, n in enumerate(notes):
        s.text(px + 14, qy + 42 + i * 14.5, n, size=8.7, anchor="start")
    s.h = ey + 60
    s.save("wattcheck")


# ---------------------------------------------------------------- 4. data model
def datamodel():
    s = SVG(680, 330, "dm")

    def table(x, y, w, name, cols):
        h = 24 + 14 * len(cols) + 8
        s.rect(x, y, w, h, rx=3, stroke=1.2)
        s.add(f'<rect x="{x}" y="{y}" width="{w}" height="22" fill="{HW}" stroke="#000" stroke-width="1.2"/>')
        s.text(x + w / 2, y + 15, name, size=9.5, weight=700)
        for i, c in enumerate(cols):
            s.text(x + 8, y + 37 + i * 14, c, size=7.9, font=MONO, anchor="start")
        return h

    table(240, 10, 200, "Household",
          ["id  PK", "ac_brand, tonnage, star", "rated_watts", "free_limit_units", "tariff_per_unit", "cycle_start_date"])
    table(10, 180, 155, "MeterReading",
          ["id  PK", "household_id  FK", "taken_at", "kwh", "source  camera|manual"])
    table(180, 180, 155, "WattSample",
          ["id  PK", "household_id  FK", "setpoint_c", "pulses, seconds", "imp_per_kwh, watts"])
    table(350, 180, 155, "Plan",
          ["id  PK", "household_id  FK", "setpoint_c, sleep_ramp", "off_time", "projected_units"])
    table(520, 180, 150, "ApplyLog",
          ["id  PK", "plan_id  FK", "sent_at", "protocol", "ac_beeped  yes|no"])

    # relationships with crow's feet
    def crow(x, y):  # many-end pointing down into a table top at (x, y)
        s.line(x, y - 10, x - 6, y, 1.1)
        s.line(x, y - 10, x + 6, y, 1.1)
        s.line(x, y - 10, x, y, 1.1)

    hub_y = 150
    s.line(340, 120, 340, hub_y, 1.1)
    s.line(334, 128, 346, 128, 1.1)  # "one" bar
    s.line(87, hub_y, 427, hub_y, 1.1)
    for x in (87, 257, 427):
        s.line(x, hub_y, x, 170, 1.1)
        crow(x, 180)
    # Plan 1 -- * ApplyLog
    s.line(505, 230, 519, 230, 1.1)
    s.line(509, 224, 509, 236, 1.1)
    s.line(512, 230, 520, 224, 1.1)
    s.line(512, 230, 520, 236, 1.1)
    s.text(340, 166, "one household has many", size=8, italic=True)
    s.text(595, 300, "one plan, many sends", size=8, italic=True)
    s.save("datamodel")


# ---------------------------------------------------------------- 5. screens
def screens():
    s = SVG(680, 360, "sc")
    pw, ph, gap = 150, 320, 20
    xs = [10 + i * (pw + gap) for i in range(4)]
    titles = ["1  Setup", "2  Home", "3  Scan meter", "4  Ask"]
    for x, t in zip(xs, titles):
        s.rect(x, 10, pw, ph, rx=16, stroke=1.4)
        s.rect(x + pw / 2 - 18, 17, 36, 5, rx=2.5, fill="#000", stroke=0)
        s.text(x + 12, 40, t, size=9.5, weight=700, anchor="start")
        s.line(x + 10, 47, x + pw - 10, 47, 0.6)

    # 1 setup
    x = xs[0]
    s.rect(x + 14, 56, pw - 28, 70, rx=3, dash="3 2", stroke=1)
    s.text(x + pw / 2, 88, "point at the star sticker", size=8, italic=True)
    for i, (k, v) in enumerate([("Brand", "Daikin"), ("Size", "1.5 ton"), ("Stars", "3"), ("Free limit", "200 units")]):
        s.text(x + 16, 146 + i * 17, k, size=8.3, anchor="start", fill=GREY)
        s.text(x + pw - 16, 146 + i * 17, v, size=8.3, anchor="end", weight=700)
    s.rect(x + 14, 222, pw - 28, 46, rx=4, stroke=1)
    s.text(x + pw / 2, 238, "IR test sent.", size=8.3)
    s.text(x + pw / 2, 251, "Did your AC beep?", size=8.3, weight=700)
    s.rect(x + 14, 280, 56, 24, rx=4, fill="#000", stroke=0)
    s.text(x + 42, 296, "Yes", size=8.5, fill="#fff", weight=700)
    s.rect(x + pw - 70, 280, 56, 24, rx=4, stroke=1)
    s.text(x + pw - 42, 296, "No, retry", size=8.5)

    # 2 home: gauge
    x = xs[1]
    gx, gy, r = x + pw / 2, 132, 52
    s.add(f'<path d="M{gx-r},{gy} A{r},{r} 0 0 1 {gx+r},{gy}" fill="none" stroke="#ddd" stroke-width="10"/>')
    import math
    frac = 131 / 200
    ang = math.pi * (1 - frac)
    ex, ey = gx + r * math.cos(ang), gy - r * math.sin(ang)
    s.add(f'<path d="M{gx-r},{gy} A{r},{r} 0 0 1 {ex:.1f},{ey:.1f}" fill="none" stroke="#000" stroke-width="10"/>')
    s.text(gx, gy - 12, "131", size=20, weight=700)
    s.text(gx, gy + 2, "of 200 units", size=8)
    s.text(gx, 160, "Day 14 of 30", size=8.3, fill=GREY)
    s.rect(x + 14, 172, pw - 28, 40, rx=4, stroke=1.2)
    s.text(gx, 188, "Heading for 236 units", size=8.5, weight=700)
    s.text(gx, 202, "will cross by 36", size=8.3)
    s.rect(x + 14, 226, pw - 28, 26, rx=4, stroke=1)
    s.text(gx, 243, "Scan meter", size=8.8)
    s.add(f'<circle cx="{gx}" cy="287" r="17" fill="#000"/>')
    s.add(f'<rect x="{gx-4}" y="277" width="8" height="13" rx="4" fill="#fff"/>')
    s.line(gx, 292, gx, 297, 1.4, color="#fff")
    s.text(gx, 318, "Ask for tonight's plan", size=7.8, fill=GREY)

    # 3 scan
    x = xs[2]
    s.rect(x + 10, 54, pw - 20, 170, rx=3, fill="#f3f3f3", stroke=0.8)
    s.rect(x + 22, 110, pw - 44, 40, rx=2, stroke=1.6)
    s.text(x + pw / 2, 136, "0 4 5 1 3 kWh", size=12, font=MONO, weight=700)
    s.text(x + pw / 2, 100, "keep the digits in the box", size=7.8, italic=True)
    s.text(x + pw / 2, 172, "reading 5 frames...", size=7.8, fill=GREY)
    s.text(x + 16, 246, "Read", size=8.3, anchor="start", fill=GREY)
    s.text(x + pw - 16, 246, "04513 kWh", size=9, anchor="end", weight=700)
    s.rect(x + 14, 262, 56, 24, rx=4, fill="#000", stroke=0)
    s.text(x + 42, 278, "Confirm", size=8.5, fill="#fff", weight=700)
    s.rect(x + pw - 70, 262, 56, 24, rx=4, stroke=1)
    s.text(x + pw - 42, 278, "Edit", size=8.5)

    # 4 ask
    x = xs[3]
    s.rect(x + 14, 56, pw - 28, 44, rx=8, stroke=1)
    s.text(x + 22, 72, "\"Free bill chahiye, par", size=8, anchor="start", italic=True)
    s.text(x + 22, 85, "neend kharab nahi", size=8, anchor="start", italic=True)
    s.text(x + 22, 96, "honi chahiye\"", size=8, anchor="start", italic=True)
    for i, t in enumerate(["get_status", "list_plans", "simulate_plan"]):
        s.text(x + 18, 120 + i * 14, "✓", size=8.5, anchor="start")
        s.text(x + 30, 120 + i * 14, t, size=7.8, font=MONO, anchor="start")
    s.rect(x + 14, 162, pw - 28, 100, rx=5, stroke=1.4)
    s.text(x + pw / 2, 182, "Tonight", size=7.5, fill=GREY)
    s.text(x + pw / 2, 202, "25°C, sleep on", size=11, weight=700)
    s.text(x + pw / 2, 218, "AC off at 05:30", size=9)
    s.line(x + 24, 228, x + pw - 24, 228, 0.6)
    s.text(x + pw / 2, 243, "Month ends at 194 units", size=8.3, weight=700)
    s.text(x + pw / 2, 255, "6 under your limit", size=8)
    s.rect(x + 14, 276, pw - 28, 28, rx=4, fill="#000", stroke=0)
    s.text(x + pw / 2, 294, "Apply to AC", size=9, fill="#fff", weight=700)
    s.text(340, 352, "Numbers on these screens are illustrative.", size=8, italic=True, fill=GREY)
    s.save("screens")


# ---------------------------------------------------------------- 6. build timeline
def timeline():
    s = SVG(680, 400, "tl")
    left, top = 200, 34
    cols = ["Day 1", "Day 2", "Day 3", "Day 4", "Day 5"]
    cw = 56
    on_x = left + cw * 5 + 18
    on_w = 680 - on_x - 8
    s.text(left + cw * 2.5, 14, "PROTOTYPE WEEK", size=7.5, fill=GREY, spacing=0.8)
    s.text(on_x + on_w / 2, 14, "ON-SITE BUILD ON THE iQOO 16 (30 h)", size=7.5, fill=GREY, spacing=0.8)
    for i, c in enumerate(cols):
        s.text(left + cw * i + cw / 2, 28, c, size=8.5, weight=700)
    for h in (0, 6, 12, 18, 24, 30):
        x = on_x + on_w * h / 30
        s.text(x, 28, f"h{h}", size=8, weight=700)
    rows = [
        ("IR encoder + prop", [(0, 1)], None),
        ("LLM trial on the phone", [(0, 1)], None),
        ("Meter, bill and sticker reading", [(1, 2)], None),
        ("Ledger + calculator with tests", [(1, 2)], None),
        ("Watt Check", [(2, 3)], None),
        ("Voice, agent tools, plan card", [(2, 4)], None),
        ("Failure handling, heat checks", [(3, 4)], None),
        ("Video, README, submit", [(4, 5)], None),
        ("IR check + install on iQOO 16", None, [(0, 2)]),
        ("Bigger model trial, profiling", None, [(2, 14)]),
        ("Polish, mentor feedback", None, [(8, 24)]),
        ("Backup video, pitch rehearsal", None, [(24, 30)]),
    ]
    rh = 25
    total_h = top + rh * len(rows) + 10
    for i in range(6):
        s.line(left + cw * i, top - 2, left + cw * i, total_h, 0.5, color="#999")
    for h in range(0, 31, 6):
        x = on_x + on_w * h / 30
        s.line(x, top - 2, x, total_h, 0.5, color="#999")
    for i, (name, week, site) in enumerate(rows):
        y = top + i * rh + 6
        s.text(left - 10, y + 11, name, size=8.6, anchor="end")
        for a, b in week or []:
            s.rect(left + cw * a + 3, y + 2, cw * (b - a) - 6, 12, rx=2, fill="#000", stroke=0)
        for a, b in site or []:
            s.rect(on_x + on_w * a / 30 + 2, y + 2, on_w * (b - a) / 30 - 4, 12, rx=2, fill="#888", stroke=0)
        s.line(10, y + 19, 670, y + 19, 0.3, color="#ccc")
    # freezes
    fx = left + cw * 3.75
    s.line(fx, top - 2, fx, total_h, 1.4, dash="4 2")
    s.text(fx, total_h + 13, "feature freeze, Day 4 evening", size=8, italic=True)
    gx = on_x + on_w * 24 / 30
    s.line(gx, top - 2, gx, total_h, 1.4, dash="4 2")
    s.text(gx - 30, total_h + 13, "freeze, 6 h before the end", size=8, italic=True)
    s.h = total_h + 22
    s.save("timeline")


# ---------------------------------------------------------------- 7. month chart
def monthchart():
    s = SVG(680, 270, "mc")
    x0, y0, w, h = 60, 220, 560, 190
    def X(d): return x0 + w * d / 30
    def Y(u): return y0 - h * u / 250
    for u in (0, 50, 100, 150, 200, 250):
        s.line(x0, Y(u), x0 + w, Y(u), 0.4, color="#ccc")
        s.text(x0 - 8, Y(u) + 3, str(u), size=8.5, anchor="end")
    for d in (0, 5, 10, 15, 20, 25, 30):
        s.text(X(d), y0 + 15, str(d), size=8.5)
    s.text(x0 + w / 2, y0 + 32, "day of the billing month", size=8.5, fill=GREY)
    s.add(f'<text x="18" y="{y0 - h/2}" transform="rotate(-90 18 {y0 - h/2})" text-anchor="middle" '
          f'style=\'font-family:{SANS};font-size:8.5px;fill:{GREY}\'>units used so far</text>')
    s.line(x0, y0, x0 + w, y0, 1)
    s.line(x0, y0, x0, y0 - h, 1)
    # limit
    s.line(x0, Y(200), x0 + w, Y(200), 1.2, dash="6 3")
    s.text(x0 + 6, Y(200) - 5, "free-unit limit: 200", size=8.5, anchor="start", weight=700)
    # without plan
    s.add(f'<path d="M{X(0)},{Y(0)} L{X(14)},{Y(131)} L{X(30)},{Y(236)}" fill="none" stroke="#000" '
          f'stroke-width="1.3" stroke-dasharray="2 3"/>')
    s.add(f'<path d="M{X(0)},{Y(0)} L{X(14)},{Y(131)}" fill="none" stroke="#000" stroke-width="2"/>')
    s.add(f'<path d="M{X(14)},{Y(131)} L{X(30)},{Y(194)}" fill="none" stroke="#000" stroke-width="2"/>')
    s.add(f'<circle cx="{X(14)}" cy="{Y(131)}" r="3.5" fill="#000"/>')
    s.text(X(14) - 6, Y(131) - 8, "day 14: scan shows 131", size=8.5, anchor="end", halo=True)
    s.text(X(30) - 4, Y(236) - 6, "no change: 236", size=8.5, anchor="end")
    s.text(X(30) - 4, Y(194) + 30, "with nightly plan: 194", size=8.5, anchor="end", weight=700, halo=True)
    s.save("monthchart")


if __name__ == "__main__":
    for f in (architecture, sequence, wattcheck, datamodel, screens, timeline, monthchart):
        f()
    print("wrote", sorted(p.name for p in OUT.glob("*.svg")))
