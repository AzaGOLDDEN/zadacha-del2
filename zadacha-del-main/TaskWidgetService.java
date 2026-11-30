package uz.ishlar.widget;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import __NS__.R;

public class TaskWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    static class Item {
        String title, meta;
        boolean done;
    }

    static class Factory implements RemoteViewsFactory {
        private final Context c;
        private final List<Item> items = new ArrayList<>();

        Factory(Context c) { this.c = c; }

        @Override public void onCreate() { }
        @Override public void onDestroy() { items.clear(); }

        @Override
        public void onDataSetChanged() {
            items.clear();
            List<Item> done = new ArrayList<>();
            try {
                String json = c.getSharedPreferences(TaskWidgetProvider.PREFS, Context.MODE_PRIVATE)
                        .getString(TaskWidgetProvider.KEY, "[]");
                JSONArray arr = new JSONArray(json);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject t = arr.getJSONObject(i);
                    Item it = new Item();
                    it.title = t.optString("title");
                    it.done = TaskWidgetProvider.isDone(t);
                    JSONArray subs = t.optJSONArray("subs");
                    if (subs != null && subs.length() > 0) {
                        int n = 0;
                        for (int k = 0; k < subs.length(); k++)
                            if (subs.getJSONObject(k).optBoolean("done")) n++;
                        it.meta = n + "/" + subs.length();
                    } else it.meta = "";
                    (it.done ? done : items).add(it);   // bajarilmaganlar tepada
                }
            } catch (Exception ignored) { }
            items.addAll(done);
        }

        @Override public int getCount() { return items.size(); }

        @Override
        public RemoteViews getViewAt(int pos) {
            RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_item);
            if (pos < 0 || pos >= items.size()) return rv;
            Item it = items.get(pos);
            rv.setTextViewText(R.id.item_title, it.title);
            rv.setTextViewText(R.id.item_meta, it.meta);
            rv.setTextViewText(R.id.item_mark, it.done ? "✓" : "◆");
            rv.setTextColor(R.id.item_mark, it.done ? Color.parseColor("#7d828b") : Color.parseColor("#e8b923"));
            rv.setTextColor(R.id.item_title, it.done ? Color.parseColor("#7d828b") : Color.parseColor("#f5f5f7"));
            rv.setInt(R.id.item_title, "setPaintFlags",
                    it.done ? (Paint.STRIKE_THRU_TEXT_FLAG | Paint.ANTI_ALIAS_FLAG) : Paint.ANTI_ALIAS_FLAG);
            rv.setOnClickFillInIntent(R.id.item_root, new Intent());
            return rv;
        }

        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 1; }
        @Override public long getItemId(int p) { return p; }
        @Override public boolean hasStableIds() { return false; }
    }
}
