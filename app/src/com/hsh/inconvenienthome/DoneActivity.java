package com.hsh.inconvenienthome;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 완료한 일 — 누르면 되돌리고, 길게 누르면 지운다. */
public class DoneActivity extends Activity {

    private LinearLayout list;
    private TextView empty;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);

        LinearLayout col = Ui.column(this);
        LinearLayout top = Ui.bar(this);
        TextView back = Ui.tv(this, "뒤로", 15, Ui.FG);
        back.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView clear = Ui.tv(this, "비우기", 15, Ui.FG);
        clear.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        clear.setOnClickListener(v -> {
            String[] done = Core.doneLines();
            if (done.length == 0) return;
            Dlg.confirm(this, "비우기", "완료한 일 " + done.length + "개를 모두 지울까요?", "비우기", () -> {
                Store.clearDone(this);
                reload();
            });
        });
        top.addView(clear);
        col.addView(top);
        col.addView(Ui.line(this));

        empty = Ui.tv(this, "완료한 일이 없습니다", 16, Ui.DIM);
        empty.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 24));
        col.addView(empty);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        list = Ui.column(this);
        sv.addView(list, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(col);
        reload();
    }

    private void reload() {
        list.removeAllViews();
        String[] done = Core.doneLines();
        empty.setVisibility(done.length == 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        for (int i = 0; i < done.length; i++) {
            final int index = i;
            final String text = done[i];
            TextView row = Ui.tv(this, text, 18, Ui.MID);
            row.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setOnClickListener(v -> {
                Store.restore(this, index);
                reload();
            });
            row.setOnLongClickListener(v -> {
                Dlg.menu(this, text, new String[]{"되돌리기", "지우기", "닫기"}, pick -> {
                    if (pick == 0) {
                        Store.restore(this, index);
                        reload();
                    } else if (pick == 1) {
                        Store.removeDone(this, index);
                        reload();
                    }
                });
                return true;
            });
            list.addView(row);
            list.addView(Ui.line(this, 0xFF222222));
        }
    }
}
