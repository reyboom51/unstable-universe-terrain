# Unstable Universe Bots

A fan-made Fabric 1.21.11 add-on that puts people into an Unstable Universe world: new players and withers at spawn, bandits, city folk, the Farlands Civilization, the First Generation Players in the City of Gods, and Lakerek in his temple. Not affiliated with the series, AUU or VexBot.

It controls [VexBot](https://modrinth.com/mod/vexbot) through VexBot's own commands. You install VexBot yourself; nothing of it is included here.

## Install

Put these in your `mods` folder: Fabric API, VexBot (the Fabric 1.21.11 jar), Accurate Unstable Universe, and this mod's jar.

## Set up a world (cheats on)

1. **Use a new world or a backup.** The withers blow up spawn, as in Season 2. To stop block damage run `/gamerule minecraft:mob_griefing false`; for no withers run `/unstablebots withers 0`.
2. Stand at spawn and run `/unstablebots start`.
3. Go to each place and run `/unstablebots place <name>` where its people should be: `bandits`, `capital_city`, `farlands_civilization`, `city_of_gods`, `lakerek_temple`, `mist_civilization`, `mistral_cave`, `pirate_city`, `wraith_island`.
   If you know the coordinates you can type them instead: `/unstablebots place <name> <x> <y> <z>`.

Bots appear when you come within 128 blocks of a place and leave when you go. In Lakerek's temple, ring a bell to wake him.

Other commands: `/unstablebots status`, `stop`, `reload`. Names, gear, chat lines and counts are in `unstable-bots.json` in the world folder.
