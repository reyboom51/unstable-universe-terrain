package dev.snapshotrewind.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.snapshotrewind.client.SnapshotRewindClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Plays the real game: saves, wrecks everything, rewinds, and compares. */
public class RewindTest implements FabricClientGameTest {
	private static final BlockPos CHEST = new BlockPos(3, -60, 3);
	private static final BlockPos FURNACE = new BlockPos(5, -60, 3);
	private static final List<String> failures = new ArrayList<>();

	private static void check(String what, Object expected, Object actual) {
		boolean ok = String.valueOf(expected).equals(String.valueOf(actual));
		System.out.println("[TEST] " + (ok ? "PASS " : "FAIL ") + what + (ok ? "" : ": expected " + expected + " but got " + actual));
		if (!ok) failures.add(what);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static int blocks(MinecraftServer server) {
		int hash = 0;
		for (BlockPos pos : BlockPos.betweenClosed(-24, -64, -24, 24, -30, 24)) hash = hash * 31 + server.overworld().getBlockState(pos).hashCode();
		return hash;
	}

	private static String nbt(MinecraftServer server, BlockPos pos) {
		BlockEntity be = server.overworld().getBlockEntity(pos);
		return be == null ? "none" : be.saveWithFullMetadata(server.registryAccess()).toString();
	}

	private static String entities(ServerLevel level) {
		TreeMap<String, String> all = new TreeMap<>();
		for (Entity e : level.getAllEntities()) {
			if (e instanceof ServerPlayer) continue;
			all.put(e.getUUID().toString(), e.getType().toShortString() + (e.getType() == EntityType.COW ? " " + e.position() + " " + ((net.minecraft.world.entity.LivingEntity) e).getHealth() : ""));
		}
		return all.toString();
	}

	private static String inventory(ServerPlayer p) {
		StringBuilder s = new StringBuilder();
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) s.append(p.getInventory().getItem(i)).append(',');
		return s.toString();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			world.getClientWorld().waitForChunksRender();
			for (String command : new String[] {
					"gamemode survival @a", "difficulty normal", "gamerule spawn_mobs false", "gamerule random_tick_speed 0", "kill @e[type=!player]", "time set noon",
					"setblock 3 -60 3 chest{Items:[{Slot:0b,id:\"diamond\",count:5}]}",
					"setblock 5 -60 3 furnace{Items:[{Slot:0b,id:\"beef\",count:64},{Slot:1b,id:\"coal\",count:9}]}",
					"fill -3 -60 6 3 -56 6 bricks", "setblock 0 -60 8 oak_sign", "setblock -4 -60 4 redstone_lamp",
					"summon cow 1 -60 4 {NoAI:1b}", "summon chest_minecart -2 -60 3 {Items:[{Slot:0b,id:\"emerald\",count:7}]}",
					"summon armor_stand 6 -60 5", "clear @a", "give @a water_bucket", "give @a cooked_beef 12",
					"item replace entity @a armor.chest with diamond_chestplate", "effect give @a night_vision infinite",
					"xp set @a 7 levels", "tp @a 0.5 -60 0.5 0 10"}) {
				server.runCommand(command);
			}
			context.waitTicks(60);
			world.getClientWorld().waitForChunksRender();

			// 0: keys rebound to ones Minecraft already uses (Q drops items) or that another mod might share.
			context.runOnClient(mc -> {
				SnapshotRewindClient.SAVE.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_V));
				SnapshotRewindClient.REWIND.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_Q));
				mc.options.keySocialInteractions.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_V));
				KeyMapping.resetMapping();
			});
			context.getInput().pressKey(GLFW.GLFW_KEY_V);
			context.waitTicks(3);
			context.runOnClient(mc -> mc.setScreen(null));
			context.takeScreenshot("0-saved-with-v");
			context.getInput().holdKeyFor(o -> o.keyUp, 30);
			String[] start = new String[1];
			server.runOnServer(s -> {
				start[0] = inventory(player(s));
				check("walked away", true, player(s).getZ() > 1.5);
			});
			context.getInput().pressKey(GLFW.GLFW_KEY_Q);
			context.waitTicks(3);
			server.runOnServer(s -> {
				check("shared keys V and Q rewind", true, Math.abs(player(s).getZ() - 0.5) < 0.1);
				check("Q didn't lose the held item", start[0], inventory(player(s)));
			});
			context.takeScreenshot("0-rewound-with-q");
			context.runOnClient(mc -> {
				SnapshotRewindClient.SAVE.setKey(SnapshotRewindClient.SAVE.getDefaultKey());
				SnapshotRewindClient.REWIND.setKey(SnapshotRewindClient.REWIND.getDefaultKey());
				mc.options.keySocialInteractions.setKey(mc.options.keySocialInteractions.getDefaultKey());
				KeyMapping.resetMapping();
			});

			// 1: save in mid-air, fail the clutch, die, rewind from the death screen.
			server.runCommand("tp @a 0.5 -25 0.5 0 45");
			context.waitTicks(8);
			String[] saved = new String[6];
			double[] savedY = new double[2];
			long[] savedTime = new long[1];
			context.getInput().pressKey(SnapshotRewindClient.SAVE);
			server.runOnServer(s -> {
				ServerPlayer p = player(s);
				savedTime[0] = s.overworld().getGameTime();
				savedY[0] = p.getY();
				saved[0] = "" + blocks(s);
				saved[1] = nbt(s, CHEST);
				saved[2] = entities(s.overworld());
				saved[3] = inventory(p);
				saved[4] = "" + p.getArmorValue();
			});
			context.takeScreenshot("1-midair-saved");
			server.runCommand("setblock 3 -60 3 air destroy");
			server.runCommand("kill @e[type=cow]");
			server.runCommand("kill @e[type=chest_minecart]");
			server.runCommand("summon tnt 0 -60 7 {fuse:1}");
			server.runCommand("summon tnt 5 -60 4 {fuse:1}");
			server.runCommand("summon pig 2 -60 -4");
			server.runCommand("weather thunder");
			context.waitForScreen(DeathScreen.class);
			context.waitTicks(25);
			server.runOnServer(s -> check("world really got wrecked", true, !saved[0].equals("" + blocks(s))));
			context.takeScreenshot("2-failed-clutch");
			long[] before = new long[1];
			server.runOnServer(s -> before[0] = s.overworld().getGameTime());
			context.getInput().pressKey(SnapshotRewindClient.REWIND);
			context.waitTicks(1);
			server.runOnServer(s -> {
				ServerPlayer p = player(s);
				check("alive again", true, p.isAlive());
				check("back in mid-air", true, p.getY() > savedY[0] - 6 && p.getY() <= savedY[0] + 3);
				check("still falling", true, p.getDeltaMovement().y < -0.3);
				check("full health", 20f, p.getHealth());
				check("xp levels", 7, p.experienceLevel);
				check("inventory", saved[3], inventory(p));
				check("armor points", saved[4], p.getArmorValue());
				check("night vision", 1, p.getActiveEffects().size());
				check("every block", saved[0], blocks(s));
				check("chest contents", saved[1], nbt(s, CHEST));
				check("furnace exists", true, s.overworld().getBlockEntity(FURNACE) != null);
				check("entities", saved[2], entities(s.overworld()));
				check("game clock rolled back", true, s.overworld().getGameTime() < before[0] && s.overworld().getGameTime() - savedTime[0] < 5);
				check("weather", false, s.overworld().getLevelData().isThundering());
				check("death stat undone", 0, p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DEATHS)));
			});
			int[] loading = new int[1];
			while (loading[0] < 200 && context.computeOnClient(mc -> mc.screen != null)) {
				context.waitTick();
				loading[0]++;
			}
			System.out.println("[TEST] loading screen after rewinding from death: " + loading[0] + " ticks");
			int[] chunks = new int[1];
			while (chunks[0] < 100 && context.computeOnClient(mc -> !mc.level.getBlockState(CHEST).is(Blocks.CHEST))) {
				context.runOnClient(mc -> System.out.println("[TEST] client at " + mc.player.position() + " sees " + mc.level.getBlockState(CHEST)
						+ ", chunk loaded " + mc.level.hasChunk(0, 0)));
				context.waitTick();
				chunks[0]++;
			}
			System.out.println("[TEST] chest visible after " + chunks[0] + " more ticks");
			context.runOnClient(mc -> {
				check("no screen left open on client", "null", mc.screen);
				check("client alive", 20f, mc.player.getHealth());
				check("client holds the bucket", "1 minecraft:water_bucket", mc.player.getInventory().getItem(0));
				check("client sees the chest", true, mc.level.getBlockState(CHEST).is(Blocks.CHEST));
			});
			context.takeScreenshot("3-rewound");

			// 2: auto-rewind, dying is replaced by going back; then land the clutch.
			context.getInput().pressKey(SnapshotRewindClient.AUTO);
			for (int i = 0; i < 80; i++) {
				context.waitTick();
				context.runOnClient(mc -> {
					if (mc.screen instanceof DeathScreen) check("auto-rewind never shows the death screen", false, true);
				});
			}
			server.runOnServer(s -> {
				check("auto-rewind keeps the player alive", true, player(s).isAlive());
				check("auto-rewind reset the clock", true, s.overworld().getGameTime() - savedTime[0] < 60);
				check("no death recorded", 0, player(s).getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DEATHS)));
			});
			server.runCommand("fill -2 -60 -2 2 -60 2 water");
			context.waitTicks(60);
			server.runOnServer(s -> {
				check("second try lands in water", 20f, player(s).getHealth());
				check("on the ground", true, player(s).getY() < -57);
			});
			context.getInput().pressKey(SnapshotRewindClient.AUTO);

			// 3: riding a boat in the overworld, rewind from the Nether.
			server.runCommand("fill -2 -60 -2 2 -60 2 air");
			context.waitTicks(100);
			server.runCommand("tp @a 0.5 -60 -6.5 0 10");
			server.runCommand("summon oak_boat 0.5 -60 -8.5");
			server.runCommand("ride @p mount @n[type=oak_boat]");
			context.waitTicks(20);
			context.getInput().pressKey(SnapshotRewindClient.SAVE);
			context.waitTicks(5);
			String[] ground = new String[2];
			server.runOnServer(s -> {
				check("in the boat", EntityType.OAK_BOAT, player(s).getVehicle() == null ? null : player(s).getVehicle().getType());
				ground[0] = "" + blocks(s);
				ground[1] = entities(s.overworld());
			});
			server.runCommand("ride @p dismount");
			server.runCommand("kill @e[type=oak_boat]");
			server.runCommand("execute in the_nether run tp @a 0 200 0");
			context.waitTicks(40);
			server.runOnServer(s -> check("in the Nether", Level.NETHER, player(s).level().dimension()));
			context.getInput().pressKey(SnapshotRewindClient.REWIND);
			context.waitTicks(20);
			server.runOnServer(s -> {
				check("back in the overworld", Level.OVERWORLD, player(s).level().dimension());
				check("back in the boat", EntityType.OAK_BOAT, player(s).getVehicle() == null ? null : player(s).getVehicle().getType());
				check("blocks after dimension trip", ground[0], blocks(s));
				check("entities after dimension trip", ground[1], entities(s.overworld()));
			});
			context.runOnClient(mc -> check("client is in the boat", true, mc.player.getVehicle() != null));
			world.getClientWorld().waitForChunksRender();
			context.takeScreenshot("4-back-in-boat");

			// 4: changes far away, in chunks that weren't loaded when saving.
			server.runCommand("ride @p dismount");
			server.runCommand("tp @a 1000 -60 1000");
			context.waitTicks(40);
			server.runCommand("setblock 1002 -60 1002 gold_block");
			server.runCommand("tp @a 0 -60 0");
			context.waitTicks(100);
			context.getInput().pressKey(SnapshotRewindClient.REWIND);
			context.waitTicks(20);
			server.runOnServer(s -> {
				check("far block undone", true, s.overworld().getBlockState(new BlockPos(1002, -60, 1002)).isAir());
				check("blocks after far trip", ground[0], blocks(s));
				check("entities after far trip", ground[1], entities(s.overworld()));
			});

			// 5: kill the Ender Dragon, then un-kill it.
			server.runCommand("gamemode creative @a");
			server.runCommand("execute in the_end run tp @a 0 90 0");
			String[] dragon = new String[1];
			for (int i = 0; i < 30 && dragon[0] == null; i++) {
				context.waitTicks(20);
				server.runOnServer(s -> {
					ServerLevel end = s.getLevel(Level.END);
					if (!end.getDragons().isEmpty()) dragon[0] = end.getDragons().getFirst().getUUID().toString();
				});
			}
			context.getInput().pressKey(SnapshotRewindClient.SAVE);
			context.waitTicks(5);
			server.runOnServer(s -> {
				ServerLevel end = s.getLevel(Level.END);
				end.getDragons().getFirst().kill(end);
			});
			context.waitTicks(230);
			server.runOnServer(s -> check("dragon killed", true, s.getLevel(Level.END).getDragonFight().hasPreviouslyKilledDragon()));
			context.getInput().pressKey(SnapshotRewindClient.REWIND);
			context.waitTicks(40);
			server.runOnServer(s -> {
				ServerLevel end = s.getLevel(Level.END);
				check("same dragon is back", dragon[0], end.getDragons().isEmpty() ? null : end.getDragons().getFirst().getUUID());
				check("dragon fight undone", false, end.getDragonFight().hasPreviouslyKilledDragon());
			});
			context.takeScreenshot("5-dragon-back");

			server.runCommand("snapshot status");
			server.runCommand("snapshot clear");
			context.waitTicks(40);
		}
		System.out.println("[TEST] failures: " + failures);
		if (!failures.isEmpty()) throw new AssertionError("Failed: " + failures);
	}
}
