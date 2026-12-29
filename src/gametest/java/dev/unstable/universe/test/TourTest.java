package dev.unstable.universe.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.ClickType;

import dev.unstable.universe.UnstableUniverse;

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
		p.setProperty("max-tick-time", "-1");
		p.setProperty("view-distance", "10");
		p.setProperty("simulation-distance", "4");
		try (TestDedicatedServerContext server = context.worldBuilder().adjustSettings(ui -> {
			var preset = ui.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET)
					.getOrThrow(ResourceKey.create(Registries.WORLD_PRESET, UnstableUniverse.id("unstable")));
			ui.setWorldType(new WorldCreationUiState.WorldTypeEntry(preset));
			ui.setSeed("12345");
			ui.setGenerateStructures(true);
		}).createServer(p)) {
			// Joining times out if the spawn area still has to be generated, so do that first.
			server.runCommand("setworldspawn 0 100 0");
			server.runCommand("gamerule respawn_radius 0");
			server.runCommand("forceload add -48 -48 48 48");
			context.waitTicks(1200);
			try (TestServerConnection connection = server.connect()) {
				tour(context, server);
			}
		}
		if (!failures.isEmpty()) throw new AssertionError("Failed: " + failures);
	}

	private static void tour(ClientGameTestContext context, TestDedicatedServerContext server) {
		for (String c : new String[] {"op Player0", "gamemode creative @a", "time set noon", "gamerule advance_time false", "gamerule advance_weather false"}) server.runCommand(c);
		context.waitTicks(20);

		int part = Integer.getInteger("tour.part", 0);
		if (part == 0) menu(context, server);

		server.runCommand("gamemode spectator @a");
		context.runOnClient(mc -> mc.options.hideGui = true);
		// {place, where to stand and look from}. The work is split over several machines in CI.
		String far = "-30 35 -30 -45 25", under = "-16 14 -16 -45 25";
		if (part == 3) rules(context, server);
		String[][][] parts = {
				{{"sky", far}, {"far_hive", far}, {"far_curtains", far}, {"far_prism", far}, {"observatory", "-34 30 34 -135 15"}},
				{{"far_overgrowth", far}, {"far_roots", "-60 75 -60 -45 30"}, {"far_labyrinth", "-30 60 -30 -45 40"}, {"far_shatter", far}, {"last_city", "-60 55 0 -148 25"}},
				{{"under_ash", under}, {"under_frost", under}, {"under_bloom", under}, {"under_geode", under}, {"under_ember", under}, {"under_silence", under}},
				{{"threshold", "-85 35 45 -118 5"}, {"drowned_garden", "-14 -18 16 -138 20"}, {"frostspire", "-55 40 45 -130 8"},
						{"sky_harbor", "-10 35 60 -145 15"}, {"ember_keep", "-38 45 30 -130 30"}}};
		for (String[] place : parts[part]) {
			server.runCommand("execute in minecraft:overworld run tp @a 0 300 0");
			server.runCommand("execute as @a at @s run unstable tp " + place[0]);
			context.waitTicks(5);
			boolean arrived = context.computeOnClient(mc -> !(mc.player.getBlockX() == 0 && mc.player.getBlockZ() == 0
					&& mc.level.dimension().identifier().getPath().equals("overworld")));
			check("travel to " + place[0], arrived, dimension(context));
			String[] v = place[1].split(" ");
			server.runCommand("execute as @a at @s run tp @s ~" + v[0] + " ~" + v[1] + " ~" + v[2] + " " + v[3] + " " + v[4]);
			context.waitTicks(600);
			System.out.println("[TEST] " + place[0] + " " + dimension(context) + " " + context.computeOnClient(mc -> mc.player.position()));
			context.takeScreenshot(place[0]);
		}
	}

	private static void rules(ClientGameTestContext context, TestDedicatedServerContext server) {
		for (String c : new String[] {"tp @a 0 200 0", "summon happy_ghast 0 200 0 {NoAI:1b,equipment:{body:{id:\"minecraft:white_harness\"}}}",
				"ride Player0 mount @e[type=happy_ghast,limit=1]", "effect give @e[type=happy_ghast] speed 60 0", "unstable set ghast_boost 1", "unstable set chat_radius 64"}) server.runCommand(c);
		context.waitTicks(50);
		double boost = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getVehicle() instanceof HappyGhast g
				? g.getAttributeValue(Attributes.FLYING_SPEED) / g.getAttributeBaseValue(Attributes.FLYING_SPEED) : -1.0);
		check("ghast boost", Math.abs(boost - 1.75) < 0.01, boost);
		server.runCommand("unstable set ghast_boost 0");
		context.waitTicks(50);
		boost = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getVehicle() instanceof HappyGhast g
				? g.getAttributeValue(Attributes.FLYING_SPEED) / g.getAttributeBaseValue(Attributes.FLYING_SPEED) : -1.0);
		check("ghast boost switches off", Math.abs(boost - 1) < 0.01, boost);
		context.runOnClient(mc -> mc.player.connection.sendChat("local chat works"));
		context.waitTicks(20);
		server.runCommand("ride Player0 dismount");
		server.runCommand("kill @e[type=happy_ghast]");
		server.runCommand("gamemode spectator @a");
	}

	private static void menu(ClientGameTestContext context, TestDedicatedServerContext server) {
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
		click(context, 25); // death_roar
		String roar = context.computeOnClient(mc -> mc.player.containerMenu.getSlot(25).getItem().getHoverName().getString());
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
	}
}
