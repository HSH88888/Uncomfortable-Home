#!/usr/bin/env python3
"""런처 아이콘 — 검은 바탕에 얇은 흰 테두리와 점 아홉 개(⋮⋮⋮)."""
import os
import sys
from PIL import Image, ImageDraw

SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def draw(size):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    inset = max(2, int(size * 0.14))
    edge = max(1, int(size * 0.02))
    # 얇은 흰 사각 테두리 (둥글게)
    d.rounded_rectangle([inset, inset, size - 1 - inset, size - 1 - inset],
                        radius=int(size * 0.16), outline=(255, 255, 255, 255), width=edge)
    # 가운데 점 아홉 개
    pitch = size * 0.115
    r = max(1.0, size * 0.028)
    cx = cy = size / 2.0
    for gy in (-1, 0, 1):
        for gx in (-1, 0, 1):
            x = cx + gx * pitch
            y = cy + gy * pitch
            d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, 255))
    return img


def main(root):
    for name, size in SIZES.items():
        out = os.path.join(root, "app", "res", "mipmap-" + name)
        os.makedirs(out, exist_ok=True)
        draw(size).save(os.path.join(out, "ic_launcher.png"))
        print("wrote", out)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else ".")
