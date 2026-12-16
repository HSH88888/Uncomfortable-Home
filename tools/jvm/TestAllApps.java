package com.hsh.inconvenienthome;

/**
 * 모든 앱 문단의 글자 배치 테스트 — PC JVM(v1.0.8).
 *
 * <p>{@link AllAppsText} 는 android 코드가 없는 순수 Java 라 여기서 그대로 돌린다.
 * 진짜 Rust 엔진({@link Core#apps})이 준 줄을 넣어, 초성이 앱 목록과 <b>같은 줄</b>에
 * 오는지와 앱 이름마다 링크가 걸릴 자리([start, end))가 맞는지 본다.
 *
 * <p>빌드: {@code sh tools/jvm-test.sh}
 */
public final class TestAllApps {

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

    private static void eq(int actual, int expected, String what) {
        boolean ok = actual == expected;
        if (!ok) {
            System.out.println("FAIL  " + what + "\n   기대: " + expected + "\n   실제: " + actual);
            failed++;
        } else {
            passed++;
        }
    }

    /** 묶음마다 [headEnd, 첫 앱 start) 가 정확히 빈칸 두 칸이고, 앱 이름 자리가 글자와 같은지. */
    private static void checkLayout(AllAppsText.Layout lay) {
        String t = lay.text;
        for (int g = 0; g < lay.groups.size(); g++) {
            AllAppsText.Group gr = lay.groups.get(g);
            String tag = "묶음 " + g + "(" + gr.head + ")";
            eq(t.substring(gr.headStart, gr.headEnd), gr.head, tag + ": 초성 자리");
            if (g > 0) {
                eq(String.valueOf(t.charAt(gr.headStart - 1)), "\n", tag + ": 묶음 앞은 줄바꿈");
            }
            check(gr.items.size() > 0, tag + ": 앱이 하나 이상 있다");
            int expect = gr.headEnd + AllAppsText.HEAD_GAP.length();
            for (int i = 0; i < gr.items.size(); i++) {
                AllAppsText.Item it = gr.items.get(i);
                eq(t.substring(it.start, it.end), it.name, tag + ": " + it.name + " 자리 글자");
                if (i == 0) {
                    eq(it.start, expect, tag + ": 초성 뒤 " + AllAppsText.HEAD_GAP.length() + "칸 뒤에 첫 앱");
                    eq(t.substring(gr.headEnd, it.start), AllAppsText.HEAD_GAP,
                            tag + ": 초성과 첫 앱 사이는 빈칸 두 칸");
                } else {
                    AllAppsText.Item prev = gr.items.get(i - 1);
                    eq(t.substring(prev.end, it.start), AllAppsText.ITEM_SEP,
                            tag + ": " + prev.name + " 와 " + it.name + " 사이는 \" · \"");
                    check(it.start > prev.end, tag + ": 링크 자리가 겹치지 않는다");
                }
            }
        }
    }

