package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** Tudo o que se salva das fronteiras: caravanas, a guerra em curso e quem manda em cada posto. */
public final class BorderData extends SavedData {
    private static final Factory<BorderData> FACTORY = new Factory<>(BorderData::new, BorderData::load);

    private final List<Caravan> caravans = new ArrayList<>();
    /** Quem venceu a última guerra de cada posto; {@code null} enquanto os dois o dividem. */
    private final Country[] holders = new Country[4];
    /** Qual caravana cada jogador prometeu escoltar. */
    final Map<UUID, Integer> escorts = new HashMap<>();
    @Nullable War war;
    /** Quem perdeu a última guerra e até quando pede ajuda para se reerguer. */
    @Nullable Country rebuilding;
    long rebuildingUntil;
    /** Ticks do mundo que já passaram aqui. Só cresce, mesmo se alguém mudar a hora; -1 antes da primeira conta. */
    long time = -1;
    /** Hora do mundo na última conta. */
    long clock;
    /** Última semana em que se sorteou uma guerra. */
    long week;
    /** Enquanto for verdade, nenhuma guerra começa. */
    boolean truce;

    public BorderData() {
        for (int i = 0; i < Caravan.COUNT; i++) {
            caravans.add(new Caravan(i));
        }
    }

    public static BorderData of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_border");
    }

    public List<Caravan> caravans() {
        return caravans;
    }

    public @Nullable War war() {
        return war;
    }

    public long time() {
        return time;
    }

    public @Nullable Country holder(int post) {
        return holders[post];
    }

    void hold(int post, Country country) {
        holders[post] = country;
    }

    /** Com a trégua, nenhuma guerra começa sozinha: vale até o fim da batalha dos seis reinos, por exemplo. */
    public boolean hasTruce() {
        return truce;
    }

    public void setTruce(boolean truce) {
        this.truce = truce;
        setDirty();
    }

    public boolean isRebuilding(Country country) {
        return rebuilding == country && time < rebuildingUntil;
    }

    public static BorderData load(CompoundTag tag, HolderLookup.Provider registries) {
        BorderData data = new BorderData();
        data.time = tag.getLong("time");
        data.clock = tag.getLong("clock");
        data.week = tag.getLong("week");
        data.truce = tag.getBoolean("truce");
        ListTag list = tag.getList("caravans", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), Caravan.COUNT); i++) {
            data.caravans.get(i).load(list.getCompound(i));
        }
        for (Country country : Country.LANDS) {
            for (int i = 0; i < 4; i++) {
                if (tag.getString("holder_" + i).equals(country.id())) {
                    data.holders[i] = country;
                }
            }
            if (tag.getString("rebuilding").equals(country.id())) {
                data.rebuilding = country;
            }
        }
        data.rebuildingUntil = tag.getLong("rebuilding_until");
        if (tag.contains("war")) {
            data.war = War.load(tag.getCompound("war"));
        }
        CompoundTag escorts = tag.getCompound("escorts");
        escorts.getAllKeys().forEach(player -> data.escorts.put(UUID.fromString(player), escorts.getInt(player)));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("time", time);
        tag.putLong("clock", clock);
        tag.putLong("week", week);
        tag.putBoolean("truce", truce);
        ListTag list = new ListTag();
        caravans.forEach(caravan -> list.add(caravan.save()));
        tag.put("caravans", list);
        for (int i = 0; i < 4; i++) {
            if (holders[i] != null) {
                tag.putString("holder_" + i, holders[i].id());
            }
        }
        if (rebuilding != null) {
            tag.putString("rebuilding", rebuilding.id());
            tag.putLong("rebuilding_until", rebuildingUntil);
        }
        if (war != null) {
            tag.put("war", war.save());
        }
        CompoundTag promised = new CompoundTag();
        escorts.forEach((player, caravan) -> promised.putInt(player.toString(), caravan));
        tag.put("escorts", promised);
        return tag;
    }
}
