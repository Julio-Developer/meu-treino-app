package com.juliogabriel.meutreino;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class LiveReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (a != null && a.startsWith("meutreino.")) {
            String act = a.substring(10);
            if (!LivePlugin.deliver(act)) {
                // app fechado: guarda a ação para aplicar quando abrir
                c.getSharedPreferences(LiveNotif.PREFS, Context.MODE_PRIVATE).edit().putString("pending", act).apply();
                Intent open = new Intent(c, MainActivity.class);
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { c.startActivity(open); } catch (Exception ignored) {}
            }
            return;
        }
        LiveNotif.restEnded(c);
    }
}
