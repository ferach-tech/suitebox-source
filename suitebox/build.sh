#!/bin/sh
# Builds suitebox-play.apk and suitebox-play.aab with your own key. Usage: sh build.sh
# Needs the Android SDK (build-tools 37, platform 37), a JDK, Python 3 and bundletool.
# Key: $SUITEBOX_KEY/key.p12 and $SUITEBOX_KEY/password
set -e
cd "$(dirname "$0")"
T=${ANDROID_HOME:-/opt/android-sdk}/build-tools/37.0.0; J=${ANDROID_HOME:-/opt/android-sdk}/platforms/android-37.0/android.jar
S="${SUITEBOX_KEY:-$HOME/.config/suitebox-key}"
export NET=1; OUT=suitebox-play.apk; mkdir -p assets; echo "[]" > assets/feeds.json
python3 -I tools/idiomes.py
python3 -I tools/almanac_idiomes.py
python3 -I tools/importa_idiomes.py
python3 -I tools/editor_idiomes.py
python3 -I tools/vista_idiomes.py
python3 -I tools/cerca_idiomes.py
python3 -I tools/icones.py
python3 -I tools/sudoku_idiomes.py
python3 -I tools/fons_idiomes.py
python3 -I tools/faq_idiomes.py
python3 -I tools/textos_idiomes.py
rm -rf build; mkdir -p build/gen build/classes build/dex
python3 -I tools/ajunta.py                 # hi afegeix la Gramola
A=build/ajunt
$T/aapt2 compile --dir $A/res -o build/res.zip
$T/aapt2 link -o build/base.apk -I $J --manifest AndroidManifest.xml -A $A/assets --java build/gen --extra-packages eu.ferach.gramola build/res.zip
javac -nowarn -Xlint:-deprecation --release 11 -classpath $J -d build/classes $(find $A/src build/gen -name '*.java')
$T/d8 --release --lib $J --min-api 29 --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../base.apk classes.dex)
$T/zipalign -f 4 build/base.apk build/alineat.apk
$T/apksigner sign --ks "$S/key.p12" --ks-pass "file:$S/password" --out $OUT build/alineat.apk
rm -f $OUT.idsig
ls -lh $OUT

# Google Play demana un AAB (cal bundletool). Els idiomes no es reparteixen: l'app deixa triar-ne qualsevol.
if true; then
    B=$(ls "$HOME"/.local/share/bundletool/bundletool-all-*.jar | tail -1)
    $T/aapt2 link --proto-format -o build/proto.apk -I $J --manifest AndroidManifest.xml -A $A/assets build/res.zip
    mkdir -p build/modul/manifest build/modul/dex
    unzip -q build/proto.apk -d build/modul
    mv build/modul/AndroidManifest.xml build/modul/manifest/
    cp build/dex/classes.dex build/modul/dex/
    (cd build/modul && zip -qr ../base.zip .)
    echo '{"optimizations":{"splitsConfig":{"splitDimension":[{"value":"LANGUAGE","negate":true}]}}}' > build/bundle.json
    java -jar "$B" build-bundle --modules=build/base.zip --config=build/bundle.json --output=suitebox-play.aab --overwrite
    A1=$(keytool -list -keystore "$S/key.p12" -storepass:file "$S/password" | grep PrivateKeyEntry | cut -d, -f1)
    jarsigner -keystore "$S/key.p12" -storepass:file "$S/password" -sigalg SHA256withRSA -digestalg SHA-256 suitebox-play.aab "$A1" >/dev/null
    ls -lh suitebox-play.aab
fi
