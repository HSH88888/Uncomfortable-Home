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
BLOCKED = (128, 128, 128)   # v1.0.5 — 시계에 가려 누를 수 없는 글자의 회색 (Ui.BLOCKED)


def dp(v):
    return v * DENSITY


def sp(v):
    return v * DENSITY


def font(size_sp, serif=False):
    return ImageFont.truetype(SERIF if serif else FONT, int(sp(size_sp)))


def text(d, xy, s, size_sp, color=FG, anchor="la", serif=False):
    d.text((xy[0], xy[1]), s, font=font(size_sp, serif), fill=color, anchor=anchor)


def covered(pt, circ):
    """HomeView.coveredByClock 과 같은 셈 — 글자의 한가운데가 원 안인가."""
    if circ is None:
        return False
    cx, cy, r = circ
    return (pt[0] - cx) ** 2 + (pt[1] - cy) ** 2 <= r * r


def glyph_center(d, xy, s, size_sp, anchor, serif=False):
    """글자가 그려지는 자리의 한가운데 — HomeView.drawElem 과 같은 자리."""
    f = font(size_sp, serif)
    a, de = f.getmetrics()
    w = d.textlength(s, font=f)
    if anchor == "ms":
        gx = xy[0]
    elif anchor == "rs":
        gx = xy[0] - w / 2
    else:
        gx = xy[0] + w / 2
    return (gx, xy[1] - (a - de) / 2)


def line(d, x1, y1, x2, y2, color=FG, w=None):
    d.line([x1, y1, x2, y2], fill=color, width=int(w or max(1, dp(1))))


def big_clock(d, face, cy, clock, sub, serif=False, cx=None):
    """HomeView.drawClockFace 와 같은 자리 — 얇은 원, 눈금, 시침·분침, 중심점, 아래 날짜."""
    import math
    cx = W / 2 if cx is None else cx
    r = face / 2
    hair = max(1.0, r * 0.010)
    # 바깥 원
    d.ellipse([cx - r + hair / 2, cy - r + hair / 2, cx + r - hair / 2, cy + r - hair / 2],
              outline=FG, width=int(round(hair)))
    # 12시간 눈금 — 12·3·6·9 는 길고 굵게
    for h in range(12):
        a = math.radians(h * 30 - 90)
        major = h % 3 == 0
        inner = r * (0.74 if major else 0.85)
        outer = r * 0.92
        w = hair * 2.4 if major else hair
        d.line([cx + math.cos(a) * inner, cy + math.sin(a) * inner,
                cx + math.cos(a) * outer, cy + math.sin(a) * outer],
               fill=FG, width=max(1, int(round(w))))
    hh, mm = [int(v) for v in clock.split(":")]
    ha = math.radians(((hh % 12) + mm / 60.0) * 30 - 90)
    ma = math.radians(mm * 6.0 - 90)
    # 시침 — 굵고 짧게
    d.line([cx, cy, cx + math.cos(ha) * r * 0.46, cy + math.sin(ha) * r * 0.46],
           fill=FG, width=max(2, int(round(r * 0.042))))
    # 분침 — 가늘고 길게
    d.line([cx, cy, cx + math.cos(ma) * r * 0.76, cy + math.sin(ma) * r * 0.76],
           fill=FG, width=max(1, int(round(r * 0.018))))
    # 중심점
    dot = max(1.8, r * 0.026)
    d.ellipse([cx - dot, cy - dot, cx + dot, cy + dot], fill=FG)
    # 원 아래 작은 회색 날짜
    size_sp = max(11, min(15, r * 0.12 / DENSITY))
    text(d, (cx, cy + r + dp(6)), sub, size_sp, MID, anchor="ma", serif=serif)


