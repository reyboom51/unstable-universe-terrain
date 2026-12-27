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
| The Far Lands | east (+X) and south (+Z) from 12,550,821 | 12 zones, see below |
| Orbital array | x 12,551,180, z 0, y 240 | 100 orbital strike cannon stations in the sky |
| The Spokelands | north (-Z) and west (-X) from 12,550,821 | Flower fields and nether-wart fields, alternating every 50,000 blocks |
| The Underworld | below the Nether | Open, spiky, expanded Nether with spires and guarded towers, void underneath |

**Far Lands zones** (distance along the axis): normal walls 12,550,821 · floating shelves 12,570,000 · spikes 12,575,000 · repeating chunks 12,580,000 · cherry 12,600,000 · grass hills 12,630,000 · sand hills 12,640,000 · sand 12,642,000 · grass chunks 12,650,000 · chunks 12,800,000 · decay 12,802,100 · SkyGrid 12,803,000 to the world border.

**The Underworld.** In an Unstable world the Nether has no bedrock floor. Dig through it and fall out the bottom, and you land in the Underworld with no fall damage. There is no bedrock there at all, only void below. Build a Nether portal to get back to the Nether. Its towers are guarded by wither skeletons in enchanted diamond gear.

## Turning terrains on and off

Each terrain can be switched off per world. The world-type button offers three presets: **Unstable** (everything), **Unstable (no Farlands)** (also removes the Spokelands and the orbital array) and **Unstable (Amplified + Underworld only)**. For any other mix, use a datapack that overrides a preset: add a `"disabled"` list to the overworld generator and its biome source, and to the Nether generator. Valid ids: `amplified`, `great_sea`, `mist`, `farlands`, `underworld`. A disabled terrain generates as normal Minecraft; disabling `underworld` keeps the Nether's bedrock floor. There is no in-game checkbox screen yet.

## Orbital strike cannons

1. Get to the orbital array (`/unstable tp orbitals` with cheats, or travel there). Red pillars are **Stab Shot** stations, orange pillars are **Nuke Shot** stations.
2. Cast a normal fishing rod onto a station's oak pressure plate. The rod is now linked and renamed.
3. Get at least 50 blocks away so the station leaves simulation (its chunk unloads). The rod loads and turns red.
4. Anywhere in the Overworld, aim at a block within 128 blocks and use the rod.
   - **Stab Shot**: after a short delay, blasts a narrow, uneven shaft straight down through the target to the void.
   - **Nuke Shot**: one TNT charge falls on the target and rings of TNT rain down around it, all going off at the same moment.
5. The rod reloads 30 seconds after firing. Breaking a station's crying obsidian core disables every rod linked to it.

## Commands (cheats / operator)

- `/unstable zones` lists every region and its coordinates.
- `/unstable tp <region>` takes you there (`orbitals` and `underworld` work too).
- `/unstable rod <stab|nuke>` gives an already-loaded rod for testing.
- `/unstable strike <stab|nuke> <pos>` fires a strike at a position.

## Accuracy notes

This is a recreation from the series' wiki, fan mods and descriptions, not a copy of the real world files. The Far Lands distances and zone names, the Spokelands' two field types, the Underworld being below a bottomless Nether, and the Stab/Nuke cannon loop come from those sources. The exact shapes of each zone, where the Mist is, and what the Spokelands look like beyond the two field types are my own interpretations. The cannons are a simplified version of the real redstone/pearl-stasis machines: linking, loading and firing follow the same steps, but they are coded, not built from redstone.
