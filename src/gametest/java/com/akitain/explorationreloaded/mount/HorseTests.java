package com.akitain.explorationreloaded.mount;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Mule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.List;

public final class HorseTests {
    private static final int CHEST_SLOT_OFFSET = 500;

    @GameTest
    public void ridersCanSprintOnEveryHorse(GameTestHelper h) {
        for (EntityType<?> type : List.of(EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.SKELETON_HORSE, EntityType.CAMEL)) {
            h.assertTrue(type.create(h.getLevel(), EntitySpawnReason.COMMAND).canSprint(), type + " can sprint");
        }
        h.succeed();
    }

    @GameTest(structure = "exploration-reloaded-gametest:platforms", maxTicks = 80)
    public void sprintingRidersGallopAtTheHorsesOwnSpeed(GameTestHelper h) {
        for (int x = 1; x <= 8; x++) for (int z = 0; z <= 28; z++) {
            h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            for (int y = 2; y <= 5; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        Horse walking = saddledHorse(h, 2);
        Horse galloping = saddledHorse(h, 6);
        galloping.getControllingPassenger().setSprinting(true);
        double[] start = new double[2];
        h.runAtTickTime(16, () -> {
            walking.getControllingPassenger().zza = 1;
            galloping.getControllingPassenger().zza = 1;
        });
        h.runAtTickTime(26, () -> {
            start[0] = walking.getZ();
            start[1] = galloping.getZ();
        });
        h.runAtTickTime(36, () -> {
            double walkSpeed = Math.abs(walking.getZ() - start[0]) * 2;
            double gallopSpeed = Math.abs(galloping.getZ() - start[1]) * 2;
            h.assertTrue(gallopSpeed > 9.5, "a 0.3 speed horse gallops at about 10 blocks/s, got " + gallopSpeed);
            h.assertTrue(walkSpeed < gallopSpeed * 0.75, "walking stays slower: " + walkSpeed + " against " + gallopSpeed);
            h.succeed();
        });
    }

    @GameTest
    public void mulesFromVanillaWorldsKeepEveryStack(GameTestHelper h) {
        Mule mule = loadMule(h, 15);
        h.assertValueEqual(diamonds(mule), 15, "stacks after loading a vanilla mule");
        Mule reloaded = reload(h, mule);
        h.assertValueEqual(diamonds(reloaded), 15, "stacks after saving and loading again");
        for (int slot = 9; slot < 15; slot++) {
            reloaded.getSlot(CHEST_SLOT_OFFSET + slot).set(ItemStack.EMPTY);
        }
        h.assertValueEqual(reload(h, reloaded).getInventoryColumns(), 3, "columns once the extra slots are empty");
        h.succeed();
    }

    @GameTest
    public void ordinaryMulesHaveNineSlots(GameTestHelper h) {
        Mule mule = loadMule(h, 9);
        h.assertValueEqual(mule.getInventoryColumns(), 3, "columns");
        h.assertValueEqual(diamonds(mule), 9, "stacks");
        h.succeed();
    }

    private static Horse saddledHorse(GameTestHelper h, int x) {
        Horse horse = h.spawn(EntityType.HORSE, x, 2, 2);
        Player rider = h.makeMockPlayer(GameType.SURVIVAL);
        horse.tameWithName(rider);
        horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
        rider.startRiding(horse);
        return horse;
    }

    private static Mule loadMule(GameTestHelper h, int stacks) {
        TagValueOutput output = save(h, EntityType.MULE.create(h.getLevel(), EntitySpawnReason.COMMAND));
        output.putBoolean("ChestedHorse", true);
        var items = output.list("Items", ItemStackWithSlot.CODEC);
        for (int slot = 0; slot < stacks; slot++) {
            items.add(new ItemStackWithSlot(slot, new ItemStack(Items.DIAMOND)));
        }
        return load(h, output);
    }

    private static Mule reload(GameTestHelper h, Mule mule) {
        return load(h, save(h, mule));
    }

    private static TagValueOutput save(GameTestHelper h, Mule mule) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess());
        mule.saveWithoutId(output);
        return output;
    }

    private static Mule load(GameTestHelper h, TagValueOutput output) {
        Mule mule = EntityType.MULE.create(h.getLevel(), EntitySpawnReason.COMMAND);
        mule.load(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), output.buildResult()));
        return mule;
    }

    private static int diamonds(Mule mule) {
        int count = 0;
        for (int slot = 0; slot < 15; slot++) {
            var access = mule.getSlot(CHEST_SLOT_OFFSET + slot);
            if (access != null && access.get().is(Items.DIAMOND)) count++;
        }
        return count;
    }
}
