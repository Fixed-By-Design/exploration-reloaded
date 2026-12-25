package com.akitain.explorationreloaded.map;

import com.akitain.explorationreloaded.registry.ExplorationRegistries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.List;
import java.util.Optional;

public final class BannerIconTests {
    private static final BlockPos BANNER = new BlockPos(1, 2, 1);

    @GameTest
    public void unusualBannerNamesKeepTheMapReadable(GameTestHelper h) {
        List<Component> names = List.of(Component.literal("[]"), Component.literal("[] x"), Component.literal("["), Component.literal("]["),
                Component.literal("¶"), Component.literal("¶¶"), Component.literal("¶99"), Component.literal("Base"),
                Component.literal("Red").withStyle(ChatFormatting.RED));
        for (Component name : names) {
            MapItemSavedData map = markBanner(h, name);
            h.assertValueEqual(reload(map).getBanners() != null, true, "map reloads with banner " + name.getString());
            h.assertTrue(map.getDecorations().iterator().hasNext(), "banner " + name.getString() + " is drawn");
        }
        h.succeed();
    }

    @GameTest
    public void bracketNamesPickAnIconAndKeepTheLabel(GameTestHelper h) {
        assertDecoration(h, "[outpost]", ExplorationRegistries.OUTPOST.getRegisteredName(), Optional.empty());
        assertDecoration(h, "[outpost] Base", ExplorationRegistries.OUTPOST.getRegisteredName(), Optional.of("Base"));
        assertDecoration(h, "[nope] Base", MapDecorationTypes.WHITE_BANNER.getRegisteredName(), Optional.of("[nope] Base"));
        h.succeed();
    }

    private static void assertDecoration(GameTestHelper h, String banner, String icon, Optional<String> label) {
        MapDecoration decoration = markBanner(h, Component.literal(banner)).getDecorations().iterator().next();
        h.assertValueEqual(decoration.type().getRegisteredName(), icon, "icon of " + banner);
        h.assertValueEqual(decoration.name().map(Component::getString), label, "label of " + banner);
    }

    private static MapItemSavedData markBanner(GameTestHelper h, Component name) {
        h.setBlock(BANNER, Blocks.AIR);
        h.setBlock(BANNER, Blocks.WHITE_BANNER);
        BlockPos pos = h.absolutePos(BANNER);
        ItemStack item = new ItemStack(Items.WHITE_BANNER);
        item.set(DataComponents.CUSTOM_NAME, name);
        ((BannerBlockEntity) h.getLevel().getBlockEntity(pos)).applyComponentsFromItemStack(item);
        for (byte scale = 0; scale <= 4; scale++) {
            MapItemSavedData map = MapItem.getSavedData(MapItem.create(h.getLevel(), pos.getX(), pos.getZ(), scale, true, false), h.getLevel());
            int reach = 60 << scale;
            if (Math.abs(pos.getX() - map.centerX) < reach && Math.abs(pos.getZ() - map.centerZ) < reach) {
                h.assertTrue(map.toggleBanner(h.getLevel(), pos), "banner marked");
                return map;
            }
        }
        throw h.assertionException("no map covers the banner");
    }

    private static MapItemSavedData reload(MapItemSavedData map) {
        return MapItemSavedData.CODEC.parse(NbtOps.INSTANCE, MapItemSavedData.CODEC.encodeStart(NbtOps.INSTANCE, map).getOrThrow()).getOrThrow();
    }
}
