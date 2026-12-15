# 버전

## v1.0.1 — 2026-12-15 (versionCode 2)

**백지 자유 배치 + 큰 시계 토글 + 글꼴 다섯 가지.**

| 항목 | 값 |
| --- | --- |
| APK | `InconvenientHome-v1.0.1.apk` (1,570,370 B = 1533 KB), SHA-256 `f9a3cf233f8510e8…f2ee52cb` |
| 패키지 | `com.hsh.inconvenienthome` |
| minSdk / targetSdk | 30 / 34 |
| 서명 | `app/inconvenienthome.jks`, alias `ihome`, PKCS12, 인증서 SHA-256 `d215ee45…acdeea5e` — v1.0.0 과 같은 키라 덮어 설치된다 |
| 서명 방식 | APK Signature Scheme v3 (`apksigner verify` 통과) |
| Rust 테스트 | 59 통과 (`cargo test --offline -p ih-core`) |
| JVM 테스트 | 69 통과 (PC JVM 에서 `.so` 를 불러 명령 확인) |
| 크기 구성 | 글꼴 다섯 벌 1,288KB(압축) · libihcore.so 371KB(압축) · classes.dex 98KB |
| 미리보기 | `docs/preview-home-v101.png` — 엔진이 낸 좌표 그대로 그린 1080×2340 |

### 만든 것

- **백지 자유 배치** — 편집 모드 없이 홈의 모든 요소(개별 할 일, 시계, 큰 시계, 달력·마이크·완료,
  전화·문자·카톡·⋮⋮⋮, 가로선 3개)를 꾹 눌러 끌어 자유 좌표로 옮긴다. 떼면 정규화 좌표가
  Rust 코어(`store.rs` `P` 줄)에 저장된다. 기본 배치는 v1.0.0 과 픽셀 단위로 같다(`layout.rs`).
- **짧은 탭 / 제자리 롱탭** — 탭은 기존 기능 그대로(할 일 완료, 추가, 메뉴 열기),
  드래그 없이 꾹 누르면 할 일 수정·삭제 창.
- **큰 시계 토글** — `화 16:42` 탭 → 위쪽에 76sp `16:42` + 작은 날짜, 다시 탭하면 사라진다.
  큰 시계도 끌어 옮길 수 있고 켜짐 상태도 저장된다.
- **글꼴 다섯 가지** — 고딕(Pretendard) · 명조(나눔명조) · 타자(D2Coding) · 손글씨(Gaegu) · 둥근(Jua).
  `settings.toggleFont` 가 다섯을 차례로 돌고 `settings.fontLabel` 이 설정에 보일 이름을 준다.
  모두 SIL OFL 1.1, KS X 1001 2,350음절 + 앱 글자만 서브셋(원본 14MB → 4.7MB).
- **설정 → 기본 배치로 되돌리기** — 옮긴 자리를 모두 지운다(큰 시계 설정은 유지).
- 새 명령: `home.layout` · `home.move` · `home.resetLayout` · `home.toggleBigClock` · `settings.fontLabel`
- 새 모듈 `rust/ih-core/src/layout.rs`, 미리보기용 `examples/layout.rs`

### 남은 것

- 실기기(갤럭시 S25) 설치·드래그 감각 확인 — 이 환경에는 에뮬레이터가 없다
- 옮긴 자리는 칸 기준이라, 할 일을 완료해 목록이 당겨지면 그 자리를 다음 할 일이 쓴다

## v1.0.0 — 2026-12-15 (versionCode 1)

첫 빌드. 홈 · 모든 앱 · 전화 · 문자 · 설정 다섯 화면과 홈 위젯.

| 항목 | 값 |
| --- | --- |
| APK | `InconvenientHome-v1.0.0.apk` (762,889 B = 745 KB), SHA-256 `6507fd2dc6a3…57eeae1` |
| 패키지 | `com.hsh.inconvenienthome` |
| minSdk / targetSdk | 30 / 34 |
| 서명 | `app/inconvenienthome.jks`, alias `ihome`, PKCS12, 인증서 SHA-256 `d215ee45…acdeea5e` |
| 서명 방식 | APK Signature Scheme v3 (`apksigner verify` 통과). apksigner 는 minSdk 28 이상이면 v3를 쓰고 v2 블록은 생략한다 — Android 9+ 는 v3로 검증하므로 설치에 문제 없다 |
| Rust 테스트 | 42 통과 (cargo test --offline) |
| JVM 테스트 | 33 통과 (PC JVM 에서 .so 를 불러 명령 확인) |
| 크기 구성 | 글꼴 526KB(압축) · libihcore.so 178KB · classes.dex 42KB |

### 만든 것

- 홈: 2열 할 일(탭 완료 · 길게 수정/삭제 · 빈 곳 탭 추가), 요일+시계, 달력/마이크/완료, 전화/문자/카톡/⋮⋮⋮
- 달력: 흑백 월 격자, 날짜별 메모, 시스템 달력 열기
- 모든 앱: 초성 머리글 문단, 초성 검색, 탭 실행
- 전화: 글자 키패드 · 최근/연락처 글자 목록(탭 걸기, 길게 문자) · 기본 전화 앱(InCallService + 통화 화면)
- 문자: 대화 목록 · 대화 화면 · 새 문자, 기본 문자 앱 4요소
- 설정: 고딕/명조, 기본 앱 지정, 업데이트 확인, 버전·엔진 표시
- 위젯: 할 일 + 시계 글자만

### 남은 것

- 실기기(갤럭시 S25) 설치 확인 — 이 환경에는 에뮬레이터가 없다
- 기본 홈/전화/문자 앱 지정 후 실제 수신 통화·문자 확인
- MMS 미지원
