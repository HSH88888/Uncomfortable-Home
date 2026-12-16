package com.hsh.inconvenienthome;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.view.View;
import android.view.WindowManager;

import java.util.ArrayList;
import java.util.List;

/** 홈 — 할 일·시계·달력·마이크·완료·전화·문자·카톡·모든 앱. */
public class HomeActivity extends Activity implements HomeView.Host {

    private static final int REQ_SPEECH = 101;
    private static final int REQ_PERMS = 7;

    private HomeView view;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (view != null) view.tick();
            handler.postDelayed(this, 5000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        Store.init(this);
        view = new HomeView(this, this);
        setContentView(view);
        if (!Core.ok()) {
            Dlg.message(this, "엔진 없음",
                    "Rust 엔진(libihcore.so)을 읽지 못했습니다.\n이 기기에서는 계산 화면이 열리지 않습니다.");
        }
        askPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (view != null) view.refresh();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    public void onBackPressed() {
        // 홈이면 뒤로 가도 그대로 둔다.
        if (isDefaultHome()) return;
        super.onBackPressed();
    }

    private boolean isDefaultHome() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        String me = getPackageName();
        List<android.content.pm.ResolveInfo> list = getPackageManager()
                .queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY);
        for (android.content.pm.ResolveInfo ri : list) {
            if (ri.activityInfo != null && me.equals(ri.activityInfo.packageName)) return true;
        }
        return false;
    }

    private void askPermissions() {
        String[] want = {
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_SMS,
                Manifest.permission.SEND_SMS,
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.POST_NOTIFICATIONS,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.ANSWER_PHONE_CALLS,
        };
        List<String> need = new ArrayList<>();
        for (String p : want) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need.add(p);
        }
        if (!need.isEmpty()) {
            requestPermissions(need.toArray(new String[0]), REQ_PERMS);
        }
    }

    // ── HomeView.Host ───────────────────────────────────
    @Override
    public void onAdd() {
        Dlg.prompt(this, "할 일", "", text -> {
            Store.add(this, text);
            if (view != null) view.refresh();
        });
    }

    @Override
    public void onComplete(int index) {
        Store.complete(this, index);
        if (view != null) view.refresh();
    }

    @Override
    public void onEdit(int index) {
        String[] items = Core.todoLines();
        final String current = (index >= 0 && index < items.length) ? items[index] : "";
        Dlg.menu(this, "할 일", new String[]{"수정", "삭제", "닫기"}, pick -> {
            if (pick == 0) {
                Dlg.prompt(this, "할 일 고치기", current, text -> {
                    Store.update(this, index, text);
                    if (view != null) view.refresh();
                });
            } else if (pick == 1) {
                Dlg.confirm(this, "삭제", "\"" + current + "\" 를 지울까요?", "지우기", () -> {
                    Store.remove(this, index);
                    if (view != null) view.refresh();
                });
            }
        });
    }

    @Override
    public void onCalendar() {
        startActivity(new Intent(this, CalendarActivity.class));
    }

    @Override
    public void onMic() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "할 일을 말하세요");
        try {
            if (i.resolveActivity(getPackageManager()) != null) {
                startActivityForResult(i, REQ_SPEECH);
                return;
            }
        } catch (Throwable ignored) {
        }
        Dlg.prompt(this, "할 일", "", text -> {
            Store.add(this, text);
            if (view != null) view.refresh();
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_SPEECH && res == RESULT_OK && data != null) {
            ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (list != null && !list.isEmpty()) {
                Store.add(this, list.get(0));
                if (view != null) view.refresh();
            }
        }
    }

    @Override
    public void onDone() {
        startActivity(new Intent(this, DoneActivity.class));
    }

    @Override
    public void onDialer() {
        startActivity(new Intent(this, DialerActivity.class));
    }

    @Override
    public void onSms() {
        startActivity(new Intent(this, SmsActivity.class));
    }

    @Override
    public void onKakao() {
        Intent i = getPackageManager().getLaunchIntentForPackage("com.kakao.talk");
        if (i == null) {
            Dlg.message(this, "카카오톡", "카카오톡이 설치되어 있지 않습니다.");
            return;
        }
        try {
            startActivity(i);
        } catch (Throwable t) {
            Dlg.message(this, "카카오톡", "카카오톡을 열지 못했습니다.");
        }
    }

    @Override
    public void onAllApps() {
        startActivity(new Intent(this, AllAppsActivity.class));
    }

    @Override
    public void onShowBigClock() {
        // 시간 글자를 짧게 눌렀다 — 켜기만 한다. 이미 켜져 있어도 그대로다(끄기는 휴지통으로).
        Store.showBigClock(this);
        if (view != null) view.refresh();
    }

    @Override
    public void onHideBigClock() {
        // 원형 시계를 휴지통에 버렸다 — 시계를 끈다.
        Store.hideBigClock(this);
        if (view != null) view.refresh();
    }

    @Override
    public void onMove(String id, float x, float y) {
        Store.move(this, id, x, y);
        if (view != null) view.refresh();
    }

    @Override
    public void onDeleteTodo(int index) {
        // 할 일을 휴지통에 놓았다 — 그 자리에서 바로 지운다(완료 목록으로 가지 않는다).
        Store.remove(this, index);
        if (view != null) view.refresh();
    }

    @Override
    public void onScaleBigClock(float scale) {
        Store.scaleClock(this, scale);
        if (view != null) view.refresh();
    }
}
