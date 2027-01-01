package dev.unstable.universe;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueInput;

import dev.unstable.universe.gen.UnstableChunkGenerator;

/** Places builds the player has downloaded: files in config/unstableuniverse/builds. Nothing is bundled with the mod. */
public final class Builds {
	private Builds() {}

	private static final Logger LOG = LoggerFactory.getLogger("unstableuniverse");
	/** How long one game tick may spend placing blocks. */
	private static final long BUDGET_NANOS = 20_000_000L;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

	public record Placed(String name, String dimension, int x, int y, int z) {}

	private static final Map<String, Placed> PLACED = new TreeMap<>();
	private static final ArrayDeque<Job> JOBS = new ArrayDeque<>();
	private static Path worldFile;

	private static Path folder() {
		return FabricLoader.getInstance().getConfigDir().resolve("unstableuniverse").resolve("builds");
	}

	static List<String> files() {
		try {
			Files.createDirectories(folder());
			try (Stream<Path> list = Files.list(folder())) {
				return list.filter(Files::isRegularFile).map(p -> p.getFileName().toString())
						.filter(n -> n.endsWith(".litematic") || n.endsWith(".schem")).sorted().toList();
			}
		} catch (IOException e) {
			LOG.error("Could not look in {}", folder(), e);
			return List.of();
		}
	}

	/** Builds in this world, then listed ones nobody has visited yet. */
	public static List<Placed> placed() {
		Map<String, Placed> all = new TreeMap<>(PLACED);
		for (Plan p : plans()) all.putIfAbsent(p.key(), new Placed(p.key(), p.dimension, p.x, Math.min(300, (p.y == null ? 100 : p.y) + 100), p.z));
		return List.copyOf(all.values());
	}

	static Placed find(String name) {
		return placed().stream().filter(p -> p.name.equals(name)).findFirst().orElse(null);
	}

