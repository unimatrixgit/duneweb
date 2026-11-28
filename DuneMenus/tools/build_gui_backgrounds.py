"""Paints the 12 full-screen menu backgrounds (176x222 chest layout at 4x = 704x888) and the gui.json font.
Run: python3 build_gui_backgrounds.py <banner-art.png> <output-assets-dir>   (needs Pillow)
Slot grid: chest slots x=8+18c, y=18+18r (r 0-5); player inventory y=140+18r, hotbar y=198. Title text sits at x=8,y=6."""
import json, sys
from PIL import Image, ImageDraw
ART, OUT = sys.argv[1], sys.argv[2]
S = 4
SKINS = [("gold","#D4AD5A"),("travel","#7FD6E8"),("market","#F2C94C"),("clan","#4FBF8A"),("company","#5CC8D6"),("quest","#9FC27A"),
         ("spice","#E07B2E"),("war","#D2584A"),("politics","#B07CE8"),("house","#EED49A"),("forge","#7FB2D9"),("calibrate","#FF3DDC")]
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (1, 3, 5))
def paint(name, accent):
    a = rgb(accent); W, H = 176 * S, 222 * S
    im = Image.new("RGBA", (W, H)); d = ImageDraw.Draw(im)
    for y in range(H):                                       # #12302a -> #081e17 with a faint accent glow low down
        t = y / (H - 1); g = max(0, (t - .55) / .45) * 0.10
        d.line((0, y, W, y), fill=tuple(int(c0 + (c1 - c0) * t + ac * g) for c0, c1, ac in zip((18, 48, 42), (8, 30, 23), a)) + (255,))
    # header banner with the dune scene, tinted by the menu accent, darker on the left for the title text
    banner = Image.open(ART).convert("RGB").resize((W, 18 * S))
    tint = Image.new("RGB", banner.size, a); banner = Image.blend(banner, tint, .16)
    fade = Image.new("L", banner.size); fd = ImageDraw.Draw(fade)
    for x in range(W): fd.line((x, 0, x, banner.size[1]), fill=int(235 * max(0, 1 - x / (W * .62)) ** 1.2))
    banner.paste(Image.new("RGB", banner.size, (8, 30, 23)), (0, 0), fade); im.paste(banner, (0, 0))
    d.rectangle((0, 18 * S - 2, W, 18 * S + 1), fill=a + (255,))
    def socket(x, y, dim):
        box = (x * S, y * S, (x + 16) * S - 1, (y + 16) * S - 1)
        d.rounded_rectangle(box, radius=2 * S, fill=(4, 16, 12, 70 if not dim else 55), outline=a + (34 if not dim else 22,), width=S // 2)
    for r in range(6):
        for c in range(9): socket(8 + 18 * c, 18 + 18 * r, False)
    for r in range(3):
        for c in range(9): socket(8 + 18 * c, 140 + 18 * r, True)
    for c in range(9): socket(8 + 18 * c, 198, True)
    d.line((8 * S, 133 * S, 168 * S, 133 * S), fill=a + (110,), width=S // 2)   # divider above the player inventory
    d.rounded_rectangle((S, S, W - S - 1, H - S - 1), radius=3 * S, outline=a + (255,), width=S)   # accent frame
    d.rounded_rectangle((3 * S, 3 * S, W - 3 * S - 1, H - 3 * S - 1), radius=2 * S, outline=(229, 185, 94, 70), width=S // 2)
    im.convert("RGB").save(f"{OUT}/textures/gui/bg/{name}.png", optimize=True)
import os
os.makedirs(f"{OUT}/textures/gui/bg", exist_ok=True); os.makedirs(f"{OUT}/font", exist_ok=True)
for n, c in SKINS: paint(n, c)
providers = [{"type": "space", "advances": {"": -8, "龜": 8, "": -177}}]
for i, (n, _) in enumerate(SKINS):
    providers.append({"type": "bitmap", "file": f"dunerealms:gui/bg/{n}.png", "ascent": 13, "height": 222, "chars": [chr(0xE000 + i)]})
json.dump({"providers": providers}, open(f"{OUT}/font/gui.json", "w"), indent=1)
print("ok", len(SKINS))
