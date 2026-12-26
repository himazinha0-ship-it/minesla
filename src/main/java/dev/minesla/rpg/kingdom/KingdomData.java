package dev.minesla.rpg.kingdom;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** O pouco dos reinos que precisa ser salvo no mundo; o resto sai da semente e da hora. */
public final class KingdomData extends SavedData {
    private static final Factory<KingdomData> FACTORY = new Factory<>(KingdomData::new, KingdomData::load);

    /** Morador e o dia em que ele volta. */
    private final Map<String, Long> fallen = new HashMap<>();

    /** Casas de Lordes: jogador, e em cada país o número do lote. */
    private final Map<UUID, Map<Country, Integer>> houses = new HashMap<>();

    public static KingdomData of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_kingdoms");
    }

    private static KingdomData load(CompoundTag tag, HolderLookup.Provider registries) {
        KingdomData data = new KingdomData();
        CompoundTag fallen = tag.getCompound("fallen");
        fallen.getAllKeys().forEach(key -> data.fallen.put(key, fallen.getLong(key)));
        CompoundTag houses = tag.getCompound("houses");
        for (String owner : houses.getAllKeys()) {
            CompoundTag lots = houses.getCompound(owner);
            for (Country country : Country.values()) {
                if (lots.contains(country.id())) {
                    data.houses.computeIfAbsent(UUID.fromString(owner), key -> new EnumMap<>(Country.class)).put(country, lots.getInt(country.id()));
                }
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag list = new CompoundTag();
        fallen.forEach(list::putLong);
        tag.put("fallen", list);
        CompoundTag owners = new CompoundTag();
        houses.forEach((owner, lots) -> {
            CompoundTag each = new CompoundTag();
            lots.forEach((country, lot) -> each.putInt(country.id(), lot));
            owners.put(owner.toString(), each);
        });
        tag.put("houses", owners);
        return tag;
    }

    public Map<String, Long> fallen() {
        return fallen;
    }

    /** O lote da casa do jogador naquele país, ou {@code null}. */
    public Integer house(UUID owner, Country country) {
        return houses.getOrDefault(owner, Map.of()).get(country);
    }

    public boolean hasHouse(UUID owner) {
        return houses.containsKey(owner);
    }

    public boolean isTaken(Country country, int lot) {
        return houses.values().stream().anyMatch(lots -> lots.getOrDefault(country, -1) == lot);
    }

    public void settle(UUID owner, Country country, int lot) {
        houses.computeIfAbsent(owner, key -> new EnumMap<>(Country.class)).put(country, lot);
        setDirty();
    }
}
