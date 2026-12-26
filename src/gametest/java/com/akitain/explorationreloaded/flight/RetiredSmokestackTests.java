package com.akitain.explorationreloaded.flight;

import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class RetiredSmokestackTests {
    private static final String SMOKESTACK = "\"exploration-reloaded:smokestack\":2";

    @GameTest
    public void smokestackIsGone(GameTestHelper h) {
        boolean registered = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElementIds()
                .anyMatch(key -> key.identifier().getPath().equals("smokestack"));
        h.assertFalse(registered, "Smokestack is still registered");
        h.succeed();
    }

    @GameTest
    public void gearKeepsEverythingElse(GameTestHelper h) {
        ItemStack elytra = read(h, item("elytra", "\"minecraft:damage\":7,\"minecraft:enchantments\":{" + SMOKESTACK + ",\"minecraft:unbreaking\":3}"));
        assertItem(h, elytra, Items.ELYTRA, 1);
        h.assertValueEqual(elytra.getDamageValue(), 7, "damage");

        ItemStack plain = read(h, item("elytra", "\"minecraft:enchantments\":{" + SMOKESTACK + "}"));
        assertItem(h, plain, Items.ELYTRA, 0);
        h.assertFalse(plain.isEnchanted(), "no leftover glint");
        h.succeed();
    }

    @GameTest
    public void booksLoseSmokestackOrBecomePlain(GameTestHelper h) {
        ItemStack only = read(h, item("enchanted_book", "\"minecraft:stored_enchantments\":{" + SMOKESTACK + "}"));
        h.assertTrue(only.is(Items.BOOK) && only.getComponentsPatch().isEmpty(), "a Smokestack book becomes a plain book, got " + only);
        ItemStack mixed = read(h, item("enchanted_book", "\"minecraft:stored_enchantments\":{" + SMOKESTACK + ",\"minecraft:mending\":1}"));
        h.assertTrue(mixed.is(Items.ENCHANTED_BOOK), "a mixed book stays enchanted");
        h.assertValueEqual(mixed.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).size(), 1, "enchantments left in the mixed book");
        h.succeed();
    }

    @GameTest
    public void itemsInsideContainersAreCleaned(GameTestHelper h) {
        String inside = item("elytra", "\"minecraft:enchantments\":{" + SMOKESTACK + "}");
        ItemStack shulker = read(h, item("shulker_box", "\"minecraft:container\":[{\"slot\":0,\"item\":" + inside + "}]"));
        ItemContainerContents contents = shulker.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        assertItem(h, contents.copyOne(), Items.ELYTRA, 0);
        h.succeed();
    }

    @GameTest
    public void otherItemsAreUntouched(GameTestHelper h) {
        ItemStack sword = read(h, item("iron_sword", "\"minecraft:enchantments\":{\"minecraft:sharpness\":2}"));
        assertItem(h, sword, Items.IRON_SWORD, 1);
        h.assertTrue(read(h, "{\"id\":\"minecraft:dirt\",\"count\":64}").getCount() == 64, "plain stacks still load");
        ItemStack emptyBook = read(h, item("enchanted_book", "\"minecraft:stored_enchantments\":{}"));
        h.assertTrue(emptyBook.is(Items.ENCHANTED_BOOK), "books that never held Smokestack are left alone");
        h.succeed();
    }

    private static String item(String id, String components) {
        return "{\"id\":\"minecraft:" + id + "\",\"count\":1,\"components\":{" + components + "}}";
    }

    private static ItemStack read(GameTestHelper h, String item) {
        try {
            ItemStack fromNbt = decode(h, NbtOps.INSTANCE, TagParser.parseCompoundFully(item));
            ItemStack fromJson = decode(h, JsonOps.INSTANCE, JsonParser.parseString(item));
            h.assertTrue(ItemStack.matches(fromNbt, fromJson), "NBT and JSON agree on " + item);
            return fromNbt;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private static <T> ItemStack decode(GameTestHelper h, DynamicOps<T> ops, T item) {
        return ItemStack.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(ops), item).getOrThrow();
    }

    private static void assertItem(GameTestHelper h, ItemStack stack, Item item, int enchantments) {
        h.assertTrue(stack.is(item), "kept " + item + ", got " + stack);
        h.assertValueEqual(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).size(), enchantments, "enchantments left on " + item);
    }
}
