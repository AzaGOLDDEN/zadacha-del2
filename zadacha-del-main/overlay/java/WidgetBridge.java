package uz.ishlar.widget;

import android.content.Context;
import android.webkit.JavascriptInterface;

/** JS -> native ko'prik: veb-ilova ishlar ro'yxatini shu orqali vidjetga uzatadi. */
public class WidgetBridge {
    private final Context ctx;

    public WidgetBridge(Context context) {
        this.ctx = context.getApplicationContext();
    }

    @JavascriptInterface
    public void save(String json) {
        ctx.getSharedPreferences(TaskWidgetProvider.PREFS, Context.MODE_PRIVATE)
                .edit().putString(TaskWidgetProvider.KEY, json == null ? "[]" : json).apply();
        TaskWidgetProvider.refreshAll(ctx);
    }
}
