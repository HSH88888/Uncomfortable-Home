# 불편한 홈 (Inconvenient Home)

**일부러 불편한, 그래서 눈이 편한 홈 화면.**
검은 바탕에 흰 글자와 1dp 선, 그리고 점 아홉 개. 아이콘도 색도 사진도 없다.

- 패키지 `com.hsh.inconvenienthome` · v1.0.4 (versionCode 5) · minSdk 30 / targetSdk 34
- APK 약 **1.5MB** (한글 글꼴 다섯 벌 포함, AndroidX·Kotlin·외부 SDK 0개)
- 두뇌는 **순수 Rust**(`rust/ih-core`, 외부 crate 0개) · 화면은 얇은 Java 껍데기

![홈 v1.0.1 미리보기](docs/preview-home-v101.png)

## v1.0.4 에서 달라진 것

1. **모든 앱 — 앱 이름을 꾹 눌러 제거** — 문단 속 앱 이름을 길게 누르면 검은 창에
   `[열기 · 앱 정보 · 제거]` 가 뜬다. `열기` 는 그 앱, `앱 정보` 는 안드로이드 설정의 그 앱 화면
   (`ACTION_APPLICATION_DETAILS_SETTINGS`), `제거` 는 시스템의 제거 창(`Intent.ACTION_DELETE`)이다.
   꾹 눌러 창이 뜬 뒤 손을 뗄 때 `ClickableSpan.onClick` 이 또 불리지 않도록 그 터치의 UP 은
   `LongPressLinks` 가 삼킨다. 시스템 앱처럼 지울 수 없으면 그 사실을 글로 알리고,
   목록은 화면으로 돌아올 때마다 다시 그린다.
2. **위쪽 큰 시계가 원형 아날로그 시계가 되었다** — 검은 바탕에 얇은 흰 원, 12시간 눈금
   (12·3·6·9 는 길고 굵게), 굵고 짧은 시침, 가늘고 긴 분침, 중심점, 원 아래 작은 회색 날짜.
   시각은 5초마다 다시 그린다.
3. **두 손가락으로 시계 크기 조절** — 시계가 켜져 있을 때 두 손가락을 벌리거나 오므리면
   0.4배~2.5배 사이에서 실시간으로 커지고 작아진다. 손을 떼면 `home.scaleClock` 으로 Rust 코어에
   저장되어(`S bigscale=…`) 앱을 다시 열어도 그 크기다. 화면 폭보다 커지지 않고, 커지면
   아래 `화 16:42` 줄을 덮지 않도록 위로 자란다. 핀치 중에는 한 손가락 끌기·탭이 동작하지 않는다.
4. **기본 배치로 되돌리기**는 시계 크기도 1.0 으로 되돌린다.

![원형 시계](docs/preview-clock-v104.png)

## v1.0.3 에서 달라진 것

1. **1dp 선도 꾹 눌러 끌 수 있다** — `elemAt()` 이 두 단계로 찾는다. 먼저 글자·시계·점 메뉴를
   뒤에서부터 보고, 하나도 안 맞았을 때만 `line1`·`line2`·`line3` 을 뒤에서부터 본다.
   잡는 높이는 그대로 **최소 36dp** 라 1dp 선도 손가락으로 편하게 잡히고, 선을 옮겨 둔 자리는
   다른 요소처럼 정규화 좌표로 저장된다. 글자·시계 터치는 선에 뺏기지 않는다.
2. **선을 짧게 눌러도 빈 곳으로 보지 않는다** — 탭이 선에 떨어지면 아무 일도 하지 않는다.
   예전에는 선 자리가 "빈 곳"이라 위쪽 63% 에서는 엉뚱하게 할 일 적기 창이 열렸다.

## v1.0.2 에서 달라진 것