    public static void main(String[] args) {
        check(Core.ok(), "엔진(libihcore.so)을 읽었다");

        // ── 1. 초성은 앱 목록과 같은 줄에 온다 (v1.0.8) ──
        AllAppsText.Layout lay = AllAppsText.layout(new String[]{
                "H\tㄱ", "I\t갤러리 · 계산기 · 고음질 녹음",
                "H\tㄴ", "I\t뉴스",
                "H\tㄷ", "I\t드라이브"
        });
        eq(lay.text, "ㄱ  갤러리 · 계산기 · 고음질 녹음\nㄴ  뉴스\nㄷ  드라이브",
                "초성과 앱 이름이 한 줄에 이어진다 — 초성 뒤 공백 2칸");
        eq(lay.groups.size(), 3, "묶음 셋");
        check(!lay.text.contains("ㄱ\n") && !lay.text.contains("ㄴ\n") && !lay.text.contains("ㄷ\n"),
                "초성 바로 뒤에 줄바꿈이 없다");
        eq(lay.text.split("\n", -1).length, 3, "묶음마다 한 줄(그룹 간 줄바꿈은 유지)");
        checkLayout(lay);

        // ── 2. 자리 값 — 초성은 회색, 앱 이름마다 링크가 걸릴 자리 ──
        eq(lay.groups.get(0).headStart, 0, "첫 초성은 0번 자리");
        eq(lay.groups.get(0).headEnd, 1, "초성은 한 글자 — 뒤의 빈칸은 초성 색에 묶지 않는다");
        eq(lay.groups.get(0).items.size(), 3, "ㄱ 묶음에 앱 셋");
        eq(lay.groups.get(0).items.get(0).name, "갤러리", "첫 앱 이름");
        eq(lay.groups.get(0).items.get(0).start, 3, "갤러리는 3번 자리(ㄱ + 빈칸 둘)");
        eq(lay.groups.get(0).items.get(0).end, 6, "갤러리는 [3, 6)");
        eq(lay.groups.get(1).headStart, 22, "ㄴ 묶음은 줄바꿈 다음");
        eq(lay.text.charAt(lay.groups.get(1).headStart - 1), '\n', "ㄴ 앞은 줄바꿈");

        // ── 3. 진짜 엔진(Core.apps)이 준 줄로 ──
        String raw = "카카오톡\tcom.kakao.talk\n갤러리\tcom.a\n계산기\tcom.b";
        AllAppsText.Layout real = AllAppsText.layout(Core.apps("", raw));
        eq(real.text, "ㄱ  갤러리 · 계산기\nㅋ  카카오톡", "엔진 정렬 그대로 초성과 한 줄에");
        eq(real.groups.size(), 2, "엔진: 묶음 둘");
        checkLayout(real);

        AllAppsText.Layout found = AllAppsText.layout(Core.apps("ㅋㅋㅇㅌ", raw));
        eq(found.text, "ㅋ  카카오톡", "초성 검색 결과도 초성과 같은 줄");
        eq(found.groups.size(), 1, "검색: 묶음 하나");
        eq(found.groups.get(0).items.size(), 1, "검색: 앱 하나");
        checkLayout(found);

        // ── 4. 빈 결과 — 화면이 "앱이 없습니다" / "찾은 앱이 없습니다" 로 채운다 ──
        AllAppsText.Layout none = AllAppsText.layout(Core.apps("zzzz", raw));
        eq(none.text, "", "찾은 앱이 없으면 글자도 없다");
        eq(none.groups.size(), 0, "찾은 앱이 없으면 묶음도 없다");
        AllAppsText.Layout empty = AllAppsText.layout(new String[0]);
        eq(empty.text, "", "줄이 없으면 글자도 없다");
        eq(empty.groups.size(), 0, "줄이 없으면 묶음도 없다");

        // ── 5. 이름 하나짜리 묶음 · 머리글 없는 앱 줄 ──
        AllAppsText.Layout one = AllAppsText.layout(new String[]{"H\tㄷ", "I\t드라이브"});
        eq(one.text, "ㄷ  드라이브", "하나짜리 묶음도 같은 줄");
        checkLayout(one);
        AllAppsText.Layout bare = AllAppsText.layout(new String[]{"I\t드라이브"});
        eq(bare.text, "드라이브", "머리글이 없어도 앱 이름은 잃지 않는다");
        eq(bare.groups.get(0).headEnd - bare.groups.get(0).headStart, 0, "머리글 없는 묶음의 초성 자리는 빈 범위");
        eq(bare.groups.get(0).items.get(0).start, 0, "머리글이 없으면 첫 글자부터 링크");
        eq(bare.groups.get(0).items.get(0).end, 4, "머리글이 없으면 '드라이브' 네 글자");

        System.out.println();
        System.out.println("모든 앱 문단 테스트: " + passed + " 통과, " + failed + " 실패");
        if (failed > 0) System.exit(1);
    }
}
