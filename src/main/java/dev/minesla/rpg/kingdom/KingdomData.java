package dev.minesla.rpg.kingdom;

import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** O pouco dos reinos que precisa ser salvo no mundo; o resto sai da semente e da hora. */
public final class KingdomData extends SavedData {
    private static final Factory<KingdomData> FACTORY = new Factory<>(KingdomData::new, KingdomData::load);

    /** Morador e o dia em que ele volta. */
    private final Map<String, Long> fallen = new HashMap<>();

    /** Casas de Lordes: jogador, e em cada país o número do lote. */
    private final Map<UUID, Map<Country, Integer>> houses = new HashMap<>();

    /** Casas compradas, em qualquer cidade: o lugar, como em {@link #place}, e o dono. */
    private final Map<String, UUID> bought = new HashMap<>();
    /** Mansões que já foram erguidas. */
    private final Set<String> raised = new HashSet<>();

    public static KingdomData of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_kingdoms");
    }

    public static KingdomData load(CompoundTag tag, HolderLookup.Provider registries) {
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
        CompoundTag bought = tag.getCompound("bought");
        bought.getAllKeys().forEach(key -> data.bought.put(key, bought.getUUID(key)));
        tag.getList("raised", Tag.TAG_STRING).forEach(place -> data.raised.add(place.getAsString()));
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
        CompoundTag sold = new CompoundTag();
        bought.forEach(sold::putUUID);
        tag.put("bought", sold);
        ListTag mansions = new ListTag();
        raised.forEach(place -> mansions.add(StringTag.valueOf(place)));
        tag.put("raised", mansions);
        return tag;
    }

    public Map<String, Long> fallen() {
        return fallen;
    }

    /** O lote da casa do jogador naquele país, ou {@code null}. */
    public Integer house(UUID owner, Country country) {
        return houses.getOrDefault(owner, Map.of()).get(country);
    }

    /** O nome de um terreno, para guardar e para as chaves. */
    public static String place(String site, int lot) {
        return site + "/" + lot;
    }

    /** O dono daquele terreno, comprado ou ganho do rei, ou {@code null} se não é de jogador nenhum. */
    public UUID owner(Site site, int lot) {
        UUID buyer = bought.get(place(site.key(), lot));
        if (buyer != null || !site.isCapital()) {
            return buyer;
        }
        for (Map.Entry<UUID, Map<Country, Integer>> lord : houses.entrySet()) {
            if (lord.getValue().getOrDefault(site.country(), -1) == lot) {
                return lord.getKey();
            }
        }
        return null;
    }

    /** Se algum jogador tem casa em qualquer lugar. */
    public boolean hasOwners() {
        return !houses.isEmpty() || !bought.isEmpty();
    }

    public boolean isTaken(Country country, int lot) {
        return bought.containsKey(place(country.id() + ":0", lot)) || houses.values().stream().anyMatch(lots -> lots.getOrDefault(country, -1) == lot);
    }

    public void buy(UUID owner, Site site, int lot) {
        bought.put(place(site.key(), lot), owner);
        setDirty();
    }

    /** Os lugares que aquele jogador comprou. */
    public List<String> boughtBy(UUID owner) {
        return bought.entrySet().stream().filter(entry -> entry.getValue().equals(owner)).map(Map.Entry::getKey).sorted().toList();
    }

    public boolean isRaised(Site site, int lot) {
        return raised.contains(place(site.key(), lot));
    }

    public void raise(Site site, int lot) {
        raised.add(place(site.key(), lot));
        setDirty();
    }

    public void settle(UUID owner, Country country, int lot) {
        houses.computeIfAbsent(owner, key -> new EnumMap<>(Country.class)).put(country, lot);
        setDirty();
    }
}
