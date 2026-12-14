#!/bin/sh
set -eu
cd "$(dirname "$0")"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
java -jar "${ECJ:-/tmp/ecj.jar}" -21 -nowarn -cp "${SPIGOT_API:-/tmp/api.jar}" -d "$out" src/Hop.java src/Landscape.java src/Arcade.java src/Fit.java src/Wilds.java src/CookieRoute.java src/Village.java src/Adventure.java src/Arenas.java src/RootWatch.java src/Plaza.java src/SkyColors.java src/IslandChart.java src/Nest.java src/Life.java src/Archive.java src/Festival.java src/LanternRoute.java src/Commons.java
java -jar "${ECJ:-/tmp/ecj.jar}" -21 -nowarn -d . PetCraftUpdate.java
cp plugin.yml "$out"
COURSES="$out/hop/courses.bin" python3 check.py
(cd "$out" && zip -qr - hop plugin.yml)>PetCraft.jar
java -jar "${ECJ:-/tmp/ecj.jar}" -21 -nowarn -cp "$out:${SPIGOT_API:-/tmp/api.jar}" -d "$out" TestLife.java
java -ea -cp "$out:${SPIGOT_API:-/tmp/api.jar}" hop.TestLife
python3 test_rounds.py
zip -FS -q -j PetCraft-Repair.zip PetCraft.jar PetCraftUpdate.class
zip -FS -q -j PetCraft-Windows.zip PetCraft.jar PetCraftUpdate.class Start-PetCraft.bat Start-Local-Test.bat Grove-12.zip READ-ME.txt
sha256sum PetCraft.jar > PetCraft.jar.sha256
