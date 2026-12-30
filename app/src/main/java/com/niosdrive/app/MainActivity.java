package com.niosdrive.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.View;
import android.widget.Toast;
import android.graphics.Color;

public class MainActivity extends Activity {
    private WebView web;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        getWindow().setStatusBarColor(Color.rgb(7,19,38));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(7,19,38));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.addJavascriptInterface(new DashboardBridge(), "NIOS");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private void launch(Intent intent, String fallbackMessage) {
        try { startActivity(intent); }
        catch (Exception e) { Toast.makeText(this, fallbackMessage, Toast.LENGTH_LONG).show(); }
    }

    private class DashboardBridge {
        @JavascriptInterface public void openMaps() {
            runOnUiThread(() -> launch(
                new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")),
                "No maps app is available on this device."));
        }
        @JavascriptInterface public void openMusic() {
            runOnUiThread(() -> {
                Intent music = new Intent(Intent.ACTION_MAIN);
                music.addCategory(Intent.CATEGORY_APP_MUSIC);
                launch(music, "Install or open a music player app first.");
            });
        }
        @JavascriptInterface public void openBluetooth() {
            runOnUiThread(() -> launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                "Bluetooth settings are unavailable."));
        }
        @JavascriptInterface public void openSettings() {
            runOnUiThread(() -> launch(new Intent(Settings.ACTION_SETTINGS),
                "Settings could not be opened."));
        }
        @JavascriptInterface public void notice(String message) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
        }
    }

    @Override public void onBackPressed() { }
}
