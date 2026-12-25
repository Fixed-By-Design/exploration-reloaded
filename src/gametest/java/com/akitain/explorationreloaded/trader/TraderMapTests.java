package com.akitain.explorationreloaded.trader;

import com.akitain.explorationreloaded.world.SurfaceBiomeSearch;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class TraderMapTests {
    private static final Logger LOGGER = LoggerFactory.getLogger(TraderMapTests.class);
    private static final int SEA_LEVEL = 63;
    private static final int SEEDS = 8;

    @GameTest(maxTicks = 200)
    public void biomeMapsPointAtTheAdvertisedBiome(GameTestHelper h) {
        MultiNoiseBiomeSource source = overworldBiomes(h);
        for (var biome : List.of(Biomes.MUSHROOM_FIELDS, Biomes.CHERRY_GROVE, Biomes.ICE_SPIKES, Biomes.BADLANDS, Biomes.WARM_OCEAN, Biomes.PALE_GARDEN)) {
            int found = 0;
            long worst = 0;
            for (int seed = 0; seed < SEEDS; seed++) {
                Climate.Sampler sampler = RandomState.create(h.getLevel().registryAccess(), NoiseGeneratorSettings.OVERWORLD, 1000 + seed).sampler();
                long start = System.nanoTime();
                BlockPos pos = SurfaceBiomeSearch.findNearest(source, sampler, BlockPos.ZERO, SEA_LEVEL, biome, RandomSource.create(seed));
                worst = Math.max(worst, System.nanoTime() - start);
                if (pos == null) continue;
                found++;
                h.assertTrue(source.getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(SEA_LEVEL), QuartPos.fromBlock(pos.getZ()), sampler).is(biome),
                        biome.identifier() + " map points elsewhere for seed " + seed);
            }
            LOGGER.info("{}: found on {}/{} seeds, slowest search {} ms", biome.identifier(), found, SEEDS, worst / 1_000_000);
            h.assertTrue(found >= SEEDS / 2, biome.identifier() + " found on only " + found + " seeds");
        }
        h.succeed();
    }

    @GameTest
    public void tradersNeverSellBlankMaps(GameTestHelper h) {
        for (int i = 0; i < 80; i++) {
            WanderingTrader trader = EntityType.WANDERING_TRADER.create(h.getLevel(), EntitySpawnReason.EVENT);
            trader.setPos(h.absolutePos(BlockPos.ZERO).getCenter());
            ItemStack special = trader.getOffers().getLast().getResult();
            h.assertFalse(special.isEmpty() || special.is(Items.MAP), "special offer is " + special);
        }
        h.succeed();
    }

    @GameTest(maxTicks = 200)
    public void broadBiomeSearchesStayAccurate(GameTestHelper h) {
        Climate.Sampler sampler = RandomState.create(h.getLevel().registryAccess(), NoiseGeneratorSettings.OVERWORLD, 42).sampler();
        var found = overworldBiomes(h).findClosestBiome3d(BlockPos.ZERO, 6400, 32, 64, biome -> biome.is(BiomeTags.IS_OVERWORLD), sampler, h.getLevel());
        h.assertTrue(found != null && Math.hypot(found.getFirst().getX(), found.getFirst().getZ()) < 64, "nearest overworld biome is right here");
        h.succeed();
    }

    private static MultiNoiseBiomeSource overworldBiomes(GameTestHelper h) {
        return MultiNoiseBiomeSource.createFromPreset(h.getLevel().registryAccess()
                .lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
    }
}
