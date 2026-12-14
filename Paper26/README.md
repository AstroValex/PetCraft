# PetCraft 4.0.4 for Paper 26.3

Stop the server. Extract PetCraft-Update.zip beside paper.jar or paper-26.3-277.jar, replacing START.bat, Local26.java and Local26.class. Keep Local-26.3 intact. Run START.bat with Java 25. This Windows launcher uses curl to fetch executable plugin updates and the paired pack from AstroValex/PetCraft main. Use only if you trust this repository. The first launch requires internet. Files are SHA-256 checked against release.txt and cached. Recognized plugin upgrades back up the previous JAR in Local-26.3/backups. Back up worlds separately.

Connect to localhost with Java Edition 26.3 and accept the pack. This is a single-PC test setup. Use /pet choose before saving, click an animal and color, then the spyglass for a rotating preview. Right-click to return. Confirm is permanent. Use F5 to see your saved pet and /pet view to toggle visibility.

Operators can run /restart in chat or restart in the server console. The launcher checks for updates after shutdown. Use stop to exit. The repository root still serves legacy 1.21.4 installations.

Compile Local26.java with Java 25. Compile the Java sources listed in sources.txt against Paper API 26.3 build 277 and dependencies. Run COURSES=path/to/classes/hop/courses.bin python3 check.py before packaging the hop directory and plugin.yml into PetCraft.jar. Run test_picker.py, test_avatars.py and test_rounds.py with Python 3. The pack filename is stable across releases. Bump the release counter and both SHA-256 hashes in release.txt when publishing.
