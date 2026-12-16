package android.text;

/** 테스트용 글자 도구 — 넘치는 글자는 실제처럼 뒤를 자른다. */
public class TextUtils {

    public enum TruncateAt {START, MIDDLE, END}

    private TextUtils() {
    }

    public static CharSequence ellipsize(CharSequence text, TextPaint p, float avail, TruncateAt where) {
        if (text == null) return "";
        if (p == null || p.measureText(text) <= avail) return text;
        String s = text.toString();
        while (s.length() > 1 && p.measureText(s + "…") > avail) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }
}
