#!/data/data/com.termux/files/usr/bin/bash
set -e
pkg install -y openjdk-17 aapt aapt2 d8 apksigner ecj zip
rm -rf build && mkdir -p build/{classes,stub_classes,dex,res,stub/de/robv/android/xposed/callbacks}
J=$(find "$PREFIX" -name "android.jar" 2>/dev/null | head -n 1)
cp /system/framework/framework-res.apk build/fw.apk

cat << 'J' > build/stub/de/robv/android/xposed/callbacks/XC_LoadPackage.java
package de.robv.android.xposed.callbacks;public class XC_LoadPackage{public static class LoadPackageParam{public String packageName;public ClassLoader classLoader;}}
J
cat << 'J' > build/stub/de/robv/android/xposed/IXposedHookLoadPackage.java
package de.robv.android.xposed;import de.robv.android.xposed.callbacks.XC_LoadPackage;public interface IXposedHookLoadPackage{void handleLoadPackage(XC_LoadPackage.LoadPackageParam l)throws Throwable;}
J
cat << 'J' > build/stub/de/robv/android/xposed/XC_MethodHook.java
package de.robv.android.xposed;public class XC_MethodHook{public static class MethodHookParam{public Object thisObject;}protected void afterHookedMethod(MethodHookParam p)throws Throwable{}}
J
cat << 'J' > build/stub/de/robv/android/xposed/XposedBridge.java
package de.robv.android.xposed;public class XposedBridge{public static void log(String s){}public static java.util.Set<Object> hookAllMethods(Class<?> c,String m,XC_MethodHook h){return null;}}
J
cat << 'J' > build/stub/de/robv/android/xposed/XposedHelpers.java
package de.robv.android.xposed;public class XposedHelpers{public static Class<?> findClass(String n,ClassLoader l){return null;}public static Object getObjectField(Object o,String f){return null;}public static Object callMethod(Object o,String m,Object... a){return null;}public static Object callStaticMethod(Class<?> c,String m,Object... a){return null;}}
J
cat << 'J' > build/stub/de/robv/android/xposed/XSharedPreferences.java
package de.robv.android.xposed;public class XSharedPreferences{public XSharedPreferences(String p,String f){}public void reload(){}public int getInt(String k,int d){return d;}}
J

javac -d build/stub_classes build/stub/de/robv/android/xposed/callbacks/*.java build/stub/de/robv/android/xposed/*.java
jar cf build/xp.jar -C build/stub_classes .

aapt2 compile --dir app/src/main/res -o build/res/
aapt2 link -o build/unsigned.apk -I build/fw.apk --manifest app/src/main/AndroidManifest.xml -A app/src/main/assets build/res/*.flat
javac -cp "$J:build/xp.jar" -d build/classes app/src/main/java/com/custom/telesinbridge/*.java
d8 --lib "$J" --output build/dex build/classes/com/custom/telesinbridge/*.class
zip -j build/unsigned.apk build/dex/classes.dex
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
keytool -genkeypair -keystore build/debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=TelesinBridge" >/dev/null 2>&1
apksigner sign --ks build/debug.keystore --ks-pass pass:android --out TelesinBridge-v1.1.apk build/aligned.apk
echo "Built TelesinBridge-v1.1.apk"
