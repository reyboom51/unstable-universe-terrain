package dev.toolbelt;

import com.mojang.blaze3d.platform.InputConstants;
import dev.toolbelt.gui.HighlighterScreen;
import dev.toolbelt.gui.MenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class Toolbelt implements ClientModInitializer {
	public static final String MOD_ID = "toolbelt";
	public static final Logger LOGGER = LoggerFactory.getLogger("Toolbelt");

	public static final List<Module> MODULES = List.of(
			new Module("highlighter", () -> ToolbeltConfig.INSTANCE.highlighter.enabled,
					on -> ToolbeltConfig.INSTANCE.highlighter.enabled = on, () -> Highlighter.color(0), HighlighterScreen::new));

	public static KeyMapping menuKey;

	@Override
	public void onInitializeClient() {
		ToolbeltConfig.load();
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.toolbelt.menu",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT, category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menuKey.consumeClick()) {
				if (mc.screen == null) mc.setScreen(new MenuScreen());
			}
			Highlighter.tick(mc);
		});
		WorldRenderEvents.END_EXTRACTION.register(context -> Highlighter.markUndrawn());
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "highlighter_counter"), Highlighter::renderCounter);
	}
}
