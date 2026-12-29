package dev.lumoth;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD blocks around; right-click one to turn it on or off. */
public class HudScreen extends Screen {
	private final Screen parent;
	private HudPart held;
	private double grabX, grabY;
	private boolean snapX, snapY;

	public HudScreen(Screen parent) {
		super(Component.literal("Move HUD"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		addRenderableWidget(new LumothButton(width / 2 - 104, height - 24, 100, 18, "Reset", () -> {
			for (HudPart part : HudPart.values()) part.reset();
		}));
		addRenderableWidget(new LumothButton(width / 2 + 4, height - 24, 100, 18, "Done", this::onClose));
	}

	private HudPart under(double x, double y) {
		HudPart[] parts = HudPart.values();
		for (int i = parts.length - 1; i >= 0; i--) if (Hud.box(parts[i], width, height, true).has(x, y)) return parts[i];
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (super.mouseClicked(event, twice)) return true;
		HudPart part = under(event.x(), event.y());
		if (part == null) return false;
		if (event.button() == 1) {
			part.on = !part.on;
		} else if (event.button() == 0) {
			held = part;
			Hud.Box b = Hud.box(part, width, height, true);
			grabX = event.x() - b.x();
			grabY = event.y() - b.y();
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (held == null) return super.mouseDragged(event, dx, dy);
		move(held, event.x() - grabX, event.y() - grabY);
		return true;
	}

	/** Puts a block's top left corner at x, y; it sticks lightly to the middle of the screen. */
	public void move(HudPart part, double x, double y) {
		Hud.Box b = Hud.box(part, width, height, true);
		float freeX = Math.max(1, width - 6 - b.w()), freeY = Math.max(1, height - 6 - b.h());
		snapX = Math.abs(x + b.w() / 2 - width / 2f) < 4;
		snapY = Math.abs(y + b.h() / 2 - height / 2f) < 4;
		part.x = snapX ? .5f : Math.clamp((float) (x - 3) / freeX, 0f, 1f);
		part.y = snapY ? .5f : Math.clamp((float) (y - 3) / freeY, 0f, 1f);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		held = null;
		return super.mouseReleased(event);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		if (minecraft.level == null) Art.scene(g, width, height, mouseX, mouseY, false, 1);
		g.fill(0, 0, width, height, 0x7307050A);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		int line = Art.alpha(Config.theme.second, .6f);
		if (held != null && snapX) g.fill(width / 2, 0, width / 2 + 1, height, line);
		if (held != null && snapY) g.fill(0, height / 2, width, height / 2 + 1, line);
		HudPart hover = held != null ? held : under(mouseX, mouseY);
		for (HudPart part : HudPart.values()) {
			Hud.Box b = Hud.box(part, width, height, true);
			int x = (int) b.x(), y = (int) b.y(), r = Math.round(b.x() + b.w()), d = Math.round(b.y() + b.h());
			Hud.draw(g, part, true);
			if (!part.on) g.fill(x, y, r, d, 0xB307050A);
			int c = part == hover ? Config.theme.main : Art.alpha(Config.theme.second, part.on ? .55f : .25f);
			g.fill(x - 1, y - 1, r + 1, y, c);
			g.fill(x - 1, d, r + 1, d + 1, c);
			g.fill(x - 1, y, x, d, c);
			g.fill(r, y, r + 1, d, c);
		}
		g.drawCenteredString(font, hover == null ? "Drag to move. Right-click to turn on or off." : hover.label + (hover.on ? "" : " (off)"), width / 2, 10, 0xFFF1ECF6);
		super.render(g, mouseX, mouseY, delta);
	}

	@Override
	public void onClose() {
		Config.save();
		minecraft.setScreen(parent);
	}
}
