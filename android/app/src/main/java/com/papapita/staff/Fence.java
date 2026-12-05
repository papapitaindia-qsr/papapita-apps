package com.papapita.staff;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

/** Draws the circle around the truck. Android wakes GeofenceReceiver when the phone crosses it. */
final class Fence {
    /** Android's geofences are unreliable below about 100 m, so the circle is never smaller than that. */
    static final int MIN_RADIUS = 100;

    static boolean permitted(Context c) {
        boolean fine = c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean bg = Build.VERSION.SDK_INT < 29 || c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
        return fine && bg;
    }

    static PendingIntent intent(Context c) {
        Intent i = new Intent(c, GeofenceReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
        return PendingIntent.getBroadcast(c, 7, i, flags);
    }

    @SuppressWarnings("MissingPermission")
    static void register(Context c, Runnable onDone) {
        if (!permitted(c)) { if (onDone != null) onDone.run(); return; }
        Geofence g = new Geofence.Builder()
            .setRequestId("truck")
            .setCircularRegion(Truck.lat(c), Truck.lng(c), Math.max(MIN_RADIUS, Truck.radius(c)))
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER | Geofence.GEOFENCE_TRANSITION_EXIT)
            .setNotificationResponsiveness(30000)
            .build();
        GeofencingRequest req = new GeofencingRequest.Builder().setInitialTrigger(0).addGeofence(g).build();
        PendingIntent pi = intent(c);
        LocationServices.getGeofencingClient(c).removeGeofences(pi).addOnCompleteListener(t ->
            LocationServices.getGeofencingClient(c).addGeofences(req, pi)
                .addOnSuccessListener(v -> { Truck.prefs(c).edit().putBoolean("on", true).putLong("registered", System.currentTimeMillis()).apply(); if (onDone != null) onDone.run(); })
                .addOnFailureListener(e -> { Truck.prefs(c).edit().putString("error", String.valueOf(e.getMessage())).apply(); if (onDone != null) onDone.run(); }));
    }

    static void unregister(Context c) {
        LocationServices.getGeofencingClient(c).removeGeofences(intent(c));
        Truck.prefs(c).edit().putBoolean("on", false).apply();
    }
}
