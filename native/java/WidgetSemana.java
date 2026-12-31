package com.juliogabriel.meutreino;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;
import java.util.Calendar;
import org.json.JSONObject;

public class WidgetSemana extends AppWidgetProvider {
    static final int[] CELL = {R.id.s0, R.id.s1, R.id.s2, R.id.s3, R.id.s4, R.id.s5, R.id.s6};
    static final int[] LBL = {R.id.l0, R.id.l1, R.id.l2, R.id.l3, R.id.l4, R.id.l5, R.id.l6};
    static final String[] L = {"S", "T", "Q", "Q", "S", "S", "D"};

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        JSONObject d = WidgetData.load(c);
        String today = WidgetData.today();
        Calendar cal = Calendar.getInstance();
        int dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7; // segunda = 0
        cal.add(Calendar.DAY_OF_MONTH, -dow);
        String[] dates = new String[7];
        for (int i = 0; i < 7; i++) { dates[i] = WidgetData.ymd(cal); cal.add(Calendar.DAY_OF_MONTH, 1); }
        boolean sameWeek = dates[0].equals(d.optString("week"));
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_semana);
            v.setOnClickPendingIntent(R.id.w_root, WidgetData.open(c, "inicio", 201));
            int streak = d.optInt("streak", 0);
            v.setTextViewText(R.id.w_streak, streak > 0 ? "🔥 " + streak + (streak == 1 ? " dia" : " dias") : "");
            for (int i = 0; i < 7; i++) {
                JSONObject o = WidgetData.day(d, dates[i]);
                String st = o == null ? "" : o.optString("st");
                if ("todo".equals(st) && dates[i].compareTo(today) < 0) st = "unk";
                if (("todo".equals(st)) && dates[i].equals(today)) st = "today";
                int bg; String g;
                switch (st) {
                    case "done": bg = R.drawable.w_cell_done; g = "✓"; break;
                    case "miss": bg = R.drawable.w_cell_miss; g = "✕"; break;
                    case "exc": bg = R.drawable.w_cell_rest; g = "J"; break;
                    case "today": bg = R.drawable.w_cell_today; g = "•"; break;
                    case "todo": bg = R.drawable.w_cell_todo; g = ""; break;
                    case "rest": bg = R.drawable.w_cell_rest; g = "–"; break;
                    default: bg = R.drawable.w_cell_todo; g = "";
                }
                v.setInt(CELL[i], "setBackgroundResource", bg);
                v.setTextViewText(CELL[i], g);
                v.setTextViewText(LBL[i], L[i]);
            }
            if (sameWeek) {
                v.setTextViewText(R.id.w_foot, d.optInt("wkDone", 0) + " de " + d.optInt("wkGoal", 4) + " treinos · " + d.optInt("wkXp", 0) + " XP na semana");
            } else {
                v.setTextViewText(R.id.w_foot, "Abra o app para atualizar a semana");
            }
            m.updateAppWidget(id, v);
        }
    }
}
