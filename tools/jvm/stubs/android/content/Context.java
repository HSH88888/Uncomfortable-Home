package android.content;

import android.content.res.AssetManager;
import android.content.res.Resources;

/**
 * 테스트용 Context — 기기 없이 화면을 돌리기 위한 최소한.
 *
 * <p>밀도는 갤럭시 S25 와 비슷한 2.75(1080×2340, 440dpi)로 둔다.
 */
public class Context {

    public static final int MODE_PRIVATE = 0;

    private final Resources res = new Resources();
    private final AssetManager assets = new AssetManager();
    private final SharedPreferences prefs = new SharedPreferences();

    public Resources getResources() {
        return res;
    }

    public AssetManager getAssets() {
        return assets;
    }

    public SharedPreferences getSharedPreferences(String name, int mode) {
        return prefs;
    }
}
