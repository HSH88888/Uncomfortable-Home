#!/usr/bin/env python3
"""시안 이미지 — 기기 없이, 앱과 같은 좌표·글꼴로 세 화면을 그려 본다.

실제 앱 스크린샷이 아니라 레이아웃 확인용 그림이다.
    python3 tools/preview.py
"""
import os
from PIL import Image, ImageDraw, ImageFont

W, H = 1080, 2340          # 갤럭시 S25 세로 (1080 x 2340)
DENSITY = 2.75             # 440dpi
FONT = "app/assets/fonts/Pretendard.otf"
SERIF = "app/assets/fonts/NanumMyeongjo.ttf"
FG = (255, 255, 255)
DIM = (102, 102, 102)
MID = (153, 153, 153)
BG = (0, 0, 0)


def dp(v):
    return v * DENSITY


def sp(v):
    return v * DENSITY


def font(size_sp, serif=False):
    return ImageFont.truetype(SERIF if serif else FONT, int(sp(size_sp)))


def text(d, xy, s, size_sp, color=FG, anchor="la", serif=False):
    d.text((xy[0], xy[1]), s, font=font(size_sp, serif), fill=color, anchor=anchor)


def line(d, x1, y1, x2, y2, color=FG, w=None):
    d.line([x1, y1, x2, y2], fill=color, width=int(w or max(1, dp(1))))


def home(path, todos, clock="화 12:00", serif=False):
    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    pad = dp(18)
    gap = dp(22)
    top_h = H * 0.63
    clock_h = dp(76)
    bar_h = dp(64)
    y1, y2, y3 = top_h, top_h + clock_h, top_h + clock_h + bar_h

    col_w = (W - pad * 2 - gap) / 2
    row_h = dp(46)
    top = dp(14)
    items = [(t, FG) for t in todos] + [("추가", DIM)]
    for i, (t, color) in enumerate(items):
        r, c = i // 2, i % 2
        x = pad + c * (col_w + gap)
        baseline = top + r * row_h + row_h * 0.66
        text(d, (x, baseline), t, 21, color, anchor="ls", serif=serif)

    line(d, pad, y1, W - pad, y1)
    text(d, (W / 2, y1 + clock_h * 0.70), clock, 30, FG, anchor="ms", serif=serif)
    line(d, pad, y2, W - pad, y2)

    third = W / 3
    for i, label in enumerate(["달력", "마이크", "완료"]):
        text(d, (third * (i + 0.5), y2 + bar_h * 0.68), label, 20, FG, anchor="ms", serif=serif)
    line(d, pad, y3, W - pad, y3)

    q = W / 4
    bot_y = y3 + (H - y3) * 0.60
    for i, label in enumerate(["전화", "문자", "카톡"]):
        text(d, (q * (i + 0.5), bot_y), label, 19, FG, anchor="ms", serif=serif)

    cx, cy = q * 3.5, (y3 + H) / 2
    pitch, rad = dp(6.2), max(1.2, dp(1.6))
    for gy in (-1, 0, 1):
        for gx in (-1, 0, 1):
            d.ellipse([cx + gx * pitch - rad, cy + gy * pitch - rad,
                       cx + gx * pitch + rad, cy + gy * pitch + rad], fill=FG)
    img.save(path)
    print("wrote", path)


def dialer(path, number="010-1234-5678", serif=False):
    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    pad = dp(16)
    top_h = H * 0.63
    num_h = dp(54)
    bar_h = dp(56)

    big_row = (top_h - dp(8) - dp(56)) / 3
    cell_w = W / 3
    for i in range(9):
        r, c = i // 3, i % 3
        cx = c * cell_w + cell_w / 2
        cy = dp(4) + r * big_row + big_row / 2
        text(d, (cx, cy), str(i + 1), 34, FG, anchor="mm", serif=serif)
    small_top = dp(4) + 3 * big_row
    small_h = dp(56)
    small_w = W / 4
    for i, label in enumerate(["*", "0", "#", "지움"]):
        cx = i * small_w + small_w / 2
        cy = small_top + small_h / 2
        text(d, (cx, cy), label, 16 if label == "지움" else 19,
             MID if label == "지움" else FG, anchor="mm", serif=serif)

    line(d, pad, top_h, W - pad, top_h)
    text(d, (W / 2, top_h + num_h * 0.66), number, 23, FG, anchor="ms", serif=serif)
    y2 = top_h + num_h
    line(d, pad, y2, W - pad, y2)

    y3 = y2 + bar_h
    third = W / 3
    for i, label in enumerate(["최근", "연락처", "뒤로"]):
        text(d, (third * (i + 0.5), y2 + bar_h * 0.66), label, 17, FG, anchor="ms", serif=serif)
    line(d, pad, y3, W - pad, y3)

    text(d, (W / 2, y3 + (H - y3) * 0.62), "전화", 26, FG, anchor="ms", serif=serif)
    img.save(path)
    print("wrote", path)


def recent(path, rows, serif=False):
    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    pad = dp(16)
    top_h = H * 0.63
    num_h = dp(54)
    bar_h = dp(56)
    row_h = dp(46)

    for i, (direction, label, when) in enumerate(rows):
        top = dp(8) + i * row_h
        text(d, (pad, top + row_h * 0.62), direction, 13, DIM, anchor="ls", serif=serif)
        text(d, (pad + dp(44), top + row_h * 0.62), label, 18, FG, anchor="ls", serif=serif)
        text(d, (W - pad, top + row_h * 0.62), when, 13, DIM, anchor="rs", serif=serif)
        line(d, pad, top + row_h, W - pad, top + row_h, (34, 34, 34))

    line(d, pad, top_h, W - pad, top_h)
    text(d, (W / 2, top_h + num_h * 0.66), "번호를 입력하세요", 23, DIM, anchor="ms", serif=serif)
    y2 = top_h + num_h
    line(d, pad, y2, W - pad, y2)
    y3 = y2 + bar_h
    third = W / 3
    for i, label in enumerate(["키패드", "연락처", "뒤로"]):
        text(d, (third * (i + 0.5), y2 + bar_h * 0.66), label, 17, FG, anchor="ms", serif=serif)
    line(d, pad, y3, W - pad, y3)
    text(d, (W / 2, y3 + (H - y3) * 0.62), "전화", 26, FG, anchor="ms", serif=serif)
    img.save(path)
    print("wrote", path)


def main():
    os.makedirs("docs", exist_ok=True)
    home("docs/preview-home.png", ["회의", "보안", "온도", "현관", "실적", "약속"])
    home("docs/preview-home-serif.png", ["회의", "보안", "온도", "현관", "실적", "약속"], serif=True)
    dialer("docs/preview-dialer.png")
    recent("docs/preview-recent.png", [
        ("수신", "엄마", "오후 2:32"),
        ("발신", "010-2345-6789", "오전 9:10"),
        ("부재중", "02-1234-5678", "12/14"),
        ("수신", "010-3456-7890", "12/13"),
    ])


if __name__ == "__main__":
    main()
