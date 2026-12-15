//! 글자로 바꾸는 규칙 — 시계, 전화번호, 통화·문자 목록, 앱 목록 문단.

use crate::hangul;
use crate::time;

/// "화 12:00".
pub fn clock(weekday: u32, hour: u32, minute: u32) -> String {
    let wd = time::WEEKDAY[(weekday % 7) as usize];
    format!("{} {:02}:{:02}", wd, hour.min(23), minute.min(59))
}

/// 큰 시계 아래 작은 날짜 — "12월 15일 화요일".
pub fn date_label(millis: i64, tz_minutes: i32) -> String {
    let l = time::local_now(millis, tz_minutes);
    format!(
        "{}월 {}일 {}요일",
        l.month,
        l.day,
        time::WEEKDAY[(l.weekday % 7) as usize]
    )
}

/// 통화 시간 "01:23", 한 시간이 넘으면 "1:02:03".
pub fn duration(seconds: u64) -> String {
    let h = seconds / 3600;
    let m = (seconds % 3600) / 60;
    let s = seconds % 60;
    if h > 0 {
        format!("{}:{:02}:{:02}", h, m, s)
    } else {
        format!("{:02}:{:02}", m, s)
    }
}

fn digits_of(raw: &str) -> String {
    raw.chars()
        .filter(|c| c.is_ascii_digit() || *c == '+' || *c == ',' || *c == ';')
        .map(|c| match c {
            ',' | ';' => ' ',
            other => other,
        })
        .collect()
}

fn chunk(s: &str, sizes: &[usize]) -> String {
    let chars: Vec<char> = s.chars().collect();
    let mut out = String::new();
    let mut i = 0;
    for (n, size) in sizes.iter().enumerate() {
        if i >= chars.len() {
            break;
        }
        if n > 0 && i > 0 {
            out.push('-');
        }
        let end = (i + size).min(chars.len());
        out.extend(&chars[i..end]);
        i = end;
    }
    if i < chars.len() {
        out.extend(&chars[i..]);
    }
    out
}

/// 번호를 보기 좋게 나눈다 — 010-1234-5678, 02-1234-5678, 1588-1234.
pub fn format_number(raw: &str) -> String {
    let s = digits_of(raw);
    let s = s.trim();
    if s.is_empty() {
        return String::new();
    }
    let plus = s.starts_with('+');
    let body = if plus { &s[1..] } else { s };
    let len = body.chars().count();
    if len == 0 {
        return String::new();
    }
    let formatted = if len <= 3 {
        body.to_string()
    } else if body.starts_with("02") {
        if len >= 10 {
            chunk(body, &[2, 4, 4])
        } else if len == 9 {
            chunk(body, &[2, 3, 4])
        } else {
            chunk(body, &[2, 3, 3])
        }
    } else if (body.starts_with("15") || body.starts_with("16") || body.starts_with("18"))
        && len == 8
    {
        chunk(body, &[4, 4])
    } else if len >= 12 {
        chunk(body, &[len - 8, 4, 4])
    } else if len == 11 {
        chunk(body, &[3, 4, 4])
    } else if len == 10 {
        chunk(body, &[3, 3, 4])
    } else if len == 8 {
        chunk(body, &[4, 4])
    } else if len == 7 {
        chunk(body, &[3, 4])
    } else {
        chunk(body, &[3, 3, 4])
    };
    if plus {
        format!("+{}", formatted)
    } else {
        formatted
    }
}

/// 다이얼에 남길 숫자만 — '+', '#', '*' 는 살린다.
pub fn dial_chars(raw: &str) -> String {
    raw.chars()
        .filter(|c| c.is_ascii_digit() || *c == '+' || *c == '*' || *c == '#')
        .collect()
}

fn ampm(hour: u32, minute: u32) -> String {
    let h12 = match hour % 12 {
        0 => 12,
        h => h,
    };
    let mut s = String::new();
    s.push_str(if hour < 12 { "오전 " } else { "오후 " });
    s.push_str(&format!("{}:{:02}", h12, minute));
    s
}

