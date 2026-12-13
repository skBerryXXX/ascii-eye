import json, sys
from PIL import Image, ImageDraw, ImageFont

d = json.load(open(sys.argv[1]))
W, H, cols, rows, cw, ch, fs = d["W"], d["H"], d["cols"], d["rows"], d["cw"], d["ch"], d["fs"]
scale = float(sys.argv[3]) if len(sys.argv) > 3 else 1.0
OW, OH = int(W * scale), int(H * scale)
img = Image.new("RGB", (OW, OH), (0, 0, 0))
dr = ImageDraw.Draw(img)
font = ImageFont.truetype("/system/fonts/DroidSansMono.ttf", int(round(fs * scale)))
color = (233, 233, 233)
step = max(1, int(round(1 / scale)))
for r in range(rows):
    line = d["lines"][r]
    y = (r + 0.5) * ch * scale
    for c in range(0, cols, step):
        if line[c] == " ":
            continue
        dr.text((c * cw * scale, y), line[c], font=font, fill=color, anchor="lm")
img.save(sys.argv[2])
print("wrote", sys.argv[2], img.size)
