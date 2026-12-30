package dev.unstable.universe.people;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import dev.unstable.universe.Settings;
import dev.unstable.universe.Settings.Option;
import dev.unstable.universe.UnstableUniverse;
import dev.unstable.universe.gen.Landmark;
import dev.unstable.universe.gen.Orbitals;
import dev.unstable.universe.gen.UnstableChunkGenerator;

/**
 * Decides who is where. People belonging to a place appear when a player comes near it and are gone once everyone
 * has left; everywhere else a few travellers are always about, just out of sight.
 */
public final class Director {
	private Director() {}

	static final String BOAT_TAG = "unstable_bot_boat";
	private static final int ARRIVE = 128, LEAVE = 160, CROWD_LEAVE = 96;

	/** Someone who belongs to a place, whether or not they are there now. */
	private static final class Slot {
		final Cast.Place place;
		final Person who;
		Bot bot;
		long readyAt;

		Slot(Cast.Place place, Person who) {
			this.place = place;
			this.who = who;
		}
	}

	private static final List<Slot> slots = new ArrayList<>();
	private static final List<Bot> crowd = new ArrayList<>();
	private static final List<Bot> landing = new ArrayList<>();
	private static final List<SpawnWither> withers = new ArrayList<>();
	private static final Map<ServerLevel, Zombie> walkers = new HashMap<>();
	/** Until when every bandit leaves someone alone, because they handed something over. */
	private static final Map<UUID, Long> peace = new HashMap<>();
	private static long nextLanding, nextWither;
	private static int lavaSpawn;
	private static boolean active;

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(Director::start);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> stop());
		ServerTickEvents.END_SERVER_TICK.register(Director::tick);
		ServerMessageEvents.CHAT_MESSAGE.register((message, sender, bound) -> {
			if (active) Talk.heard(sender, message.signedContent());
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level instanceof ServerLevel server && level.getBlockState(hit.getBlockPos()).is(Blocks.BELL)) {
				for (Bot b : near(server, Vec3.atCenterOf(hit.getBlockPos()), 60)) b.wake();
			}
			return InteractionResult.PASS;
		});
		// A boat can outlive its sailor if the game stops at the wrong moment.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Boat && entity.getTags().contains(BOAT_TAG) && entity.tickCount == 0 && !launching) level.getServer().execute(entity::discard);
		});
	}

	private static boolean launching;

	private static void start(MinecraftServer server) {
		ServerLevel over = server.overworld();
		active = over.getChunkSource().getGenerator() instanceof UnstableChunkGenerator;
		if (!active) return;
		for (Cast.Place place : Cast.PLACES) for (Person p : place.people()) slots.add(new Slot(place, p));
		lavaSpawn = Settings.get(Option.LAVA_SPAWN);
		if (over.getGameTime() == 0 && Settings.on(Option.CINDERCREST)) {
			setSpawn(server);
			run(server, "gamerule respawn_radius 0");
		}
	}

	private static void stop() {
		for (Slot s : slots) if (s.bot != null) s.bot.discard();
		for (Bot b : crowd) b.discard();
		for (Bot b : landing) b.discard();
		for (SpawnWither w : withers) w.discard();
		slots.clear();
		crowd.clear();
		landing.clear();
		withers.clear();
		walkers.clear();
		peace.clear();
		Talk.clear();
		nextLanding = nextWither = 0;
		active = false;
	}

	private static void run(MinecraftServer server, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}

	/** Players land on the ledge beside the lava, or right above it if this world asks for that. */
	private static void setSpawn(MinecraftServer server) {
		int y = base(server.overworld(), Landmark.CINDERCREST, 0) + 1;
		run(server, Settings.on(Option.LAVA_SPAWN) ? "setworldspawn 0 " + (y + 1) + " 0" : "setworldspawn 0 " + y + " 11 180 0");
	}

	static int base(ServerLevel level, Landmark mark, int dx) {
		return level.getChunkSource().getGenerator() instanceof UnstableChunkGenerator g
				? mark.base(m -> g.ground(m, level, level.getChunkSource().randomState()), dx) : 0;
	}

	private static ServerLevel levelOf(MinecraftServer server, Landmark mark) {
		return mark == null || mark.mode.equals("overworld") ? server.overworld() : server.getLevel(mark.mode.equals("sky") ? UnstableUniverse.SKY : UnstableUniverse.UNDERWORLD);
	}

	/** Where someone's place in the world is. Heights in the older builds count from where visitors arrive. */
	private static BlockPos homeOf(ServerLevel level, Slot s) {
		Landmark mark = s.place.mark();
		if (mark == null) return new BlockPos(Orbitals.CONTROL_X + s.who.dx(), Orbitals.BASE_Y + s.who.h(), Orbitals.CONTROL_Z + s.who.dz());
		int ground = mark.grounded() ? base(level, mark, s.who.dx()) : switch (mark) {
			case LAKEREK_TEMPLE -> 70;
			case CITY_OF_GODS -> 150;
			case PIRATE_COVE -> 62;
			default -> mark.arriveY - 1;
		};
		return new BlockPos(mark.x + s.who.dx(), ground + s.who.h(), mark.z + s.who.dz());
	}

	// ---- every tick ----

	private static void tick(MinecraftServer server) {
		if (!active) return;
		Talk.tick();
		int t = server.getTickCount();
		if (t % 10 != 0) return;
		long now = server.overworld().getGameTime();
		if (t % 100 == 0 && lavaSpawn != Settings.get(Option.LAVA_SPAWN)) {
			lavaSpawn = Settings.get(Option.LAVA_SPAWN);
			setSpawn(server);
		}
		boolean on = Settings.on(Option.BOTS);
		places(server, now, on);
		crowds(server, on);
		landings(server.overworld(), now, on && Settings.on(Option.CINDERCREST));
		withers(server.overworld(), now);
	}

	private static double nearestPlayer(ServerLevel level, double x, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : level.players()) best = Math.min(best, Math.hypot(p.getX() - x, p.getZ() - z));
		return best;
	}

	private static void places(MinecraftServer server, long now, boolean on) {
		int budget = 4;
		for (Slot s : slots) {
			ServerLevel level = levelOf(server, s.place.mark());
			if (level == null) continue;
			if (s.bot != null) {
				Entity.RemovalReason gone = s.bot.getRemovalReason();
				if (gone == Entity.RemovalReason.KILLED || s.bot.isDeadOrDying()) {
					s.readyAt = now + (s.who.role() == Person.Role.BOSS ? 20 * 600 : 20 * 60);
					s.bot = null;
				} else if (gone != null) {
					s.bot = null;
				} else if (!on || nearestPlayer(level, s.bot.getX(), s.bot.getZ()) > LEAVE) {
					s.bot.discard();
					s.bot = null;
				}
				continue;
			}
			if (!on || budget == 0 || now < s.readyAt || s.place.mark() != null && !s.place.mark().enabled()) continue;
			if (nearestPlayer(level, s.place.x() + s.who.dx(), s.place.z() + s.who.dz()) > ARRIVE) continue;
			BlockPos home = homeOf(level, s);
			if (!level.isPositionEntityTicking(home)) continue;
			Vec3 spot = null;
			for (int i = 0; i < 12 && spot == null; i++) {
				int r = i / 2;
				spot = floorNear(level, home.getX() + (r == 0 ? 0 : level.random.nextInt(2 * r + 1) - r), home.getY(), home.getZ() + (r == 0 ? 0 : level.random.nextInt(2 * r + 1) - r), 5, 6);
			}
			if (spot == null) {
				s.readyAt = now + 40;
				continue;
			}
			budget--;
			boolean outsider = s.who.role() == Person.Role.NEWBIE;
			s.bot = new Bot(level, s.who, outsider ? "newcomers" : s.place.band(), outsider ? Cast.NEW : s.place.lines(), spot);
			level.addFreshEntity(s.bot);
		}
	}

	private static void crowds(MinecraftServer server, boolean on) {
		crowd.removeIf(b -> {
			if (b.isRemoved()) return true;
			if (on && nearestPlayer(b.world(), b.getX(), b.getZ()) < CROWD_LEAVE) return false;
			b.discard();
			return true;
		});
		if (!on) return;
		int want = Settings.get(Option.BOTS);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			ServerLevel level = p.level();
			int here = near(level, p.position(), 72).size();
			if (here >= want || !p.isAlive()) continue;
			RandomSource random = level.random;
			Vec3 spot = null;
			boolean boat = false;
			for (int i = 0; i < 24 && spot == null; i++) {
				double angle = random.nextDouble() * Math.PI * 2, d = i < 12 ? 24 + random.nextInt(32) : 10 + random.nextInt(50);
				int x = Mth.floor(p.getX() + Math.cos(angle) * d), z = Mth.floor(p.getZ() + Math.sin(angle) * d);
				if (!level.isPositionEntityTicking(new BlockPos(x, p.getBlockY(), z))) continue;
				Vec3 at = ground(level, x, p.getBlockY(), z);
				if (at == null) {
					int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
					if (level.dimension() != Level.OVERWORLD || !level.getFluidState(new BlockPos(x, top - 1, z)).is(FluidTags.WATER) || Math.abs(top - p.getY()) > 60) continue;
					at = new Vec3(x + 0.5, top, z + 0.5);
					boat = true;
				}
				// Nobody should be seen popping into existence, unless there is nowhere else.
				Vec3 to = at.add(0, 1.6, 0).subtract(p.getEyePosition());
				if (i < 18 && to.length() < 70 && to.normalize().dot(p.getLookAngle()) > 0.35) {
					boat = false;
					continue;
				}
				spot = at;
			}
			if (spot == null) continue;
			Cast.Crowd kind = Cast.crowd(level, Mth.floor(spot.x), Mth.floor(spot.z), random.nextFloat());
			int group = boat ? 1 : Math.min(want - here, 1 + random.nextInt(3));
			for (int i = 0; i < group; i++) {
				Vec3 at = i == 0 ? spot : ground(level, Mth.floor(spot.x) + random.nextInt(7) - 3, Mth.floor(spot.y), Mth.floor(spot.z) + random.nextInt(7) - 3);
				if (at == null) continue;
				Person.Role role = kind.roles().get(random.nextInt(kind.roles().size()));
				Person who = Person.of(freeName(random), role, kind.gear().get(random.nextInt(kind.gear().size()))).at(0, 0, 0, 18);
				Bot bot = new Bot(level, who, kind.band(), kind.lines(), at);
				if (boat) {
					Boat hull = EntityType.OAK_BOAT.create(level, EntitySpawnReason.EVENT);
					if (hull == null) continue;
					hull.snapTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
					hull.addTag(BOAT_TAG);
					launching = true;
					level.addFreshEntity(hull);
					launching = false;
					level.addFreshEntity(bot);
					bot.startRiding(hull);
				} else level.addFreshEntity(bot);
				crowd.add(bot);
			}
		}
	}

	private static String freeName(RandomSource random) {
		int start = random.nextInt(Cast.names());
		for (int i = 0; i < Cast.names(); i++) {
			String name = Cast.name(start + i);
			if (crowd.stream().noneMatch(b -> b.who.name().equals(name)) && landing.stream().noneMatch(b -> b.who.name().equals(name))) return name;
		}
		return Cast.name(start) + random.nextInt(100);
	}

	/** New players keep joining, right above the lava. */
	private static void landings(ServerLevel level, long now, boolean on) {
		landing.removeIf(b -> {
			if (b.isRemoved()) return true;
			if (on && nearestPlayer(level, b.getX(), b.getZ()) < CROWD_LEAVE) return false;
			b.discard();
			return true;
		});
		if (!on || now < nextLanding || landing.size() >= 4 || nearestPlayer(level, 0, 0) > 64) return;
		int y = base(level, Landmark.CINDERCREST, 0) + 3;
		if (!level.isPositionEntityTicking(new BlockPos(0, y, 0))) return;
		nextLanding = now + 200 + level.random.nextInt(500);
		RandomSource random = level.random;
		Vec3 at = new Vec3(random.nextInt(7) - 2.5, y, random.nextInt(7) - 2.5);
		Bot bot = new Bot(level, Person.of(freeName(random), Person.Role.NEWBIE, "none").at(0, 0, 0, 30), "newcomers", List.of("I got out??", "do NOT join this server"), at);
		bot.doomed = true;
		level.addFreshEntity(bot);
		landing.add(bot);
		Component joined = Component.translatable("multiplayer.player.joined", bot.getDisplayName()).withStyle(ChatFormatting.YELLOW);
		for (ServerPlayer p : level.players()) if (p.distanceToSqr(bot) < 128 * 128) p.sendSystemMessage(joined);
	}

	private static void withers(ServerLevel level, long now) {
		int want = Settings.on(Option.CINDERCREST) ? Settings.get(Option.SPAWN_WITHERS) : 0;
		boolean near = nearestPlayer(level, 0, 0) < 150;
		withers.removeIf(w -> {
			if (w.getRemovalReason() == Entity.RemovalReason.KILLED) nextWither = now + 20 * 300;
			if (w.isRemoved()) return true;
			if (near && want > 0) return false;
			w.discard();
			return true;
		});
		if (!near || withers.size() >= want || now < nextWither) return;
		double angle = level.random.nextDouble() * Math.PI * 2;
		BlockPos at = BlockPos.containing(Math.cos(angle) * 72, base(level, Landmark.CINDERCREST, 0) + 14, Math.sin(angle) * 72);
		if (!level.isPositionEntityTicking(at)) return;
		SpawnWither w = new SpawnWither(level);
		w.snapTo(at.getX(), at.getY(), at.getZ(), 0, 0);
		level.addFreshEntity(w);
		withers.add(w);
	}

	// ---- helpers ----

	static void pay(LivingEntity who) {
		peace.put(who.getUUID(), who.level().getGameTime() + 20 * 180);
	}

	static boolean paid(LivingEntity who) {
		return who.level().getGameTime() < peace.getOrDefault(who.getUUID(), 0L);
	}

	/** Every bot within a distance, nearest first. */
	public static List<Bot> near(Level level, Vec3 at, double range) {
		List<Bot> out = new ArrayList<>();
		for (Slot s : slots) if (s.bot != null) out.add(s.bot);
		out.addAll(crowd);
		out.addAll(landing);
		out.removeIf(b -> b.level() != level || !b.isAlive() || b.position().distanceToSqr(at) > range * range);
		out.sort(Comparator.comparingDouble(b -> b.position().distanceToSqr(at)));
		return out;
	}

	public static int withersNear(Level level, Vec3 at, double range) {
		return (int) withers.stream().filter(w -> w.level() == level && w.position().closerThan(at, range)).count();
	}

	/** One line for each person near a spot. */
	public static String describe(Level level, Vec3 at) {
		List<Bot> found = near(level, at, 160);
		StringBuilder sb = new StringBuilder(found.isEmpty() ? "Nobody is near." : found.size() + " people near you:");
		for (Bot b : found) {
			sb.append("\n ").append(b.who.name()).append(", ").append(b.who.role().name().toLowerCase(java.util.Locale.ROOT)).append(", ")
					.append(b.blockPosition().toShortString()).append(b.isAwake() ? ", awake" : "");
		}
		return sb.toString();
	}

	public static List<String> places() {
		return Cast.PLACES.stream().map(Cast.Place::id).toList();
	}

	private static boolean clear(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty() && !state.is(Blocks.FIRE) && !state.is(Blocks.SOUL_FIRE);
	}

	/** The nearest height in a column someone can stand at, or null. */
	static Vec3 floorNear(ServerLevel level, int x, int y, int z, int up, int down) {
		for (int i = 0; i <= Math.max(up, down); i++) {
			for (int side : i == 0 ? new int[] {0} : new int[] {-i, i}) {
				if (side > up || -side > down) continue;
				BlockPos feet = new BlockPos(x, y + side, z);
				if (level.isOutsideBuildHeight(feet.below())) continue;
				BlockState floor = level.getBlockState(feet.below());
				if (floor.getFluidState().isEmpty() && !floor.is(Blocks.MAGMA_BLOCK) && !floor.is(Blocks.CACTUS) && !floor.is(Blocks.CAMPFIRE)
						&& !floor.getCollisionShape(level, feet.below()).isEmpty() && clear(level, feet) && clear(level, feet.above())) {
					return new Vec3(x + 0.5, feet.getY(), z + 0.5);
				}
			}
		}
		return null;
	}

	/** Ground to appear on: close to the player's height if possible, otherwise the surface. */
	private static Vec3 ground(ServerLevel level, int x, int y, int z) {
		Vec3 at = floorNear(level, x, y, z, 16, 24);
		if (at != null || level.dimensionType().hasCeiling()) return at;
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		return top <= level.getMinY() + 1 || Math.abs(top - y) > 90 ? null : floorNear(level, x, top, z, 1, 1);
	}

	/** Uses a zombie that is never put in the world: the game's path finder only works for mobs. */
	static Path findPath(Bot bot, Vec3 goal) {
		Zombie walker = walkers.computeIfAbsent(bot.world(), level -> {
			Zombie z = new Zombie(level);
			z.getNavigation().setCanFloat(true);
			return z;
		});
		walker.snapTo(bot.getX(), bot.getY(), bot.getZ(), 0, 0);
		walker.setOnGround(true);
		walker.getNavigation().stop();
		return walker.getNavigation().createPath(BlockPos.containing(goal), 1);
	}
}
