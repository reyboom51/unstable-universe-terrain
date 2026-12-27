# Unstable Universe Bots

A fan-made Fabric 1.21.11 add-on that puts people into an Unstable Universe world: new players and withers at spawn, bandits, city folk, the Farlands Civilization, the First Generation Players in the City of Gods, and Lakerek in his temple. Not affiliated with the series, AUU or VexBot.

It controls [VexBot](https://modrinth.com/mod/vexbot) through VexBot's own commands. You install VexBot yourself; nothing of it is included here.

## Install

Put these in your `mods` folder: Fabric API, VexBot (the Fabric 1.21.11 jar), Accurate Unstable Universe, and this mod's jar.

## Set up a world (cheats on)

1. **Use a new world or a backup.** The withers blow up spawn, as in Season 2. To stop block damage run `/gamerule minecraft:mob_griefing false`; for no withers run `/unstablebots withers 0`.
2. Stand at spawn and run `/unstablebots start`.

That's it with AUU installed: the add-on asks AUU where its cities are, and `/auu` takes you to them. To move a group, stand somewhere and run `/unstablebots place <name>`, or give coordinates: `/unstablebots place <name> <x> <y> <z>`. Without AUU, place every group this way. `/unstablebots status` lists the names.

Bots appear when you come within 128 blocks of a place and leave when you go. In Lakerek's temple, ring a bell to wake him.

Other commands: `/unstablebots status`, `stop`, `reload`. Names, gear, chat lines and counts are in `unstable-bots.json` in the world folder.
