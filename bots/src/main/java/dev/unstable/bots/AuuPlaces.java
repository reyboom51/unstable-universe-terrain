package dev.unstable.bots;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Asks an installed Accurate Unstable Universe where it put a place in this world. Several of its places move
 * with the world's settings, so fixed numbers would be wrong. Uses reflection: AUU is optional and not a dependency.
 */
final class AuuPlaces {
	private static final String WORLDGEN = "com.slatt.accurateunstableuniverse.worldgen.";

	/** Where a place is, or only why AUU does not have it. */
	record Spot(String dimension, int x, int y, int z, boolean surface, String missing) {}

	private final Object snapshot;
	private final Method find;

	private AuuPlaces(Object snapshot, Method find) {
		this.snapshot = snapshot;
		this.find = find;
	}

	static boolean installed() {
		return FabricLoader.getInstance().isModLoaded("accurate-unstable-universe");
	}

	/** Null when AUU is missing or this version of it works differently. */
	static AuuPlaces open(MinecraftServer server) {
		if (!installed()) return null;
		ServerLevel nether = server.getLevel(Level.NETHER);
		if (nether == null) return null;
		try {
			long seed = server.overworld().getSeed();
			long netherSeed = nether.getSeed();
			Object features = type("WorldFeatures").getMethod("get", MinecraftServer.class).invoke(null, server);
			Object misc = type("WorldMiscellaneous").getMethod("get", MinecraftServer.class).invoke(null, server);
			Object sea = open(type("GreatSeaShape").getDeclaredMethod("region")).invoke(make("GreatSeaShape", seed));
			Object amplified = open(type("AmplifiedTerrain").getDeclaredMethod("region", long.class)).invoke(null, seed);
			Object mist = open(type("MistShape").getDeclaredMethod("region")).invoke(null);
			Object underworld = make("UnderworldShape", netherSeed);
			Constructor<?> c = type("UUDestinationFinder$Snapshot").getDeclaredConstructors()[0];
			c.setAccessible(true);
			Object snapshot = c.newInstance(seed, netherSeed, features, misc, sea, amplified, mist, underworld, null, null);
			Method find = open(type("UUDestinationFinder").getDeclaredMethod("find", snapshot.getClass(), String.class, long.class));
			return new AuuPlaces(snapshot, find);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			UnstableBots.LOG.warn("Could not read places from AUU. Place the bots by hand with /unstablebots place.", e);
			return null;
		}
	}

	/** Tries each name in turn. Null only when AUU could not be asked at all. */
	Spot find(String names) {
		Spot last = null;
		for (String name : names.split("\\|")) {
			last = ask(name);
			if (last != null && last.missing() == null) return last;
		}
		return last;
	}

	private Spot ask(String name) {
		try {
			Object plan = find.invoke(null, snapshot, name, 0L);
			List<?> spots = (List<?>) read(plan, "spots");
			if (spots == null || spots.isEmpty()) return new Spot(null, 0, 0, 0, false, String.valueOf(read(plan, "error")));
			String dimension = ((ResourceKey<?>) read(plan, "dimension")).identifier().toString();
			Object s = spots.get(0);
			boolean surface = !((Enum<?>) read(s, "landing")).name().equals("NEAR_FLOOR");
			return new Spot(dimension, (int) read(s, "x"), (int) read(s, "y"), (int) read(s, "z"), surface, null);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			UnstableBots.LOG.warn("Could not ask AUU for {}", name, e);
			return null;
		}
	}

	private static Class<?> type(String name) throws ClassNotFoundException {
		return Class.forName(WORLDGEN + name);
	}

	private static Method open(Method m) {
		m.setAccessible(true);
		return m;
	}

	private static Object make(String name, long seed) throws ReflectiveOperationException {
		Constructor<?> c = type(name).getDeclaredConstructor(long.class);
		c.setAccessible(true);
		return c.newInstance(seed);
	}

	private static Object read(Object record, String field) throws ReflectiveOperationException {
		return open(record.getClass().getDeclaredMethod(field)).invoke(record);
	}
}
