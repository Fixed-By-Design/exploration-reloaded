package com.akitain.explorationreloaded.flight;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;

import java.util.stream.Stream;

/**
 * Smokestack no longer exists, and vanilla drops any item carrying an unknown enchantment. Saved items are
 * therefore cleaned as they are read: gear only loses Smokestack, and a book that held nothing else becomes
 * a plain book.
 */
public final class RetiredSmokestack {
    private static final String SMOKESTACK = "exploration-reloaded:smokestack";
    private static final String COMPONENTS = "components";
    private static final String ENCHANTMENTS = "minecraft:enchantments";
    private static final String STORED_ENCHANTMENTS = "minecraft:stored_enchantments";
    private static final String ID = "id";
    private static final String BOOK = "minecraft:book";

    private RetiredSmokestack() {
    }

    public static <A> MapCodec<A> cleaning(MapCodec<A> itemCodec) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return itemCodec.keys(ops);
            }

            @Override
            public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> item) {
                return itemCodec.decode(ops, clean(ops, item));
            }

            @Override
            public <T> RecordBuilder<T> encode(A item, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return itemCodec.encode(item, ops, prefix);
            }
        };
    }

    private static <T> MapLike<T> clean(DynamicOps<T> ops, MapLike<T> item) {
        T components = item.get(COMPONENTS);
        if (components == null || !hasSmokestack(ops, components, ENCHANTMENTS) && !hasSmokestack(ops, components, STORED_ENCHANTMENTS)) {
            return item;
        }

        T cleaned = withoutSmokestack(ops, withoutSmokestack(ops, components, ENCHANTMENTS), STORED_ENCHANTMENTS);
        boolean emptiedBook = hasSmokestack(ops, components, STORED_ENCHANTMENTS) && ops.get(cleaned, STORED_ENCHANTMENTS).isError();
        T id = emptiedBook ? ops.createString(BOOK) : item.get(ID);
        Stream<Pair<T, T>> untouched = item.entries().filter(entry -> !isKey(ops, entry, ID) && !isKey(ops, entry, COMPONENTS));
        T map = ops.createMap(Stream.concat(untouched, Stream.of(
                Pair.of(ops.createString(ID), id),
                Pair.of(ops.createString(COMPONENTS), cleaned))));
        return ops.getMap(map).result().orElse(item);
    }

    private static <T> boolean hasSmokestack(DynamicOps<T> ops, T components, String component) {
        return ops.get(components, component).flatMap(enchantments -> ops.get(enchantments, SMOKESTACK)).isSuccess();
    }

    private static <T> T withoutSmokestack(DynamicOps<T> ops, T components, String component) {
        if (!hasSmokestack(ops, components, component)) {
            return components;
        }

        T remaining = ops.remove(ops.get(components, component).getOrThrow(), SMOKESTACK);
        boolean empty = ops.getMapValues(remaining).result().map(values -> values.findAny().isEmpty()).orElse(true);
        return empty ? ops.remove(components, component) : ops.set(components, component, remaining);
    }

    private static <T> boolean isKey(DynamicOps<T> ops, Pair<T, T> entry, String key) {
        return ops.getStringValue(entry.getFirst()).result().filter(key::equals).isPresent();
    }
}
