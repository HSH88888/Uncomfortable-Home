//! 불편한 홈 화면의 두뇌.
//!
//! 화면(Java)은 글자를 그리기만 하고, 무엇을 어떻게 적을지는 전부 여기서 정한다.
//! 외부 crate 는 쓰지 않는다 — std 만.

pub mod engine;
pub mod fmt;
pub mod hangul;
pub mod json;
pub mod layout;
pub mod store;
pub mod time;

pub const VERSION: &str = "1.0.5";

/// update-list 의 이 앱 id.
pub const UPDATE_ID: &str = "inconvenient-home";
