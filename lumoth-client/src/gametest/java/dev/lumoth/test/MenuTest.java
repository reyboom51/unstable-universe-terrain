package dev.lumoth.test;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lumoth.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Clicks through the real game's menus. */
public class MenuTest implements FabricClientGameTest {
	private final List<String> failures = new ArrayList<>();

	private void check(String what, Object expected, Object actual) {
		boolean ok = String.valueOf(expected).equals(String.valueOf(actual));
		System.out.println("[TEST] " + (ok ? "PASS " : "FAIL ") + what + (ok ? "" : ": expected " + expected + " but got " + actual));
		if (!ok) failures.add(what);
	}

	private static void press(Minecraft mc, String label) {
		for (var c : List.copyOf(mc.screen.children())) {
			if (c instanceof AbstractButton b && b.getMessage().getString().replace("> ", "").startsWith(label)) {
				b.onPress(new KeyEvent(257, 0, 0));
				return;
			}
		}
		throw new AssertionError("no button " + label + " on " + mc.screen);
	}

	private void click(ClientGameTestContext ctx, String label) {
		ctx.runOnClient(mc -> press(mc, label));
		ctx.waitTicks(4);
	}

	private void at(ClientGameTestContext ctx, Class<?> screen) {
		ctx.runOnClient(mc -> check("on " + screen.getSimpleName(), screen, mc.screen == null ? null : mc.screen.getClass()));
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.waitTicks(3);
		ctx.takeScreenshot("0-title-opening");
		ctx.waitTicks(25);
		at(ctx, LumothTitleScreen.class);
		ctx.takeScreenshot("0-title");
		click(ctx, "Singleplayer");
		ctx.runOnClient(mc -> {
			System.out.println("[TEST] singleplayer opened " + mc.screen);
			check("left the title screen", false, mc.screen instanceof LumothTitleScreen);
			mc.setScreen(new TitleScreen());
		});
		at(ctx, LumothTitleScreen.class);
		click(ctx, "Options");
		at(ctx, OptionsScreen.class);
		ctx.waitTicks(10);
		ctx.takeScreenshot("0-options");
		ctx.runOnClient(mc -> mc.screen.onClose());
		at(ctx, LumothTitleScreen.class);
		click(ctx, "Vanilla Menu");
		at(ctx, TitleScreen.class);
		ctx.takeScreenshot("0-vanilla");
		click(ctx, "Lumoth Menu");
		at(ctx, LumothTitleScreen.class);

		// The player's own pictures: two real ones, one fake, and a badge.
		ctx.runOnClient(mc -> {
			try {
				for (int i = 0; i < 2; i++) try (NativeImage img = new NativeImage(600, i == 0 ? 1400 : 300, true)) {
					for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < 600; x++)
						if (Math.hypot((x - 300) / 300.0, (y - img.getHeight() / 2.0) / (img.getHeight() / 2.0)) < 1) img.setPixel(x, y, 0xFF000000 | (i == 0 ? 0x4488FF : 0xFF5577) ^ (x / 60 + y / 60) % 2 * 0x303030);
					img.writeToFile(Pictures.FOLDER.resolve(i + ".png"));
					if (i == 0) img.writeToFile(Config.DIR.resolve("badge.png"));
				}
				try (NativeImage img = new NativeImage(960, 540, false)) {
					for (int y = 0; y < 540; y++) for (int x = 0; x < 960; x++) img.setPixel(x, y, 0xFF000000 | (x * 255 / 960) << 16 | (y * 255 / 540) << 8 | ((x / 60 + y / 60) % 2 == 0 ? 0xC0 : 0x60));
					img.writeToFile(Pictures.MENUS.resolve("wide.png"));
					img.writeToFile(Pictures.INVENTORY.resolve("wide.png"));
					img.writeToFile(Pictures.SKY.resolve("wide.png"));
					img.writeToFile(Config.DIR.resolve("background.png"));
				}
				Files.writeString(Pictures.FOLDER.resolve("fake.png"), "not a png");
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		});
		click(ctx, "Lumoth Settings");
		at(ctx, SettingsScreen.class);
		click(ctx, "Pictures");
		click(ctx, "Reload pictures");
		ctx.waitTicks(10);
		ctx.takeScreenshot("0-settings-pictures");
		click(ctx, "Menu");
		click(ctx, "Colors");
		ctx.waitTicks(10);
		ctx.runOnClient(mc -> {
			check("two pictures loaded", 2, Pictures.list.size());
			check("inventory picture loaded", 1, Pictures.inventory.size());
			check("menu picture loaded", 1, Pictures.menus.size());
			check("fake picture reported", 1, Pictures.failed);
			check("badge loaded", true, Pictures.badge != null);
			check("big picture shrunk", 1000, Pictures.list.getFirst().height());
			for (var c : mc.screen.children()) if (c instanceof EditBox e) e.setValue("Midnight");
		});
		ctx.takeScreenshot("0-settings");
		click(ctx, "Done");
		at(ctx, LumothTitleScreen.class);
		ctx.runOnClient(mc -> {
			Config.name = "x";
			Config.load();
			check("name saved", "Midnight", Config.name);
			check("sky style kept", Config.SkyStyle.NIGHT, Config.sky);
			check("colors saved", Config.Theme.LANTERN, Config.theme);
		});
		ctx.takeScreenshot("0-custom");
		ctx.runOnClient(mc -> {
			Config.pictures = true;
			Pictures.list = List.of();
			Pictures.badge = null;
			Pictures.background = null;
			Config.theme = Config.Theme.NIGHT;
			Config.setName("Lumoth");
			mc.setScreen(new TitleScreen());
		});
		ctx.waitTicks(4);
		ctx.takeScreenshot("0-night");

		try (var world = ctx.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();
			world.getServer().runCommand("give @a diamond_sword");
			world.getServer().runCommand("xp set @a 5 levels");
			world.getServer().runCommand("xp set @a 9 points");
			ctx.waitTicks(20);
			ctx.takeScreenshot("0-world");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("tp @a 0 -50 0 45 -25");
			ctx.waitTicks(10);
			ctx.takeScreenshot("0-sky-night");
			ctx.runOnClient(mc -> mc.setScreen(new SettingsScreen(null)));
			click(ctx, "Game");
			ctx.waitTicks(10);
			ctx.takeScreenshot("0-settings-game");
			click(ctx, "Sky");
			ctx.runOnClient(mc -> {
				check("sky with pictures picked", Config.SkyStyle.PICTURES, Config.sky);
				mc.setScreen(null);
			});
			world.getServer().runCommand("tp @a 0 -50 0 180 -20");
			ctx.waitTicks(10);
			ctx.takeScreenshot("0-sky-pictures");
			ctx.runOnClient(mc -> mc.setScreen(new SettingsScreen(null)));
			click(ctx, "Game");
			click(ctx, "Sky");
			ctx.runOnClient(mc -> mc.setScreen(null));
			ctx.waitTicks(5);
			ctx.takeScreenshot("0-sky-off");
			ctx.runOnClient(mc -> {
				check("normal sky picked", Config.SkyStyle.OFF, Config.sky);
				Config.sky = Config.SkyStyle.NIGHT;
				Sky.refresh();
				mc.player.getInventory().setSelectedSlot(7);
			});
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.setScreen(new PauseScreen(true)));
			ctx.waitTicks(4);
			ctx.takeScreenshot("0-pause");
			click(ctx, "Lumoth Settings");
			at(ctx, SettingsScreen.class);
			click(ctx, "Done");
			at(ctx, PauseScreen.class);
			ctx.runOnClient(mc -> mc.setScreen(new InventoryScreen(mc.player)));
			ctx.waitTicks(4);
			ctx.takeScreenshot("0-inventory");
			ctx.runOnClient(mc -> mc.setScreen(new ContainerScreen(ChestMenu.sixRows(1, mc.player.getInventory()), mc.player.getInventory(), Component.literal("Large Chest"))));
			ctx.waitTicks(4);
			ctx.takeScreenshot("0-chest");
			world.getServer().runCommand("gamemode creative @a");
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.level.enabledFeatures(), false)));
			ctx.waitTicks(4);
			at(ctx, CreativeModeInventoryScreen.class);
			ctx.takeScreenshot("0-creative");
			world.getServer().runCommand("gamemode survival @a");
			ctx.waitTicks(5);
			// Same window with no picture, and with dark windows switched off.
			ctx.runOnClient(mc -> {
				Pictures.inventory = List.of();
				mc.setScreen(new InventoryScreen(mc.player));
			});
			ctx.waitTicks(4);
			ctx.takeScreenshot("0-inventory-plain");
			ctx.runOnClient(mc -> mc.setScreen(new SettingsScreen(null)));
			click(ctx, "Game");
			click(ctx, "Dark windows");
			ctx.runOnClient(mc -> mc.setScreen(new InventoryScreen(mc.player)));
			ctx.waitTicks(4);
			ctx.takeScreenshot("0-inventory-off");
			ctx.runOnClient(mc -> mc.setScreen(new SettingsScreen(null)));
			click(ctx, "Game");
			click(ctx, "Dark windows");
			ctx.runOnClient(mc -> mc.setScreen(new ChatScreen("", false)));
			ctx.waitTicks(4);
			ctx.takeScreenshot("0-chat");
			ctx.runOnClient(mc -> mc.setScreen(null));
			ctx.runOnClient(mc -> check("null screen in a world stays in the game", "null", mc.screen));
		}
		ctx.waitTicks(5);
		at(ctx, LumothTitleScreen.class);
		click(ctx, "Singleplayer");
		ctx.waitTicks(20);
		ctx.takeScreenshot("0-worlds");
		ctx.runOnClient(mc -> mc.screen.onClose());
		at(ctx, LumothTitleScreen.class);
		if (!failures.isEmpty()) throw new AssertionError("Failed: " + failures);
		System.out.println("[TEST] all passed");
	}
}
