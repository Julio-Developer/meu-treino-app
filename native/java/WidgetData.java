package com.juliogabriel.meutreino;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Lê o resumo que o app grava para os widgets. */
public class WidgetData {
    static final String PREFS = "meutreino_widget";

    static JSONObject load(Context c) {
        try { return new JSONObject(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("data", "{}")); }
        catch (Exception e) { return new JSONObject(); }
    }

    static String ymd(Calendar cal) { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime()); }
    static String today() { return ymd(Calendar.getInstance()); }

    static JSONObject day(JSONObject d, String date) {
        JSONArray a = d.optJSONArray("days");
        if (a == null) return null;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && date.equals(o.optString("date"))) return o;
        }
        return null;
    }

    static PendingIntent open(Context c, String route, int req) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("meutreino://" + route), c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
