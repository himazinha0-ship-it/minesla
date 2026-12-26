package dev.minesla.rpg.kingdom;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** O pouco dos reinos que precisa ser salvo no mundo; o resto sai da semente e da hora. */
public final class KingdomData extends SavedData {
    private static final Factory<KingdomData> FACTORY = new Factory<>(KingdomData::new, KingdomData::load);

    /** Morador e o dia em que ele volta. */
    private final Map<String, Long> fallen = new HashMap<>();

    public static KingdomData of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_kingdoms");
    }

    private static KingdomData load(CompoundTag tag, HolderLookup.Provider registries) {
        KingdomData data = new KingdomData();
        CompoundTag fallen = tag.getCompound("fallen");
        fallen.getAllKeys().forEach(key -> data.fallen.put(key, fallen.getLong(key)));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag list = new CompoundTag();
        fallen.forEach(list::putLong);
        tag.put("fallen", list);
        return tag;
    }

    public Map<String, Long> fallen() {
        return fallen;
    }
}
