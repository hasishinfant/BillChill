"""Builds docs/img/user-flow.png from phone screenshots in android/shots/ (gitignored).

Usage: python3 tools/make_flow.py   (run from the repo root, after taking the f_*.png shots)
"""
from PIL import Image, ImageDraw, ImageFont

SHOTS = "android/shots/"
OUT = "docs/img/user-flow.png"
FONT = "/System/Library/Fonts/HelveticaNeue.ttc"

PAPER = (236, 237, 240); INK = (28, 29, 33); GREY = (94, 97, 104); ORANGE = (245, 154, 40)

STEPS = [
    ("f_home", "See where the bill is heading",
     "Day 18 of 30, 90 of 200 free units used. At this pace the home crosses the line on 28 Dec and pays about ₹338."),
    ("f_watt", "Measure the AC's real draw",
     "Watt Check counts the meter's LED blinks with the camera: once with the AC off, once on. The difference is the AC."),
    ("f_ask1", "Ask in your own words",
     "Type or speak in English, Hinglish, Tamil-English or Kannada-English. A parser on the phone turns it into wishes."),
    ("f_ask2", "Every plan is checked",
     "\"Off at 4\" means 04:00. 8 plans checked; the best fit ends the cycle at 191 of 200 and saves about ₹338."),
    ("f_ac", "Apply, and hear it back",
     "The plan goes to the AC (simulated on this phone, IR on phones with a blaster) and is read back in Kannada."),
]

S = 3            # draw at 3x of the target scale for crisp text
PW = 300 * S     # phone screen width
CROP_TOP, CROP_BOTTOM = 100, 2300   # drop the status bar and gesture bar
PH = int((CROP_BOTTOM - CROP_TOP) * PW / 1080)
GAP = 70 * S; MARGIN = 50 * S; BEZEL = 10 * S
TOP = 150 * S; CAPTION_H = 200 * S
W = MARGIN * 2 + len(STEPS) * (PW + 2 * BEZEL) + (len(STEPS) - 1) * GAP
H = TOP + PH + 2 * BEZEL + CAPTION_H

def font(size, bold=False):
    return ImageFont.truetype(FONT, size * S, index=1 if bold else 0)

def wrap(draw, text, f, width):
    lines, line = [], ""
    for word in text.split():
        trial = (line + " " + word).strip()
        if draw.textlength(trial, font=f) <= width: line = trial
        else: lines.append(line); line = word
    return lines + [line]

img = Image.new("RGB", (W, H), PAPER)
d = ImageDraw.Draw(img)
d.text((MARGIN, 40 * S), "BillChill, one evening: from \"will we go over?\" to the AC set for the night", font=font(34, True), fill=INK)
d.text((MARGIN, 92 * S), "Real screens from a Galaxy M35, sample Gruha Jyothi home (made-up numbers, as the app labels them).", font=font(20), fill=GREY)

for i, (name, title, caption) in enumerate(STEPS):
    x = MARGIN + i * (PW + 2 * BEZEL + GAP)
    shot = Image.open(SHOTS + name + ".png").convert("RGB").crop((0, CROP_TOP, 1080, CROP_BOTTOM)).resize((PW, PH), Image.LANCZOS)
    # Phone body, then the screen with rounded corners.
    d.rounded_rectangle((x, TOP, x + PW + 2 * BEZEL, TOP + PH + 2 * BEZEL), radius=34 * S, fill=INK)
    mask = Image.new("L", (PW, PH), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, PW, PH), radius=26 * S, fill=255)
    img.paste(shot, (x + BEZEL, TOP + BEZEL), mask)
    # Step number and caption under the phone.
    cy = TOP + PH + 2 * BEZEL + 22 * S
    r = 19 * S
    d.ellipse((x, cy, x + 2 * r, cy + 2 * r), fill=ORANGE)
    d.text((x + r, cy + r), str(i + 1), font=font(22, True), fill=INK, anchor="mm")
    d.text((x + 2 * r + 12 * S, cy + r), title, font=font(21, True), fill=INK, anchor="lm")
    ty = cy + 2 * r + 14 * S
    for line in wrap(d, caption, font(17), PW + 2 * BEZEL):
        d.text((x, ty), line, font=font(17), fill=GREY); ty += 25 * S
    # Arrow to the next phone.
    if i < len(STEPS) - 1:
        ax = x + PW + 2 * BEZEL + 14 * S; ay = TOP + (PH + 2 * BEZEL) // 2
        d.line((ax, ay, ax + GAP - 28 * S, ay), fill=ORANGE, width=6 * S)
        d.polygon([(ax + GAP - 28 * S, ay - 14 * S), (ax + GAP - 28 * S, ay + 14 * S), (ax + GAP - 10 * S, ay)], fill=ORANGE)

img = img.resize((W // S * 2, H // S * 2), Image.LANCZOS)   # ship at 2x
img.save(OUT, optimize=True)
print(OUT, img.size)
