package com.hsh.inconvenienthome;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsMessage;

/**
 * 기본 문자 앱으로서 들어온 문자를 받아 문자함에 넣는다.
 *
 * <p>기본 문자 앱이 되면 시스템은 이 리시버로만 문자를 보낸다 — 여기서 넣지 않으면 문자가 사라진다.
 */
public class SmsDeliverReceiver extends BroadcastReceiver {

    private static final String CHANNEL = "sms";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        SmsMessage[] messages;
        try {
            messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        } catch (Throwable t) {
            return;
        }
        if (messages == null || messages.length == 0) return;

        StringBuilder body = new StringBuilder();
        String address = "";
        long when = 0;
        for (SmsMessage m : messages) {
            if (m == null) continue;
            if (address.isEmpty() && m.getDisplayOriginatingAddress() != null) {
                address = m.getDisplayOriginatingAddress();
            }
            body.append(m.getMessageBody() == null ? "" : m.getMessageBody());
            if (when == 0) when = m.getTimestampMillis();
        }
        if (address.isEmpty() || body.length() == 0) return;
        if (when == 0) when = System.currentTimeMillis();

        ContentValues cv = new ContentValues();
        cv.put(Telephony.Sms.ADDRESS, address);
        cv.put(Telephony.Sms.BODY, body.toString());
        cv.put(Telephony.Sms.DATE, when);
        cv.put(Telephony.Sms.DATE_SENT, when);
        cv.put(Telephony.Sms.READ, 0);
        cv.put(Telephony.Sms.SEEN, 0);
        cv.put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX);
        try {
            context.getContentResolver().insert(Telephony.Sms.Inbox.CONTENT_URI, cv);
        } catch (Throwable ignored) {
        }

        notify(context, address, body.toString());
    }

    private void notify(Context context, String address, String text) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(CHANNEL, "문자", NotificationManager.IMPORTANCE_HIGH);
            ch.setShowBadge(true);
            nm.createNotificationChannel(ch);

            String shown = Core.call("number\n" + address);
            if (Core.isError(shown) || shown.isEmpty()) shown = address;

            Intent open = new Intent(context, ThreadActivity.class);
            open.putExtra(ThreadActivity.EXTRA_ADDRESS, address);
            open.putExtra(ThreadActivity.EXTRA_THREAD, "0");
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(context, 1, open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            Notification n = new Notification.Builder(context, CHANNEL)
                    .setSmallIcon(android.R.drawable.sym_action_chat)
                    .setContentTitle(shown)
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build();
            nm.notify(address.hashCode() & 0xFFFF, n);
        } catch (Throwable ignored) {
        }
    }
}
