# Snapshot Rewind (Fabric, Minecraft 1.21.11)

Save the exact moment, fail the clutch, press one key, and you're back in mid-air to try again.

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Put `snapshot-rewind-1.0.1.jar` and Fabric API in your `mods` folder (`%appdata%\.minecraft\mods`).

Works in your own singleplayer and LAN worlds. On a server, the server needs the mod too, and only operators can use it.

## Keys (change them in Options > Controls)

| Key | What it does |
| --- | --- |
| J | Save a snapshot (replaces the last one) |
| K | Rewind to it, as many times as you want. Also works on the death screen |
| M | Auto-rewind: when you would die, you go straight back to the snapshot instead. Off by default |

## Commands

- `/snapshot save`, `/snapshot rewind`, `/snapshot auto`: same as the keys
- `/snapshot messages`: hide or show the small text above the hotbar and its sound
- `/snapshot status`, `/snapshot clear`

## What gets rewound

- Every block that changed, chests, furnace progress, signs, redstone and flowing water
- Mobs, dropped items, arrows, boats, minecarts, TNT, and the Ender Dragon fight
- Every player: position, speed, camera, inventory, health, hunger, XP, effects, cooldowns, dimension, stats, advancements
- Time, game clock and weather

## Limits

- One snapshot at a time, kept in memory. Closing the world loses it.
- Not rewound: chat, scoreboards, raids, maps, game rules, world border. A fishing hook in the water is removed.
- If the weather changed after the save, rain takes a few seconds to fade back in or out.
- Luck isn't rewound, so mobs and drops can turn out differently on the next try.
- Rewinding from the death screen can flash a loading screen for a moment. Auto-rewind doesn't.
- Chunks near the snapshot stay loaded until you clear it, which uses extra memory on long trips.

## Build

`./gradlew build`; `./gradlew runClientGameTest` plays the test in a real client.
