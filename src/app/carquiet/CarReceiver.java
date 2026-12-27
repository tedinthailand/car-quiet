package app.carquiet;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Android wakes this up when a Bluetooth device connects, even if the app is closed. */
public class CarReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if (a == null || d == null || !d.getAddress().equalsIgnoreCase(Store.car(c))) return;
        if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(a)) { Guard.arm(c, "Car Bluetooth connected"); return; }
        if (i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1) != BluetoothProfile.STATE_CONNECTED) return;
        if (a.contains("a2dp")) Guard.arm(c, "Car audio connected");
        else if (a.contains("headset")) Guard.arm(c, "Car calls connected");
    }
}
