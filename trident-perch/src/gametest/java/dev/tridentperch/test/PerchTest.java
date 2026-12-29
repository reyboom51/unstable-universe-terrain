package dev.tridentperch.test;

import dev.tridentperch.Perch;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Plays the real game: throws tridents at a wall and stands on them. The wall face is at z = 6. */
public class PerchTest implements FabricClientGameTest {
	private static final List<String> failures = new ArrayList<>();

	private static void check(String what, boolean ok, Object got) {
		System.out.println("[TEST] " + (ok ? "PASS " : "FAIL ") + what + " (" + got + ")");
		if (!ok) failures.add(what);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static List<ThrownTrident> tridents(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(ThrownTrident.class, new AABB(-50, -64, -50, 50, 100, 50));
	}

	private static double clientY(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.player.getY());
	}

	private static boolean standing(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.player.onGround() && mc.level.getEntitiesOfClass(ThrownTrident.class, mc.player.getBoundingBox().inflate(3))
				.stream().anyMatch(t -> Perch.isStandingOn(mc.player, t)));
	}

	private static void where(ClientGameTestContext context, String label) {
		System.out.println("[TEST] " + label + ": " + context.computeOnClient(mc -> mc.player.position() + " ground " + mc.player.onGround()
				+ " tridents " + mc.level.getEntitiesOfClass(ThrownTrident.class, mc.player.getBoundingBox().inflate(6)).stream()
				.map(t -> t.position() + " yaw " + t.getYRot() + " pitch " + t.getXRot()).toList()));
	}

	/** Holds right click like a player would. */
	private static void throwTrident(ClientGameTestContext context) {
		context.getInput().holdKeyFor(o -> o.keyUse, 20);
		context.waitTicks(25);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			world.getClientWorld().waitForChunksRender();
			for (String c : new String[] {"gamemode survival @a", "difficulty easy", "gamerule natural_health_regeneration false", "gamerule spawn_mobs false", "kill @e[type=!player]", "time set noon",
					"fill -8 -60 6 8 -40 8 stone", "fill -8 -51 -4 8 -51 -2 glass", "clear @a", "give @a trident", "tp @a 0.5 -50 -2.5 0 20"}) server.runCommand(c);
			context.waitTicks(40);

			// 1: throw for real, slightly downwards, and check it sticks out of the wall.
			throwTrident(context);
			double[] t = new double[4];
			server.runOnServer(s -> {
				check("one trident in the wall", tridents(s).size() == 1 && tridents(s).getFirst().isInGround(), tridents(s));
				ThrownTrident tr = tridents(s).getFirst();
				t[0] = tr.getX(); t[1] = tr.getY(); t[2] = tr.getZ(); t[3] = tr.getXRot();
			});
			context.takeScreenshot("1-thrown");

			// 2: fall 6 blocks onto the shaft.
			server.runCommand("tp @a " + t[0] + " " + (t[1] + 6) + " " + (t[2] - 0.8) + " 90 50");
			context.waitTicks(40);
			where(context, "landed");
			check("landed on the shaft from a fall", standing(context), clientY(context));
			server.runOnServer(s -> {
				check("server agrees", Math.abs(player(s).getY() - t[1]) < 1.5, player(s).getY());
				check("normal fall damage", player(s).getHealth() < 20 && player(s).getHealth() > 14, player(s).getHealth());
				check("trident not collected", tridents(s).size() == 1, tridents(s).size());
			});
			context.takeScreenshot("2-first-person");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(5);
			context.takeScreenshot("2-third-person");

			// 3: walk along it both ways, staying on the ground every tick.
			server.runCommand("tp @a " + t[0] + " " + (t[1] + 1.2) + " " + (t[2] - 1.5) + " 0 20");
			context.waitTicks(20);
			for (boolean toWall : new boolean[] {true, false}) {
				double z = context.computeOnClient(mc -> mc.player.getZ());
				int air = 0;
				for (int i = 0; i < 6; i++) {
					context.getInput().holdKeyFor(o -> toWall ? o.keyUp : o.keyDown, 1);
					if (!standing(context)) air++;
				}
				double moved = context.computeOnClient(mc -> mc.player.getZ()) - z;
				where(context, "walked");
				check(toWall ? "walked towards the wall" : "walked back out", Math.abs(moved) > 0.4 && air == 0, moved + " blocks, " + air + " ticks off it");
			}

			// 4: jump on the spot and land again.
			server.runCommand("tp @a " + t[0] + " " + (t[1] + 1.2) + " " + (t[2] - 0.8) + " 0 20");
			context.waitTicks(20);
			double before = clientY(context);
			context.getInput().holdKeyFor(o -> o.keyJump, 2);
			context.waitTicks(3);
			check("jumped", clientY(context) > before + 0.8, clientY(context) - before);
			context.waitTicks(20);
			check("landed again", standing(context) && Math.abs(clientY(context) - before) < 0.05, clientY(context) - before);

			// 5: sneaking stops at the end of the shaft and doesn't collect it.
			context.getInput().holdKey(o -> o.keyShift);
			context.getInput().holdKeyFor(o -> o.keyDown, 60);
			where(context, "sneaked to the end");
			check("sneaking stays on", standing(context), clientY(context));
			context.getInput().holdKeyFor(o -> o.keyLeft, 40);
			check("sneaking sideways stays on", standing(context), clientY(context));
			context.takeScreenshot("3-sneak-edge");
			context.waitTicks(10);
			context.getInput().releaseKey(o -> o.keyShift);
			context.waitTicks(10);
			where(context, "stopped sneaking");
			check("still on after sneaking ends", standing(context), clientY(context));
			server.runOnServer(s -> check("still not collected", tridents(s).size() == 1, tridents(s).size()));

			// 6: still there, and still solid, after more than vanilla's one minute limit.
			context.waitTicks(1300);
			check("still standing after 65 seconds", standing(context), clientY(context));

			// 7: walk off, then jump up through the shaft from below.
			context.getInput().holdKeyFor(o -> o.keyLeft, 15);
			context.waitTicks(40);
			check("walking off the side falls", clientY(context) < -59.9, clientY(context));
			server.runCommand("effect give @a instant_health 1 5");
			server.runCommand("setblock " + (int) Math.floor(t[0]) + " " + (int) Math.floor(t[1] - 2) + " 5 air");
			server.runCommand("setblock " + (int) Math.floor(t[0]) + " " + (int) Math.floor(t[1] - 1) + " 5 smooth_stone_slab");
			server.runCommand("tp @a " + t[0] + " " + (Math.floor(t[1] - 1) + 0.5) + " 5.5 0 0");
			context.waitTicks(10);
			where(context, "under the shaft");
			context.getInput().holdKeyFor(o -> o.keyJump, 2);
			context.waitTicks(25);
			where(context, "jumped from below");
			check("jumped up through it onto it", standing(context), clientY(context));

			// 8: sneaking beside it collects it.
			server.runCommand("tp @a " + (t[0] + 0.9) + " " + (t[1] - 1) + " " + (t[2] - 0.8));
			server.runCommand("fill " + (int) Math.floor(t[0] + 0.9) + " " + (int) Math.floor(t[1] - 2) + " 4 " + (int) Math.floor(t[0] + 0.9) + " " + (int) Math.floor(t[1] - 2) + " 5 glass");
			context.waitTicks(10);
			server.runOnServer(s -> check("not collected without sneaking", tridents(s).size() == 1, tridents(s).size()));
			context.getInput().holdKeyFor(o -> o.keyShift, 5);
			context.waitTicks(5);
			server.runOnServer(s -> check("sneaking beside it collects it", tridents(s).isEmpty() && !player(s).getInventory().getItem(0).isEmpty(), player(s).getInventory().getItem(0)));

			// 9: a trident straight down in the floor is a pole you can stand on; breaking the wall drops the player.
			server.runCommand("summon trident -4 -60 0 {inGround:1b,pickup:1b,Rotation:[0f,-90f]}");
			server.runCommand("setblock 5 -45 6 stone");
			context.waitTicks(5);
			server.runCommand("tp @a -4 -57 0");
			context.waitTicks(25);
			where(context, "pole");
			check("stands on an upright trident", standing(context) && clientY(context) > -58.6, clientY(context));
			context.takeScreenshot("4-pole");
			server.runCommand("tp @a 0.5 -50 -2.5 0 20");
			context.waitTicks(10);
			throwTrident(context);
			server.runOnServer(s -> {
				ThrownTrident tr = tridents(s).stream().filter(x -> x.getY() > -56).findFirst().orElseThrow();
				t[0] = tr.getX(); t[1] = tr.getY(); t[2] = tr.getZ();
			});
			server.runCommand("tp @a " + t[0] + " " + (t[1] + 1.2) + " " + (t[2] - 0.8));
			context.waitTicks(15);
			check("standing before the wall breaks", standing(context), clientY(context));
			server.runCommand("fill -8 -60 2 8 -40 8 air");
			context.waitTicks(40);
			check("breaking the wall drops you", clientY(context) < -58, clientY(context));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}

		// 10: a real server, which kicks players it thinks are flying.
		Properties properties = new Properties();
		properties.setProperty("allow-flight", "false");
		properties.setProperty("level-type", "minecraft\\:flat");
		properties.setProperty("spawn-protection", "0");
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties); var connection = server.connect()) {
			connection.getClientWorld().waitForChunksRender();
			server.runCommand("gamemode survival @a");
			server.runCommand("fill -8 -10 6 8 10 8 stone");
			server.runCommand("summon trident 0.5 0 5.95 {inGround:1b,pickup:1b,Rotation:[0f,-20f]}");
			server.runCommand("tp @a 0.5 2 4.6 0 0");
			context.waitTicks(200);
			where(context, "server");
			check("not kicked from a server while standing", context.computeOnClient(mc -> mc.player != null && mc.getConnection() != null) && standing(context), "ok");
		}
		System.out.println("[TEST] failures: " + failures);
		if (!failures.isEmpty()) throw new AssertionError("Failed: " + failures);
	}
}
