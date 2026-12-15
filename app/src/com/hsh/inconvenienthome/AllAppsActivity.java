package com.hsh.inconvenienthome;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 모든 앱 — 아이콘 없이 책 한 페이지 같은 문단.
 *
 * <p>순서·묶음·검색은 엔진이 정하고, 여기서는 글자를 잇고 누를 수 있게만 한다.
 */
public class AllAppsActivity extends BaseActivity {

    private TextView body;
    private EditText search;
    private final Map<String, String> components = new HashMap<>();
    private String raw = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.init(this);

        LinearLayout col = Ui.column(this);
        col.addView(toolbar("뒤로", "설정", v -> finish(), v -> openSettings()));
        col.addView(Ui.line(this));

        search = Ui.edit(this, "검색", 18);
        search.setSingleLine(true);
        search.setBackground(null);
        search.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14));
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                render(s.toString());
            }
        });
        col.addView(search);
        col.addView(Ui.line(this));

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        body = Ui.tv(this, "", 17, Ui.FG);
        body.setLineSpacing(Ui.dp(this, 9), 1f);
        body.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 40));
        body.setMovementMethod(LinkMovementMethod.getInstance());
        body.setHighlightColor(Color.TRANSPARENT);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(col);
        loadApps();
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    /** 설치된 실행 앱을 "이름\t구성요소" 줄로 모아 엔진에 넘긴다. */
    private void loadApps() {
        components.clear();
        StringBuilder sb = new StringBuilder();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = getPackageManager()
                .queryIntentActivities(main, PackageManager.MATCH_ALL);
        String me = getPackageName();
        for (ResolveInfo ri : list) {
            if (ri.activityInfo == null) continue;
            if (me.equals(ri.activityInfo.packageName)) continue;
            String label;
            try {
                label = String.valueOf(ri.loadLabel(getPackageManager())).trim();
            } catch (Throwable t) {
                continue;
            }
            if (label.isEmpty()) continue;
            String comp = ri.activityInfo.packageName + "/" + ri.activityInfo.name;
            if (components.containsKey(label)) continue;
            components.put(label, comp);
            sb.append(label).append('\t').append(comp).append('\n');
        }
        raw = sb.toString();
        render("");
    }

    private void render(String query) {
        String[] lines = Core.apps(query, raw);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        Typeface tf = Ui.tf(this);
        for (String line : lines) {
            if (line.startsWith("H\t")) {
                String head = line.substring(2);
                if (sb.length() > 0) sb.append('\n');
                int start = sb.length();
                sb.append(head).append('\n');
                sb.setSpan(new ForegroundColorSpan(Ui.DIM), start, sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (line.startsWith("I\t")) {
                String items = line.substring(2);
                String[] names = items.split(" · ");
                for (int i = 0; i < names.length; i++) {
                    if (i > 0) sb.append(" · ");
                    int start = sb.length();
                    sb.append(names[i]);
                    final String name = names[i];
                    sb.setSpan(new ClickableSpan() {
                        @Override
                        public void onClick(View widget) {
                            launch(name);
                        }

                        @Override
                        public void updateDrawState(TextPaint ds) {
                            ds.setColor(Ui.FG);
                            ds.setTypeface(tf);
                            ds.setUnderlineText(false);
                        }
                    }, start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new ForegroundColorSpan(Ui.FG), start, sb.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new android.text.style.AbsoluteSizeSpan(
                                    (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 17,
                                            getResources().getDisplayMetrics())),
                            start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        }
        if (sb.length() == 0) {
            sb.append(query.isEmpty() ? "앱이 없습니다" : "찾은 앱이 없습니다");
            sb.setSpan(new ForegroundColorSpan(Ui.DIM), 0, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        body.setText(sb);
        body.setTypeface(tf);
    }

    private void launch(String label) {
        String comp = components.get(label);
        if (comp == null) return;
        String[] parts = comp.split("/");
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.setClassName(parts[0], parts.length > 1 ? parts[1] : "");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            Dlg.message(this, label, "이 앱을 열지 못했습니다.");
        }
    }
}
