package dev.unstable.universe.people;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import dev.unstable.universe.Settings;

/**
 * One person. It is the game's own mannequin, so every client draws it as a player, but it walks, talks and fights
 * by the rules below. Bots are never saved: {@link Director} makes them when a player comes near.
 */
public final class Bot extends Mannequin {
	private static final float WALK = 0.1f, SPRINT = 0.13f;

	final Person who;
	final String band;
	private final List<String> lines;
	private final Vec3 home;
	private final float damage;
	private final List<ItemStack> bag = new ArrayList<>();
	/** Set for people who land in the lava at spawn. They only try to get out. */
	boolean doomed;

	private LivingEntity target;
	private int targetSince, attackIn, apples;
	private LivingEntity mark;
	private int markSince, robAgainAt;
	private boolean warnedTwice;
	private Vec3 scare;
	private int scaredUntil;
	Player follow;
	private int followUntil;

	private Path path;
	private Vec3 pathGoal;
	private int nextPathAt, stuckFor, idleUntil, strafe = 1, nextLineAt, bobUntil, swingUntil, sailTurnAt;
	private Vec3 lastSpot = Vec3.ZERO;
	private Entity lookingAt;
	private boolean awake, leaping;
	private int nextTrickAt;
	private ServerBossEvent bar;

	Bot(ServerLevel level, Person who, String band, List<String> lines, Vec3 at) {
		super(EntityType.MANNEQUIN, level);
		this.who = who;
		this.band = band;
		this.lines = lines;
		this.home = at;
		snapTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
		setYHeadRot(getYRot());
		setCustomName(Component.literal(who.name()));
		setCustomNameVisible(true);
		setHideDescription(true);
		entityData.set(DATA_PROFILE, who.known() ? ResolvableProfile.createUnresolved(who.name())
				: ResolvableProfile.createResolved(new GameProfile(UUID.nameUUIDFromBytes(("OfflinePlayer:" + who.name()).getBytes(StandardCharsets.UTF_8)), who.name())));
		damage = Gear.dress(this, who.gear(), random);
		apples = switch (who.role()) {
			case BOSS -> 6;
			case NEWBIE -> 0;
			default -> damage >= 8 ? 3 : damage >= 7 ? 1 : 0;
		};
		if (boss()) {
			getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
			getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
			setHealth(160);
			bar = new ServerBossEvent(Component.literal(who.name()), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
		}
		if (level.dimension() == net.minecraft.world.level.Level.NETHER) addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		nextLineAt = 100 + random.nextInt(1800);
	}

	private boolean boss() {
		return who.role() == Person.Role.BOSS;
	}

	ServerLevel world() {
		return (ServerLevel) level();
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PLAYER_DEATH;
	}

	// ---- being hit ----

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hit = super.hurtServer(level, source, amount);
		if (hit && isAlive() && source.getEntity() instanceof LivingEntity by && by != this) {
			provoked(by);
			for (Bot b : Director.near(level, position(), 28)) {
				if (b != this && b.band.equals(band) && b.who.role() != Person.Role.NEWBIE && b.who.role() != Person.Role.BOSS) b.provoked(by);
			}
		}
		return hit;
	}

	private void provoked(LivingEntity by) {
		if (by instanceof Bot b && b.band.equals(band) || doomed) return;
		if (by instanceof WitherBoss) {
			scare(by.position(), 100);
			return;
		}
		if (who.role() == Person.Role.NEWBIE && random.nextInt(4) != 0) {
			scare(by.position(), 160);
			if (random.nextInt(8) == 0) say(pick("STOP", "why??", "I have nothing", "leave me alone", "bro what did I do"), 0);
			return;
		}
		if (!fair(by)) return;
		if (target == null) {
			targetSince = tickCount;
			if (by instanceof Player ? random.nextInt(3) == 0 : random.nextInt(12) == 0) say(pick("wrong move", "you'll regret that", "get him", "really?", "ok then"), 0);
		}
		target = by;
		mark = null;
		wake();
	}

	private void scare(Vec3 from, int ticks) {
		scare = from;
		scaredUntil = tickCount + ticks;
		target = null;
		path = null;
	}

