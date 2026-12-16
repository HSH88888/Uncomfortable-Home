package com.hsh.inconvenienthome;

import java.util.ArrayList;
import java.util.List;

/**
 * 모든 앱 문단의 글자 배치 — 순수 Java(v1.0.8).
 *
 * <p>엔진({@link Core#apps})은 묶음마다 머리글 줄 {@code "H\t초성"} 과 앱 줄
 * {@code "I\t이름 · 이름"} 을 따로 돌려준다. 화면은 그 둘을 <b>한 줄</b>로 잇는다 —
 * {@code "ㄱ  갤러리 · 계산기 · 고음질 녹음"}. v1.0.7 까지는 초성 뒤에 줄바꿈을 넣어
 * 초성이 앱 목록 윗줄에 따로 떠 있었다.
 *
 * <p>글자를 어떤 순서로 잇고, 초성과 앱 이름이 문단의 몇 번째 자리인지는 여기서 정한다.
 * {@link AllAppsActivity} 는 그 자리에 색(초성은 회색)과 링크만 입힌다.
 * android 코드가 없어 PC JVM 테스트({@code tools/jvm/TestAllApps.java})에서 그대로 돌린다.
 */
final class AllAppsText {

    /** 초성 뒤에 두는 빈칸 — 앱 이름과 붙지 않게 띄어 쓴다. */
    static final String HEAD_GAP = "  ";

    /** 앱 이름 사이에 두는 구분자 — 엔진이 쓰는 것과 같은 " · ". */
    static final String ITEM_SEP = " · ";

    /** 앱 이름 하나 — 문단에서 [start, end) 자리. */
    static final class Item {
        final String name;
        final int start;
        final int end;

        Item(String name, int start, int end) {
            this.name = name;
            this.start = start;
            this.end = end;
        }
    }

    /** 초성 하나로 묶인 묶음 — 초성의 자리 [headStart, headEnd) 와 그 뒤에 이은 앱들. */
    static final class Group {
        final String head;
        final int headStart;
        final int headEnd;
        final List<Item> items = new ArrayList<>();

        Group(String head, int headStart, int headEnd) {
            this.head = head;
            this.headStart = headStart;
            this.headEnd = headEnd;
        }
    }

    /** 문단 전체 — 잇는 글자와 묶음들. */
    static final class Layout {
        final String text;
        final List<Group> groups;

        Layout(String text, List<Group> groups) {
            this.text = text;
            this.groups = groups;
        }
    }

    private AllAppsText() {
    }

    /**
     * 엔진의 줄들({@code "H\t초성"} · {@code "I\t이름 · 이름"}) → 문단.
     *
     * <p>묶음 사이에는 줄바꿈 하나, 초성과 그 묶음의 앱 이름 사이에는 {@link #HEAD_GAP} 두 칸.
     * 앱 이름 사이에는 {@link #ITEM_SEP}. 한 묶음이 한 줄을 넘기면 화면(TextView)이 저절로
     * 접는다.
     */
    static Layout layout(String[] lines) {
        StringBuilder sb = new StringBuilder();
        List<Group> groups = new ArrayList<>();
        Group cur = null;
        if (lines != null) {
            for (String line : lines) {
                if (line == null) continue;
                if (line.startsWith("H\t")) {
                    String head = line.substring(2);
                    if (sb.length() > 0) sb.append('\n');
                    int hs = sb.length();
                    sb.append(head);
                    int he = sb.length();
                    sb.append(HEAD_GAP);
                    cur = new Group(head, hs, he);
                    groups.add(cur);
                } else if (line.startsWith("I\t")) {
                    if (cur == null) {
                        // 엔진은 묶음 머리글을 늘 먼저 주지만, 없이 와도 글자는 잃지 않는다.
                        if (sb.length() > 0) sb.append('\n');
                        int p = sb.length();
                        cur = new Group("", p, p);
                        groups.add(cur);
                    }
                    String[] names = line.substring(2).split(" · ");
                    for (int i = 0; i < names.length; i++) {
                        if (i > 0) sb.append(ITEM_SEP);
                        int s = sb.length();
                        sb.append(names[i]);
                        cur.items.add(new Item(names[i], s, sb.length()));
                    }
                }
            }
        }
        return new Layout(sb.toString(), groups);
    }
}
