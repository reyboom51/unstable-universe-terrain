# Unstable Universe Bots

A fan-made Fabric 1.21.11 add-on that puts people into an Unstable Universe world: new players and withers at spawn, bandits, city folk, the Farlands Civilization, the First Generation Players in the City of Gods, and Lakerek in his temple. Not affiliated with the series, AUU or VexBot.

It controls [VexBot](https://modrinth.com/mod/vexbot) through VexBot's own commands. You install VexBot yourself; nothing of it is included here.

## Install

Put these in your `mods` folder: Fabric API, VexBot (the Fabric 1.21.11 jar), Accurate Unstable Universe, and this mod's jar.

Updating? Delete the old bots jar first.

## Commands (cheats on)

- `/unstablebots enable mafia_city` turns a place on. Its bots stay until you disable it, however far away you go.
- `/unstablebots disable mafia_city` turns it off. `/unstablebots disable` turns everything off.
- `/unstablebots enable all` turns every place on. That is about 70 bots, so it may lag.
- `/unstablebots status` lists the places and who is there.
- `/unstable enable` and `/unstable disable` work too, and `mafiacity` is fine for `mafia_city`.

Places: `spawn`, `bandits`, `capital_city`, `farlands_civilization`, `city_of_gods`, `lakerek_temple`, `mist_civilization`, `mistral_cave`, `pirate_city`, `wraith_island`, `mafia_city`, `null_hq`, `law_hq`, `merchant_city`, `highwater_city`, `steampunk_city`, `northern_council`.

The add-on asks AUU where its cities are, and `/auu` takes you to them. To move a place, stand somewhere and run `/unstablebots place <name>`, or give coordinates: `/unstablebots place <name> <x> <y> <z>`.

## Good to know

- Nobody attacks first. Hit someone and they fight back, and nearby guards of the same place help them.
- Enabling `spawn` brings 3 withers, which blow it up. Run `/unstablebots withers 0` first if you don't want them, or `/gamerule minecraft:mob_griefing false` to stop the block damage.
- Ring a bell near Lakerek to wake him, then hit him to fight.
- Names, gear, chat lines and counts are in `unstable-bots.json` in the world folder. Run `/unstablebots reload` after editing it.
