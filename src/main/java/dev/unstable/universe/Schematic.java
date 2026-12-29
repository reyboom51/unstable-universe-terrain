package dev.unstable.universe;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Dynamic;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A build read from a Litematica (.litematic) or WorldEdit (.schem) file. Its lowest corner is moved to 0, 0, 0. */
final class Schematic {
	/** One box of blocks. {@code at} gives an index into the palette for x + z * sizeX + y * sizeX * sizeZ. */
	record Part(int x, int y, int z, int sizeX, int sizeY, int sizeZ, BlockState[] palette, Cells cells, Map<BlockPos, CompoundTag> data) {
		BlockState state(int px, int py, int pz) {
			int i = cells.at(px + (long) pz * sizeX + (long) py * sizeX * sizeZ);
			return i >= 0 && i < palette.length ? palette[i] : Blocks.AIR.defaultBlockState();
		}
	}

	interface Cells {
		int at(long index);
	}

	private static final long MAX_CELLS = 400_000_000L;

	final List<Part> parts;
	final int sizeX, sizeY, sizeZ;

	private Schematic(List<Part> raw) throws IOException {
		if (raw.isEmpty()) throw new IOException("there are no blocks in it");
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (Part p : raw) {
			minX = Math.min(minX, p.x);
			minY = Math.min(minY, p.y);
			minZ = Math.min(minZ, p.z);
			maxX = Math.max(maxX, p.x + p.sizeX);
			maxY = Math.max(maxY, p.y + p.sizeY);
			maxZ = Math.max(maxZ, p.z + p.sizeZ);
		}
		parts = new ArrayList<>();
		for (Part p : raw) parts.add(new Part(p.x - minX, p.y - minY, p.z - minZ, p.sizeX, p.sizeY, p.sizeZ, p.palette, p.cells, p.data));
		sizeX = maxX - minX;
		sizeY = maxY - minY;
		sizeZ = maxZ - minZ;
	}

	static Schematic read(Path file) throws IOException {
		CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
		return new Schematic(file.toString().endsWith(".litematic") ? litematic(root) : sponge(root));
	}

	private static void checkSize(long x, long y, long z) throws IOException {
		if (x <= 0 || y <= 0 || z <= 0 || x > 30_000 || z > 30_000 || y > 4096 || x * y * z > MAX_CELLS) {
			throw new IOException("its size is not supported (" + x + " x " + y + " x " + z + ")");
		}
	}

