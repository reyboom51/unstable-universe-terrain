package dev.keymacro.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftInvoker {
	/** Vanilla's per-tick keybind handler (hotbar, drop, attack, use, swap, inventory...). */
	@Invoker("handleKeybinds")
	void keymacro$handleKeybinds();

	/** Same as a left click: hit the entity / start breaking the block you're looking at. */
	@Invoker("startAttack")
	boolean keymacro$startAttack();

	/** Same as a right click. */
	@Invoker("startUseItem")
	void keymacro$startUseItem();
}
