package dev.lumoth;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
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

	private static void pack(String folder, String title, ResourcePackActivationType type) {
		var mod = FabricLoader.getInstance().getModContainer("lumoth").orElseThrow();
		if (mod.findPath("resourcepacks/" + folder).isPresent())
			ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath("lumoth", folder), mod, Component.literal(Config.DEFAULT_NAME + " " + title), type);
	}

	@Override
	public void onInitializeClient() {
		Config.load();
		ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath("lumoth", "theme"),
				FabricLoader.getInstance().getModContainer("lumoth").orElseThrow(), Component.literal(Config.DEFAULT_NAME + " Theme"), ResourcePackActivationType.DEFAULT_ENABLED);
		// Optional packs, only present in copies of the mod that include them.
		pack("totem", "Totem", ResourcePackActivationType.DEFAULT_ENABLED);
		pack("totem_small", "Totem Small", ResourcePackActivationType.NORMAL);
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
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("lumoth", "info"), (g, tick) -> {
			Hud.render(g);
			TotemPop.render(g);
		});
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
}
