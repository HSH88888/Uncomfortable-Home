# 버전

## v1.0.0 — 2026-12-15 (versionCode 1)

첫 빌드. 홈 · 모든 앱 · 전화 · 문자 · 설정 다섯 화면과 홈 위젯.

| 항목 | 값 |
| --- | --- |
| APK | `InconvenientHome-v1.0.0.apk` (762,889 B = 745 KB), SHA-256 `07d1259615ac…dd077b792` |
| 패키지 | `com.hsh.inconvenienthome` |
| minSdk / targetSdk | 30 / 34 |
| 서명 | `app/inconvenienthome.jks`, alias `ihome`, PKCS12, 인증서 SHA-256 `d215ee45…acdeea5e` |
| 서명 방식 | APK Signature Scheme v3 (`apksigner verify` 통과). apksigner 는 minSdk 28 이상이면 v3를 쓰고 v2 블록은 생략한다 — Android 9+ 는 v3로 검증하므로 설치에 문제 없다 |
| Rust 테스트 | 41 통과 (cargo test --offline) |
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
