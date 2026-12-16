# 버전

## v1.0.5 — 2026-12-16 (versionCode 6)

**원형 시계는 보이는 원 안쪽만 터치로 잡는다 + 시계에 가려 누를 수 없는 글자는 회색.**

| 항목 | 값 |
| --- | --- |
| APK | `InconvenientHome-v1.0.5.apk` (1,578,562 B = 1541.6 KB), SHA-256 `2d2bf5da…576f9f33` |
| 패키지 | `com.hsh.inconvenienthome` |
| minSdk / targetSdk | 30 / 34 |
| 새 권한 | 없음 |
| 서명 | `app/inconvenienthome.jks`, alias `ihome`, PKCS12, 인증서 SHA-256 `d215ee45…acdeea5e` — v1.0.0~v1.0.4 와 같은 키라 덮어 설치된다 |
| 서명 방식 | APK Signature Scheme v3 (`apksigner verify` 통과) |
| Rust 테스트 | 71 통과 (`cargo test --offline -p ih-core`) |
| JVM 테스트 | 109 통과 (PC JVM 에서 `.so` 를 불러 명령 확인) |
| 화면 판정 확인 | 40 통과 (기기 없이 PC JVM + 얇은 안드로이드 스텁으로 **진짜 `HomeView`** 를 돌려 확인) |
| 크기 구성 | 글꼴 다섯 벌 1,258KB(압축) · libihcore.so 207KB(압축) · classes.dex 49KB |

> 바이트 수가 v1.0.4 와 꼭 같은 것은 우연이다 — 내용은 새로 빌드된 것이고(SHA-256 이 다르고
> `classes.dex` 가 984B 늘었다), 같은 소스로 다시 빌드하면 꼭 같은 1,578,562 B · 같은 SHA-256 이 나온다.

### 1. 고친 것 — 시계를 키워 아이콘을 덮으면 그 아이콘을 눌러도 시계가 꺼지던 문제

- v1.0.4 는 원형 시계(`bigclock`)를 **원을 감싸는 정사각형 전체**로 잡았다(`HomeView.hitBox` →
  `boxOf`). 원 바깥 네 모서리의 빈 여백까지 시계가 터치를 가로채, 그 자리에 놓인 아이콘을
  누르면 아이콘 대신 `onToggleBigClock()` 이 불려 **시계가 사라졌다**.
- 이제 `hitBox()` 는 `"bigclock"` 이면 원 판정만 한다 —
  `(x-cx)² + (y-cy)² <= r²`, 중심은 사각형의 한가운데·반지름은 짧은 변의 절반(`Cover.circle`).
  원 바깥 모서리 여백은 시계가 잡지 않으므로 그 자리의 아이콘이 정상적으로 눌린다.
  시계가 잡는 넓이는 정사각형의 78.5%(π/4)로 줄었다.
- 새 클래스 `Cover.java` — 원 판정을 한 곳에 모았다(순수 Java, Android 없음).
  터치(`hitBox`)와 회색 표시(`coveredByClock`)가 **같은 셈**을 쓰므로 판정이 어긋날 수 없다.

### 2. 새 것 — 시계에 가려 터치가 안 되는 요소는 회색

- 시계가 켜져 있을 때, 다른 요소(글자·할 일·`화 16:42`·하단 메뉴·`⋮⋮⋮` 점 메뉴)의 **칸 한가운데**가
  시계의 원 안이면 그 요소를 회색 `Ui.BLOCKED`(0xFF808080)으로 그린다(`HomeView.drawElem`).
- 시계를 다른 곳으로 끌거나 끄면 다음 프레임에 곧바로 제 색으로 돌아온다 — 흰색(`Ui.FG`),
  `추가` 칸은 `Ui.DIM`.
- 시계를 **끌고 있는 동안**에도 `dragDx`/`dragDy` 를 더한 원으로 판정하므로, 회색이 손가락을 따라간다.
- `line1·line2·line3`(1dp 선)은 1dp 라 색을 바꿔도 보이지 않아 대상에서 뺐고, 원형 시계 자신도 뺐다.
- 회색은 `Ui.java` 에 새 상수 `Ui.BLOCKED`(0xFF808080)로 두었다 — `DIM`(0xFF666666)은 `추가` 칸의
  원래 색이라 가려졌을 때와 구별되지 않고, 검은 바탕에서 너무 어둡다.

### 3. 확인한 것 — 회색과 터치가 정말 1:1 인가

기기 없이 PC JVM 에서 **진짜 `HomeView`** 를 돌렸다(얇은 `android.*` 스텁 + 진짜 엔진 `.so`,
할 일 16개·시계 배율 1.8배). 40개가 모두 통과했다.

