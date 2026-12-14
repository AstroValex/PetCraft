# Avatar polish 4.0.5

This source update prepares a new release; the launcher stays on 4.0.4 until the new JAR, resource pack and matching release manifest have been built and published together.

After a verified 4.0.5 release: use `/restart` with the existing launcher, accept the new resource pack, then run `/pet reset` (staff) to see first-join selection again. Only species and color are reset; progression and rooms stay intact.

- `/pet animals` lists all seven species and palettes.
- `/pet recolor` lists colors; `/pet recolor 2` changes to color 2.
- `/pet dev RABBIT 2`, `/pet dev FROG 3`, etc. temporarily test species and colors with staff access to all cosmetics. `/pet dev off` restores the saved species and palette.
- `/pet reset PlayerName` reopens an online player's picker, staff only.
- `/pet view` toggles your own model. Vanilla does not report F5 camera mode to the server. Bunny is smaller when moving around and ears are shorter; wardrobe previews retain their scale.
- Rabbit and frog have different hop arcs, landing compression, crouch and idle breathing. Physics and abilities are unchanged. The model and equipped cosmetic layers share each transform.

Build locally if CI cannot access Paper 26.3 build 277: stop Paper, obtain this repository's Paper26 folder, then run `py -3 build_polish.py --server-root "C:\path\to\server" --install` from Paper26 using Java 25 JDK and Python 3. The script builds against the existing runtime libraries and caches the verified update for START.bat without overwriting world data. This is a fallback, not required after remote release publication.
