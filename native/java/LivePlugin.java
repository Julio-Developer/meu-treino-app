package com.juliogabriel.meutreino;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Ponte JS ⇄ nativo: notificação ao vivo do treino (Now Bar / Live Updates) e dados dos widgets. */
@CapacitorPlugin(name = "MeuTreino")
public class LivePlugin extends Plugin {
    static LivePlugin inst;

    @Override public void load() { inst = this; }

    /** Entrega um toque nos botões da notificação para o app (se ele estiver aberto). */
    static boolean deliver(String act) {
        LivePlugin p = inst;
        if (p == null || p.getBridge() == null) return false;
        JSObject o = new JSObject();
        o.put("action", act);
        p.notifyListeners("liveAction", o);
        return true;
    }

    @PluginMethod
    public void pendingAction(PluginCall call) {
        android.content.SharedPreferences sp = getContext().getSharedPreferences(LiveNotif.PREFS, Context.MODE_PRIVATE);
        String a = sp.getString("pending", null);
        sp.edit().remove("pending").apply();
        JSObject r = new JSObject();
        r.put("action", a);
        call.resolve(r);
    }

    @PluginMethod
    public void live(PluginCall call) {
        try {
            LiveNotif.post(getContext(), call.getData().toString());
            JSObject r = new JSObject();
            r.put("promotable", LiveNotif.canPromote(getContext()));
            call.resolve(r);
        } catch (Exception e) { call.reject(e.getMessage()); }
    }

    @PluginMethod
    public void liveStop(PluginCall call) {
        LiveNotif.cancel(getContext());
        call.resolve();
    }

    @PluginMethod
    public void liveInfo(PluginCall call) {
        JSObject r = new JSObject();
        r.put("sdk", android.os.Build.VERSION.SDK_INT);
        r.put("promotable", LiveNotif.canPromote(getContext()));
        call.resolve(r);
    }

    @PluginMethod
    public void openPromotionSettings(PluginCall call) {
        try {
            String[] acts = {"android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS", "android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"};
            for (String a : acts) {
                Intent i = new Intent(a);
                i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getContext().getPackageName());
                i.setData(android.net.Uri.parse("package:" + getContext().getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { getContext().startActivity(i); call.resolve(); return; } catch (android.content.ActivityNotFoundException ignored) {}
            }
            throw new Exception("sem tela");
        } catch (Exception e) {
            try {
                Intent i = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getContext().getPackageName());
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(i);
                call.resolve();
            } catch (Exception e2) { call.reject(e2.getMessage()); }
        }
    }

    @PluginMethod
    public void widgets(PluginCall call) {
        String data = call.getString("data", "{}");
        Context c = getContext();
        SharedPreferences p = c.getSharedPreferences(WidgetData.PREFS, Context.MODE_PRIVATE);
        p.edit().putString("data", data).apply();
        refreshAll(c);
        call.resolve();
    }

    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        Class<?>[] cls = {WidgetHoje.class, WidgetSemana.class, WidgetNivel.class};
        for (Class<?> k : cls) {
            int[] ids = m.getAppWidgetIds(new ComponentName(c, k));
            if (ids == null || ids.length == 0) continue;
            Intent i = new Intent(c, k);
            i.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
            c.sendBroadcast(i);
        }
    }
}
