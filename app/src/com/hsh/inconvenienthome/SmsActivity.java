package com.hsh.inconvenienthome;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import android.database.Cursor;
import android.provider.Telephony;

/** 문자 — 대화 목록. 한 줄에 수신/발신 · 번호 · 시각. */
public class SmsActivity extends BaseActivity {

    private LinearLayout list;
    private TextView empty;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);

        LinearLayout col = Ui.column(this);
        col.addView(toolbar("뒤로", "새 문자", v -> finish(),
                v -> startActivity(new Intent(this, ComposeActivity.class))));
        col.addView(Ui.line(this));

        empty = Ui.tv(this, "문자가 없습니다", 16, Ui.DIM);
        empty.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 24));
        col.addView(empty);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        list = Ui.column(this);
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(col);
        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        if (list == null) return;
        list.removeAllViews();
        String[] rows = Core.threads(System.currentTimeMillis(), Core.tzMinutes(), rawThreads());
        empty.setVisibility(rows.length == 0 ? android.view.View.VISIBLE : android.view.View.GONE);

        for (String line : rows) {
            String[] p = line.split("\t", -1);
            if (p.length < 3) continue;
            final String dir = p[0];
            final String label = p[1];
            final String when = p[2];
            final String address = p.length > 3 ? p[3] : "";
            final String thread = p.length > 4 ? p[4] : "";

            LinearLayout row = Ui.bar(this);
            row.setBackgroundColor(Ui.BG);
            row.setPadding(Ui.dp(this, 20), Ui.dp(this, 15), Ui.dp(this, 20), Ui.dp(this, 15));

            TextView d = Ui.tv(this, dir, 13, Ui.DIM);
            d.setWidth(Ui.dp(this, 42));
            row.addView(d);

            TextView l = Ui.tv(this, label, 18, Ui.FG);
            l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(l);

            TextView t = Ui.tv(this, when, 13, Ui.DIM);
            t.setGravity(Gravity.RIGHT);
            row.addView(t);

            row.setOnClickListener(v -> openThread(address, thread));
            row.setOnLongClickListener(v -> {
                Dlg.menu(this, label, new String[]{"전화 걸기", "문자 보내기", "닫기"}, pick -> {
                    if (pick == 0) startActivity(new Intent(Intent.ACTION_DIAL,
                            Uri.parse("tel:" + address)));
                    else if (pick == 1) openThread(address, thread);
                });
                return true;
            });
            list.addView(row);
            list.addView(Ui.line(this, 0xFF222222));
        }
    }

    private void openThread(String address, String thread) {
        Intent i = new Intent(this, ThreadActivity.class);
        i.putExtra(ThreadActivity.EXTRA_ADDRESS, address);
        i.putExtra(ThreadActivity.EXTRA_THREAD, thread);
        startActivity(i);
    }

    /** 문자 원본 — 엔진이 번호별로 묶고 최근 순으로 세운다. */
    private String rawThreads() {
        if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_SMS}, 31);
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (Cursor c = getContentResolver().query(Telephony.Sms.CONTENT_URI,
                new String[]{Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
                        Telephony.Sms.DATE, Telephony.Sms.TYPE},
                null, null, Telephony.Sms.DATE + " DESC")) {
            if (c != null) {
                int n = 0;
                while (c.moveToNext() && n < 600) {
                    n++;
                    String address = c.getString(1) == null ? "" : c.getString(1);
                    String body = c.getString(2) == null ? "" : c.getString(2);
                    sb.append(c.getLong(0)).append('\t')
                            .append(address.replace('\t', ' ')).append('\t')
                            .append(body.replace('\t', ' ').replace('\n', ' ')).append('\t')
                            .append(c.getLong(3)).append('\t')
                            .append(c.getInt(4)).append('\n');
                }
            }
        } catch (Throwable t) {
            return "";
        }
        return sb.toString();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        reload();
    }
}
