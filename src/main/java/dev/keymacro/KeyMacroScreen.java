package dev.keymacro;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class KeyMacroScreen extends Screen {
	private final Screen parent;
	/** Index of the step waiting for input, or -1. */
	private int listening = -1;

	public KeyMacroScreen(Screen parent) {
		super(Component.translatable("keymacro.settings.title"));
		this.parent = parent;
	}

	private List<String> steps() {
		return KeyMacroConfig.INSTANCE.steps;
	}

	@Override
	protected void init() {
		List<String> steps = steps();
		int x = this.width / 2 - 110;
		int y = top();
		for (int i = 0; i < steps.size(); i++) {
			final int index = i;
			Component label = listening == i
					? Component.translatable("keymacro.settings.listening")
					: Component.translatable("keymacro.settings.step", i + 1, KeyMacroConfig.describe(steps.get(i)));
			addRenderableWidget(Button.builder(label, b -> { listening = index; rebuildWidgets(); })
					.bounds(x, y + i * 24, 196, 20).build());
			Button remove = addRenderableWidget(Button.builder(Component.literal("X"), b -> {
				steps().remove(index);
				listening = -1;
				KeyMacroConfig.save();
				rebuildWidgets();
			}).bounds(x + 200, y + i * 24, 20, 20).build());
			remove.active = steps.size() > 1;
		}
		int by = y + steps.size() * 24 + 6;
		Button add = addRenderableWidget(Button.builder(Component.translatable("keymacro.settings.add"), b -> {
			steps().add("attack");
			listening = steps().size() - 1;
			rebuildWidgets();
		}).bounds(x, by, 108, 20).build());
		add.active = steps.size() < KeyMacroConfig.MAX_STEPS;
		addRenderableWidget(Button.builder(Component.translatable("keymacro.settings.reset"), b -> {
			KeyMacroConfig.INSTANCE.steps = KeyMacroConfig.defaultSteps();
			KeyMacroConfig.INSTANCE.delayTicks = 1;
			listening = -1;
			KeyMacroConfig.save();
			rebuildWidgets();
		}).bounds(x + 112, by, 108, 20).build());
		addRenderableWidget(Button.builder(
				Component.translatable("keymacro.settings.delay", KeyMacroConfig.INSTANCE.delayTicks), b -> {
					KeyMacroConfig c = KeyMacroConfig.INSTANCE;
					c.delayTicks = c.delayTicks >= KeyMacroConfig.MAX_DELAY ? 0 : c.delayTicks + 1;
					KeyMacroConfig.save();
					rebuildWidgets();
				}).bounds(x, by + 26, 220, 20).build());
		KeyMacroConfig cfg = KeyMacroConfig.INSTANCE;
		addRenderableWidget(Button.builder(slotLabel("keymacro.settings.lungespear", cfg.lungeSpearSlot, "keymacro.settings.auto"), b -> {
			cfg.lungeSpearSlot = (cfg.lungeSpearSlot + 1) % 10;
			KeyMacroConfig.save();
			rebuildWidgets();
		}).bounds(x, by + 58, 108, 20).build());
		addRenderableWidget(Button.builder(slotLabel("keymacro.settings.lungecarrier", cfg.lungeCarrierSlot, "keymacro.settings.held"), b -> {
			cfg.lungeCarrierSlot = (cfg.lungeCarrierSlot + 1) % 10;
			KeyMacroConfig.save();
			rebuildWidgets();
		}).bounds(x + 112, by + 58, 108, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(x, by + 86, 220, 20).build());
	}

	private static Component slotLabel(String key, int slot, String zeroKey) {
		return Component.translatable(key, slot == 0 ? Component.translatable(zeroKey) : Component.literal(String.valueOf(slot)));
	}

	private int top() {
		int total = steps().size() * 24 + 118;
		return Math.max(52, (this.height - total) / 2);
	}

	private void assign(String step) {
		if (listening >= 0 && listening < steps().size()) {
			steps().set(listening, step);
			KeyMacroConfig.save();
		}
		listening = -1;
		rebuildWidgets();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening >= 0) {
			int k = event.key();
			if (k == GLFW.GLFW_KEY_ESCAPE) {
				listening = -1;
				rebuildWidgets();
			} else if (k >= GLFW.GLFW_KEY_1 && k <= GLFW.GLFW_KEY_9) {
				assign("slot:" + (k - GLFW.GLFW_KEY_1 + 1));
			} else {
				assign(InputConstants.getKey(event).getName());
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (listening >= 0) {
			int b = event.button();
			if (b == GLFW.GLFW_MOUSE_BUTTON_LEFT) assign("attack");
			else if (b == GLFW.GLFW_MOUSE_BUTTON_RIGHT) assign("use");
			else assign(InputConstants.Type.MOUSE.getOrCreate(b).getName());
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, top() - 40, 0xFFFFFFFF);
		graphics.drawCenteredString(this.font, Component.translatable("keymacro.settings.help1"),
				this.width / 2, top() - 26, 0xFFAAAAAA);
		graphics.drawCenteredString(this.font, Component.translatable("keymacro.settings.help2"),
				this.width / 2, top() - 14, 0xFFAAAAAA);
		int by = top() + steps().size() * 24 + 6;
		graphics.drawCenteredString(this.font, Component.translatable("keymacro.settings.lungetitle"),
				this.width / 2, by + 48, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		KeyMacroConfig.save();
		this.minecraft.setScreen(parent);
	}
}
