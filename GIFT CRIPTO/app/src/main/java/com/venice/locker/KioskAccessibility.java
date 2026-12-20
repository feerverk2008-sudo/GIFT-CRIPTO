package com.venice.locker;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/** Глушит Home/Recents и возвращает окно блокировки. */
public class KioskAccessibility extends AccessibilityService {

    public static boolean locked = true;
    private long last = 0;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (!locked || e == null) return;
        CharSequence p = e.getPackageName();
        if (p == null) return;
        String pkg = p.toString();
        if (pkg.equals(getPackageName())) return;

        if (pkg.equals("com.android.systemui")) {
            String cls = e.getClassName() == null ? "" : e.getClassName().toString();
            if (cls.contains("StatusBar") || cls.contains("NotificationShade")) {
                performGlobalAction(GLOBAL_ACTION_BACK);
            }
        }
        long now = System.currentTimeMillis();
        if (now - last < 500) return;
        last = now;
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(i);
        } catch (Exception ignored) { }
    }

    @Override
    public boolean onKeyEvent(KeyEvent ev) {
        if (!locked) return super.onKeyEvent(ev);
        int c = ev.getKeyCode();
        return c == KeyEvent.KEYCODE_HOME || c == KeyEvent.KEYCODE_APP_SWITCH;
    }

    @Override
    public void onInterrupt() { }
}
