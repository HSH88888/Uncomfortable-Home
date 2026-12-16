package android.graphics;

import java.util.ArrayList;

/**
 * 테스트용 도화지 — 그려진 글자(내용·색·자리)와 사각형을 모아 둔다.
 *
 * <p>화면이 무언가를 회색으로 그렸는지, 휴지통을 그렸는지를 눈이 아니라 값으로 확인한다.
 */
public class Canvas {

    /** 그려진 글자 하나. */
    public static final class Text {
        public final String text;
        public final int color;
        public final float x;
        public final float y;

        Text(String t, int c, float x, float y) {
            this.text = t;
            this.color = c;
            this.x = x;
            this.y = y;
        }

        @Override
        public String toString() {
            return "\"" + text + "\" #" + Integer.toHexString(color) + " @(" + x + "," + y + ")";
        }
    }

    /** 그려진 사각형 하나 — [l, t, r, b, 색, 테두리인가]. */
    public static final class Rect {
        public final float[] box;
        public final int color;
        public final boolean stroke;

        Rect(float[] b, int c, boolean s) {
            box = b;
            color = c;
            stroke = s;
        }
    }

    /** 그려진 원 하나 — 점 메뉴의 점들도 여기 남는다. */
    public static final class Circle {
        public final float cx;
        public final float cy;
        public final float r;
        public final int color;

        Circle(float cx, float cy, float r, int c) {
            this.cx = cx;
            this.cy = cy;
            this.r = r;
            this.color = c;
        }
    }

    public final ArrayList<Text> texts = new ArrayList<>();
    public final ArrayList<Rect> rects = new ArrayList<>();
    public final ArrayList<Circle> circles = new ArrayList<>();
    public int lines;

    public void clear() {
        texts.clear();
        rects.clear();
        circles.clear();
        lines = 0;
    }

    public void drawText(CharSequence t, int start, int end, float x, float y, Paint p) {
        texts.add(new Text(t.subSequence(start, end).toString(), p.getColor(), x, y));
    }

    public void drawText(String t, float x, float y, Paint p) {
        texts.add(new Text(t, p.getColor(), x, y));
    }

    public void drawLine(float x0, float y0, float x1, float y1, Paint p) {
        lines++;
    }

    public void drawCircle(float cx, float cy, float r, Paint p) {
        circles.add(new Circle(cx, cy, r, p.getColor()));
    }

    public void drawRect(float l, float t, float r, float b, Paint p) {
        rects.add(new Rect(new float[]{l, t, r, b}, p.getColor(), p.getStyle() == Paint.Style.STROKE));
    }

    // ── 테스트가 쓰는 조회 ────────────────────────────────
    /** x·y 가 같은 글자 — 없으면 null. */
    public Text at(float x, float y) {
        for (Text t : texts) {
            if (Math.abs(t.x - x) < 0.5f && Math.abs(t.y - y) < 0.5f) return t;
        }
        return null;
    }

    /** 그 내용의 글자가 그려졌는가. */
    public boolean has(String text) {
        for (Text t : texts) {
            if (t.text.equals(text)) return true;
        }
        return false;
    }

    /** (x, y) 가 같은 원 — 없으면 null. */
    public Circle circleAt(float x, float y) {
        for (Circle c : circles) {
            if (Math.abs(c.cx - x) < 0.5f && Math.abs(c.cy - y) < 0.5f) return c;
        }
        return null;
    }

    /** 그 색의 글자 수. */
    public int countColor(int color) {
        int n = 0;
        for (Text t : texts) {
            if (t.color == color) n++;
        }
        return n;
    }
}
