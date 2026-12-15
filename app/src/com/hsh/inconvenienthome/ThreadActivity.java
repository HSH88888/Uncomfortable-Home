package com.hsh.inconvenienthome;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 한 사람과 주고받은 글자 — 말풍선 없이 시각과 글만. */
public class ThreadActivity extends BaseActivity {

    public static final String EXTRA_ADDRESS = "address";
    public static final String EXTRA_THREAD = "thread";

    private String address = "";
    private String thread = "";
    private LinearLayout body;
    private ScrollView scroll;
    private EditText input;
    private TextView title;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);
        address = getIntent().getStringExtra(EXTRA_ADDRESS);
        thread = getIntent().getStringExtra(EXTRA_THREAD);
        if (address == null) address = "";
        if (thread == null) thread = "";

        LinearLayout col = Ui.column(this);
        col.addView(toolbar("뒤로", "전화", v -> finish(), v -> dial()));
        col.addView(Ui.line(this));

        title = Ui.tv(this, "", 18, Ui.FG);
        title.setPadding(Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 20), Ui.dp(this, 12));
        col.addView(title);
        col.addView(Ui.line(this, 0xFF222222));

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        body = Ui.column(this);
        scroll.addView(body);
        col.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        col.addView(Ui.line(this));
        LinearLayout bar = Ui.bar(this);
        input = Ui.edit(this, "문자 입력", 17);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(input);
        TextView send = Ui.tv(this, "보내기", 17, Ui.FG);
        send.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        send.setOnClickListener(v -> sendText());
        bar.addView(send);
        col.addView(bar);

        setContentView(col);
        refreshTitle();
        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void refreshTitle() {
        String shown = Core.call("number\n" + address);
        if (Core.isError(shown) || shown.isEmpty()) shown = address;
        title.setText(shown);
    }

    private void dial() {
        if (address.isEmpty()) return;
        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + address)));
    }

    private void reload() {
        if (body == null) return;
        body.removeAllViews();
        String[] rows = Core.messages(System.currentTimeMillis(), Core.tzMinutes(), rawMessages());
        if (rows.length == 0) {
            TextView none = Ui.tv(this, "주고받은 문자가 없습니다", 15, Ui.DIM);
            none.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20));
            body.addView(none);
            return;
        }
        for (String line : rows) {
            String[] p = line.split("\t", -1);
            if (p.length < 3) continue;
            String dir = p[0];
            String when = p[1];
            String text = p[2];

            LinearLayout item = Ui.column(this);
            item.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10));
            TextView head = Ui.tv(this, dir + "  " + when, 12, Ui.DIM);
            item.addView(head);
            TextView msg = Ui.tv(this, text, 17, Ui.FG);
            msg.setLineSpacing(Ui.dp(this, 5), 1f);
            item.addView(msg);
            item.setOnLongClickListener(v -> {
                Dlg.menu(this, when, new String[]{"복사", "닫기"}, pick -> {
                    if (pick == 0) {
                        android.content.ClipboardManager cm =
                                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("문자", text));
                            Dlg.toast(this, "복사했습니다");
                        }
                    }
                });
                return true;
            });
            body.addView(item);
            body.addView(Ui.line(this, 0xFF1A1A1A));
        }
        scroll.post(() -> scroll.fullScroll(android.view.View.FOCUS_DOWN));
    }

    private String rawMessages() {
        if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_SMS}, 32);
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String selection;
        String[] args;
        if (!thread.isEmpty() && !"0".equals(thread)) {
            selection = Telephony.Sms.THREAD_ID + " = ?";
            args = new String[]{thread};
        } else {
            selection = Telephony.Sms.ADDRESS + " = ?";
            args = new String[]{address};
        }
        try (Cursor c = getContentResolver().query(Telephony.Sms.CONTENT_URI,
                new String[]{Telephony.Sms.TYPE, Telephony.Sms.DATE, Telephony.Sms.BODY},
                selection, args, Telephony.Sms.DATE + " ASC")) {
            if (c != null) {
                int n = 0;
                while (c.moveToNext() && n < 1000) {
                    n++;
                    String text = c.getString(2) == null ? "" : c.getString(2);
                    sb.append(c.getInt(0)).append('\t')
                            .append(c.getLong(1)).append('\t')
                            .append(text.replace('\t', ' ').replace('\n', ' ')).append('\n');
                }
            }
        } catch (Throwable t) {
            return "";
        }
        return sb.toString();
    }

    private void sendText() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        if (address.isEmpty()) {
            Dlg.toast(this, "받는 번호가 없습니다");
            return;
        }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.SEND_SMS}, 33);
            return;
        }
        try {
            SmsManager sm = SmsManager.getDefault();
            sm.sendTextMessage(address, null, text, null, null);
            input.setText("");
            reload();
        } catch (Throwable t) {
            Dlg.message(this, "문자", "보내지 못했습니다.\n" + t.getClass().getSimpleName());
        }
    }
}
