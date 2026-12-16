//! 할 일·끝난 일·달력 메모·글꼴 설정·홈 요소의 자리를 담는 한 장의 문서.
//!
//! 저장 문자열 형식(v1):
//! ```text
//! v1
//! T	회의
//! D	보안 점검
//! M	2026-12-15	치과 3시
//! P	clock	0.5000	0.6900
//! S	font=gothic
//! S	bigclock=1
//! S	bigscale=1.2500
//! ```
//!
//! `P` 는 사용자가 손으로 끌어 옮긴 홈 요소의 자리다 — 화면 크기와 무관한
//! 정규화 좌표(0~1)로 적어 기기를 바꿔도 같은 비율에 놓인다.

pub const MAX_LEN: usize = 60;

/// 위쪽 원형 시계를 손으로 키우고 줄일 수 있는 범위 — 0.4배 ~ 2.5배.
pub const MIN_CLOCK_SCALE: f32 = 0.4;
pub const MAX_CLOCK_SCALE: f32 = 2.5;

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct Item {
    pub text: String,
}

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct Memo {
    pub key: String,
    pub text: String,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Font {
    Gothic,
    Serif,
    Mono,
    Pen,
    Round,
}

/// 설정에서 도는 차례 — 고딕 → 명조 → 타자 → 손글씨 → 둥근 → 고딕.
pub const FONTS: [Font; 5] = [Font::Gothic, Font::Serif, Font::Mono, Font::Pen, Font::Round];

impl Font {
    pub fn name(self) -> &'static str {
        match self {
            Font::Gothic => "gothic",
            Font::Serif => "serif",
            Font::Mono => "mono",
            Font::Pen => "pen",
            Font::Round => "round",
        }
    }

    /// 설정 화면에 보이는 이름.
    pub fn label(self) -> &'static str {
        match self {
            Font::Gothic => "고딕",
            Font::Serif => "명조",
            Font::Mono => "타자",
            Font::Pen => "손글씨",
            Font::Round => "둥근",
        }
    }

    pub fn parse(s: &str) -> Font {
        match s.trim() {
            "serif" | "명조" => Font::Serif,
            "mono" | "타자" | "d2coding" => Font::Mono,
            "pen" | "손글씨" | "gaegu" => Font::Pen,
            "round" | "둥근" | "jua" => Font::Round,
            _ => Font::Gothic,
        }
    }

    /// 다음 글꼴로.
    pub fn next(self) -> Font {
        match self {
            Font::Gothic => Font::Serif,
            Font::Serif => Font::Mono,
            Font::Mono => Font::Pen,
            Font::Pen => Font::Round,
            Font::Round => Font::Gothic,
        }
    }
}

/// 화면 요소 하나를 손으로 옮겨 둔 자리 — 정규화 좌표(0~1).
#[derive(Clone)]
pub struct Place {
    pub id: String,
    pub x: f32,
    pub y: f32,
}

impl std::fmt::Debug for Place {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        write!(f, "{}@{:.4},{:.4}", self.id, self.x, self.y)
    }
}

#[derive(Clone, Debug)]
pub struct Doc {
    pub todos: Vec<Item>,
    pub done: Vec<Item>,
    pub memos: Vec<Memo>,
    pub font: Font,
    pub places: Vec<Place>,
    pub big_clock: bool,
    /// 원형 시계의 크기 배율 — 1.0 이 기본, 0.4~2.5 사이.
    pub big_clock_scale: f32,
}

impl Default for Doc {
    fn default() -> Self {
        Doc::new()
    }
}

/// 앞뒤 공백을 지우고, 사이의 연속된 공백·줄바꿈을 한 칸으로 줄이고, 60자에서 자른다.
pub fn clean(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    let mut pending_space = false;
    for ch in s.chars() {
        let ws = ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r' || ch == '\u{0}';
        if ws {
            pending_space = !out.is_empty();
            continue;
        }
        if pending_space {
            out.push(' ');
            pending_space = false;
        }
        out.push(ch);
        if out.chars().count() >= MAX_LEN {
            break;
        }
    }
    out.trim_end().to_string()
}

