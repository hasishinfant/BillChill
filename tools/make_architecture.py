"""Draws the architecture in draw.io's style, from one model, into two files:

  docs/architecture.drawio     open and edit it in draw.io (app.diagrams.net)
  docs/img/architecture.svg    the same picture, shown in the README

Usage: python3 tools/make_architecture.py   (run from the repo root)
"""
from xml.sax.saxutils import escape

W, H = 1520, 860
FONT = "Helvetica, Arial, sans-serif"

# draw.io's default palette: (fill, stroke)
YELLOW, BLUE, GREEN, PURPLE = ("#fff2cc", "#d6b656"), ("#dae8fc", "#6c8ebf"), ("#d5e8d4", "#82b366"), ("#e1d5e7", "#9673a6")
GREY, RED = ("#f5f5f5", "#666666"), ("#f8cecc", "#b85450")

def cx(i): return 311 + 132 * (i - 1)      # column centre, columns 1-8
BW, BH = 116, 46
def bx(i): return cx(i) - BW // 2

# Lanes: (id, label, y, height, colours)
LANES = [
    ("hw", "Hardware", 95, 90, YELLOW),
    ("app", ":app  ·  Compose", 195, 210, BLUE),
    ("core", ":core  ·  pure Kotlin  ·  87 tests", 415, 250, GREEN),
    ("ir", ":ir  ·  LGPL", 675, 70, PURPLE),
]
ROW = {"hw": 115, "appA": 213, "appB": 320, "coreA": 440, "coreB": 530, "ir": 687}

# Nodes: id -> (x, y, w, h, title, sub, colours, shape, dashed)
N = {}
def node(id, x, y, w, h, title, sub="", col=None, shape="box", dashed=False):
    N[id] = (x, y, w, h, title, sub, col, shape, dashed)

# Outside the phone
node("meter", 30, 108, 135, 60, "Electricity meter", "kWh display, pulse LED", GREY)
node("family", 70, 360, 50, 80, "Family", "", None, "actor")
node("ac", 1360, 108, 135, 60, "Air conditioner", "York 2-ton", GREY, dashed=True)
node("net", 1360, 615, 135, 80, "Internet", "not used", RED, "cloud")

