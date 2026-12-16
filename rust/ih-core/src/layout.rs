//! 홈 화면의 자리 계산 — 어떤 요소가 화면 어디에 놓이는가.
//!
//! 기본 배치는 v1.0.0 의 손글씨 메모지 그대로다:
//!
//! ```text
//!   회의        보안        ← 상단 63%: 2열 할 일 (마지막 칸은 "추가")
//!   온도        현관
//!   ─────────────────────  line1
//!           화 16:42        ← clock
//!   ─────────────────────  line2
//!   달력      마이크     완료
//!   ─────────────────────  line3
//!   전화     문자    카톡    ⋮⋮⋮
//! ```
//!
//! 사용자가 손으로 끌어 옮긴 요소는 `Doc::placed` 의 정규화 좌표가 기본값을 덮는다.
//! 여기서는 픽셀을 모른 척하고, 화면 크기·밀도만 받아 정규화 좌표로 답한다.
//! 위쪽 큰 시계도 이 목록에 들어오므로, 켜져 있으면 함께 옮길 수 있다.

use crate::store::Doc;

/// 화면 크기(px)와 밀도 — Java 가 기기에서 읽어 넘긴다.
#[derive(Clone, Copy, Debug)]
pub struct Dims {
    pub w: f32,
    pub h: f32,
    pub density: f32,
    pub sp: f32,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Kind {
    Text,
    Line,
    Dots,
    BigClock,
}

impl Kind {
    pub fn name(self) -> &'static str {
        match self {
            Kind::Text => "text",
            Kind::Line => "line",
            Kind::Dots => "dots",
            Kind::BigClock => "bigclock",
        }
    }
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Align {
    Left,
    Center,
}

/// 화면 요소 하나 — 픽셀 자리와 그릴 글자.
#[derive(Clone, Debug)]
pub struct Elem {
    pub id: String,
    pub kind: Kind,
    /// 왼쪽 위 (px)
    pub x: f32,
    pub y: f32,
    /// 크기 (px)
    pub w: f32,
    pub h: f32,
    /// 글자 바닥선 (px)
    pub by: f32,
    pub align: Align,
    /// 글자 크기 (px)
    pub size: f32,
    pub dim: bool,
    pub text: String,
    /// 큰 시계 아래 작은 날짜
    pub sub: String,
}

impl Elem {
    fn text(id: &str, x: f32, y: f32, w: f32, h: f32, by: f32, align: Align, size: f32) -> Elem {
        Elem {
            id: id.to_string(),
            kind: Kind::Text,
            x,
            y,
            w,
            h,
            by,
            align,
            size,
            dim: false,
            text: String::new(),
            sub: String::new(),
        }
    }

    fn with_text(mut self, text: &str) -> Elem {
        self.text = text.to_string();
        self
    }

    fn dimmed(mut self) -> Elem {
        self.dim = true;
        self
    }

