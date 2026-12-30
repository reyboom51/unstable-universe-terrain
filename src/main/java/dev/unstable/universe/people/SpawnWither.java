package dev.unstable.universe.people;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.phys.Vec3;

/** One of the withers that haunt spawn. It stays outside Cindercrest's walls and never leaves the wasteland. */
final class SpawnWither extends WitherBoss {
	private static final int NEAR = 46, FAR = 105;

	SpawnWither(ServerLevel level) {
		super(EntityType.WITHER, level);
	}

	private static double out(Vec3 p) {
		return Math.hypot(p.x, p.z);
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public void checkDespawn() {}

	/** Its health bar only shows to people who are close, or three of them would cover the screen all the time. */
	@Override
	public void startSeenByPlayer(ServerPlayer player) {}

	@Override
	public void setTarget(LivingEntity target) {
		super.setTarget(target != null && (out(target.position()) < 34 || out(target.position()) > FAR) ? null : target);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % 20 == 0) {
			for (ServerPlayer p : level.players()) {
				if (p.distanceToSqr(this) < 30 * 30) super.startSeenByPlayer(p);
				else super.stopSeenByPlayer(p);
			}
		}
		if (getTarget() != null && out(getTarget().position()) < 34) setTarget(null);
		double d = out(position());
		if (d > NEAR && d < FAR || d < 0.1) return;
		double push = (d <= NEAR ? 0.08 : -0.08) / d;
		setDeltaMovement(getDeltaMovement().add(getX() * push, 0, getZ() * push));
	}
}