# Hardware
node("camera", bx(1), ROW["hw"], cx(2) + BW // 2 - bx(1), BH, "Camera", "CameraX", YELLOW)
node("mic", bx(3), ROW["hw"], BW, BH, "Microphone", "SpeechRecognizer", YELLOW)
node("speaker", bx(6), ROW["hw"], BW, BH, "Speaker", "TextToSpeech", YELLOW)
node("alarm", bx(7), ROW["hw"], BW, BH, "Alarm + notification", "AlarmManager", YELLOW)
node("irtx", bx(8), ROW["hw"], BW, BH, "IR blaster", "ConsumerIrManager", YELLOW, dashed=True)

# :app
node("scan", bx(1), ROW["appA"], BW, BH, "Scan meter", "ScanScreen", BLUE)
node("watt", bx(2), ROW["appA"], BW, BH, "Watt Check", "WattCheckScreen", BLUE)
node("ask", bx(3), ROW["appA"], BW, BH, "Ask", "AskScreen + Agent", BLUE)
node("setup", bx(8), ROW["appA"], BW, BH, "Setup, Settings", "state, price, limit", BLUE)
node("home", bx(5), ROW["appA"], BW, BH, "Home", "HomeScreen", BLUE)
node("remote", bx(6), ROW["appA"], BW, BH, "AC remote", "AcScreen", BLUE)
node("bedtime", bx(7), ROW["appA"], BW, BH, "Bedtime nudge", "BedtimeReceiver", BLUE)
node("mlkit", bx(1), ROW["appB"], BW, BH, "ML Kit OCR", "text-recognition", BLUE)
node("qwen", bx(4), ROW["appB"], BW, BH, "Qwen2.5 0.5B", "MediaPipe · check only", BLUE, dashed=True)
node("prefs", bx(8) + 8, ROW["appB"] - 8, BW - 16, 62, "SharedPreferences", "", BLUE, "cylinder")

# :core
node("metertext", bx(1), ROW["coreA"], BW, BH, "MeterText", "picks the kWh", GREEN)
node("pulse", bx(2), ROW["coreA"], BW, BH, "PulseDetector", "blinks → watts", GREEN)
node("parser", bx(3), ROW["coreA"], BW, BH, "KeywordParser", "EN · HI · TA · KN", GREEN)
node("calc", bx(5), ROW["coreA"], BW, ROW["coreB"] + BH - ROW["coreA"], "Calculator", "searchPlans|project|closestFreePlan", GREEN)
node("aclink", bx(6), ROW["coreA"], BW, BH, "«interface»", "AcLink", GREEN)
node("household", bx(1), ROW["coreB"], BW, BH, "Household", "units, baseline", GREEN)
node("schemes", bx(2), ROW["coreB"], BW, BH, "Schemes", "KA · TN · other", GREEN)
node("money", bx(3), ROW["coreB"], BW, BH, "Money", "slabs, ₹, budget", GREEN)
node("words", bx(4), ROW["coreB"], BW, BH, "PlanWords", "reply in 4 languages", GREEN)
node("sim", bx(6), ROW["coreB"], BW, BH, "SimulatedAcLink", "on-screen AC", GREEN)
node("iral", bx(8), ROW["coreB"], BW, BH, "IrAcLink", "IR frame + off timer", GREEN)

# :ir
node("hitachi", bx(8), ROW["ir"], BW, BH, "HitachiAc1", "encoder (ported)", PURPLE)

# Edges: (source, target, points, label, label segment, dashed)
E = []
def edge(s, t, pts, label="", seg=0, dashed=False):
    E.append((s, t, pts, label, seg, dashed))

A, B, CA, CB = ROW["appA"], ROW["appB"], ROW["coreA"], ROW["coreB"]
edge("meter", "camera", [(165, 138), (bx(1), 138)])
edge("family", "mic", [(70, 390), (25, 390), (25, 45), (cx(3), 45), (cx(3), 115)], "speaks a request", 2)
edge("speaker", "family", [(cx(6), 115), (cx(6), 30), (15, 30), (15, 415), (70, 415)], "plan, read aloud", 1)
edge("camera", "scan", [(cx(1), 161), (cx(1), A)])
edge("camera", "watt", [(cx(2), 161), (cx(2), A)])
edge("mic", "ask", [(cx(3), 161), (cx(3), A)])
edge("scan", "mlkit", [(cx(1), A + BH), (cx(1), B)])
edge("mlkit", "metertext", [(cx(1), B + BH), (cx(1), CA)], "text", 0)
edge("watt", "pulse", [(cx(2), A + BH), (cx(2), CA)], "brightness", 0)
edge("ask", "parser", [(cx(3), A + BH), (cx(3), CA)], "request", 0)
edge("ask", "qwen", [(bx(3) + BW, 236), (cx(4), 236), (cx(4), B)], "", 0, True)
edge("qwen", "parser", [(cx(4), B + BH), (cx(4), 452), (bx(3) + BW, 452)], "agrees?", 0, True)
edge("parser", "calc", [(bx(3) + BW, 474), (bx(5), 474)], "wishes", 0)
edge("pulse", "calc", [(cx(2), CA + BH), (cx(2), 508), (bx(5), 508)], "AC watts", 1)
edge("metertext", "household", [(cx(1), CA + BH), (cx(1), CB)])
for src in ("household", "schemes", "money"):
    i = {"household": 1, "schemes": 2, "money": 3}[src]
    edge(src, "calc", [(cx(i), CB + BH), (cx(i), 628), (cx(5), 628), (cx(5), CB + BH)],
         "readings, rules, rupees" if src == "money" else "", 1)
edge("calc", "words", [(bx(5), 553), (bx(4) + BW, 553)])
edge("calc", "home", [(cx(5), CA), (cx(5), A + BH)], "plans, projection", 0)
edge("ask", "remote", [(cx(3) + 30, A), (cx(3) + 30, 203), (cx(6) - 30, 203), (cx(6) - 30, A)], "Apply", 1)
edge("remote", "speaker", [(cx(6), A), (cx(6), 161)])
edge("remote", "aclink", [(cx(6), A + BH), (cx(6), CA)], "plan", 0)
edge("aclink", "sim", [(cx(6), CA + BH), (cx(6), CB)], "today", 0)
edge("aclink", "iral", [(cx(6) + 30, CA + BH), (cx(6) + 30, 508), (cx(8), 508), (cx(8), CB)], "IR phones", 1)
edge("alarm", "bedtime", [(cx(7), 161), (cx(7), A)])
edge("bedtime", "aclink", [(cx(7), A + BH), (cx(7), 463), (bx(6) + BW, 463)], "Apply", 0)
edge("setup", "prefs", [(cx(8), A + BH), (cx(8), B - 8)], "saves", 0)
edge("iral", "hitachi", [(cx(8), CB + BH), (cx(8), ROW["ir"])])
edge("hitachi", "irtx", [(bx(8) + BW, 710), (1312, 710), (1312, 175), (cx(8), 175), (cx(8), 161)], "frame", 1, True)
edge("irtx", "ac", [(bx(8) + BW, 138), (1360, 138)], "IR", 0, True)

# ---------- SVG ----------
svg = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}" font-family="{FONT}">',
       '<defs><marker id="arr" viewBox="0 0 10 10" refX="10" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse">'
       '<path d="M0,0 L10,5 L0,10 L3,5 z" fill="#000"/></marker></defs>',
       f'<rect width="{W}" height="{H}" fill="#ffffff"/>']

