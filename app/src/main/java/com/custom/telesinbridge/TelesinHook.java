package com.custom.telesinbridge;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class TelesinHook implements IXposedHookLoadPackage {

    private static final String TAG = "TelesinBridge: ";
    private static final String PKG = "com.custom.telesinbridge";
    private static final String ACTION_UPDATE_MAP = "com.custom.telesinbridge.UPDATE_MAP";

    private static final UUID UUID_SERVICE = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb");
    private static final UUID UUID_NOTIFY_FFF1 = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb");
    private static final UUID UUID_WRITE_FFF2 = UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb");
    private static final UUID UUID_CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    private static final ByteBuffer CMD_HEARTBEAT = ByteBuffer.wrap(new byte[]{(byte) 0xAA, 0x2B, 0x00, 0x00, (byte) 0xCC});
    private static final ByteBuffer CMD_HANDSHAKE = ByteBuffer.wrap(new byte[]{(byte) 0xAA, 0x2D, 0x00, 0x00, (byte) 0xCC});

    private static volatile boolean initialized = false;

    private Context systemContext;
    private BluetoothGatt bluetoothGatt;
    private BluetoothGattCharacteristic writeCharacteristic;
    private Handler mainHandler;

    private final Map<String, Long> keyMap = new ConcurrentHashMap<>();

    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (bluetoothGatt != null && writeCharacteristic != null) {
                writePacket(bluetoothGatt, writeCharacteristic, CMD_HEARTBEAT.array());
                mainHandler.postDelayed(this, 300L);
            }
        }
    };

    private static long pack(int kc, int sc) {
        return (((long) kc) << 32) | (sc & 0xFFFFFFFFL);
    }

    private void loadDefaults() {
        keyMap.put("dial_cw", pack(131, 59));
        keyMap.put("dial_ccw", pack(132, 60));
        keyMap.put("shutter_half", pack(133, 61));
        keyMap.put("shutter_full", pack(134, 62));
        keyMap.put("shutter_single", pack(135, 63));
        keyMap.put("zoom_in", pack(136, 64));
        keyMap.put("zoom_out", pack(137, 65));
        keyMap.put("cam_switch", pack(138, 66));
        keyMap.put("video_pause", pack(139, 67));
        keyMap.put("video_shot", pack(140, 68));
        keyMap.put("mode_btn", pack(141, 87));
        keyMap.put("light_btn", pack(142, 88));

        try {
            XSharedPreferences xprefs = new XSharedPreferences(PKG, "keymap");
            xprefs.reload();
            for (String key : keyMap.keySet()) {
                long cur = keyMap.get(key);
                int kc = xprefs.getInt(key + "_kc", (int) (cur >>> 32));
                int sc = xprefs.getInt(key + "_sc", (int) cur);
                keyMap.put(key, pack(kc, sc));
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"android".equals(lpparam.packageName)) return;

        Class<?> systemServerClass = XposedHelpers.findClass(
            "com.android.server.SystemServer", lpparam.classLoader);

        XC_MethodHook initHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                initSystemHook();
            }
        };

        XposedBridge.hookAllMethods(systemServerClass, "startBootstrapServices", initHook);
        XposedBridge.hookAllMethods(systemServerClass, "startOtherServices", initHook);
    }

    private void initSystemHook() {
        if (initialized) return;
        try {
            Object at = XposedHelpers.callStaticMethod(
                XposedHelpers.findClass("android.app.ActivityThread", null), "currentActivityThread");
            Context c = (Context) XposedHelpers.callMethod(at, "getSystemContext");
            if (c == null) return;
            initialized = true;
            systemContext = c;
            mainHandler = new Handler(Looper.getMainLooper());
            loadDefaults();

            IntentFilter f = new IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED);
            f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
            f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            f.addAction(ACTION_UPDATE_MAP);

            BroadcastReceiver r = new BroadcastReceiver() {
                public void onReceive(Context ctx, Intent i) {
                    String a = i.getAction();
                    if (ACTION_UPDATE_MAP.equals(a)) {
                        for (String k : keyMap.keySet()) {
                            long cur = keyMap.get(k);
                            int kc = i.getIntExtra(k + "_kc", (int) (cur >>> 32));
                            int sc = i.getIntExtra(k + "_sc", (int) cur);
                            keyMap.put(k, pack(kc, sc));
                        }
                        XposedBridge.log(TAG + "Updated key mappings");
                    } else if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(a)) {
                        BluetoothDevice d = getDev(i);
                        if (isGrip(d)) mainHandler.postDelayed(() -> connectGatt(d), 500L);
                    } else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(a)) {
                        if (isGrip(getDev(i))) cleanupGatt();
                    } else if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(a)) {
                        int s = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0);
                        if (s == BluetoothAdapter.STATE_ON) connectIfBonded();
                        else if (s == BluetoothAdapter.STATE_OFF) cleanupGatt();
                    }
                }
            };
            if (Build.VERSION.SDK_INT >= 33) systemContext.registerReceiver(r, f, 2);
            else systemContext.registerReceiver(r, f);
            mainHandler.postDelayed(this::connectIfBonded, 4000L);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Init err: " + t.getMessage());
        }
    }

    private boolean isGrip(BluetoothDevice d) {
        if (d == null) return false;
        try {
            String n = d.getName();
            return n != null && n.toUpperCase().contains("TELESIN");
        } catch (Throwable ignored) { return false; }
    }

    @SuppressWarnings("deprecation")
    private BluetoothDevice getDev(Intent i) { return i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE); }

    private void connectIfBonded() {
        try {
            BluetoothManager m = (BluetoothManager) systemContext.getSystemService(Context.BLUETOOTH_SERVICE);
            if (m == null || m.getAdapter() == null || !m.getAdapter().isEnabled()) return;
            Set<BluetoothDevice> b = m.getAdapter().getBondedDevices();
            if (b != null) for (BluetoothDevice d : b) if (isGrip(d) && bluetoothGatt == null) { connectGatt(d); break; }
        } catch (Throwable ignored) {}
    }

    private void connectGatt(BluetoothDevice d) {
        try {
            cleanupGatt();
            bluetoothGatt = d.connectGatt(systemContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE);
        } catch (Throwable ignored) {}
    }

    private void cleanupGatt() {
        if (mainHandler != null) mainHandler.removeCallbacks(heartbeatRunnable);
        writeCharacteristic = null;
        try { if (bluetoothGatt != null) { bluetoothGatt.disconnect(); bluetoothGatt.close(); } } catch (Throwable ignored) {}
        bluetoothGatt = null;
    }

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        public void onConnectionStateChange(BluetoothGatt g, int s, int n) {
            if (n == BluetoothProfile.STATE_CONNECTED) g.discoverServices();
            else if (n == BluetoothProfile.STATE_DISCONNECTED) cleanupGatt();
        }
        public void onServicesDiscovered(BluetoothGatt g, int s) {
            if (s != BluetoothGatt.GATT_SUCCESS) return;
            BluetoothGattService sv = g.getService(UUID_SERVICE);
            if (sv == null) return;
            BluetoothGattCharacteristic nc = sv.getCharacteristic(UUID_NOTIFY_FFF1);
            writeCharacteristic = sv.getCharacteristic(UUID_WRITE_FFF2);
            if (nc != null) {
                g.setCharacteristicNotification(nc, true);
                BluetoothGattDescriptor ds = nc.getDescriptor(UUID_CCCD);
                if (ds != null) { ds.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE); g.writeDescriptor(ds); }
            }
        }
        public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int s) {
            if (s == BluetoothGatt.GATT_SUCCESS && UUID_CCCD.equals(d.getUuid()) && writeCharacteristic != null) {
                XposedBridge.log(TAG + "Connected");
                writePacket(g, writeCharacteristic, CMD_HANDSHAKE.array());
                mainHandler.postDelayed(heartbeatRunnable, 300L);
            }
        }
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte... v) {
            if (UUID_NOTIFY_FFF1.equals(c.getUuid())) handlePacket(v);
        }
        @SuppressWarnings("deprecation")
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            if (UUID_NOTIFY_FFF1.equals(c.getUuid())) handlePacket(c.getValue());
        }
    };

    @SuppressWarnings("deprecation")
    private void writePacket(BluetoothGatt g, BluetoothGattCharacteristic c, byte... p) {
        try { c.setWriteType(1); c.setValue(p); g.writeCharacteristic(c); } catch (Throwable ignored) {}
    }

    private void handlePacket(byte... d) {
        if (d == null || d.length < 5) return;
        ByteBuffer b = ByteBuffer.wrap(d);
        if ((b.get(0) & 0xFF) != 0x55 || (b.get(4) & 0xFF) != 0xCC) return;
        switch (b.get(1) & 0xFF) {
            case 0x00: tapMapped("dial_cw"); break;
            case 0x01: tapMapped("dial_ccw"); break;
            case 0x2E: case 0x2F: sendMapped("shutter_half", 0); break;
            case 0x21: sendMapped("shutter_half", 1); break;
            case 0x04: sendMapped("shutter_full", 0); break;
            case 0x03: sendMapped("shutter_full", 1); break;
            case 0x02: tapMapped("shutter_single"); break;
            case 0x10: case 0x13: tapMapped("zoom_in"); break;
            case 0x14: case 0x1A: sendMapped("zoom_in", 0); break;
            case 0x15: case 0x18: tapMapped("zoom_out"); break;
            case 0x19: case 0x1B: sendMapped("zoom_out", 0); break;
            case 0x11: case 0x16: sendMapped("zoom_in", 1); sendMapped("zoom_out", 1); break;
            case 0x20: tapMapped("cam_switch"); break;
            case 0x29: tapMapped("video_pause"); break;
            case 0x2A: tapMapped("video_shot"); break;
            case 0x05: case 0x06: case 0x07: case 0x08: tapMapped("mode_btn"); break;
            case 0x22: case 0x23: case 0x26: case 0x27: case 0x41: tapMapped("light_btn"); break;
        }
    }

    private void tapMapped(String ctrl) { sendMapped(ctrl, 0); sendMapped(ctrl, 1); }

    private void sendMapped(String ctrl, int action) {
        Long p = keyMap.get(ctrl);
        if (p == null || systemContext == null) return;
        int kc = (int) (p >>> 32), sc = (int) p.longValue();
        if (kc == 0) return;
        InputManager im = (InputManager) systemContext.getSystemService(Context.INPUT_SERVICE);
        if (im == null) return;
        long t = SystemClock.uptimeMillis();
        try {
            XposedHelpers.callMethod(im, "injectInputEvent",
                new KeyEvent(t, t, action, kc, 0, 0, KeyCharacterMap.BUILT_IN_KEYBOARD, sc, 0, InputDevice.SOURCE_KEYBOARD), 0);
        } catch (Throwable ignored) {}
    }
}
