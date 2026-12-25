package com.akitain.explorationreloaded.flight;

import com.akitain.explorationreloaded.ExplorationReloaded;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class ElytraFlightTests {
    private static final int GLIDING_FOR_A_WHILE = 40;

    @GameTest
    public void wingsBeatInTheEndThenRecover(GameTestHelper h) {
        withGlider(h, Level.END, player -> {
            ServerLevel end = player.level();
            h.assertTrue(ElytraFlight.beatWings(end, player), "first wingbeat");
            h.assertTrue(FlightState.wingbeatTicks(player) > 0, "the wingbeat pushes");
            h.assertTrue(FlightState.areWingsRecovering(player), "the client is told the wings recover");
            h.assertFalse(ElytraFlight.beatWings(end, player), "no second wingbeat right away");

            int ticks = 0;
            while (FlightState.areWingsRecovering(player) && ticks < 200) {
                ElytraFlight.tick(end, player);
                ticks++;
            }
            h.assertValueEqual(ticks, 40, "ticks to recover");
            h.assertValueEqual(FlightState.wingbeatTicks(player), 0, "the push is over");
            h.assertTrue(ElytraFlight.beatWings(end, player), "wingbeat after recovering");
        });
        h.succeed();
    }

    @GameTest
    public void wingsOnlyGlideOutsideTheEnd(GameTestHelper h) {
        for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.NETHER)) {
            withGlider(h, dimension, player -> {
                h.assertFalse(ElytraFlight.beatWings(player.level(), player), "no wingbeat in " + dimension.identifier());
                h.assertValueEqual(FlightState.wingbeatTicks(player), 0, "push in " + dimension.identifier());
            });
        }
        h.succeed();
    }

    @GameTest
    public void wingbeatNeedsAnEstablishedGlide(GameTestHelper h) {
        withGlider(h, Level.END, player -> {
            setGlideTicks(player, 5);
            h.assertFalse(ElytraFlight.beatWings(player.level(), player), "the key press that opens the wings is not a wingbeat");
            setGlideTicks(player, GLIDING_FOR_A_WHILE);
            player.stopFallFlying();
            h.assertFalse(ElytraFlight.beatWings(player.level(), player), "no wingbeat without gliding");
        });
        h.succeed();
    }

    @GameTest
    public void foldingTheWingsEndsTheWingbeat(GameTestHelper h) {
        withGlider(h, Level.END, player -> {
            h.assertTrue(ElytraFlight.beatWings(player.level(), player), "wingbeat");
            player.stopFallFlying();
            ElytraFlight.tick(player.level(), player);
            h.assertValueEqual(FlightState.wingbeatTicks(player), 0, "push after folding the wings");
        });
        h.succeed();
    }

    @GameTest
    public void rocketsNeverPushAGlider(GameTestHelper h) {
        for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.END)) {
            withGlider(h, dimension, player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIREWORK_ROCKET, 3));
                player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
                h.assertValueEqual(player.getMainHandItem().getCount(), 2, "rockets left");
                h.assertTrue(FlightState.smokeTrailTicks(player) > 0, "the rocket leaves a trail");
                List<FireworkRocketEntity> attached = player.level().getEntitiesOfClass(FireworkRocketEntity.class, player.getBoundingBox().inflate(4));
                h.assertTrue(attached.isEmpty(), "no rocket pulls the glider in " + dimension.identifier());
            });
        }
        h.succeed();
    }

    @GameTest(maxTicks = 80)
    public void campfiresNoLongerLaunchGliders(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CAMPFIRE);
        ServerPlayer player = join(h, h.getLevel());
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        Vec3 onFire = h.absoluteVec(new Vec3(1.5, 1.4375, 1.5));
        player.setPos(onFire);
        player.setOnGround(true);
        player.setShiftKeyDown(true);
        h.onEachTick(player::doTick);
        h.runAfterDelay(50, () -> {
            player.setShiftKeyDown(false);
            player.doTick();
            boolean flying = player.isFallFlying();
            double height = player.getY() - onFire.y;
            leave(player);
            h.assertFalse(flying, "standing up on a campfire opened the wings");
            h.assertTrue(height < 0.5, "standing up on a campfire launched the player " + height + " blocks up");
            h.succeed();
        });
    }

    @GameTest
    public void smokestackStaysOnOldItemsOnly(GameTestHelper h) {
        var enchantments = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> smokestack = enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ExplorationReloaded.id("smokestack")));
        Holder<Enchantment> cloudskipper = enchantments.getOrThrow(FlightEnchantments.CLOUDSKIPPER);
        ItemStack elytra = new ItemStack(Items.ELYTRA);
        h.assertFalse(smokestack.value().canEnchant(elytra), "Smokestack fits a new elytra");
        h.assertTrue(cloudskipper.value().canEnchant(elytra), "Cloudskipper fits an elytra");
        h.assertTrue(Enchantment.areCompatible(smokestack, cloudskipper), "an old Smokestack elytra accepts Cloudskipper");
        h.succeed();
    }

    private static void withGlider(GameTestHelper h, ResourceKey<Level> dimension, Consumer<ServerPlayer> test) {
        ServerPlayer player = join(h, h.getLevel().getServer().getLevel(dimension));
        try {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            player.setOnGround(false);
            player.startFallFlying();
            setGlideTicks(player, GLIDING_FOR_A_WHILE);
            h.assertValueEqual(player.level().dimension(), dimension, "test dimension");
            test.accept(player);
        } finally {
            leave(player);
        }
    }

    private static ServerPlayer join(GameTestHelper h, ServerLevel level) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "glider"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setPos(h.absoluteVec(new Vec3(1.5, 120, 1.5)));
        return player;
    }

    private static void leave(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }

    private static void setGlideTicks(ServerPlayer player, int ticks) {
        try {
            Field field = LivingEntity.class.getDeclaredField("fallFlyTicks");
            field.setAccessible(true);
            field.setInt(player, ticks);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