fn same_day(a: time::Local, b: time::Local) -> bool {
    a.year == b.year && a.month == b.month && a.day == b.day
}

/// 통화·문자 시각 — 오늘이면 "오후 2:32", 올해면 "12/14", 아니면 "2025.12.14".
pub fn time_label(millis: i64, now_millis: i64, tz_minutes: i32) -> String {
    let t = time::local_now(millis, tz_minutes);
    let n = time::local_now(now_millis, tz_minutes);
    if same_day(t, n) {
        ampm(t.hour, t.minute)
    } else if t.year == n.year {
        format!("{}/{}", t.month, t.day)
    } else {
        format!("{}.{}.{}", t.year, t.month, t.day)
    }
}

fn dir_label(kind: i64) -> &'static str {
    match kind {
        1 => "수신",
        2 => "발신",
        3 => "부재중",
        4 => "음성사서함",
        5 => "거절",
        6 => "차단",
        _ => "수신",
    }
}

fn field<'a>(parts: &mut std::str::Split<'a, char>) -> &'a str {
    parts.next().unwrap_or("")
}

/// 최근 통화 원본("종류\t이름\t번호\t시각") → "수신\t010-... \t오후 2:32\t010..."
pub fn format_calls(raw: &str, now_millis: i64, tz_minutes: i32) -> String {
    struct Row {
        dir: String,
        label: String,
        when: String,
        millis: i64,
        number: String,
    }
    let mut rows: Vec<Row> = Vec::new();
    for line in raw.split('\n') {
        if line.trim().is_empty() {
            continue;
        }
        let mut p = line.split('\t');
        let kind: i64 = field(&mut p).trim().parse().unwrap_or(1);
        let name = field(&mut p).trim().to_string();
        let number = field(&mut p).trim().to_string();
        let millis: i64 = field(&mut p).trim().parse().unwrap_or(0);
        let label = if name.is_empty() {
            let f = format_number(&number);
            if f.is_empty() { number.clone() } else { f }
        } else {
            name
        };
        if label.is_empty() {
            continue;
        }
        rows.push(Row {
            dir: dir_label(kind).to_string(),
            label,
            when: time_label(millis, now_millis, tz_minutes),
            millis,
            number: dial_chars(&number),
        });
    }
    rows.sort_by(|a, b| b.millis.cmp(&a.millis));
    let mut out = String::new();
    for (i, r) in rows.iter().enumerate() {
        if i > 0 {
            out.push('\n');
        }
        out.push_str(&format!("{}\t{}\t{}\t{}", r.dir, r.label, r.when, r.number));
    }
    out
}

/// 연락처 원본("이름\t번호") → "이름\t010-...\t010..."
pub fn format_contacts(raw: &str) -> String {
    let mut rows: Vec<(String, String, String)> = Vec::new();
    for line in raw.split('\n') {
        if line.trim().is_empty() {
            continue;
        }
        let mut p = line.split('\t');
        let name = field(&mut p).trim().to_string();
        let number = field(&mut p).trim().to_string();
        if name.is_empty() && number.is_empty() {
            continue;
        }
        let shown = if name.is_empty() {
            format_number(&number)
        } else {
            name.clone()
        };
        let key = dial_chars(&number);
        if rows.iter().any(|(n, k, _)| *n == shown && *k == key) {
            continue;
        }
        rows.push((shown, key, format_number(&number)));
    }
    rows.sort_by(|a, b| hangul::cmp_ko(&a.0, &b.0));
    rows.iter()
        .map(|(name, key, shown)| format!("{}\t{}\t{}", name, shown, key))
        .collect::<Vec<_>>()
        .join("\n")
}