def t(x, y, s, size=12, weight="normal", fill="#000", anchor="middle", extra=""):
    svg.append(f'<text x="{x}" y="{y}" font-size="{size}" font-weight="{weight}" fill="{fill}" text-anchor="{anchor}"{extra}>{escape(s)}</text>')

# Phone container
svg.append('<rect x="200" y="62" width="1135" height="700" rx="12" fill="#f5f5f5" stroke="#666666" stroke-width="1"/>')
t(212, 84, "Android phone  ·  Galaxy M35 (tested), iQOO 16 (IR)  ·  no INTERNET permission", 13, "bold", anchor="start")
for _, label, y, h, (fill, stroke) in LANES:
    svg.append(f'<rect x="215" y="{y}" width="1105" height="{h}" fill="{fill}" stroke="{stroke}"/>')
    svg.append(f'<line x1="243" y1="{y}" x2="243" y2="{y + h}" stroke="{stroke}"/>')
    t(233, y + h / 2, label, 12, "bold", extra=f' transform="rotate(-90 233 {y + h / 2})" dominant-baseline="middle"')

for id, (x, y, w, h, title, sub, col, shape, dashed) in N.items():
    fill, stroke = col if col else ("#ffffff", "#000000")
    dash = ' stroke-dasharray="6 4"' if dashed else ""
    box_fill = "#ffffff" if col in (YELLOW, BLUE, GREEN, PURPLE) else fill
    if shape == "box":
        svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="7" fill="{box_fill}" stroke="{stroke}" stroke-width="1.2"{dash}/>')
        subs = sub.split("|") if sub else []
        top = y + h / 2 - (len(subs) * 14) / 2 + 3
        t(x + w / 2, top, title, 12, "bold")
        for k, s in enumerate(subs):
            t(x + w / 2, top + 15 + k * 14, s, 10.5, fill="#333")
    elif shape == "cylinder":
        e = 8
        svg.append(f'<path d="M{x},{y + e} A{w / 2},{e} 0 0 1 {x + w},{y + e} V{y + h - e} A{w / 2},{e} 0 0 1 {x},{y + h - e} Z" fill="#ffffff" stroke="{stroke}" stroke-width="1.2"/>')
        svg.append(f'<path d="M{x},{y + e} A{w / 2},{e} 0 0 0 {x + w},{y + e}" fill="none" stroke="{stroke}" stroke-width="1.2"/>')
        t(x + w / 2, y + h / 2 + 4, "Shared", 11, "bold"); t(x + w / 2, y + h / 2 + 18, "Preferences", 11, "bold")
    elif shape == "actor":
        mx = x + w / 2
        svg.append(f'<circle cx="{mx}" cy="{y + 10}" r="10" fill="#ffffff" stroke="#000" stroke-width="1.2"/>')
        svg.append(f'<path d="M{mx},{y + 20} V{y + 50} M{x + 5},{y + 30} H{x + w - 5} M{mx},{y + 50} L{x + 7},{y + 75} M{mx},{y + 50} L{x + w - 7},{y + 75}" fill="none" stroke="#000" stroke-width="1.2"/>')
        t(mx, y + 94, title, 12, "bold")
    elif shape == "cloud":
        svg.append(f'<path d="M{x + 30},{y + 62} C{x},{y + 62} {x},{y + 30} {x + 28},{y + 30} C{x + 30},{y + 6} {x + 70},{y + 4} {x + 78},{y + 22} C{x + 100},{y + 6} {x + 128},{y + 22} {x + 118},{y + 40} C{x + 140},{y + 48} {x + 128},{y + 66} {x + 108},{y + 62} Z" fill="{fill}" stroke="{stroke}" stroke-width="1.2"/>')
        svg.append(f'<path d="M{x + 52},{y + 24} L{x + 84},{y + 56} M{x + 84},{y + 24} L{x + 52},{y + 56}" stroke="{stroke}" stroke-width="3"/>')
        t(x + w / 2 - 2, y + 80, "Internet: not used", 11, "bold", "#b85450")

