//! 명령 하나를 받아 글자 하나로 답하는 엔진.
//!
//! Java 껍데기는 `call("todo.add\n회의")` 처럼 한 줄 명령만 보내고, 돌아온 글자를
//! 그대로 그린다. 상태(할 일·메모·글꼴·다이얼)는 모두 여기 있다.
//!
//! 명령은 첫 줄이 이름, 그다음 줄부터가 인자다.

use std::sync::Mutex;

use crate::fmt;
use crate::hangul;
use crate::layout;
use crate::store::Doc;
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

fn float_of(s: &str) -> Option<f32> {
    let v = s.trim().parse::<f32>().ok()?;
    if v.is_finite() {
        Some(v)
    } else {
        None
    }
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

        // ── 홈 화면의 자리 ──────────────────────────────
        // home.layout\n<w>\n<h>\n<density>\n<sp>\n<millis>\n<tz>
        "home.layout" => with_state(|st| {
            let dims = layout::Dims {
                w: float_of(arg(0)).unwrap_or(1080.0),
                h: float_of(arg(1)).unwrap_or(2340.0),
                density: float_of(arg(2)).unwrap_or(2.75),
                sp: float_of(arg(3)).unwrap_or(2.75),
            };
            let millis = int_of(arg(4)).unwrap_or(0);
            let tz = int_of(arg(5)).unwrap_or(0) as i32;
            let l = time::local_now(millis, tz);
            let clock = fmt::clock(l.weekday, l.hour, l.minute);
            let date = fmt::date_label(millis, tz);
            layout::home(&st.doc, dims, &clock, &date)
                .iter()
                .map(|e| e.line(dims.w, dims.h))
                .collect::<Vec<_>>()
                .join("\n")
        }),
        // home.move\n<id>\n<x>\n<y> — 정규화 좌표
        "home.move" => with_state(|st| {
            let id = arg(0);
            if id.trim().is_empty() {
                return err("옮길 요소가 없습니다");
            }
            st.doc.place(id, float_of(arg(1)).unwrap_or(0.0), float_of(arg(2)).unwrap_or(0.0));
            st.doc.dump()
        }),
        "home.resetLayout" => with_state(|st| {
            st.doc.reset_layout();
            st.doc.dump()
        }),
        "home.toggleBigClock" => with_state(|st| {
            if st.doc.toggle_big_clock() {
                "1".to_string()
            } else {
                "0".to_string()
            }
        }),
        // home.setBigClock\n<0|1> — 원형 시계를 켜거나 끈다. 켜기(1)는 이미 켜져 있어도 그대로다.
        // 시간(`화 16:42`)을 짧게 누르면 켜기만 하고, 끄기는 시계를 휴지통에 버릴 때만(v1.0.7).
        "home.setBigClock" => with_state(|st| {
            let on = match arg(0).trim() {
                "1" | "true" | "on" => true,
                "0" | "false" | "off" | "" => false,
                other => return err(&format!("켜기·끄기는 1 아니면 0 입니다: {}", other)),
            };
            if st.doc.set_big_clock(on) {
                "1".to_string()
            } else {
                "0".to_string()
            }
        }),
        // home.scaleClock\n<scale> — 원형 시계의 크기 배율(0.4~2.5). 자른 뒤의 값을 돌려준다.
        "home.scaleClock" => with_state(|st| {
            let s = st.doc.set_big_clock_scale(float_of(arg(0)).unwrap_or(1.0));
            format!("{:.4}", s)
        }),
        "home.clockScale" => with_state(|st| format!("{:.4}", st.doc.big_clock_scale)),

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
        "settings.fontLabel" => with_state(|st| st.doc.font.label().to_string()),
        "settings.toggleFont" => with_state(|st| {
            st.doc.font = st.doc.font.next();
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
        // 첫 줄은 `state\t… \tversion\t… \tapk_url\t…`, 그 아래가 사람이 읽을 문장.
        "update.info" => {
            let version = arg(0).trim().to_string();
            let code = int_of(arg(1)).unwrap_or(0);
            let info = crate::json::update_info(&tail(2), &version, code);
            format!("{}\n{}", info.head(), info.message)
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
    fn update_info_command() {
        let _g = guard();
        let json = "{\"apps\":[{\"id\":\"inconvenient-home\",\"latest_version\":\"1.0.2\",\n\
                    \"version_code\":3,\"apk_url\":\"https://example.com/ih.apk\"}]}";
        let out = call(&format!("update.info\n1.0.1\n2\n{}", json));
        let mut lines = out.split('\n');
        assert_eq!(
            lines.next(),
            Some("state\tnew\tversion\t1.0.2\tapk_url\thttps://example.com/ih.apk"),
            "{}",
            out
        );
        assert!(out.contains("지금 v1.0.1"), "{}", out);
    }

    #[test]
    fn update_info_command_when_current() {
        let _g = guard();
        let json = r#"{"id":"inconvenient-home","latest_version":"1.0.2","version_code":3}"#;
        let out = call(&format!("update.info\n1.0.2\n3\n{}", json));
        assert!(out.starts_with("state\tsame\tversion\t1.0.2\tapk_url\t"), "{}", out);
    }

    #[test]
    fn unknown_command() {
        assert!(call("bogus").starts_with("err"));
    }

    fn elem_line(out: &str, id: &str) -> String {
        out.split('\n')
            .find(|l| l.starts_with(&format!("{}\t", id)))
            .unwrap_or_else(|| panic!("{} 가 없다: {}", id, out))
            .to_string()
    }

    fn field(line: &str, i: usize) -> String {
        line.split('\t').nth(i).unwrap_or("").to_string()
    }

    #[test]
    fn home_layout_command() {
        let _g = guard();
        reset();
        call("todo.add\n회의");
        call("todo.add\n보안");
        let out = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        assert!(!out.starts_with("err"));
        // 할 일 2 + 추가 1 + 선 3 + 시계 1 + 달력/마이크/완료 3 + 하단 4
        assert_eq!(out.split('\n').count(), 14, "{}", out);
        let clock = elem_line(&out, "clock");
        assert_eq!(field(&clock, 1), "text");
        assert_eq!(field(&clock, 7), "c");
        assert!(field(&clock, 10).starts_with('화'), "{}", clock); // 2026-12-15 화
        assert!(clock.contains("화 12:04") || clock.contains("화 12:0"), "{}", clock);
        let t0 = elem_line(&out, "t0");
        assert_eq!(field(&t0, 10), "회의");
        assert!((field(&t0, 2).parse::<f32>().unwrap() - 49.5 / 1080.0).abs() < 0.0001);
        assert!(out.lines().all(|l| l.split('\t').count() == 12));
        // 큰 시계는 꺼져 있다
        assert!(!out.contains("bigclock"));
    }

    #[test]
    fn home_move_and_reset() {
        let _g = guard();
        reset();
        call("todo.add\n회의");
        let blob = call("home.move\nclock\n0.1000\n0.2000");
        assert!(blob.contains("P\tclock\t0.1000\t0.2000"), "{}", blob);
        let out = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        let clock = elem_line(&out, "clock");
        assert!((field(&clock, 2).parse::<f32>().unwrap() - 0.1).abs() < 0.001, "{}", clock);
        assert!((field(&clock, 3).parse::<f32>().unwrap() - 0.2).abs() < 0.001, "{}", clock);

        // 저장했다 다시 읽어도 자리가 남는다
        let again = call(&format!("load\n{}", call("dump")));
        assert!(again.contains("P\tclock\t0.1000\t0.2000"));

        let reset_blob = call("home.resetLayout");
        assert!(!reset_blob.contains("P\t"), "{}", reset_blob);
        let out2 = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        let clock2 = elem_line(&out2, "clock");
        assert!((field(&clock2, 3).parse::<f32>().unwrap() - 0.63).abs() < 0.001, "{}", clock2);
    }

    #[test]
    fn home_move_rejects_unknown_element() {
        let _g = guard();
        reset();
        assert!(call("home.move\n\n0.1\n0.2").starts_with("err"));
    }

    #[test]
    fn home_big_clock_toggle() {
        let _g = guard();
        reset();
        assert_eq!(call("home.toggleBigClock"), "1");
        let out = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        let big = elem_line(&out, "bigclock");
        assert_eq!(field(&big, 1), "bigclock");
        assert_eq!(field(&big, 10), "12:04");
        assert!(field(&big, 11).contains("12월 15일"), "{}", big);
        assert_eq!(call("home.toggleBigClock"), "0");
        let out2 = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        assert!(!out2.contains("bigclock"));
        // 저장된 것도 다시 읽힌다
        call("home.toggleBigClock");
        let blob = call("dump");
        assert!(blob.contains("S\tbigclock=1"), "{}", blob);
    }

    #[test]
    fn home_set_big_clock_only_turns_on_or_off() {
        let _g = guard();
        reset();
        // 켜기는 이미 켜져 있어도 그대로다 — 시간 글자를 두 번 눌러도 시계가 사라지지 않는다.
        assert_eq!(call("home.setBigClock\n1"), "1");
        assert_eq!(call("home.setBigClock\n1"), "1");
        let out = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        assert!(out.contains("bigclock"), "{}", out);
        // 끄기는 휴지통에 버린 경우 — 꺼진 뒤 또 꺼도 그대로다.
        assert_eq!(call("home.setBigClock\n0"), "0");
        assert_eq!(call("home.setBigClock\n0"), "0");
        let out2 = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        assert!(!out2.contains("bigclock"));
        // 저장되는 것도 toggle 과 같다.
        call("home.setBigClock\n1");
        assert!(call("dump").contains("S\tbigclock=1"));
        call("home.setBigClock\n0");
        assert!(!call("dump").contains("S\tbigclock=1"));
        // 1·0·true·false·on·off 만 받는다.
        assert!(call("home.setBigClock\n예").starts_with("err"));
        assert_eq!(call("home.setBigClock\ntrue"), "1");
        assert_eq!(call("home.setBigClock\noff"), "0");
    }

    #[test]
    fn home_big_clock_scale_command() {
        let _g = guard();
        reset();
        call("home.toggleBigClock");
        assert_eq!(call("home.clockScale"), "1.0000", "처음엔 1.0");
        assert_eq!(call("home.scaleClock\n1.5000"), "1.5000");
        assert_eq!(call("home.clockScale"), "1.5000");
        // 범위를 벗어나면 자른 값을 돌려준다.
        assert_eq!(call("home.scaleClock\n5"), "2.5000");
        assert_eq!(call("home.scaleClock\n0.1"), "0.4000");
        assert_eq!(call("home.scaleClock\n넓게"), "1.0000", "숫자가 아니면 1.0");

        call("home.scaleClock\n1.5000");
        let out = call("home.layout\n1080\n2340\n2.75\n2.75\n1797303885000\n540");
        let big = elem_line(&out, "bigclock");
        assert!((field(&big, 4).parse::<f32>().unwrap() - (170.0 * 1.5 * 2.75) / 1080.0).abs() < 0.001,
                "{}", big);
        assert!((field(&big, 8).parse::<f32>().unwrap() - 170.0 * 2.75 * 1.5).abs() < 0.01,
                "{}", big);

        // 저장했다 다시 읽어도 크기가 남는다.
        let blob = call("dump");
        assert!(blob.contains("S\tbigscale=1.5000"), "{}", blob);
        let again = call(&format!("load\n{}", blob));
        assert!(again.contains("S\tbigscale=1.5000"), "{}", again);
        assert_eq!(call("home.clockScale"), "1.5000");

        // 배치를 되돌리면 크기도 1.0 으로 돌아간다.
        let reset_blob = call("home.resetLayout");
        assert!(!reset_blob.contains("bigscale"), "{}", reset_blob);
        assert_eq!(call("home.clockScale"), "1.0000");
    }

    #[test]
    fn fonts_cycle_through_five() {
        let _g = guard();
        reset();
        let mut seen = vec![call("settings.font")];
        for _ in 0..4 {
            seen.push(call("settings.toggleFont"));
        }
        assert_eq!(seen, vec!["gothic", "serif", "mono", "pen", "round"]);
        assert_eq!(call("settings.toggleFont"), "gothic", "다시 처음으로");
        assert_eq!(call("settings.fontLabel"), "고딕");
        call("settings.toggleFont");
        assert_eq!(call("settings.fontLabel"), "명조");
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