/// 문자 대화 원본("대화id\t번호\t미리보기\t시각\t종류") → "수신\t010-...\t12/14\t010..."
pub fn format_threads(raw: &str, now_millis: i64, tz_minutes: i32) -> String {
    struct Row {
        dir: String,
        label: String,
        when: String,
        millis: i64,
        address: String,
        thread: String,
    }
    let mut rows: Vec<Row> = Vec::new();
    for line in raw.split('\n') {
        if line.trim().is_empty() {
            continue;
        }
        let mut p = line.split('\t');
        let thread = field(&mut p).trim().to_string();
        let address = field(&mut p).trim().to_string();
        let _snippet = field(&mut p);
        let millis: i64 = field(&mut p).trim().parse().unwrap_or(0);
        let kind: i64 = field(&mut p).trim().parse().unwrap_or(1);
        if address.is_empty() {
            continue;
        }
        if let Some(existing) = rows.iter_mut().find(|r| r.address == address) {
            if millis > existing.millis {
                existing.millis = millis;
                existing.dir = dir_label(kind).to_string();
                existing.when = time_label(millis, now_millis, tz_minutes);
                existing.thread = thread;
            }
            continue;
        }
        rows.push(Row {
            dir: dir_label(kind).to_string(),
            label: {
                let f = format_number(&address);
                if f.is_empty() { address.clone() } else { f }
            },
            when: time_label(millis, now_millis, tz_minutes),
            millis,
            address: address.clone(),
            thread,
        });
    }
    rows.sort_by(|a, b| b.millis.cmp(&a.millis));
    rows.iter()
        .map(|r| {
            format!(
                "{}\t{}\t{}\t{}\t{}",
                r.dir, r.label, r.when, dial_chars(&r.address), r.thread
            )
        })
        .collect::<Vec<_>>()
        .join("\n")
}

/// 문자 한 줄 원본("종류\t시각\t본문") → "수신\t오후 2:32\t본문"
pub fn format_messages(raw: &str, now_millis: i64, tz_minutes: i32) -> String {
    let mut out = String::new();
    for line in raw.split('\n') {
        if line.trim().is_empty() {
            continue;
        }
        let mut p = line.split('\t');
        let kind: i64 = field(&mut p).trim().parse().unwrap_or(1);
        let millis: i64 = field(&mut p).trim().parse().unwrap_or(0);
        let body = p.next().unwrap_or("").replace('\t', " ");
        if !out.is_empty() {
            out.push('\n');
        }
        out.push_str(&format!(
            "{}\t{}\t{}",
            dir_label(kind),
            time_label(millis, now_millis, tz_minutes),
            body
        ));
    }
    out
}

