package com.papapita.staff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;
import java.util.Calendar;

/** Android calls this when the phone walks out of, or back into, the circle around the truck. */
public class GeofenceReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        GeofencingEvent ev = GeofencingEvent.fromIntent(intent);
        if (ev == null || ev.hasError()) return;
        int t = ev.getGeofenceTransition();
        long now = System.currentTimeMillis();
        Truck.prefs(c).edit().putLong("last", now).putInt("lastT", t).apply();

        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 7 || h >= 23) return;                                   // quiet at night
        String key = "t" + t;
        if (now - Truck.prefs(c).getLong(key, 0) < 3 * 60 * 1000) return; // no repeats within 3 minutes
        Truck.prefs(c).edit().putLong(key, now).apply();

        if (t == Geofence.GEOFENCE_TRANSITION_EXIT)
            Alerts.show(c, "Leaving the truck?", "Tap to start your break, or check out if your shift is over.");
        else if (t == Geofence.GEOFENCE_TRANSITION_ENTER)
            Alerts.show(c, "You're at the truck", "Tap to check in, or end your break.");
    }
}
