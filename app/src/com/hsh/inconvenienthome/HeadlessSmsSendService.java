package com.hsh.inconvenienthome;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.telephony.SmsManager;

/**
 * 다른 앱이 "이 번호로 답장해 줘" 하고 부를 때의 자리(RESPOND_VIA_MESSAGE).
 *
 * <p>기본 문자 앱의 네 요소 중 하나라 있어야 하고, 실제로 답장도 보낸다.
 */
public class HeadlessSmsSendService extends Service {

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            if (intent != null) {
                Uri data = intent.getData();
                String number = data == null ? "" : data.getSchemeSpecificPart();
                if (number != null && number.startsWith("+")) {
                    number = number.substring(1);
                }
                String text = intent.getStringExtra(Intent.EXTRA_TEXT);
                if (text == null) text = intent.getStringExtra("sms_body");
                if (number != null && !number.isEmpty() && text != null && !text.isEmpty()) {
                    SmsManager.getDefault().sendTextMessage(number, null, text, null, null);
                }
            }
        } catch (Throwable ignored) {
        }
        stopSelf(startId);
        return START_NOT_STICKY;
    }
}