for s, d, pts, label, seg, dashed in E:
    dash = ' stroke-dasharray="6 4"' if dashed else ""
    p = " ".join(f"{a},{b}" for a, b in pts)
    svg.append(f'<polyline points="{p}" fill="none" stroke="#000" stroke-width="1"{dash} marker-end="url(#arr)"/>')
    if label:
        (x1, y1), (x2, y2) = pts[seg], pts[seg + 1]
        mx, my = (x1 + x2) / 2, (y1 + y2) / 2
        tw = len(label) * 5.6 + 6
        svg.append(f'<rect x="{mx - tw / 2}" y="{my - 8}" width="{tw}" height="15" fill="#ffffff"/>')
        t(mx, my + 3.5, label, 10)

# Legend
ly = 790
svg.append(f'<rect x="200" y="{ly}" width="34" height="20" rx="4" fill="#fff" stroke="#000"/>'); t(242, ly + 14, "built, checked on the phone", 11, anchor="start")
svg.append(f'<rect x="420" y="{ly}" width="34" height="20" rx="4" fill="#fff" stroke="#000" stroke-dasharray="6 4"/>'); t(462, ly + 14, "built, not yet proven on hardware", 11, anchor="start")
svg.append(f'<line x1="680" y1="{ly + 10}" x2="714" y2="{ly + 10}" stroke="#000" marker-end="url(#arr)"/>'); t(722, ly + 14, "data flow", 11, anchor="start")
t(810, ly + 14, "No number on screen comes from a model: the parser picks the wishes, the Calculator does the arithmetic.", 11, anchor="start", fill="#333")
svg.append("</svg>")
open("docs/img/architecture.svg", "w").write("\n".join(svg))

