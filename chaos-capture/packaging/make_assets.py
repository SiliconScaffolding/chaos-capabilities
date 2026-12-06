# Generate the MSIX asset PNGs from Nova's octopus micon (art/v2/octopus/micon.png).
# Run with any python that has Pillow (the build_venv python works):
#   python make_assets.py
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "..", "art", "v2", "octopus", "micon.png")
OUT = os.path.join(HERE, "Assets")

SIZES = {
    "StoreLogo.png": 50,
    "Square44x44Logo.png": 44,
    "Square150x150Logo.png": 150,
}

os.makedirs(OUT, exist_ok=True)
src = Image.open(SRC).convert("RGBA")

for name, size in SIZES.items():
    tile = src.resize((size, size), Image.LANCZOS)
    tile.save(os.path.join(OUT, name))
    print("wrote", name, f"{size}x{size}")

# Wide tile: micon centered on a deep-indigo field (the app's dusk palette).
w, h = 310, 150
canvas = Image.new("RGBA", (w, h), (26, 26, 64, 255))
icon = src.resize((120, 120), Image.LANCZOS)
canvas.paste(icon, ((w - 120) // 2, (h - 120) // 2), icon)
canvas.save(os.path.join(OUT, "Wide310x150Logo.png"))
print("wrote Wide310x150Logo.png 310x150")
