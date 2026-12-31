package dev.aimslowdown;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** A slider over whole numbers. */
public class IntSlider extends AbstractSliderButton {
	private final int min, max;
	private final IntFunction<Component> label;
	private final IntConsumer onChange;

	public IntSlider(int x, int y, int width, int min, int max, int value, IntFunction<Component> label, IntConsumer onChange) {
		super(x, y, width, 20, CommonComponents.EMPTY, (value - min) / (double) (max - min));
		this.min = min;
		this.max = max;
		this.label = label;
		this.onChange = onChange;
		updateMessage();
	}

	private int current() {
		return Mth.clamp((int) Math.round(min + value * (max - min)), min, max);
	}

	@Override
	protected void updateMessage() {
		setMessage(label.apply(current()));
	}

	@Override
	protected void applyValue() {
		onChange.accept(current());
	}
}
