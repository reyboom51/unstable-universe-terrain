package dev.lumoth;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Lumoth implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("lumoth");

	public static String version() {
		return FabricLoader.getInstance().getModContainer("lumoth").orElseThrow().getMetadata().getVersion().getFriendlyString();
	}

	@Override
	public void onInitializeClient() {
		Config.load();
		ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath("lumoth", "theme"),
				FabricLoader.getInstance().getModContainer("lumoth").orElseThrow(), Component.literal("Lumoth Theme"), ResourcePackActivationType.DEFAULT_ENABLED);
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public Identifier getFabricId() {
				return Identifier.fromNamespaceAndPath("lumoth", "dark_windows");
			}

			@Override
			public void onResourceManagerReload(ResourceManager manager) {
				DarkWindows.apply(manager);
			}
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("lumoth", "info"), (g, tick) -> hud(g));
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
				Screens.getButtons(screen).add(new LumothButton(6, h - 22, 100, 16, Config.name + " Settings", () -> mc.setScreen(new SettingsScreen(screen))));
			} else if (screen.getClass() == TitleScreen.class) {
				Screens.getButtons(screen).add(new LumothButton(6, 6, 100, 16, Config.name + " Menu", () -> {
					LumothTitleScreen.vanilla = false;
					Config.titleScreen = true;
					Config.save();
					mc.setScreen(new LumothTitleScreen());
				}));
			}
		});
	}

	private static void hud(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (!Config.hud || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
		String fps = mc.getFps() + " FPS", at = mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
		int w = Math.max(mc.font.width(fps), mc.font.width(at)) + 10;
		g.fill(4, 4, 4 + w, 28, Config.night() ? 0x99100D14 : 0x990A2027);
		g.fill(4, 4, 5, 28, Config.theme.main);
		g.drawString(mc.font, fps, 9, 7, Config.theme.main, true);
		g.drawString(mc.font, at, 9, 17, 0xFFE9FFF8, true);
	}
}
