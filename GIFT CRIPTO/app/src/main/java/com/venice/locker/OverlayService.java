package com.venice.locker;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Держит экран блокировки поверх всего. */
public class OverlayService extends Service {

    private static OverlayService INSTANCE;
    private static boolean suppressed = false;

    private WindowManager wm;
    private WebView web;

    public static void start(Context c) {
        try { c.startForegroundService(new Intent(c, OverlayService.class)); }
        catch (Exception ignored) { }
    }

    public static void stop(Context c) {
        try { c.stopService(new Intent(c, OverlayService.class)); } catch (Exception ignored) { }
    }

    public static void setSuppressed(boolean s) {
        suppressed = s;
        final OverlayService i = INSTANCE;
        if (i == null || i.web == null) return;
        i.web.post(i::apply);
    }

    public static void wake(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    "lock", "Lock", NotificationManager.IMPORTANCE_HIGH);
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);

            Intent i = new Intent(c, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 0, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification n = new Notification.Builder(c, "lock")
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setContentTitle("Устройство заблокировано")
                    .setContentText("Введите код для доступа")
                    .setOngoing(true)
                    .setFullScreenIntent(pi, true)
                    .build();
            nm.notify(11, n);
        } catch (Exception ignored) { }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        INSTANCE = this;
        NotificationChannel ch = new NotificationChannel(
                "svc", "Service", NotificationManager.IMPORTANCE_MIN);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "svc")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("Locker active")
                .build();
        startForeground(10, n);

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.setBackgroundColor(Color.BLACK);
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "VeniceLocker");
        web.loadUrl("file:///android_asset/lock.html");

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        try { wm.addView(web, p); } catch (Exception ignored) { }
        apply();
    }

    private void apply() {
        if (web == null) return;
        web.setVisibility(suppressed ? View.GONE : View.VISIBLE);
        if (!suppressed) web.requestFocus();
    }

    @Override
    public int onStartCommand(Intent i, int f, int s) { return START_STICKY; }

    @Override
    public void onTaskRemoved(Intent root) {
        start(this);
        super.onTaskRemoved(root);
    }

    @Override
    public void onDestroy() {
        if (wm != null && web != null) {
            try { wm.removeView(web); } catch (Exception ignored) { }
        }
        INSTANCE = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }

    private class Bridge {
        @JavascriptInterface
        public void submit(final String pw) {
            web.post(() -> {
                if (!Vault.check(pw)) {
                    web.evaluateJavascript("lockWrong()", null);
                    return;
                }
                KioskAccessibility.locked = false;
                Intent a = new Intent(OverlayService.this, MainActivity.class);
                a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(a);
                stopSelf();
            });
        }
    }
}
