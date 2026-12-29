package dev.minesla.rpg.kingdom.crime;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** O que foi roubado, destrancado ou trancado por jogadores. O resto (quem tem o quê, o que é trancado) sai da semente. */
public final class CrimeData extends SavedData {
    /** Dias até uma pessoa ou um móvel ter coisas de novo. */
    static final int REFILL_DAYS = 3;
    private static final Factory<CrimeData> FACTORY = new Factory<>(CrimeData::new, CrimeData::load);

    /** Fechaduras abertas e o último dia em que continuam assim. */
    private final Map<String, Long> open = new HashMap<>();
    /** O que já saiu do bolso de cada morador. */
    private final Map<String, Picked> picked = new HashMap<>();
    /** Móveis já revirados e o dia em que voltam a ter algo. */
    private final Map<String, Long> searched = new HashMap<>();
    /** Cadeados postos por jogadores. */
    private final Map<String, UUID> padlocks = new HashMap<>();
    /** Quais deles são trancas de chave pessoal, e não cadeados. */
    private final Set<String> keyed = new HashSet<>();

    /** @param slots um bit para cada coisa que já não está lá */
    private record Picked(long day, int slots) {}

    public static CrimeData of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_crimes");
    }

    static long today(ServerLevel level) {
        return level.getServer().overworld().getDayTime() / 24000;
    }

    public static CrimeData load(CompoundTag tag, HolderLookup.Provider registries) {
        CrimeData data = new CrimeData();
        read(tag, "open", data.open);
        read(tag, "searched", data.searched);
        CompoundTag pockets = tag.getCompound("picked");
        pockets.getAllKeys().forEach(key -> {
            long[] saved = pockets.getLongArray(key);
            if (saved.length == 2) {
                data.picked.put(key, new Picked(saved[0], (int) saved[1]));
            }
        });
        CompoundTag locks = tag.getCompound("padlocks");
        locks.getAllKeys().forEach(key -> data.padlocks.put(key, locks.getUUID(key)));
        data.keyed.addAll(tag.getCompound("keyed").getAllKeys());
        return data;
    }

    private static void read(CompoundTag tag, String name, Map<String, Long> into) {
        CompoundTag saved = tag.getCompound(name);
        saved.getAllKeys().forEach(key -> into.put(key, saved.getLong(key)));
    }

    private static CompoundTag written(Map<String, Long> values) {
        CompoundTag saved = new CompoundTag();
        values.forEach(saved::putLong);
        return saved;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("open", written(open));
        tag.put("searched", written(searched));
        CompoundTag pockets = new CompoundTag();
        picked.forEach((key, value) -> pockets.putLongArray(key, new long[] {value.day, value.slots}));
        tag.put("picked", pockets);
        CompoundTag locks = new CompoundTag();
        padlocks.forEach(locks::putUUID);
        tag.put("padlocks", locks);
        CompoundTag keys = new CompoundTag();
        keyed.forEach(key -> keys.putBoolean(key, true));
        tag.put("keyed", keys);
        return tag;
    }

    boolean isOpen(String lock, long today) {
        return open.getOrDefault(lock, -1L) >= today;
    }

    /** Até o próximo amanhecer. O que já venceu sai da lista aqui mesmo. */
    void unlock(String lock, long today) {
        open.values().removeIf(day -> day < today);
        open.put(lock, today);
        setDirty();
    }

    /** Se aquele móvel ainda tem o que revirar. Se tem, passa a não ter mais. */
    boolean search(String place, long today) {
        searched.values().removeIf(day -> day <= today);
        if (searched.containsKey(place)) {
            return false;
        }
        searched.put(place, today + REFILL_DAYS);
        setDirty();
        return true;
    }

    int picked(String person, long today) {
        Picked before = picked.get(person);
        return before == null || today - before.day >= REFILL_DAYS ? 0 : before.slots;
    }

    /** O dia em que os bolsos foram enchidos: enquanto falta algo, eles continuam os mesmos. */
    long filled(String person, long today) {
        Picked before = picked.get(person);
        return before == null || today - before.day >= REFILL_DAYS ? today : before.day;
    }

    void pick(String person, int slot, long today) {
        int slots = picked(person, today) | 1 << slot;
        long day = filled(person, today);
        picked.values().removeIf(old -> today - old.day >= REFILL_DAYS);
        picked.put(person, new Picked(day, slots));
        setDirty();
    }

    public UUID padlock(String place) {
        return padlocks.get(place);
    }

    boolean hasLocks() {
        return !padlocks.isEmpty();
    }

    /** Se foi trancado com uma chave pessoal: só outra igual abre. */
    boolean isKeyed(String place) {
        return keyed.contains(place);
    }

    void lock(String place, UUID owner, boolean key) {
        padlocks.put(place, owner);
        if (key) {
            keyed.add(place);
        } else {
            keyed.remove(place);
        }
        setDirty();
    }

    void unlock(String place) {
        keyed.remove(place);
        if (padlocks.remove(place) != null) {
            setDirty();
        }
    }
}
