package dev.unstable.universe.people;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.entity.decoration.Mannequin;

/** The game tells clients that a mannequin swings its arm but never plays it. This does. */
public final class BotClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_WORLD_TICK.register(level -> {
			for (var entity : level.entitiesForRendering()) if (entity instanceof Mannequin m) m.updateSwingTime();
		});
	}
}
