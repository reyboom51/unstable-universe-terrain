package dev.snapshotrewind.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.snapshotrewind.ActionPayload;
import dev.snapshotrewind.SnapshotRewind;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class SnapshotRewindClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(SnapshotRewind.id("main"));
	public static final KeyMapping SAVE = key("save", GLFW.GLFW_KEY_J);
	public static final KeyMapping REWIND = key("rewind", GLFW.GLFW_KEY_K);
	public static final KeyMapping AUTO = key("auto", GLFW.GLFW_KEY_M);

	private static KeyMapping key(String name, int key) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.snapshotrewind." + name, InputConstants.Type.KEYSYM, key, CATEGORY));
	}

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (SAVE.consumeClick()) send(mc, ActionPayload.Action.SAVE);
			while (REWIND.consumeClick()) send(mc, ActionPayload.Action.REWIND);
			while (AUTO.consumeClick()) send(mc, ActionPayload.Action.TOGGLE_AUTO);
		});
		// Normal key presses don't reach the game while the death screen is open.
		ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
			if (screen instanceof DeathScreen) {
				ScreenKeyboardEvents.afterKeyPress(screen).register((s, event) -> {
					if (REWIND.matches(event)) send(mc, ActionPayload.Action.REWIND);
				});
			}
		});
	}

	private static void send(Minecraft mc, ActionPayload.Action action) {
		if (mc.player == null) return;
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) ClientPlayNetworking.send(new ActionPayload(action));
		else mc.player.displayClientMessage(Component.translatable("snapshotrewind.missing"), true);
	}
}
