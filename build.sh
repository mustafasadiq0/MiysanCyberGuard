#!/bin/bash
# Reproducible no-Gradle build for "Miysan Cyber Guard".
# Needs: apt install android-sdk-platform-23 aapt apksigner zipalign dalvik-exchange proguard ; JDK 17+
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
set -euo pipefail
cd "$(dirname "$0")"
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
KS=${KEYSTORE:-../keys/cyberguard.jks}; KSPASS_FILE=${KEYSTORE_PASS_FILE:-../keys/ks.pass}; ALIAS=${KEY_ALIAS:-cyberguard}
OUT=build; rm -rf $OUT; mkdir -p $OUT/gen $OUT/src $OUT/classes

# 1) knowledge base + its fingerprint
KB_SHA=$(sha256sum assets/kb.dat | cut -d' ' -f1)
CERT_SHA=$(keytool -exportcert -keystore "$KS" -alias "$ALIAS" -storepass "$(cat $KSPASS_FILE)" -rfc 2>/dev/null | openssl x509 -outform der | sha256sum | cut -d' ' -f1)
cp -r src/. $OUT/src/
sed -i "s/@@KB_SHA256@@/$KB_SHA/" $OUT/src/iq/moc/cyberguard/engine/KnowledgeBase.java
sed -i "s/@@CERT_SHA256@@/$CERT_SHA/" $OUT/src/iq/moc/cyberguard/Integrity.java
echo "kb.dat sha256 = $KB_SHA"; echo "cert sha256   = $CERT_SHA"

# 2) quality gate: engine regression + example questions (build fails if any example breaks)
mkdir -p $OUT/test
javac -nowarn -encoding UTF-8 --release 8 -d $OUT/test $OUT/src/iq/moc/cyberguard/engine/*.java $OUT/src/iq/moc/cyberguard/Examples.java tests/*.java 2>&1 | grep -v -i warn || true
java -Dfile.encoding=UTF-8 -cp $OUT/test iq.moc.cyberguard.ExamplesTest assets/kb.dat 2>/dev/null
java -Dfile.encoding=UTF-8 -cp $OUT/test Eval assets/kb.dat tests/dev.tsv 2>/dev/null | tail -1

# 3) resources, compile, shrink/obfuscate, dex
aapt package -f -m -J $OUT/gen -M AndroidManifest.xml -S res -I $SDK
javac -nowarn -encoding UTF-8 --release 8 -cp $SDK -d $OUT/classes $(find $OUT/src $OUT/gen -name '*.java' ! -name 'Examples*Test.java') 2>&1 | grep -v -i "warn\|note" || true
(cd $OUT/classes && jar cf ../app.jar .)
proguard -injars $OUT/app.jar -outjars $OUT/app-min.jar -libraryjars $SDK @proguard.pro > $OUT/proguard.log 2>&1 || { tail -30 $OUT/proguard.log; exit 1; }
dalvik-exchange --dex --min-sdk-version=26 --output=$OUT/classes.dex $OUT/app-min.jar

# 4) package, align, sign (v1+v2+v3), verify
aapt package -f -M AndroidManifest.xml -S res -A assets -I $SDK -F $OUT/unsigned.apk
(cd $OUT && aapt add -f unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 $OUT/unsigned.apk $OUT/aligned.apk
apksigner sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass file:$KSPASS_FILE --key-pass pass:"$(cat $KSPASS_FILE)" \
  --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --out $OUT/MiysanCyberGuard-v1.0.2.apk $OUT/aligned.apk
apksigner verify --verbose $OUT/MiysanCyberGuard-v1.0.2.apk | head -5
sha256sum $OUT/MiysanCyberGuard-v1.0.2.apk