	static void load(MinecraftServer server) {
		files();
		plans();
		SKIP.clear();
		worldFile = server.getWorldPath(LevelResource.ROOT).resolve("unstableuniverse-builds.json");
		PLACED.clear();
		if (!Files.exists(worldFile)) return;
		try {
			for (JsonElement e : JsonParser.parseString(Files.readString(worldFile)).getAsJsonArray()) {
				JsonObject o = e.getAsJsonObject();
				Placed p = new Placed(o.get("name").getAsString(), o.get("dimension").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
				PLACED.put(p.name, p);
			}
		} catch (IOException | RuntimeException e) {
			LOG.error("Could not read {}", worldFile, e);
		}
	}

	static void unload() {
		JOBS.clear();
		SKIP.clear();
		reading = false;
		PLACED.clear();
		worldFile = null;
	}

	private static void remember(Placed placed) {
		PLACED.put(placed.name, placed);
		JsonArray list = new JsonArray();
		for (Placed p : PLACED.values()) {
			JsonObject o = new JsonObject();
			o.addProperty("name", p.name);
			o.addProperty("dimension", p.dimension);
			o.addProperty("x", p.x);
			o.addProperty("y", p.y);
			o.addProperty("z", p.z);
			list.add(o);
		}
		try {
			Files.writeString(worldFile, new GsonBuilder().setPrettyPrinting().create().toJson(list));
		} catch (IOException e) {
			LOG.error("Could not save {}", worldFile, e);
		}
	}

	// ---- builds with coordinates: they appear when a player comes near ----

	private static final int NEAR = 320;
	private static final String LIST = "places.txt";

	/** One line of places.txt. A null y means the surface. */
	record Plan(String file, int x, Integer y, int z, String dimension, boolean corner, boolean clear) {
		String name() {
			return file.substring(0, file.lastIndexOf('.'));
		}

		/** The same file can stand in several places, so the spot is part of what is remembered. */
		String key() {
			return name() + " @ " + x + " " + z;
		}
	}

	private static List<Plan> plans = List.of();
	private static FileTime plansFrom;
	private static boolean reading;
	/** Not tried again until the game restarts or the list changes: stopped by hand, or unreadable. */
	private static final Set<String> SKIP = new HashSet<>();

	static List<Plan> plans() {
		Path file = folder().resolve(LIST);
		try {
			if (!Files.exists(file)) {
				Files.createDirectories(folder());
				Files.writeString(file, """
						# Builds listed here appear in Unstable worlds by themselves when you come near.
						# One build on each line:   file name, x, y, z, dimension
						#   castle.litematic, 1000, 64, -2000, overworld
						# y can be the word ground. The dimension can be left out, or be nether, end, sky or underworld.
						# x y z is the middle of the build at its lowest layer. Add corner at the end if it is the lowest x, y, z corner.
						# Add clear at the end to dig out hills and water inside the build's box.
						""");
			}
			FileTime time = Files.getLastModifiedTime(file);
			if (time.equals(plansFrom)) return plans;
			plansFrom = time;
			SKIP.clear();
			List<Plan> out = new ArrayList<>();
			for (String line : Files.readAllLines(file)) {
				if (line.isBlank() || line.strip().startsWith("#")) continue;
				Plan plan = parse(line);
				if (plan == null) LOG.warn("Can't understand this line in {}: {}", LIST, line);
				else out.add(plan);
			}
			plans = List.copyOf(out);
		} catch (IOException e) {
			LOG.error("Could not read {}", file, e);
		}
		return plans;
	}

	static Plan parse(String line) {
		String[] p = line.split(",");
		if (p.length < 4) return null;
		for (int i = 0; i < p.length; i++) p[i] = p[i].strip();
		if (!p[0].endsWith(".litematic") && !p[0].endsWith(".schem")) return null;
		String dimension = "minecraft:overworld";
		boolean corner = false, clear = false;
		for (int i = 4; i < p.length; i++) {
			switch (p[i].toLowerCase(Locale.ROOT)) {
				case "overworld" -> {}
				case "nether" -> dimension = "minecraft:the_nether";
				case "end" -> dimension = "minecraft:the_end";
				case "sky", "underworld" -> dimension = "unstableuniverse:" + p[i].toLowerCase(Locale.ROOT);
				case "corner" -> corner = true;
				case "clear" -> clear = true;
				default -> {
					return null;
				}
			}
		}
		try {
			return new Plan(p[0], Integer.parseInt(p[1]), p[2].equalsIgnoreCase("ground") ? null : Integer.valueOf(p[2]), Integer.parseInt(p[3]), dimension, corner, clear);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Starts the nearest listed build that a player has come close to and this world doesn't have yet. */
	private static void arrive(MinecraftServer server) {
		if (reading || !JOBS.isEmpty() || !(server.overworld().getChunkSource().getGenerator() instanceof UnstableChunkGenerator)) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			Plan best = null;
			double nearest = NEAR;
			for (Plan plan : plans()) {
				if (!plan.dimension.equals(level.dimension().identifier().toString()) || PLACED.containsKey(plan.key()) || SKIP.contains(plan.key())) continue;
				double d = Math.hypot(player.getX() - plan.x, player.getZ() - plan.z);
				if (d < nearest) {
					nearest = d;
					best = plan;
				}
			}
			if (best != null) {
				begin(player.createCommandSourceStack(), level, best);
				return;
			}
		}
	}

	private static void begin(CommandSourceStack source, ServerLevel level, Plan plan) {
		reading = true;
		SKIP.add(plan.key());
		MinecraftServer server = level.getServer();
		CompletableFuture.supplyAsync(() -> {
			try {
				return Schematic.read(folder().resolve(plan.file));
			} catch (IOException e) {
				throw new java.util.concurrent.CompletionException(e);
			}
		}).whenComplete((build, error) -> server.execute(() -> {
			reading = false;
			if (worldFile == null) return;
			if (error != null) {
				Throwable why = error.getCause() != null ? error.getCause() : error;
				LOG.error("Could not read build {}", plan.file, why);
				say(source, "Could not read " + plan.file + " from " + LIST + ": " + why.getMessage(), ChatFormatting.RED);
				return;
			}
			int midX = plan.corner ? plan.x + build.sizeX / 2 : plan.x, midZ = plan.corner ? plan.z + build.sizeZ / 2 : plan.z;
			int y = plan.y != null ? plan.y : level.getChunk(midX >> 4, midZ >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, midX & 15, midZ & 15) + 1;
			if (y + build.sizeY > level.getMaxY() + 1 || y < level.getMinY()) {
				say(source, plan.file + " is " + build.sizeY + " blocks tall and does not fit at y " + y + ". Change it in " + LIST + ".", ChatFormatting.RED);
				return;
			}
			Job job = new Job(source, level, build, new BlockPos(midX - build.sizeX / 2, y, midZ - build.sizeZ / 2), plan.file);
			job.clear = plan.clear;
			job.quiet = true;
			// Remembered when it is finished, so a build cut off by quitting is completed next time.
			job.done = new Placed(plan.key(), plan.dimension, midX, y + build.sizeY, midZ);
			JOBS.add(job);
		}));
	}

	static ServerLevel level(MinecraftServer server, Placed placed) {
		return server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(placed.dimension)));
	}

	private static void say(CommandSourceStack source, String text, ChatFormatting color) {
		source.sendSystemMessage(Component.literal(text).withStyle(color));
	}

