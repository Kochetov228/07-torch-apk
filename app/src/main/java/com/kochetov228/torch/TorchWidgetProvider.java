package com.kochetov228.torch;

import android.Manifest;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Виджет-переключатель фонаря. Тап открывает прозрачную активность, которая мигает вспышкой. */
public class TorchWidgetProvider extends AppWidgetProvider {

    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        ComponentName component = new ComponentName(context, TorchWidgetProvider.class);
        int[] ids;
        try {
            ids = manager.getAppWidgetIds(component);
        } catch (RuntimeException e) {
            return;
        }
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    private static void updateWidget(Context context, AppWidgetManager manager, int widgetId) {
        boolean on = TorchController.get(context).isTorchOn();
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_torch);

        views.setInt(R.id.widget_root, "setBackgroundResource",
                on ? R.drawable.widget_bg_on : R.drawable.widget_bg_off);
        views.setTextViewText(R.id.widget_label, on ? "ВКЛ" : "Фонарь");
        views.setTextColor(R.id.widget_label, on ? 0xFF261B00 : 0xFFE9EDF5);
        views.setInt(R.id.widget_icon, "setColorFilter", on ? 0xFF261B00 : 0xFFFFC107);

        Intent toggle = new Intent(context, ToggleActivity.class);
        toggle.setAction(ToggleActivity.ACTION_TOGGLE);
        PendingIntent pending = PendingIntent.getActivity(
                context, 0, toggle,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);

        manager.updateAppWidget(widgetId, views);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            updateWidget(context, appWidgetManager, id);
        }
    }

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        refreshAll(context);
    }
}
