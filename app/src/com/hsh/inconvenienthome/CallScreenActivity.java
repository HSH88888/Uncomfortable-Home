package com.hsh.inconvenienthome;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.VideoProfile;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 통화 중 화면 — 이름·상태·시간과 글자 버튼 몇 개뿐. */
public class CallScreenActivity extends BaseActivity {

    private static CallScreenActivity instance;

    private TextView name;
    private TextView number;
    private TextView state;
    private TextView timer;
    private LinearLayout buttons;

    private boolean muted;
    private boolean speaker;
    private long connectAt;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateTimer();
            handler.postDelayed(this, 1000);
        }
    };

    public static void close() {
        CallScreenActivity a = instance;
        if (a != null) {
            a.runOnUiThread(a::finish);
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        instance = this;
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout col = Ui.column(this);
        col.setPadding(Ui.dp(this, 24), Ui.dp(this, 0), Ui.dp(this, 24), Ui.dp(this, 24));

        state = Ui.tv(this, "", 15, Ui.DIM);
        state.setPadding(0, Ui.dp(this, 40), 0, Ui.dp(this, 8));
        col.addView(state);

        name = Ui.tv(this, "", 30, Ui.FG);
        name.setGravity(Gravity.CENTER_HORIZONTAL);
        name.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 6));
        col.addView(name, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        number = Ui.tv(this, "", 17, Ui.MID);
        number.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(number);

        timer = Ui.tv(this, "", 26, Ui.FG);
        timer.setGravity(Gravity.CENTER_HORIZONTAL);
        timer.setPadding(0, Ui.dp(this, 40), 0, 0);
        col.addView(timer);

        View spacer = new View(this);
        col.addView(spacer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        col.addView(Ui.line(this));
        buttons = Ui.bar(this);
        col.addView(buttons);
        col.addView(Ui.line(this));

        setContentView(col);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    protected void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    private Call currentCall() {
        HomeInCallService s = HomeInCallService.instance();
        return s == null ? null : s.call();
    }

    private void render() {
        Call call = currentCall();
        if (call == null) {
            finish();
            return;
        }
        Call.Details d = call.getDetails();
        String displayName = d.getCallerDisplayName() == null ? "" : d.getCallerDisplayName();
        String rawNumber = "";
        Uri handle = d.getHandle();
        if (handle != null) {
            rawNumber = handle.getSchemeSpecificPart() == null ? "" : handle.getSchemeSpecificPart();
        }
        String shownNumber = Core.call("number\n" + rawNumber);
        if (Core.isError(shownNumber)) shownNumber = rawNumber;

        name.setText(displayName.isEmpty() ? shownNumber : displayName);
        number.setText(displayName.isEmpty() ? "" : shownNumber);

        int st = call.getState();
        buttons.removeAllViews();
        if (st == Call.STATE_RINGING) {
            state.setText("벨이 울립니다");
            timer.setText("");
            addButton("받기", () -> {
                call.answer(VideoProfile.STATE_AUDIO_ONLY);
                render();
            });
            addButton("거절", () -> {
                call.reject(false, null);
                finish();
            });
        } else {
            switch (st) {
                case Call.STATE_DIALING:
                case Call.STATE_CONNECTING:
                    state.setText("거는 중");
                    break;
                case Call.STATE_ACTIVE:
                    state.setText("통화 중");
                    if (connectAt == 0) connectAt = d.getConnectTimeMillis();
                    break;
                case Call.STATE_DISCONNECTED:
                    state.setText("통화가 끝났습니다");
                    break;
                case Call.STATE_HOLDING:
                    state.setText("보류 중");
                    break;
                default:
                    state.setText("통화");
                    break;
            }
            addButton(speaker ? "스피커 켜짐" : "스피커", () -> {
                speaker = !speaker;
                HomeInCallService s = HomeInCallService.instance();
                if (s != null) {
                    s.setAudioRoute(speaker ? CallAudioState.ROUTE_SPEAKER : CallAudioState.ROUTE_EARPIECE);
                }
                render();
            });
            addButton(muted ? "음소거 켜짐" : "음소거", () -> {
                muted = !muted;
                HomeInCallService s = HomeInCallService.instance();
                if (s != null) s.setMuted(muted);
                render();
            });
            addButton("끊기", () -> {
                call.disconnect();
                finish();
            });
        }
        updateTimer();
    }

    private void addButton(String label, Runnable action) {
        TextView b = Ui.cell(this, label, 18, Ui.FG);
        b.setOnClickListener(v -> action.run());
        buttons.addView(b);
    }

    private void updateTimer() {
        Call call = currentCall();
        if (call == null) return;
        if (call.getState() != Call.STATE_ACTIVE) return;
        long started = connectAt > 0 ? connectAt : call.getDetails().getConnectTimeMillis();
        if (started <= 0) started = System.currentTimeMillis();
        long secs = Math.max(0, (System.currentTimeMillis() - started) / 1000);
        String t = Core.duration(secs);
        if (!Core.isError(t)) timer.setText(t);
    }

    @Override
    public void onBackPressed() {
        // 통화 중에는 뒤로 가기로 화면만 내린다.
        moveTaskToBack(true);
    }
}
