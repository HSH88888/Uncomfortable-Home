package com.hsh.inconvenienthome;

import android.content.Context;
import android.graphics.Canvas;
import android.text.TextPaint;
import android.view.MotionEvent;

/**
 * 기기 없이 PC JVM 에서 <b>진짜 {@link HomeView}</b> 를 돌려 보는 테스트 — v1.0.7.
 *
 * <p>얇은 안드로이드 스텁(`tools/jvm/stubs`)과 진짜 Rust 엔진(`libihcore.so`) 위에서 화면을
 * 실제로 그리고, 손가락 사건을 보낸다. 눈이 아니라 값으로 확인한다:
 *
 * <ul>
 *   <li>그려진 글자의 색({@link Ui#BLOCKED} 회색인가) ↔ 그 자리를 눌렀을 때 그 요소의 동작이
 *       불리는가 — 회색이면 절대 안 눌리고, 시계와 겹치면 무조건 회색 (1:1)</li>
 *   <li>할 일이나 원형 시계를 끌 때만 휴지통이 나타나고, 휴지통 위에 놓으면 할 일은
 *       {@code onDeleteTodo}, 시계는 {@code onHideBigClock}, 밖에 놓으면 {@code onMove}</li>
 *   <li>시간 글자는 켜기만 하고(두 번 눌러도 켜진 채), 원형 시계를 짧게 눌러도 아무 일 없다(v1.0.7)</li>
 *   <li>제자리 꾹 누르기(12dp 안쪽 흔들림)는 끌기가 아니라 {@code onEdit}</li>
 * </ul>
 *
 * <p>폰트가 없으므로 글자 폭은 {@link TextPaint} 스텁이 어림한다(글자수×크기×0.55).
 * 기기의 픽셀과는 다르지만 "글자가 놓인 사각형"이라는 규칙은 같다.
 *
 * <p>빌드: {@code sh tools/jvm-test.sh}
 */
public final class TestHomeView {

    private static final int W = 1080;
    private static final int H = 2340;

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