	private static List<Part> litematic(CompoundTag root) throws IOException {
		int version = root.getIntOr("MinecraftDataVersion", 0);
		CompoundTag regions = root.getCompoundOrEmpty("Regions");
		List<Part> out = new ArrayList<>();
		for (String name : regions.keySet()) {
			CompoundTag region = regions.getCompoundOrEmpty(name);
			CompoundTag pos = region.getCompoundOrEmpty("Position"), size = region.getCompoundOrEmpty("Size");
			int sx = size.getIntOr("x", 0), sy = size.getIntOr("y", 0), sz = size.getIntOr("z", 0);
			int ax = Math.abs(sx), ay = Math.abs(sy), az = Math.abs(sz);
			checkSize(ax, ay, az);
			ListTag list = region.getListOrEmpty("BlockStatePalette");
			BlockState[] palette = new BlockState[list.size()];
			for (int i = 0; i < palette.length; i++) palette[i] = state(list.getCompoundOrEmpty(i), version);
			long[] words = region.getLongArray("BlockStates").orElse(new long[0]);
			// Entries are packed end to end and may run over from one long into the next.
			int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.length - 1)));
			long mask = (1L << bits) - 1;
			if (words.length < ((long) ax * ay * az * bits + 63) / 64) throw new IOException("the block data is cut short");
			Cells cells = index -> {
				long bit = index * bits;
				int word = (int) (bit >> 6), shift = (int) (bit & 63);
				long value = words[word] >>> shift;
				if (shift + bits > 64) value |= words[word + 1] << (64 - shift);
				return (int) (value & mask);
			};
			Map<BlockPos, CompoundTag> data = new HashMap<>();
			ListTag tiles = region.getListOrEmpty("TileEntities");
			for (int i = 0; i < tiles.size(); i++) {
				CompoundTag tile = tiles.getCompoundOrEmpty(i);
				data.put(new BlockPos(tile.getIntOr("x", 0), tile.getIntOr("y", 0), tile.getIntOr("z", 0)), blockEntity(tile, version));
			}
			// A negative size means the box runs backwards from its position.
			out.add(new Part(pos.getIntOr("x", 0) + (sx < 0 ? sx + 1 : 0), pos.getIntOr("y", 0) + (sy < 0 ? sy + 1 : 0),
					pos.getIntOr("z", 0) + (sz < 0 ? sz + 1 : 0), ax, ay, az, palette, cells, data));
		}
		return out;
	}

	private static List<Part> sponge(CompoundTag file) throws IOException {
		CompoundTag root = file.contains("Schematic") ? file.getCompoundOrEmpty("Schematic") : file;
		int version = root.getIntOr("DataVersion", 0);
		int sx = root.getShortOr("Width", (short) 0) & 0xFFFF, sy = root.getShortOr("Height", (short) 0) & 0xFFFF, sz = root.getShortOr("Length", (short) 0) & 0xFFFF;
		checkSize(sx, sy, sz);
		boolean v3 = root.contains("Blocks");
		CompoundTag blocks = v3 ? root.getCompoundOrEmpty("Blocks") : root;
		CompoundTag names = blocks.getCompoundOrEmpty("Palette");
		int highest = 0;
		for (String key : names.keySet()) highest = Math.max(highest, names.getIntOr(key, 0));
		if (highest > 100_000) throw new IOException("the block list is damaged");
		BlockState[] palette = new BlockState[highest + 1];
		java.util.Arrays.fill(palette, Blocks.AIR.defaultBlockState());
		for (String key : names.keySet()) palette[Math.max(0, names.getIntOr(key, 0))] = state(describe(key), version);
		byte[] bytes = blocks.getByteArray(v3 ? "Data" : "BlockData").orElse(new byte[0]);
		int[] ids = new int[sx * sy * sz];
		int at = 0;
		for (int i = 0; i < ids.length; i++) {
			int value = 0, shift = 0, b;
			do {
				if (at >= bytes.length || shift > 28) throw new IOException("the block data is cut short");
				b = bytes[at++];
				value |= (b & 127) << shift;
				shift += 7;
			} while ((b & 128) != 0);
			ids[i] = value;
		}
		Map<BlockPos, CompoundTag> data = new HashMap<>();
		ListTag tiles = blocks.getListOrEmpty("BlockEntities");
		for (int i = 0; i < tiles.size(); i++) {
			CompoundTag tile = tiles.getCompoundOrEmpty(i);
			int[] p = tile.getIntArray("Pos").orElse(new int[0]);
			if (p.length != 3) continue;
			CompoundTag tag = v3 ? tile.getCompoundOrEmpty("Data").copy() : tile.copy();
			tag.putString("id", tile.getStringOr("Id", ""));
			data.put(new BlockPos(p[0], p[1], p[2]), blockEntity(tag, version));
		}
		return List.of(new Part(0, 0, 0, sx, sy, sz, palette, index -> ids[(int) index], data));
	}

	/** Turns "minecraft:oak_log[axis=x]" into the form saved worlds use, so old names can be updated. */
	private static CompoundTag describe(String text) {
		CompoundTag tag = new CompoundTag();
		int open = text.indexOf('[');
		tag.putString("Name", open < 0 ? text : text.substring(0, open));
		if (open >= 0 && text.endsWith("]")) {
			CompoundTag properties = new CompoundTag();
			for (String pair : text.substring(open + 1, text.length() - 1).split(",")) {
				int eq = pair.indexOf('=');
				if (eq > 0) properties.putString(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
			}
			tag.put("Properties", properties);
		}
		return tag;
	}

	private static CompoundTag update(com.mojang.datafixers.DSL.TypeReference type, CompoundTag tag, int version) {
		int now = SharedConstants.getCurrentVersion().dataVersion().version();
		if (version <= 0 || version >= now) return tag;
		Tag fixed = DataFixers.getDataFixer().update(type, new Dynamic<Tag>(NbtOps.INSTANCE, tag), version, now).getValue();
		return fixed instanceof CompoundTag compound ? compound : tag;
	}

	private static BlockState state(CompoundTag tag, int version) {
		HolderGetter<Block> blocks = BuiltInRegistries.BLOCK;
		return NbtUtils.readBlockState(blocks, update(References.BLOCK_STATE, tag, version));
	}

	private static CompoundTag blockEntity(CompoundTag tag, int version) {
		return tag.getStringOr("id", "").isEmpty() ? tag : update(References.BLOCK_ENTITY, tag, version);
	}
}
