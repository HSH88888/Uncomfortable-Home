package com.hsh.inconvenienthome;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.telecom.TelecomManager;

/** 전화 — 글자 키패드, 최근 통화, 연락처. */
public class DialerActivity extends Activity implements DialerView.Host {

    private DialerView view;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);
        view = new DialerView(this, this);
        setContentView(view);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        Uri data = intent.getData();
        if (data != null) {
            String number = data.getSchemeSpecificPart();
            if (number != null) {
                String shown = Core.call("dial.set\n" + number);
                if (view != null) view.refreshNumber();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (view != null) {
            view.refreshNumber();
            view.setMode(view.mode());
        }
    }

    // ── DialerView.Host ─────────────────────────────────
    @Override
    public void call(String number) {
        if (number == null || number.isEmpty()) return;
        Uri uri = Uri.parse("tel:" + Uri.encode(number));
        try {
            TelecomManager tm = (TelecomManager) getSystemService(TELECOM_SERVICE);
            String self = getPackageName();
            if (tm != null && self.equals(tm.getDefaultDialerPackage())) {
                tm.placeCall(uri, null);
                return;
            }
        } catch (Throwable ignored) {
        }
        try {
            if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                startActivity(new Intent(Intent.ACTION_CALL, uri));
            } else {
                startActivity(new Intent(Intent.ACTION_DIAL, uri));
            }
        } catch (Throwable t) {
            Dlg.message(this, "전화", "전화를 걸지 못했습니다.\n전화 권한을 확인해 주세요.");
        }
    }

    @Override
    public void sms(String number) {
        Intent i = new Intent(this, ComposeActivity.class);
        i.setData(Uri.parse("smsto:" + number));
        startActivity(i);
    }

    @Override
    public void back() {
        finish();
    }

    /** 최근 통화 원본 — 엔진이 "수신 엄마 오후 2:32" 로 바꾼다. */
    @Override
    public String[] recents() {
        if (checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CALL_LOG}, 21);
            return new String[0];
        }
        StringBuilder sb = new StringBuilder();
        try (Cursor c = getContentResolver().query(CallLog.Calls.CONTENT_URI,
                new String[]{CallLog.Calls.TYPE, CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER,
                        CallLog.Calls.DATE},
                null, null, CallLog.Calls.DATE + " DESC")) {
            if (c != null) {
                int n = 0;
                while (c.moveToNext() && n < 300) {
                    n++;
                    String name = c.getString(1) == null ? "" : c.getString(1);
                    String number = c.getString(2) == null ? "" : c.getString(2);
                    sb.append(c.getInt(0)).append('\t')
                            .append(name.replace('\t', ' ')).append('\t')
                            .append(number.replace('\t', ' ')).append('\t')
                            .append(c.getLong(3)).append('\n');
                }
            }
        } catch (Throwable t) {
            return new String[0];
        }
        return Core.calls(System.currentTimeMillis(), Core.tzMinutes(), sb.toString());
    }

    /** 연락처 원본 — 엔진이 가나다 순으로 세운다. */
    @Override
    public String[] contacts() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, 22);
            return new String[0];
        }
        StringBuilder sb = new StringBuilder();
        try (Cursor c = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER},
                null, null, null)) {
            if (c != null) {
                int n = 0;
                while (c.moveToNext() && n < 2000) {
                    n++;
                    String name = c.getString(0) == null ? "" : c.getString(0);
                    String number = c.getString(1) == null ? "" : c.getString(1);
                    sb.append(name.replace('\t', ' ')).append('\t')
                            .append(number.replace('\t', ' ')).append('\n');
                }
            }
        } catch (Throwable t) {
            return new String[0];
        }
        return Core.contacts(sb.toString());
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (view != null) view.setMode(view.mode());
    }
}
