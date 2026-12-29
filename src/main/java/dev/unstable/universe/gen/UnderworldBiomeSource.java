package dev.unstable.universe.gen;

import java.util.List;
import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** One biome per Underworld region, listed in the order of {@link UnderRegion}. */
public class UnderworldBiomeSource extends BiomeSource {
	public static final MapCodec<UnderworldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Biome.CODEC.listOf(UnderRegion.values().length, UnderRegion.values().length).fieldOf("biomes").forGetter(s -> s.biomes)
	).apply(i, i.stable(UnderworldBiomeSource::new)));

	private final List<Holder<Biome>> biomes;

	public UnderworldBiomeSource(List<Holder<Biome>> biomes) {
		this.biomes = biomes;
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return biomes.stream();
	}

	@Override
	public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
		return biomes.get(UnderRegion.at(qx << 2, qz << 2).ordinal());
	}
}
