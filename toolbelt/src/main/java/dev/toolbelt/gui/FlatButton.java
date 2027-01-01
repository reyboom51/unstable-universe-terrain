package dev.toolbelt.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A plain clickable area in this mod's style. */
class FlatButton extends AbstractWidget {
	private final Runnable action;

	FlatButton(int x, int y, int width, int height, Component message, Runnable action) {
		super(x, y, width, height, message);
		this.action = action;
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
		var font = Minecraft.getInstance().font;
		Ui.round(g, getX(), getY(), width, height, 4, isHoveredOrFocused() ? Ui.CARD_HOVER : Ui.CARD);
		g.drawString(font, getMessage(), getX() + (width - font.width(getMessage())) / 2, getY() + (height - 8) / 2, Ui.TEXT, false);
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		action.run();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!isActive() || !event.isSelection()) return false;
		playDownSound(Minecraft.getInstance().getSoundManager());
		action.run();
		return true;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
