package dev.aimslowdown;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
	private final Screen parent;

	public SettingsScreen(Screen parent) {
		super(Component.translatable("aimslowdown.title"));
		this.parent = parent;
	}

	private static Component enabledLabel() {
		return Component.translatable("aimslowdown.enabled", CommonComponents.optionStatus(AimConfig.INSTANCE.enabled));
	}

	@Override
	protected void init() {
		AimConfig c = AimConfig.INSTANCE;
		int x = width / 2 - 110, y = top();
		addRenderableWidget(Button.builder(enabledLabel(), b -> {
			c.enabled = !c.enabled;
			b.setMessage(enabledLabel());
		}).bounds(x, y, 220, 20).build());
		addRenderableWidget(new IntSlider(x, y + 24, 220, 0, AimConfig.MAX_SLOWDOWN, c.slowdown,
				v -> Component.translatable("aimslowdown.slowdown", v), v -> { c.slowdown = v; c.changed(); }));
		addRenderableWidget(new IntSlider(x, y + 48, 220, AimConfig.MIN_RANGE, AimConfig.MAX_RANGE, c.range,
				v -> Component.translatable("aimslowdown.range", v), v -> c.range = v));
		addRenderableWidget(Button.builder(Component.translatable("aimslowdown.entities"),
				b -> minecraft.setScreen(new EntityScreen(this))).bounds(x, y + 72, 220, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x, y + 104, 220, 20).build());
	}

	private int top() {
		return Math.max(48, height / 2 - 50);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, title, width / 2, top() - 34, 0xFFFFFFFF);
		graphics.drawCenteredString(font, Component.translatable("aimslowdown.help"), width / 2, top() - 18, 0xFFAAAAAA);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		AimConfig.save();
	}
}
