# 불편한 홈 (Inconvenient Home)

**일부러 불편한, 그래서 눈이 편한 홈 화면.**
검은 바탕에 흰 글자와 1dp 선, 그리고 점 아홉 개. 아이콘도 색도 사진도 없다.

- 패키지 `com.hsh.inconvenienthome` · v1.0.0 (versionCode 1) · minSdk 30 / targetSdk 34
- APK 약 **750KB** (한글 글꼴 두 벌 포함, AndroidX·Kotlin·외부 SDK 0개)
- 두뇌는 **순수 Rust**(`rust/ih-core`, 외부 crate 0개) · 화면은 얇은 Java 껍데기

## 화면

### 1. 홈 (`HomeActivity`)

```
회의        보안          ← 상단 2/3: 2열 할 일 (탭=완료, 길게=수정/삭제, 빈 곳 탭=추가)
온도        현관
실적        약속
추가
───────────────────────  1dp
        화 12:00          ← 5초마다 갱신
───────────────────────  1dp
  달력      마이크     완료
───────────────────────  1dp
 전화     문자     카톡     ⋮⋮⋮
```

- 기본 홈 앱(`CATEGORY_HOME`)과 홈 위젯(`HomeWidget`)을 모두 지원한다.
- `⋮⋮⋮` 은 모든 앱 화면으로 간다.

### 2. 모든 앱 (`AllAppsActivity`)

아이콘 없이 책 한 페이지 같은 문단. 초성 머리글(`ㄱ ㄴ ㄷ`)로 묶고 `·` 로 잇는다.
각 이름을 누르면 그 앱이 열리고, 위 검색창은 초성으로도 찾는다(`ㅋㅋㅇㅌ` → 카카오톡).

### 3. 전화 (`DialerActivity`)

```
  1   2   3
  4   5   6
  7   8   9
  *   0   #   지움
───────────────────────
   010-1234-5678
───────────────────────
  최근    연락처    뒤로
───────────────────────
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

글꼴(고딕/명조) · 홈 앱·전화·문자 기본 앱 지정 · 업데이트 확인 ·
버전(`PackageManager` 에서 읽음) · 엔진 버전.

## 구조 — 판단은 Rust, 그리기는 Java

```
rust/ih-core (외부 crate 0개, std만)
  store.rs   할 일·끝난 일·달력 메모·글꼴을 담은 문서(v1) 파싱·저장
  hangul.rs  초성, 가나다 정렬, 초성 검색(부분 수열)
  time.rs    달력 계산(윤년·요일·월 격자), 기기 시각 → 날짜
  fmt.rs     시계, 전화번호 나누기, 통화·문자 목록, 앱 문단, 통화 시간
  json.rs    updates.json 에서 이 앱 항목만 읽어 새 버전인지 판단
  engine.rs  명령 하나 → 답 하나. 상태(할 일·메모·글꼴·다이얼)를 들고 있다
rust/ih-jni
  libihcore.so — nativeCall(String) 하나만 노출 (JNI glue 는 jni crate)
```

Java 쪽은 Android 가 요구하는 껍데기만 한다: Activity · AppWidgetProvider ·
InCallService · BroadcastReceiver/Service 바인딩, ContentResolver 조회, 화면 그리기.

명령은 한 줄 텍스트다.

```java
Core.call("todo.add\n회의");     // → "v1\nT\t회의\nS\tfont=gothic"
Core.call("home.rows");          // → "회의\t보안"
Core.call("cal.month\n2026\n12\n<ms>\n540");
Core.call("apps\nㅋㅋㅇㅌ\n<이름\t구성요소 줄들>");
```

## 글꼴

- 고딕 **Pretendard** (SIL OFL 1.1), 명조 **나눔명조** (SIL OFL 1.1)
- 한글 2,352자(KS X 1001 음절 + 앱에서 쓰는 글자)로 서브셋해 두 벌 합쳐 원본 4.6MB → 1.3MB
  (APK 안에서는 압축되어 약 520KB)
- 네트워크 없이 바로 뜬다. 설정에서 언제든 바꾼다.

## 빌드

```sh
sh build.sh              # 전체 → dist/InconvenientHome-v1.0.0.apk
sh build.sh --no-rust    # Rust 는 그대로 두고 앱만
```

Gradle 없이 `aapt2 → javac → d8 → zipalign → apksigner` 순서로 만든다.
키스토어는 `app/inconvenienthome.jks` (alias `ihome`, PKCS12), v2·v3 서명.

## 테스트

```sh
sh tools/jvm-test.sh     # cargo test + PC JVM 에서 JNI 다리까지 실제로 확인
```

- Rust 단위 테스트 42개 — 문서 왕복, 초성, 달력 격자, 번호 나누기, 목록 정렬, 다이얼 버퍼, updates.json, 명령 전부
- JVM 테스트 33개 — 같은 엔진을 PC JVM 에서 `.so` 로 불러 명령 33개를 확인

## 아직 안 하는 것 (v1.0.0)

- MMS 는 받지 않는다 (기본 문자 앱의 네 요소 중 WAP PUSH 리시버는 자리만 지킨다)
- 영상 통화·통화 녹음·스팸 차단 없음
- 위젯에서 직접 할 일을 지우거나 추가하지는 않는다 (앱에서 고친다)

## 라이선스

MIT (글꼴은 각자의 OFL — `app/assets/fonts/OFL.txt`)