- 정사각형 왼쪽 윗 모서리·오른쪽 아래 모서리는 이제 시계가 아니다 (v1.0.4 였으면 시계였다).
- 원의 중심과 원 안쪽 가장자리(0.9r)는 시계가 잡고, 1.02r 는 잡지 않는다.
- **모든 요소에 대해** `coveredByClock(e, 칸 한가운데) == (elemAt(칸 한가운데) == bigclock)` —
  이번 배치에서 회색 7개, 흰색 18개 모두 어긋남 0.
- 시계를 끄면 회색 0개, 시계를 끌어 `마이크` 위에 올리면 `마이크` 가 회색이 되고 그 자리를 누르면
  시계가 잡히며, 놓으면 다시 흰색.

이 확인은 도구(`tools/jvm-test.sh`)에 넣지 않았다 — 안드로이드 스텁이 필요해 저장소를 무겁게 하므로
일회용으로 `build/`(git 제외)에서 돌렸다.

### 4. 테스트

- Rust 71개 — 엔진 로직은 바뀌지 않았다(버전 글자만 1.0.5).
- JVM 109개 — `Cover` 9개 추가(중심·반지름·테두리 위·테두리 밖·정사각형 모서리·반지름 0·
  잡는 넓이 78%).
- 미리보기 두 장 — `docs/preview-home-v105.png`(할 일 16개 위에 1.8배 시계, 글자 여럿이 회색),
  `docs/preview-clock-v105.png`(시계를 아래로 끌어 `마이크` 를 덮은 모습).

### 남은 것

- 실기기(갤럭시 S25)에서 회색 표시와 원 판정을 직접 확인 — 이 환경에는 에뮬레이터가 없다
- 할 일 칸은 화면 절반 폭이라, 시계가 **칸 한가운데만** 덮고 글자는 왼쪽에 남아 있으면 글자가
  회색이 된다(그 자리에서 글자를 누르면 눌린다). 칸이 넓어 생기는 어긋남이다.

## v1.0.4 — 2026-12-16 (versionCode 5)

**모든 앱 — 앱 이름을 꾹 눌러 제거 + 원형 아날로그 시계와 두 손가락 크기 조절.**

| 항목 | 값 |
| --- | --- |
| APK | `InconvenientHome-v1.0.4.apk` (1,578,562 B = 1541.6 KB), SHA-256 `dfe947d9010a495c…65b8dc14d35` |
| 패키지 | `com.hsh.inconvenienthome` |
| minSdk / targetSdk | 30 / 34 |
| 새 권한 | `android.permission.REQUEST_DELETE_PACKAGES` |
| 서명 | `app/inconvenienthome.jks`, alias `ihome`, PKCS12, 인증서 SHA-256 `d215ee45…acdeea5e` — v1.0.0~v1.0.3 과 같은 키라 덮어 설치된다 |
| 서명 방식 | APK Signature Scheme v3 (`apksigner verify` 통과) |
| Rust 테스트 | 71 통과 (`cargo test --offline -p ih-core`) |
| JVM 테스트 | 100 통과 (PC JVM 에서 `.so` 를 불러 명령 확인) |
| 크기 구성 | 글꼴 다섯 벌 1,268KB(압축) · libihcore.so 206KB(압축) · classes.dex 48KB |

### 1. 모든 앱 — 꾹 눌러 제거

- `AndroidManifest.xml` 에 `REQUEST_DELETE_PACKAGES` 추가.
- `AllAppsActivity` 에서 문단 속 앱 이름(`ClickableSpan`)을 **길게 누르면**(`LongPressLinks`,
  `ViewConfiguration.getLongPressTimeout()`) 그 자리의 스팬을 찾아 검은 창
  `[열기 · 앱 정보 · 제거]` 를 띄운다(`Dlg.actions`, 창 아래 작은 회색 글씨로 패키지 이름).
  - `열기` → 기존 `launch(label)`
  - `앱 정보` → `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` + `package:<pkg>`
  - `제거` → `Intent.ACTION_DELETE` + `package:<pkg>` (시스템 제거 창)
- **중복 실행 방지** — 꾹 눌러 창이 뜬 터치의 `ACTION_UP` 은 `LongPressLinks` 가 삼켜
  `ClickableSpan.onClick` 이 다시 불리지 않는다. `ACTION_CANCEL`(창이 포커스를 가져갈 때) 도 같다.
  손가락이 슬롭(2배) 이상 움직이면 롱프레스는 취소되어 스크롤과 섞이지 않는다.
- 글자 위가 아닌 곳(바로 옆 빈 칸)에서는 창이 뜨지 않는다 — `layout.getPrimaryHorizontal()` 로
  스팬의 가로 범위를 확인한다.
