//! 미리보기용 — 홈 배치를 실제 엔진 그대로 찍는다.
//!
//! ```sh
//! cargo run --offline -p ih-core --example layout -- 1080 2340 2.75 big
//! ```
//!
//! 마지막 인자 `big` 은 큰 시계를 켠 상태. 줄 형식은 `home.layout` 명령과 같다.

use ih_core::layout;
use ih_core::store::Doc;

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    let w: f32 = args.first().and_then(|s| s.parse().ok()).unwrap_or(1080.0);
    let h: f32 = args.get(1).and_then(|s| s.parse().ok()).unwrap_or(2340.0);
    let density: f32 = args.get(2).and_then(|s| s.parse().ok()).unwrap_or(2.75);
    let big = args.iter().any(|a| a == "big");

    let mut doc = Doc::new();
    for t in ["치과 3시", "보안 점검 보고서", "온도 확인", "현관 등", "주유"] {
        doc.add_todo(t);
    }
    if big {
        doc.toggle_big_clock();
    }
    let dims = layout::Dims {
        w,
        h,
        density,
        sp: density,
    };
    for e in layout::home(&doc, dims, "화 16:42", "12월 15일 화요일") {
        println!("{}", e.line(w, h));
    }
}
