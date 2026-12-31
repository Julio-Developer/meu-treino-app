package com.juliogabriel.meutreino;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class LiveReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { LiveNotif.restEnded(c); }
}
