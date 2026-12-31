package com.juliogabriel.meutreino;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Notificação contínua do treino, pedindo promoção para Live Update (Android 16 / One UI 8 Now Bar). */
public class LiveNotif {
    static final String CH = "treino_live";
    static final int ID = 7010;
    static final String PREFS = "meutreino_live";

    static void ensureChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CH) != null) return;
        NotificationChannel ch = new NotificationChannel(CH, "Treino ao vivo", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Treino em andamento na Now Bar, na tela de bloqueio e na barra de status");
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    static boolean canPromote(Context c) {
        if (Build.VERSION.SDK_INT < 36) return false;
        try {
            Object r = NotificationManager.class.getMethod("canPostPromotedNotifications").invoke(c.getSystemService(NotificationManager.class));
            return Boolean.TRUE.equals(r);
        } catch (Throwable t) { return false; }
    }

    static PendingIntent openApp(Context c, String route) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("meutreino://" + route), c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, route.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** state: {title, text, critical, start, restEnd, segs:[n...], done, after:{text, critical}} */
    static void post(Context c, String json) throws Exception {
        JSONObject s = new JSONObject(json);
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("state", json).apply();
        show(c, s, false);
        long restEnd = s.optLong("restEnd", 0);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = alarmIntent(c);
        am.cancel(pi);
        if (restEnd > System.currentTimeMillis()) {
            try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, restEnd, pi); }
            catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, restEnd, pi); }
        }
    }

    static PendingIntent alarmIntent(Context c) {
        Intent i = new Intent(c, LiveReceiver.class);
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Chamado quando o descanso termina com o app em segundo plano. */
    static void restEnded(Context c) {
        try {
            String js = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("state", null);
            if (js == null) return;
            JSONObject s = new JSONObject(js);
            show(c, s, true);
        } catch (Exception ignored) {}
    }

    static void show(Context c, JSONObject s, boolean afterRest) {
        ensureChannel(c);
        long now = System.currentTimeMillis();
        long restEnd = afterRest ? 0 : s.optLong("restEnd", 0);
        boolean resting = restEnd > now;
        JSONObject after = s.optJSONObject("after");
        String text = s.optString("text", "");
        String critical = s.optString("critical", "");
        if (afterRest && after != null) {
            text = after.optString("text", text);
            critical = after.optString("critical", critical);
        }

        Notification.Builder b = new Notification.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat_live)
                .setContentTitle(s.optString("title", "Treino"))
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setCategory(Notification.CATEGORY_WORKOUT)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(c, "treinar"));

        if (resting) {
            b.setUsesChronometer(true).setChronometerCountDown(true).setWhen(restEnd);
            b.setSubText("Descanso");
        } else {
            long st = s.optLong("start", now);
            b.setUsesChronometer(true).setChronometerCountDown(false).setWhen(st);
            if (afterRest) b.setSubText("Descanso acabou");
        }

        if (Build.VERSION.SDK_INT >= 36) {
            try {
                Notification.ProgressStyle ps = new Notification.ProgressStyle();
                JSONArray segs = s.optJSONArray("segs");
                List<Notification.ProgressStyle.Segment> list = new ArrayList<>();
                int total = 0;
                if (segs != null) {
                    for (int i = 0; i < segs.length(); i++) {
                        int n = Math.max(1, segs.optInt(i, 1));
                        total += n;
                        Notification.ProgressStyle.Segment seg = new Notification.ProgressStyle.Segment(n);
                        seg.setColor(i % 2 == 0 ? Color.parseColor("#4F7BFF") : Color.parseColor("#7096FF"));
                        list.add(seg);
                    }
                }
                if (!list.isEmpty()) ps.setProgressSegments(list);
                ps.setStyledByProgress(true);
                ps.setProgress(Math.min(s.optInt("done", 0), total > 0 ? total : 100));
                b.setStyle(ps);
                try { Notification.Builder.class.getMethod("setRequestPromotedOngoing", boolean.class).invoke(b, true); } catch (Throwable ignored) {}
            } catch (Throwable ignored) {}
        } else {
            b.setProgress(Math.max(1, s.optInt("total", 1)), s.optInt("done", 0), false);
        }
        android.os.Bundle ex = new android.os.Bundle();
        ex.putBoolean("android.requestPromotedOngoing", true);
        // Samsung (One UI 8.5+ / 9): sem estes dois extras, o One UI não leva Live Updates de terceiros para a Now Bar
        if (Build.VERSION.SDK_INT >= 36 && "samsung".equalsIgnoreCase(Build.MANUFACTURER)) {
            ex.putBoolean("android.ongoingActivityNoti.automation", true);
            ex.putString("android.ongoingActivityNoti.automationPackage", c.getPackageName());
        }
        b.addExtras(ex);

        try { c.getSystemService(NotificationManager.class).notify(ID, b.build()); } catch (SecurityException ignored) {}
    }

    static void cancel(Context c) {
        c.getSystemService(NotificationManager.class).cancel(ID);
        c.getSystemService(AlarmManager.class).cancel(alarmIntent(c));
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("state").apply();
    }
}
