# Unstable Universe Bots

A fan-made Fabric 1.21.11 add-on that puts people into an Unstable Universe world: new players and withers at spawn, bandits, city folk, the Farlands Civilization, the First Generation Players in the City of Gods, and Lakerek in his temple. Not affiliated with the series, AUU or VexBot.

It controls [VexBot](https://modrinth.com/mod/vexbot) through VexBot's own commands. You install VexBot yourself; nothing of it is included here.

## Install

Put these in your `mods` folder: Fabric API, VexBot (the Fabric 1.21.11 jar), Accurate Unstable Universe, and this mod's jar.

Updating? Delete the old bots jar first.

## Commands (cheats on)

- `/unstablebots enable mafia_city` turns a place on. Its bots stay until you disable it, however far away you go.
- `/unstablebots disable mafia_city` turns it off. `/unstablebots disable` turns everything off.
- `/unstablebots enable all` turns every place on. That is over 130 bots, so expect lag.
- `/unstablebots status` shows how many bots are at each place that is on, and lists the rest.
- `/unstable enable` and `/unstable disable` work too, and `mafiacity` is fine for `mafia_city`.

Places: `spawn`, `bandits`, `capital_city`, `farlands_civilization`, `city_of_gods`, `lakerek_temple`, `mist_civilization`, `mistral_cave`, `pirate_city`, `wraith_island`, `mafia_city`, `null_hq`, `law_hq`, `merchant_city`, `highwater_city`, `steampunk_city`, `northern_council`, `zam_empire`, `yungi_civ`, `orbitals`, `monarch`, `null_perimeter`, `smugglers_pass`, `season2_tower`, `grid_portal`, `cog_outpost`, `beanstalk`, `sculpia`, `the_abode`, `memory_7`, `trial_chamber_farm`, `the_mouth`, `tentacle_palace`, `the_maze`, `underworld_ruins`, `underworld_castle`, `minutetech_end_base`, `spoke_end_island`.

The add-on asks AUU where its builds are when you enable one, and `/auu` takes you to them. If AUU has a build switched off, the bots command tells you.

## Make your own place

1. Stand in the middle of it.
2. `/unstablebots place my_base` makes it, with 4 people. Any new name works.
3. `/unstablebots enable my_base` brings them in.

To change it (this works on the built-in places too):

- `/unstablebots size my_base 40` is how far from the middle they walk, in blocks.
- `/unstablebots people my_base 10` is how many live there.
- `/unstablebots add my_base Steve_2 guard diamond` adds someone by name. Jobs: `wander`, `hold` (stands still), `guard` (helps neighbours who get hit), `boss` (stands still, a bell wakes them). Gear: `none`, `iron`, `diamond`, `netherite`, `random`.
- `/unstablebots remove my_base Steve_2` takes someone out.
- `/unstablebots delete my_base` deletes a place you made.

Running `place` with a name that exists moves that place to where you stand. You can also give coordinates: `/unstablebots place my_base 100 64 200`. Place it indoors or in a cave and people stay on that floor. In any dimension they stay in that dimension.

## Good to know

- Nobody attacks first. Hit someone and they fight back, and nearby guards of the same place help them.
- Enabling `spawn` brings 3 withers, which blow it up. Run `/unstablebots withers 0` first if you don't want them, or `/gamerule minecraft:mob_griefing false` to stop the block damage.
- Ring a bell near Lakerek to wake him, then hit him to fight.
- Chat lines and everything else are in `unstable-bots.json` in the world folder. Run `/unstablebots reload` after editing it.
