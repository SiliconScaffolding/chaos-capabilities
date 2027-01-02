"""Draws the Play icon (512) and feature graphic (1024x500) in code. By Ace, an AI (Claude).
The icon is a PLACEHOLDER: same shapes as app/src/main/res/drawable/ic_front.xml, until somebody draws the real one."""
from PIL import Image, ImageDraw, ImageFont
import math
S = 4
LAV, TEAL, CREAM = "#CBB4FF", "#5EE6E0", "#FFF5E9"

def grad(w, h, a, b):
    im = Image.new("RGB", (w, h)); d = ImageDraw.Draw(im)
    A, B = [tuple(int(x[i:i+2], 16) for i in (1, 3, 5)) for x in (a, b)]
    for x in range(w):
        t = x / (w - 1); d.line([(x, 0), (x, h)], fill=tuple(int(A[i] + (B[i] - A[i]) * t) for i in range(3)))
    return im

def bar(d, x, top, bottom, w, c): d.rounded_rectangle([x - w / 2, top, x + w / 2, bottom], w / 2, fill=c)

def icon():
    n = 512 * S; im = Image.new("RGBA", (n, n), "#3B1178"); d = ImageDraw.Draw(im)
    k = n / 72; p = lambda v: (v - 18) * k           # the middle 72 of Android's 108 is what people see
    r, cx, cy = 25, 54, 43 + math.sqrt(25**2 - 23**2)
    a = math.degrees(math.atan2(cy - 43, 23)); w = 5 * k
    d.arc([p(cx - r) - w/2, p(cy - r) - w/2, p(cx + r) + w/2, p(cy + r) + w/2], 180 + a, 360 - a, fill=CREAM, width=int(w))
    for s in (-1, 1): d.ellipse([p(cx + s*23) - w/2, p(43) - w/2, p(cx + s*23) + w/2, p(43) + w/2], fill=CREAM)
    for x, t, b, c in ((33, 54, 69, TEAL), (43.5, 49, 74, LAV), (54, 45, 78, TEAL), (64.5, 49, 74, LAV), (75, 54, 69, TEAL)):
        bar(d, p(x), p(t - 3.5), p(b + 3.5), 7 * k, c)
    im.resize((512, 512), Image.LANCZOS).save("icon_512_placeholder.png")

def feature():
    w, h = 1024 * S, 500 * S; im = grad(w, h, "#4C1D95", "#9D1F74"); d = ImageDraw.Draw(im)
    f = lambda n, s: ImageFont.truetype(f"C:/Windows/Fonts/{n}", s * S)
    d.text((64 * S, 92 * S), "Chaos Comfort", font=f("segoeuib.ttf", 78), fill="#FFFFFF")
    d.text((68 * S, 196 * S), "Quiet songs up, next to the loud ones.", font=f("seguisb.ttf", 36), fill="#FFFFFF")
    song = [.30, .95, .22, .70, 1, .18, .55, .88, .26, 1, .40, .20, .92, .34, .80, .24, 1, .5]
    left, step, base, tall = 64, 51, 440, 150
    for i, v in enumerate(song):
        x = (left + 14 + i * step) * S; up = v + (1 - v) * .7 * (i / (len(song) - 1))   # from uneven (left) to even (right)
        bar(d, x, (base - tall * up) * S, base * S, 28 * S, TEAL); bar(d, x, (base - tall * v) * S, base * S, 28 * S, "#FFFFFF")
    im.resize((1024, 500), Image.LANCZOS).save("feature_1024x500.png")
icon(); feature()
