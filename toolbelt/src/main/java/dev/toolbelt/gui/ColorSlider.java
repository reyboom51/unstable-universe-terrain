package dev.toolbelt.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;

/** A slider whose track shows the color each position gives. */
class ColorSlider extends FlatButton {
	private static final int TRACK_Y = 11, TRACK_HEIGHT = 7;
	private final int max;
	private final String unit;
	private final IntSupplier get;
	private final IntConsumer set;
	private final IntUnaryOperator colorAt;

	ColorSlider(int x, int y, int width, Component name, int max, String unit, IntSupplier get, IntConsumer set, IntUnaryOperator colorAt) {
		super(x, y, width, 20, name, () -> {});
		this.max = max;
		this.unit = unit;
		this.get = get;
		this.set = set;
		this.colorAt = colorAt;
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
		var font = Minecraft.getInstance().font;
		g.drawString(font, getMessage(), getX(), getY(), Ui.MUTED, false);
		String value = get.getAsInt() + unit;
		g.drawString(font, value, getRight() - font.width(value), getY(), Ui.TEXT, false);
		int y = getY() + TRACK_Y;
		for (int i = 0; i < width; i++) {
			int inset = Math.max(0, 2 - Math.min(i, width - 1 - i));
			g.fill(getX() + i, y + inset, getX() + i + 1, y + TRACK_HEIGHT - inset, colorAt.applyAsInt(Math.round(i * max / (width - 1f))));
		}
		int knob = getX() + Math.round(get.getAsInt() * (width - 5) / (float) max);
		Ui.round(g, knob - 1, y - 3, 7, TRACK_HEIGHT + 6, 2, isHoveredOrFocused() ? 0xFF000000 : 0xC0000000);
		Ui.round(g, knob, y - 2, 5, TRACK_HEIGHT + 4, 2, 0xFFFFFFFF);
	}

	private void setFromMouse(double mouseX) {
		set.accept(Mth.clamp((int) Math.round((mouseX - getX() - 2.5) * max / (width - 5)), 0, max));
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		setFromMouse(event.x());
	}

	@Override
	protected void onDrag(MouseButtonEvent event, double dx, double dy) {
		setFromMouse(event.x());
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!event.isLeft() && !event.isRight()) return false;
		set.accept(Mth.clamp(get.getAsInt() + (event.isLeft() ? -1 : 1), 0, max));
		return true;
	}

	@Override
	protected MutableComponent createNarrationMessage() {
		return wrapDefaultNarrationMessage(CommonComponents.optionNameValue(getMessage(), Component.literal(get.getAsInt() + unit)));
	}
}
