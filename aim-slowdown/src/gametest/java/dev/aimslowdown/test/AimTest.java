package dev.aimslowdown.test;

import dev.aimslowdown.AimConfig;
import dev.aimslowdown.EntityScreen;
import dev.aimslowdown.SettingsScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Plays the real game: moves the real mouse input on and off entities and measures how far the camera turned. */
public class AimTest implements FabricClientGameTest {
	private static final List<String> failures = new ArrayList<>();
	private ClientGameTestContext context;
	private TestSingleplayerContext world;

	private static void check(String what, boolean ok, Object got) {
		System.out.println("[TEST] " + (ok ? "PASS " : "FAIL ") + what + " (" + got + ")");
		if (!ok) failures.add(what);
	}

	private void cmd(String command) {
		world.getServer().runCommand(command);
	}

	private void look(float yaw, float pitch) {
		context.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
	}

	/** Moves the mouse right and returns the degrees the camera turned. 0.15 degrees per pixel at default sensitivity. */
	private double move(double pixels) {
		float before = context.computeOnClient(mc -> mc.player.getYRot());
		context.getInput().moveCursor(pixels, 0);
		context.waitTicks(1);
		return context.computeOnClient(mc -> mc.player.getYRot()) - before;
	}

	private static boolean near(double a, double b) {
		return Math.abs(a - b) < 0.01;
	}

	private void summon(String type) {
		cmd("kill @e[type=!player]");
		context.waitTicks(2);
		// With NoAI the dragon never moves its body parts (the real hitboxes) into place.
		String ai = type.equals("minecraft:ender_dragon") ? "" : "NoAI:1b,";
		cmd("summon " + type + " 0.5 -58 8.5 {" + ai + "NoGravity:1b,Silent:1b,PersistenceRequired:1b}");
		context.waitTicks(4);
	}

	/** Looks at the middle of the nearest hitbox. False if the client has no such entity. */
	private boolean aim() {
		return aim("minecraft:cow");
	}

	private boolean aim(String type) {
		return context.computeOnClient(mc -> {
			Vec3 eye = mc.player.getEyePosition();
			Entity target = null;
			for (Entity e : mc.level.getEntities(mc.player, new AABB(eye, eye).inflate(24), e -> !(e instanceof EnderDragon) && AimConfig.id(e.getType()).equals(type)))
				if (target == null || e.distanceToSqr(eye) < target.distanceToSqr(eye)) target = e;
			if (target == null) return false;
			Vec3 d = target.getBoundingBox().getCenter().subtract(eye);
			mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
			mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
			return true;
		});
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		context = ctx;
		try (TestSingleplayerContext w = context.worldBuilder().create()) {
			world = w;
			w.getClientWorld().waitForChunksRender();
			for (String c : new String[] {"gamemode creative @a", "difficulty normal", "gamerule spawn_mobs false", "gamerule mob_drops false", "time set noon", "tp @a 0.5 -60 0.5 0 0"}) cmd(c);
			context.waitTicks(20);
			AimConfig cfg = AimConfig.INSTANCE;
			check("defaults", cfg.enabled && cfg.slowdown == 40, cfg.slowdown);

			// Basics on a cow.
			cmd("kill @e[type=!player]");
			context.waitTicks(5);
			look(0, 0);
			move(4); // The game ignores the very first mouse movement.
			look(0, 0);
			double normal = move(4);
			check("nothing there: normal speed", near(normal, 0.6), normal);
			summon("cow");
			aim();
			double slow = move(4);
			check("on a cow: 40% slower", near(slow, normal * 0.6), slow);
			context.takeScreenshot("cow");
			look(60, 0);
			check("off the cow: normal at once", near(move(4), normal), "same frame");
			aim();
			cmd("tp @e[type=cow] 9 -58 8.5");
			context.waitTicks(5);
			double left = move(4);
			check("cow moved away: normal", near(left, normal), left);

			// A flick straight across the cow in one frame is slowed only for the part on the cow.
			summon("cow");
			look(-45, 0);
			aim();
			float pitch = context.computeOnClient(mc -> mc.player.getXRot());
			look(-45, pitch);
			double flick = move(600);
			check("one-frame flick still slows on the cow", flick < 89 && flick > 75, flick + " of 90");

			// Walls.
			aim();
			cmd("fill -3 -60 4 3 -54 4 stone");
			context.waitTicks(5);
			double wall = move(4);
			check("behind a wall: normal", near(wall, normal), wall);
			cmd("fill -3 -60 4 3 -54 4 air");
			context.waitTicks(5);

			// Settings.
			context.runOnClient(mc -> { cfg.customSlowdown.put("minecraft:cow", 80); cfg.changed(); });
			aim();
			double custom = move(4);
			check("cow set to 80%", near(custom, normal * 0.2), custom);
			context.runOnClient(mc -> { cfg.entities.put("minecraft:cow", false); cfg.changed(); });
			aim();
			double off = move(4);
			check("cow switched off: normal", near(off, normal), off);
			context.runOnClient(mc -> { cfg.entities.clear(); cfg.customSlowdown.clear(); cfg.range = 5; cfg.changed(); });
			aim();
			double far = move(4);
			check("out of range: normal", near(far, normal), far);
			context.runOnClient(mc -> cfg.range = 24);
			context.getInput().pressKey(GLFW.GLFW_KEY_I);
			context.waitTicks(2);
			aim();
			double disabled = move(4);
			check("I key turns it off", !cfg.enabled && near(disabled, normal), disabled);
			context.getInput().pressKey(GLFW.GLFW_KEY_I);
			context.waitTicks(2);

			// Every mob in the game, plus the ones that aren't counted as mobs.
			int tested = 0;
			List<String> bad = new ArrayList<>();
			for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
				String id = AimConfig.id(type);
				if (type.getCategory() == MobCategory.MISC && !List.of("minecraft:villager", "minecraft:iron_golem", "minecraft:snow_golem",
						"minecraft:copper_golem", "minecraft:armor_stand", "minecraft:end_crystal", "minecraft:mannequin", "minecraft:oak_boat",
						"minecraft:minecart").contains(id)) continue;
				summon(id);
				if (!aim(id)) { bad.add(id + " missing"); continue; }
				double turned = move(2);
				tested++;
				if (!near(turned, normal * 0.3)) bad.add(id + " " + turned);
			}
			check("every mob slows the mouse", bad.isEmpty() && tested > 70, tested + " tested, wrong: " + bad);

			// Screens.
			cmd("kill @e[type=!player]");
			context.getInput().pressKey(GLFW.GLFW_KEY_O);
			context.waitForScreen(SettingsScreen.class);
			context.takeScreenshot("settings");
			context.clickScreenButton("aimslowdown.entities");
			context.waitForScreen(EntityScreen.class);
			context.takeScreenshot("entities");
			context.clickScreenButton("aimslowdown.monsters");
			context.waitTicks(2);
			context.takeScreenshot("monsters-only");
			check("monsters only", cfg.isOn(EntityType.ENDERMAN) && cfg.isOn(EntityType.BLAZE) && !cfg.isOn(EntityType.COW), "ok");
			context.clickScreenButton("gui.done");
			context.waitForScreen(SettingsScreen.class);
			context.clickScreenButton("gui.done");
			context.waitTicks(2);
			context.runOnClient(mc -> AimConfig.load());
			check("choices saved to disk", !AimConfig.INSTANCE.isOn(EntityType.COW) && AimConfig.INSTANCE.isOn(EntityType.BLAZE), "reloaded");
		}
		System.out.println("[TEST] failures: " + failures);
		if (!failures.isEmpty()) throw new AssertionError("Failed: " + failures);
	}
}
