package com.akitain.explorationreloaded.world;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.jetbrains.annotations.Nullable;

public final class SurfaceBiomeSearch {
    private static final int RADIUS = 6400;
    private static final int STEP = QuartPos.fromBlock(96);

    private SurfaceBiomeSearch() {
    }

    // Samples a single height every 96 blocks: a full 3D search stalls the server for seconds on rare biomes.
    @Nullable
    public static BlockPos findNearest(BiomeSource source, Climate.Sampler sampler, BlockPos origin, int height, ResourceKey<Biome> biome, RandomSource random) {
        Pair<BlockPos, Holder<Biome>> found = source.findBiomeHorizontal(
                origin.getX(), height, origin.getZ(), RADIUS, STEP, candidate -> candidate.is(biome), random, true, sampler);
        return found == null ? null : found.getFirst();
    }
}
