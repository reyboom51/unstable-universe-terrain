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
	/** Index of the step waiting for a key, or -1. */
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
					: Component.translatable("keymacro.settings.step", i + 1, KeyMacroConfig.key(steps.get(i)).getDisplayName());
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
			steps().add("key.keyboard.1");
			listening = steps().size() - 1;
			rebuildWidgets();
		}).bounds(x, by, 108, 20).build());
		add.active = steps.size() < KeyMacroConfig.MAX_STEPS;
		addRenderableWidget(Button.builder(Component.translatable("keymacro.settings.reset"), b -> {
			KeyMacroConfig.INSTANCE.steps = KeyMacroConfig.defaultSteps();
			listening = -1;
			KeyMacroConfig.save();
			rebuildWidgets();
		}).bounds(x + 112, by, 108, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(x, by + 26, 220, 20).build());
	}

	private int top() {
		int total = steps().size() * 24 + 58;
		return Math.max(48, (this.height - total) / 2);
	}

	private void assign(InputConstants.Key key) {
		if (listening >= 0 && listening < steps().size()) {
			steps().set(listening, key.getName());
			KeyMacroConfig.save();
		}
		listening = -1;
		rebuildWidgets();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening >= 0) {
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				listening = -1;
				rebuildWidgets();
			} else {
				assign(InputConstants.getKey(event));
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (listening >= 0) {
			assign(InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, top() - 34, 0xFFFFFFFF);
		graphics.drawCenteredString(this.font, Component.translatable("keymacro.settings.help"),
				this.width / 2, top() - 18, 0xFFAAAAAA);
	}

	@Override
	public void onClose() {
		KeyMacroConfig.save();
		this.minecraft.setScreen(parent);
	}
}
