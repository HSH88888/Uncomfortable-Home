package com.hsh.inconvenienthome;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** 달력 — 흑백 글자 격자, 날짜를 누르면 그날의 메모와 시스템 달력 열기. */
public class CalendarActivity extends Activity {

    private CalendarView grid;
    private TextView monthLabel;
    private final Calendar shown = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);
        int year = shown.get(Calendar.YEAR);
        int month = shown.get(Calendar.MONTH) + 1;

        LinearLayout col = Ui.column(this);

        // 위: 뒤로 · 오늘
        LinearLayout top = Ui.bar(this);
        TextView back = Ui.tv(this, "뒤로", 15, Ui.FG);
        back.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView todayBtn = Ui.tv(this, "오늘", 15, Ui.FG);
        todayBtn.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        todayBtn.setOnClickListener(v -> {
            shown.setTimeInMillis(System.currentTimeMillis());
            setMonth(shown.get(Calendar.YEAR), shown.get(Calendar.MONTH) + 1);
        });
        top.addView(todayBtn);
        col.addView(top);
        col.addView(Ui.line(this));

        // 달 옮기기
        LinearLayout monthRow = Ui.bar(this);
        TextView prev = Ui.cell(this, "‹", 26, Ui.FG);
        prev.setOnClickListener(v -> {
            shown.add(Calendar.MONTH, -1);
            setMonth(shown.get(Calendar.YEAR), shown.get(Calendar.MONTH) + 1);
        });
        monthLabel = Ui.tv(this, "", 24, Ui.FG);
        monthLabel.setGravity(Gravity.CENTER);
        monthLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 3f));
        TextView next = Ui.cell(this, "›", 26, Ui.FG);
        next.setOnClickListener(v -> {
            shown.add(Calendar.MONTH, 1);
            setMonth(shown.get(Calendar.YEAR), shown.get(Calendar.MONTH) + 1);
        });
        monthRow.addView(prev);
        monthRow.addView(monthLabel);
        monthRow.addView(next);
        col.addView(monthRow);

        grid = new CalendarView(this, this::openDay);
        grid.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(grid);

        col.addView(Ui.line(this));
        TextView sys = Ui.row(this, "시스템 달력 열기", 16, Ui.FG);
        sys.setGravity(Gravity.CENTER);
        sys.setOnClickListener(v -> openSystemCalendar());
        col.addView(sys);

        setContentView(col);
        setMonth(year, month);
    }

    private void setMonth(int year, int month) {
        grid.setMonth(year, month);
        monthLabel.setText(year + " " + month + "월");
    }

    private void openSystemCalendar() {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI);
            startActivity(i);
        } catch (Throwable t) {
            Dlg.message(this, "시스템 달력", "이 기기에서 달력 앱을 열지 못했습니다.");
        }
    }

    /** 그날 메모 창 — 더하기·지우기·시스템 달력. */
    private void openDay(int year, int month, int day) {
        final String key = String.format(java.util.Locale.KOREA, "%04d-%02d-%02d", year, month, day);
        LinearLayout col = Ui.column(this);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 6));

        TextView title = Ui.tv(this, year + "년 " + month + "월 " + day + "일", 13, Ui.DIM);
        title.setPadding(0, 0, 0, Ui.dp(this, 6));
        col.addView(title);
        col.addView(Ui.line(this));

        final Dialog d = Dlg.panel(this, col);
        final List<String> memos = java.util.Arrays.asList(Core.memos(key));
        if (memos.isEmpty()) {
            TextView none = Ui.tv(this, "적어 둔 것이 없습니다", 16, Ui.DIM);
            none.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
            col.addView(none);
        }
        for (int i = 0; i < memos.size(); i++) {
            final int index = i;
            TextView row = Ui.tv(this, "· " + memos.get(i), 17, Ui.FG);
            row.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
            row.setOnClickListener(v -> Dlg.confirm(this, "지우기",
                    "\"" + memos.get(index) + "\" 를 지울까요?", "지우기", () -> {
                        Store.removeMemo(this, key, index);
                        d.dismiss();
                        grid.reload();
                        openDay(year, month, day);
                    }));
            col.addView(row);
        }

        TextView add = Ui.tv(this, "메모 추가", 17, Ui.FG);
        add.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        add.setOnClickListener(v -> {
            d.dismiss();
            Dlg.prompt(this, Core.memos(key).length == 0 ? "메모" : "메모 추가", "", text -> {
                Store.addMemo(this, key, text);
                grid.reload();
            });
        });
        col.addView(Ui.line(this, 0xFF222222));
        col.addView(add);

        TextView call = Ui.tv(this, "시스템 달력", 17, Ui.MID);
        call.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        call.setOnClickListener(v -> {
            d.dismiss();
            openSystemCalendar();
        });
        col.addView(call);
        col.addView(Ui.line(this, 0xFF222222));

        LinearLayout bar = Ui.bar(this);
        TextView close = Ui.cell(this, "닫기", 17, Ui.FG);
        close.setOnClickListener(v -> d.dismiss());
        bar.addView(close);
        col.addView(bar);

        d.show();
    }
}
