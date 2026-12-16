package android.text;

import android.graphics.Paint;

/**
 * 테스트용 글자 붓 — 폰트가 없으므로 글자 폭을 어림한다.
 *
 * <p>폭 = 글자수 × 크기 × 0.55, 오름높이(ascent) = -크기×0.8, 내림높이(descent) = 크기×0.2.
 * 기기의 실제 픽셀과는 다르지만, "글자가 놓인 사각형"이라는 규칙은 같다.
 */
public class TextPaint extends Paint {

    private float size = 16f;
    private Align align = Align.LEFT;

    public TextPaint() {
    }

    public TextPaint(int flags) {
        super(flags);
    }

    public void setTextSize(float px) {
        size = px;
    }

    public float getTextSize() {
        return size;
    }

    public void setTextAlign(Align a) {
        align = a;
    }

    public Align getTextAlign() {
        return align;
    }

    public float measureText(CharSequence s) {
        return s == null ? 0f : s.length() * size * 0.55f;
    }

    public float measureText(String s) {
        return measureText((CharSequence) s);
    }

    public float ascent() {
        return -size * 0.80f;
    }

    public float descent() {
        return size * 0.20f;
    }
}
