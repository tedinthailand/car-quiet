package app.carquiet;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Store {
    private static SharedPreferences p(Context c) { return c.getSharedPreferences("carquiet", Context.MODE_PRIVATE); }
    static boolean on(Context c) { return p(c).getBoolean("on", true); }
    static void setOn(Context c, boolean v) { p(c).edit().putBoolean("on", v).apply(); }
    static String car(Context c) { return p(c).getString("car", ""); }
    static String carName(Context c) { return p(c).getString("carName", ""); }
    static void setCar(Context c, String addr, String name) { p(c).edit().putString("car", addr).putString("carName", name).apply(); }
    static int seconds(Context c) { return p(c).getInt("secs", 20); }
    static void setSeconds(Context c, int s) { p(c).edit().putInt("secs", s).apply(); }
    static String log(Context c) { return p(c).getString("log", ""); }
    static void clearLog(Context c) { p(c).edit().remove("log").apply(); }
    static synchronized void log(Context c, String msg) {
        String line = new SimpleDateFormat("MMM d HH:mm:ss.S", Locale.US).format(new Date()) + "  " + msg + "\n";
        String all = line + log(c);
        if (all.length() > 12000) all = all.substring(0, all.lastIndexOf('\n', 12000) + 1);
        p(c).edit().putString("log", all).apply();
    }
}
