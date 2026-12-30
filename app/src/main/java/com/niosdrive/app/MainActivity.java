package com.niosdrive.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.graphics.Color;

public class MainActivity extends Activity {
    private static final int LOCATION_REQUEST = 41;
    private WebView web;
    private LocationManager locationManager;
    private Location previousLocation;
    private double tripKm = 0;
    private boolean tracking = false;

    private final LocationListener listener = new LocationListener() {
        @Override public void onLocationChanged(Location loc) {
            if (previousLocation != null) {
                float d = previousLocation.distanceTo(loc);
                if (d > 1 && d < 250) tripKm += d / 1000.0;
            }
            previousLocation = loc;
            float speed = loc.hasSpeed() ? loc.getSpeed() * 3.6f : 0f;
            float bearing = loc.hasBearing() ? loc.getBearing() : -1f;
            String js = String.format(java.util.Locale.US,
                "window.updateLocation&&window.updateLocation(%.1f,%.6f,%.6f,%.1f,%.2f)",
                speed, loc.getLatitude(), loc.getLongitude(), bearing, tripKm);
            runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
        }
        @Override public void onProviderEnabled(String p) {}
        @Override public void onProviderDisabled(String p) {
            runOnUiThread(() -> eval("window.locationStatus&&window.locationStatus('GPS is switched off')"));
        }
    };

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        getWindow().setStatusBarColor(Color.rgb(5, 16, 31));
        locationManager = (LocationManager)getSystemService(LOCATION_SERVICE);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(5,16,31));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "NIOS");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        if (hasLocationPermission()) startGps();
        else if (Build.VERSION.SDK_INT >= 23) requestPermissions(
            new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_REQUEST);
    }

    private boolean hasLocationPermission() {
        return Build.VERSION.SDK_INT < 23 ||
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] g) {
        super.onRequestPermissionsResult(code,p,g);
        if (code == LOCATION_REQUEST) {
            if (hasLocationPermission()) startGps();
            else eval("window.locationStatus&&window.locationStatus('Location permission denied')");
        }
    }

    private void startGps() {
        if (tracking || !hasLocationPermission() || locationManager == null) return;
        try {
            String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
            locationManager.requestLocationUpdates(provider, 1000, 0, listener);
            tracking = true;
            Location last = locationManager.getLastKnownLocation(provider);
            if (last != null) listener.onLocationChanged(last);
        } catch (SecurityException e) {
            eval("window.locationStatus&&window.locationStatus('Allow location permission')");
        } catch (Exception e) {
            eval("window.locationStatus&&window.locationStatus('Location unavailable')");
        }
    }

    private void eval(String js) {
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
    }

    @Override protected void onResume() {
        super.onResume();
        if (locationManager != null && hasLocationPermission()) startGps();
    }
    @Override protected void onPause() {
        super.onPause();
        if (locationManager != null && tracking) {
            try { locationManager.removeUpdates(listener); } catch (Exception ignored) {}
            tracking = false;
        }
    }

    private void open(Intent i, String error) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, error, Toast.LENGTH_LONG).show(); }
    }

    private class Bridge {
        @JavascriptInterface public void openMaps(String lat, String lon) {
            runOnUiThread(() -> {
                Uri uri = Uri.parse("geo:0,0?q=");
                try {
                    if (lat != null && lon != null && !lat.isEmpty() && !lon.isEmpty())
                        uri = Uri.parse("geo:" + lat + "," + lon + "?q=" + lat + "," + lon);
                } catch (Exception ignored) {}
                Intent i = new Intent(Intent.ACTION_VIEW, uri);
                i.setPackage("com.google.android.apps.maps");
                open(i, "Google Maps is not installed.");
            });
        }
        @JavascriptInterface public void openMusic() {
            runOnUiThread(() -> {
                String[] pkgs = {"com.google.android.apps.youtube.music","com.spotify.music",
                    "com.oppo.music","com.sec.android.app.music","com.google.android.music"};
                for (String p : pkgs) {
                    Intent i = getPackageManager().getLaunchIntentForPackage(p);
                    if (i != null) { open(i, "Could not open music app."); return; }
                }
                Intent i = new Intent(Intent.ACTION_MAIN);
                i.addCategory(Intent.CATEGORY_APP_MUSIC);
                open(i, "No music player was found. Install one first.");
            });
        }
        @JavascriptInterface public void openBluetooth() {
            runOnUiThread(() -> open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth settings unavailable."));
        }
        @JavascriptInterface public void openSettings() {
            runOnUiThread(() -> open(new Intent(Settings.ACTION_SETTINGS), "Settings unavailable."));
        }
        @JavascriptInterface public void requestLocation() {
            runOnUiThread(() -> {
                if (hasLocationPermission()) startGps();
                else if (Build.VERSION.SDK_INT >= 23) requestPermissions(
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_REQUEST);
            });
        }
        @JavascriptInterface public void resetTrip() {
            tripKm = 0;
            eval("window.tripReset&&window.tripReset()");
        }
        @JavascriptInterface public void notice(String message) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}