- 제거할 수 없는 앱(시스템 앱·관리자 차단)이면 `이 앱은 제거할 수 없습니다.` 안내.
- 화면으로 돌아올 때마다(`onResume`) 목록을 다시 만들어 지운 앱이 사라진다.

### 2. 원형 아날로그 시계

- `bigclock` 요소를 큰 숫자 대신 **검은 바탕의 얇은 흰 원**으로 그린다(`HomeView.drawClockFace`):
  반지름의 1% 두께 원 테두리, 12시간 눈금(12·3·6·9 는 길이 0.74r·두께 2.4배), 시침(0.46r, 두껍게),
  분침(0.76r, 가늘게), 중심점, 원 아래 작은 회색 날짜(`e.sub`).
- 자리는 엔진이 주는 정사각형(`size` = 지름 px)을 그대로 쓴다.

### 3. 두 손가락으로 크기 조절

- `Doc.big_clock_scale: f32` (기본 1.0, `0.4`~`2.5` clamp) — `store.rs`
  `set_big_clock_scale()`, 문서에는 `S bigscale=1.5000`(1.0 이면 적지 않아 예전 문서와 같은 글자).
- 엔진 명령 `home.scaleClock <배율>` → 자른 값 `"1.5000"`, `home.clockScale` → 지금 값.
  `layout.rs` 의 `bigclock` `w`·`h`·`size` 가 `170dp × 배율`(화면 폭이 상한).
- `reset_layout` 은 자리와 함께 배율도 1.0 으로 되돌린다(큰 시계 켜짐 상태는 유지).
- `HomeView`: `ScaleGestureDetector` — 시계가 켜져 있을 때만 시작. 핀치 중에는 엔진에만 값을 넣고
  `refresh()` 로 실시간으로 다시 그리며, `onScaleEnd` 에서 `host.onScaleBigClock(scale)` →
  `Store.scaleClock()` 이 문서를 저장한다. 핀치 중·직후(마지막 손가락이 떨어질 때까지)에는
  한 손가락 끌기·탭이 동작하지 않는다(`pinching`·`blocked`).
- 키울수록 위로 자란다 — 원 아래 날짜 25dp 까지 `line1` 위에 두어 `화 16:42` 줄을 덮지 않는다.

### 테스트

- Rust: `big_clock_scale_roundtrip_and_clamp`, `reset_layout_restores_default_clock_size`,
  `big_clock_scale_sets_its_size`, `home_big_clock_scale_command` 4개 추가 — 71개.
- JVM: `home.scaleClock` 1.5배·2.5/0.4 clamp·`S bigscale` 저장·복원·`Core.clockScale`/`setClockScale`
  ·reset 1.0, 13개 추가 — 100개.

### 남은 것

- 실기기(갤럭시 S25)에서 두 손가락 핀치와 앱 제거 창을 직접 확인 — 이 환경에는 에뮬레이터가 없다

## v1.0.3 — 2026-12-16 (versionCode 4)

**1dp 선도 꾹 눌러 끌어 옮길 수 있다 — 선 자유 이동.**

| 항목 | 값 |
| --- | --- |
| APK | `InconvenientHome-v1.0.3.apk` (1,574,466 B = 1538 KB), SHA-256 `0a235032a974a794…015a21de` |
| 패키지 | `com.hsh.inconvenienthome` |
| minSdk / targetSdk | 30 / 34 |
| 서명 | `app/inconvenienthome.jks`, alias `ihome`, PKCS12, 인증서 SHA-256 `d215ee45…acdeea5e` — v1.0.0~v1.0.2 와 같은 키라 덮어 설치된다 |
| 서명 방식 | APK Signature Scheme v3 (`apksigner verify` 통과) |
| Rust 테스트 | 67 통과 (`cargo test --offline -p ih-core`) |
| JVM 테스트 | 87 통과 (PC JVM 에서 `.so` 를 불러 명령 확인) |
| 크기 구성 | 글꼴 다섯 벌 1,288KB(압축) · libihcore.so 211KB(압축) · classes.dex 45KB |

### 고친 것

- **선(line1·line2·line3)이 잡히지 않던 것** — `HomeView.elemAt()` 이 `if ("line".equals(e.kind)) continue;`
  로 선을 처음부터 건너뛰었다. v1.0.1 의 "어떤 글자·선·점이든 꾹 끌기" 와 어긋나던 부분이다.
  이제 **두 단계 탐색**이다: ① 뒤에서부터 글자·시계·점 메뉴를 보고 맞으면 즉시 반환,
  ② 하나도 안 맞았을 때만 뒤에서부터 선을 본다. `boxOf()` 가 높이를 최소 `dp(36)` 으로
  벌려 주므로 1dp 선도 손가락으로 편하게 잡히고, 시계·달력·할 일 글자의 터치는 선에 뺏기지 않는다
  (잡는 자리 계산은 `hitBox()` 로 빼 두었다).
