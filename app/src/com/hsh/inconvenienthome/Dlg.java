package com.hsh.inconvenienthome;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 검은 바탕에 흰 글자뿐인 작은 창 — 입력, 고르기, 알림. */
public final class Dlg {

    public interface OnText {
        void on(String text);
    }

    public interface OnPick {
        void on(int index);
    }

    private Dlg() {}

    private static Dialog shell(Activity a, LinearLayout body) {        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        body.setBackgroundColor(Ui.BG);
        d.setContentView(body);
        d.setOnShowListener(x -> {
            Window w = d.getWindow();
            if (w != null) {
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                w.setBackgroundDrawable(new ColorDrawable(Ui.BG));
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.dimAmount = 0.78f;
                w.setAttributes(lp);
            }
        });
        return d;
    }

    private static LinearLayout body(Activity a) {
        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 6));
        return col;
    }

    private static TextView label(Activity a, String text, float size, int color) {
        TextView t = Ui.tv(a, text, size, color);
        t.setPadding(0, 0, 0, Ui.dp(a, 8));
        return t;
    }

    private static LinearLayout buttons(Activity a, String[] labels, OnPick pick) {
        LinearLayout bar = Ui.bar(a);
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView b = Ui.cell(a, labels[i], 17, i == labels.length - 1 ? Ui.FG : Ui.MID);
            b.setOnClickListener(v -> pick.on(index));
            bar.addView(b);
        }
        return bar;
    }

    /** 직접 만든 내용을 검은 창에 담는다. */
    public static Dialog panel(Activity a, LinearLayout body) {
        return shell(a, body);
    }

    /** 한 줄 입력 창. */
    public static void prompt(Activity a, String title, String initial, OnText onOk) {
        LinearLayout col = body(a);
        if (title != null && !title.isEmpty()) col.addView(label(a, title, 13, Ui.DIM));
        EditText edit = Ui.edit(a, "", 20);
        edit.setSingleLine(true);
        edit.setInputType(InputType.TYPE_CLASS_TEXT);
        edit.setText(initial == null ? "" : initial);
        edit.setSelection(edit.getText().length());
        col.addView(edit);
        col.addView(Ui.line(a));

        final Dialog d = shell(a, col);
        LinearLayout bar = buttons(a, new String[]{"취소", "저장"}, index -> {
            if (index == 1) {
                String text = edit.getText().toString();
                d.dismiss();
                onOk.on(text);
            } else {
                d.dismiss();
            }
        });
        col.addView(bar);
        d.show();
        edit.requestFocus();
        Window w = d.getWindow();
        if (w != null) {
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    /** 글자 메뉴. */
    public static void menu(Activity a, String title, String[] items, OnPick onPick) {
        LinearLayout col = body(a);
        if (title != null && !title.isEmpty()) col.addView(label(a, title, 13, Ui.DIM));
        for (int i = 0; i < items.length; i++) {
            final int index = i;
            TextView row = Ui.row(a, items[i], 18, Ui.FG);
            row.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 14));
            col.addView(row);
            col.addView(Ui.line(a, 0xFF222222));
            row.setOnClickListener(v -> onPick.on(index));
        }
        final Dialog d = shell(a, col);
        LinearLayout bar = buttons(a, new String[]{"닫기"}, index -> d.dismiss());
        col.addView(bar);
        d.show();
    }

    /** 글자 버튼 여러 개를 한 줄로 — [열기 · 앱 정보 · 제거]. */
    public static void actions(Activity a, String title, String note, String[] labels, OnPick pick) {
        LinearLayout col = body(a);
        if (title != null && !title.isEmpty()) col.addView(label(a, title, 17, Ui.FG));
        if (note != null && !note.isEmpty()) {
            TextView n = Ui.tv(a, note, 13, Ui.DIM);
            n.setPadding(0, 0, 0, Ui.dp(a, 10));
            col.addView(n);
        }
        final Dialog d = shell(a, col);
        col.addView(buttons(a, labels, index -> {
            d.dismiss();
            pick.on(index);
        }));
        d.show();
    }

    /** 알림. */
    public static Dialog message(Activity a, String title, String text) {
        return message(a, title, text, null, null);
    }

    /** 알림 + 곁들이는 버튼 하나 — [닫기] [다운로드]. */
    public static Dialog message(Activity a, String title, String text,
                                 String action, Runnable onAction) {
        LinearLayout col = body(a);
        if (title != null && !title.isEmpty()) col.addView(label(a, title, 13, Ui.DIM));
        TextView body = Ui.tv(a, text, 17, Ui.FG);
        body.setLineSpacing(Ui.dp(a, 6), 1f);
        body.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 10));
        col.addView(body);
        final Dialog d = shell(a, col);
        if (action == null || action.isEmpty()) {
            col.addView(buttons(a, new String[]{"닫기"}, index -> d.dismiss()));
        } else {
            col.addView(buttons(a, new String[]{"닫기", action}, index -> {
                d.dismiss();
                if (index == 1 && onAction != null) onAction.run();
            }));
        }
        d.show();
        return d;
    }

    /** 확인을 받는 창 — "예"를 누르면 true. */
    public static void confirm(Activity a, String title, String text, String yes, Runnable onYes) {
        LinearLayout col = body(a);
        if (title != null && !title.isEmpty()) col.addView(label(a, title, 13, Ui.DIM));
        col.addView(Ui.tv(a, text, 17, Ui.FG));
        final Dialog d = shell(a, col);
        col.addView(buttons(a, new String[]{"취소", yes}, index -> {
            d.dismiss();
            if (index == 1) onYes.run();
        }));
        d.show();
    }

    /** 화면 가운데 글자 한 줄(토스트 대신). */
    public static void toast(Activity a, String text) {
        TextView t = Ui.tv(a, text, 15, Ui.FG);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(a, 18), Ui.dp(a, 12), Ui.dp(a, 18), Ui.dp(a, 12));
        t.setBackgroundColor(0xEE000000);
        android.widget.Toast toast = new android.widget.Toast(a);
        toast.setView(t);
        toast.setDuration(android.widget.Toast.LENGTH_SHORT);
        toast.show();
    }
}
