# Unstable Universe Terrain

A fan-made Fabric mod for Minecraft **1.21.11** that adds an **Unstable** world type, inspired by the world of the Unstable SMP / Unstable Universe series. It is not affiliated with the series or its creators.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.18.1 or newer for 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and this mod's jar (from [Releases](../../releases)) in your `mods` folder.
3. Create a world, open **More World Options**, and click **World Type** until it says **Unstable**.

It works in singleplayer with nothing else to set up. World generation runs on the game's built-in server, so on a multiplayer server the mod goes on the server (players can join without it).

## What's in the world

| Region | Where | What it looks like |
|---|---|---|
| Amplified belt | 62,000 to 300,000 blocks from 0,0 | Vanilla land stretched upwards, like Amplified |
| The Great Sea | a ring 300,000 to 302,000 blocks out | Deep ocean with sloping beaches on both shores |
| The Mist | a ring 1,000,000 to 1,050,000 blocks out | Frozen land, snow everywhere, packed-ice spires, constant snowfall |
| The Far Lands | east (+X) and south (+Z) from 12,550,821 | 19 zones, see below |
| Orbital array | x 12,551,180, z 0, y 240 | 100 orbital strike cannon stations in the sky |
| The Spokelands | north (-Z) and west (-X) from 12,550,821 | Flower fields and nether-wart fields, alternating every 50,000 blocks |
| The Underworld | below the Nether | Six regions, spires and guarded towers, void underneath |
| The Sky | above y 500 in the Overworld | Floating islands with ponds and trees, nothing below |

**Far Lands zones** (distance along the axis): normal walls 12,550,821 · floating shelves 12,570,000 · spikes 12,575,000 · repeating chunks 12,580,000 · cherry 12,600,000 · grass hills 12,630,000 · sand hills 12,640,000 · sand 12,642,000 · grass chunks 12,650,000 · chunks 12,800,000 · decay 12,802,100 · SkyGrid 12,803,000 · **The Hive** 12,820,000 (honeycomb columns) · **The Curtains** 12,840,000 (hanging coloured glass) · **The Prism** 12,860,000 (leaning crystals) · **The Overgrowth** 12,880,000 (giant mushrooms) · **The Roots** 12,900,000 (mossy arches) · **The Labyrinth** 12,920,000 (endless maze) · **The Shatter** 12,940,000 to the world border (tilted plates over the void).

**Underworld regions:** Ashen Waste, Frozen Hollow, Buried Garden, Geode Fields, Ember Shore, The Silence. Each has its own blocks, fog and mobs.

**The Sky.** Fly above y 500 in the Overworld and you come out on the nearest island. Fall off and you drop back into the Overworld with slow falling.

## People

An Unstable world is inhabited. People walk around, talk, answer when you chat near them, follow you if asked, fight back and get robbed. They are part of the world, not of any player list: they appear when you come near and are gone after you leave.

- **Spawn** is Cindercrest's keep. New players keep joining right above a lava pit; you land on the ledge beside it. Soldiers hunt newcomers but leave you alone until you hit one. Withers haunt the wasteland outside the walls.
- **Bandits** work the obsidian road, their camp and the land around spawn. They tell you to drop something. Drop any item and they leave you alone for three minutes; refuse and they attack.
- **Lakerek** rests in his temple. Ring the bell, or hit him, and you fight him.
- **Every other place and region** has its own people, including the Great Sea (in boats), the Mist, the Nether, the Underworld, the End and the Sky.

Say *hi*, *follow me*, *stop*, *where am I* or a place name near someone. `/unstable people` lists who is around you.

Names from the series are used as a fan tribute; those bots are not the players and don't speak for them. The game fetches their skins by name.

## Landmarks

| Place | Where | Who |
|---|---|---|
| Cindercrest | 0, 0 | saparata, ShoeBilly_, soldiers, newcomers |
| The Obsidian Road | from spawn west to -690 | bandits, runaways |
| Capital City | -780, 0 | townspeople, guards |
| Bandit Camp | 420, 380 | bandits |
| Northern Council | 0, -1500 | the LAW |
| Merchant City | 1600, 900 | traders |
| Far Lands Civilization | 12,550,401, -300 | builders, farmers, warriors |
| Lakerek's Temple | 12,590,000, 400 | Lakerek, his guards |
| City of Gods | 12,815,600, 0 (y 150) | the first generation, Far Lands people |
| Pirate Cove | 301,000, -700 | pirates |

Older builds, now with people too: The Observatory (2400, -2400), The Threshold (12,550,521, 300), The Drowned Garden (301,000, 500), Frostspire (1,000,600, 600), The Last City (12,811,000, 0), Sky Harbor (0, 0 in the Sky) and Ember Keep (400, 400 in the Underworld). All builds have loot chests and are original designs, not copies of the server's builds.

