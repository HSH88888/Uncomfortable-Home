package android.content.res;

/** 테스트용 리소스 — 밀도만 있으면 된다. */
public class Resources {

    private final DisplayMetrics dm = new DisplayMetrics();

    public DisplayMetrics getDisplayMetrics() {
        return dm;
    }
}
