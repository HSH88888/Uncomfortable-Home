package com.hsh.inconvenienthome;

import android.app.Activity;
import android.app.Dialog;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 설정 — 글꼴, 홈·전화·문자 기본 앱, 버전, 업데이트. */
public class SettingsActivity extends BaseActivity {

    private static final int REQ_ROLE = 10;

    private TextView fontRow;
    /** "목록을 확인합니다…" 창 — 답이 오면 닫는다. */
    private Dialog updateWait;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);

        LinearLayout col = Ui.column(this);
        col.addView(toolbar("뒤로", null, v -> finish(), null));
        col.addView(Ui.line(this));

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout body = Ui.column(this);

        fontRow = menuRow("", v -> {
            Store.toggleFont(this);
            updateFontRow();
            recreate();
        });        body.addView(fontRow);
        body.addView(Ui.line(this, 0xFF222222));

        body.addView(menuRow("홈 앱으로 지정", v -> requestRole(RoleManager.ROLE_HOME)));
        body.addView(Ui.line(this, 0xFF222222));

        body.addView(menuRow("기본 배치로 되돌리기", v -> resetLayout()));
        body.addView(Ui.line(this, 0xFF222222));

        body.addView(menuRow("홈 위젯", v -> Dlg.message(this, "홈 위젯",
                "홈 화면 빈 곳을 길게 누르고 [위젯] → [불편한 홈]을 골라 주세요.\n"
                        + "할 일과 시계가 글자로만 보입니다.")));
        body.addView(Ui.line(this, 0xFF222222));

        body.addView(menuRow("기본 전화 앱으로 지정", v -> requestRole(RoleManager.ROLE_DIALER)));
        body.addView(Ui.line(this, 0xFF222222));

        body.addView(menuRow("기본 문자 앱으로 지정", v -> requestRole(RoleManager.ROLE_SMS)));
        body.addView(Ui.line(this, 0xFF222222));

        body.addView(menuRow("업데이트 확인", v -> checkUpdate()));
        body.addView(Ui.line(this, 0xFF222222));

        body.addView(menuRow("권한 다시 요청", v -> askPermissions()));
        body.addView(Ui.line(this, 0xFF222222));

        TextView version = Ui.row(this, "버전   v" + versionName() + "  (" + versionCode() + ")",
                16, Ui.MID);
        body.addView(version);
        body.addView(Ui.line(this, 0xFF222222));

        TextView engine = Ui.row(this, "엔진   " + Core.coreVersion(), 16, Ui.MID);
        body.addView(engine);

        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(col);
        updateFontRow();
    }

    private void updateFontRow() {
        fontRow.setText("폰트   " + Store.fontLabel(this));
    }

    /** 손으로 옮긴 홈 요소를 모두 처음 자리로 돌린다. */
    private void resetLayout() {
        Dlg.confirm(this, "기본 배치", "옮겨 둔 홈 요소를 모두 처음 자리로 돌릴까요?", "되돌리기", () -> {
            Store.resetLayout(this);
            Dlg.message(this, "기본 배치", "홈 화면을 처음 배치로 되돌렸습니다.");
        });
    }

    private void requestRole(String role) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(role)) {
                if (rm.isRoleHeld(role)) {
                    Dlg.message(this, "이미 지정됨", "이 앱이 이미 그 역할을 맡고 있습니다.");
                    return;
                }
                startActivityForResult(rm.createRequestRoleIntent(role), REQ_ROLE);
                return;
            }
        }
        openDefaultApps();
    }

    private void openDefaultApps() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Throwable t2) {
                Dlg.message(this, "설정", "시스템 설정을 열지 못했습니다.");
            }
        }
    }

    /**
     * 업데이트 확인.
     *
     * <p>목록을 받아 오는 일과 견주는 일은 백그라운드 스레드에서 한다. 그 스레드에서
     * 창을 열면 <i>Can't create handler inside thread</i> 로 앱이 통겨지므로,
     * 답은 반드시 {@code runOnUiThread} 로 넘겨 UI 스레드에서 그리고,
     * 화면이 이미 닫혔으면({@code isFinishing}/{@code isDestroyed}) 아무것도 하지 않는다.
     */
    private void checkUpdate() {
        if (updateWait != null && updateWait.isShowing()) return;
        updateWait = Dlg.message(this, "업데이트", "목록을 확인합니다…");
        Updates.check(versionName(), versionCode(),
                result -> runOnUiThread(() -> showUpdate(result)));
    }

    /** 답을 UI 스레드에서 받아 창으로 보인다 — 새 버전이면 [다운로드] 를 끼워 넣는다. */
    private void showUpdate(Updates.Result result) {
        if (isFinishing() || isDestroyed()) return;
        dismissWait();
        if (!result.newer() || !result.hasDownload()) {
            Dlg.message(this, "업데이트", result.message);
            return;
        }
        Dlg.message(this, "업데이트", result.message, "다운로드", () -> openUrl(result.apkUrl));
    }

    private void dismissWait() {
        if (updateWait == null) return;
        if (updateWait.isShowing()) updateWait.dismiss();
        updateWait = null;
    }

    @Override
    protected void onDestroy() {
        dismissWait();
        super.onDestroy();
    }

    /** 내려받기 주소를 브라우저로 넘긴다. */
    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            Dlg.message(this, "다운로드", "브라우저를 열지 못했습니다.\n" + url);
        }
    }

    private void askPermissions() {
        String[] want = {
                android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.READ_CONTACTS,
                android.Manifest.permission.READ_SMS,
                android.Manifest.permission.SEND_SMS,
                android.Manifest.permission.RECEIVE_SMS,
                android.Manifest.permission.CALL_PHONE,
                android.Manifest.permission.POST_NOTIFICATIONS,
        };
        java.util.List<String> need = new java.util.ArrayList<>();
        for (String p : want) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need.add(p);
        }
        if (need.isEmpty()) {
            Dlg.message(this, "권한", "필요한 권한이 모두 있습니다.");
            return;
        }
        requestPermissions(need.toArray(new String[0]), 11);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "1.0.0";
        }
    }

    private int versionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Throwable t) {
            return 1;
        }
    }
}
