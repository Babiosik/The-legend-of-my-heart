#!/usr/bin/env bash
# Builds dist/LegendOfMyHeart.jar + .jad for MIDP 2.0 / CLDC 1.1.
# Needs JDK 8 (newer javac can't emit -target 1.3 class files) and network for the first run.
set -euo pipefail
cd "$(dirname "$0")"

VERSION="${VERSION:-0.1.0}"
NAME=LegendOfMyHeart
M=https://repo1.maven.org/maven2

mkdir -p lib
dl() { [ -s "lib/$2" ] || curl -fsSL --retry 3 -o "lib/$2" "$1"; }
dl "$M/org/microemu/cldcapi11/2.0.4/cldcapi11-2.0.4.jar" cldc.jar
dl "$M/org/microemu/midpapi20/2.0.4/midpapi20-2.0.4.jar" midp.jar
dl "$M/net/sf/proguard/proguard-base/6.2.2/proguard-base-6.2.2.jar" proguard.jar

rm -rf build dist
mkdir -p build/classes build/pre dist

echo "== javac"
javac -encoding UTF-8 -source 1.3 -target 1.3 -nowarn \
  -bootclasspath lib/cldc.jar:lib/midp.jar \
  -d build/classes src/*.java

echo "== proguard (shrink + preverify)"
java -cp lib/proguard.jar proguard.ProGuard @proguard.cfg

echo "== jar"
cp res/* build/pre/
cat > build/MANIFEST.MF <<EOF
MIDlet-1: Legend of My Heart, /icon.png, LegendMIDlet
MIDlet-Name: Legend of My Heart
MIDlet-Vendor: Babiosik
MIDlet-Version: $VERSION
MIDlet-Icon: /icon.png
MicroEdition-Configuration: CLDC-1.1
MicroEdition-Profile: MIDP-2.0
EOF
(cd build/pre && jar cfm "../../dist/$NAME.jar" ../MANIFEST.MF .)

SIZE=$(wc -c < "dist/$NAME.jar" | tr -d ' ')
{
  cat build/MANIFEST.MF
  echo "MIDlet-Jar-URL: $NAME.jar"
  echo "MIDlet-Jar-Size: $SIZE"
} > "dist/$NAME.jad"

echo "== done: dist/$NAME.jar ($SIZE bytes)"
