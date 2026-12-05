package com.papapita.staff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Android forgets geofences after a restart or app update, so draw the circle again. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        if (!Truck.prefs(c).getBoolean("on", false)) return;
        PendingResult pr = goAsync();
        new Thread(() -> {
            Truck.refresh(c);
            Fence.register(c, pr::finish);
        }).start();
    }
}
