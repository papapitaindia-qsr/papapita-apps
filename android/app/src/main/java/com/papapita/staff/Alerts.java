package com.papapita.staff;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

final class Alerts {
    static final String CHANNEL = "truck";

    static void channel(Context c) {
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Truck alerts", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("When you leave or reach the Papa Pita truck");
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 400, 150, 400, 150, 400});
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    static PendingIntent openStaff(Context c) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(Truck.STAFF_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void show(Context c, String title, String body) {
        channel(c);
        Notification n = new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setColor(0xFFFF5A1F)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(new Notification.BigTextStyle().bigText(body))
            .setContentIntent(openStaff(c))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build();
        c.getSystemService(NotificationManager.class).notify(42, n);
    }
}
