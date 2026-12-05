package com.papapita.staff;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.Date;

/** One screen: turn on truck alerts (location + notifications), open the staff app, check status. */
public class MainActivity extends Activity {
    private static final int ORANGE = 0xFFFF5A1F, INK = 0xFF1A1410, MUTED = 0xFF76695E, CREAM = 0xFFF6F1EA;
    private TextView status;
    private Button toggle;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Alerts.channel(this);
        getWindow().setStatusBarColor(ORANGE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(CREAM);

        LinearLayout band = new LinearLayout(this);
        band.setOrientation(LinearLayout.VERTICAL);
        band.setBackgroundColor(ORANGE);
        band.setPadding(dp(22), dp(26), dp(22), dp(26));
        band.addView(text("Papa Pita · Staff", 15, Color.WHITE, false));
        band.addView(text("Truck alerts", 32, Color.WHITE, true));
        TextView sub = text("Your phone buzzes when you leave the truck (start a break) and when you come back (check in).", 15, Color.WHITE, false);
        sub.setPadding(0, dp(6), 0, 0);
        band.addView(sub);
        root.addView(band);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(18), dp(18), dp(18));

        status = text("", 16, INK, false);
        status.setPadding(dp(16), dp(14), dp(16), dp(14));
        status.setBackground(round(Color.WHITE, 16));
        body.addView(status, lp(0));

        toggle = button("Turn on truck alerts", ORANGE, Color.WHITE);
        toggle.setOnClickListener(v -> { if (Truck.prefs(this).getBoolean("on", false) && Fence.permitted(this)) confirmOff(); else stepPermissions(); });
        body.addView(toggle, lp(14));

        Button open = button("Open staff app (check in / break)", 0xFF1F8A4C, Color.WHITE);
        open.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Truck.STAFF_URL))));
        body.addView(open, lp(10));

        Button test = button("Send a test alert", Color.WHITE, INK);
        test.setOnClickListener(v -> { Alerts.show(this, "Test alert ✓", "Truck alerts work on this phone. Tap to open the staff app."); });
        body.addView(test, lp(10));

        Button battery = button("Battery settings (keep alerts working)", Color.WHITE, INK);
        battery.setOnClickListener(v -> {
            Toast.makeText(this, "Open Battery and choose \"Unrestricted\" / \"No restrictions\"", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        });
        body.addView(battery, lp(10));

        TextView note = text("Check-ins still need your fingerprint in the staff app. This app only notices when you cross the circle around the truck; it doesn't track or save where you go.", 13, MUTED, false);
        note.setPadding(dp(4), dp(16), dp(4), 0);
        body.addView(note);

        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        if (Truck.prefs(this).getBoolean("on", false) && Fence.permitted(this)) {
            new Thread(() -> { Truck.refresh(this); Fence.register(this, this::refreshStatusOnUi); }).start();
        }
    }

    /* ---------- permissions, one at a time ---------- */
    private void stepPermissions() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
            return;
        }
        if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            new AlertDialog.Builder(this)
                .setTitle("One more step")
                .setMessage("So the phone can notice when you leave or reach the truck with the app closed, choose \"Allow all the time\" on the next screen.")
                .setPositiveButton("Continue", (d, w) -> requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 2))
                .setNegativeButton("Cancel", null)
                .show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 3);
            return;
        }
        status.setText("Turning on…");
        new Thread(() -> { Truck.refresh(this); Fence.register(this, () -> runOnUiThread(() -> {
            refreshStatus();
            if (Truck.prefs(this).getBoolean("on", false)) Toast.makeText(this, "Truck alerts are on ✓", Toast.LENGTH_LONG).show();
        })); }).start();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        boolean granted = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        if (granted) { stepPermissions(); return; }
        String what = code == 1 ? "Location" : code == 2 ? "\"Allow all the time\" location" : "Notifications";
        new AlertDialog.Builder(this)
            .setTitle(what + " is needed")
            .setMessage("Truck alerts can't work without it. Open settings and allow it for Papa Pita Staff.")
            .setPositiveButton("Open settings", (d, w) -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))))
            .setNegativeButton("Not now", null)
            .show();
    }

    private void confirmOff() {
        new AlertDialog.Builder(this).setTitle("Turn off truck alerts?")
            .setPositiveButton("Turn off", (d, w) -> { Fence.unregister(this); refreshStatus(); })
            .setNegativeButton("Keep on", null).show();
    }

    /* ---------- status ---------- */
    private void refreshStatusOnUi() { runOnUiThread(this::refreshStatus); }

    private void refreshStatus() {
        boolean on = Truck.prefs(this).getBoolean("on", false) && Fence.permitted(this);
        StringBuilder s = new StringBuilder();
        s.append(on ? "✅  Truck alerts are ON" : "⭕  Truck alerts are off").append("\n\n");
        s.append("Truck circle: ").append(Math.max(Fence.MIN_RADIUS, Truck.radius(this))).append(" m around the truck\n");
        long fetched = Truck.prefs(this).getLong("fetched", 0);
        s.append("Truck location: ").append(fetched > 0 ? "updated " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(fetched)) : "built-in (not refreshed yet)").append("\n");
        long last = Truck.prefs(this).getLong("last", 0);
        if (last > 0) s.append("Last crossing: ").append(Truck.prefs(this).getInt("lastT", 0) == 1 ? "arrived " : "left ")
            .append(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(last))).append("\n");
        String err = Truck.prefs(this).getString("error", null);
        if (!on && err != null) s.append("\nProblem: ").append(err).append(" (turn on Location in quick settings)");
        if (!on && !Fence.permitted(this)) s.append("\nTap the orange button and allow location \"all the time\" and notifications.");
        status.setText(s.toString().trim());
        toggle.setText(on ? "Turn off truck alerts" : "Turn on truck alerts");
    }

    /* ---------- small UI helpers ---------- */
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private TextView text(String t, int sp, int color, boolean bold) {
        TextView v = new TextView(this); v.setText(t); v.setTextSize(sp); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD); v.setLineSpacing(0, 1.15f); return v;
    }
    private GradientDrawable round(int color, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(r)); g.setStroke(dp(1), 0xFFEADFD3); return g; }
    private Button button(String t, int bg, int fg) {
        Button b = new Button(this); b.setText(t); b.setAllCaps(false); b.setTextSize(17); b.setTextColor(fg);
        b.setTypeface(Typeface.DEFAULT_BOLD); b.setBackground(round(bg, 14)); b.setMinHeight(dp(58)); b.setStateListAnimator(null); return b;
    }
    private LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
}
