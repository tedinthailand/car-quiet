package app.carquiet;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/**
 * Keeps the app alive for two minutes after the car connects, then shuts itself down.
 * During that time it also notices Android Auto starting, which can happen later than Bluetooth.
 */
public class GuardService extends Service {
    private static final long LIFE_MS = 120000;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable end = new Runnable() { @Override public void run() { stopSelf(); } };
    private int lastType = -1;
    private BroadcastReceiver auto;

    // Newer Android calls are made by name because the free build tools ship an older Android library.
    static void start(Context c) {
        try { Context.class.getMethod("startForegroundService", Intent.class).invoke(c, new Intent(c, GuardService.class)); }
        catch (Exception e) { Store.log(c, "helper could not start: " + (e.getCause() != null ? e.getCause() : e)); }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        auto = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { checkAuto(); } };
        registerReceiver(auto, new IntentFilter("androidx.car.app.connection.action.CAR_CONNECTION_UPDATED"));
        checkAuto();
    }

    @Override public int onStartCommand(Intent i, int f, int id) {
        try {
            Class<?> ch = Class.forName("android.app.NotificationChannel");
            Object channel = ch.getConstructor(String.class, CharSequence.class, int.class).newInstance("guard", "Working", 2);
            NotificationManager.class.getMethod("createNotificationChannel", ch).invoke(getSystemService(NOTIFICATION_SERVICE), channel);
            Notification.Builder b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(this, "guard");
            startForeground(1, b.setSmallIcon(android.R.drawable.ic_media_pause).setContentTitle("Car Quiet")
                    .setContentText("Car connected, stopping autoplay").build());
        } catch (Exception e) { Store.log(this, "helper problem: " + e); stopSelf(); }
        h.removeCallbacks(end);
        h.postDelayed(end, LIFE_MS);
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() { h.removeCallbacks(end); unregisterReceiver(auto); super.onDestroy(); }

    private void checkAuto() {
        new Thread() {
            @Override public void run() {
                int t = 0;
                Cursor q = null;
                try {
                    q = getContentResolver().query(Uri.parse("content://androidx.car.app.connection"), new String[]{"CarConnectionState"}, null, null, null);
                    if (q != null && q.moveToNext()) t = q.getInt(q.getColumnIndexOrThrow("CarConnectionState"));
                } catch (RuntimeException e) { return; }
                finally { if (q != null) q.close(); }
                final int type = t;
                h.post(new Runnable() {
                    @Override public void run() {
                        boolean started = type == 2 && lastType != 2;
                        lastType = type;
                        if (started) Guard.arm(GuardService.this, "Android Auto started");
                    }
                });
            }
        }.start();
    }
}
