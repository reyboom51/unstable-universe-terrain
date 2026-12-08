package dev.keymacro.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftInvoker {
	/** Vanilla's per-tick keybind handler (hotbar, drop, attack, use, swap, inventory...). */
	@Invoker("handleKeybinds")
	void keymacro$handleKeybinds();
}
