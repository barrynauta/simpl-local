#!/usr/bin/env python3
"""Draw the tile icons the public site does not publish, in the style of the published ones.

BP02A, BP02B and BP02C (subprocesses of BP02), BP11 and SA10. This draws one
for each: light circle, navy line drawing, 128 x 128 like the others.
Run once; the PNGs are kept in icons/ next to this script.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

S = 512  # drawn at 4x, scaled down for smooth lines
FILL = (81, 230, 249, 41)
NAVY = (0, 43, 110, 255)
W = 18
OUT = Path(__file__).parent / "icons"


def canvas():
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((0, 0, S - 1, S - 1), fill=FILL)
    return im, d


def font(size):
    for name in ("/System/Library/Fonts/Supplemental/Arial Bold.ttf",
                 "/System/Library/Fonts/Helvetica.ttc"):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


def save(im, name):
    im.resize((128, 128), Image.LANCZOS).save(OUT / name)


def bp02a():
    """ID/Trust security: a shield with a key hole."""
    im, d = canvas()
    shield = [(256, 110), (370, 150), (370, 260), (340, 330), (256, 400),
              (172, 330), (142, 260), (142, 150), (256, 110)]
    d.line(shield, fill=NAVY, width=W, joint="curve")
    d.ellipse((226, 200, 286, 260), outline=NAVY, width=W)
    d.line([(256, 258), (256, 330)], fill=NAVY, width=W)
    d.line([(256, 300), (282, 300)], fill=NAVY, width=W)
    save(im, "bp02a-icon.png")


def bp02b():
    """Vocabularies: an open book with Aa on it."""
    im, d = canvas()
    d.line([(256, 170), (256, 380)], fill=NAVY, width=W)
    d.line([(256, 170), (200, 150), (120, 150), (120, 360), (200, 360), (256, 380)],
           fill=NAVY, width=W, joint="curve")
    d.line([(256, 170), (312, 150), (392, 150), (392, 360), (312, 360), (256, 380)],
           fill=NAVY, width=W, joint="curve")
    f = font(84)
    d.text((188, 255), "A", font=f, fill=NAVY, anchor="mm")
    d.text((324, 262), "a", font=f, fill=NAVY, anchor="mm")
    save(im, "bp02b-icon.png")


def bp02c():
    """Resource description schemas: a document with braces."""
    im, d = canvas()
    d.line([(160, 120), (300, 120), (352, 172), (352, 392), (160, 392), (160, 120)],
           fill=NAVY, width=W, joint="curve")
    d.line([(300, 120), (300, 172), (352, 172)], fill=NAVY, width=W)
    f = font(150)
    d.text((256, 285), "{ }", font=f, fill=NAVY, anchor="mm")
    save(im, "bp02c-icon.png")


def bp11():
    """Manage a usage contract: a contract page with a circular arrow (change, renew)."""
    im, d = canvas()
    d.line([(150, 120), (290, 120), (330, 160), (330, 230)], fill=NAVY, width=W, joint="curve")
    d.line([(150, 120), (150, 392), (250, 392)], fill=NAVY, width=W, joint="curve")
    for y in (190, 240, 290):
        d.line([(190, y), (270, y)], fill=NAVY, width=W)
    d.arc((260, 260, 400, 400), start=200, end=470, fill=NAVY, width=W)
    d.polygon([(258, 300), (300, 300), (270, 262)], fill=NAVY)
    save(im, "bp11-icon.png")


def sa10():
    """Onboarding request actions: a clipboard with ticked lines."""
    im, d = canvas()
    d.rounded_rectangle((150, 130, 362, 400), radius=20, outline=NAVY, width=W)
    d.rounded_rectangle((210, 105, 302, 155), radius=14, outline=NAVY, width=W, fill=(230, 250, 254, 255))
    for y in (210, 270, 330):
        d.line([(182, y), (198, y + 16), (226, y - 14)], fill=NAVY, width=W, joint="curve")
        d.line([(250, y), (330, y)], fill=NAVY, width=W)
    save(im, "sa10-icon.png")


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    bp02a()
    bp02b()
    bp02c()
    bp11()
    sa10()