1. **`업데이트 확인` 크래시 수정** — 목록을 받아 오는 백그라운드 스레드에서 바로 창을 띄우던 탓에
   `Can't create handler inside thread` 로 앱이 튕겼다. 이제 답을 `runOnUiThread` 로 넘겨
   UI 스레드에서 그리고, 화면이 이미 닫혔으면(`isFinishing`/`isDestroyed`) 아무것도 하지 않는다.
   "목록을 확인합니다…" 창은 답이 오면 닫힌다.
2. **새 버전이면 바로 `[다운로드]`** — Rust 코어가 `versions.json` 을 견주어 state( `new`·`same`·
   `missing`·`noversion` )·최신 버전·`apk_url`·노트를 함께 내고, 새 버전일 때 창에
   **`[닫기] [다운로드]`** 두 칸이 붙는다. 누르면 `Intent.ACTION_VIEW` 로 APK 주소가 열린다
   (주소는 문장에 넣지 않는다 — 버튼이 대신 연다).

```
$ update.info
1.0.1
2
{…versions.json…}
state	new	version	1.0.2	apk_url	https://…/InconvenientHome-v1.0.2.apk
지금 v1.0.1
목록 최신 v1.0.2
…
```

## v1.0.1 에서 달라진 것

1. **백지 자유 배치** — 별도 편집 모드 없이, 평소 화면에서 어떤 글자·선·점이든
   꾹 눌러 끌면 손가락을 따라 움직인다. 떼는 순간의 자리가 정규화 좌표 `(x, y)`로
   Rust 코어(`store.rs`)에 저장되고, 기본 배치는 v1.0.0 그대로다.
   짧게 탭하면 예전 기능 그대로(할 일 완료, 메뉴 열기), 제자리에서 꾹 누르면 할 일 수정·삭제.
2. **큰 시계** — `화 16:42` 를 짧게 탭하면 위쪽에 커다란 `16:42` 와 작은 날짜가 나타나고,
   다시 탭하면 사라진다. 큰 시계도 끌어서 옮길 수 있고, 켜짐 상태도 Rust 코어에 저장된다.
3. **글꼴 다섯 가지** — 고딕(Pretendard) · 명조(나눔명조) · 타자(D2Coding) ·
   손글씨(Gaegu) · 둥근(Jua). 설정에서 누를 때마다 차례로 돈다.
4. **기본 배치로 되돌리기** — 설정 한 줄로 언제든 처음 배치로 복원.

## 화면

### 1. 홈 (`HomeActivity`)

```
치과 3시      보안 점검 보고서   ← 상단 63%: 2열 할 일 (탭=완료, 꾹=수정/삭제, 빈 곳 탭=추가)
온도 확인     현관 등
주유          추가
────────────────────────────  1dp
        화 16:42              ← 탭하면 위에 원형 시계, 5초마다 갱신
────────────────────────────  1dp
   달력       마이크       완료
────────────────────────────  1dp
  전화      문자      카톡      ⋮⋮⋮
```

- 모든 요소(개별 할 일, 시계, 큰 시계, 달력·마이크·완료, 전화·문자·카톡·⋮⋮⋮, 가로선 3개)를
  **꾹 눌러 끌어** 규격·격자 없이 화면 어디든 옮길 수 있다. 길게 누른 채 움직이지 않으면
  할 일은 수정·삭제 창이 열린다.
- 원형 시계는 **두 손가락**으로 0.4~2.5배 키우고 줄인다. 크기는 다른 요소의 자리와 함께 저장된다.
- 옮긴 자리는 화면 비율 좌표라 기기 크기가 달라도 같은 자리에 놓인다.
  화면 밖으로 완전히 나가지 않게 절반까지만 나가도록 막는다.
- 기본 홈 앱(`CATEGORY_HOME`)과 홈 위젯(`HomeWidget`)을 모두 지원한다.
- `⋮⋮⋮` 은 모든 앱 화면으로 간다.

### 2. 모든 앱 (`AllAppsActivity`)

