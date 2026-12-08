package dev.keymacro;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import org.lwjgl.glfw.GLFW;

public class KeyMacroScreen extends Screen {
	private final Screen parent;
	private Button firstButton;
	private Button secondButton;
	/** 0 = not listening, 1 = waiting for first key, 2 = waiting for second key. */
	private int listening = 0;

	public KeyMacroScreen(Screen parent) {
		super(Component.translatable("keymacro.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int x = this.width / 2 - 100;
		int y = this.height / 2 - 36;
		firstButton = addRenderableWidget(Button.builder(Component.empty(), b -> { listening = 1; refresh(); })
				.bounds(x, y, 200, 20).build());
		secondButton = addRenderableWidget(Button.builder(Component.empty(), b -> { listening = 2; refresh(); })
				.bounds(x, y + 26, 200, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(x, y + 64, 200, 20).build());
		refresh();
	}

	private void refresh() {
		KeyMacroConfig c = KeyMacroConfig.INSTANCE;
		firstButton.setMessage(listening == 1 ? Component.translatable("keymacro.settings.listening")
				: Component.translatable("keymacro.settings.first", KeyMacroConfig.key(c.firstKey).getDisplayName()));
		secondButton.setMessage(listening == 2 ? Component.translatable("keymacro.settings.listening")
				: Component.translatable("keymacro.settings.second", KeyMacroConfig.key(c.secondKey).getDisplayName()));
	}

	private void assign(InputConstants.Key key) {
		if (listening == 1) KeyMacroConfig.INSTANCE.firstKey = key.getName();
		else if (listening == 2) KeyMacroConfig.INSTANCE.secondKey = key.getName();
		listening = 0;
		KeyMacroConfig.save();
		refresh();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening != 0) {
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				listening = 0;
				refresh();
			} else {
				assign(InputConstants.getKey(event));
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (listening != 0) {
			assign(InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 70, 0xFFFFFFFF);
		graphics.drawCenteredString(this.font, Component.translatable("keymacro.settings.help"),
				this.width / 2, this.height / 2 - 54, 0xFFAAAAAA);
	}

	@Override
	public void onClose() {
		KeyMacroConfig.save();
		this.minecraft.setScreen(parent);
	}
}
