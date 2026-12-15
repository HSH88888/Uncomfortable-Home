package com.hsh.inconvenienthome;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

/** 홈 위젯 — 할 일과 시계를 글자만으로. */
public class HomeWidget extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "com.hsh.inconvenienthome.WIDGET_REFRESH";
    private static final int MAX = 6;

    private static final int[] TEXT = {
            R.id.w_t1, R.id.w_t2, R.id.w_t3, R.id.w_t4, R.id.w_t5, R.id.w_t6
    };
    private static final int[] LINE = {
            R.id.w_l1, R.id.w_l2, R.id.w_l3, R.id.w_l4, R.id.w_l5
    };

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, build(context));
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && ACTION_REFRESH.equals(intent.getAction())) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            ComponentName me = new ComponentName(context, HomeWidget.class);
            for (int id : manager.getAppWidgetIds(me)) {
                manager.updateAppWidget(id, build(context));
            }
        }
    }

    /** 할 일이 바뀌면 위젯을 다시 그린다. */
    public static void refresh(Context context) {
        try {
            Intent i = new Intent(context, HomeWidget.class);
            i.setAction(ACTION_REFRESH);
            context.sendBroadcast(i);
        } catch (Throwable ignored) {
        }
    }

    private static RemoteViews build(Context context) {
        Store.init(context);
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget);
        String clock = Core.clock(System.currentTimeMillis(), Core.tzMinutes());
        if (!Core.isError(clock)) rv.setTextViewText(R.id.w_clock, clock);

        String[] todos = Core.todoLines();
        if (todos.length == 0) {
            rv.setTextViewText(R.id.w_t1, "할 일을 적어 두세요");
        }
        for (int i = 0; i < MAX; i++) {
            if (i < todos.length) {
                rv.setTextViewText(TEXT[i], todos[i]);
                rv.setViewVisibility(TEXT[i], View.VISIBLE);
            } else {
                rv.setTextViewText(TEXT[i], "");
                rv.setViewVisibility(TEXT[i], View.GONE);
            }
        }
        for (int i = 0; i < LINE.length; i++) {
            rv.setViewVisibility(LINE[i], i + 1 < todos.length ? View.VISIBLE : View.GONE);
        }

        Intent open = new Intent(context, HomeActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        rv.setOnClickPendingIntent(R.id.w_title, pi);
        for (int id : TEXT) rv.setOnClickPendingIntent(id, pi);
        return rv;
    }
}
