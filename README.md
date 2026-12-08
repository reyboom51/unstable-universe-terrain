# Key Macro (Fabric 1.21.11, client-side)

Press one keybind and the mod runs a list of steps for you, in order. Default: hotbar slot 9, attack, hotbar slot 2, with 1 tick between steps.

- **Trigger:** `` ` `` by default. Change it in Options > Controls > Key Binds > Key Macro.
- **Steps (up to 8) and delay (0-10 ticks):** Key Macro settings screen (Mod Menu, or bind "Key Macro settings" in Controls), or `config/keymacro.json`.

Step types: `slot:1`..`slot:9` (selects that hotbar slot directly), `attack` (left click), `use` (right click), or a key name like `key.keyboard.q` (does whatever that key is bound to in Controls).

Requires Fabric Loader and Fabric API. Mod Menu is optional.
