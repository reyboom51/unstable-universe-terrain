package dev.toolbelt.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** An on/off switch that slides. */
class Switch extends FlatButton {
	private static final float SLIDE_MILLIS = 140;
	private final BooleanSupplier isOn;
	private final IntSupplier color;
	private float position;
	private long lastFrame = Util.getMillis();

	Switch(int x, int y, Component name, BooleanSupplier isOn, Consumer<Boolean> setOn, IntSupplier color) {
		super(x, y, 26, 14, name, () -> setOn.accept(!isOn.getAsBoolean()));
		this.isOn = isOn;
		this.color = color;
		position = isOn.getAsBoolean() ? 1 : 0;
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
		long now = Util.getMillis();
		float step = (now - lastFrame) / SLIDE_MILLIS;
		lastFrame = now;
		position = Mth.clamp(position + (isOn.getAsBoolean() ? step : -step), 0, 1);
		float eased = position * position * (3 - 2 * position);
		if (isHoveredOrFocused()) Ui.round(g, getX() - 1, getY() - 1, width + 2, height + 2, 7, 0x50FFFFFF);
		Ui.round(g, getX(), getY(), width, height, 7, Ui.mix(Ui.TRACK, color.getAsInt(), eased));
		Ui.round(g, getX() + 2 + Math.round(eased * 12), getY() + 2, 10, 10, 5, 0xFFFFFFFF);
	}

	@Override
	protected MutableComponent createNarrationMessage() {
		return wrapDefaultNarrationMessage(CommonComponents.optionNameValue(getMessage(), CommonComponents.optionStatus(isOn.getAsBoolean())));
	}
}
