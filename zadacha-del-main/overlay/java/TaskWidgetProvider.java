package uz.ishlar.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import __NS__.R;

public class TaskWidgetProvider extends AppWidgetProvider {
    public static final String PREFS = "ish_widget";
    public static final String KEY = "tasks";

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
    }

    public static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, TaskWidgetProvider.class));
        if (ids == null || ids.length == 0) return;
        for (int id : ids) update(c, m, id);
        m.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
    }

    static boolean isDone(JSONObject t) {
        JSONArray subs = t.optJSONArray("subs");
        if (subs != null && subs.length() > 0) {
            for (int i = 0; i < subs.length(); i++)
                if (!subs.optJSONObject(i).optBoolean("done")) return false;
            return true;
        }
        return t.optBoolean("done");
    }

    static void update(Context c, AppWidgetManager m, int id) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_tasks);

        int left = 0, total = 0;
        try {
            String json = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]");
            JSONArray arr = new JSONArray(json);
            total = arr.length();
            for (int i = 0; i < total; i++) if (!isDone(arr.getJSONObject(i))) left++;
        } catch (Exception ignored) { }
        rv.setTextViewText(R.id.widget_count, total == 0 ? "" : left + " ta qoldi");

        Intent svc = new Intent(c, TaskWidgetService.class);
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        svc.setData(android.net.Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        rv.setRemoteAdapter(R.id.widget_list, svc);
        rv.setEmptyView(R.id.widget_list, R.id.widget_empty);

        Intent launch = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (launch != null) {
            int flags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            PendingIntent pi = PendingIntent.getActivity(c, 0, launch, flags);
            rv.setOnClickPendingIntent(R.id.widget_header, pi);
            rv.setOnClickPendingIntent(R.id.widget_empty, pi);
            rv.setPendingIntentTemplate(R.id.widget_list, pi);
        }
        m.updateAppWidget(id, rv);
    }
}
