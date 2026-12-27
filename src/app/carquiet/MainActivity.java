package app.carquiet;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final String BT = "android.permission.BLUETOOTH_CONNECT";
    private static final int GREEN = 0xFF1B7F4B, RED = 0xFFB3412E, INK = 0xFF1C2B33, GREY = 0xFF55656E;
    private final Handler h = new Handler();
    private TextView status, log;
    private final TextView[] st = new TextView[3];
    private final Button[] bt = new Button[3];
    private Button test, secs;
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); h.postDelayed(this, 500); }
    };

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(ViewGroup p, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(3), 0, dp(3));
        p.addView(t);
        return t;
    }
    private LinearLayout card(ViewGroup p) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFFFFFFFF); g.setCornerRadius(dp(12));
        l.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        p.addView(l, lp);
        return l;
    }
    private Button button(ViewGroup p, String s, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTextSize(16);
        b.setOnClickListener(c);
        p.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }
    private void step(ViewGroup p, final int i, String title, String why, String btn) {
        LinearLayout c = card(p);
        text(c, (i + 1) + ". " + title, 17, INK, true);
        text(c, why, 14, GREY, false);
        st[i] = text(c, "", 15, RED, true);
        bt[i] = button(c, btn, new View.OnClickListener() { @Override public void onClick(View v) { doStep(i); } });
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(40));
        sv.addView(root);
        setContentView(sv);

        text(root, "Car Quiet", 28, INK, true);
        status = text(root, "", 16, GREY, false);
        Switch sw = new Switch(this);
        sw.setText("Stop autoplay in my car"); sw.setTextSize(17); sw.setTextColor(INK);
        sw.setPadding(0, dp(10), 0, dp(6));
        sw.setChecked(Store.on(this));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton x, boolean on) {
                Store.setOn(MainActivity.this, on);
                if (!on) Guard.stop(MainActivity.this);
            }
        });
        root.addView(sw, new LinearLayout.LayoutParams(-1, -2));

        step(root, 0, "Allow Bluetooth", "Lets the app notice when your car connects.", "Allow");
        step(root, 1, "Pick your car", "Choose your car from your paired devices.", "Choose car");
        step(root, 2, "Keep it awake", "Stops your phone from putting the app to sleep.", "Allow");

        LinearLayout c = card(root);
        text(c, "Test it right here", 17, INK, true);
        text(c, "Tap the button, then press play in Spotify. It should pause by itself within a second.", 14, GREY, false);
        test = button(c, "Start test", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Guard.secondsLeft() > 0) Guard.stop(MainActivity.this); else Guard.arm(MainActivity.this, "Test started");
                refresh();
            }
        });
        secs = button(c, "", new View.OnClickListener() { @Override public void onClick(View v) { pickSeconds(); } });

        LinearLayout l = card(root);
        text(l, "What happened", 17, INK, true);
        text(l, "Newest first. If it ever fails in the car, copy this and send it to whoever is helping you.", 14, GREY, false);
        button(l, "Copy log", new View.OnClickListener() {
            @Override public void onClick(View v) {
                ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Car Quiet log", summary() + Store.log(MainActivity.this)));
                Toast.makeText(MainActivity.this, "Copied", Toast.LENGTH_SHORT).show();
            }
        });
        button(l, "Clear log", new View.OnClickListener() { @Override public void onClick(View v) { Store.clearLog(MainActivity.this); refresh(); } });
        log = text(l, "", 12, INK, false);
        log.setTypeface(Typeface.MONOSPACE);
    }

    @Override protected void onResume() { super.onResume(); tick.run(); }
    @Override protected void onPause() { h.removeCallbacks(tick); super.onPause(); }
    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        if (g.length > 0 && g[0] != PackageManager.PERMISSION_GRANTED)
            open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        refresh();
    }

    private boolean btOk() { return Build.VERSION.SDK_INT < 31 || checkSelfPermission(BT) == PackageManager.PERMISSION_GRANTED; }
    private boolean awake() { return ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()); }
    private String summary() {
        return "Android " + Build.VERSION.RELEASE + ", " + Build.MODEL + " | on=" + Store.on(this) + " bluetooth=" + btOk() + " v2"
                + " car=" + Store.carName(this) + " awake=" + awake() + " secs=" + Store.seconds(this) + "\n";
    }

    private void set(int i, boolean ok, String good, String bad) {
        st[i].setText(ok ? "\u2713 " + good : bad);
        st[i].setTextColor(ok ? GREEN : RED);
        bt[i].setVisibility(ok && i != 1 ? View.GONE : View.VISIBLE);
    }
    private void refresh() {
        boolean a = btOk(), car = Store.car(this).length() > 0, w = awake();
        set(0, a, "Done", "Not done yet");
        set(1, car, Store.carName(this), "Not chosen yet");
        set(2, w, "Done", "Not done yet");
        bt[1].setText(car ? "Change car" : "Choose car");
        long left = Guard.secondsLeft();
        status.setText(left > 0 ? "Blocking playback for " + left + " more seconds"
                : !Store.on(this) ? "Switched off" : a && car && w ? "Ready. You can close this app." : "Finish the steps below");
        test.setText(left > 0 ? "Stop test (" + left + "s left)" : "Start test");
        secs.setText("Block for " + Store.seconds(this) + " seconds (tap to change)");
        String s = Store.log(this);
        if (s.length() == 0) s = "Nothing yet";
        if (!s.equals(log.getText().toString())) log.setText(s);
    }

    private void doStep(int i) {
        if (i == 0) requestPermissions(new String[]{BT}, 1);
        else if (i == 1) pickCar();
        else open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
    }
    private void open(Intent i) {
        try { startActivity(i); }
        catch (RuntimeException e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
    }
    private void pickCar() {
        if (!btOk()) { Toast.makeText(this, "Do step 1 first", Toast.LENGTH_SHORT).show(); return; }
        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        final List<String> names = new ArrayList<String>(), addrs = new ArrayList<String>();
        if (ad != null) for (BluetoothDevice d : ad.getBondedDevices()) {
            names.add(d.getName() == null ? d.getAddress() : d.getName());
            addrs.add(d.getAddress());
        }
        if (names.isEmpty()) { Toast.makeText(this, "No paired devices found. Turn Bluetooth on and try again.", Toast.LENGTH_LONG).show(); return; }
        new AlertDialog.Builder(this).setTitle("Which one is your car?").setItems(names.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface x, int k) { Store.setCar(MainActivity.this, addrs.get(k), names.get(k)); refresh(); }
        }).show();
    }
    private void pickSeconds() {
        final int[] v = {10, 15, 20, 30, 45, 60};
        String[] s = new String[v.length];
        for (int k = 0; k < v.length; k++) s[k] = v[k] + " seconds";
        new AlertDialog.Builder(this).setTitle("Block playback for").setItems(s, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface x, int k) { Store.setSeconds(MainActivity.this, v[k]); refresh(); }
        }).show();
    }
}
