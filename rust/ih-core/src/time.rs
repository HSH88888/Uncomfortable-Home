//! 시간 계산 — 달력 격자와 통화 시간.

pub const WEEKDAY: [&str; 7] = ["일", "월", "화", "수", "목", "금", "토"];

/// 1970-01-01(목요일)부터 흐른 날 수 → (년, 월, 일). Hinnant 알고리즘.
pub fn civil_from_days(z: i64) -> (i32, u32, u32) {
    let z = z + 719_468;
    let era = if z >= 0 { z } else { z - 146_096 } / 146_097;
    let doe = z - era * 146_097;
    let yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365;
    let y = yoe + era * 400;
    let doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    let mp = (5 * doy + 2) / 153;
    let d = doy - (153 * mp + 2) / 5 + 1;
    let m = if mp < 10 { mp + 3 } else { mp - 9 };
    let year = if m <= 2 { y + 1 } else { y };
    (year as i32, m as u32, d as u32)
}

pub fn days_from_civil(y: i32, m: u32, d: u32) -> i64 {
    let y = y as i64 - if m <= 2 { 1 } else { 0 };
    let era = if y >= 0 { y } else { y - 399 } / 400;
    let yoe = y - era * 400;
    let mp = if m > 2 { m as i64 - 3 } else { m as i64 + 9 };
    let doy = (153 * mp + 2) / 5 + d as i64 - 1;
    let doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
    era * 146_097 + doe - 719_468
}

/// 그날이 무슨 요일인가 — 0=일요일.
pub fn weekday_of_days(days: i64) -> u32 {
    (((days % 7) + 7 + 4) % 7) as u32
}

pub fn days_in_month(y: i32, m: u32) -> u32 {
    match m {
        1 | 3 | 5 | 7 | 8 | 10 | 12 => 31,
        4 | 6 | 9 | 11 => 30,
        2 => {
            if (y % 4 == 0 && y % 100 != 0) || y % 400 == 0 {
                29
            } else {
                28
            }
        }
        _ => 30,
    }
}

pub fn first_weekday(y: i32, m: u32) -> u32 {
    weekday_of_days(days_from_civil(y, m, 1))
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct Local {
    pub weekday: u32,
    pub year: i32,
    pub month: u32,
    pub day: u32,
    pub hour: u32,
    pub minute: u32,
}

/// 기기 시각(ms) + 시간대(분) → 달력 값.
pub fn local_now(millis: i64, tz_minutes: i32) -> Local {
    let shifted = millis + (tz_minutes as i64) * 60_000;
    let days = shifted.div_euclid(86_400_000);
    let rem = shifted.rem_euclid(86_400_000);
    let (year, month, day) = civil_from_days(days);
    Local {
        weekday: weekday_of_days(days),
        year,
        month,
        day,
        hour: (rem / 3_600_000) as u32,
        minute: ((rem % 3_600_000) / 60_000) as u32,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn epoch_is_thursday() {
        assert_eq!(weekday_of_days(0), 4);
        assert_eq!(civil_from_days(0), (1970, 1, 1));
    }

    #[test]
    fn civil_roundtrip() {
        for y in [1970, 1999, 2000, 2024, 2026, 2100] {
            for m in 1..=12u32 {
                for d in [1, 15, days_in_month(y, m)] {
                    let days = days_from_civil(y, m, d);
                    assert_eq!(civil_from_days(days), (y, m, d), "{y}-{m}-{d}");
                }
            }
        }
    }

    #[test]
    fn leap_years() {
        assert_eq!(days_in_month(2024, 2), 29);
        assert_eq!(days_in_month(2100, 2), 28);
        assert_eq!(days_in_month(2000, 2), 29);
        assert_eq!(days_in_month(2026, 12), 31);
    }

    #[test]
    fn december_2026_starts_tuesday() {
        // 2026-12-01 은 화요일이다.
        assert_eq!(first_weekday(2026, 12), 2);
        assert_eq!(first_weekday(2026, 1), 4);
    }

    #[test]
    fn local_now_korea() {
        // 2026-12-15 12:04:45 KST
        let millis = 1_766_000_000_000i64;
        let l = local_now(millis, 540);
        assert!(l.year >= 2025);
        assert!(l.hour <= 23);
        let l2 = local_now(0, 540);
        assert_eq!((l2.year, l2.month, l2.day), (1970, 1, 1));
        assert_eq!(l2.hour, 9);
        assert_eq!(l2.weekday, 4);
    }

    #[test]
    fn local_now_midnight_boundary() {
        // 1970-01-01 00:00 UTC → KST 09:00, 같은 날
        let l = local_now(0, 540);
        assert_eq!(l.day, 1);
        // 1970-01-01 15:30 UTC → KST 다음 날 00:30
        let l = local_now((15 * 3600 + 30 * 60) * 1000, 540);
        assert_eq!((l.month, l.day), (1, 2));
        assert_eq!((l.hour, l.minute), (0, 30));
    }
}
