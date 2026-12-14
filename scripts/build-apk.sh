#!/data/data/com.termux/files/usr/bin/bash
set -e
pkg install -y openjdk-17 aapt aapt2 d8 apksigner ecj zip

KEYSTORE="$HOME/.telesin_release.keystore"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -alias telesin -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=TelesinBridge" >/dev/null 2>&1
fi

rm -rf build && mkdir -p build/{classes,stub_classes,dex,res,stub/io/github/libxposed/api}
J=$(find "$PREFIX" -name "android.jar" 2>/dev/null | head -n 1)
cp /system/framework/framework-res.apk build/fw.apk

cat << 'J' > build/stub/io/github/libxposed/api/XposedInterface.java
package io.github.libxposed.api;
import android.content.SharedPreferences;
public interface XposedInterface {
    void log(String message);
    SharedPreferences getRemotePreferences(String name);
}
J

cat << 'J' > build/stub/io/github/libxposed/api/XposedModuleInterface.java
package io.github.libxposed.api;
public interface XposedModuleInterface {
    interface ModuleLoadedParam { boolean isSystemServer(); String getProcessName(); }
    interface SystemServerLoadedParam { ClassLoader getClassLoader(); }
    default void onModuleLoaded(ModuleLoadedParam param) {}
    default void onSystemServerLoaded(SystemServerLoadedParam param) {}
}
J

cat << 'J' > build/stub/io/github/libxposed/api/XposedModule.java
package io.github.libxposed.api;
import android.content.SharedPreferences;
public abstract class XposedModule implements XposedInterface, XposedModuleInterface {
    public XposedModule(XposedInterface base) {}
    public void log(String message) {}
    public SharedPreferences getRemotePreferences(String name) { return null; }
}
J

javac -cp "$J" -d build/stub_classes build/stub/io/github/libxposed/api/*.java
jar cf build/libxposed-api-101.jar -C build/stub_classes .

aapt2 compile --dir app/src/main/res -o build/res/
aapt2 link -o build/unsigned.apk -I build/fw.apk --manifest app/src/main/AndroidManifest.xml build/res/*.flat
javac -cp "$J:build/libxposed-api-101.jar" -d build/classes app/src/main/java/com/custom/telesinbridge/*.java
d8 --lib "$J" --output build/dex build/classes/com/custom/telesinbridge/*.class
zip -j build/unsigned.apk build/dex/classes.dex
(cd app/src/main/resources && zip -ur "$OLDPWD/build/unsigned.apk" META-INF)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass pass:android --out TelesinBridge-v1.3.apk build/aligned.apk
echo "Built TelesinBridge-v1.3.apk with persistent keystore"