/// 요소 id 는 영문·숫자·'-'·'_' 만 남긴다 (t0, clock, line1, add, bigclock …).
pub fn clean_id(s: &str) -> String {
    s.chars()
        .filter(|c| c.is_ascii_alphanumeric() || *c == '-' || *c == '_')
        .take(24)
        .collect()
}

/// 좌표는 정규화 값이라 넉넉히 잡아도 이 범위를 넘지 않는다.
fn coord(v: f32) -> f32 {
    if v.is_finite() {
        (v * 10_000.0).round() / 10_000.0
    } else {
        0.0
    }
}

/// 날짜 키는 숫자와 '-' 만 남긴다.
pub fn clean_key(s: &str) -> String {
    s.chars()
        .filter(|c| c.is_ascii_digit() || *c == '-')
        .take(10)
        .collect()
}

impl Doc {
    pub fn new() -> Doc {
        Doc {
            todos: Vec::new(),
            done: Vec::new(),
            memos: Vec::new(),
            font: Font::Gothic,
            places: Vec::new(),
            big_clock: false,
            big_clock_scale: 1.0,
        }
    }

    pub fn dump(&self) -> String {
        let mut s = String::from("v1");
        for t in &self.todos {
            s.push_str("\nT\t");
            s.push_str(&t.text);
        }
        for t in &self.done {
            s.push_str("\nD\t");
            s.push_str(&t.text);
        }
        for m in &self.memos {
            s.push_str("\nM\t");
            s.push_str(&m.key);
            s.push('\t');
            s.push_str(&m.text);
        }
        for p in &self.places {
            s.push_str("\nP\t");
            s.push_str(&p.id);
            s.push('\t');
            s.push_str(&format!("{:.4}", p.x));
            s.push('\t');
            s.push_str(&format!("{:.4}", p.y));
        }
        s.push_str("\nS\tfont=");
        s.push_str(self.font.name());
        if self.big_clock {
            s.push_str("\nS\tbigclock=1");
        }
        // 기본 크기(1.0)는 적지 않는다 — 예전 문서와 글자가 똑같이 남는다.
        if (self.big_clock_scale - 1.0).abs() > 0.0001 {
            s.push_str(&format!("\nS\tbigscale={:.4}", self.big_clock_scale));
        }
        s
    }

    pub fn parse(blob: &str) -> Doc {
        let mut d = Doc::new();
        let mut first = true;
        let mut v1 = false;
        for line in blob.split('\n') {
            if first {
                first = false;
                if line.trim() == "v1" {
                    v1 = true;
                    continue;
                }
            }
            if v1 {
                d.parse_v1_line(line);
            } else {
                d.parse_legacy_line(line);
            }
        }
        d
    }

    fn parse_v1_line(&mut self, line: &str) {
        let mut parts = line.split('\t');
        match parts.next() {
            Some("T") => {
                if let Some(t) = parts.next() {
                    let t = clean(t);
                    if !t.is_empty() {
                        self.todos.push(Item { text: t });
                    }
                }
            }
            Some("D") => {
                if let Some(t) = parts.next() {
                    let t = clean(t);
                    if !t.is_empty() {
                        self.done.push(Item { text: t });
                    }
                }
            }
            Some("M") => {
                let key = parts.next().unwrap_or("");
                let text = parts.next().unwrap_or("");
                let key = clean_key(key);
                let text = clean(text);
                if key.len() == 10 && !text.is_empty() {
                    self.memos.push(Memo { key, text });
                }
            }
            Some("P") => {
                let id = clean_id(parts.next().unwrap_or(""));
                let x = parts.next().unwrap_or("").trim().parse::<f32>().unwrap_or(0.0);
                let y = parts.next().unwrap_or("").trim().parse::<f32>().unwrap_or(0.0);
                if !id.is_empty() && x.is_finite() && y.is_finite() {
                    self.pushes_place(id, x, y);
                }
            }
            Some("S") => {
                if let Some(kv) = parts.next() {
                    if let Some(v) = kv.strip_prefix("font=") {
                        self.font = Font::parse(v);
                    } else if let Some(v) = kv.strip_prefix("bigclock=") {
                        self.big_clock = v.trim() == "1" || v.trim() == "true";
                    } else if let Some(v) = kv.strip_prefix("bigscale=") {
                        if let Ok(v) = v.trim().parse::<f32>() {
                            if v.is_finite() {
                                self.big_clock_scale = v.clamp(MIN_CLOCK_SCALE, MAX_CLOCK_SCALE);
                            }
                        }
                    }
                }
            }
            _ => {}
        }
    }

