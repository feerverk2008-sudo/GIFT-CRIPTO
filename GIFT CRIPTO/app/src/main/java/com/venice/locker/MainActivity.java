package com.venice.locker;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private WebView web;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        setContentView(R.layout.activity_main);
        hideUi();

        web = findViewById(R.id.web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.setBackgroundColor(0xFF000000);
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "VeniceLocker");
        web.loadUrl("file:///android_asset/lock.html");

        KioskAccessibility.locked = true;
        OverlayService.setSuppressed(true);
        OverlayService.start(this);
        askPermissions();
        enterKiosk();
    }

    private void hideUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private void askPermissions() {
        if (!Settings.canDrawOverlays(this)) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) { }
        }
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) { }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
    }

    private void enterKiosk() {
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName admin = new ComponentName(this, AdminReceiver.class);
            if (dpm == null) return;
            if (dpm.isDeviceOwnerApp(getPackageName())) {
                dpm.setLockTaskPackages(admin, new String[]{getPackageName()});
            }
            if (dpm.isDeviceOwnerApp(getPackageName()) || dpm.isAdminActive(admin)) {
                startLockTask();
            }
        } catch (Exception ignored) { }
    }

    @Override
    public void onResume() {
        super.onResume();
        hideUi();
        OverlayService.setSuppressed(true);
    }

    @Override
    public void onPause() {
        super.onPause();
        OverlayService.setSuppressed(false);
    }

    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) hideUi();
    }

    @Override
    public void onBackPressed() { }

    public class Bridge {
        @JavascriptInterface
        public void submit(final String pw) {
            runOnUiThread(() -> {
                if (Vault.check(pw)) unlock();
                else web.evaluateJavascript("lockWrong()", null);
            });
        }

        @JavascriptInterface
        public void relock() {
            runOnUiThread(() -> {
                KioskAccessibility.locked = true;
                web.loadUrl("file:///android_asset/lock.html");
                OverlayService.start(MainActivity.this);
                enterKiosk();
            });
        }
    }

    private void unlock() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            if (am != null && am.isInLockTaskMode()) stopLockTask();
        } catch (Exception ignored) { }
        KioskAccessibility.locked = false;
        OverlayService.stop(this);
        web.loadUrl("file:///android_asset/unlocked.html");
    }
}
