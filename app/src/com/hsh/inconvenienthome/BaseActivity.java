package com.hsh.inconvenienthome;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 위쪽 작은 글자 두 개(왼쪽·오른쪽)를 두는 껍데기. */
public class BaseActivity extends Activity {

    protected LinearLayout toolbar(String left, String right,
                                   View.OnClickListener onLeft, View.OnClickListener onRight) {
        LinearLayout bar = Ui.bar(this);
        TextView l = Ui.tv(this, left == null ? "" : left, 15, Ui.FG);
        l.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        if (onLeft != null) l.setOnClickListener(onLeft);
        bar.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView r = Ui.tv(this, right == null ? "" : right, 15, Ui.FG);
        r.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        if (onRight != null) r.setOnClickListener(onRight);
        bar.addView(r);
        return bar;
    }

    protected TextView menuRow(String text, View.OnClickListener onClick) {
        TextView row = Ui.row(this, text, 17, Ui.FG);
        row.setOnClickListener(onClick);
        return row;
    }
}