    /// v1.0.0 이전 형식("0할일", "1끝난일")도 읽는다.
    fn parse_legacy_line(&mut self, line: &str) {
        let line = line.trim_end_matches('\r');
        if line.is_empty() {
            return;
        }
        let (done, body) = match line.chars().next() {
            Some('1') => (true, &line[1..]),
            Some('0') => (false, &line[1..]),
            _ => (false, line),
        };
        let text = clean(body);
        if text.is_empty() {
            return;
        }
        if done {
            self.done.push(Item { text });
        } else {
            self.todos.push(Item { text });
        }
    }

    // ── 할 일 ────────────────────────────────────────────
    pub fn add_todo(&mut self, text: &str) -> Option<usize> {
        let t = clean(text);
        if t.is_empty() {
            return None;
        }
        self.todos.push(Item { text: t });
        Some(self.todos.len() - 1)
    }

    pub fn update_todo(&mut self, index: usize, text: &str) {
        if index >= self.todos.len() {
            return;
        }
        let t = clean(text);
        if t.is_empty() {
            self.todos.remove(index);
        } else {
            self.todos[index].text = t;
        }
    }

    pub fn remove_todo(&mut self, index: usize) {
        if index < self.todos.len() {
            self.todos.remove(index);
        }
    }

    pub fn complete(&mut self, index: usize) {
        if index < self.todos.len() {
            let t = self.todos.remove(index);
            self.done.insert(0, t);
        }
    }

    pub fn restore(&mut self, index: usize) {
        if index < self.done.len() {
            let t = self.done.remove(index);
            self.todos.push(t);
        }
    }

    pub fn remove_done(&mut self, index: usize) {
        if index < self.done.len() {
            self.done.remove(index);
        }
    }

    pub fn clear_done(&mut self) {
        self.done.clear();
    }

    /// 홈 2열 배치 — 한 줄에 둘씩 묶는다.
    pub fn rows(&self) -> Vec<(String, String)> {
        let mut out = Vec::new();
        let mut i = 0;
        while i < self.todos.len() {
            let left = self.todos[i].text.clone();
            let right = if i + 1 < self.todos.len() {
                self.todos[i + 1].text.clone()
            } else {
                String::new()
            };
            out.push((left, right));
            i += 2;
        }
        out
    }

    // ── 홈 요소의 자리 ───────────────────────────────────
    fn pushes_place(&mut self, id: String, x: f32, y: f32) {
        if let Some(p) = self.places.iter_mut().find(|p| p.id == id) {
            p.x = coord(x);
            p.y = coord(y);
        } else {
            self.places.push(Place {
                id,
                x: coord(x),
                y: coord(y),
            });
        }
    }

    /// 요소 하나를 정규화 좌표로 옮긴다. 화면 밖으로 완전히 나가지는 않게 막는다.
    pub fn place(&mut self, id: &str, x: f32, y: f32) {
        let id = clean_id(id);
        if id.is_empty() {
            return;
        }
        let x = if x.is_finite() { x.clamp(-0.5, 1.5) } else { 0.0 };
        let y = if y.is_finite() { y.clamp(-0.5, 1.5) } else { 0.0 };
        self.pushes_place(id, x, y);
    }

