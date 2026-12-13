#!/bin/sh
set -eu
cd "$(dirname "$0")"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
java -jar "${ECJ:-/tmp/ecj.jar}" -21 -nowarn -cp "${SPIGOT_API:-/tmp/api.jar}" -d "$out" *.java
cp plugin.yml "$out"
(cd "$out" && zip -qr - hop plugin.yml)>PetCraft2.jar
python3 check.py
zip -q -j PetCraft2-Windows.zip PetCraft2.jar Start-PetCraft2.bat PLAYTEST.txt
sha256sum PetCraft2.jar PetCraft2-Windows.zip Heartwood-1.zip > SHA256SUMS
