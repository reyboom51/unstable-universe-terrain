package dev.aimslowdown;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Every entity in the game (mods included), each with an on/off button and its own slowdown. */
public class EntityScreen extends Screen {
	private final Screen parent;
	private String search = "";
	private EntityList list;

	public EntityScreen(Screen parent) {
		super(Component.translatable("aimslowdown.entities.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		AimConfig c = AimConfig.INSTANCE;
		int x = width / 2 - 154;
		EditBox box = new EditBox(font, x, 22, 308, 18, Component.translatable("aimslowdown.search"));
		box.setHint(Component.translatable("aimslowdown.search"));
		box.setValue(search);
		box.setResponder(s -> {
			search = s;
			list.fill();
			list.setScrollAmount(0);
		});
		addRenderableWidget(box);
		list = addRenderableWidget(new EntityList(minecraft, width, height - 46 - 58, 46));
		int y = height - 52;
		addBulk("aimslowdown.all", x, y, () -> c.setAll(t -> true));
		addBulk("aimslowdown.none", x + 78, y, () -> c.setAll(t -> false));
		addBulk("aimslowdown.monsters", x + 156, y, () -> c.setAll(t -> t.getCategory() == MobCategory.MONSTER));
		addBulk("aimslowdown.reset", x + 234, y, () -> {
			c.entities.clear();
			c.customSlowdown.clear();
			c.changed();
		});
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 26, 200, 20).build());
	}

	private void addBulk(String key, int x, int y, Runnable action) {
		addRenderableWidget(Button.builder(Component.translatable(key), b -> {
			action.run();
			list.fill();
		}).bounds(x, y, 74, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		AimConfig.save();
	}

	private class EntityList extends ContainerObjectSelectionList<Row> {
		EntityList(Minecraft mc, int width, int height, int y) {
			super(mc, width, height, y, 24);
			fill();
		}

		void fill() {
			String wanted = search.trim().toLowerCase(Locale.ROOT);
			replaceEntries(BuiltInRegistries.ENTITY_TYPE.stream()
					.filter(t -> t.getDescription().getString().toLowerCase(Locale.ROOT).contains(wanted) || AimConfig.id(t).contains(wanted))
					.sorted(Comparator.comparing(t -> t.getDescription().getString()))
					.map(Row::new).toList());
		}

		@Override
		public int getRowWidth() {
			return 308;
		}
	}

	private class Row extends ContainerObjectSelectionList.Entry<Row> {
		private final Component name;
		private final Button toggle;
		private final IntSlider slider;

		Row(EntityType<?> type) {
			AimConfig c = AimConfig.INSTANCE;
			String id = AimConfig.id(type);
			name = type.getDescription();
			slider = new IntSlider(0, 0, 110, 0, AimConfig.MAX_SLOWDOWN, c.customSlowdown.getOrDefault(id, 0),
					v -> v == 0 ? Component.translatable("aimslowdown.same") : Component.translatable("aimslowdown.custom", v), v -> {
				// All the way left means "use the main slowdown".
				if (v == 0) c.customSlowdown.remove(id);
				else c.customSlowdown.put(id, v);
				c.changed();
			});
			slider.active = c.isOn(type);
			toggle = Button.builder(CommonComponents.optionStatus(c.isOn(type)), b -> {
				c.entities.put(id, !c.isOn(type));
				c.changed();
				b.setMessage(CommonComponents.optionStatus(c.isOn(type)));
				slider.active = c.isOn(type);
			}).bounds(0, 0, 40, 20).build();
		}

		@Override
		public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
			int right = getContentRight(), y = getContentY();
			graphics.drawString(font, font.plainSubstrByWidth(name.getString(), getContentWidth() - 160), getContentX(), y + 6,
					slider.active ? 0xFFFFFFFF : 0xFF888888);
			toggle.setPosition(right - 154, y);
			slider.setPosition(right - 110, y);
			toggle.render(graphics, mouseX, mouseY, delta);
			slider.render(graphics, mouseX, mouseY, delta);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.<AbstractWidget>of(toggle, slider);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.<AbstractWidget>of(toggle, slider);
		}
	}
}
