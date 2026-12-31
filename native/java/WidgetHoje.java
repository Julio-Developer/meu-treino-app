package com.juliogabriel.meutreino;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;

public class WidgetHoje extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        JSONObject d = WidgetData.load(c);
        JSONObject t = WidgetData.day(d, WidgetData.today());
        JSONObject act = d.optJSONObject("active");
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_hoje);
            v.setOnClickPendingIntent(R.id.w_root, WidgetData.open(c, "inicio", 101));
            if (act != null) {
                v.setTextViewText(R.id.w_label, "Treino em andamento");
                v.setTextViewText(R.id.w_title, act.optString("title"));
                v.setTextViewText(R.id.w_sub, act.optString("sub"));
                v.setTextViewText(R.id.w_btn, "Continuar");
                v.setViewVisibility(R.id.w_btn, View.VISIBLE);
                v.setOnClickPendingIntent(R.id.w_btn, WidgetData.open(c, "treinar", 102));
            } else if (t == null) {
                v.setTextViewText(R.id.w_label, "Treino de hoje");
                v.setTextViewText(R.id.w_title, "Abra o app");
                v.setTextViewText(R.id.w_sub, "para atualizar o widget");
                v.setViewVisibility(R.id.w_btn, View.GONE);
            } else {
                String st = t.optString("st");
                v.setTextViewText(R.id.w_label, "Treino de hoje");
                if ("done".equals(st)) {
                    v.setTextViewText(R.id.w_title, "✓ " + t.optString("title"));
                    v.setTextViewText(R.id.w_sub, t.optString("doneSub", "Treino feito"));
                    v.setViewVisibility(R.id.w_btn, View.GONE);
                } else if ("rest".equals(st) || t.optString("title").isEmpty()) {
                    v.setTextViewText(R.id.w_title, "🛌 Descanso");
                    v.setTextViewText(R.id.w_sub, t.optString("sub", "Recupere bem"));
                    v.setViewVisibility(R.id.w_btn, View.GONE);
                } else {
                    v.setTextViewText(R.id.w_title, t.optString("title"));
                    v.setTextViewText(R.id.w_sub, t.optString("sub"));
                    v.setTextViewText(R.id.w_btn, "Iniciar treino");
                    v.setViewVisibility(R.id.w_btn, View.VISIBLE);
                    v.setOnClickPendingIntent(R.id.w_btn, WidgetData.open(c, "start", 103));
                }
            }
            m.updateAppWidget(id, v);
        }
    }
}
