package com.venice.locker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Вход по коду *#*#7777#*#* */
public class SecretReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Intent a = new Intent(c, MainActivity.class);
        a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(a);
    }
}
