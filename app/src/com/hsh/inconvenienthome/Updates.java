package com.hsh.inconvenienthome;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 업데이트 확인 — 내려받기(안드로이드 네트워크)만 여기서 하고,
 * 목록을 읽어 새 버전인지 판단하는 일은 Rust 엔진이 한다(`update.parse`).
 */
public final class Updates {

    public static final String URL_TEXT =
            "https://raw.githubusercontent.com/HSH88888/update-list/main/versions.json";

    public interface OnResult {
        void on(String text);
    }

    private Updates() {}

    public static void check(String currentVersion, int currentCode, OnResult cb) {
        new Thread(() -> {
            String json;
            try {
                json = fetch();
            } catch (Throwable t) {
                cb.on("확인하지 못했습니다.\n" + t.getClass().getSimpleName());
                return;
            }
            String msg = Core.call("update.parse\n" + currentVersion + "\n" + currentCode + "\n" + json);
            if (Core.isError(msg)) msg = "확인하지 못했습니다.\n" + Core.errorText(msg);
            cb.on(msg);
        }).start();
    }

    static String fetch() throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(URL_TEXT).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("User-Agent", "InconvenientHome");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
        } finally {
            conn.disconnect();
        }
        return sb.toString();
    }
}
