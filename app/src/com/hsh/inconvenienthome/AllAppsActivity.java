package com.hsh.inconvenienthome;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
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
 *
 * <p>v1.0.4 — 앱 이름을 <b>꾹 누르면</b> 검은 창에 {@code [열기 · 앱 정보 · 제거]} 가 뜬다.
 * 문단은 그대로 문단이고, 지우고 싶은 앱은 그 이름 위에서 손가락을 세워 두면 된다.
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
        body.setMovementMethod(new LongPressLinks(this, this::onLongPress));
        body.setHighlightColor(Color.TRANSPARENT);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(col);
    }

    /** 화면으로 돌아올 때마다 다시 — 제거하고 오면 목록에서 사라져 있어야 한다. */
    @Override
    protected void onResume() {
        super.onResume();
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
        render(search == null ? "" : search.getText().toString());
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
                    sb.setSpan(new AppLink(names[i]), start, sb.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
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

    // ── 앱 이름 하나 ─────────────────────────────────────
    /** 짧게 누르면 열기, 꾹 누르면 [열기 · 앱 정보 · 제거]. */
    private final class AppLink extends ClickableSpan {
        final String label;

        AppLink(String label) {
            this.label = label;
        }

        @Override
        public void onClick(View widget) {
            launch(label);
        }

        @Override
        public void updateDrawState(TextPaint ds) {
            ds.setColor(Ui.FG);
            ds.setTypeface(Ui.tf(AllAppsActivity.this));
            ds.setUnderlineText(false);
        }
    }

    /** 앱 이름을 꾹 눌렀다 — 그 이름으로 창을 띄운다. */
    private void onLongPress(ClickableSpan link) {
        if (!(link instanceof AppLink)) return;
        String label = ((AppLink) link).label;
        String pkg = packageOf(label);
        Dlg.actions(this, label, pkg == null ? null : pkg,
                new String[]{"열기", "앱 정보", "제거"}, pick -> {
                    if (pick == 0) {
                        launch(label);
                    } else if (pick == 1) {
                        appInfo(label);
                    } else if (pick == 2) {
                        uninstall(label);
                    }
                });
    }

    /** "이름" → 패키지 이름. 모르면 null. */
    private String packageOf(String label) {
        String comp = components.get(label);
        if (comp == null) return null;
        int cut = comp.indexOf('/');
        return cut > 0 ? comp.substring(0, cut) : comp;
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

    /** 안드로이드 설정의 그 앱 화면 — 권한·저장 공간·강제 중지가 거기 있다. */
    private void appInfo(String label) {
        String pkg = packageOf(label);
        if (pkg == null) return;
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            Dlg.message(this, label, "앱 정보를 열지 못했습니다.");
        }
    }

    /** 시스템의 제거 창을 연다. 시스템 앱처럼 지울 수 없는 앱이면 그 사실을 알린다. */
    private void uninstall(String label) {
        String pkg = packageOf(label);
        if (pkg == null) return;
        try {
            Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            Dlg.message(this, label,
                    "이 앱은 제거할 수 없습니다.\n시스템 앱이거나 관리자가 막아 둔 앱입니다.");
        }
    }

    /**
     * 문단 속 링크 — 짧게 누르면 그대로 열리고, 꾹 누르면 {@link #onLongPress} 로 간다.
     *
     * <p>꾹 눌러 창이 뜬 뒤 손을 뗄 때 {@link ClickableSpan#onClick} 이 또 불리지 않도록,
     * 그 터치의 UP 은 여기서 삼킨다.
     */
    private static final class LongPressLinks extends LinkMovementMethod {

        interface OnLongLink {
            void onLongPress(ClickableSpan link);
        }

        private final OnLongLink handler;
        private final int timeout;
        private final float slop;

        private Runnable pending;
        private boolean armed;
        private boolean fired;
        private float x0, y0;

        LongPressLinks(Context c, OnLongLink handler) {
            this.handler = handler;
            this.timeout = ViewConfiguration.getLongPressTimeout();
            this.slop = ViewConfiguration.get(c).getScaledTouchSlop() * 2f;
        }

        @Override
        public boolean onTouchEvent(final TextView widget, final Spannable buffer, MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    armed = true;
                    fired = false;
                    x0 = event.getX();
                    y0 = event.getY();
                    pending = () -> {
                        if (!armed) return;
                        armed = false;
                        ClickableSpan link = linkAt(widget, buffer, (int) x0, (int) y0);
                        if (link == null) return;
                        fired = true;
                        handler.onLongPress(link);
                    };
                    widget.postDelayed(pending, timeout);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (armed && (Math.abs(event.getX() - x0) > slop
                            || Math.abs(event.getY() - y0) > slop)) {
                        armed = false;
                        widget.removeCallbacks(pending);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    armed = false;
                    widget.removeCallbacks(pending);
                    if (fired) {
                        fired = false;
                        return true; // 이미 꾹 누르기로 처리했다 — onClick 을 또 부르지 않는다
                    }
                    break;
                default:
                    break;
            }
            return super.onTouchEvent(widget, buffer, event);
        }

        /** 그 자리에 있는 링크 — 글자 위가 아니면 null. */
        private static ClickableSpan linkAt(TextView widget, Spannable buffer, int x, int y) {
            Layout layout = widget.getLayout();
            if (layout == null) return null;
            x -= widget.getTotalPaddingLeft();
            y -= widget.getTotalPaddingTop();
            x += widget.getScrollX();
            y += widget.getScrollY();
            if (y < 0 || y > layout.getHeight()) return null;
            int line = layout.getLineForVertical(y);
            if (x < layout.getLineLeft(line) - 8 || x > layout.getLineRight(line) + 8) return null;
            int off = layout.getOffsetForHorizontal(line, x);
            ClickableSpan[] links = buffer.getSpans(off, off, ClickableSpan.class);
            if (links.length == 0) return null;
            ClickableSpan link = links[0];
            try {
                float a = layout.getPrimaryHorizontal(buffer.getSpanStart(link));
                float z = layout.getPrimaryHorizontal(buffer.getSpanEnd(link));
                if (x < Math.min(a, z) - 8 || x > Math.max(a, z) + 8) return null;
            } catch (Throwable ignored) {
            }
            return link;
        }
    }
}
