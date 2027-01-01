package dev.toolbelt.test;

import com.mojang.authlib.GameProfile;
import dev.toolbelt.Highlighter;
import dev.toolbelt.ToolbeltConfig;
import dev.toolbelt.ToolbeltConfig.HighlighterSettings;
import dev.toolbelt.gui.HighlighterScreen;
import dev.toolbelt.gui.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Plays the real game: opens the menu with the real key, clicks it, and looks for the highlight color in screenshots. */
public class ToolbeltTest implements FabricClientGameTest {
	private static final List<String> failures = new ArrayList<>();
	private ClientGameTestContext context;

	private static void check(String what, boolean ok, Object got) {
		System.out.println("[TEST] " + (ok ? "PASS " : "FAIL ") + what + " (" + got + ")");
		if (!ok) failures.add(what);
	}

	private static HighlighterSettings settings() {
		return ToolbeltConfig.INSTANCE.highlighter;
	}

	/** Adds a real player entity on the client, like an NPC plugin's packets do. */
	private void npc(int id, double x, double y, double z) {
		context.runOnClient(mc -> {
			RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), "NPC" + id));
			p.setId(1_000_000 + id);
			p.setPos(x, y, z);
			p.setOldPosAndRot();
			mc.level.addEntity(p);
		});
	}

	private void clearNpcs() {
		context.runOnClient(mc -> {
			for (Entity e : List.copyOf(mc.level.players())) if (e != mc.player) mc.level.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED);
		});
		context.waitTicks(3);
	}

	/** Strongly magenta pixels in a screenshot. Nothing else in the test world has that color. */
	private int magenta(String name) {
		Path file = context.takeScreenshot(name);
		try {
			BufferedImage img = ImageIO.read(file.toFile());
			int n = 0;
			for (int y = 0; y < img.getHeight(); y++) {
				for (int x = 0; x < img.getWidth(); x++) {
					int c = img.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
					if (r > 150 && b > 150 && g < 90) n++;
				}
			}
			return n;
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	private String shown() {
		return context.computeOnClient(mc -> Highlighter.count() + " found, " + Highlighter.lastOutlines() + " outlines, " + Highlighter.lastBoxes() + " boxes");
	}

	/** Clicks at a spot given in menu coordinates from the middle of the screen. */
	private void click(int dx, int dy) {
		double[] at = context.computeOnClient(mc -> new double[] {
				(mc.getWindow().getGuiScaledWidth() / 2 + dx + 0.5) * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(),
				(mc.getWindow().getGuiScaledHeight() / 2 + dy + 0.5) * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight()});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(1);
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(4);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		context = ctx;
		try (TestSingleplayerContext w = context.worldBuilder().create()) {
			w.getClientWorld().waitForChunksRender();
			for (String c : new String[] {"gamemode creative @a", "gamerule spawn_mobs false", "time set noon", "tp @a 0.5 -60 0.5 0 0",
					"fill -6 -60 4 6 -54 4 stone", "fill 14 -50 46 33 -31 65 stone", "fill 23 -41 55 25 -38 57 air"}) w.getServer().runCommand(c);
			context.waitTicks(20);

			// The menu, with the real key and real clicks.
			check("off at first", !settings().enabled, settings().enabled);
			context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_ALT);
			context.waitForScreen(MenuScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("menu-off");
			click(105, 13);
			check("switch turns Highlighter on", settings().enabled, settings().enabled);
			context.takeScreenshot("menu-on");
			click(105, 13);
			check("switch turns it off again", !settings().enabled, settings().enabled);
			click(-60, 13);
			context.waitForScreen(HighlighterScreen.class);
			context.takeScreenshot("settings");
			int hue = settings().hue;
			click(120, -53);
			check("hue slider changes the color", settings().hue != hue && settings().hue > 250, settings().hue);
			click(-100, 84);
			check("reset puts the color back", settings().hue == hue, settings().hue);
			context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_ALT);
			context.waitTicks(3);
			check("Right Alt closes", context.computeOnClient(mc -> mc.screen == null), "closed");

			// Behind a wall.
			context.runOnClient(mc -> {
				settings().hue = 300;
				settings().saturation = 100;
				settings().brightness = 100;
				settings().aurora = false;
				settings().counter = false;
			});
			npc(1, 0.5, -60, 8.5);
			context.waitTicks(5);
			int off = magenta("wall-off");
			context.runOnClient(mc -> settings().enabled = true);
			context.waitTicks(5);
			int on = magenta("wall-on");
			check("player behind a wall shows only when on", off == 0 && on > 100, off + " then " + on + " pixels, " + shown());
			check("drawn as an outline", context.computeOnClient(mc -> Highlighter.lastOutlines() == 1 && Highlighter.lastBoxes() == 0), shown());
			clearNpcs();
			check("removed player is gone", context.computeOnClient(mc -> Highlighter.count() == 0), shown());

			// Sealed inside solid stone that the game never drew.
			context.runOnClient(mc -> mc.levelRenderer.allChanged());
			w.getClientWorld().waitForChunksRender();
			context.runOnClient(mc -> { mc.player.setYRot(-23); mc.player.setXRot(-18); });
			npc(2, 24.5, -41, 56.5);
			context.waitTicks(5);
			int sealed = magenta("sealed");
			check("far player sealed in stone: outline and box", sealed > 40 && context.computeOnClient(mc -> Highlighter.lastOutlines() == 1 && Highlighter.lastBoxes() == 1), sealed + " pixels, " + shown());
			clearNpcs();

			// Mannequins, near and too far for the game to draw.
			context.runOnClient(mc -> { mc.player.setYRot(180); mc.player.setXRot(0); });
			w.getServer().runCommand("summon minecraft:mannequin 0.5 -60 -10.5 {NoGravity:1b}");
			w.getServer().runCommand("summon minecraft:mannequin 3.5 -58 -70.5 {NoGravity:1b}");
			context.waitTicks(10);
			int mannequins = magenta("mannequins");
			check("near mannequin outlined, far one boxed", context.computeOnClient(mc -> Highlighter.count() == 2 && Highlighter.lastOutlines() == 1
					&& Highlighter.lastBoxes() == 1) && mannequins > 50, mannequins + " pixels, " + shown());
			context.runOnClient(mc -> settings().mannequins = false);
			context.waitTicks(3);
			check("mannequins can be left out", context.computeOnClient(mc -> Highlighter.count() == 0), shown());
			context.runOnClient(mc -> settings().mannequins = true);
			w.getServer().runCommand("execute at @a run kill @e[type=mannequin,distance=..30]");
			context.waitTicks(30);
			int far = magenta("far-box");
			check("box alone is visible", context.computeOnClient(mc -> Highlighter.lastOutlines() == 0 && Highlighter.lastBoxes() == 1) && far > 20, far + " pixels, " + shown());
			context.runOnClient(mc -> settings().mannequins = false);
			w.getServer().runCommand("kill @e[type=mannequin]");

			// A crowd: outlines up to the limit, boxes for the rest.
			for (int i = 0; i < 1000; i++) npc(100 + i, i % 40 * 1.5 - 30, -60, -8 - i / 40 * 2);
			context.runOnClient(mc -> { settings().resetColor(); settings().counter = true; });
			context.waitTicks(20);
			context.takeScreenshot("crowd");
			check("crowd of 1000: all marked", context.computeOnClient(mc -> Highlighter.count() == 1000 && Highlighter.lastBoxes() >= 700
					&& Highlighter.lastOutlines() <= 300), shown());
			clearNpcs();
			for (int i = 0; i < 7; i++) npc(5000 + i, i * 2.5 - 7.5, -60, -7 - i % 3 * 2);
			context.waitTicks(10);
			context.takeScreenshot("showcase");
			context.runOnClient(mc -> mc.setScreen(new HighlighterScreen(null)));
			context.waitTicks(5);
			context.takeScreenshot("settings-live");
			context.runOnClient(mc -> mc.setScreen(null));
			context.runOnClient(mc -> ToolbeltConfig.load());
			check("choices saved", settings().enabled && !settings().mannequins && settings().aurora, "reloaded");
		}
		System.out.println("[TEST] failures: " + failures);
		if (!failures.isEmpty()) throw new AssertionError("Failed: " + failures);
	}
}
