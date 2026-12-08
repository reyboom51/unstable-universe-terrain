package dev.keymacro.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiPlayerGameMode.class)
public interface GameModeInvoker {
	/** Sends the selected hotbar slot to the server now if it changed. */
	@Invoker("ensureHasSentCarriedItem")
	void keymacro$ensureHasSentCarriedItem();
}