- **선을 짧게 눌러도 빈 곳으로 보지 않는다** — `tap()` 에서 `"line"` 이면 아무 동작 없이 반환한다.
  예전에는 선 자리가 `null` 로 떨어져 위쪽 63% 에서는 엉뚱하게 `onAdd()`(할 일 적기)가 열렸다.
- 선을 옮겨 둔 자리는 다른 요소와 같이 정규화 좌표로 저장된다(`home.move` → 문서 `P` 줄).
  기본 배치의 `line1`·`line2`·`line3` 좌표 덮어쓰기(`layout.rs`)는 그대로 두었다.
- 엔진 `VERSION`·Cargo 패키지 1.0.3, manifest `versionCode 4` / `versionName 1.0.3`.

### 테스트

- Rust: `line_can_be_moved_and_keeps_its_anchor`(옮긴 선의 x·y·by, 높이 0 유지, 길이 그대로),
  `lines_sit_where_the_clock_and_bars_are`(기본 배치에서 세 선이 각 띠의 경계) 2개 추가 — 67개.
- JVM: 선을 `home.move` 로 옮겨 `kind=line`·높이 0·y/by 이동·저장 후 복원·다른 선은 제자리, 8개 추가 — 87개.

### 남은 것

- 실기기(갤럭시 S25)에서 1dp 선을 꾹 눌러 끌어 보는 확인 — 이 환경에는 에뮬레이터가 없다

## v1.0.2 — 2026-12-15 (versionCode 3)

**`업데이트 확인` 크래시 수정 + 새 버전이면 바로 `[다운로드]`.**

| 항목 | 값 |
| --- | --- |
| APK | `InconvenientHome-v1.0.2.apk` (1,574,466 B = 1538 KB), SHA-256 `5b583d51f871da5a…2455deb0` |
| 패키지 | `com.hsh.inconvenienthome` |
| minSdk / targetSdk | 30 / 34 |
| 서명 | `app/inconvenienthome.jks`, alias `ihome`, PKCS12, 인증서 SHA-256 `d215ee45…acdeea5e` — v1.0.0·v1.0.1 과 같은 키라 덮어 설치된다 |
| 서명 방식 | APK Signature Scheme v3 (`apksigner verify` 통과) |
| Rust 테스트 | 65 통과 (`cargo test --offline -p ih-core`) |
| JVM 테스트 | 79 통과 (PC JVM 에서 `.so` 를 불러 명령 확인) |
| 크기 구성 | 글꼴 다섯 벌 1,288KB(압축) · libihcore.so 211KB(압축) · classes.dex 45KB |

### 고친 것

- **크래시** — `SettingsActivity.checkUpdate()` 가 `Updates.check()` 콜백을 받아 백그라운드
  스레드에서 바로 `Dlg.message()` 를 불렀다. `Can't create handler inside thread` 로 앱이 튕겼고,
  v1.0.0·v1.0.1 이 같은 코드였다. 이제 콜백은 `runOnUiThread(...)` 로 넘기고,
  `isFinishing()`·`isDestroyed()` 이면 아무것도 그리지 `return` 한다.
  "목록을 확인합니다…" 창(`updateWait`)을 답이 오면 닫고, `onDestroy` 에서도 닫는다.
- **바로 내려받기** — 새 명령 `update.info`: 첫 줄 `state\tnew\tversion\t1.0.2\tapk_url\t…`,
  그 아래가 사람이 읽을 문장. `json.rs` 에 `State`(new·same·missing·noversion)와
  `UpdateInfo{state, version, notes, apk_url, message}` 를 두고, `update.parse` 는 그 문장 + 주소로
  그대로 남겨 두었다(기존 동작 유지). 화면은 `Updates.Result` 로 나눠 담고,
  `newer() && hasDownload()` 이면 창에 `[닫기] [다운로드]` 두 칸을 붙인다(`Dlg.message` 5인자 판).
  `[다운로드]` 는 `Intent.ACTION_VIEW` 로 `apk_url` 을 연다. 실패하면 주소를 글자로 보인다.
- 엔진 `VERSION`·Cargo 패키지 1.0.2, manifest `versionCode 3` / `versionName 1.0.2`.

### 테스트

- Rust: `update.info` 명령과 `State` 판단 6개 추가(주소는 head 에만, 문장에서는 뺀다).
- JVM: `update.info`·`Updates.Result.parse` 10개 추가 — 실제 JNI 다리를 통해 주소가 버튼까지 도달하는지.

### 남은 것

- 실기기(갤럭시 S25)에서 `설정 → 업데이트 확인` 을 눌러 튕기지 않는지 — 이 환경에는 에뮬레이터가 없다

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
