# 테스트용 안드로이드 스텁

기기 없이 PC JVM 에서 **진짜 `HomeView`** 를 돌려 보기 위한 최소한의 `android.*` 클래스다.
`tools/jvm-test.sh` 만 이 폴더를 컴파일하며, APK 에는 들어가지 않는다(`build.sh` 는 `app/src` 만 본다).

- `View` 는 `layout(w, h)` 로 화면 크기를 정하고 `draw(canvas)` 로 `onDraw` 를 부른다 — 기기의
  측정·배치 대신이다.
- `Canvas` 는 그려진 글자와 색, 사각형을 모아 둔다 — 회색(`Ui.BLOCKED`) 판정을 눈이 아니라 값으로 본다.
- `TextPaint.measureText` 는 글자 폭을 `글자수 × 크기 × 0.55` 로 어림한다(폰트가 없다).
  그래서 테스트에서 글자 영역은 실제 기기와 픽셀이 다르지만, **규칙**(겹치면 회색·누를 수 없음)은 같다.
- `MotionEvent.obtain(action, x, y, time)` 으로 손가락을 흉내낸다.
- 두 손가락 핀치(`ScaleGestureDetector`)는 흉내내지 않는다 — 시계 크기는 엔진 명령으로 바꾼다.
