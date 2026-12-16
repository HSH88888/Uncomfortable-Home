package android.content;

import java.util.HashMap;

/** 테스트용 설정 저장소 — 메모리에만 둔다. */
public class SharedPreferences {

    private final HashMap<String, String> map = new HashMap<>();

    public String getString(String key, String def) {
        String v = map.get(key);
        return v == null ? def : v;
    }

    public Editor edit() {
        return new Editor();
    }

    public class Editor {
        public Editor putString(String key, String value) {
            map.put(key, value);
            return this;
        }

        public void apply() {
        }

        public boolean commit() {
            return true;
        }
    }
}
