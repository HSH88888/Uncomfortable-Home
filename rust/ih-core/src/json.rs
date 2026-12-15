//! updates.json 에서 이 앱 항목만 집어 읽는 최소한의 JSON 탐색.
//!
//! 라이브러리를 넣지 않으려고 글자를 훑는다 — 키 순서가 달라도 찾아낸다.

fn chars_of(s: &str) -> Vec<char> {
    s.chars().collect()
}

fn index_of(hay: &[char], needle: &[char], from: usize) -> Option<usize> {
    if needle.is_empty() || hay.len() < needle.len() {
        return None;
    }
    let mut i = from;
    while i + needle.len() <= hay.len() {
        if hay[i..i + needle.len()] == *needle {
            return Some(i);
        }
        i += 1;
    }
    None
}

fn find_value(block: &str, key: &str) -> String {
    let hay = chars_of(block);
    let needle = chars_of(&format!("\"{}\"", key));
    let mut i = match index_of(&hay, &needle, 0) {
        Some(p) => p + needle.len(),
        None => return String::new(),
    };
    while i < hay.len() && hay[i] != ':' {
        i += 1;
    }
    i += 1;
    while i < hay.len() && hay[i].is_whitespace() {
        i += 1;
    }
    let mut out = String::new();
    if i < hay.len() && hay[i] == '"' {
        i += 1;
        while i < hay.len() {
            let c = hay[i];
            if c == '\\' && i + 1 < hay.len() {
                out.push(hay[i + 1]);
                i += 2;
                continue;
            }
            if c == '"' {
                break;
            }
            out.push(c);
            i += 1;
        }
    } else {
        while i < hay.len() && hay[i] != ',' && hay[i] != '}' && hay[i] != ']' && hay[i] != '\n' {
            out.push(hay[i]);
            i += 1;
        }
    }
    out.trim().to_string()
}

/// `"id": "<id>"` 항목의 조각을 잘라 낸다.
fn block_of<'a>(json: &'a str, id: &str) -> Option<&'a str> {
    let key = format!("\"{}\"", id);
    let at = json.find(&key)?;
    let rest = &json[at..];
    let end = rest[1..]
        .find("\"id\"")
        .map(|p| p + 1)
        .unwrap_or(rest.len());
    Some(&rest[..end])
}

/// 목록과 견주어 내린 결론 — 화면(Java)이 [다운로드] 버튼을 달지 말지 이걸로 정한다.
#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum State {
    /// 목록의 version_code 가 지금 앱보다 크다.
    New,
    /// 지금이 목록과 같거나 더 새롭다.
    Same,
    /// 목록에 이 앱 항목이 없다.
    Missing,
    /// 항목은 있는데 latest_version 이 비었다.
    NoVersion,
}

impl State {
    /// 명령 답 첫 줄에 실리는 낱말.
    pub fn key(self) -> &'static str {
        match self {
            State::New => "new",
            State::Same => "same",
            State::Missing => "missing",
            State::NoVersion => "noversion",
        }
    }
}

/// update-list 에서 이 앱에 대해 알아낸 것 전부.
pub struct UpdateInfo {
    pub state: State,
    pub version: String,
    pub notes: String,
    pub apk_url: String,
    /// 사람이 읽을 문장 — 내려받기 주소는 빼 둔다(화면의 [다운로드] 가 맡는다).
    pub message: String,
}

impl UpdateInfo {
    /// 명령 답의 첫 줄 — `state\tnew\tversion\t1.0.2\tapk_url\thttps://…`.
    pub fn head(&self) -> String {
        format!(
            "state\t{}\tversion\t{}\tapk_url\t{}",
            self.state.key(),
            self.version,
            self.apk_url
        )
    }
}

/// 지금 버전과 목록을 견딘다 — 판단은 여기서만 한다.
pub fn update_info(json: &str, current_version: &str, current_code: i64) -> UpdateInfo {
    let mut info = UpdateInfo {
        state: State::Missing,
        version: String::new(),
        notes: String::new(),
        apk_url: String::new(),
        message: String::new(),
    };

    let block = match block_of(json, crate::UPDATE_ID) {
        Some(b) => b,
        None => {
            info.message = format!(
                "아직 update-list 에 등록되지 않았습니다.\n지금 버전 v{} 입니다.",
                current_version
            );
            return info;
        }
    };

    info.version = find_value(block, "latest_version");
    info.notes = find_value(block, "notes");
    info.apk_url = find_value(block, "apk_url");

    if info.version.is_empty() {
        info.state = State::NoVersion;
        info.message = format!(
            "등록은 되어 있지만 버전 정보가 없습니다.\n지금 v{}",
            current_version
        );
        return info;
    }

    let code = find_value(block, "version_code");
    let latest: i64 = code.trim().parse().unwrap_or(0);
    info.state = if latest > current_code {
        State::New
    } else {
        State::Same
    };

    let mut out = String::new();
    out.push_str(&format!("지금 v{}\n", current_version));
    out.push_str(&format!("목록 최신 v{}\n", info.version));
    if info.state == State::New {
        out.push_str("\n새 버전이 있습니다.");
    } else {
        out.push_str("\n지금이 가장 새 버전입니다.");
    }
    if !info.notes.is_empty() {
        out.push_str("\n\n");
        out.push_str(&info.notes);
    }
    info.message = out;
    info
}