아이콘 없이 책 한 페이지 같은 문단. 초성 머리글(`ㄱ ㄴ ㄷ`)로 묶고 `·` 로 잇는다.
각 이름을 누르면 그 앱이 열리고, 위 검색창은 초성으로도 찾는다(`ㅋㅋㅇㅌ` → 카카오톡).
이름을 **꾹 누르면** `[열기 · 앱 정보 · 제거]` 창이 뜬다 — v1.0.4.

### 3. 전화 (`DialerActivity`)

```
  1   2   3
  4   5   6
  7   8   9
  *   0   #   지움
────────────────────────────
   010-1234-5678
────────────────────────────
  최근    연락처    뒤로
────────────────────────────
         전화
```

- `최근`/`연락처`를 누르면 위 2/3이 글자 목록으로 바뀐다: `수신  010-1234-5678  오후 2:32`
- 목록 줄을 **탭하면 바로 걸기**, **길게 누르면 문자 보내기**.
- 기본 전화 앱(`ROLE_DIALER`)을 맡을 수 있다 — `InCallService` + 통화 중 화면.

### 4. 문자 (`SmsActivity` · `ThreadActivity` · `ComposeActivity`)

- 대화 목록도 한 줄씩: `수신  010-1234-5678  12/14`
- 대화 화면은 말풍선 없이 시각과 글만. 아래 입력창 + `보내기`.
- 기본 문자 앱(`ROLE_SMS`)의 네 요소를 모두 갖췄다:
  `SMS_DELIVER` 리시버 · `WAP_PUSH_DELIVER` 리시버 · `RESPOND_VIA_MESSAGE` 서비스 · `SENDTO` 액티비티

### 5. 설정 (`SettingsActivity`)

글꼴 다섯 가지 순환 · 기본 배치로 되돌리기 · 홈 앱·전화·문자 기본 앱 지정 ·
업데이트 확인 · 버전(`PackageManager` 에서 읽음) · 엔진 버전.

## 구조 — 판단은 Rust, 그리기는 Java

```
rust/ih-core (외부 crate 0개, std만)
  store.rs   할 일·끝난 일·달력 메모·글꼴·요소 자리(P)·큰 시계·시계 크기를 담은 문서(v1)
  layout.rs  홈 요소의 자리 계산 — 기본 배치(v1.0.0 그대로) + 옮긴 자리 덮기
  hangul.rs  초성, 가나다 정렬, 초성 검색(부분 수열)
  time.rs    달력 계산(윤년·요일·월 격자), 기기 시각 → 날짜
  fmt.rs     시계, 날짜, 전화번호 나누기, 통화·문자 목록, 앱 문단, 통화 시간
  json.rs    updates.json 에서 이 앱 항목만 읽어 새 버전인지 판단
  engine.rs  명령 하나 → 답 하나. 상태(할 일·메모·글꼴·자리·다이얼)를 들고 있다
rust/ih-jni
  libihcore.so — nativeCall(String) 하나만 노출 (JNI glue 는 jni crate)
```

Java 쪽은 Android 가 요구하는 껍데기만 한다: Activity · AppWidgetProvider ·
InCallService · BroadcastReceiver/Service 바인딩, ContentResolver 조회, 화면 그리기.
홈 화면은 고정 레이아웃이 아니라 **전체 화면 캔버스 하나**이고, 그릴 요소의 자리와 글자는
엔진이 정해 준다.

명령은 한 줄 텍스트다.

