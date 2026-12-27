package app.carquiet;

import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.KeyEvent;

/** For a short window after the car connects, pauses anything that starts playing. Main thread only. */
final class Guard {
    private static final GuardLogic logic = new GuardLogic();
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static boolean running = false;
    private static PowerManager.WakeLock wake;

    static long secondsLeft() {
        long left = logic.until() - SystemClock.elapsedRealtime();
        return left > 0 ? (left + 999) / 1000 : 0;
    }

    static void arm(Context ctx, String why) {
        final Context c = ctx.getApplicationContext();
        if (!Store.on(c)) { Store.log(c, why + " (app is switched off, ignoring)"); return; }
        long ms = Store.seconds(c) * 1000L;
        logic.arm(SystemClock.elapsedRealtime(), ms);
        Store.log(c, why + " -> blocking playback for " + Store.seconds(c) + "s");
        GuardService.start(c);
        try {
            if (wake == null) {
                wake = ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "carquiet:guard");
                wake.setReferenceCounted(false);
            }
            wake.acquire(ms + 2000);
        } catch (RuntimeException e) { Store.log(c, "wake lock: " + e); }
        if (running) return;
        running = true;
        h.post(new Runnable() {
            @Override public void run() {
                if (!logic.active(SystemClock.elapsedRealtime())) {
                    running = false;
                    if (wake != null && wake.isHeld()) wake.release();
                    Store.log(c, "Window over. Playback works normally now.");
                    return;
                }
                try { step(c); } catch (RuntimeException e) { Store.log(c, "error: " + e); }
                h.postDelayed(this, 200);
            }
        });
    }

    static void stop(Context c) { if (running) { logic.disarm(); Store.log(c, "Stopped early by you"); } }

    private static void step(Context c) {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        int act = logic.tick(SystemClock.elapsedRealtime(), am.isMusicActive());
        if (act == GuardLogic.NONE) return;
        // Same signal as a headset's pause button. It is "pause", never "play/pause", so it cannot start anything.
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE));
        if (act == GuardLogic.PAUSE_HARD) {
            // Still playing: claim the speaker for a moment, which makes players stop themselves.
            int r = am.requestAudioFocus(FOCUS, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
            am.abandonAudioFocus(FOCUS);
            Store.log(c, "Still playing, took over the audio (" + (r == 1 ? "ok" : "refused") + ")");
        } else Store.log(c, "Audio was playing, sent PAUSE");
    }

    private static final AudioManager.OnAudioFocusChangeListener FOCUS = new AudioManager.OnAudioFocusChangeListener() {
        @Override public void onAudioFocusChange(int change) { }
    };
}