/// 앱 목록 원본("이름\t구성요소") → 머리글과 문단 줄.
///
/// ```text
/// H	ㄱ
/// I	갤러리 · 계산기 · 구글
/// ```
pub fn format_apps(raw: &str, query: &str) -> String {
    let mut names: Vec<String> = Vec::new();
    for line in raw.split('\n') {
        if line.trim().is_empty() {
            continue;
        }
        let name = line.split('\t').next().unwrap_or("").trim();
        if name.is_empty() {
            continue;
        }
        if !hangul::matches(name, query) {
            continue;
        }
        if !names.iter().any(|n| n == name) {
            names.push(name.to_string());
        }
    }
    names.sort_by(|a, b| hangul::cmp_ko(a, b));

    let mut out = String::new();
    let mut current = String::new();
    for name in &names {
        let group = hangul::group_of(name);
        if group != current {
            if !out.is_empty() {
                out.push('\n');
            }
            out.push_str(&format!("H\t{}", group));
            current = group;
            out.push_str(&format!("\nI\t{}", name));
        } else {
            out.push_str(" · ");
            out.push_str(name);
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn clock_text() {
        assert_eq!(clock(2, 12, 0), "화 12:00");
        assert_eq!(clock(0, 9, 5), "일 09:05");
        assert_eq!(clock(9, 23, 59), "화 23:59");
    }

    #[test]
    fn duration_text() {
        assert_eq!(duration(0), "00:00");
        assert_eq!(duration(83), "01:23");
        assert_eq!(duration(3723), "1:02:03");
    }

    #[test]
    fn date_label_text() {
        // 2026-12-15 12:04:45 KST
        assert_eq!(date_label(1_797_303_885_000, 540), "12월 15일 화요일");
        // 1970-01-01 09:00 KST
        assert_eq!(date_label(0, 540), "1월 1일 목요일");
    }

    #[test]
    fn numbers() {
        assert_eq!(format_number("01012345678"), "010-1234-5678");
        assert_eq!(format_number("0212345678"), "02-1234-5678");
        assert_eq!(format_number("021234567"), "02-123-4567");
        assert_eq!(format_number("15881234"), "1588-1234");
        assert_eq!(format_number("010-1234-5678"), "010-1234-5678");
        assert_eq!(format_number(""), "");
        assert_eq!(format_number("112"), "112");
        assert_eq!(format_number("+821012345678"), "+8210-1234-5678");
        assert_eq!(format_number("+821023456789"), "+8210-2345-6789");
    }

    #[test]
    fn dial_buffer_chars() {
        assert_eq!(dial_chars("010-1234-5678"), "01012345678");
        assert_eq!(dial_chars("+82 10*#"), "+8210*#");
    }

    #[test]
    fn call_rows() {
        let now = 1_766_000_000_000i64;
        let raw = "1\t엄마\t01012345678\t1766000000000\n2\t\t0212345678\t1765900000000";
        let out = format_calls(raw, now, 540);
        let lines: Vec<&str> = out.split('\n').collect();
        assert_eq!(lines.len(), 2);
        assert!(lines[0].starts_with("수신\t엄마\t"));
        assert!(lines[0].ends_with("\t01012345678"));
        assert!(lines[1].starts_with("발신\t02-1234-5678\t"));
    }

    #[test]
    fn contacts_sorted_and_deduped() {
        let raw = "하나\t01033334444\n가나\t01011112222\n가나\t01011112222";
        let out = format_contacts(raw);
        let lines: Vec<&str> = out.split('\n').collect();
        assert_eq!(lines.len(), 2);
        assert!(lines[0].starts_with("가나\t010-1111-2222"));
        assert!(lines[1].starts_with("하나\t"));
    }

    #[test]
    fn app_paragraphs() {
        let raw = "갤러리\tcom.a\n계산기\tcom.b\n카카오톡\tcom.kakao.talk\n구글\tcom.c";
        let out = format_apps(raw, "");
        assert!(out.starts_with("H\tㄱ\nI\t갤러리 · 계산기"));
        assert!(out.contains("H\tㅋ\nI\t카카오톡"));
        // 검색
        let hit = format_apps(raw, "ㅋㅋㅇㅌ");
        assert!(hit.contains("카카오톡"));
        assert!(!hit.contains("갤러리"));
    }

    #[test]
    fn messages() {
        let now = 1_766_000_000_000i64;
        let raw = "1\t1766000000000\t안녕\n2\t1766000060000\t응";
        let out = format_messages(raw, now, 540);
        let lines: Vec<&str> = out.split('\n').collect();
        assert_eq!(lines.len(), 2);
        assert!(lines[0].starts_with("수신\t"));
        assert!(lines[0].ends_with("\t안녕"));
    }

    #[test]
    fn time_labels() {
        let now = 0i64; // 1970-01-01 09:00 KST
        assert_eq!(time_label(0, now, 540), "오전 9:00");
        // 다른 날, 같은 해
        let later = 100 * 86_400_000i64; // 1970-04-11 09:00 KST
        assert_eq!(time_label(later - 86_400_000, later, 540), "4/10");
        // 다른 해
        let now2026 = 1_766_000_000_000i64;
        let old = now2026 - 400i64 * 86_400_000;
        assert!(time_label(old, now2026, 540).contains('.'));
    }

    #[test]
    fn shortcode_and_text_address() {
        // 문자 발신자가 숫자가 아닌 이름일 수도 있다 (예: 1588-1234, KT).
        let raw = "1\tKT\t광고\t1766000000000\t1";
        let out = format_threads(raw, 1766000000000, 540);
        assert!(out.contains("수신\tKT\t"), "{}", out);

        let calls = "1\t\t1588-1234\t1766000000000";
        assert!(format_calls(calls, 1766000000000, 540).starts_with("수신\t1588-1234"));
    }

}
