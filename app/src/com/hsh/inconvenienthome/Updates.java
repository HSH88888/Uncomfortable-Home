package com.hsh.inconvenienthome;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 업데이트 확인 — 내려받기(안드로이드 네트워크)만 여기서 하고,
 * 목록을 읽어 새 버전인지 판단하는 일은 Rust 엔진이 한다(`update.info`).
 *
 * <p>콜백은 <b>백그라운드 스레드</b>에서 불린다. 화면을 만지는 일은 부르는 쪽이
 * {@code runOnUiThread} 로 넘겨서 해야 한다.
 */
public final class Updates {

    public static final String URL_TEXT =
            "https://raw.githubusercontent.com/HSH88888/update-list/main/versions.json";

    /** 엔진이 견준 결과 — 새 버전이면 apkUrl 로 바로 내려받게 해 준다. */
    public static final class Result {
        /** new · same · missing · noversion */
        public final String state;
        /** 목록의 최신 버전 이름(모르면 빈 글자). */
        public final String version;
        /** 내려받기 주소(모르면 빈 글자). */
        public final String apkUrl;
        /** 사람이 읽을 문장 — 주소는 빼고 온다. */
        public final String message;

        Result(String state, String version, String apkUrl, String message) {
            this.state = state;
            this.version = version;
            this.apkUrl = apkUrl;
            this.message = message;
        }

        /** 목록에 지금보다 새 버전이 있다. */
        public boolean newer() {
            return "new".equals(state);
        }

        /** 눌러서 내려받을 주소가 있다. */
        public boolean hasDownload() {
            return apkUrl != null && !apkUrl.isEmpty();
        }

        static Result failure(String text) {
            return new Result("error", "", "", text);
        }

        /** 엔진 답 첫 줄(`state\t…\tversion\t…\tapk_url\t…`)과 그 아래 문장을 나눈다. */
        static Result parse(String out) {
            int nl = out.indexOf('\n');
            String head = nl < 0 ? out : out.substring(0, nl);
            String message = nl < 0 ? "" : out.substring(nl + 1);

            String state = "";
            String version = "";
            String apk = "";
            String[] pair = head.split("\t", -1);
            for (int i = 0; i + 1 < pair.length; i += 2) {
                String key = pair[i];
                String value = pair[i + 1];
                if ("state".equals(key)) state = value;
                else if ("version".equals(key)) version = value;
                else if ("apk_url".equals(key)) apk = value;
            }
            return new Result(state, version, apk, message);
        }
    }

    public interface OnResult {
        /** 백그라운드 스레드에서 불린다. */
        void on(Result result);
    }

    private Updates() {}

    public static void check(String currentVersion, int currentCode, OnResult cb) {
        new Thread(() -> {
            String json;
            try {
                json = fetch();
            } catch (Throwable t) {
                cb.on(Result.failure("확인하지 못했습니다.\n" + t.getClass().getSimpleName()));
                return;
            }
            String out = Core.call("update.info\n" + currentVersion + "\n" + currentCode + "\n" + json);
            if (Core.isError(out)) {
                cb.on(Result.failure("확인하지 못했습니다.\n" + Core.errorText(out)));
                return;
            }
            cb.on(Result.parse(out));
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
