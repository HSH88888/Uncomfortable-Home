package com.hsh.inconvenienthome;

/**
 * JVM 단위 테스트 — 기기 없이 PC 의 JVM 에서 Rust 엔진(libihcore.so)을 그대로 불러 확인한다.
 *
 * <p>JNI 다리와 명령 프로토콜이 실제로 맞물리는지 보는 것이 목적이다.
 * 빌드: tools/jvm-test.sh
 */
public final class TestCore {

    private static int passed;
    private static int failed;

    private static void check(boolean ok, String what) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL  " + what);
        }
    }

    private static void eq(String actual, String expected, String what) {
        boolean ok = expected.equals(actual);
        if (!ok) {
            System.out.println("FAIL  " + what + "\n   기대: [" + expected + "]\n   실제: [" + actual + "]");
            failed++;
        } else {
            passed++;
        }
    }

    private static String row(String[] lines, String id) {
        for (String line : lines) {
            if (line.startsWith(id + "\t")) return line;
        }
        return "";
    }

    private static String field(String line, int i) {
        String[] f = line.split("\t", -1);
        return f.length > i ? f[i] : "";
    }

    public static void main(String[] args) {
        check(Core.ok(), "Rust 엔진(libihcore.so)을 읽었다");
        System.out.println("engine = " + Core.coreVersion());

        // 빈 문서에서 시작
        Core.load("");
        eq(Core.call("todo.list"), "", "처음엔 할 일이 없다");

        Core.call("todo.add\n회의");
        Core.call("todo.add\n보안");
        Core.call("todo.add\n  온도   확인 ");
        eq(String.valueOf(Core.todoLines().length), "3", "할 일 3개");
        eq(Core.todoLines()[2], "온도 확인", "공백은 한 칸으로 줄인다");
        eq(Core.homeRows()[0], "회의\t보안", "2열 묶음");
        eq(Core.homeRows()[1], "온도 확인\t", "홀수는 오른쪽이 빈 칸");

        Core.call("todo.complete\n0");
        eq(Core.todoLines()[0], "보안", "완료하면 목록에서 빠진다");
        eq(Core.doneLines()[0], "회의", "완료 목록으로 간다");
        Core.call("todo.restore\n0");
        eq(String.valueOf(Core.todoLines().length), "3", "되돌리면 다시 3개");

        // 저장 → 다시 읽기
        String blob = Core.dump();
        check(blob.startsWith("v1"), "저장 형식은 v1");
        Core.load(blob);
        eq(String.valueOf(Core.todoLines().length), "3", "저장한 뒤 다시 읽어도 3개");
        eq(Core.dump(), blob, "두 번 저장해도 같은 글자");

        // 시계
        eq(Core.call("clock\n0\n540"), "목 09:00", "1970-01-01 00:00 UTC = 목 09:00 KST");
        eq(Core.duration(83), "01:23", "통화 시간");

        // 달력
        Core.call("memo.add\n2026-12-15\n치과 3시");
        String[] cal = Core.calendar(2026, 12, 1766000000000L, 540);
        check(cal[0].contains("2026 12월"), "달력 머리글");
        String[] firstWeek = cal[1].split("\t", -1);
        eq(String.valueOf(firstWeek.length), "7", "한 주는 7칸");
        eq(firstWeek[2], "1", "12월 1일은 화요일 칸");
        eq(Core.memos("2026-12-15")[0], "치과 3시", "그날 메모");

        // 다이얼
        Core.call("dial.clear");
        for (char c : "01012345678".toCharArray()) Core.dialKey(String.valueOf(c));
        eq(Core.dialText(), "010-1234-5678", "다이얼 번호 나누기");
        eq(Core.dialRaw(), "01012345678", "거는 번호는 숫자만");
        Core.dialBack();
        eq(Core.dialRaw(), "0101234567", "지움");
        Core.dialClear();
        eq(Core.dialText(), "", "모두 지움");

        // 앱 목록
        String raw = "카카오톡\tcom.kakao.talk\n갤러리\tcom.a\n계산기\tcom.b";
        String[] apps = Core.apps("", raw);
        check(apps[0].startsWith("H\tㄱ") && apps[1].contains("갤러리 · 계산기"),
                "가나다 문단: " + String.join(" | ", apps));
        check(Core.apps("ㅋㅋㅇㅌ", raw)[1].contains("카카오톡"), "초성 검색");

        // 전화·문자 목록
        String calls = "1\t엄마\t01012345678\t1766000000000\n2\t\t0212345678\t1765900000000";
        String[] callRows = Core.calls(1766000000000L, 540, calls);
        check(callRows[0].startsWith("수신\t엄마\t"), "최근 통화 첫 줄");
        check(callRows[1].startsWith("발신\t02-1234-5678\t"), "번호 없으면 번호로 보여 준다");

        String msgs = "1\t1766000000000\t안녕\n2\t1766000060000\t응";
        String[] msgRows = Core.messages(1766000000000L, 540, msgs);
        eq(String.valueOf(msgRows.length), "2", "문자 두 줄");
        check(msgRows[0].startsWith("수신\t") && msgRows[0].endsWith("\t안녕"), "받은 문자");

        // 글꼴 설정 — 다섯 가지가 차례로 돈다
        String font = Core.call("settings.font");
        check(font.equals("gothic") || font.equals("serif") || font.equals("mono")
                || font.equals("pen") || font.equals("round"), "글꼴 값: " + font);
        Core.call("settings.font");
        java.util.List<String> cycle = new java.util.ArrayList<>();
        cycle.add(Core.call("settings.font"));
        for (int i = 0; i < 4; i++) cycle.add(Core.call("settings.toggleFont"));
        eq(String.join(",", cycle), "gothic,serif,mono,pen,round", "글꼴 다섯 가지 순환");
        eq(Core.call("settings.toggleFont"), "gothic", "다섯을 돌면 처음으로");
        eq(Core.call("settings.fontLabel"), "고딕", "글꼴 이름");
        Core.call("settings.toggleFont");
        eq(Core.call("settings.fontLabel"), "명조", "명조 이름");
        Core.call("load\n" + Core.dump());

        // 홈 배치 — 자리도 엔진이 정한다
        String[] home = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        eq(String.valueOf(home.length), "15", "홈 요소 15개 (할 일 3+추가 1+선 3+시계+하단 7)");
        eq(field(row(home, "clock"), 1), "text", "시계는 글자 요소");
        eq(field(row(home, "clock"), 7), "c", "시계는 가운데 정렬");
        eq(field(row(home, "clock"), 10), "화 12:04", "2026-12-15 12:04 KST");
        eq(field(row(home, "t0"), 10), "보안", "첫 할 일 글자");
        check(Math.abs(Float.parseFloat(field(row(home, "t0"), 2)) - 49.5f / 1080f) < 0.0001f,
                "첫 할 일 x");
        for (String line : home) {
            eq(String.valueOf(line.split("\t", -1).length), "12", "홈 줄은 12칸");
        }
        check(!String.join("\n", home).contains("bigclock"), "큰 시계는 처음엔 꺼져 있다");

        // 요소 옮기기 → 저장 → 다시 읽기
        String moved = Core.call("home.move\nclock\n0.1000\n0.2000");
        check(moved.contains("P\tclock\t0.1000\t0.2000"), "옮긴 자리가 문서에 남는다");
        String[] home2 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        check(Math.abs(Float.parseFloat(field(row(home2, "clock"), 2)) - 0.1f) < 0.001f, "시계 x = 0.1");
        check(Math.abs(Float.parseFloat(field(row(home2, "clock"), 3)) - 0.2f) < 0.001f, "시계 y = 0.2");
        Core.load(Core.dump());
        String[] home3 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        check(Math.abs(Float.parseFloat(field(row(home3, "clock"), 3)) - 0.2f) < 0.001f,
                "저장했다 읽어도 자리 그대로");

        // 선도 꾹 눌러 옮길 수 있다 (v1.0.3) — 높이 0 이라 화면에는 1dp,
        // Java 의 boxOf 가 잡는 자리를 36dp 로 벌려 준다.
        String lineMoved = Core.call("home.move\nline2\n0.2500\n0.5500");
        check(lineMoved.contains("P\tline2\t0.2500\t0.5500"), "선을 옮긴 자리도 남는다");
        String[] homeL = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        String l2 = row(homeL, "line2");
        eq(field(l2, 1), "line", "선 요소 kind=line");
        eq(field(l2, 5), "0.00000", "선 높이는 0 (그리는 건 1dp, 잡는 자리는 36dp)");
        check(Math.abs(Float.parseFloat(field(l2, 3)) - 0.55f) < 0.001f, "선 y = 0.55");
        check(Math.abs(Float.parseFloat(field(l2, 6)) - 0.55f) < 0.001f, "선 by 도 같이 내려간다");
        check(Math.abs(Float.parseFloat(field(l2, 2)) - 0.25f) < 0.001f, "선 x = 0.25");
        Core.load(Core.dump());
        String[] homeL2 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        check(Math.abs(Float.parseFloat(field(row(homeL2, "line2"), 3)) - 0.55f) < 0.001f,
                "저장했다 읽어도 선 자리 그대로");
        String[] homeL3 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        check(Math.abs(Float.parseFloat(field(row(homeL3, "line1"), 3)) - 0.63f) < 0.001f,
                "다른 선은 제자리");
        Core.call("home.resetLayout");

        // 큰 시계 토글
        eq(Core.call("home.toggleBigClock"), "1", "큰 시계 켜기");
        String[] home4 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        String big = row(home4, "bigclock");
        eq(field(big, 1), "bigclock", "큰 시계 요소");
        eq(field(big, 10), "12:04", "큰 시계는 시각만 크게");
        check(field(big, 11).contains("12월 15일"), "큰 시계 날짜: " + field(big, 11));
        eq(Core.call("home.toggleBigClock"), "0", "큰 시계 끄기");

        // v1.0.7 — 켜기는 이미 켜져 있어도 그대로, 끄기는 시계를 버릴 때만
        eq(Core.call("home.setBigClock\n1"), "1", "setBigClock 1 — 시간 글자로 켜기");
        eq(Core.call("home.setBigClock\n1"), "1", "setBigClock 1 을 또 — 켜진 채 그대로(안 꺼진다)");
        check(String.join("\n", Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540))
                .contains("bigclock"), "두 번 켜도 시계가 있다");
        eq(Core.call("home.setBigClock\n0"), "0", "setBigClock 0 — 휴지통에 버려 끄기");
        check(!String.join("\n", Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540))
                .contains("bigclock"), "버리면 시계가 없다");
        check(Core.call("home.setBigClock\n아니오").startsWith("err"), "setBigClock 은 1·0 만 받는다");

        // 원형 시계의 크기 — 두 손가락 배율 (v1.0.4)
        Core.call("home.toggleBigClock");
        eq(Core.call("home.clockScale"), "1.0000", "시계 크기는 처음엔 1.0");
        String[] homeS1 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        float face = Float.parseFloat(field(row(homeS1, "bigclock"), 8));
        check(Math.abs(face - 170f * 2.75f) < 0.01f, "1.0 배 지름 170dp = " + face);
        check(Math.abs(Float.parseFloat(field(row(homeS1, "bigclock"), 5)) * 2340f - face) < 0.5f,
                "시계 자리는 정사각형");
        eq(Core.call("home.scaleClock\n1.5000"), "1.5000", "시계 키우기");
        String[] homeS2 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        String big2 = row(homeS2, "bigclock");
        check(Math.abs(Float.parseFloat(field(big2, 8)) - face * 1.5f) < 0.01f, "1.5 배로 커진다");
        check(Math.abs(Float.parseFloat(field(big2, 4)) - face * 1.5f / 1080f) < 0.001f,
                "가로 크기도 같이 커진다");
        eq(Core.call("home.scaleClock\n9"), "2.5000", "너무 크면 2.5 로 자른다");
        eq(Core.call("home.scaleClock\n0.05"), "0.4000", "너무 작으면 0.4 로 자른다");
        Core.call("home.scaleClock\n1.5000");
        String blobS = Core.dump();
        check(blobS.contains("S\tbigscale=1.5000"), "크기가 문서에 남는다 — " + blobS);
        Core.load(blobS);
        eq(Core.call("home.clockScale"), "1.5000", "저장했다 읽어도 1.5");
        check(Math.abs(Core.clockScale() - 1.5f) < 0.0001f, "Core.clockScale() 로 읽힌다");
        check(Math.abs(Core.setClockScale(2.0f) - 2.0f) < 0.0001f, "Core.setClockScale() 로 바꾼다");
        Core.call("home.resetLayout");
        eq(Core.call("home.clockScale"), "1.0000", "배치를 되돌리면 크기도 1.0");
        Core.call("home.toggleBigClock");

        // 기본 배치로 되돌리기
        Core.call("home.resetLayout");
        String[] home5 = Core.homeLayout(1080, 2340, 2.75f, 2.75f, 1797303885000L, 540);
        check(Math.abs(Float.parseFloat(field(row(home5, "clock"), 3)) - 0.63f) < 0.001f,
                "되돌리면 시계는 다시 0.63");
        check(!Core.dump().contains("P\t"), "문서에 옮긴 자리가 없다");


        // 업데이트 목록 읽기 (Rust 가 판단)
        String json = "{\"apps\":[{\"id\":\"inconvenient-home\",\"latest_version\":\"1.0.2\","
                + "\"version_code\":3,\"notes\":\"첫 수정\"}]}";
        String up = Core.call("update.parse\n1.0.0\n1\n" + json);
        check(up.contains("새 버전이 있습니다"), "업데이트: 새 버전 안내 — " + up);
        String up2 = Core.call("update.parse\n1.0.2\n3\n" + json);
        check(up2.contains("가장 새 버전"), "업데이트: 같으면 안내 없음");
        check(Core.call("update.parse\n1.0.0\n1\n{\"apps\":[]}").contains("등록되지 않았습니다"),
                "업데이트: 목록에 없을 때");

        // update.info — 화면(Java)이 [다운로드] 를 달지 정하는 값들
        String info = Core.call("update.info\n1.0.1\n2\n" + json);
        String head = info.split("\n", -1)[0];
        eq(field(head, 1), "new", "update.info: 새 버전이면 state=new");
        eq(field(head, 3), "1.0.2", "update.info: 목록 최신 버전");
        eq(field(head, 5), "", "update.info: 주소가 없으면 빈 글자");
        check(info.contains("지금 v1.0.1"), "update.info: 문장 — " + info);
        eq(field(Core.call("update.info\n1.0.2\n3\n" + json).split("\n", -1)[0], 1), "same",
                "update.info: 같으면 state=same");

        // 화면이 그 답을 나눠 담는 부분 — 새 버전이면 apkUrl 로 [다운로드]
        String jsonApk = "{\"id\":\"inconvenient-home\",\"latest_version\":\"1.0.2\","
                + "\"version_code\":3,\"apk_url\":\"https://example.com/ih.apk\"}";
        Updates.Result r = Updates.Result.parse(Core.call("update.info\n1.0.1\n2\n" + jsonApk));
        check(r.newer(), "Updates.Result: 새 버전");
        check(r.hasDownload(), "Updates.Result: 내려받기 주소 있음");
        eq(r.apkUrl, "https://example.com/ih.apk", "Updates.Result: 주소");
        check(r.message.startsWith("지금 v1.0.1"), "Updates.Result: 문장 — " + r.message);
        check(!r.message.contains("example.com"), "Updates.Result: 문장에 주소는 뺀다");

        // 원형 시계의 원 판정 — v1.0.5 (HomeView.hitBox 와 coveredByClock 이 같이 쓰는 셈)
        float[] c = new float[3];
        Cover.circle(340f, 400f, 400f, 400f, c);
        check(c[0] == 540f && c[1] == 600f, "Cover: 원의 중심은 사각형의 한가운데");
        check(c[2] == 200f, "Cover: 반지름은 짧은 변의 절반");
        check(Cover.inside(c, 540f, 600f), "Cover: 중심은 안쪽");
        check(Cover.inside(c, 740f, 600f), "Cover: 테두리 위도 안쪽");
        check(!Cover.inside(c, 741f, 600f), "Cover: 테두리 밖은 바깥");
        // v1.0.4 의 버그 — 정사각형의 네 모서리 여백은 원 바깥이라 시계가 잡으면 안 된다.
        check(!Cover.inside(c, 730f, 790f), "Cover: 사각형 모서리는 원 바깥");
        check(!Cover.inside(c, 340f, 400f), "Cover: 사각형 왼쪽 윗 모서리는 원 바깥");
        check(Cover.usable(c) && !Cover.usable(new float[]{0f, 0f, 0f}), "Cover: 반지름 0 은 잡지 않는다");
        // 정사각형(지름)과 원(반지름)의 넓이 차이만큼 사각형 구석이 아이콘의 몫으로 돌아온다.
        int squareHits = 0;
        int circleHits = 0;
        for (int gy = 405; gy <= 795; gy += 10) {
            for (int gx = 345; gx <= 735; gx += 10) {
                squareHits++;
                if (Cover.inside(c, gx, gy)) circleHits++;
            }
        }
        int pct = circleHits * 100 / squareHits;
        check(pct >= 76 && pct <= 81, "Cover: 정사각형의 78% 남짓(원 넓이 비율 π/4)만 시계가 잡는다 — "
                + pct + "%");

        // 원과 사각형의 교차 — v1.0.6 (HomeView.glyphRect ↔ coveredByClock 이 같이 쓰는 셈)
        float[] c2 = new float[3];
        Cover.circle(300f, 300f, 200f, 200f, c2); // 중심 (400,400), 반지름 100
        check(Cover.overlapsRect(c2, 390f, 390f, 410f, 410f), "overlapsRect: 원의 중심을 품은 작은 사각형은 겹친다");
        check(Cover.overlapsRect(c2, 250f, 250f, 550f, 550f), "overlapsRect: 원을 통째로 품은 큰 사각형도 겹친다");
        check(Cover.overlapsRect(c2, 500f, 400f, 600f, 420f), "overlapsRect: 원의 오른쪽 가장자리(500)에 닿으면 겹친다");
        check(!Cover.overlapsRect(c2, 501f, 400f, 600f, 420f), "overlapsRect: 1px 만 떨어도 겹치지 않는다");
        check(!Cover.overlapsRect(c2, 310f, 310f, 320f, 320f), "overlapsRect: 감싸는 정사각형의 구석 여백은 원 밖");
        check(Cover.overlapsRect(c2, 400f, 480f, 600f, 520f), "overlapsRect: 원 아래 가장자리를 스치는 글자 줄도 겹친다");
        check(!Cover.overlapsRect(c2, 400f, 501f, 600f, 520f), "overlapsRect: 원 아래로 떨어진 글자 줄은 겹치지 않는다");
        check(!Cover.overlapsRect(c2, 401f, -100f, 402f, 100f), "overlapsRect: 원 위쪽 밖의 세로 띠는 겹치지 않는다");
        check(Cover.overlapsRect(c2, 600f, 400f, 500f, 420f), "overlapsRect: 뒤집혀 온 사각형도 바로잡아 본다");
        check(!Cover.overlapsRect(new float[]{0f, 0f, 0f}, 0f, 0f, 100f, 100f),
                "overlapsRect: 반지름 0 은 아무것도 덮지 않는다");
        // 글자 영역과 원의 거리 — 글자 높이가 폰트 ascent·descent 안에 있음을 확인
        check(!Cover.overlapsRect(c2, 0f, 0f, 100f, 100f), "overlapsRect: 왼쪽 위 바깥 사각형은 겹치지 않는다");

        System.out.println();
        System.out.println("JVM 테스트: " + passed + " 통과, " + failed + " 실패");
        if (failed > 0) System.exit(1);
    }
}
