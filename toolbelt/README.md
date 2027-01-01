# Toolbelt

Client-side Fabric mod for Minecraft 1.21.11. **Right Alt** opens a menu of utility toggles (change the key in Controls).

## Highlighter

Marks every player entity your client has loaded, through walls and at any distance.

- The nearest 300 get a glowing outline. The rest get a box, so big crowds stay playable. Anyone over 32 blocks away also gets a box that grows with distance. Change `maxOutlines` in `config/toolbelt.json`.
- Click the card for settings: hue, saturation, brightness, seven ready-made colors, and Aurora, which lets the color drift.
- A counter shows how many are loaded, how far the nearest one is and which way to turn.
- Mannequins count too. They can be switched off.

Only loaded entities can be marked. The server decides how far away it sends them (`entity-tracking-range` on Spigot and Paper, and the view distance).

Needs Fabric Loader and Fabric API. Mod Menu is optional.

Made for your own server. Other servers usually treat seeing players through walls as cheating and may ban for it.

## Adding a module

Add a `Module` to `Toolbelt.MODULES`, its settings to `ToolbeltConfig` and its texts to `en_us.json`. The menu makes room by itself.
