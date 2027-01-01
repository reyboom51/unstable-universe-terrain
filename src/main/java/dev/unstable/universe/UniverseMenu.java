package dev.unstable.universe;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

import dev.unstable.universe.gen.Landmark;
import dev.unstable.universe.gen.UnderRegion;

/** The /unstable screen. It is an ordinary chest screen, so players on a server need nothing installed. */
public final class UniverseMenu extends ChestMenu {
	public enum Page { HOME, REGIONS, FAR_LANDS, UNDERWORLD, LANDMARKS, BUILDS, SETTINGS }

	private static final int ROWS = 6;

	private record Button(ItemStack icon, Consumer<ServerPlayer> action) {}

	private final Button[] buttons;

	private UniverseMenu(int id, Inventory inventory, SimpleContainer screen, Button[] buttons) {
		super(MenuType.GENERIC_9x6, id, inventory, screen, ROWS);
		this.buttons = buttons;
	}

	public static void open(ServerPlayer player, Page page) {
		Button[] buttons = build(page);
		SimpleContainer screen = new SimpleContainer(ROWS * 9);
		for (int i = 0; i < buttons.length; i++) {
			screen.setItem(i, buttons[i] != null ? buttons[i].icon : filler());
		}
		String title = switch (page) {
			case HOME -> "Unstable Universe";
			case REGIONS -> "Regions";
			case FAR_LANDS -> "The Far Lands";
			case UNDERWORLD -> "The Underworld";
			case LANDMARKS -> "Landmarks";
			case BUILDS -> "My builds";
			case SETTINGS -> "World settings";
		};
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new UniverseMenu(id, inventory, screen, buttons), Component.literal(title)));
	}

	/** Every click is a button press; nothing can be taken out or put in. */
	@Override
	public void clicked(int slot, int mouse, ClickType type, Player player) {
		if (type == ClickType.PICKUP && slot >= 0 && slot < buttons.length && buttons[slot] != null && player instanceof ServerPlayer sp) {
			if (!UnstableUniverse.OPERATOR.test(sp.createCommandSourceStack())) {
				sp.closeContainer();
				return;
			}
			buttons[slot].action.accept(sp);
			return;
		}
		sendAllDataToRemote();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	private static ItemStack icon(Item item, String name, ChatFormatting color, String... lore) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withItalic(false).withColor(color)));
		List<Component> lines = new ArrayList<>();
		for (String line : lore) lines.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
		if (!lines.isEmpty()) stack.set(DataComponents.LORE, new ItemLore(lines));
		return stack;
	}

	private static ItemStack filler() {
		ItemStack stack = new ItemStack(Items.BLACK_STAINED_GLASS_PANE);
		stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, new LinkedHashSet<>()));
		return stack;
	}

	private static Button go(Item item, String place, String name, String about) {
		return new Button(icon(item, name, ChatFormatting.AQUA, about, "Click to travel"), player -> {
			player.closeContainer();
			String problem = UnstableUniverse.travel(player, place);
			if (problem != null) player.sendSystemMessage(Component.literal(problem).withStyle(ChatFormatting.RED));
		});
	}

	private static Button page(Item item, Page page, String name, String about) {
		return new Button(icon(item, name, ChatFormatting.GOLD, about), player -> open(player, page));
	}

	/** Lays buttons out in rows of seven, one slot in from the edge. */
	private static void fill(Button[] out, List<Button> list) {
		for (int i = 0; i < list.size(); i++) out[10 + i / 7 * 9 + i % 7] = list.get(i);
	}

	private static Button[] build(Page page) {
		Button[] out = new Button[ROWS * 9];
		if (page != Page.HOME) out[49] = page(Items.ARROW, Page.HOME, "Back", "To the first page");
		switch (page) {
			case HOME -> {
				out[20] = page(Items.COMPASS, Page.REGIONS, "Regions", "Seas, mist, mountains and the Sky");
				out[22] = page(Items.GRASS_BLOCK, Page.FAR_LANDS, "The Far Lands", "19 zones past 12,550,821");
				out[24] = page(Items.SOUL_LANTERN, Page.UNDERWORLD, "The Underworld", "Six regions below the Nether");
				out[30] = page(Items.BELL, Page.LANDMARKS, "Landmarks", "Big builds, and the people who live there");
				out[31] = page(Items.BRICKS, Page.BUILDS, "My builds", "Your builds, placed or listed in places.txt");
				out[32] = page(Items.COMPARATOR, Page.SETTINGS, "World settings", "Switch regions and rules on or off");
			}
			case REGIONS -> fill(out, List.of(
					go(Items.FEATHER, "sky", "The Sky", "Floating islands. Also reached above y 500"),
					go(Items.WATER_BUCKET, "great_sea", "The Great Sea", "An ocean ring at 300,000"),
					go(Items.SNOWBALL, "mist", "The Mist", "Frozen land at 1,000,000"),
					go(Items.STONE, "amplified", "Amplified belt", "Stretched mountains from 62,000"),
					go(Items.POPPY, "spoke_flowerfield", "Flower fields", "The Spokelands, first band"),
					go(Items.NETHER_WART, "spoke_wartsfield", "Wart fields", "The Spokelands, second band"),
					go(Items.FISHING_ROD, "orbitals", "Orbital array", "100 strike cannon stations")));
			case FAR_LANDS -> fill(out, List.of(
					go(Items.STONE, "far_normal", "The Wall", "Classic Far Lands"),
					go(Items.OAK_SAPLING, "far_floating", "Floating shelves", "Land without ground"),
					go(Items.POINTED_DRIPSTONE, "far_spikes", "Spikes", "Needles up to the clouds"),
					go(Items.REPEATER, "far_repeating", "Repeating", "One chunk, forever"),
					go(Items.CHERRY_SAPLING, "far_cherry", "Cherry walls", "Far Lands in bloom"),
					go(Items.GRASS_BLOCK, "far_grasshills", "Grass hills", "Huge rolling hills"),
					go(Items.SANDSTONE, "far_sandhills", "Sand hills", "Huge dunes"),
					go(Items.SAND, "far_sand", "Sand walls", "Far Lands of sand"),
					go(Items.DIRT, "far_grasschunks", "Grass chunks", "Single chunks in the air"),
					go(Items.COBBLESTONE, "far_chunks", "Broken chunks", "Quarter chunks in the air"),
					go(Items.GRAVEL, "far_decay", "Decay", "The world crumbling"),
					go(Items.GLASS, "far_grid", "Grid", "One block every four"),
					go(Items.HONEYCOMB, "far_hive", "The Hive", "Giant honeycomb columns"),
					go(Items.MAGENTA_STAINED_GLASS, "far_curtains", "The Curtains", "Hanging folds of coloured glass"),
					go(Items.AMETHYST_SHARD, "far_prism", "The Prism", "Leaning crystals as tall as towers"),
					go(Items.RED_MUSHROOM, "far_overgrowth", "The Overgrowth", "Mushrooms bigger than houses"),
					go(Items.MANGROVE_ROOTS, "far_roots", "The Roots", "Mossy arches looping overhead"),
					go(Items.DEEPSLATE_BRICKS, "far_labyrinth", "The Labyrinth", "An endless maze"),
					go(Items.CRACKED_STONE_BRICKS, "far_shatter", "The Shatter", "Tilted plates over the void")));
			case UNDERWORLD -> {
				List<Button> list = new ArrayList<>();
				Item[] items = {Items.BASALT, Items.BLUE_ICE, Items.PINK_PETALS, Items.AMETHYST_CLUSTER, Items.MAGMA_BLOCK, Items.SCULK};
				for (UnderRegion region : UnderRegion.values()) {
					list.add(go(items[region.ordinal()], "under_" + region.id(), region.title, "A region of the Underworld"));
				}
				fill(out, list);
			}
			case LANDMARKS -> {
				List<Button> list = new ArrayList<>();
				Item[] items = {Items.SPYGLASS, Items.CRYING_OBSIDIAN, Items.SEA_LANTERN, Items.PACKED_ICE, Items.LANTERN, Items.LAVA_BUCKET, Items.QUARTZ_BRICKS,
						Items.POLISHED_BLACKSTONE_BRICKS, Items.OBSIDIAN, Items.STONE_BRICKS, Items.CAMPFIRE, Items.BLUE_BANNER, Items.EMERALD, Items.WHEAT, Items.MACE, Items.GOLD_BLOCK, Items.OAK_BOAT};
				for (Landmark mark : Landmark.values()) list.add(go(items[mark.ordinal()], mark.id(), mark.title, mark.about));
				fill(out, list);
			}
			case BUILDS -> {
				List<Button> list = new ArrayList<>();
				for (Builds.Placed p : Builds.placed()) if (list.size() < 28) list.add(go(Items.BRICKS, "build:" + p.name(), p.name(), p.x() + ", " + p.z()));
				if (list.isEmpty()) {
					list.add(new Button(icon(Items.PAPER, "No builds yet", ChatFormatting.YELLOW, "1. Download a .litematic or .schem file",
							"2. Put it in config/unstableuniverse/builds", "3. Stand where you want it", "4. Type /unstable build place"), player -> {}));
				}
				fill(out, list);
			}
			case SETTINGS -> {
				List<Button> list = new ArrayList<>();
				for (Settings.Option o : Settings.Option.values()) {
					int now = Settings.get(o);
					list.add(new Button(icon(now != 0 ? Items.LIME_DYE : Items.GRAY_DYE, o.key.replace('_', ' ') + ": " + o.show(now),
							now != 0 ? ChatFormatting.GREEN : ChatFormatting.RED, o.help,
							o.terrain ? "Click to change. Only new chunks change" : "Click to change"), player -> {
						Settings.set(o, Settings.next(o));
						open(player, Page.SETTINGS);
					}));
				}
				fill(out, list);
			}
		}
		return out;
	}
}
