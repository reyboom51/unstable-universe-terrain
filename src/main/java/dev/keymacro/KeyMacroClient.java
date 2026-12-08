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

import java.util.ArrayList;
import java.util.List;

public class KeyMacroClient implements ClientModInitializer {
	public static final String MOD_ID = "keymacro";
	public static final Logger LOGGER = LoggerFactory.getLogger("Key Macro");

	private static KeyMapping triggerKey;
	private static KeyMapping settingsKey;
	private static KeyMapping lungeKey;
	/** Remembers a quick tap for a few ticks so an early press still fires. */
	private static int lungeBuffer = 0;

	/** The run in progress: steps left to do, and ticks to wait before the next one. */
	private static List<String> running = null;
	private static int next = 0;
	private static int wait = 0;

	@Override
	public void onInitializeClient() {
		KeyMacroConfig.load();
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "keymacro"));
		triggerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.keymacro.trigger",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, category));
		lungeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.keymacro.lunge",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, category));
		settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.keymacro.settings",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

		// Runs right after vanilla has handled this tick's own key presses.
		ClientTickEvents.END_CLIENT_TICK.register(KeyMacroClient::onTick);
	}

	private static void onTick(Minecraft mc) {
		while (settingsKey.consumeClick()) {
			if (mc.screen == null) mc.setScreen(new KeyMacroScreen(null));
		}

		while (lungeKey.consumeClick()) lungeBuffer = 3;
		if (mc.player != null && (lungeKey.isDown() || lungeBuffer > 0)) {
			// Hold the key to keep lunging every time the attack bar is full.
			if (AutoLunge.tryLunge(mc)) lungeBuffer = 0;
			else if (lungeBuffer > 0) lungeBuffer--;
		} else {
			lungeBuffer = 0;
		}

		if (mc.player == null) {
			running = null;
		} else if (running != null) {
			if (wait > 0) wait--;
			if (wait == 0) runSteps(mc);
		}

		while (triggerKey.consumeClick()) {
			if (running == null && mc.player != null && mc.screen == null && mc.getOverlay() == null) {
				running = new ArrayList<>(KeyMacroConfig.INSTANCE.steps);
				next = 0;
				wait = 0;
				runSteps(mc);
			}
		}
	}

	/** Does steps until it has to wait (delay > 0) or the list is done. */
	private static void runSteps(Minecraft mc) {
		while (running != null && wait == 0) {
			if (next >= running.size()) {
				running = null;
				return;
			}
			doStep(mc, running.get(next++));
			if (next >= running.size()) {
				running = null;
				return;
			}
			wait = KeyMacroConfig.INSTANCE.delayTicks;
		}
	}

	private static void doStep(Minecraft mc, String step) {
		if (mc.player == null || mc.screen != null) return;
		MinecraftInvoker invoker = (MinecraftInvoker) mc;
		int slot = KeyMacroConfig.slotOf(step);
		if (slot >= 0) {
			// Select the hotbar slot directly, no matter what keys the hotbar is bound to.
			mc.player.getInventory().setSelectedSlot(slot);
		} else if ("attack".equals(step)) {
			invoker.keymacro$startAttack();
		} else if ("use".equals(step)) {
			invoker.keymacro$startUseItem();
		} else {
			InputConstants.Key key = KeyMacroConfig.key(step);
			if (key == InputConstants.UNKNOWN) return;
			KeyMapping.click(key);
			invoker.keymacro$handleKeybinds();
		}
	}
}
