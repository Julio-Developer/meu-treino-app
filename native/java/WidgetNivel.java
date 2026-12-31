package com.juliogabriel.meutreino;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;
import org.json.JSONObject;

public class WidgetNivel extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        JSONObject d = WidgetData.load(c);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_nivel);
            v.setOnClickPendingIntent(R.id.w_root, WidgetData.open(c, "inicio", 301));
            int lvl = d.optInt("lvl", 1), in = d.optInt("xpIn", 0), need = Math.max(1, d.optInt("xpNeed", 500));
            v.setTextViewText(R.id.w_lvl, "Nível " + lvl);
            v.setTextViewText(R.id.w_title, d.optString("title", ""));
            v.setProgressBar(R.id.w_bar, need, Math.min(in, need), false);
            v.setTextViewText(R.id.w_xp, String.format(java.util.Locale.forLanguageTag("pt-BR"), "%,d / %,d XP", in, need));
            v.setTextViewText(R.id.w_next, d.optString("next", ""));
            m.updateAppWidget(id, v);
        }
    }
}
