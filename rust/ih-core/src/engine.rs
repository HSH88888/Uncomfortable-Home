//! 명령 하나를 받아 글자 하나로 답하는 엔진.
//!
//! Java 껍데기는 `call("todo.add\n회의")` 처럼 한 줄 명령만 보내고, 돌아온 글자를
//! 그대로 그린다. 상태(할 일·메모·글꼴·다이얼)는 모두 여기 있다.
//!
//! 명령은 첫 줄이 이름, 그다음 줄부터가 인자다.

use std::sync::Mutex;

use crate::fmt;
use crate::hangul;
use crate::store::{Doc, Font};
use crate::time;
use crate::VERSION;

struct State {
    doc: Doc,
    dial: String,
}

static STATE: Mutex<Option<State>> = Mutex::new(None);

fn with_state<F>(f: F) -> String
where
    F: FnOnce(&mut State) -> String,
{
    let mut guard = match STATE.lock() {
        Ok(g) => g,
        // 한 번 죽은 잠금이라도 내용은 살린다.
        Err(poisoned) => poisoned.into_inner(),
    };
    if guard.is_none() {
        *guard = Some(State {
            doc: Doc::new(),
            dial: String::new(),
        });
    }
    match guard.as_mut() {
        Some(st) => f(st),
        None => err("엔진을 열지 못했습니다"),
    }
}

fn err(msg: &str) -> String {
    format!("err\t{}", msg)
}

fn int_of(s: &str) -> Option<i64> {
    s.trim().parse::<i64>().ok()
}

fn usize_of(s: &str) -> Option<usize> {
    s.trim().parse::<usize>().ok()
}

/// 다이얼 표시 — 번호를 넣었으면 보기 좋게 나눈 모양.
fn dial_text(dial: &str) -> String {
    if dial.is_empty() {
        String::new()
    } else {
        fmt::format_number(dial)
    }
}