## Menu and options

`/unstable` opens a menu to travel anywhere and switch things on or off. It needs cheats or operator. Players on a server don't need the mod to use it.

Options are saved per world in `unstableuniverse.json` in the world folder. Put your own starting values for new worlds in `config/unstableuniverse.json`. Region, landmark and scarcity options only change chunks that have not been generated yet.

| Option | Starts | What it does |
|---|---|---|
| `far_lands`, `spokelands`, `great_sea`, `mist`, `amplified` | on | Each region |
| `landmarks`, `underworld_towers` | on | The builds |
| `sky_travel`, `underworld_travel` | on | Reaching the Sky and the Underworld on foot |
| `no_villagers` | off | No villagers in new villages outside the Far Lands |
| `rare_netherite` | off | No ancient debris within this many blocks of the middle of the Nether |
| `rare_elytra` | off | No End ship elytra within this many blocks of the middle of the End (worlds made with 2.0 or later) |
| `ghast_boost` | off | Happy ghasts with a Speed effect fly much faster |
| `death_roar` | off | Everyone hears a roar when a player dies |
| `chat_radius` | off | Chat only reaches players this close |
| `cindercrest` | on | The keep and wasteland at spawn |
| `bots` | 6 | People on the road around each player. 0 removes everyone |
| `bandits_attack` | on | Off: bandits only fight back |
| `spawn_withers` | 3 | Withers around spawn |
| `lava_spawn` | off | You land in the lava too. You will keep dying until it is off again |

**The Underworld.** In an Unstable world the Nether has no bedrock floor. Dig through it and fall out the bottom, and you land in the Underworld with no fall damage. There is no bedrock there at all, only void below. Build a Nether portal to get back to the Nether. Its towers are guarded by wither skeletons in enchanted diamond gear.

## Your own builds

The mod can place any build you download as a `.litematic` (Litematica) or `.schem` (WorldEdit) file. No builds are bundled, so check each builder's terms before you share a world or video that uses theirs.

1. Put the file in `config/unstableuniverse/builds` in your Minecraft folder.
2. Stand where you want it. The build is centred on you with its bottom at your feet.
3. Type `/unstable build place` and pick the file. Add coordinates to place it somewhere else.

To make builds appear by themselves at set coordinates, list them in `places.txt` in the same folder, one per line: `castle.litematic, 1000, 64, -2000, overworld`. Each one is built the first time someone comes within 320 blocks, in every Unstable world. The notes at the top of that file explain the extra words `ground`, `corner` and `clear`.

Air in the file is skipped, so it won't clear land. There is no undo: back up the world first. Entities are left out and command blocks are placed empty. `/unstable build stop` stops a build part way, `/unstable build list` shows files and placed builds, and the "My builds" page in the menu takes you back to them.

## Orbital strike cannons

1. Get to the orbital array (`/unstable tp orbitals` with cheats, or travel there). Red pillars are **Stab Shot** stations, orange pillars are **Nuke Shot** stations.
2. Cast a normal fishing rod onto a station's oak pressure plate. The rod is now linked and renamed.
3. Get at least 50 blocks away so the station leaves simulation (its chunk unloads). The rod loads and turns red.
4. Anywhere in the Overworld, aim at a block within 128 blocks and use the rod.
   - **Stab Shot**: after a short delay, blasts a narrow, uneven shaft straight down through the target to the void.
   - **Nuke Shot**: one TNT charge falls on the target and rings of TNT rain down around it, all going off at the same moment.
5. The rod reloads 30 seconds after firing. Breaking a station's crying obsidian core disables every rod linked to it.

## Commands (cheats / operator)

- `/unstable` opens the menu.
- `/unstable settings` lists the options, `/unstable set <option> <number>` changes one (0 is off, 1 is on).
- `/unstable people` lists the people near you.
- `/unstable zones` lists every region and its coordinates.
- `/unstable tp <region>` takes you there (landmarks, `sky`, `orbitals`, `underworld` and its regions work too).
- `/unstable rod <stab|nuke>` gives an already-loaded rod for testing.
- `/unstable strike <stab|nuke> <pos>` fires a strike at a position.

## Accuracy notes

The seven outer Far Lands zones, the Underworld regions and the landmarks are original designs, not recreations.

This is a recreation from the series' wiki, fan mods and descriptions, not a copy of the real world files. The Far Lands distances and zone names, the Spokelands' two field types, the Underworld being below a bottomless Nether, and the Stab/Nuke cannon loop come from those sources. The exact shapes of each zone, where the Mist is, and what the Spokelands look like beyond the two field types are my own interpretations. The cannons are a simplified version of the real redstone/pearl-stasis machines: linking, loading and firing follow the same steps, but they are coded, not built from redstone.