/// `update.parse` 의 답 — 사람이 읽을 문장 뒤에 내려받기 주소를 붙인다.
pub fn update_message(json: &str, current_version: &str, current_code: i64) -> String {
    let info = update_info(json, current_version, current_code);
    let mut out = info.message;
    if !info.apk_url.is_empty() {
        out.push_str("\n\n");
        out.push_str(&info.apk_url);
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    const JSON: &str = r#"{"apps":[{"id":"mdir","latest_version":"1.0.33","version_code":34},
        {"id":"inconvenient-home","latest_version":"1.0.1","version_code":2,
         "notes":"첫 수정","apk_url":"https://example.com/a.apk"}]}"#;

    #[test]
    fn newer_version() {
        let m = update_message(JSON, "1.0.0", 1);
        assert!(m.contains("지금 v1.0.0"), "{}", m);
        assert!(m.contains("목록 최신 v1.0.1"), "{}", m);
        assert!(m.contains("새 버전이 있습니다"), "{}", m);
        assert!(m.contains("첫 수정"), "{}", m);
        assert!(m.contains("https://example.com/a.apk"), "{}", m);
    }

    #[test]
    fn same_version() {
        let m = update_message(JSON, "1.0.1", 2);
        assert!(m.contains("가장 새 버전"), "{}", m);
        assert!(!m.contains("새 버전이 있습니다"), "{}", m);
    }

    #[test]
    fn not_listed() {
        let m = update_message(r#"{"apps":[{"id":"mdir"}]}"#, "1.0.0", 1);
        assert!(m.contains("등록되지 않았습니다"), "{}", m);
    }

    #[test]
    fn values_with_spaces() {
        let j = r#"{"id":"inconvenient-home", "latest_version" : "2.0.0" , "version_code" : 9}"#;
        let m = update_message(j, "1.0.0", 1);
        assert!(m.contains("목록 최신 v2.0.0"), "{}", m);
    }

    #[test]
    fn escape_in_notes() {
        let j = r#"{"id":"inconvenient-home","latest_version":"1.0.1","version_code":2,"notes":"줄1\n줄2"}"#;
        let m = update_message(j, "1.0.0", 1);
        assert!(m.contains("줄1"), "{}", m);
    }

    // ── update.info — 화면이 [다운로드] 를 달지 정하는 값들 ──

    #[test]
    fn info_newer_has_url_in_head_only() {
        let i = update_info(JSON, "1.0.0", 1);
        assert_eq!(i.state, State::New);
        assert_eq!(i.version, "1.0.1");
        assert_eq!(i.apk_url, "https://example.com/a.apk");
        assert_eq!(i.notes, "첫 수정");
        assert_eq!(i.head(), "state\tnew\tversion\t1.0.1\tapk_url\thttps://example.com/a.apk");
        // 문장에는 주소를 넣지 않는다 — 버튼이 대신 연다.
        assert!(!i.message.contains("example.com"), "{}", i.message);
        assert!(i.message.contains("새 버전이 있습니다"), "{}", i.message);
    }

    #[test]
    fn info_same_and_missing() {
        let same = update_info(JSON, "1.0.1", 2);
        assert_eq!(same.state, State::Same);
        assert!(same.message.contains("가장 새 버전"));

        let missing = update_info(r#"{"apps":[{"id":"mdir"}]}"#, "1.0.0", 1);
        assert_eq!(missing.state, State::Missing);
        assert_eq!(missing.apk_url, "");
        assert!(missing.message.contains("등록되지 않았습니다"));
    }

    #[test]
    fn info_without_version() {
        let i = update_info(
            r#"{"apps":[{"id":"inconvenient-home","version_code":3}]}"#,
            "1.0.0",
            1,
        );
        assert_eq!(i.state, State::NoVersion);
        assert!(i.head().starts_with("state\tnoversion"));
    }

    #[test]
    fn info_newer_by_code_even_if_name_older() {
        let j = r#"{"id":"inconvenient-home","latest_version":"0.9","version_code":7}"#;
        assert_eq!(update_info(j, "1.0.0", 6).state, State::New);
        assert_eq!(update_info(j, "1.0.0", 7).state, State::Same);
    }
}