def home(path, todos, clock="화 12:00", serif=False, big=None, bigat=None):
    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    pad = dp(18)
    gap = dp(22)
    top_h = H * 0.63
    clock_h = dp(76)
    bar_h = dp(64)
    y1, y2, y3 = top_h, top_h + clock_h, top_h + clock_h + bar_h

    # 원형 시계의 원 — layout.rs 와 같은 자리. 글을 그리기 전에 먼저 알아야 회색을 정한다.
    circ = None
    if big is not None:
        scale, sub = big[0], big[1]
        face = min(170 * DENSITY * scale, W - pad * 2)
        lowest = H * 0.63 - 25 * DENSITY
        cy = max(min(H * 0.40 + 85 * DENSITY, lowest - face / 2), face / 2)
        cx = W / 2
        if bigat is not None:
            cx, cy = bigat
        circ = (cx, cy, face / 2)

    def tcolor(pt, base):
        """HomeView.drawElem 과 같이: 칸의 한가운데가 시계 원 안이면 회색."""
        return BLOCKED if covered(pt, circ) else base

    col_w = (W - pad * 2 - gap) / 2
    row_h = dp(46)
    top = dp(14)
    items = [(t, FG) for t in todos] + [("추가", DIM)]
    for i, (t, color) in enumerate(items):
        r, c = i // 2, i % 2
        x = pad + c * (col_w + gap)
        y = top + r * row_h
        baseline = y + row_h * 0.66
        text(d, (x, baseline), t, 21, tcolor((x + col_w / 2, y + row_h / 2), color),
             anchor="ls", serif=serif)

    line(d, pad, y1, W - pad, y1)
    text(d, (W / 2, y1 + clock_h * 0.70), clock, 30,
         tcolor((W / 2, y1 + clock_h / 2), FG), anchor="ms", serif=serif)
    line(d, pad, y2, W - pad, y2)

    third = W / 3
    for i, label in enumerate(["달력", "마이크", "완료"]):
        xy = (third * (i + 0.5), y2 + bar_h * 0.68)
        text(d, xy, label, 20, tcolor((third * (i + 0.5), y2 + bar_h / 2), FG),
             anchor="ms", serif=serif)
    line(d, pad, y3, W - pad, y3)

    q = W / 4
    bot_y = y3 + (H - y3) * 0.60
    for i, label in enumerate(["전화", "문자", "카톡"]):
        xy = (q * (i + 0.5), bot_y)
        text(d, xy, label, 19, tcolor((q * (i + 0.5), y3 + (H - y3) / 2), FG),
             anchor="ms", serif=serif)

    cx, cy = q * 3.5, (y3 + H) / 2
    pitch, rad = dp(6.2), max(1.2, dp(1.6))
    dot_color = BLOCKED if covered((cx, cy), circ) else FG   # 점 아홉의 한가운데로 본다
    for gy in (-1, 0, 1):
        for gx in (-1, 0, 1):
            d.ellipse([cx + gx * pitch - rad, cy + gy * pitch - rad,
                       cx + gx * pitch + rad, cy + gy * pitch + rad], fill=dot_color)

    if circ is not None:
        big_clock(d, circ[2] * 2, circ[1], clock.split(" ")[-1], big[1], serif=serif, cx=circ[0])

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
    # v1.0.4 — 원형 아날로그 시계와 두 손가락 크기 조절
    home("docs/preview-clock-v104.png", ["회의", "보안", "온도", "현관"], clock="수 11:46",
         big=(1.0, "12월 16일 수요일"))
    # v1.0.5 — 시계에 가려 누를 수 없는 글자·점은 회색
    home("docs/preview-home-v105.png",
         ["회의", "보안 점검", "온도 확인", "현관 등", "실적 보고", "약속",
          "주유", "치과 3시", "세탁", "은행", "학부모 상담", "전기요금",
          "장보기", "운동", "청소", "독서"],
         clock="수 11:46", big=(1.8, "12월 16일 수요일"))
    # 시계를 아래로 끌어 메뉴 줄을 덮었을 때 — 마이크와 그 뒤의 시계줄이 회색
    home("docs/preview-clock-v105.png", ["회의", "보안", "온도", "현관"], clock="수 11:46",
         big=(1.0, "12월 16일 수요일"), bigat=(W / 2, 1570))
    home("docs/preview-clock-large.png", ["회의", "보안", "온도", "현관"], clock="수 11:46",
         big=(1.8, "12월 16일 수요일"))
    dialer("docs/preview-dialer.png")
    recent("docs/preview-recent.png", [
        ("수신", "엄마", "오후 2:32"),
        ("발신", "010-2345-6789", "오전 9:10"),
        ("부재중", "02-1234-5678", "12/14"),
        ("수신", "010-3456-7890", "12/13"),
    ])


if __name__ == "__main__":
    main()