    /// "id \t kind \t x \t y \t w \t h \t by \t align \t size \t dim \t text \t sub"
    /// — 자리는 모두 화면 크기로 나눈 정규화 값(0~1)이다.
    pub fn line(&self, screen_w: f32, screen_h: f32) -> String {
        let w = if screen_w > 0.0 { screen_w } else { 1.0 };
        let h = if screen_h > 0.0 { screen_h } else { 1.0 };
        format!(
            "{}\t{}\t{:.5}\t{:.5}\t{:.5}\t{:.5}\t{:.5}\t{}\t{:.2}\t{}\t{}\t{}",
            self.id,
            self.kind.name(),
            self.x / w,
            self.y / h,
            self.w / w,
            self.h / h,
            self.by / h,
            match self.align {
                Align::Center => "c",
                Align::Left => "l",
            },
            self.size,
            if self.dim { 1 } else { 0 },
            self.text,
            self.sub,
        )
    }
}

fn clamp(v: f32, lo: f32, hi: f32) -> f32 {
    if v < lo {
        lo
    } else if v > hi {
        hi
    } else {
        v
    }
}

/// 시계 글자("화 16:42")에서 시각만 — 큰 시계는 "16:42" 를 크게 쓴다.
fn time_part(clock: &str) -> &str {
    match clock.rsplit_once(' ') {
        Some((_, t)) => t,
        None => clock,
    }
}

/// 홈 화면 요소 전부를 v1.0.0 배치로 계산하고, 옮겨 둔 자리를 덮어쓴다.
pub fn home(doc: &Doc, d: Dims, clock: &str, date: &str) -> Vec<Elem> {
    let screen_w = if d.w > 1.0 { d.w } else { 1080.0 };
    let screen_h = if d.h > 1.0 { d.h } else { 2340.0 };
    let density = if d.density > 0.0 { d.density } else { 2.75 };
    let sp = if d.sp > 0.0 { d.sp } else { density };

    let pad = 18.0 * density;
    let gap = 22.0 * density;
    let top_h = screen_h * 0.63;
    let clock_h = 76.0 * density;
    let bar_h = 64.0 * density;
    let content_top = 14.0 * density;

    let mut out: Vec<Elem> = Vec::new();

    // ── 상단 2열 할 일 + 마지막 "추가" 칸 ───────────────────
    let n = doc.todos.len();
    let cells = n + 1;
    let rows = cells.div_ceil(2).max(1);
    let mut row_h = 46.0 * density;
    let room = top_h - content_top - 10.0 * density;
    if rows as f32 * row_h > room && room > 0.0 {
        // 할 일이 많으면 줄 간격을 줄여 일단 화면 안에 넣는다.
        row_h = (room / rows as f32).max(26.0 * density);
    }
    let col_w = (screen_w - pad * 2.0 - gap) / 2.0;
    let size_todo = 21.0 * sp;

    for i in 0..cells {
        let row = i / 2;
        let col = i % 2;
        let x = pad + col as f32 * (col_w + gap);
        let y = content_top + row as f32 * row_h;
        let by = y + row_h * 0.66;
        let e = if i < n {
            Elem::text(&format!("t{}", i), x, y, col_w, row_h, by, Align::Left, size_todo)
                .with_text(&doc.todos[i].text)
        } else {
            let label = if n == 0 {
                "할 일을 적어 두세요"
            } else {
                "추가"
            };
            Elem::text("add", x, y, col_w, row_h, by, Align::Left, size_todo)
                .with_text(label)
                .dimmed()
        };
        out.push(e);
    }

    // ── 선과 시계 ────────────────────────────────────────
    let line_w = screen_w - pad * 2.0;
    let y1 = top_h;
    let y2 = y1 + clock_h;
    let y3 = y2 + bar_h;
    let line = |id: &str, y: f32| {
        let mut e = Elem::text(id, pad, y, line_w, 0.0, y, Align::Left, density);
        e.kind = Kind::Line;
        e
    };
    out.push(line("line1", y1));
    out.push(
        Elem::text("clock", pad, y1, line_w, clock_h, y1 + clock_h * 0.70, Align::Center, 30.0 * sp)
            .with_text(clock),
    );
    out.push(line("line2", y2));

    // ── 달력 · 마이크 · 완료 ─────────────────────────────
    let third = screen_w / 3.0;
    let bar_by = y2 + bar_h * 0.68;
    for (i, (id, label)) in [("cal", "달력"), ("mic", "마이크"), ("done", "완료")]
        .iter()
        .enumerate()
    {
        out.push(
            Elem::text(
                id,
                third * i as f32,
                y2,
                third,
                bar_h,
                bar_by,
                Align::Center,
                20.0 * sp,
            )
            .with_text(label),
        );
    }
    out.push(line("line3", y3));

    // ── 전화 · 문자 · 카톡 · ⋮⋮⋮ ────────────────────────
    let q = screen_w / 4.0;
    let bot_h = (screen_h - y3).max(0.0);
    let bot_by = y3 + bot_h * 0.60;
    for (i, (id, label)) in [("phone", "전화"), ("sms", "문자"), ("kakao", "카톡")]
        .iter()
        .enumerate()
    {
        out.push(
            Elem::text(
                id,
                q * i as f32,
                y3,
                q,
                bot_h,
                bot_by,
                Align::Center,
                19.0 * sp,
            )
            .with_text(label),
        );
    }
    let mut apps = Elem::text("apps", q * 3.0, y3, q, bot_h, bot_by, Align::Center, 19.0 * sp);
    apps.kind = Kind::Dots;
    out.push(apps);

    // ── 위쪽 원형 시계 (켜져 있을 때만) ──────────────────
    // scale 1.0 에서 지름 170dp — 두 손가락으로 0.4~2.5배. 화면 폭보다 커지지는 않는다.
    if doc.big_clock {
        let face = (170.0 * density * doc.big_clock_scale).min(line_w);
        // 예전 큰 숫자가 놓였던 자리의 한가운데 — 키울수록 이 중심에서 자란다.
        let cy = screen_h * 0.40 + 85.0 * density;
        // 원 아래 날짜(25dp)까지는 아래 시계줄 위에 두어, 커져도 `화 11:46` 을 덮지 않는다.
        let lowest = y1 - 25.0 * density;
        let y = (cy - face / 2.0).min(lowest - face).max(0.0);
        let x = pad + (line_w - face) / 2.0;
        let mut e = Elem::text(
            "bigclock",
            x,
            y,
            face,
            face,
            y + face * 0.5,
            Align::Center,
            face,
        )
        .with_text(time_part(clock));
        e.kind = Kind::BigClock;
        e.sub = date.to_string();
        out.push(e);
    }

    // ── 손으로 옮겨 둔 자리로 덮기 ───────────────────────
    for e in out.iter_mut() {
        if let Some((px, py)) = doc.placed(&e.id) {
            let tx = px * screen_w;
            let ty = py * screen_h;
            // 요소의 절반까지는 화면 밖으로 나가도 된다 — 손가락이 닿을 수 있게.
            let nx = clamp(tx, -e.w * 0.5, screen_w - e.w * 0.5);
            let ny = clamp(ty, -e.h * 0.5, screen_h - e.h * 0.5);
            let dy = ny - e.y;
            e.x = nx;
            e.y = ny;
            e.by += dy;
        }
    }

    out
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::store::Doc;

    fn dims() -> Dims {
        Dims {
            w: 1080.0,
            h: 2340.0,
            density: 2.75,
            sp: 2.75,
        }
    }

    fn two_todos() -> Doc {
        let mut d = Doc::new();
        d.add_todo("회의");
        d.add_todo("보안");
        d
    }

    fn find<'a>(els: &'a [Elem], id: &str) -> &'a Elem {
        els.iter()
            .find(|e| e.id == id)
            .unwrap_or_else(|| panic!("{} 가 없다", id))
    }

    #[test]
    fn default_is_the_v100_layout() {
        let els = home(&two_todos(), dims(), "화 12:00", "12월 15일 화요일");
        // t0, t1, add + 선 3 + 시계 1 + 달력/마이크/완료 3 + 전화/문자/카톡/⋮⋮⋮ 4
        assert_eq!(els.len(), 14);
        let pad = 18.0 * 2.75;
        let col_w = (1080.0 - pad * 2.0 - 22.0 * 2.75) / 2.0;
        let t0 = find(&els, "t0");
        assert!((t0.x - pad).abs() < 0.01);
        assert!((t0.y - 14.0 * 2.75).abs() < 0.01);
        assert!((t0.w - col_w).abs() < 0.01);
        assert_eq!(t0.text, "회의");
        assert_eq!(t0.align, Align::Left);
        let t1 = find(&els, "t1");
        assert!((t1.x - (pad + col_w + 22.0 * 2.75)).abs() < 0.01);
        let add = find(&els, "add");
        assert!(add.dim);
        assert_eq!(add.text, "추가");
        assert!((add.y - (14.0 * 2.75 + 46.0 * 2.75)).abs() < 0.01, "둘째 줄");
        let clock = find(&els, "clock");
        assert_eq!(clock.align, Align::Center);
        assert!((clock.y - 2340.0 * 0.63).abs() < 0.01);
        assert!((clock.by - (2340.0 * 0.63 + 76.0 * 2.75 * 0.70)).abs() < 0.01);
        assert_eq!(clock.text, "화 12:00");
        let l1 = find(&els, "line1");
        assert_eq!(l1.kind, Kind::Line);
        assert!((l1.y - 2340.0 * 0.63).abs() < 0.01);
        let cal = find(&els, "cal");
        assert!((cal.w - 360.0).abs() < 0.01);
        let apps = find(&els, "apps");
        assert_eq!(apps.kind, Kind::Dots);
        assert!((apps.x - 810.0).abs() < 0.01);
    }

    #[test]
    fn empty_list_says_write_something() {
        let els = home(&Doc::new(), dims(), "화 12:00", "");
        assert_eq!(els.len(), 12, "할 일 0개 + 추가 칸 1개");
        assert_eq!(find(&els, "add").text, "할 일을 적어 두세요");
        assert!(find(&els, "add").dim);
    }

    #[test]
    fn moved_element_keeps_its_shape() {
        let mut doc = two_todos();
        doc.place("clock", 0.1, 0.2);
        let els = home(&doc, dims(), "화 12:00", "");
        let clock = find(&els, "clock");
        assert!((clock.x - 108.0).abs() < 0.01);
        assert!((clock.y - 468.0).abs() < 0.01);
        // 바닥선도 같은 만큼 내려간다 (요소 안에서의 모양은 그대로)
        assert!((clock.by - (468.0 + 76.0 * 2.75 * 0.70)).abs() < 0.01);
        // 다른 요소는 그대로
        assert!((find(&els, "t0").x - 49.5).abs() < 0.01);
    }

    #[test]
    fn move_is_clamped_so_half_stays_on_screen() {
        let mut doc = Doc::new();
        doc.place("cal", 1.4, -0.4);
        let els = home(&doc, dims(), "", "");
        let cal = find(&els, "cal");
        assert!((cal.x - (1080.0 - 180.0)).abs() < 0.01, "오른쪽 끝: {}", cal.x);
        assert!((cal.y - (-88.0)).abs() < 0.01, "위로 절반까지: {}", cal.y);
    }

    #[test]
    fn line_can_be_moved_and_keeps_its_anchor() {
        // v1.0.3 — 선(line1~line3)도 다른 요소처럼 꾹 끌어 옮길 수 있어야 한다.
        // 높이를 0 으로 두어야 Java 쪽 잡는 자리(boxOf)가 36dp 로 벌려 준다.
        let mut doc = Doc::new();
        doc.place("line2", 0.25, 0.55);
        let els = home(&doc, dims(), "", "");
        let l2 = find(&els, "line2");
        assert_eq!(l2.kind, Kind::Line);
        assert_eq!(l2.h, 0.0);
        assert!((l2.x - 0.25 * 1080.0).abs() < 0.01, "x: {}", l2.x);
        assert!((l2.y - 0.55 * 2340.0).abs() < 0.01, "y: {}", l2.y);
        // 선은 y 하나로 그리므로 바닥선도 같이 내려간다.
        assert!((l2.by - l2.y).abs() < 0.01, "by: {}", l2.by);
        // 옆으로 옮겨도 길이는 그대로 — 여백만큼의 화면 폭.
        assert!((l2.w - (1080.0 - 18.0 * 2.75 * 2.0)).abs() < 0.01, "w: {}", l2.w);
        // 다른 선은 제자리.
        assert!((find(&els, "line1").y - 2340.0 * 0.63).abs() < 0.01);
    }

    #[test]
    fn lines_sit_where_the_clock_and_bars_are() {
        // 기본 배치에서 선1·선2·선3 이 각 띠의 경계에 있다 — 선을 옮겼다 되돌릴 때의 기준.
        let els = home(&two_todos(), dims(), "화 12:00", "");
        let l1 = find(&els, "line1");
        let l2 = find(&els, "line2");
        let l3 = find(&els, "line3");
        assert!(l1.y < l2.y && l2.y < l3.y);
        assert!((l1.y - 2340.0 * 0.63).abs() < 0.01);
        assert!((l2.y - (l1.y + find(&els, "clock").h)).abs() < 0.01);
        assert!((l3.y - (l2.y + find(&els, "cal").h)).abs() < 0.01);
    }

    #[test]
    fn big_clock_appears_only_when_on() {
        let mut doc = two_todos();
        assert!(home(&doc, dims(), "화 16:42", "").iter().all(|e| e.id != "bigclock"));
        doc.toggle_big_clock();
        let els = home(&doc, dims(), "화 16:42", "12월 15일 화요일");
        let big = find(&els, "bigclock");
        assert_eq!(big.kind, Kind::BigClock);
        assert_eq!(big.text, "16:42");
        assert_eq!(big.sub, "12월 15일 화요일");
        assert_eq!(big.align, Align::Center);
        // 1.0 배 에서는 지름 170dp — 정사각형 자리에 그린다.
        assert!((big.size - 170.0 * 2.75).abs() < 0.01, "size: {}", big.size);
        assert!((big.w - big.size).abs() < 0.01);
        assert!((big.h - big.size).abs() < 0.01);
        assert!((big.y - (2340.0 * 0.40)).abs() < 0.01, "y: {}", big.y);
        // 큰 시계도 끌어 옮길 수 있다
        doc.place("bigclock", 0.05, 0.5);
        let els2 = home(&doc, dims(), "화 16:42", "");
        assert!((find(&els2, "bigclock").y - 1170.0).abs() < 0.01);
    }

    #[test]
    fn big_clock_scale_sets_its_size() {
        // v1.0.4 — 두 손가락으로 시계를 키우고 줄인다. 배율은 자리와 함께 저장된다.
        let mut doc = two_todos();
        doc.toggle_big_clock();
        let one = home(&doc, dims(), "화 16:42", "");
        let base = find(&one, "bigclock").size;
        let base_cy = find(&one, "bigclock").y + base / 2.0;

        doc.set_big_clock_scale(1.5);
        let bigger = home(&doc, dims(), "화 16:42", "");
        let b = find(&bigger, "bigclock");
        assert!((b.size - base * 1.5).abs() < 0.01, "size: {}", b.size);
        assert!((b.w - b.size).abs() < 0.01 && (b.h - b.size).abs() < 0.01);
        assert!((b.x + b.size / 2.0 - 540.0).abs() < 0.01, "가로 한가운데");
        // 커지면 아래 시계줄(`화 16:42`)을 덮지 않도록 위로 자란다.
        assert!(b.y + b.size <= 2340.0 * 0.63 - 25.0 * 2.75 + 0.01, "y: {}", b.y);
        assert!(b.y < find(&one, "bigclock").y, "1.0 보다 위로");

        // 가장 크게 해도 화면 폭(여백 뺀 선 길이)을 넘지 않는다.
        doc.set_big_clock_scale(2.5);
        let huge = home(&doc, dims(), "화 16:42", "");
        let h = find(&huge, "bigclock");
        let line_w = 1080.0 - 18.0 * 2.75 * 2.0;
        assert!((h.w - line_w).abs() < 0.01, "w: {}", h.w);
        assert!(h.x >= 18.0 * 2.75 - 0.01 && h.x + h.w <= 1080.0 - 18.0 * 2.75 + 0.01);

        // 가장 작게 — 지름 68dp.
        doc.set_big_clock_scale(0.4);
        let tiny = home(&doc, dims(), "화 16:42", "");
        assert!((find(&tiny, "bigclock").size - 170.0 * 2.75 * 0.4).abs() < 0.01);
        // 작을 때는 예전 자리(한가운데 0.40h + 85dp)를 그대로 지킨다.
        let t = find(&tiny, "bigclock");
        assert!((t.y + t.size / 2.0 - base_cy).abs() < 0.01, "cy: {}", t.y);
    }

    #[test]
    fn many_todos_are_squeezed_into_the_top() {
        let mut doc = Doc::new();
        for i in 0..30 {
            doc.add_todo(&format!("일{}", i));
        }
        let els = home(&doc, dims(), "", "");
        let last = find(&els, "t29");
        assert!(last.by < 2340.0 * 0.63, "마지막 할 일도 시계 위에: {}", last.by);
    }

    #[test]
    fn line_format_is_normalized() {
        let els = home(&two_todos(), dims(), "화 12:00", "");
        let line = find(&els, "clock").line(1080.0, 2340.0);
        let f: Vec<&str> = line.split('\t').collect();
        assert_eq!(f.len(), 12);
        assert_eq!(f[0], "clock");
        assert_eq!(f[1], "text");
        assert!((f[2].parse::<f32>().unwrap() - 49.5 / 1080.0).abs() < 0.0001);
        assert_eq!(f[7], "c");
        assert_eq!(f[9], "0");
        assert_eq!(f[10], "화 12:00");
    }
}
