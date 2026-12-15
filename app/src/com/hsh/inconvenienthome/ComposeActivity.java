package com.hsh.inconvenienthome;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 새 문자 — SENDTO 로 다른 앱에서 넘어오는 경우도 받는다. */
public class ComposeActivity extends BaseActivity {

    private EditText to;
    private EditText body;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);

        LinearLayout col = Ui.column(this);
        col.addView(toolbar("뒤로", "보내기", v -> finish(), v -> send()));
        col.addView(Ui.line(this));

        to = Ui.edit(this, "받는 번호", 18);
        to.setSingleLine(true);
        to.setInputType(InputType.TYPE_CLASS_PHONE);
        col.addView(to);
        col.addView(Ui.line(this, 0xFF222222));

        body = Ui.edit(this, "내용", 17);
        body.setGravity(android.view.Gravity.TOP);
        body.setMinLines(6);
        col.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(col);
        readIntent(getIntent());
    }

    private void readIntent(Intent intent) {
        if (intent == null) return;
        Uri data = intent.getData();
        if (data != null) {
            String s = data.getSchemeSpecificPart();
            if (s != null) {
                int q = s.indexOf('?');
                String number = q >= 0 ? s.substring(0, q) : s;
                to.setText(number);
                if (q >= 0) {
                    String query = s.substring(q + 1);
                    int at = query.indexOf("body=");
                    if (at >= 0) body.setText(Uri.decode(query.substring(at + 5)));
                }
            }
        }
        if (intent.hasExtra(Intent.EXTRA_TEXT)) {
            String extra = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (extra != null) body.setText(extra);
        }
    }

    private void send() {
        String number = to.getText().toString().trim();
        String text = body.getText().toString().trim();
        if (number.isEmpty() || text.isEmpty()) {
            Dlg.toast(this, "번호와 내용을 적어 주세요");
            return;
        }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.SEND_SMS}, 41);
            return;
        }
        try {
            SmsManager.getDefault().sendTextMessage(number, null, text, null, null);
            Dlg.toast(this, "보냈습니다");
            Intent i = new Intent(this, ThreadActivity.class);
            i.putExtra(ThreadActivity.EXTRA_ADDRESS, number);
            i.putExtra(ThreadActivity.EXTRA_THREAD, "0");
            startActivity(i);
            finish();
        } catch (Throwable t) {
            Dlg.message(this, "문자", "보내지 못했습니다.\n" + t.getClass().getSimpleName());
        }
    }
}