# ---------- draw.io ----------
def style(id):
    x, y, w, h, title, sub, col, shape, dashed = N[id]
    fill, stroke = col if col else ("#ffffff", "#000000")
    if col in (YELLOW, BLUE, GREEN, PURPLE): fill = "#ffffff"
    d = "dashed=1;" if dashed else ""
    if shape == "actor": return "shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;html=1;fontStyle=1;"
    if shape == "cylinder": return f"shape=cylinder3;whiteSpace=wrap;html=1;size=8;fillColor={fill};strokeColor={stroke};fontStyle=1;"
    if shape == "cloud": return f"ellipse;shape=cloud;whiteSpace=wrap;html=1;fillColor={fill};strokeColor={stroke};fontColor=#b85450;fontStyle=1;"
    return f"rounded=1;whiteSpace=wrap;html=1;arcSize=12;fillColor={fill};strokeColor={stroke};{d}"

def label(id):
    _, _, _, _, title, sub, _, shape, _ = N[id]
    if shape in ("actor",): return title
    if shape == "cylinder": return "SharedPreferences"
    if shape == "cloud": return "Internet: not used"
    s = "<br>".join(escape(p) for p in sub.split("|")) if sub else ""
    return f"<b>{escape(title)}</b>" + (f"<br><font style=&quot;font-size:10px&quot;>{s}</font>" if s else "")

cells = ['<mxCell id="0"/>', '<mxCell id="1" parent="0"/>',
         '<mxCell id="phone" value="Android phone  ·  Galaxy M35 (tested), iQOO 16 (IR)  ·  no INTERNET permission" style="rounded=1;arcSize=2;whiteSpace=wrap;html=1;fillColor=#f5f5f5;strokeColor=#666666;verticalAlign=top;align=left;spacingLeft=10;fontStyle=1;fontSize=13;" vertex="1" parent="1"><mxGeometry x="200" y="62" width="1135" height="700" as="geometry"/></mxCell>']
for lid, lab, y, h, (fill, stroke) in LANES:
    cells.append(f'<mxCell id="lane_{lid}" value="{escape(lab)}" style="swimlane;horizontal=0;startSize=28;html=1;fillColor={fill};strokeColor={stroke};swimlaneFillColor={fill};" vertex="1" parent="1"><mxGeometry x="215" y="{y}" width="1105" height="{h}" as="geometry"/></mxCell>')
for id in N:
    x, y, w, h = N[id][:4]
    cells.append(f'<mxCell id="{id}" value="{escape(label(id))}" style="{style(id)}" vertex="1" parent="1"><mxGeometry x="{x}" y="{y}" width="{w}" height="{h}" as="geometry"/></mxCell>')
for k, (s, d, pts, lab, seg, dashed) in enumerate(E):
    def rel(id, p):
        x, y, w, h = N[id][:4]
        return round((p[0] - x) / w, 3), round((p[1] - y) / h, 3)
    ex, ey = rel(s, pts[0]); nx, ny = rel(d, pts[-1])
    st = f"edgeStyle=orthogonalEdgeStyle;rounded=0;html=1;endArrow=classic;exitX={ex};exitY={ey};entryX={nx};entryY={ny};fontSize=10;" + ("dashed=1;" if dashed else "")
    way = "".join(f'<mxPoint x="{a}" y="{b}"/>' for a, b in pts[1:-1])
    cells.append(f'<mxCell id="e{k}" value="{escape(lab)}" style="{st}" edge="1" parent="1" source="{s}" target="{d}"><mxGeometry relative="1" as="geometry">'
                 + (f'<Array as="points">{way}</Array>' if way else "") + '</mxGeometry></mxCell>')
xml = ('<mxfile host="app.diagrams.net"><diagram name="BillChill architecture"><mxGraphModel dx="1520" dy="860" grid="1" gridSize="10" page="1" pageWidth="1520" pageHeight="860"><root>'
       + "".join(cells) + "</root></mxGraphModel></diagram></mxfile>")
open("docs/architecture.drawio", "w").write(xml)
print("docs/img/architecture.svg, docs/architecture.drawio")