    /// 그 요소를 옮겨 둔 자리(정규화). 없으면 None — 기본 배치를 쓴다.
    pub fn placed(&self, id: &str) -> Option<(f32, f32)> {
        self.places.iter().find(|p| p.id == id).map(|p| (p.x, p.y))
    }

    /// 손으로 옮긴 자리를 모두 지우고 처음 배치로 돌린다.
    /// 원형 시계의 크기도 기본값(1.0)으로 돌아간다 — 자리와 크기는 한 가지 "배치"다.
    pub fn reset_layout(&mut self) {
        self.places.clear();
        self.big_clock_scale = 1.0;
    }

    /// 위쪽 큰 시계를 켜고 끈다. 켜져 있으면 true.
    pub fn toggle_big_clock(&mut self) -> bool {
        self.set_big_clock(!self.big_clock)
    }

    /// 위쪽 큰 시계를 켜거나 끈다 — 켜기는 이미 켜져 있어도 그대로다(v1.0.7).
    /// 켜져 있으면 true.
    pub fn set_big_clock(&mut self, on: bool) -> bool {
        self.big_clock = on;
        self.big_clock
    }

    /// 원형 시계의 크기 배율을 정한다 — 0.4~2.5 로 자르고, 실제로 저장된 값을 돌려준다.
    pub fn set_big_clock_scale(&mut self, scale: f32) -> f32 {
        self.big_clock_scale = if scale.is_finite() {
            scale.clamp(MIN_CLOCK_SCALE, MAX_CLOCK_SCALE)
        } else {
            1.0
        };
        self.big_clock_scale
    }

    // ── 달력 메모 ────────────────────────────────────────
    pub fn add_memo(&mut self, key: &str, text: &str) {
        let key = clean_key(key);
        let text = clean(text);
        if key.len() != 10 || text.is_empty() {
            return;
        }
        self.memos.push(Memo { key, text });
        self.memos.sort_by(|a, b| a.key.cmp(&b.key));
    }

    pub fn remove_memo(&mut self, key: &str, index: usize) {
        let key = clean_key(key);
        let mut seen = 0;
        let mut hit = None;
        for (i, m) in self.memos.iter().enumerate() {
            if m.key == key {
                if seen == index {
                    hit = Some(i);
                    break;
                }
                seen += 1;
            }
        }
        if let Some(i) = hit {
            self.memos.remove(i);
        }
    }

    pub fn memos_of(&self, key: &str) -> Vec<String> {
        let key = clean_key(key);
        self.memos
            .iter()
            .filter(|m| m.key == key)
            .map(|m| m.text.clone())
            .collect()
    }