pub fn call(cmd: &str) -> String {
    let mut lines = cmd.split('\n');
    let op = lines.next().unwrap_or("").trim().to_string();
    let rest: Vec<&str> = lines.collect();
    let arg = |i: usize| -> &str { rest.get(i).copied().unwrap_or("") };
    let tail = |i: usize| -> String { rest.iter().skip(i).copied().collect::<Vec<_>>().join("\n") };

    match op.as_str() {
        "" => "ok".to_string(),

        // ── 문서 ─────────────────────────────────────────
        "load" => with_state(|st| {
            st.doc = Doc::parse(&tail(0));
            st.doc.dump()
        }),
        "dump" => with_state(|st| st.doc.dump()),

        // ── 할 일 ────────────────────────────────────────
        "home.rows" => with_state(|st| {
            st.doc
                .rows()
                .iter()
                .map(|(a, b)| format!("{}\t{}", a, b))
                .collect::<Vec<_>>()
                .join("\n")
        }),
        "todo.list" => with_state(|st| {
            st.doc
                .todos
                .iter()
                .map(|t| t.text.clone())
                .collect::<Vec<_>>()
                .join("\n")
        }),
        "done.list" => with_state(|st| {
            st.doc
                .done
                .iter()
                .map(|t| t.text.clone())
                .collect::<Vec<_>>()
                .join("\n")
        }),
        "todo.add" => with_state(|st| {
            match st.doc.add_todo(arg(0)) {
                Some(_) => st.doc.dump(),
                None => err("빈 할 일은 넣지 않습니다"),
            }
        }),
        "todo.update" => with_state(|st| {
            match usize_of(arg(0)) {
                Some(i) => st.doc.update_todo(i, arg(1)),
                None => return err("번호가 없습니다"),
            }
            st.doc.dump()
        }),
        "todo.complete" => with_state(|st| {
            if let Some(i) = usize_of(arg(0)) {
                st.doc.complete(i);
            }
            st.doc.dump()
        }),
        "todo.remove" => with_state(|st| {
            if let Some(i) = usize_of(arg(0)) {
                st.doc.remove_todo(i);
            }
            st.doc.dump()
        }),
        "todo.restore" => with_state(|st| {
            if let Some(i) = usize_of(arg(0)) {
                st.doc.restore(i);
            }
            st.doc.dump()
        }),
        "todo.removeDone" => with_state(|st| {
            if let Some(i) = usize_of(arg(0)) {
                st.doc.remove_done(i);
            }
            st.doc.dump()
        }),
        "todo.clearDone" => with_state(|st| {
            st.doc.clear_done();
            st.doc.dump()
        }),

        // ── 시계와 달력 ───────────────────────────────────
        "clock" => {
            let millis = int_of(arg(0)).unwrap_or(0);
            let tz = int_of(arg(1)).unwrap_or(0) as i32;
            let l = time::local_now(millis, tz);
            fmt::clock(l.weekday, l.hour, l.minute)
        }
        "clock.duration" => {
            let secs = int_of(arg(0)).unwrap_or(0).max(0) as u64;
            fmt::duration(secs)
        }
        "cal.month" => with_state(|st| {
            let year = int_of(arg(0)).unwrap_or(2026) as i32;
            let month = int_of(arg(1)).unwrap_or(1).clamp(1, 12) as u32;
            let millis = int_of(arg(2)).unwrap_or(0);
            let tz = int_of(arg(3)).unwrap_or(0) as i32;
            let now = time::local_now(millis, tz);
            let today = if now.year == year && now.month == month {
                now.day
            } else {
                0
            };
            let memo_days = st.doc.memo_days(year, month);
            let first = time::first_weekday(year, month);
            let days = time::days_in_month(year, month);

            let mut out = format!("H\t{} {}월\t{}", year, month, today);
            let mut cell: Vec<String> = Vec::new();
            for _ in 0..first {
                cell.push(String::new());
            }
            for d in 1..=days {
                if memo_days.contains(&d) {
                    cell.push(format!("{}*", d));
                } else {
                    cell.push(d.to_string());
                }
            }
            while cell.len() % 7 != 0 {
                cell.push(String::new());
            }
            for week in cell.chunks(7) {
                out.push('\n');
                out.push_str(&week.join("\t"));
            }
            out
        }),

        // ── 달력 메모 ─────────────────────────────────────
        "memo.list" => with_state(|st| st.doc.memos_of(arg(0)).join("\n")),
        "memo.add" => with_state(|st| {
            st.doc.add_memo(arg(0), arg(1));
            st.doc.dump()
        }),
        "memo.remove" => with_state(|st| {
            if let Some(i) = usize_of(arg(1)) {
                st.doc.remove_memo(arg(0), i);
            }
            st.doc.dump()
        }),

        // ── 앱 목록 ───────────────────────────────────────
        "apps" => fmt::format_apps(&tail(1), arg(0)),

        // ── 전화·문자 ─────────────────────────────────────
        "calls" => {
            let millis = int_of(arg(0)).unwrap_or(0);
            let tz = int_of(arg(1)).unwrap_or(0) as i32;
            fmt::format_calls(&tail(2), millis, tz)
        }
        "contacts" => fmt::format_contacts(&tail(0)),
        "sms.threads" => {
            let millis = int_of(arg(0)).unwrap_or(0);
            let tz = int_of(arg(1)).unwrap_or(0) as i32;
            fmt::format_threads(&tail(2), millis, tz)
        }
        "sms.messages" => {
            let millis = int_of(arg(0)).unwrap_or(0);
            let tz = int_of(arg(1)).unwrap_or(0) as i32;
            fmt::format_messages(&tail(2), millis, tz)
        }

        // ── 다이얼 ────────────────────────────────────────
        "dial.key" => with_state(|st| {
            let ch = arg(0).chars().next();
            if let Some(c) = ch {
                if (st.dial.len() < 20) && (c.is_ascii_digit() || c == '+' || c == '*' || c == '#')
                {
                    st.dial.push(c);
                }
            }
            dial_text(&st.dial)
        }),
        "dial.back" => with_state(|st| {
            st.dial.pop();
            dial_text(&st.dial)
        }),
        "dial.clear" => with_state(|st| {
            st.dial.clear();
            String::new()
        }),
        "dial.text" => with_state(|st| dial_text(&st.dial)),
        "dial.set" => with_state(|st| {
            st.dial = fmt::dial_chars(arg(0));
            dial_text(&st.dial)
        }),
        "dial.raw" => with_state(|st| st.dial.clone()),

        // ── 설정 ─────────────────────────────────────────
        "settings.font" => with_state(|st| st.doc.font.name().to_string()),
        "settings.toggleFont" => with_state(|st| {
            st.doc.font = match st.doc.font {
                Font::Gothic => Font::Serif,
                Font::Serif => Font::Gothic,
            };
            st.doc.font.name().to_string()
        }),

        // ── 그 밖 ────────────────────────────────────────
        "chosung" => hangul::chosung_string(arg(0)),
        "number" => fmt::format_number(arg(0)),
        "update.parse" => {
            let version = arg(0).trim().to_string();
            let code = int_of(arg(1)).unwrap_or(0);
            crate::json::update_message(&tail(2), &version, code)
        }
        "version" => format!("rust {}", VERSION),
        _ => err("모르는 명령입니다"),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    // 테스트는 한 프로세스 안에서 병렬로 돈다 — 엔진 상태는 하나뿐이라 차례로 세운다.
    static TEST_LOCK: Mutex<()> = Mutex::new(());

    fn guard() -> std::sync::MutexGuard<'static, ()> {
        match TEST_LOCK.lock() {
            Ok(g) => g,
            Err(p) => p.into_inner(),
        }
    }

    fn reset() {
        crate::engine::call("load\nv1");
    }

    #[test]
    fn add_complete_restore() {
        let _g = guard();
        reset();
        call("todo.add\n회의");
        call("todo.add\n보안");
        assert_eq!(call("todo.list"), "회의\n보안");
        assert_eq!(call("home.rows"), "회의\t보안");
        call("todo.complete\n0");
        assert_eq!(call("todo.list"), "보안");
        assert_eq!(call("done.list"), "회의");
        call("todo.restore\n0");
        assert_eq!(call("todo.list"), "보안\n회의");
        assert_eq!(call("done.list"), "");
    }

    #[test]
    fn store_roundtrip_through_dump() {
        let _g = guard();
        reset();
        call("todo.add\n  온도   확인  ");
        call("todo.add\n현관");
        call("todo.complete\n1");
        call("memo.add\n2026-12-15\n치과 3시");
        call("settings.toggleFont");
        let blob = call("dump");
        assert!(blob.starts_with("v1"));
        call("load\n");
        let again = call(&format!("load\n{}", blob));
        assert_eq!(again, blob);
        assert_eq!(call("todo.list"), "온도 확인");
        assert_eq!(call("done.list"), "현관");
        assert_eq!(call("memo.list\n2026-12-15"), "치과 3시");
        assert_eq!(call("settings.font"), "serif");
    }

    #[test]
    fn empty_todo_rejected() {
        let _g = guard();
        reset();
        assert!(call("todo.add\n   ").starts_with("err"));
        assert_eq!(call("todo.list"), "");
    }

    #[test]
    fn update_can_remove() {
        let _g = guard();
        reset();
        call("todo.add\n실적");
        call("todo.update\n0\n");
        assert_eq!(call("todo.list"), "");
        call("todo.add\n약속");
        call("todo.update\n0\n약속 3시");
        assert_eq!(call("todo.list"), "약속 3시");
    }

    #[test]
    fn clock_command() {
        let _g = guard();
        reset();
        // 1970-01-01 00:00 UTC = KST 09:00 목요일
        assert_eq!(call("clock\n0\n540"), "목 09:00");
        assert_eq!(call("clock.duration\n83"), "01:23");
    }

    #[test]
    fn calendar_grid() {
        let _g = guard();
        reset();
        call("memo.add\n2026-12-15\n치과");
        let out = call("cal.month\n2026\n12\n1766000000000\n540");
        let lines: Vec<&str> = out.split('\n').collect();
        assert_eq!(lines[0].split('\t').next(), Some("H"));
        assert!(lines[0].contains("2026 12월"));
        // 12월 1일은 화요일 → 첫 줄 앞 두 칸이 빈 칸
        let first_week: Vec<&str> = lines[1].split('\t').collect();
        assert_eq!(first_week.len(), 7);
        assert_eq!(first_week[0], "");
        assert_eq!(first_week[1], "");
        assert_eq!(first_week[2], "1");
        assert!(out.contains("15*"));
    }

    #[test]
    fn memo_remove() {
        let _g = guard();
        reset();
        call("memo.add\n2026-12-15\n하나");
        call("memo.add\n2026-12-15\n둘");
        assert_eq!(call("memo.list\n2026-12-15"), "하나\n둘");
        call("memo.remove\n2026-12-15\n0");
        assert_eq!(call("memo.list\n2026-12-15"), "둘");
    }

    #[test]
    fn dial_buffer() {
        let _g = guard();
        reset();
        call("dial.clear");
        for ch in ["0", "1", "0", "1", "2", "3", "4", "5", "6", "7", "8"] {
            call(&format!("dial.key\n{}", ch));
        }
        assert_eq!(call("dial.text"), "010-1234-5678");
        assert_eq!(call("dial.raw"), "01012345678");
        call("dial.back");
        assert_eq!(call("dial.raw"), "0101234567");
        call("dial.clear");
        assert_eq!(call("dial.raw"), "");
        assert_eq!(call("dial.text"), "");
    }

    #[test]
    fn dial_key_ignores_letters() {
        let _g = guard();
        reset();
        call("dial.clear");
        call("dial.key\na");
        assert_eq!(call("dial.raw"), "");
    }

    #[test]
    fn apps_and_search() {
        let _g = guard();
        let raw = "카카오톡\tcom.kakao.talk\n갤러리\tcom.a\n계산기\tcom.b";
        let out = call(&format!("apps\n\n{}", raw));
        assert!(out.starts_with("H\tㄱ\nI\t갤러리 · 계산기"));
        let out2 = call(&format!("apps\nㅋㅋㅇㅌ\n{}", raw));
        assert!(out2.contains("카카오톡"));
        assert!(!out2.contains("갤러리"));
    }

    #[test]
    fn dial_set_from_intent() {
        let _g = guard();
        call("dial.set\ntel:010-1234-5678");
        assert_eq!(call("dial.raw"), "01012345678");
        assert_eq!(call("dial.text"), "010-1234-5678");
    }

    #[test]
    fn update_parse_command() {
        let _g = guard();
        let json = r#"{"id":"inconvenient-home","latest_version":"1.0.2","version_code":3}"#;
        let out = call(&format!("update.parse\n1.0.0\n1\n{}", json));
        assert!(out.contains("새 버전이 있습니다"), "{}", out);
    }

    #[test]
    fn unknown_command() {
        assert!(call("bogus").starts_with("err"));
    }

    #[test]
    fn load_legacy_lines() {
        let _g = guard();
        let _ = reset();
        let out = call("load\n0회의\n1보안");
        assert!(out.starts_with("v1"));
        assert_eq!(call("todo.list"), "회의");
        assert_eq!(call("done.list"), "보안");
    }
}
