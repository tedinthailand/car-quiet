package app.carquiet;

/** Pure timing rules (no Android classes), so they can be tested on a computer. */
final class GuardLogic {
    static final int NONE = 0, PAUSE = 1, PAUSE_HARD = 2;
    private static final long RETRY_MS = 500;
    private long until = 0, lastPause = -100000;
    private int tries = 0;

    void arm(long now, long windowMs) { until = Math.max(until, now + windowMs); tries = 0; }
    void disarm() { until = 0; }
    boolean active(long now) { return now < until; }
    long until() { return until; }

    /** Called several times a second while active. */
    int tick(long now, boolean playing) {
        if (!active(now)) return NONE;
        if (!playing) { tries = 0; return NONE; }
        if (tries > 0 && now - lastPause < RETRY_MS) return NONE;
        lastPause = now;
        tries++;
        return tries > 2 ? PAUSE_HARD : PAUSE;
    }
}
