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

        // 글꼴 설정
        String font = Core.call("settings.font");
        check(font.equals("gothic") || font.equals("serif"), "글꼴 값: " + font);
        String next = Core.call("settings.toggleFont");
        check(!next.equals(font), "글꼴 전환");


        // 업데이트 목록 읽기 (Rust 가 판단)
        String json = "{\"apps\":[{\"id\":\"inconvenient-home\",\"latest_version\":\"1.0.2\","
                + "\"version_code\":3,\"notes\":\"첫 수정\"}]}";
        String up = Core.call("update.parse\n1.0.0\n1\n" + json);
        check(up.contains("새 버전이 있습니다"), "업데이트: 새 버전 안내 — " + up);
        String up2 = Core.call("update.parse\n1.0.2\n3\n" + json);
        check(up2.contains("가장 새 버전"), "업데이트: 같으면 안내 없음");
        check(Core.call("update.parse\n1.0.0\n1\n{\"apps\":[]}").contains("등록되지 않았습니다"),
                "업데이트: 목록에 없을 때");

        System.out.println();
        System.out.println("JVM 테스트: " + passed + " 통과, " + failed + " 실패");
        if (failed > 0) System.exit(1);
    }
}
