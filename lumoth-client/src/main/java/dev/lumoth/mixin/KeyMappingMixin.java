package dev.lumoth.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lumoth.Hud;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only counts clicks for the CPS display; it never presses anything. */
@Mixin(KeyMapping.class)
public class KeyMappingMixin {
	@Inject(method = "click", at = @At("HEAD"))
	private static void lumoth$count(InputConstants.Key key, CallbackInfo ci) {
		var options = Minecraft.getInstance().options;
		if (options == null) return;
		if (options.keyAttack.saveString().equals(key.getName())) Hud.clicked(true);
		if (options.keyUse.saveString().equals(key.getName())) Hud.clicked(false);
	}
}
