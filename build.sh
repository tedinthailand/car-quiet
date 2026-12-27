set -e
cd "$(dirname "$0")"; export JAVA_TOOL_OPTIONS=
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out; mkdir -p out/c out/t
javac -nowarn --release 8 -cp $J -d out/c src/app/carquiet/*.java
javac -d out/t src/app/carquiet/GuardLogic.java test/T.java; java -cp out/t app.carquiet.T
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/c
aapt2 compile --dir res -o out/res.zip
aapt2 link -o out/u.apk -I $J --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 33 --version-code 2 --version-name 2.0 out/res.zip
(cd out && aapt add u.apk classes.dex)
zipalign -f -p 4 out/u.apk out/a.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass carquiet -keypass carquiet -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Car Quiet"
apksigner sign --ks key.jks --ks-pass pass:carquiet --min-sdk-version 26 --out CarQuiet.apk out/a.apk
apksigner verify -v --min-sdk-version 26 CarQuiet.apk | head -6
zipalign -c -p 4 CarQuiet.apk && echo aligned
aapt dump badging CarQuiet.apk; aapt dump xmltree CarQuiet.apk AndroidManifest.xml | grep -A6 queries; unzip -v CarQuiet.apk; 
