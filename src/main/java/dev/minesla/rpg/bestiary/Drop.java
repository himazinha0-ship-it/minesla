package dev.minesla.rpg.bestiary;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Um item que a criatura solta. É lido da própria tabela de saque, então o livro nunca fica diferente do que cai.
 *
 * @param chance de 0 a 1, sem contar Saque
 */
public record Drop(Item item, int min, int max, float chance) {
    public static final StreamCodec<RegistryFriendlyByteBuf, Drop> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), Drop::item, ByteBufCodecs.VAR_INT, Drop::min, ByteBufCodecs.VAR_INT, Drop::max,
            ByteBufCodecs.FLOAT, Drop::chance, Drop::new);
    /** Uma tabela pode apontar para outra; isto impede que duas se chamem para sempre. */
    private static final int MAX_DEPTH = 4;
    /** Menos que isto apareceria como 0%. */
    private static final float RAREST = 0.001F;

    public static List<Drop> of(MinecraftServer server, EntityType<?> type) {
        Map<Item, Drop> found = new LinkedHashMap<>();
        Creature creature = Creature.of(type);
        if (creature != null) {
            creature.extra().forEach(item -> found.put(item, new Drop(item, 1, 1, 1)));
        }
        table(server, type.getDefaultLootTable(), 1, 0, found);
        return found.values().stream().filter(drop -> drop.chance >= RAREST).toList();
    }

    private static void table(MinecraftServer server, ResourceKey<LootTable> key, float chance, int depth, Map<Item, Drop> found) {
        // O jogo não deixa ler as tabelas, mas sabe escrevê-las.
        LootTable.DIRECT_CODEC.encodeStart(server.reloadableRegistries().get().createSerializationContext(JsonOps.INSTANCE), server.reloadableRegistries().getLootTable(key))
                .result().ifPresent(json -> table(server, json.getAsJsonObject(), chance, depth, found));
    }

    private static void table(MinecraftServer server, JsonObject table, float chance, int depth, Map<Item, Drop> found) {
        for (JsonElement each : array(table, "pools")) {
            JsonObject pool = each.getAsJsonObject();
            float open = chance * conditions(pool);
            float rolls = pool.has("rolls") ? range(pool.get("rolls"))[1] : 1;
            float total = 0;
            for (JsonElement entry : array(pool, "entries")) {
                total += weight(entry.getAsJsonObject());
            }
            for (JsonElement entry : array(pool, "entries")) {
                float share = (float) (1 - Math.pow(1 - weight(entry.getAsJsonObject()) / total, rolls));
                entry(server, entry.getAsJsonObject(), open * share, depth, found);
            }
        }
    }

    private static void entry(MinecraftServer server, JsonObject entry, float before, int depth, Map<Item, Drop> found) {
        float chance = before * conditions(entry);
        if (chance <= 0) {
            return;
        }
        for (JsonElement child : array(entry, "children")) {
            entry(server, child.getAsJsonObject(), chance, depth, found);
        }
        String type = entry.get("type").getAsString();
        if (type.equals("minecraft:loot_table") && depth < MAX_DEPTH) {
            JsonElement value = entry.get("value");
            if (value.isJsonObject()) {
                table(server, value.getAsJsonObject(), chance, depth + 1, found);
            } else {
                table(server, ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(value.getAsString())), chance, depth + 1, found);
            }
        } else if (type.equals("minecraft:item")) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.get("name").getAsString()));
            float[] count = {1, 1};
            for (JsonElement each : array(entry, "functions")) {
                JsonObject function = each.getAsJsonObject();
                if (function.get("function").getAsString().equals("minecraft:set_count")) {
                    float[] set = range(function.get("count"));
                    boolean adds = function.has("add") && function.get("add").getAsBoolean();
                    count = new float[] {set[0] + (adds ? count[0] : 0), set[1] + (adds ? count[1] : 0)};
                }
            }
            if (item != Items.AIR && count[1] >= 1) {
                found.merge(item, new Drop(item, Math.max(0, Math.round(count[0])), Math.round(count[1]), chance), Drop::or);
            }
        }
    }

    /** O mesmo item em dois lugares da tabela. */
    private Drop or(Drop other) {
        return new Drop(item, Math.min(min, other.min), Math.max(max, other.max), 1 - (1 - chance) * (1 - other.chance));
    }

    /** Só sorteios mudam a chance. O que exige um jeito especial de matar, como o disco do creeper, não entra. */
    private static float conditions(JsonObject holder) {
        float chance = 1;
        for (JsonElement each : array(holder, "conditions")) {
            JsonObject condition = each.getAsJsonObject();
            chance *= switch (condition.get("condition").getAsString()) {
                case "minecraft:random_chance" -> range(condition.get("chance"))[1];
                case "minecraft:random_chance_with_enchanted_bonus" -> condition.get("unenchanted_chance").getAsFloat();
                case "minecraft:damage_source_properties" -> 0;
                case "minecraft:entity_properties" -> condition.toString().contains("\"is_captain\":true") ? 0 : 1;
                default -> 1;
            };
        }
        return chance;
    }

    private static float weight(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight").getAsFloat() : 1;
    }

    private static float[] range(JsonElement number) {
        if (number.isJsonPrimitive()) {
            return new float[] {number.getAsFloat(), number.getAsFloat()};
        }
        JsonObject json = number.getAsJsonObject();
        if (json.has("value")) {
            return range(json.get("value"));
        }
        return json.has("min") && json.has("max") ? new float[] {range(json.get("min"))[0], range(json.get("max"))[1]} : new float[] {1, 1};
    }

    private static Iterable<JsonElement> array(JsonObject json, String name) {
        return json.has(name) ? json.getAsJsonArray(name) : new JsonArray();
    }

    /** Os drops de todas as páginas em que eles já foram descobertos. */
    public static Map<EntityType<?>, List<Drop>> known(MinecraftServer server, Bestiary bestiary) {
        Map<EntityType<?>, List<Drop>> known = new LinkedHashMap<>();
        for (List<EntityType<?>> chapter : new ArrayList<>(Bestiary.pages().values())) {
            for (EntityType<?> type : chapter) {
                if (bestiary.stage(type).compareTo(Creature.Stage.DROPS) >= 0) {
                    known.put(type, of(server, type));
                }
            }
        }
        return known;
    }
}
