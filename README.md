# Key Macro (Fabric 1.21.11, client-side)

Press one keybind and the mod runs a list of steps for you, in order. Default: hotbar slot 9, attack, hotbar slot 2, with 1 tick between steps.

- **Trigger:** `` ` `` by default. Change it in Options > Controls > Key Binds > Key Macro.
- **Steps (up to 8) and delay (0-10 ticks):** Key Macro settings screen (Mod Menu, or bind "Key Macro settings" in Controls), or `config/keymacro.json`.

Step types: `slot:1`..`slot:9` (selects that hotbar slot directly), `attack` (left click), `use` (right click), or a key name like `key.keyboard.q` (does whatever that key is bound to in Controls).

Requires Fabric Loader and Fabric API. Mod Menu is optional.

## Auto lunge (default V, hold to repeat)
Hold a fast item (empty hand is fastest, a sword works too). Each time the attack bar is full, in one tick the mod selects your
spear (the hotbar spear with the highest Lunge, or a fixed slot), jabs so Lunge fires, and selects your carrier item again.
The attack bar refills at the carrier's speed while the jab uses the spear's Lunge (the vanilla attribute-swap behaviour, MC-28289).
Needs food above 6 like vanilla Lunge. Many servers count swap macros as cheating.
