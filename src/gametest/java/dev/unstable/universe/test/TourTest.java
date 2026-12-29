package dev.unstable.universe.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestClientWorldContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.ClickType;

/** Plays the real game: makes an Unstable world, uses the menu, and visits every place, taking a picture of each. */
public class TourTest implements FabricClientGameTest {
	private static final List<String> failures = new ArrayList<>();

	private static void check(String what, boolean ok, Object got) {
		System.out.println("[TEST] " + (ok ? "PASS " : "FAIL ") + what + " (" + got + ")");
		if (!ok) failures.add(what);
	}

	private static String dimension(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.level.dimension().identifier().toString());
	}

	private static void click(ClientGameTestContext context, int slot) {
		context.runOnClient(mc -> mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, 0, ClickType.PICKUP, mc.player));
		context.waitTicks(15);
	}

	private static String title(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.screen instanceof ContainerScreen s ? s.getTitle().getString() : "no screen");
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.options.renderDistance().set(10));
		Properties p = new Properties();
		p.setProperty("level-type", "unstableuniverse:unstable");
		p.setProperty("level-seed", "12345");
		p.setProperty("max-tick-time", "-1");
		p.setProperty("view-distance", "10");
		p.setProperty("simulation-distance", "4");
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(p)) {
			// Joining times out if the spawn area still has to be generated, so do that first.
			server.runCommand("setworldspawn 0 100 0");
			server.runCommand("gamerule respawn_radius 0");
			server.runCommand("forceload add -48 -48 48 48");
			context.waitTicks(1200);
			try (TestServerConnection connection = server.connect()) {
				tour(context, server, connection.getClientWorld());
			}
		}
		if (!failures.isEmpty()) throw new AssertionError("Failed: " + failures);
	}

	private static void tour(ClientGameTestContext context, TestDedicatedServerContext server, TestClientWorldContext world) {
		for (String c : new String[] {"op Player0", "gamemode creative @a", "time set noon", "gamerule advance_time false", "gamerule advance_weather false"}) server.runCommand(c);
		context.waitTicks(20);

		// The menu: open it like a player, press its buttons.
		context.runOnClient(mc -> mc.player.connection.sendCommand("unstable"));
		context.waitTicks(20);
		check("menu opens", title(context).equals("Unstable Universe"), title(context));
		context.takeScreenshot("menu-1-home");
		click(context, 22);
		check("Far Lands page", title(context).equals("The Far Lands"), title(context));
		context.takeScreenshot("menu-2-farlands");
		click(context, 49);
		click(context, 32);
		context.takeScreenshot("menu-3-settings");
		click(context, 34); // death_roar
		String roar = context.computeOnClient(mc -> mc.player.containerMenu.getSlot(34).getItem().getHoverName().getString());
		check("setting toggles", roar.equals("death roar: on"), roar);
		String carried = context.computeOnClient(mc -> mc.player.containerMenu.getCarried().toString() + mc.player.getInventory().isEmpty());
		check("icons can't be taken", carried.endsWith("true") && carried.startsWith("0"), carried);
		click(context, 49);
		click(context, 30);
		click(context, 14); // Sky Harbor
		context.waitTicks(40);
		check("menu travel to Sky Harbor", dimension(context).equals("unstableuniverse:sky"), dimension(context));

		// Falling off the Sky brings you back down; flying up takes you there.
		server.runCommand("gamemode survival @a");
		server.runCommand("execute in unstableuniverse:sky run tp @a 60 -76 60");
		context.waitTicks(60);
		check("fell out of the Sky", dimension(context).equals("minecraft:overworld"), dimension(context));
		server.runCommand("execute in minecraft:overworld run tp @a 60 520 60");
		context.waitTicks(100);
		check("flew into the Sky", dimension(context).equals("unstableuniverse:sky"), dimension(context));
		boolean ground = context.computeOnClient(mc -> mc.player.onGround() && mc.player.isAlive());
		check("landed on an island", ground, context.computeOnClient(mc -> mc.player.position()));

		server.runCommand("gamemode spectator @a");
		context.runOnClient(mc -> mc.options.hideGui = true);
		String[] places = {
				"far_hive", "far_curtains", "far_prism", "far_overgrowth", "far_roots", "far_labyrinth", "far_shatter",
				"sky", "under_ash", "under_frost", "under_bloom", "under_geode", "under_ember", "under_silence"};
		for (String place : places) {
			server.runCommand("execute as @a at @s run unstable tp " + place);
			// Step back and up for a wider view.
			server.runCommand("execute as @a at @s run tp @s ~-30 ~35 ~-30 -45 25");
			shoot(context, world, place);
		}
		String[][] marks = {
				{"observatory", "-34 30 34 -135 15"}, {"threshold", "-85 35 45 -118 5"}, {"drowned_garden", "-14 -18 16 -138 20"},
				{"frostspire", "-55 40 45 -130 8"}, {"sky_harbor", "-10 35 60 -145 15"}, {"ember_keep", "-45 40 40 -130 25"}, {"last_city", "-105 75 20 -130 22"}};
		for (String[] m : marks) {
			server.runCommand("execute as @a at @s run unstable tp " + m[0]);
			String[] p = m[1].split(" ");
			server.runCommand("execute as @a at @s run tp @s ~" + p[0] + " ~" + p[1] + " ~" + p[2] + " " + p[3] + " " + p[4]);
			shoot(context, world, "mark-" + m[0]);
		}
	}

	private static void shoot(ClientGameTestContext context, TestClientWorldContext world, String name) {
		context.waitTicks(100);
		try {
			world.waitForChunksRender();
		} catch (AssertionError | RuntimeException slow) {
			System.out.println("[TEST] chunks still rendering at " + name);
		}
		System.out.println("[TEST] " + name + " " + dimension(context) + " " + context.computeOnClient(mc -> mc.player.position()));
		context.takeScreenshot(name);
	}
}
