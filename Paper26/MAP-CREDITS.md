# Cookie Chaos — Giant Living Room

The Giant Living Room map was supplied by the PetCraft owner as an MCEdit schematic
(`art/maps/giant_living_room.schematic`, 97 × 75 × 123 blocks). Every authored block is kept.
`art/living_room.py` converts it to modern block states and adds:

- a plank floor under the room (the schematic has none),
- cobwebs removed so small animals do not get stuck,
- wooden ladders straight up the faces of the sofa, coffee table, TV unit, shelves, ottoman and wall shelf,
- a picnic basket drop-off with crate steps outside and a ladder inside,
- hidden light blocks under the ceiling.

The script also computes, with the same movement rules players have, which surfaces are reachable and
picks the cookie hiding spots (all away from edges). The result is stored in `src/LivingRoomData.java`.
