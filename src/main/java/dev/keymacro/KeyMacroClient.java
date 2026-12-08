package dev.keymacro;

import com.mojang.blaze3d.platform.InputConstants;
import dev.keymacro.mixin.MinecraftInvoker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KeyMacroClient implements ClientModInitializer {
	public static final String MOD_ID = "keymacro";
	public static final Logger LOGGER = LoggerFactory.getLogger("Key Macro");

	private static KeyMapping triggerKey;
	private static KeyMapping settingsKey;

	@Override
	public void onInitializeClient() {
		KeyMacroConfig.load();
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "keymacro"));
		triggerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.keymacro.trigger",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, category));
		settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.keymacro.settings",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

		// Runs right after vanilla has handled this tick's own key presses.
		ClientTickEvents.END_CLIENT_TICK.register(KeyMacroClient::onTick);
	}

	private static void onTick(Minecraft mc) {
		while (settingsKey.consumeClick()) {
			if (mc.screen == null) mc.setScreen(new KeyMacroScreen(null));
		}
		while (triggerKey.consumeClick()) {
			runMacro(mc);
		}
	}

	/**
	 * Presses the first key, lets vanilla act on it, then presses the second key and lets
	 * vanilla act on that, all inside the same client tick, so the order is always first then second.
	 */
	private static void runMacro(Minecraft mc) {
		if (mc.player == null || mc.screen != null || mc.getOverlay() != null) return;
		press(mc, KeyMacroConfig.key(KeyMacroConfig.INSTANCE.firstKey));
		press(mc, KeyMacroConfig.key(KeyMacroConfig.INSTANCE.secondKey));
	}

	private static void press(Minecraft mc, InputConstants.Key key) {
		if (key == InputConstants.UNKNOWN || mc.player == null || mc.screen != null) return;
		KeyMapping.click(key);
		((MinecraftInvoker) mc).keymacro$handleKeybinds();
	}
}
