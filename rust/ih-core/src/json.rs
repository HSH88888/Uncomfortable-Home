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

/// 업데이트 확인 결과를 사람이 읽을 문장으로.
pub fn update_message(json: &str, current_version: &str, current_code: i64) -> String {
    let block = match block_of(json, crate::UPDATE_ID) {
        Some(b) => b,
        None => {
            return format!(
                "아직 update-list 에 등록되지 않았습니다.\n지금 버전 v{} 입니다.",
                current_version
            )
        }
    };
    let version = find_value(block, "latest_version");
    let code = find_value(block, "version_code");
    let notes = find_value(block, "notes");
    let apk = find_value(block, "apk_url");

    if version.is_empty() {
        return format!(
            "등록은 되어 있지만 버전 정보가 없습니다.\n지금 v{}",
            current_version
        );
    }
    let latest: i64 = code.trim().parse().unwrap_or(0);

    let mut out = String::new();
    out.push_str(&format!("지금 v{}\n", current_version));
    out.push_str(&format!("목록 최신 v{}\n", version));
    if latest > current_code {
        out.push_str("\n새 버전이 있습니다.");
    } else {
        out.push_str("\n지금이 가장 새 버전입니다.");
    }
    if !notes.is_empty() {
        out.push_str("\n\n");
        out.push_str(&notes);
    }
    if !apk.is_empty() {
        out.push_str("\n\n");
        out.push_str(&apk);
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
}
