package dev.snapshotrewind.mixin;

import dev.snapshotrewind.SnapshotManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {
	/** Every newly spawned entity passes here; entities loaded from disk or world generation don't. */
	@Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
	private void snapshotrewind$onSpawn(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (!SnapshotManager.onEntitySpawn(entity)) cir.setReturnValue(false);
	}
}
