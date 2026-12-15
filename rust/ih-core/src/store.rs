//! 할 일·끝난 일·달력 메모·글꼴 설정을 담는 한 장의 문서.
//!
//! 저장 문자열 형식(v1):
//! ```text
//! v1
//! T	회의
//! D	보안 점검
//! M	2026-12-15	치과 3시
//! S	font=gothic
//! ```

pub const MAX_LEN: usize = 60;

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
}

impl Font {
    pub fn name(self) -> &'static str {
        match self {
            Font::Gothic => "gothic",
            Font::Serif => "serif",
        }
    }

    pub fn parse(s: &str) -> Font {
        match s.trim() {
            "serif" | "명조" => Font::Serif,
            _ => Font::Gothic,
        }
    }
}

#[derive(Clone, Debug)]
pub struct Doc {
    pub todos: Vec<Item>,
    pub done: Vec<Item>,
    pub memos: Vec<Memo>,
    pub font: Font,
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
        s.push_str("\nS\tfont=");
        s.push_str(self.font.name());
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
            Some("S") => {
                if let Some(kv) = parts.next() {
                    if let Some(v) = kv.strip_prefix("font=") {
                        self.font = Font::parse(v);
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
