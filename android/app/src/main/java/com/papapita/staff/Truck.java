package com.papapita.staff;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** The truck's saved position and allowed distance, fetched from the Papa Pita script. */
final class Truck {
    static final String SCRIPT = "https://script.google.com/macros/s/AKfycbzc2FeH8yr0w9_CtOrNPAOY4_XSRx58sgM9qk58dT1yAv5lZbIxg8nEfQ5zmc_tsrZv/exec";
    static final String STAFF_URL = "https://papapita.in/staff/";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("pp", Context.MODE_PRIVATE); }
    static double lat(Context c) { return Double.longBitsToDouble(prefs(c).getLong("lat", Double.doubleToLongBits(19.0600901))); }
    static double lng(Context c) { return Double.longBitsToDouble(prefs(c).getLong("lng", Double.doubleToLongBits(72.8645374))); }
    static int radius(Context c) { return prefs(c).getInt("radius", 75); }

    /** Blocking: call from a background thread. Returns true if the position was updated. */
    static boolean refresh(Context c) {
        HttpURLConnection con = null;
        try {
            URL url = new URL(SCRIPT + "?truck=1");
            for (int i = 0; i < 4; i++) {          // follow Google's redirect to googleusercontent.com
                con = (HttpURLConnection) url.openConnection();
                con.setInstanceFollowRedirects(false);
                con.setConnectTimeout(15000); con.setReadTimeout(15000);
                int code = con.getResponseCode();
                if (code >= 300 && code < 400) { url = new URL(url, con.getHeaderField("Location")); con.disconnect(); continue; }
                break;
            }
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
            for (String line; (line = r.readLine()) != null; ) sb.append(line);
            JSONObject o = new JSONObject(sb.toString());
            if (o.isNull("lat") || o.isNull("lng")) return false;
            prefs(c).edit()
                .putLong("lat", Double.doubleToLongBits(o.getDouble("lat")))
                .putLong("lng", Double.doubleToLongBits(o.getDouble("lng")))
                .putInt("radius", o.optInt("radius", 75))
                .putLong("fetched", System.currentTimeMillis())
                .apply();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (con != null) con.disconnect();
        }
    }
}