    /// 그 달에 메모가 있는 날들.
    pub fn memo_days(&self, year: i32, month: u32) -> Vec<u32> {
        let prefix = format!("{:04}-{:02}-", year, month);
        let mut out: Vec<u32> = self
            .memos
            .iter()
            .filter(|m| m.key.starts_with(&prefix))
            .filter_map(|m| m.key[8..10].parse::<u32>().ok())
            .collect();
        out.sort_unstable();
        out.dedup();
        out
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn five_fonts_cycle() {
        let mut names = Vec::new();
        let mut f = Font::Gothic;
        for _ in 0..5 {
            names.push(f.name().to_string());
            f = f.next();
        }
        assert_eq!(names, vec!["gothic", "serif", "mono", "pen", "round"]);
        assert_eq!(f, Font::Gothic, "다섯을 다 돌면 처음으로 돌아온다");
        assert_eq!(Font::parse("mono"), Font::Mono);
        assert_eq!(Font::parse("손글씨"), Font::Pen);
        assert_eq!(Font::parse("처음보는값"), Font::Gothic);
        assert_eq!(Font::Mono.label(), "타자");
        assert_eq!(FONTS.len(), 5);
    }

    #[test]
    fn places_roundtrip() {
        let mut d = Doc::new();
        d.add_todo("회의");
        d.place("clock", 0.5, 0.25);
        d.place("t0", 0.1, 0.4);
        d.place("clock", 0.6, 0.3);
        assert_eq!(d.placed("clock"), Some((0.6, 0.3)));
        assert_eq!(d.places.len(), 2, "같은 id 는 한 번만 남는다");
        assert!(d.toggle_big_clock());
        let blob = d.dump();
        assert!(blob.contains("P\tclock\t0.6000\t0.3000"), "{}", blob);
        assert!(blob.contains("S\tbigclock=1"));
        let again = Doc::parse(&blob);
        assert_eq!(again.dump(), blob);
        assert_eq!(again.placed("t0"), Some((0.1, 0.4)));
        assert!(again.big_clock);
        let mut after = again;
        after.reset_layout();
        assert_eq!(after.placed("clock"), None);
        assert!(after.big_clock, "배치를 되돌려도 큰 시계 설정은 그대로다");
    }

    #[test]
    fn place_rejects_junk() {
        let mut d = Doc::new();
        d.place("", 0.5, 0.5);
        assert!(d.places.is_empty());
        d.place("clock", f32::NAN, f32::INFINITY);
        assert_eq!(d.placed("clock"), Some((0.0, 0.0)));
        d.place("clock", 9.0, -9.0);
        assert_eq!(d.placed("clock"), Some((1.5, -0.5)));
    }

    #[test]
    fn old_blob_without_places_still_parses() {
        let d = Doc::parse("v1\nT\t회의\nS\tfont=serif");
        assert_eq!(d.todos.len(), 1);
        assert_eq!(d.font, Font::Serif);
        assert!(d.places.is_empty());
        assert!(!d.big_clock);
        assert_eq!(d.big_clock_scale, 1.0, "크기를 안 적은 예전 문서는 1.0");
        assert_eq!(d.dump(), "v1\nT\t회의\nS\tfont=serif");
    }

    #[test]
    fn big_clock_scale_roundtrip_and_clamp() {
        let mut d = Doc::new();
        assert_eq!(d.big_clock_scale, 1.0, "처음엔 1.0");
        assert_eq!(d.set_big_clock_scale(1.6), 1.6);
        assert_eq!(d.set_big_clock_scale(0.1), MIN_CLOCK_SCALE, "너무 작으면 0.4");
        assert_eq!(d.set_big_clock_scale(9.0), MAX_CLOCK_SCALE, "너무 크면 2.5");
        assert_eq!(d.set_big_clock_scale(f32::NAN), 1.0, "숫자가 아니면 1.0");

        d.set_big_clock_scale(1.75);
        d.toggle_big_clock();
        let blob = d.dump();
        assert!(blob.contains("S\tbigscale=1.7500"), "{}", blob);
        let again = Doc::parse(&blob);
        assert!((again.big_clock_scale - 1.75).abs() < 0.0001);
        assert!(again.big_clock);
        assert_eq!(again.dump(), blob, "한 번 더 저장해도 같은 글자");

        // 예전 문서에 끼어든 이상한 값도 읽는다 — 범위를 벗어나면 자른다.
        assert_eq!(Doc::parse("v1\nS\tbigscale=7").big_clock_scale, MAX_CLOCK_SCALE);
        assert_eq!(Doc::parse("v1\nS\tbigscale=넓게").big_clock_scale, 1.0);
        assert_eq!(Doc::parse("v1\nS\tbigclock=1\nS\tbigscale=0.2500").big_clock_scale, MIN_CLOCK_SCALE);
    }

    #[test]
    fn reset_layout_restores_default_clock_size() {
        let mut d = Doc::new();
        d.place("bigclock", 0.2, 0.3);
        d.set_big_clock_scale(2.0);
        d.toggle_big_clock();
        d.reset_layout();
        assert_eq!(d.placed("bigclock"), None);
        assert_eq!(d.big_clock_scale, 1.0, "배치를 되돌리면 크기도 기본값");
        assert!(d.big_clock, "켜 둔 시계는 그대로다");
        assert!(!d.dump().contains("bigscale"), "{}", d.dump());
    }
}
