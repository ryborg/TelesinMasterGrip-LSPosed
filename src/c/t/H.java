package c.t;
import android.bluetooth.*;
import android.content.*;
import android.hardware.input.InputManager;
import android.os.*;
import android.view.*;
import java.nio.ByteBuffer;
import java.util.*;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class H implements IXposedHookLoadPackage {
 static final String T = "TelesinBridge: ";
 static final UUID S = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb");
 static final UUID N = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb");
 static final UUID W = UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb");
 static final UUID D = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
 static final byte[] HB = {(byte)0xAA, 0x2B, 0, 0, (byte)0xCC};
 static final byte[] HS = {(byte)0xAA, 0x2D, 0, 0, (byte)0xCC};
 static volatile boolean init = false;
 Context ctx;
 BluetoothGatt gatt;
 BluetoothGattCharacteristic wch;
 Handler h;

 final Runnable hb = new Runnable() {
  public void run() {
   if (gatt != null && wch != null) { wr(gatt, wch, HB); h.postDelayed(this, 300); }
  }
 };

 public void handleLoadPackage(XC_LoadPackage.LoadPackageParam l) {
  if (!"android".equals(l.packageName)) return;
  Class<?> ss = XposedHelpers.findClass("com.android.server.SystemServer", l.classLoader);
  XposedBridge.hookAllMethods(ss, "startOtherServices", new XC_MethodHook() {
   protected void afterHookedMethod(MethodHookParam p) { go(); }
  });
  XposedBridge.hookAllMethods(ss, "startBootstrapServices", new XC_MethodHook() {
   protected void afterHookedMethod(MethodHookParam p) { go(); }
  });
 }

 void go() {
  if (init) return;
  try {
   Object at = XposedHelpers.callStaticMethod(
    XposedHelpers.findClass("android.app.ActivityThread", null), "currentActivityThread");
   Context c = (Context) XposedHelpers.callMethod(at, "getSystemContext");
   if (c == null) return;
   init = true; ctx = c; h = new Handler(Looper.getMainLooper());
   IntentFilter f = new IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED);
   f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
   f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
   BroadcastReceiver r = new BroadcastReceiver() {
    public void onReceive(Context cx, Intent i) {
     String a = i.getAction();
     if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(a)) {
      BluetoothDevice d = dev(i);
      if (d != null && isTelesin(d)) h.postDelayed(() -> conn(d), 500);
     } else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(a)) {
      BluetoothDevice d = dev(i);
      if (d != null && isTelesin(d)) clean();
     } else if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(a)) {
      int s = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0);
      if (s == BluetoothAdapter.STATE_ON) chk();
      else if (s == BluetoothAdapter.STATE_OFF) clean();
     }
    }
   };
   ctx.registerReceiver(r, f);
   h.postDelayed(this::chk, 4000);
  } catch (Throwable e) {}
 }

 @SuppressWarnings("deprecation")
 boolean isTelesin(BluetoothDevice d){try{String n=d.getName();return n!=null&&n.toUpperCase().contains("TELESIN");}catch(Throwable t){return false;}} @SuppressWarnings("deprecation") BluetoothDevice dev(Intent i) { return i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE); }

 void chk() {
  try {
   BluetoothManager m = (BluetoothManager) ctx.getSystemService(Context.BLUETOOTH_SERVICE);
   if (m == null || m.getAdapter() == null || !m.getAdapter().isEnabled()) return;
   Set<BluetoothDevice> b = m.getAdapter().getBondedDevices();
   if (b != null) for (BluetoothDevice d : b) if (isTelesin(d) && gatt == null) conn(d);
  } catch (Throwable e) {}
 }

 void conn(BluetoothDevice d) {
  try { clean(); gatt = d.connectGatt(ctx, false, cb, BluetoothDevice.TRANSPORT_LE); } catch (Throwable e) {}
 }

 void clean() {
  if (h != null) h.removeCallbacks(hb);
  wch = null;
  try { if (gatt != null) { gatt.disconnect(); gatt.close(); } } catch (Throwable t) {}
  gatt = null;
 }

 final BluetoothGattCallback cb = new BluetoothGattCallback() {
  public void onConnectionStateChange(BluetoothGatt g, int s, int n) {
   if (n == 2) g.discoverServices();
   else if (n == 0) clean();
  }
  public void onServicesDiscovered(BluetoothGatt g, int s) {
   if (s != 0) return;
   BluetoothGattService sv = g.getService(S);
   if (sv == null) return;
   BluetoothGattCharacteristic nc = sv.getCharacteristic(N);
   wch = sv.getCharacteristic(W);
   if (nc != null) {
    g.setCharacteristicNotification(nc, true);
    BluetoothGattDescriptor ds = nc.getDescriptor(D);
    if (ds != null) { ds.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE); g.writeDescriptor(ds); }
   }
  }
  public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int s) {
   if (s == 0 && D.equals(d.getUuid()) && wch != null) {
    XposedBridge.log(T + "Active (BUILT_IN_KEYBOARD)");
    wr(g, wch, HS);
    h.postDelayed(hb, 300);
   }
  }
  public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte... v) {
   if (N.equals(c.getUuid())) pkt(v);
  }
  @SuppressWarnings("deprecation")
  public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
   if (N.equals(c.getUuid())) pkt(c.getValue());
  }
 };

 @SuppressWarnings("deprecation")
 void wr(BluetoothGatt g, BluetoothGattCharacteristic c, byte... p) {
  try { c.setWriteType(1); c.setValue(p); g.writeCharacteristic(c); } catch (Throwable t) {}
 }

 void pkt(byte... d) {
  if (d == null || d.length < 5) return;
  ByteBuffer b = ByteBuffer.wrap(d);
  if ((b.get(0) & 0xFF) != 0x55 || (b.get(4) & 0xFF) != 0xCC) return;
  int c = b.get(1) & 0xFF;
  switch (c) {
   case 0x00: tap(131, 59); break;
   case 0x01: tap(132, 60); break;
   case 0x2E: case 0x2F: key(133, 61, 0); break;
   case 0x21: key(133, 61, 1); break;
   case 0x04: key(134, 62, 0); break;
   case 0x03: key(134, 62, 1); break;
   case 0x02: tap(135, 63); break;
   case 0x10: case 0x13: tap(136, 64); break;
   case 0x14: case 0x1A: key(136, 64, 0); break;
   case 0x15: case 0x18: tap(137, 65); break;
   case 0x19: case 0x1B: key(137, 65, 0); break;
   case 0x11: case 0x16: key(136, 64, 1); key(137, 65, 1); break;
   case 0x20: tap(138, 66); break;
   case 0x29: tap(139, 67); break;
   case 0x2A: tap(140, 68); break;
   case 0x05: case 0x06: case 0x07: case 0x08: tap(141, 87); break;
   case 0x22: case 0x23: case 0x26: case 0x27: case 0x41: tap(142, 88); break;
  }
 }

 void tap(int k, int sc) { key(k, sc, 0); key(k, sc, 1); }

 void key(int k, int sc, int a) {
  if (ctx == null) return;
  InputManager im = (InputManager) ctx.getSystemService(Context.INPUT_SERVICE);
  if (im == null) return;
  long t = SystemClock.uptimeMillis();
  try {
   KeyEvent ev = new KeyEvent(t, t, a, k, 0, 0,
    KeyCharacterMap.BUILT_IN_KEYBOARD, sc,
    0, InputDevice.SOURCE_KEYBOARD);
   XposedHelpers.callMethod(im, "injectInputEvent", ev, 0);
  } catch (Throwable e) {}
 }
}