    private static void eq(int actual, int expected, String what) {
        boolean ok = actual == expected;
        if (!ok) {
            System.out.println("FAIL  " + what + "\n   기대: " + expected + "\n   실제: " + actual);
            failed++;
        } else {
            passed++;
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

    // ── 화면에 부르는 일을 기록하는 Host ──────────────────
    private static final class Rec implements HomeView.Host {
        String last;
        int index = -1;
        int moves;
        int deletes;
        int edits;
        int completes;
        int shows;
        int hides;
        String movedId;

        public void onAdd() {
            last = "add";
        }

        public void onComplete(int i) {
            last = "complete";
            index = i;
            completes++;
        }

        public void onEdit(int i) {
            last = "edit";
            index = i;
            edits++;
        }

        public void onCalendar() {
            last = "calendar";
        }

        public void onMic() {
            last = "mic";
        }

        public void onDone() {
            last = "done";
        }

        public void onDialer() {
            last = "dialer";
        }

        public void onSms() {
            last = "sms";
        }

        public void onKakao() {
            last = "kakao";
        }

        public void onAllApps() {
            last = "allapps";
        }

        public void onShowBigClock() {
            // HomeActivity → Store.showBigClock 과 같은 일 — 엔진에 켜기만 부탁한다.
            last = "show";
            shows++;
            Core.call("home.setBigClock\n1");
        }

        public void onHideBigClock() {
            // HomeActivity → Store.hideBigClock 과 같은 일.
            last = "hide";
            hides++;
            Core.call("home.setBigClock\n0");
        }

        public void onMove(String id, float x, float y) {
            last = "move";
            movedId = id;
            moves++;
        }

        public void onDeleteTodo(int i) {
            last = "delete";
            index = i;
            deletes++;
        }

        public void onScaleBigClock(float scale) {
            last = "scale";
        }
    }

    // ── 손가락 ──────────────────────────────────────────
    private static void down(HomeView v, float x, float y, long t) {
        v.onTouchEvent(MotionEvent.obtain(MotionEvent.ACTION_DOWN, x, y, t));
    }

    private static void move(HomeView v, float x, float y, long t) {
        v.onTouchEvent(MotionEvent.obtain(MotionEvent.ACTION_MOVE, x, y, t));
    }

    private static void up(HomeView v, float x, float y, long t) {
        v.onTouchEvent(MotionEvent.obtain(MotionEvent.ACTION_UP, x, y, t));
    }

    private static void tap(HomeView v, float x, float y) {
        down(v, x, y, 0L);
        up(v, x, y, 120L);
    }

    /** 꾹 누른 뒤 slop(12dp) 밖으로 끌어 끌기를 시작한다. */
    private static void grab(HomeView v, float x, float y) {
        down(v, x, y, 0L);
        move(v, x + dp(30f), y, 600L);
    }

    private static float dp(float v) {
        return Ui.dp(new Context(), v);
    }

    // ── 엔진이 준 배치 ───────────────────────────────────
    private static final class Row {
        String id;
        String kind;
        String text;
        float x, y, w, h, by, size;
        boolean center;
    }

    private static Row[] rows() {
        Context c = new Context();
        String[] lines = Core.homeLayout(W, H, Ui.density(c), Ui.scaledDensity(c),
                System.currentTimeMillis(), Core.tzMinutes());
        java.util.ArrayList<Row> out = new java.util.ArrayList<>();
        for (String line : lines) {
            if (line.isEmpty()) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 12) continue;
            Row r = new Row();
            r.id = f[0];
            r.kind = f[1];
            r.x = Float.parseFloat(f[2]);
            r.y = Float.parseFloat(f[3]);
            r.w = Float.parseFloat(f[4]);
            r.h = Float.parseFloat(f[5]);
            r.by = Float.parseFloat(f[6]);
            r.center = "c".equals(f[7]);
            r.size = Float.parseFloat(f[8]);
            r.text = f[10];
            out.add(r);
        }
        return out.toArray(new Row[0]);
    }

    private static Row row(Row[] rs, String id) {
        for (Row r : rs) {
            if (r.id.equals(id)) return r;
        }
        return null;
    }

    /** 그 요소가 그리는 글자의 자리(px) — HomeView.drawElem 과 같은 셈. */
    private static float drawX(Row r) {
        float x = r.x * W;
        float ew = r.w * W;
        return r.center ? x + ew / 2f : x;
    }

    private static float drawY(Row r) {
        return r.by * H;
    }

    /** 요소의 실제 보이는 글자 영역 — [l, t, r, b] px. HomeView.glyphRect 와 같은 셈. */
    private static float[] glyph(Row r) {
        TextPaint tp = new TextPaint();
        tp.setTextSize(r.size);
        float tw = tp.measureText(r.text);
        float x = r.x * W;
        float ew = r.w * W;
        float l;
        float rr;
        if (r.center) {
            l = x + ew / 2f - tw / 2f;
            rr = x + ew / 2f + tw / 2f;
        } else {
            l = x;
            rr = x + Math.min(ew, tw);
        }
        float base = r.by * H;
        return new float[]{l, base + tp.ascent(), rr, base + tp.descent()};
    }

    /** 지금 원형 시계의 원 — [중심 x, 중심 y, 반지름] px. 시계가 없으면 반지름 0. */
    private static float[] clockCircle(Row[] rs) {
        float[] c = new float[3];
        Row clock = row(rs, "bigclock");
        if (clock == null) return c;
        Cover.circle(clock.x * W, clock.y * H, clock.w * W, clock.h * H, c);
        return c;
    }

    /** 시계에 가려 회색이어야 하는가 — 글자·점 영역이 원과 겹치는가. */
    private static boolean grayByRule(Row[] rs, Row e) {
        if ("line".equals(e.kind) || "bigclock".equals(e.kind)) return false;
        float[] c = clockCircle(rs);
        if (!Cover.usable(c)) return false;
        if ("dots".equals(e.kind)) {
            float cx = e.x * W + e.w * W / 2f;
            float cy = e.y * H + e.h * H / 2f;
            float pitch = dp(6.2f);
            float rad = Math.max(1.2f, dp(1.6f));
            return Cover.overlapsRect(c, cx - pitch - rad, cy - pitch - rad,
                    cx + pitch + rad, cy + pitch + rad);
        }
        float[] g = glyph(e);
        return Cover.overlapsRect(c, g[0], g[1], g[2], g[3]);
    }

    /** 이 요소를 눌렀을 때 불려야 하는 동작 이름 — 없으면 null(확인하지 않는 요소). */
    private static String ownAction(Row r) {
        if ("line".equals(r.kind) || "bigclock".equals(r.kind)) return null;
        // 작은 시계(`화 16:42`)는 큰 시계와 같은 동작이라, 회색일 때 누가 잡혔는지 구별되지 않는다.
        if ("clock".equals(r.id)) return null;
        if (r.id.startsWith("t")) return "complete";
        if (r.id.equals("add")) return "add";
        if (r.id.equals("cal")) return "calendar";
        if (r.id.equals("mic")) return "mic";
        if (r.id.equals("done")) return "done";
        if (r.id.equals("phone")) return "dialer";
        if (r.id.equals("sms")) return "sms";
        if (r.id.equals("kakao")) return "kakao";
        if (r.id.equals("apps")) return "allapps";
        return null;
    }

    private static HomeView view(Rec rec) {
        HomeView v = new HomeView(new Context(), rec);
        v.size(W, H);
        return v;
    }

    /** 새 문서 — 할 일 몇 개. */
    private static void doc(String... todos) {
        Core.load("");
        for (String t : todos) Core.call("todo.add\n" + t);
    }

    /** 지금 화면에서 그린 사각형 중 휴지통(아래쪽 흰 테두리) — 없으면 null. */
    private static Canvas.Rect trashRect(Canvas cv) {
        Canvas.Rect found = null;
        for (Canvas.Rect r : cv.rects) {
            if (r.stroke && r.color == Ui.FG && r.box[1] > H * 0.80f) found = r;
        }
        return found;
    }

    public static void main(String[] args) {
        check(Core.ok(), "엔진(libihcore.so)을 읽었다 — 진짜 HomeView 를 돌린다");

        // ── 1. 휴지통: 평소에는 없다 ─────────────────────
        doc("회의", "보안", "온도");
        Rec rec = new Rec();
        HomeView v = view(rec);
        Canvas cv = new Canvas();
        v.draw(cv);
        check(!cv.has("휴지통") && !cv.has("놓으면 삭제"), "휴지통: 평소에는 그리지 않는다");
        check(trashRect(cv) == null, "휴지통: 평소에는 박스도 없다");

        // ── 2. 할 일을 끌면 나타난다 ─────────────────────
        Row[] rs = rows();
        Row t0 = row(rs, "t0");
        float[] g0 = glyph(t0);
        grab(v, (g0[0] + g0[2]) / 2f, (g0[1] + g0[3]) / 2f);
        cv = new Canvas();
        v.draw(cv);
        check(cv.has("휴지통"), "휴지통: 할 일을 끌면 나타난다");
        Canvas.Rect box = trashRect(cv);
        check(box != null, "휴지통: 흰 테두리 박스를 그린다");
        if (box != null) {
            check(box.box[1] >= H * 0.89f && box.box[3] <= H, "휴지통: 화면 아래 10% 띠 안에 있다 — "
                    + box.box[1] + "~" + box.box[3] + " (H=" + H + ")");
            check(Math.abs((box.box[3] - box.box[1]) - H * 0.08f) < 2f, "휴지통: 높이는 화면 높이의 8%");
            check(Math.abs((box.box[0] + box.box[2]) / 2f - W / 2f) < 1f, "휴지통: 가로 가운데");
        }

        // ── 3. 위로 오면 "놓으면 삭제" ───────────────────
        float tx = (box.box[0] + box.box[2]) / 2f;
        float ty = (box.box[1] + box.box[3]) / 2f;
        move(v, tx, ty, 700L);
        cv = new Canvas();
        v.draw(cv);
        check(cv.has("놓으면 삭제"), "휴지통: 손가락이 위에 오면 \"놓으면 삭제\"");
        check(!cv.has("휴지통"), "휴지통: 강조되면 \"휴지통\" 글자는 바뀐다");

        // ── 4. 위에서 놓으면 지운다 ──────────────────────
        up(v, tx, ty, 800L);
        eq(rec.deletes, 1, "휴지통: 위에서 놓으면 onDeleteTodo 한 번");
        eq(rec.index, 0, "휴지통: 지운 번호는 끌던 할 일(0)");
        eq(rec.moves, 0, "휴지통: 지울 때는 onMove 를 부르지 않는다");
        cv = new Canvas();
        v.draw(cv);
        check(!cv.has("휴지통") && !cv.has("놓으면 삭제") && trashRect(cv) == null,
                "휴지통: 손을 떼면 곧바로 사라진다");

        // ── 5. 밖에서 놓으면 옮긴다 ──────────────────────
        rec = new Rec();
        v = view(rec);
        rs = rows();
        Row t2 = row(rs, "t2");
        float[] g2 = glyph(t2);
        grab(v, (g2[0] + g2[2]) / 2f, (g2[1] + g2[3]) / 2f);
        move(v, 500f, 900f, 700L);
        up(v, 500f, 900f, 800L);
        eq(rec.moves, 1, "휴지통 밖: 놓으면 onMove 한 번");
        eq(rec.deletes, 0, "휴지통 밖: 지우지 않는다");
        eq(rec.movedId, "t2", "휴지통 밖: 옮긴 요소는 끌던 할 일");
        cv = new Canvas();
        v.draw(cv);
        check(trashRect(cv) == null, "휴지통 밖: 놓은 뒤에는 휴지통이 없다");

        // ── 6. 할 일이 아닌 것은 휴지통을 열지 않는다 ────
        doc("회의", "보안");
        rec = new Rec();
        v = view(rec);
        rs = rows();
        Row mic = row(rs, "mic");
        float[] gm = glyph(mic);
        grab(v, (gm[0] + gm[2]) / 2f, (gm[1] + gm[3]) / 2f);
        cv = new Canvas();
        v.draw(cv);
        check(!cv.has("휴지통") && trashRect(cv) == null, "휴지통: 마이크를 끌 때는 나타나지 않는다");
        up(v, (gm[0] + gm[2]) / 2f + dp(30f), (gm[1] + gm[3]) / 2f, 800L);
        eq(rec.moves, 1, "휴지통: 마이크는 평소대로 onMove");

        // ── 7. 제자리 꾹 누르기 — 6dp 흔들림은 끌기가 아니다 ──
        rec = new Rec();
        v = view(rec);
        rs = rows();
        Row t1 = row(rs, "t1");
        float[] g1 = glyph(t1);
        float px = (g1[0] + g1[2]) / 2f;
        float py = (g1[1] + g1[3]) / 2f;
        down(v, px, py, 0L);
        move(v, px + dp(6f), py, 700L);   // v1.0.5 였으면 2dp 를 넘어 끌기로 넘어갔다
        cv = new Canvas();
        v.draw(cv);
        check(trashRect(cv) == null, "꾹 누르기: 6dp 흔들림으로는 끌기가 시작되지 않는다");
        up(v, px + dp(6f), py, 800L);
        eq(rec.edits, 1, "꾹 누르기: [수정 · 삭제] 창(onEdit)이 열린다");
        eq(rec.index, 1, "꾹 누르기: 연 창의 번호는 눌렀던 할 일(1)");
        eq(rec.moves, 0, "꾹 누르기: 옮기지 않는다");
        eq(rec.completes, 0, "꾹 누르기: 완료로도 가지 않는다");

        // 5dp — 더 작은 흔들림도 꾹 누르기
        rec = new Rec();
        v = view(rec);
        down(v, px, py, 0L);
        move(v, px + dp(1.5f), py + dp(4f), 700L);
        up(v, px + dp(1.5f), py + dp(4f), 800L);
        eq(rec.edits, 1, "꾹 누르기: 4dp 흔들림도 [수정 · 삭제]");
        eq(rec.moves, 0, "꾹 누르기: 4dp 흔들림도 옮기지 않는다");

        // ── 8. 12dp 를 넘게 끌면 끌기 ────────────────────
        rec = new Rec();
        v = view(rec);
        down(v, px, py, 0L);
        move(v, px + dp(13f), py, 700L);
        cv = new Canvas();
        v.draw(cv);
        check(trashRect(cv) != null, "끌기: 12dp 를 넘으면 끌기가 시작되고 휴지통이 보인다");
        up(v, px + dp(13f), py, 800L);
        eq(rec.moves, 1, "끌기: 놓으면 옮긴다");

        // ── 9. 시계에 가려진 할 일은 잡히지도 않는다 ─────
        Core.load("");
        for (int i = 0; i < 16; i++) Core.call("todo.add\n할 일 " + (i + 1));
        Core.call("home.toggleBigClock");
        Core.call("home.scaleClock\n1.8");
        rs = rows();
        check(row(rs, "bigclock") != null, "큰 시계가 켜졌다(1.8배)");

        int grayCount = 0;
        int whiteCount = 0;
        int mismatch = 0;
        String firstBad = "";
        for (Row r : rs) {
            if (ownAction(r) == null) continue;
            boolean gray = grayByRule(rs, r);
            if (gray) grayCount++;
            else whiteCount++;
            float[] g = glyph(r);
            float cx = (g[0] + g[2]) / 2f;
            float cy = (g[1] + g[3]) / 2f;
            Rec rc = new Rec();
            HomeView vv = view(rc);
            tap(vv, cx, cy);
            boolean fired = ownAction(r).equals(rc.last)
                    && (!"complete".equals(rc.last) || rc.index == todoIndex(r.id));
            if (gray == fired) { // 회색인데 동작함, 또는 회색 아닌데 안 됨 — 어긋남
                mismatch++;
                if (firstBad.isEmpty()) {
                    firstBad = r.id + "(" + r.kind + ") gray=" + gray + " fired=" + rc.last;
                }
            }
        }
        check(grayCount > 0 && whiteCount > 0, "1:1: 이 배치에 회색 " + grayCount + " · 흰색 " + whiteCount);
        eq(mismatch, 0, "1:1: 회색이면 안 눌리고, 회색이 아니면 눌린다 — 어긋남 " + firstBad);
        System.out.println("   1:1 확인 — 회색 " + grayCount + " · 흰색 " + whiteCount
                + " (글자·점 요소, 시계 글자 제외)");

        // 그리는 색도 같은 판정 — 회색으로 그린 글자 수 = 규칙이 회색이라 한 수
        int drawnGray = 0;
        int drawnWhite = 0;
        for (Row r : rs) {
            if ("line".equals(r.kind) || "bigclock".equals(r.kind)) continue;
            Canvas.Text t;
            Canvas cc = new Canvas();
            view(new Rec()).draw(cc);
            if ("dots".equals(r.kind)) {
                float cx = r.x * W + r.w * W / 2f;
                float cy = r.y * H + r.h * H / 2f;
                Canvas.Circle c0 = cc.circleAt(cx - dp(6.2f), cy - dp(6.2f));
                if (c0 == null) continue;
                if (c0.color == Ui.BLOCKED) drawnGray++;
                else drawnWhite++;
                continue;
            }
            t = cc.at(drawX(r), drawY(r));
            if (t == null) continue;
            if (t.color == Ui.BLOCKED) drawnGray++;
            else drawnWhite++;
        }
        eq(drawnGray, grayCount + (clockGray(rs) ? 1 : 0),
                "그리기: 회색 글자는 규칙이 회색이라 한 요소와 같다 — 그린 회색 " + drawnGray);
        System.out.println("   그린 색 — 회색 " + drawnGray + " · 그 밖 " + drawnWhite);

        // ── 10. 시계가 칸 가운데만 덮을 때 — 글자는 흰색이고 눌린다 ──
        // v1.0.5 는 칸 한가운데만 보아서, 글자가 왼쪽에 남아 있어도 회색이 되고 그 글자가 눌렸다.
        Core.load("");
        Core.call("todo.add\n회");
        Core.call("home.toggleBigClock");
        Core.call("home.scaleClock\n0.4");
        rs = rows();
        Row one = row(rs, "t0");
        Row big = row(rs, "bigclock");
        float face = big.w * W;
        float cellCx = one.x * W + one.w * W / 2f;
        float cellCy = one.y * H + one.h * H / 2f;
        Core.call("home.move\nbigclock\n" + f((cellCx - face / 2f) / W) + "\n"
                + f((cellCy - face / 2f) / H));
        rs = rows();
        big = row(rs, "bigclock");
        one = row(rs, "t0");
        float[] circ = clockCircle(rs);
        float[] gOne = glyph(one);
        check(Cover.inside(circ, cellCx, cellCy), "칸 가운데 회귀: 시계 원이 할 일 칸 가운데를 덮는다");
        check(!Cover.overlapsRect(circ, gOne[0], gOne[1], gOne[2], gOne[3]),
                "칸 가운데 회귀: 글자 영역은 시계 원 밖이다");
        cv = new Canvas();
        view(new Rec()).draw(cv);
        Canvas.Text tt = cv.at(drawX(one), drawY(one));
        check(tt != null && tt.color == Ui.FG, "칸 가운데 회귀: 글자는 회색이 아니라 흰색이다");
        rec = new Rec();
        v = view(rec);
        tap(v, (gOne[0] + gOne[2]) / 2f, (gOne[1] + gOne[3]) / 2f);
        eq(rec.last, "complete", "칸 가운데 회귀: 글자를 누르면 완료된다(시계가 뺏지 않는다)");
        eq(rec.index, 0, "칸 가운데 회귀: 완료한 번호는 0");
        rec = new Rec();
        v = view(rec);
        tap(v, cellCx, cellCy);
        // v1.0.7 — 원형 시계 자체를 짧게 눌러도 이제 아무 일도 없다(실수로 사라지지 않게).
        // 시계가 그 터치를 잡아 아래 할 일이 눌리지 않는 것만 확인한다.
        check(rec.last == null && rec.completes == 0 && rec.hides == 0,
                "칸 가운데 회귀: 시계가 터치를 잡고, 짧게 눌러도 아무 일 없다 — " + rec.last);

        // ── 11. 회색 할 일은 꾹 눌러도 잡히지 않는다 ─────
        Core.load("");
        for (int i = 0; i < 16; i++) Core.call("todo.add\n할 일 " + (i + 1));
        Core.call("home.toggleBigClock");
        Core.call("home.scaleClock\n1.8");
        rs = rows();
        Row grayTodo = null;
        for (Row r : rs) {
            if (r.id.startsWith("t") && grayByRule(rs, r)) {
                grayTodo = r;
                break;
            }
        }
        check(grayTodo != null, "회색 할 일이 이 배치에 있다");
        if (grayTodo != null) {
            float[] gg = glyph(grayTodo);
            rec = new Rec();
            v = view(rec);
            down(v, (gg[0] + gg[2]) / 2f, (gg[1] + gg[3]) / 2f, 0L);
            move(v, (gg[0] + gg[2]) / 2f + dp(30f), (gg[1] + gg[3]) / 2f, 700L);
            cv = new Canvas();
            v.draw(cv);
            // v1.0.7 — 그 자리에서 잡히는 것은 시계다. 시계는 끌면 휴지통을 열므로 휴지통이 보인다.
            check(trashRect(cv) != null, "회색 할 일: 그 자리를 끌면 시계가 잡혀 휴지통이 열린다");
            up(v, (gg[0] + gg[2]) / 2f + dp(30f), (gg[1] + gg[3]) / 2f, 800L);
            // 그 자리를 누르면 회색 할 일이 아니라 그 위의 시계가 잡힌다(시계가 원 안을 다 가진다).
            check(rec.movedId == null || !rec.movedId.equals(grayTodo.id),
                    "회색 할 일: 그 할 일은 잡히지 않는다 — 잡힌 것: " + rec.movedId);
            eq(rec.edits, 0, "회색 할 일: 수정 창도 열리지 않는다");
            eq(rec.completes, 0, "회색 할 일: 완료되지 않는다");
            eq(rec.deletes, 0, "회색 할 일: 지워지지도 않는다");
        }

        // ── 12. 시간 글자를 짧게 누르면 원형 시계가 켜진다 ──
        doc("회의", "보안");
        rec = new Rec();
        v = view(rec);
        rs = rows();
        check(row(rs, "bigclock") == null, "v1.0.7: 처음엔 원형 시계가 없다");
        Row clk = row(rs, "clock");
        float[] gc = glyph(clk);
        tap(v, (gc[0] + gc[2]) / 2f, (gc[1] + gc[3]) / 2f);
        eq(rec.last, "show", "시간 글자를 누르면 onShowBigClock");
        eq(rec.shows, 1, "시간 글자를 누르면 켜기 한 번");
        eq(rec.hides, 0, "시간 글자로는 끄지 않는다");
        rs = rows();
        check(row(rs, "bigclock") != null, "시간 글자를 누르면 원형 시계가 켜진다");

        // 이미 켜져 있을 때 또 눌러도 꺼지지 않는다 — 시계를 시간 글자에서 떼어 놓고 누른다.
        Core.call("home.move\nbigclock\n0.0200\n0.0200");
        rs = rows();
        Row clk2 = row(rs, "clock");
        float[] gc2 = glyph(clk2);
        check(!Cover.inside(clockCircle(rs), (gc2[0] + gc2[2]) / 2f, (gc2[1] + gc2[3]) / 2f),
                "켜진 시계가 시간 글자를 덮지 않게 두었다");
        tap(v, (gc2[0] + gc2[2]) / 2f, (gc2[1] + gc2[3]) / 2f);
        eq(rec.shows, 2, "켜져 있을 때 시간 글자를 또 눌러도 켜기가 한 번 더 불린다");
        eq(rec.hides, 0, "켜져 있을 때 시간 글자를 또 눌러도 끄지 않는다");
        check(row(rows(), "bigclock") != null, "시계는 켜진 채 그대로 있다");

        // ── 13. 원형 시계 자체를 짧게 눌러도 아무 일 없다 ──
        Row bigNow = row(rows(), "bigclock");
        float bcx = bigNow.x * W + bigNow.w * W / 2f;
        float bcy = bigNow.y * H + bigNow.h * H / 2f;
        rec = new Rec();
        v = view(rec);
        tap(v, bcx, bcy);
        check(rec.last == null, "시계 한가운데를 짧게 눌러도 아무 일 없다 — " + rec.last);
        eq(rec.hides, 0, "시계를 짧게 눌러도 꺼지지 않는다");
        eq(rec.shows, 0, "시계를 짧게 눌러도 켜기를 부르지 않는다");
        eq(rec.completes, 0, "시계 밑의 할 일도 눌리지 않는다");
        check(row(rows(), "bigclock") != null, "시계는 그대로 있다");

        // ── 14. 원형 시계를 끌어 휴지통에 버리면 꺼진다 ──
        rec = new Rec();
        v = view(rec);
        down(v, bcx, bcy, 0L);
        move(v, bcx + dp(30f), bcy, 600L);
        cv = new Canvas();
        v.draw(cv);
        check(cv.has("휴지통"), "시계를 끌면 휴지통이 나타난다");
        Canvas.Rect box3 = trashRect(cv);
        check(box3 != null, "시계를 끌 때도 휴지통 박스가 있다");
        if (box3 != null) {
            check(box3.box[1] >= H * 0.89f && box3.box[3] <= H, "시계용 휴지통도 화면 아래 10% 띠");
            float tcx = (box3.box[0] + box3.box[2]) / 2f;
            float tcy = (box3.box[1] + box3.box[3]) / 2f;
            move(v, tcx, tcy, 700L);
            cv = new Canvas();
            v.draw(cv);
            check(cv.has("놓으면 삭제"), "시계가 휴지통 위에 오면 \"놓으면 삭제\"");
            up(v, tcx, tcy, 800L);
            eq(rec.hides, 1, "휴지통에 버리면 onHideBigClock 한 번");
            eq(rec.moves, 0, "버릴 때는 onMove 를 부르지 않는다");
            eq(rec.deletes, 0, "시계를 버릴 때 할 일은 지우지 않는다");
            check(row(rows(), "bigclock") == null, "버리면 원형 시계가 꺼진다");
            cv = new Canvas();
            v.draw(cv);
            check(!cv.has("휴지통") && !cv.has("놓으면 삭제") && trashRect(cv) == null,
                    "버린 뒤에는 휴지통이 사라진다");
        }

        // ── 15. 원형 시계를 휴지통 밖에서 놓으면 자리만 옮긴다 ──
        Core.call("home.setBigClock\n1");
        rec = new Rec();
        v = view(rec);
        Row big2 = row(rows(), "bigclock");
        float cx2 = big2.x * W + big2.w * W / 2f;
        float cy2 = big2.y * H + big2.h * H / 2f;
        down(v, cx2, cy2, 0L);
        move(v, cx2 + dp(30f), cy2, 600L);
        move(v, 400f, 700f, 700L);
        up(v, 400f, 700f, 800L);
        eq(rec.moves, 1, "휴지통 밖에서 놓으면 onMove 한 번");
        eq(rec.movedId, "bigclock", "옮긴 요소는 원형 시계");
        eq(rec.hides, 0, "밖에서 놓으면 시계를 끄지 않는다");
        check(row(rows(), "bigclock") != null, "밖에서 놓으면 시계는 그대로 있다");

        System.out.println();
        System.out.println("HomeView 테스트: " + passed + " 통과, " + failed + " 실패");
        if (failed > 0) System.exit(1);
    }

    private static int todoIndex(String id) {
        if (id == null || id.length() < 2 || id.charAt(0) != 't') return -1;
        try {
            return Integer.parseInt(id.substring(1));
        } catch (Throwable t) {
            return -1;
        }
    }

    /** 작은 시계(화 16:42) 글자가 규칙상 회색인가 — 동작은 큰 시계와 같아 색만 본다. */
    private static boolean clockGray(Row[] rs) {
        Row r = row(rs, "clock");
        return r != null && grayByRule(rs, r);
    }

    private static String f(float v) {
        return String.format(java.util.Locale.US, "%.4f", v);
    }
}