	/** Reads the file away from the game thread, then queues it. The build is centred on the position, with its bottom at that height. */
	static boolean place(CommandSourceStack source, String file, BlockPos at) {
		if (!files().contains(file)) {
			source.sendFailure(Component.literal("There is no build called " + file + ". Put .litematic or .schem files in " + folder()));
			return false;
		}
		MinecraftServer server = source.getServer();
		ServerLevel level = source.getLevel();
		say(source, "Reading " + file + "...", ChatFormatting.GRAY);
		CompletableFuture.supplyAsync(() -> {
			try {
				return Schematic.read(folder().resolve(file));
			} catch (IOException e) {
				throw new java.util.concurrent.CompletionException(e);
			}
		}).whenComplete((build, error) -> server.execute(() -> {
			if (error != null) {
				Throwable why = error.getCause() != null ? error.getCause() : error;
				LOG.error("Could not read build {}", file, why);
				source.sendFailure(Component.literal("Could not read " + file + ": " + why.getMessage()));
				return;
			}
			if (at.getY() + build.sizeY > level.getMaxY() + 1 || at.getY() < level.getMinY()) {
				source.sendFailure(Component.literal(file + " is " + build.sizeY + " blocks tall and does not fit at y " + at.getY()
						+ ". Here it can start anywhere from y " + level.getMinY() + " to " + (level.getMaxY() + 1 - build.sizeY) + "."));
				return;
			}
			BlockPos corner = at.offset(-build.sizeX / 2, 0, -build.sizeZ / 2);
			JOBS.add(new Job(source, level, build, corner, file));
			remember(new Placed(file.substring(0, file.lastIndexOf('.')), level.dimension().identifier().toString(), at.getX(), at.getY() + build.sizeY, at.getZ()));
			say(source, "Placing " + file + " (" + build.sizeX + " x " + build.sizeY + " x " + build.sizeZ + "). Stop it with /unstable build stop", ChatFormatting.GREEN);
		}));
		return true;
	}

	static int stop() {
		int count = JOBS.size();
		JOBS.clear();
		return count;
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 40 == 0) arrive(server);
		Job job = JOBS.peek();
		if (job == null) return;
		if (job.run(System.nanoTime() + BUDGET_NANOS)) JOBS.poll();
	}

	/** Works through a build one chunk column at a time, so each chunk is loaded once. */
	private static final class Job {
		private final CommandSourceStack source;
		private final ServerLevel level;
		private final Schematic build;
		private final BlockPos corner;
		private final String name;
		private final int firstX, firstZ, countX, countZ;
		private int part, column, y, told;
		private long blocks;
		private boolean clear, quiet;
		private Placed done;

		Job(CommandSourceStack source, ServerLevel level, Schematic build, BlockPos corner, String name) {
			this.source = source;
			this.level = level;
			this.build = build;
			this.corner = corner;
			this.name = name;
			firstX = corner.getX() >> 4;
			firstZ = corner.getZ() >> 4;
			countX = ((corner.getX() + build.sizeX - 1) >> 4) - firstX + 1;
			countZ = ((corner.getZ() + build.sizeZ - 1) >> 4) - firstZ + 1;
		}

		/** True when finished. */
		boolean run(long until) {
			while (column < countX * countZ) {
				int cx = firstX + column % countX, cz = firstZ + column / countX;
				while (part < build.parts.size()) {
					Schematic.Part p = build.parts.get(part);
					int x0 = Math.max(cx << 4, corner.getX() + p.x()), x1 = Math.min((cx << 4) + 15, corner.getX() + p.x() + p.sizeX() - 1);
					int z0 = Math.max(cz << 4, corner.getZ() + p.z()), z1 = Math.min((cz << 4) + 15, corner.getZ() + p.z() + p.sizeZ() - 1);
					while (x0 <= x1 && z0 <= z1 && y < p.sizeY()) {
						layer(p, x0, x1, z0, z1);
						y++;
						if (System.nanoTime() > until) return false;
					}
					part++;
					y = 0;
				}
				part = 0;
				column++;
				int percent = (int) (column * 100L / (countX * countZ));
				if (!quiet && percent / 25 > told && percent < 100) {
					told = percent / 25;
					say(source, name + ": " + percent + "%", ChatFormatting.GRAY);
				}
			}
			if (done != null) remember(done);
			if (!quiet) say(source, name + " is done: " + blocks + " blocks.", ChatFormatting.GREEN);
			return true;
		}

		private void layer(Schematic.Part p, int x0, int x1, int z0, int z1) {
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int z = z0; z <= z1; z++) {
				for (int x = x0; x <= x1; x++) {
					int px = x - corner.getX() - p.x(), pz = z - corner.getZ() - p.z();
					BlockState state = p.state(px, y, pz);
					pos.set(x, corner.getY() + p.y() + y, z);
					if (state.isAir() && (!clear || level.getBlockState(pos).isAir())) continue;
					level.setBlock(pos, state, FLAGS);
					blocks++;
					if (!state.hasBlockEntity()) continue;
					CompoundTag tag = p.data().get(new BlockPos(px, y, pz));
					BlockEntity entity = tag == null ? null : level.getBlockEntity(pos);
					// Downloaded files may hold command blocks; those are placed empty.
					if (entity == null || entity.getType().onlyOpCanSetNbt()) continue;
					entity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
					entity.setChanged();
					level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
				}
			}
		}
	}
}
