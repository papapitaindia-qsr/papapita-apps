package com.papapita.tv;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Papa Pita token screen for a TV or tablet facing the queue.
 * Opens the Orders Desk in token-screen mode (&tv=1), full screen, screen always on.
 * The desk page remembers its PIN on this device, so after a power cut or a lost
 * connection it comes back by itself.
 */
public class MainActivity extends Activity {
    static final String URL = "https://script.google.com/macros/s/AKfycbwxo3zlAnutjDZidlgEb-aNmcPNPBOfqhbXnirpjOUwKsg2ccZx4A9Dz0sx7aEdeZ5g/exec?desk=1&tv=1";
    static final String OFFLINE = "<html><body style='margin:0;background:#9ADBE8;font-family:sans-serif;display:flex;align-items:center;justify-content:center;height:100vh;text-align:center;color:#101820'>"
            + "<div><div style='font-size:44px;font-weight:900'>Papa Pita</div><div style='font-size:26px;font-weight:700;margin-top:12px'>Waiting for the internet&hellip;</div>"
            + "<div style='font-size:18px;margin-top:8px'>The token screen will come back by itself.</div></div></body></html>";

    private WebView web;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean failed = false;
    private final Runnable retry = new Runnable() { public void run() { load(); } };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#9ADBE8"));
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);   // lets the "ready" chime play without a tap
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return false; }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) showOffline();
            }
        });
        // Reload as soon as the network comes back after a failure.
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            if (cm != null && Build.VERSION.SDK_INT >= 24) cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network n) { if (failed) handler.postDelayed(retry, 3000); }
            });
        } catch (Exception ignored) {}
        load();
    }

    private void load() {
        handler.removeCallbacks(retry);
        failed = false;
        web.loadUrl(URL);
    }

    private void showOffline() {
        failed = true;
        web.loadDataWithBaseURL(null, OFFLINE, "text/html", "utf-8", null);
        handler.removeCallbacks(retry);
        handler.postDelayed(retry, 20000);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideBars();
    }

    @SuppressWarnings("deprecation")
    private void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        // Remote's Back key: don't leave the token screen by accident. Use Home to leave the app.
        if (code == KeyEvent.KEYCODE_BACK) return true;
        // Menu / Refresh on the remote reloads the screen.
        if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_F5) { load(); return true; }
        return super.onKeyDown(code, e);
    }

    @Override protected void onResume() { super.onResume(); web.onResume(); hideBars(); }
    @Override protected void onPause() { web.onPause(); super.onPause(); }
}
