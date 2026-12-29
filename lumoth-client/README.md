# Lumoth Client

Client-side Fabric mod for Minecraft Java 1.21.11: a custom title screen, themed buttons, hotbar and menu sky, and a small FPS/position display. Original name, mascot and art.

Your own pictures go in `config/lumoth/pictures` (title screen) and `config/lumoth/menus` (behind the other screens) and `config/lumoth/inventory` (inside container windows) and `config/lumoth/sky` (on the custom sky), as PNG. Optional `badge.png` and `background.png` go in `config/lumoth`. The name and colors are changed in the in-game settings.

Build: `./gradlew build`. Menu test in a real client: `./gradlew runClientGameTest`.
Art sources: `dev/art.html` + `dev/r.js` (scene and mascot), `dev/theme.py` (buttons, hotbar, sky).
