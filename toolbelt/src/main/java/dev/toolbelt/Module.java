package dev.toolbelt;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.UnaryOperator;

/** One row in the menu. To add a feature, add a Module to Toolbelt.MODULES and its texts to en_us.json. */
public record Module(String id, BooleanSupplier isOn, Consumer<Boolean> setOn, IntSupplier color, UnaryOperator<Screen> settings) {
	public Component title() {
		return Component.translatable("toolbelt." + id);
	}

	public Component description() {
		return Component.translatable("toolbelt." + id + ".description");
	}
}
