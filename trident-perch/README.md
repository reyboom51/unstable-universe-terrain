# Trident Perch (Fabric, Minecraft 1.21.11)

Throw a trident into a wall, then stand on it. It looks exactly like a normal thrown trident.

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Put `trident-perch-1.0.0.jar` in your `mods` folder (`%appdata%\.minecraft\mods`). Fabric API isn't needed.

On a server, both the server and the player need the mod.

## How it works

- Throw a trident into any block. You can stand and walk along the whole handle, following its tilt.
- You can jump up through it from below. It never blocks you from the side.
- Sneaking stops you from walking off the end, like on a block.
- Falling onto it does normal fall damage, like a block.
- One stuck straight down in the ground works too: you stand on top of the pole.
- If the block it's stuck in breaks, the trident falls and so do you.

## Changed from normal Minecraft

- Walking up to a stuck trident no longer picks it up. Sneak right beside it to take it back (not while you're standing on it).
- Stuck tridents you threw don't disappear after a minute. To clear them all: `/kill @e[type=trident]`

## Limits

- A trident with Loyalty still flies back to you, so use one without it.
- Only players can stand on tridents, not mobs.