	/** Whether this is someone who can be fought. */
	private boolean fair(LivingEntity e) {
		return e.isAlive() && e.level() == level() && !e.isInvisible() && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
	}

	@Override
	public void die(DamageSource source) {
		boolean first = !dead && !isRemoved();
		Component message = first ? getCombatTracker().getDeathMessage() : null;
		super.die(source);
		if (!first || !(level() instanceof ServerLevel level)) return;
		for (ServerPlayer p : level.players()) if (p.distanceToSqr(this) < 96 * 96) p.sendSystemMessage(message);
		if (bar != null) bar.removeAllPlayers();
		for (ItemStack stack : bag) spawnAtLocation(level, stack);
		if (boss()) {
			spawnAtLocation(level, new ItemStack(Items.MACE));
			spawnAtLocation(level, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 3));
			spawnAtLocation(level, new ItemStack(Items.TOTEM_OF_UNDYING));
			spawnAtLocation(level, new ItemStack(Items.NETHERITE_INGOT, 4));
			return;
		}
		if (source.getEntity() instanceof Player) {
			if (who.role() != Person.Role.NEWBIE) spawnAtLocation(level, new ItemStack(Items.GOLDEN_CARROT, 2 + random.nextInt(5)));
			if (who.role() == Person.Role.BANDIT) spawnAtLocation(level, new ItemStack(Items.EMERALD, 1 + random.nextInt(4)));
			for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				ItemStack worn = getItemBySlot(slot);
				if (worn.isEmpty() || random.nextFloat() > 0.12f) continue;
				ItemStack drop = worn.copy();
				if (drop.isDamageableItem()) drop.setDamageValue((int) (drop.getMaxDamage() * (0.4 + random.nextFloat() * 0.5)));
				spawnAtLocation(level, drop);
			}
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		if (bar != null) bar.removeAllPlayers();
		if (getVehicle() instanceof AbstractBoat boat && boat.getTags().contains(Director.BOAT_TAG)) boat.discard();
		super.remove(reason);
	}

	// ---- thinking ----

	@Override
	protected void serverAiStep() {
		super.serverAiStep();
		updateSwingTime();
		xxa = 0;
		zza = 0;
		setJumping(isInWater() || isInLava());
		if (attackIn > 0) attackIn--;
		if (getVehicle() instanceof AbstractBoat boat) {
			sail(boat);
			chatter();
			return;
		}
		if (doomed) {
			if (isInLava()) {
				zza = 1;
				setSpeed(WALK);
				if (tickCount % 12 == 0) setYRot(getYRot() + random.nextInt(120) - 60);
			}
			// Anyone who climbs out is just another newcomer.
			else if (onGround() && tickCount > 100) doomed = false;
			return;
		}
		if ((tickCount + getId()) % 5 == 0) decide();
		if (isUsingItem()) {
			zza = target != null ? -0.4f : 0;
			setSpeed(WALK * 0.4f);
			if (target != null) face(target.getEyePosition(), 30);
			return;
		}
		if (target != null) fight();
		else if (scaredUntil > tickCount) flee();
		else if (mark != null) rob();
		else if (boss() && !awake) rest();
		else live();
		if (bar != null) bar.setProgress(getHealth() / getMaxHealth());
	}

	private void decide() {
		if (target != null && (!fair(target) || target.distanceToSqr(this) > 48 * 48 || tickCount - targetSince > 20 * 90
				|| who.wander() >= 0 && who.role() == Person.Role.GUARD && position().distanceToSqr(home) > 56 * 56)) {
			if (target instanceof Player p && !p.isAlive()) say(pick("gg", "ez", "should have stayed home", "sit down"), 10);
			target = null;
		}
		if (target == null && tickCount % 60 < 5 && getHealth() < getMaxHealth()) heal(1);
		if (target != null && apples > 0 && getHealth() < getMaxHealth() * (boss() ? 0.5f : 0.4f) && !isUsingItem()) {
			apples--;
			setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.GOLDEN_APPLE));
			startUsingItem(InteractionHand.OFF_HAND);
		}
		if (boss()) {
			bossBar();
			return;
		}
		if (target != null) return;
		if (who.role() != Person.Role.SOLDIER || random.nextInt(4) == 0) {
			for (WitherBoss w : world().getEntitiesOfClass(WitherBoss.class, getBoundingBox().inflate(22))) {
				if (scaredUntil < tickCount && random.nextInt(12) == 0) say(pick("WITHER", "RUN", "it saw us", "go go go"), 0);
				scare(w.position(), 60);
			}
		}
		switch (who.role()) {
			case SOLDIER -> {
				if (random.nextInt(4) == 0) hunt(16);
			}
			case BANDIT -> {
				if (random.nextInt(24) == 0) hunt(14);
				if (target == null && mark == null && tickCount > robAgainAt && Settings.on(Settings.Option.BANDITS_ATTACK)) {
					Player p = world().getNearestPlayer(this, 20);
					// Someone who only just arrived gets a minute to find their feet.
					if (p != null && fair(p) && p.tickCount > 1200 && hasLineOfSight(p)) {
						mark = p;
						markSince = tickCount;
						warnedTwice = false;
						say(pick("drop your stuff and walk away", "stop right there. empty your pockets", "that's far enough. drop something nice", "this is a robbery, " + p.getScoreboardName()), 0);
					}
				}
			}
			default -> {}
		}
	}

	/** Looks for a newcomer to pick on. */
	private void hunt(double range) {
		for (Bot b : Director.near(world(), position(), range)) {
			if (b.who.role() == Person.Role.NEWBIE && !b.doomed && b.isAlive() && hasLineOfSight(b)) {
				target = b;
				targetSince = tickCount;
				return;
			}
		}
	}

	// ---- fighting ----

	private void fight() {
		double d = distanceTo(target);
		boolean sees = hasLineOfSight(target);
		setShiftKeyDown(false);
		setPose(Pose.STANDING);
		if (boss()) tricks(d);
		if (d > 3.2 || !sees) {
			if (d < 7 && sees && Math.abs(target.getY() - getY()) < 1.2) {
				face(target.getEyePosition(), 40);
				zza = 1;
				setSpeed(SPRINT);
				if (horizontalCollision && onGround()) setJumping(true);
			} else {
				walkTo(target.position(), SPRINT, 12);
				if (onGround() && zza > 0 && random.nextInt(12) == 0) setJumping(true);
			}
			setSprinting(true);
		} else {
			face(target.getEyePosition(), 40);
			setSprinting(false);
			if (random.nextInt(18) == 0) strafe = -strafe;
			xxa = strafe * 0.7f;
			zza = d > 2.6 ? 0.8f : d < 1.6 ? -0.5f : 0;
			setSpeed(WALK);
			// Jump so the next hit lands on the way down, the way players do.
			if (attackIn < 7 && onGround() && random.nextInt(3) == 0) setJumping(true);
		}
		double reach = leaping ? 4 : 3;
		if (attackIn == 0 && sees && d <= reach && (!leaping || getDeltaMovement().y < 0)) {
			boolean crit = !onGround() && getDeltaMovement().y < 0 && !isInWater();
			float dealt = damage * (crit ? 1.35f : 1) * (0.85f + random.nextFloat() * 0.3f);
			ServerLevel level = world();
			if (leaping) {
				dealt = Math.min(18, damage + (float) fallDistance * 2.2f);
				level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, target.getX(), target.getY() + 0.2, target.getZ(), 1, 0, 0, 0, 0);
				sound(SoundEvents.MACE_SMASH_GROUND, 1);
				resetFallDistance();
				leaping = false;
			}
			swing(InteractionHand.MAIN_HAND);
			if (target.hurtServer(level, damageSources().mobAttack(this), dealt) && crit) {
				level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 12, 0.3, 0.4, 0.3, 0.2);
				sound(SoundEvents.PLAYER_ATTACK_CRIT, 1);
			} else sound(SoundEvents.PLAYER_ATTACK_STRONG, 1);
			attackIn = 11 + random.nextInt(who.role() == Person.Role.NEWBIE ? 14 : 6);
		} else if (attackIn == 0 && d < 4.5 && random.nextInt(10) == 0) {
			swing(InteractionHand.MAIN_HAND); // a miss
			attackIn = 6;
		}
	}

	/** Lakerek closes gaps with pearls and drops out of the air with a mace. */
	private void tricks(double d) {
		if (leaping && onGround() && getDeltaMovement().y <= 0 && fallDistance < 0.1 && tickCount > nextTrickAt - 60) leaping = false;
		if (tickCount < nextTrickAt || leaping) return;
		if (d > 9) {
			Vec3 spot = Director.floorNear(world(), target.getBlockX() + random.nextInt(5) - 2, target.getBlockY(), target.getBlockZ() + random.nextInt(5) - 2, 4, 6);
			if (spot != null) {
				swing(InteractionHand.MAIN_HAND);
				sound(SoundEvents.ENDER_PEARL_THROW, 0.5f);
				world().sendParticles(ParticleTypes.PORTAL, getX(), getY(0.5), getZ(), 40, 0.4, 0.8, 0.4, 0.4);
				teleportTo(spot.x, spot.y, spot.z);
				sound(SoundEvents.PLAYER_TELEPORT, 1);
				path = null;
			}
			nextTrickAt = tickCount + 90 + random.nextInt(60);
		} else if (onGround()) {
			Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
			Vec3 push = to.lengthSqr() < 0.01 ? Vec3.ZERO : to.scale(0.05);
			setDeltaMovement(push.x, 1.15, push.z);
			hurtMarked = true;
			leaping = true;
			attackIn = 0;
			nextTrickAt = tickCount + 110 + random.nextInt(70);
		}
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return !boss() && super.causeFallDamage(distance, multiplier, source);
	}

	private void bossBar() {
		if (target == null && awake) {
			Player p = world().getNearestPlayer(this, 40);
			if (p != null && fair(p)) {
				target = p;
				targetSince = tickCount;
			} else if (tickCount - targetSince > 20 * 60) {
				awake = false;
				setHealth(getMaxHealth());
			}
		}
		for (ServerPlayer p : world().players()) {
			if (awake && p.distanceToSqr(this) < 50 * 50) bar.addPlayer(p);
			else bar.removePlayer(p);
		}
	}

	/** Called when the temple bell rings, and when he is hit. */
	void wake() {
		if (!boss() || awake) return;
		awake = true;
		targetSince = tickCount;
		nextTrickAt = tickCount + 30;
		sound(SoundEvents.ENDER_DRAGON_GROWL, 0.7f);
		say(pick("who rang my bell?", "you came a long way to die", "this temple is mine"), 0);
	}

	/** Whether this bandit is waiting for someone to hand something over. */
	public boolean isRobbing() {
		return mark != null;
	}

	public boolean isAwake() {
		return awake;
	}

	private void rest() {
		setPose(Pose.STANDING);
		if (position().distanceToSqr(home) > 4) walkTo(home, WALK, 20);
		else glance();
		chatter();
	}

	private void flee() {
		if (scare == null) return;
		if (path == null || path.isDone()) {
			Vec3 away = position().subtract(scare).multiply(1, 0, 1);
			if (away.lengthSqr() < 0.1) away = new Vec3(1, 0, 0);
			away = away.normalize().yRot((random.nextFloat() - 0.5f) * 1.4f).scale(14);
			Vec3 spot = Director.floorNear(world(), Mth.floor(getX() + away.x), Mth.floor(getY()), Mth.floor(getZ() + away.z), 8, 10);
			if (spot != null) pathTo(spot);
		}
		setSprinting(true);
		step(SPRINT);
		if (onGround() && random.nextInt(10) == 0) setJumping(true);
	}

	// ---- robbing ----

	private void rob() {
		double d = distanceTo(mark);
		if (!fair(mark) || d > 34) {
			say(pick("yeah, run", "fast little thing", "next time"), 0);
			mark = null;
			robAgainAt = tickCount + 600;
			return;
		}
		ItemEntity paid = null;
		for (ItemEntity item : world().getEntitiesOfClass(ItemEntity.class, mark.getBoundingBox().inflate(6))) if (item.getAge() < 200) paid = item;
		if (paid != null) {
			walkTo(paid.position(), WALK, 10);
			if (distanceToSqr(paid) < 3) {
				take(paid, paid.getItem().getCount());
				bag.add(paid.getItem().copy());
				paid.discard();
				say(pick("pleasure doing business", "smart. now go", "good choice", "that'll do"), 5);
				for (Bot b : Director.near(world(), position(), 30)) {
					if (!b.band.equals(band)) continue;
					b.mark = null;
					b.robAgainAt = b.tickCount + 20 * 180;
				}
			}
			return;
		}
		int waited = tickCount - markSince;
		if (waited > 80 && !warnedTwice) {
			warnedTwice = true;
			say(pick("last chance", "I'm not asking again", "three... two..."), 0);
		}
		if (waited > 160) {
			target = mark;
			targetSince = tickCount;
			mark = null;
			return;
		}
		if (d > 5) walkTo(mark.position(), WALK, 12);
		else face(mark.getEyePosition(), 25);
		if (d <= 5 && random.nextInt(25) == 0) swing(InteractionHand.MAIN_HAND);
	}

	// ---- everyday life ----

	private void live() {
		chatter();
		setSprinting(false);
		if (follow != null) {
			if (tickCount > followUntil || !follow.isAlive() || follow.level() != level() || follow.distanceToSqr(this) > 60 * 60) {
				follow = null;
			} else if (follow.distanceToSqr(this) > 12) {
				walkTo(follow.position(), follow.distanceToSqr(this) > 64 ? SPRINT : WALK, 12);
				return;
			} else {
				face(follow.getEyePosition(), 15);
				return;
			}
		}
		if (path != null && !path.isDone()) {
			setShiftKeyDown(false);
			setPose(Pose.STANDING);
			step(who.role() == Person.Role.NEWBIE && getId() % 2 == 0 ? SPRINT : WALK);
			return;
		}
		if (idleUntil == 0) idleUntil = tickCount + 30 + random.nextInt(who.wander() > 6 ? 120 : 260);
		if (tickCount < idleUntil) {
			// Crouch at someone, or work on the block in front, the way bored players do.
			if (tickCount < bobUntil) {
				boolean down = tickCount / 4 % 2 == 0;
				setShiftKeyDown(down);
				setPose(down ? Pose.CROUCHING : Pose.STANDING);
			} else if (tickCount == bobUntil) {
				setShiftKeyDown(false);
				setPose(Pose.STANDING);
			}
			if (tickCount < swingUntil) work();
			else glance();
			return;
		}
		idleUntil = 0;
		int r = who.wander();
		boolean far = position().distanceToSqr(home) > (r + 12.0) * (r + 12.0);
		for (int i = 0; i < 4; i++) {
			int x = Mth.floor(home.x) + (far ? 0 : random.nextInt(2 * r + 1) - r), z = Mth.floor(home.z) + (far ? 0 : random.nextInt(2 * r + 1) - r);
			Vec3 spot = Director.floorNear(world(), x, Mth.floor(far ? home.y : getY()), z, 5, 6);
			if (spot != null && pathTo(spot)) return;
		}
	}

	private void glance() {
		if (random.nextInt(50) == 0) {
			Player p = world().getNearestPlayer(this, 12);
			List<Bot> others = Director.near(world(), position(), 8);
			lookingAt = p != null && !p.isSpectator() && random.nextInt(3) != 0 ? p : others.size() > 1 ? others.get(random.nextInt(others.size())) : null;
			if (lookingAt == this) lookingAt = null;
			if (lookingAt == null) face(getEyePosition().add(random.nextGaussian() * 6, random.nextGaussian(), random.nextGaussian() * 6), 90);
			else if (lookingAt instanceof Player && random.nextInt(3) == 0) bobUntil = tickCount + 24;
			else if (random.nextInt(4) == 0) swingUntil = tickCount + 40;
		}
		if (lookingAt != null && lookingAt.isAlive()) face(lookingAt.getEyePosition(), 12);
	}

	/** Hits the block in front, with the sound of it, without breaking anything. */
	private void work() {
		if (tickCount % 6 != 0) return;
		BlockPos at = BlockPos.containing(getEyePosition().add(getViewVector(1).scale(1.4)));
		BlockState state = level().getBlockState(at);
		if (state.isAir()) return;
		swing(InteractionHand.MAIN_HAND);
		level().playSound(null, at, state.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.4f, 0.6f);
	}

	private void sail(AbstractBoat boat) {
		if (tickCount > sailTurnAt) {
			sailTurnAt = tickCount + 100 + random.nextInt(200);
			strafe = random.nextInt(3) - 1;
		}
		boat.setYRot(boat.getYRot() + strafe * 0.8f);
		Vec3 ahead = Vec3.directionFromRotation(0, boat.getYRot()).scale(0.16);
		boat.setDeltaMovement(ahead.x, boat.getDeltaMovement().y, ahead.z);
		if (boat.horizontalCollision) boat.setYRot(boat.getYRot() + 40);
		setYRot(boat.getYRot());
		setYHeadRot(getYRot());
	}

	// ---- talking ----

	private void chatter() {
		if (tickCount < nextLineAt) return;
		nextLineAt = tickCount + 1000 + random.nextInt(2400);
		if (lines.isEmpty() || world().getNearestPlayer(this, 24) == null) return;
		say(lines.get(random.nextInt(lines.size())), 0);
		if (random.nextInt(3) != 0) return;
		for (Bot b : Director.near(world(), position(), 12)) {
			if (b == this || b.target != null) continue;
			b.say(pick("true", "lol", "nah", "fr", "you always say that", "facts", "who asked", "same"), 40 + random.nextInt(30));
			return;
		}
	}

	String pick(String... options) {
		return options[random.nextInt(options.length)];
	}

	void say(String line, int delay) {
		Talk.say(this, line, delay);
	}

	/** Does what a player asked in chat, if it is the kind of person who would. */
	boolean ask(Player player, boolean come) {
		if (!come) {
			boolean was = follow == player;
			follow = null;
			return was;
		}
		if (target != null || mark != null || who.role() == Person.Role.GUARD || who.role() == Person.Role.SOLDIER || boss() || who.role() == Person.Role.BANDIT) return false;
		follow = player;
		followUntil = tickCount + 20 * 180;
		return true;
	}

	// ---- moving ----

	private void sound(SoundEvent sound, float pitch) {
		level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, 1, pitch);
	}

	private void face(Vec3 at, float most) {
		double dx = at.x - getX(), dy = at.y - getEyeY(), dz = at.z - getZ();
		float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
		setYRot(Mth.approachDegrees(getYRot(), yaw, most));
		setXRot(Mth.approachDegrees(getXRot(), pitch, most));
		setYHeadRot(getYRot());
	}

	/** Finds a way with the game's own path finder. */
	private boolean pathTo(Vec3 goal) {
		nextPathAt = tickCount + 15 + random.nextInt(10);
		pathGoal = goal;
		stuckFor = 0;
		path = Director.findPath(this, goal);
		return path != null && path.getNodeCount() > 1;
	}

	private void walkTo(Vec3 goal, float speed, int every) {
		if (tickCount >= nextPathAt && (path == null || path.isDone() || pathGoal == null || pathGoal.distanceToSqr(goal) > 2)) {
			pathTo(goal);
			nextPathAt = tickCount + every + random.nextInt(5);
		}
		step(speed);
	}

	/** One tick along the path. */
	private void step(float speed) {
		if (path == null || path.isDone()) return;
		BlockPos node = path.getNextNodePos();
		double x = node.getX() + 0.5, z = node.getZ() + 0.5, flat = Math.hypot(x - getX(), z - getZ()), rise = node.getY() - getY();
		if (flat < 0.55 && Math.abs(rise) < 1.3) {
			path.advance();
			if (path.isDone()) return;
			node = path.getNextNodePos();
			x = node.getX() + 0.5;
			z = node.getZ() + 0.5;
			flat = Math.hypot(x - getX(), z - getZ());
			rise = node.getY() - getY();
		}
		face(new Vec3(x, getEyeY() - 0.15, z), 35);
		zza = 1;
		setSpeed(speed);
		if (onGround() && rise > 0.6 && flat < 1.6 || horizontalCollision && onGround()) setJumping(true);
		if (tickCount % 20 == 0) {
			if (position().distanceToSqr(lastSpot) < 0.3 && ++stuckFor >= 2) path = null;
			lastSpot = position();
		}
	}
}
