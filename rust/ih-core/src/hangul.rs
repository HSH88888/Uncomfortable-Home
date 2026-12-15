//! 한글 초성과 가나다 순서.

use std::cmp::Ordering;

pub const CHOSUNG: [char; 19] = [
    'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ',
    'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ',
];

/// 한글 음절이면 초성, 아니면 None.
pub fn chosung_of(c: char) -> Option<char> {
    let code = c as u32;
    if (0xAC00..=0xD7A3).contains(&code) {
        let idx = ((code - 0xAC00) / 588) as usize;
        CHOSUNG.get(idx).copied()
    } else {
        None
    }
}

/// 음절은 초성으로, 나머지 글자는 그대로.
pub fn chosung_string(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for c in s.chars() {
        out.push(chosung_of(c).unwrap_or(c));
    }
    out
}

fn subsequence(hay: &str, needle: &str) -> bool {
    if needle.is_empty() {
        return true;
    }
    let mut it = hay.chars();
    for n in needle.chars() {
        loop {
            match it.next() {
                Some(h) if h == n => break,
                Some(_) => continue,
                None => return false,
            }
        }
    }
    true
}

/// 이름 안에 검색어가 있는가 — 글자 그대로, 또는 초성 자모 순서로.
pub fn matches(name: &str, query: &str) -> bool {
    let q = query.trim();
    if q.is_empty() {
        return true;
    }
    if name.to_lowercase().contains(&q.to_lowercase()) {
        return true;
    }
    subsequence(&chosung_string(name), &chosung_string(q))
}

/// 목록 머리글 — "ㄱ", "ㅋ", "A", "#".
pub fn group_of(name: &str) -> String {
    match name.chars().next() {
        Some(c) => {
            if let Some(ch) = chosung_of(c) {
                ch.to_string()
            } else if c.is_ascii_alphabetic() {
                c.to_ascii_uppercase().to_string()
            } else if c.is_ascii_digit() {
                "0".to_string()
            } else {
                "#".to_string()
            }
        }
        None => "#".to_string(),
    }
}

fn sort_key(s: &str) -> Vec<(u8, u32)> {
    s.chars()
        .map(|c| {
            let code = c as u32;
            if (0xAC00..=0xD7A3).contains(&code) {
                (0u8, code)
            } else if c.is_ascii_digit() {
                (1u8, code)
            } else if c.is_ascii_alphabetic() {
                (2u8, c.to_ascii_lowercase() as u32)
            } else {
                (3u8, code)
            }
        })
        .collect()
}

/// 가나다, 그다음 ABC, 그다음 숫자·기타.
pub fn cmp_ko(a: &str, b: &str) -> Ordering {
    sort_key(a).cmp(&sort_key(b))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn chosung_of_syllable() {
        assert_eq!(chosung_of('가'), Some('ㄱ'));
        assert_eq!(chosung_of('힣'), Some('ㅎ'));
        assert_eq!(chosung_of('A'), None);
    }

    #[test]
    fn chosung_every_syllable_in_range() {
        let mut count = 0;
        for code in 0xAC00..=0xD7A3u32 {
            if let Some(c) = char::from_u32(code) {
                assert!(chosung_of(c).is_some());
                count += 1;
            }
        }
        assert_eq!(count, 11172);
    }

    #[test]
    fn chosung_string_keeps_others() {
        assert_eq!(chosung_string("카카오톡 3"), "ㅋㅋㅇㅌ 3");
    }

    #[test]
    fn match_plain_and_chosung() {
        assert!(matches("카카오톡", "카카오"));
        assert!(matches("카카오톡", "ㅋㅋㅇㅌ"));
        assert!(matches("갤러리", "ㄱㄹㄹ"));
        assert!(!matches("갤러리", "ㅋ"));
        assert!(matches("갤러리", ""));
    }

    #[test]
    fn match_subsequence_only_in_order() {
        assert!(!matches("다음", "ㅇㄷ"));
        assert!(matches("다음", "ㄷㅇ"));
    }

    #[test]
    fn groups() {
        assert_eq!(group_of("카카오톡"), "ㅋ");
        assert_eq!(group_of("calculator"), "C");
        assert_eq!(group_of("3D"), "0");
        assert_eq!(group_of("·"), "#");
    }

    #[test]
    fn korean_order() {
        let mut v = vec!["하나", "가나", "나다", "ABC", "가방"];
        v.sort_by(|a, b| cmp_ko(a, b));
        assert_eq!(v, vec!["가나", "가방", "나다", "하나", "ABC"]);
    }
}
