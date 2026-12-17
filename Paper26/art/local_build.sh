#!/bin/bash
# Local dev build: compile the plugin against the Paper 26.3 runtime copied from the test server,
# keep resources from the shipped jar, and drop the result into the test server.
set -euo pipefail
cd "$(dirname "$0")/.."
SRV=${SRV:-/home/claude/mcserver}
J=/usr/lib/jvm/java-25-openjdk-amd64/bin
CP=$(cd $SRV && sed "s#\(^\|:\)libraries#\1$SRV/libraries#g; s#versions/#$SRV/versions/#" cp.txt)
OUT=$(mktemp -d)
mkdir -p $OUT/classes
(cd $OUT/classes && unzip -q "$OLDPWD/PetCraft.jar" 'hop/courses.bin' plugin.yml)
$J/javac -nowarn -encoding UTF-8 -cp "$CP" -d $OUT/classes @sources.txt 2>&1 | grep -v '^Note:' || true
test -f $OUT/classes/hop/Hop.class || { echo BUILD FAILED; exit 1; }
cp plugin.yml $OUT/classes/plugin.yml
(cd $OUT/classes && zip -qr ../PetCraft.jar .)
cp $OUT/PetCraft.jar ${1:-$SRV/plugins/HopAround.jar}
echo "built $(stat -c %s $OUT/PetCraft.jar) bytes"
