# Key Macro (Fabric 1.21.11, client-side)

Press one keybind and the mod presses a list of keys for you, in order, inside the same game tick. The default is an attribute swap: X, left click (attack), 2.

- **Trigger:** `` ` `` by default. Change it in Options > Controls > Key Binds > Key Macro.
- **Steps:** X, left click, 2 by default (up to 8 steps). Change them in the Key Macro settings screen
  (Mod Menu > Key Macro > config button, or bind "Key Macro settings" in Controls), or edit `config/keymacro.json`.

Key names in the config file use Minecraft's names: `key.keyboard.x`, `key.keyboard.2`, `key.mouse.left`, `key.mouse.right`, ...

The mod works by "clicking" whatever vanilla controls are bound to each key, so it does what those keys
do in your Controls (for example: 2 = hotbar slot 2, Q = drop, F = swap hands, left mouse = attack).
After each press it runs vanilla's key handling right away, so every step acts before the next one.

Requires Fabric Loader and Fabric API. Mod Menu is optional.
