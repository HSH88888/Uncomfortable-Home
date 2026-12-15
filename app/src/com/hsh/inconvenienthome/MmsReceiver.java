package com.hsh.inconvenienthome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * MMS 알림(WAP PUSH)을 받는 자리.
 *
 * <p>v1.0.0 은 MMS 를 내려받지 않는다. 기본 문자 앱이 되려면 이 리시버가 있어야 해서
 * 자리만 지킨다 — 문자(SMS)는 {@link SmsDeliverReceiver} 가 받는다.
 */
public class MmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // MMS 는 아직 다루지 않는다.
    }
}
