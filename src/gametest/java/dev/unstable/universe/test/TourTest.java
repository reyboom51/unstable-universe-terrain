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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import dev.unstable.universe.UnstableUniverse;
import dev.unstable.universe.people.Bot;
import dev.unstable.universe.people.Director;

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
		if (part == 4) spawn(context, server);
		if (part == 5) people(context, server);
		if (part == 6) {
			server.runCommand("effect give @a regeneration infinite 4 true");
			server.runCommand("gamemode survival @a");
			context.waitTicks(1200); // bandits leave new arrivals alone for a minute
			listed(context, server);
			server.runCommand("gamemode survival @a");
			pay(context, server);
			follow(context, server);
			server.runCommand("gamemode spectator @a");
		}
		String[][][] parts = {
				{{"sky", far}, {"far_hive", far}, {"far_curtains", far}, {"far_prism", far}, {"observatory", "-34 30 34 -135 15"}},
				{{"far_overgrowth", far}, {"far_roots", "-60 75 -60 -45 30"}, {"far_labyrinth", "-30 60 -30 -45 40"}, {"far_shatter", far}, {"last_city", "-60 55 0 -148 25"}},
				{{"under_ash", under}, {"under_frost", under}, {"under_bloom", under}, {"under_geode", under}, {"under_ember", under}, {"under_silence", under}},
				{{"threshold", "-85 35 45 -118 5"}, {"drowned_garden", "-14 -18 16 -138 20"}, {"frostspire", "-55 40 45 -130 8"},
						{"sky_harbor", "-10 35 60 -145 15"}, {"ember_keep", "-38 45 30 -130 30"}},
				{{"cindercrest", "-62 45 50 -125 28"}, {"capital_city", "-75 55 70 -135 28"}, {"obsidian_road", "-20 14 14 -125 15"}, {"far_people", "-60 45 10 -135 30"}, {"northern_council", "-50 35 25 -130 25"}},
				{{"city_of_gods", "-70 55 -5 -145 22"}, {"lakerek_temple", "-50 35 40 -130 22"}, {"pirate_cove", "-50 28 45 -120 22"}, {"bandit_camp", "-24 20 14 -130 32"}, {"merchant_city", "-55 40 50 -135 30"}}, {}};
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

	private static void go(ClientGameTestContext context, TestDedicatedServerContext server, String place, int ticks) {
		server.runCommand("execute as @a at @s run unstable tp " + place);
		context.waitTicks(ticks);
	}

	private static List<Bot> bots(TestDedicatedServerContext server, double range) {
		return server.computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			return Director.near(p.level(), p.position(), range);
		});
	}

	/** Stands three blocks in front of someone and takes a picture. */
	private static void closeUp(ClientGameTestContext context, TestDedicatedServerContext server, String shot, String who) {
		boolean found = server.computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			for (Bot b : Director.near(p.level(), p.position(), 160)) {
				if (!b.getName().getString().equals(who)) continue;
				Vec3 at = b.position().add(b.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), String.format(java.util.Locale.ROOT,
						"execute in %s run tp @a %.2f %.2f %.2f facing %.2f %.2f %.2f", p.level().dimension().identifier(), at.x, at.y, at.z, b.getX(), b.getY(), b.getZ()));
				return true;
			}
			return false;
		});
		check("found " + who, found, found);
		context.waitTicks(12);
		context.takeScreenshot(shot);
	}

	private static String names(List<Bot> bots) {
		return bots.stream().map(b -> b.getName().getString()).toList().toString();
	}

	/** The first minute of a new player. */
	private static void spawn(ClientGameTestContext context, TestDedicatedServerContext server) {
		context.runOnClient(mc -> mc.options.hideGui = false);
		server.runCommand("effect give @a resistance infinite 255 true");
		server.runCommand("gamemode survival @a");
		System.out.println("[TEST] joined at " + context.computeOnClient(mc -> mc.player.position()));
		boolean ledge = context.computeOnClient(mc -> Math.abs(mc.player.getX()) < 3 && Math.abs(mc.player.getZ() - 11) < 3 && mc.player.onGround());
		check("new players stand beside the lava", ledge, context.computeOnClient(mc -> mc.player.position()));
		context.waitTicks(200);
		List<Bot> here = bots(server, 80);
		check("people at spawn", here.size() >= 8 && names(here).contains("saparata"), names(here));
		context.takeScreenshot("spawn-first-look");
		List<Vec3> before = server.computeOnServer(s -> here.stream().map(Bot::position).toList());
		boolean burned = false;
		for (int i = 0; i < 40; i++) {
			context.waitTicks(20);
			burned |= server.computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				return Director.near(p.level(), new Vec3(0, p.getY(), 0), 9).stream().anyMatch(b -> b.isInLava());
			});
			if (i == 10) context.takeScreenshot("spawn-lava");
		}
		check("newcomers land in the lava", burned, burned);
		int moved = server.computeOnServer(s -> {
			int n = 0;
			for (int i = 0; i < here.size(); i++) if (here.get(i).position().distanceTo(before.get(i)) > 1.5) n++;
			return n;
		});
		check("people walk about", moved >= 3, moved + " of " + here.size());
		int withers = server.computeOnServer(s -> Director.withersNear(s.overworld(), new Vec3(0, 80, 0), 160));
		check("withers at spawn", withers >= 1, withers);
		closeUp(context, server, "soldier", "CinderMott");
		closeUp(context, server, "saparata", "saparata");
		context.runOnClient(mc -> mc.player.connection.sendChat("hello"));
		context.waitTicks(60);
		context.takeScreenshot("spawn-chat");
		server.runCommand("gamemode spectator @a");
		context.runOnClient(mc -> mc.options.hideGui = true);
	}

	/** Lakerek comes and goes with the player, bandits rob, travellers are everywhere. */
	private static void people(ClientGameTestContext context, TestDedicatedServerContext server) {
		context.runOnClient(mc -> mc.options.hideGui = false);
		server.runCommand("effect give @a resistance infinite 2 true");
		server.runCommand("effect give @a regeneration infinite 4 true");
		server.runCommand("gamemode survival @a");
		go(context, server, "lakerek_temple", 400);
		List<Bot> temple = bots(server, 90);
		check("Lakerek is at his temple", names(temple).contains("Lakerek"), names(temple));
		server.runCommand("execute in minecraft:overworld run tp @a 12590000 74 410 180 0");
		context.waitTicks(40);
		closeUp(context, server, "lakerek-resting", "Lakerek");
		server.runCommand("execute in minecraft:overworld run tp @a 12590000 74 410 180 0");
		context.waitTicks(10);
		boolean rang = context.computeOnClient(mc -> {
			BlockPos bell = new BlockPos(12590000, 75, 408);
			mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bell), Direction.SOUTH, bell, false));
			return mc.level.getBlockState(bell).is(Blocks.BELL);
		});
		context.waitTicks(20);
		boolean awake = server.computeOnServer(s -> temple.stream().anyMatch(Bot::isAwake));
		check("the bell wakes him", rang && awake, rang + " " + awake);
		boolean hurt = false;
		for (int i = 0; i < 25; i++) {
			context.waitTicks(20);
			hurt |= server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getLastHurtByMob() instanceof Bot);
			if (i % 6 == 3) context.takeScreenshot("lakerek-fight-" + i);
		}
		check("Lakerek fights", hurt, hurt);
		go(context, server, "city_of_gods", 300);
		server.runCommand("execute in minecraft:overworld run tp @a 12815600 151 30 180 0");
		context.waitTicks(200);
		closeUp(context, server, "gods-people", "Serpentbound333");
		go(context, server, "far_repeating", 200);
		boolean left = server.computeOnServer(s -> temple.stream().allMatch(b -> b.isRemoved()));
		check("everyone at the temple left with you", left, left);

		server.runCommand("unstable set bots 10");
		String[] roads = {"far_repeating", "mist", "great_sea", "spoke_flowerfield", "far_shatter", "sky", "under_ash", "underworld", "orbitals"};
		for (String road : roads) {
			server.runCommand("execute in minecraft:overworld run tp @a 0 300 0");
			server.runCommand("gamemode spectator @a");
			go(context, server, road, 300);
			for (int i = 0; i < 8 && bots(server, 80).size() < 3; i++) context.waitTicks(100);
			List<Bot> found = bots(server, 80);
			check("people at " + road, found.size() >= (road.equals("orbitals") ? 2 : 3), names(found));
			if (road.equals("great_sea") || road.equals("mist")) context.takeScreenshot("people-" + road);
		}
		for (String world : new String[] {"the_nether run tp @a 20 80 20", "the_end run tp @a 30 70 30"}) {
			server.runCommand("execute in minecraft:" + world);
			context.waitTicks(700);
			List<Bot> found = bots(server, 80);
			check("people in " + world.substring(0, 10), found.size() >= 2, names(found));
		}
		// Bandits leave someone who only just arrived alone, so this player has to be old enough.
		server.runCommand("gamemode survival @a");
		go(context, server, "bandit_camp", 200);
		boolean robbed = false;
		for (int i = 0; i < 40 && !robbed; i++) {
			context.waitTicks(20);
			robbed = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getLastHurtByMob() instanceof Bot);
			if (i == 4) context.takeScreenshot("bandits-warn");
		}
		check("bandits attack", robbed, robbed);
		server.runCommand("gamemode spectator @a");
		server.runCommand("unstable set bots 0");
		context.waitTicks(40);
		check("bots can be switched off", bots(server, 200).isEmpty(), bots(server, 200).size());
		server.runCommand("unstable set bots 6");
		context.runOnClient(mc -> mc.options.hideGui = true);
	}

	private static boolean bitten(TestDedicatedServerContext server) {
		return server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getLastHurtByMob() instanceof Bot);
	}

	/** Dropping something when bandits ask for it buys some peace. */
	private static void pay(ClientGameTestContext context, TestDedicatedServerContext server) {
		server.runCommand("unstable set bots 3");
		go(context, server, "obsidian_road", 100);
		server.runCommand("execute in minecraft:overworld positioned -446 0 0 positioned over motion_blocking run tp @a ~ ~ ~ 90 0");
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setLastHurtByMob(null));
		boolean asked = false;
		for (int i = 0; i < 40 && !asked; i++) {
			context.waitTicks(10);
			asked = bots(server, 40).stream().anyMatch(Bot::isRobbing);
		}
		check("bandits ask for something", asked, names(bots(server, 40)));
		context.takeScreenshot("bandits-ask");
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().drop(new ItemStack(Items.EMERALD), false));
		context.waitTicks(300);
		boolean taken = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().level().getEntitiesOfClass(ItemEntity.class,
				s.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(12), e -> e.getItem().is(Items.EMERALD)).isEmpty());
		check("bandits take the item and leave you alone", taken && !bitten(server), taken + " " + bitten(server));
	}

	/** A build listed with coordinates turns up when a player gets there, and is not built twice. */
	private static void listed(ClientGameTestContext context, TestDedicatedServerContext server) {
		java.nio.file.Path folder = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("unstableuniverse/builds");
		CompoundTag names = new CompoundTag(), root = new CompoundTag();
		names.putInt("minecraft:air", 0);
		names.putInt("minecraft:gold_block", 1);
		root.putInt("DataVersion", 4671);
		root.putShort("Width", (short) 3);
		root.putShort("Height", (short) 2);
		root.putShort("Length", (short) 3);
		root.put("Palette", names);
		byte[] data = new byte[18];
		data[0] = 1;
		data[17] = 1;
		root.putByteArray("BlockData", data);
		try {
			java.nio.file.Files.createDirectories(folder);
			net.minecraft.nbt.NbtIo.writeCompressed(root, folder.resolve("listed.schem"));
			java.nio.file.Files.writeString(folder.resolve("places.txt"), "# test\nlisted.schem, 12585000, 65, 300, corner, clear\nlisted.schem, 12585050, ground, 300\nnot a line\n");
		} catch (java.io.IOException e) {
			throw new AssertionError(e);
		}
		server.runCommand("gamemode spectator @a");
		server.runCommand("execute in minecraft:overworld run tp @a 12585100 90 300");
		context.waitTicks(400);
		String got = server.computeOnServer(s -> {
			var level = s.overworld();
			return level.getBlockState(new BlockPos(12585000, 65, 300)).is(Blocks.GOLD_BLOCK) + " " + level.getBlockState(new BlockPos(12585002, 66, 302)).is(Blocks.GOLD_BLOCK)
					+ " " + level.getBlockState(new BlockPos(12585001, 65, 301)).isAir() + " " + level.getBlockStates(new net.minecraft.world.phys.AABB(12585049, 60, 299, 12585051, 130, 301)).filter(b -> b.is(Blocks.GOLD_BLOCK)).count();
		});
		check("listed builds appear", got.equals("true true true 2"), got);
		server.runCommand("setblock 12585000 65 300 minecraft:stone");
		context.waitTicks(120);
		boolean once = server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(12585000, 65, 300)).is(Blocks.STONE));
		check("listed builds are built once", once, once);
	}

	private static void follow(ClientGameTestContext context, TestDedicatedServerContext server) {
		go(context, server, "merchant_city", 200);
		server.runCommand("execute as @a at @s run tp @s ~60 ~ ~9 0 0");
		context.waitTicks(100);
		Bot pell = bots(server, 60).stream().filter(b -> b.getName().getString().equals("TraderPell")).findFirst().orElse(null);
		check("found TraderPell", pell != null, names(bots(server, 60)));
		if (pell == null) return;
		context.runOnClient(mc -> mc.player.connection.sendChat("TraderPell follow me"));
		context.waitTicks(20);
		server.runCommand("execute as @a at @s run tp @s ~ ~ ~30");
		context.waitTicks(260);
		double d = server.computeOnServer(s -> (double) pell.distanceTo(s.getPlayerList().getPlayers().getFirst()));
		check("people follow you when asked", d < 10, d);
	}

	private static void rules(ClientGameTestContext context, TestDedicatedServerContext server) {
		for (String c : new String[] {"tp @a 0 200 0", "summon happy_ghast 0 200 0 {NoAI:1b,equipment:{body:{id:\"minecraft:white_harness\"}}}",
				"ride Player0 mount @e[type=happy_ghast,limit=1]", "effect give @e[type=happy_ghast] speed 60 0", "unstable set ghast_boost 1", "unstable set chat_radius 64", "unstable set bots 0"}) server.runCommand(c);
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
