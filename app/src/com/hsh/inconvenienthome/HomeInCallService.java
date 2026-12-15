package com.hsh.inconvenienthome;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;

/**
 * 기본 전화 앱이 되면 통화를 이어받는 곳.
 *
 * <p>벨은 여기서 울리고, 화면은 {@link CallScreenActivity} 가 그린다.
 */
public class HomeInCallService extends InCallService {

    private static HomeInCallService instance;

    private static final String CHANNEL = "call";
    private static final int CALL_NOTIFY = 1001;

    private Call call;
    private Ringtone ringtone;

    private final Call.Callback callback = new Call.Callback() {
        @Override
        public void onStateChanged(Call c, int state) {
            if (state == Call.STATE_RINGING) {
                startRinging();
            } else {
                stopRinging();
            }
            pushScreen();
        }

        @Override
        public void onDetailsChanged(Call c, Call.Details details) {
            pushScreen();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
    }

    @Override
    public void onDestroy() {
        stopRinging();
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onCallAdded(Call c) {
        super.onCallAdded(c);
        call = c;
        c.registerCallback(callback);
        if (c.getState() == Call.STATE_RINGING) startRinging();
        pushScreen();
    }

    @Override
    public void onCallRemoved(Call c) {
        super.onCallRemoved(c);
        c.unregisterCallback(callback);
        stopRinging();
        if (call == c) call = null;
        CallScreenActivity.close();
    }

    @Override
    public void onCallAudioStateChanged(CallAudioState state) {
        pushScreen();
    }

    private void pushScreen() {
        // 벨이 울릴 때는 전체 화면 알림으로 띄운다 — 백그라운드 활동 시작 제한을 피한다.
        Call c = call;
        boolean ringing = c != null && c.getState() == Call.STATE_RINGING;
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) {
                if (ringing) {
                    NotificationChannel ch = new NotificationChannel(CHANNEL, "전화",
                            NotificationManager.IMPORTANCE_HIGH);
                    ch.setDescription("오는 전화");
                    nm.createNotificationChannel(ch);
                    Intent full = new Intent(this, CallScreenActivity.class);
                    full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    PendingIntent pi = PendingIntent.getActivity(this, 2, full,
                            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                    Notification n = new Notification.Builder(this, CHANNEL)
                            .setSmallIcon(android.R.drawable.sym_action_call)
                            .setContentTitle("전화가 옵니다")
                            .setContentText("불편한 홈")
                            .setCategory(Notification.CATEGORY_CALL)
                            .setOngoing(true)
                            .setFullScreenIntent(pi, true)
                            .setContentIntent(pi)
                            .build();
                    nm.notify(CALL_NOTIFY, n);
                } else {
                    nm.cancel(CALL_NOTIFY);
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            Intent i = new Intent(this, CallScreenActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    private void startRinging() {
        if (ringtone != null && ringtone.isPlaying()) return;
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            ringtone = RingtoneManager.getRingtone(this, uri);
            if (ringtone != null) {
                ringtone.setLooping(true);
                ringtone.play();
            }
        } catch (Throwable ignored) {
        }
    }

    private void stopRinging() {
        try {
            if (ringtone != null && ringtone.isPlaying()) ringtone.stop();
        } catch (Throwable ignored) {
        }
        ringtone = null;
    }

    public static HomeInCallService instance() {
        return instance;
    }

    public Call call() {
        return call;
    }
}
