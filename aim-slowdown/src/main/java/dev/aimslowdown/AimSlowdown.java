package dev.aimslowdown;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class AimSlowdown implements ClientModInitializer {
	public static final String MOD_ID = "aimslowdown";
	public static final Logger LOGGER = LoggerFactory.getLogger("Aim Slowdown");

	/** Degrees of camera movement per unit passed to Entity.turn. */
	private static final double DEGREES = 0.15;
	/** Movement is checked in pieces of this many degrees, so a fast flick can't skip over a target between frames. */
	private static final double STEP = 0.5;
	private static final int MAX_STEPS = 128;

	/** An entity's hitbox where it is drawn this frame, and the mouse speed while on it (1 = normal). */
	private record Target(AABB box, double speed) {}

	@Override
	public void onInitializeClient() {
		AimConfig.load();
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID));
		KeyMapping settings = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aimslowdown.settings",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, category));
		KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aimslowdown.toggle",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (settings.consumeClick()) {
				if (mc.screen == null) mc.setScreen(new SettingsScreen(null));
			}
			while (toggle.consumeClick()) {
				AimConfig c = AimConfig.INSTANCE;
				c.enabled = !c.enabled;
				AimConfig.save();
				if (mc.player != null) mc.player.displayClientMessage(
						Component.translatable("aimslowdown.enabled", CommonComponents.optionStatus(c.enabled)), true);
			}
		});
	}

	/** Shrinks the part of this frame's mouse movement that happens on a chosen entity. Never adds movement or changes direction. */
	public static double[] slow(LocalPlayer player, double dx, double dy) {
		double[] full = {dx, dy};
		if (!AimConfig.INSTANCE.enabled || dx == 0 && dy == 0) return full;
		Minecraft mc = Minecraft.getInstance();
		if (mc.getCameraEntity() != player) return full;

		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		Vec3 eye = player.getEyePosition(partial);
		double range = AimConfig.INSTANCE.range;
		List<Target> targets = targets(player, eye, range, partial);
		if (targets.isEmpty()) return full;

		int steps = Mth.clamp(Mth.ceil(Math.hypot(dx, dy) * DEGREES / STEP), 1, MAX_STEPS);
		double stepX = dx / steps, stepY = dy / steps;
		double movedX = 0, movedY = 0;
		for (int i = 0; i < steps; i++) {
			float pitch = (float) Mth.clamp(player.getXRot() + movedY * DEGREES, -90, 90);
			float yaw = (float) (player.getYRot() + movedX * DEGREES);
			double speed = speedAt(player, eye, eye.add(Vec3.directionFromRotation(pitch, yaw).scale(range)), targets);
			movedX += stepX * speed;
			movedY += stepY * speed;
		}
		return new double[] {movedX, movedY};
	}

	private static List<Target> targets(LocalPlayer player, Vec3 eye, double range, float partial) {
		List<Target> targets = new ArrayList<>();
		// The dragon is skipped because its body parts, which have the real hitboxes, are listed separately.
		for (Entity e : player.level().getEntities(player, new AABB(eye, eye).inflate(range + 2), e -> e.isAlive() && !e.isSpectator()
				&& !(e instanceof EnderDragon) && !e.isInvisibleTo(player) && e.getRootVehicle() != player.getRootVehicle())) {
			double speed = AimConfig.INSTANCE.speed(e.getType());
			if (speed >= 1) continue;
			AABB box = e.getBoundingBox().move(e.getPosition(partial).subtract(e.position())).inflate(e.getPickRadius());
			targets.add(new Target(box, speed));
		}
		return targets;
	}

	/** Mouse speed when looking from eye to end: that of the nearest target hit, unless a block is in the way. */
	private static double speedAt(LocalPlayer player, Vec3 eye, Vec3 end, List<Target> targets) {
		Target nearest = null;
		Vec3 hit = null;
		double best = Double.MAX_VALUE;
		for (Target t : targets) {
			Vec3 at = t.box.contains(eye) ? eye : t.box.clip(eye, end).orElse(null);
			if (at != null && at.distanceToSqr(eye) < best) {
				best = at.distanceToSqr(eye);
				nearest = t;
				hit = at;
			}
		}
		if (nearest == null) return 1;
		boolean blocked = player.level().clip(new ClipContext(eye, hit, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
				.getType() != HitResult.Type.MISS;
		return blocked ? 1 : nearest.speed;
	}
}