```java
Core.call("todo.add\n회의");     // → "v1\nT\t회의\nS\tfont=gothic"
Core.call("home.rows");          // → "회의\t보안"
Core.call("home.layout\n1080\n2340\n2.75\n2.75\n<ms>\n540");
// → "t0\ttext\t0.04583\t0.01645\t0.42616\t0.05406\t0.05213\tl\t57.75\t0\t회의\t"
Core.call("home.move\nclock\n0.1000\n0.2000");   // 옮긴 자리 저장 → dump
Core.call("home.resetLayout");                    // 기본 배치로 (시계 크기도 1.0)
Core.call("home.toggleBigClock");                 // → "1" / "0"
Core.call("home.scaleClock\n1.5000");             // 원형 시계 배율 0.4~2.5 → "1.5000"
Core.call("home.clockScale");                     // → "1.5000"
Core.call("cal.month\n2026\n12\n<ms>\n540");
Core.call("apps\nㅋㅋㅇㅌ\n<이름\t구성요소 줄들>");
```

`home.layout` 의 줄 하나는

```
id  kind  x  y  w  h  by  align  size  dim  text  sub
```

이고 `x·y·w·h·by` 는 화면 크기로 나눈 정규화 좌표, `kind` 는 `text`·`line`·`dots`·`bigclock` 이다.

## 글꼴 — 다섯 벌, 모두 SIL OFL 1.1

| 설정 이름 | 글꼴 | 성격 | 앱 안 파일 | 라이선스 |
|---|---|---|---|---|
| 고딕 | Pretendard | 본문 고딕 | `Pretendard.otf` | OFL 1.1 |
| 명조 | 나눔명조 | 바탕 명조 | `NanumMyeongjo.ttf` | OFL 1.1 |
| 타자 | D2Coding | 고정폭 타자기 | `D2Coding.ttf` | OFL 1.1 |
| 손글씨 | Gaegu | 손으로 쓴 글씨 | `Gaegu.ttf` | OFL 1.1 |
| 둥근 | Jua | 둥글둥글한 제목 | `Jua.ttf` | OFL 1.1 |

- 한글 2,350자(KS X 1001 음절) + 앱이 쓰는 글자만 남기고 서브셋
  (`pyftsubset --layout-features='' --no-hinting`)해 다섯 벌 합쳐 원본 14MB → 4.7MB
  (APK 안에서는 압축되어 약 1.26MB)
- 네트워크 없이 바로 뜬다. 설정에서 언제든 바꾼다. 자세한 출처는 `app/assets/fonts/LICENSES.md`

## 빌드

```sh
sh build.sh              # 전체 → dist/InconvenientHome-v1.0.4.apk
sh build.sh --no-rust    # Rust 는 그대로 두고 앱만
```

Gradle 없이 `aapt2 → javac → d8 → zipalign → apksigner` 순서로 만든다.
키스토어는 `app/inconvenienthome.jks` (alias `ihome`, PKCS12)이며
`.gitignore` 로 저장소에는 올리지 않는다. v2·v3 서명.

## 테스트

```sh
sh tools/jvm-test.sh     # cargo test + PC JVM 에서 JNI 다리까지 실제로 확인
```

- Rust 단위 테스트 **71개** — 문서 왕복, 자리·시계 크기 저장·되돌리기, 배치 계산, 초성, 달력 격자,
  번호 나누기, 목록 정렬, 다이얼 버퍼, updates.json 판단, 글꼴 다섯 순환, 명령 전부
- JVM 테스트 **100개** — 같은 엔진을 PC JVM 에서 `.so` 로 불러 명령 100개를 확인
- 미리보기용 배치 덤프: `cargo run -p ih-core --example layout -- 1080 2340 2.75 big`

## 아직 안 하는 것 (v1.0.4)

- MMS 는 받지 않는다 (기본 문자 앱의 네 요소 중 WAP PUSH 리시버는 자리만 지킨다)
- 영상 통화·통화 녹음·스팸 차단 없음
- 위젯에서 직접 할 일을 지우거나 추가하지는 않는다 (앱에서 고친다)
- 옮긴 자리는 **칸(자리) 기준**이다 — 할 일을 완료해 목록이 당겨지면 그 자리는 다음 할 일이 쓴다

## 라이선스

MIT (글꼴은 각자의 OFL — `app/assets/fonts/`)
