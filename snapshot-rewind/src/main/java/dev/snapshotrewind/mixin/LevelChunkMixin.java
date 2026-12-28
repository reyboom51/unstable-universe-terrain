package dev.snapshotrewind.mixin;

import dev.snapshotrewind.SnapshotManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public class LevelChunkMixin {
	/** Notes what a block was, right before it changes for the first time since the snapshot. */
	@Inject(method = "setBlockState", at = @At("HEAD"))
	private void snapshotrewind$beforeChange(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> cir) {
		LevelChunk chunk = (LevelChunk) (Object) this;
		if (chunk.level instanceof ServerLevel level) SnapshotManager.beforeBlockChange(level, chunk, pos, state);
	}

	/** World generation finishing off a fresh chunk isn't something to undo. */
	@Inject(method = "postProcessGeneration", at = @At("HEAD"))
	private void snapshotrewind$generationStart(ServerLevel level, CallbackInfo ci) {
		SnapshotManager.finishingGeneration = true;
	}

	@Inject(method = "postProcessGeneration", at = @At("RETURN"))
	private void snapshotrewind$generationEnd(ServerLevel level, CallbackInfo ci) {
		SnapshotManager.finishingGeneration = false;
	}
}
