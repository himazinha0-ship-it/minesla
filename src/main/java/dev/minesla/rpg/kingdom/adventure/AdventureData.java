package dev.minesla.rpg.kingdom.adventure;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;

/** Tudo o que se salva dos aventureiros e procurados: uma linha de números para cada um, e as últimas notícias. */
public final class AdventureData extends SavedData {
    private static final Factory<AdventureData> FACTORY = new Factory<>(AdventureData::new, AdventureData::load);
    private static final int NEWS = 24;

    final Map<Hero, Journeyer> heroes = new EnumMap<>(Hero.class);
    final Map<Outlaw, Journeyer> outlaws = new EnumMap<>(Outlaw.class);
    /** Quem está contratado, e por quem. */
    final Map<Hero, UUID> patrons = new EnumMap<>(Hero.class);
    private final Map<Hero, Pack> packs = new EnumMap<>(Hero.class);
    private final List<News> news = new ArrayList<>();
    /** Hora do mundo na última conta; -1 antes da primeira. */
    long clock = -1;

    public static AdventureData of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_adventures");
    }

    public void tell(long day, String key, String... args) {
        news.addFirst(new News(day, key, List.of(args)));
        while (news.size() > NEWS) {
            news.removeLast();
        }
        setDirty();
    }

    /** Da mais nova para a mais velha. */
    public List<News> news() {
        return List.copyOf(news);
    }

    /** O aventureiro que acompanha aquele jogador, ou {@code null}. */
    public Hero hiredBy(UUID player) {
        return patrons.entrySet().stream().filter(entry -> entry.getValue().equals(player)).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** Uma bolsa nova, para os testes: o mundo deles fica salvo entre uma rodada e outra. */
    public void renewPack(Hero hero) {
        packs.remove(hero);
    }

    /** O que ele leva. Na primeira vez, o que alguém daquele nível já teria. */
    public Pack pack(Hero hero) {
        return packs.computeIfAbsent(hero, any -> Pack.of(hero, RandomSource.create(hero.ordinal() * 7919L + 17)));
    }

    public Journeyer hero(Hero hero) {
        return heroes.get(hero);
    }

    public Journeyer outlaw(Outlaw outlaw) {
        return outlaws.get(outlaw);
    }

    public static AdventureData load(CompoundTag tag, HolderLookup.Provider registries) {
        AdventureData data = new AdventureData();
        data.clock = tag.getLong("clock");
        CompoundTag heroes = tag.getCompound("heroes");
        CompoundTag outlaws = tag.getCompound("outlaws");
        CompoundTag patrons = tag.getCompound("patrons");
        CompoundTag packs = tag.getCompound("packs");
        for (Hero hero : Hero.values()) {
            if (heroes.contains(hero.id())) {
                data.heroes.put(hero, Journeyer.load(heroes.getCompound(hero.id())));
            }
            if (packs.contains(hero.id())) {
                data.packs.put(hero, Pack.load(packs.getCompound(hero.id())));
            }
            if (patrons.hasUUID(hero.id())) {
                data.patrons.put(hero, patrons.getUUID(hero.id()));
            }
        }
        for (Outlaw outlaw : Outlaw.values()) {
            if (outlaws.contains(outlaw.id())) {
                data.outlaws.put(outlaw, Journeyer.load(outlaws.getCompound(outlaw.id())));
            }
        }
        tag.getList("news", Tag.TAG_COMPOUND).forEach(each -> data.news.add(News.load((CompoundTag) each)));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("clock", clock);
        CompoundTag heroList = new CompoundTag();
        heroes.forEach((hero, someone) -> heroList.put(hero.id(), someone.save()));
        tag.put("heroes", heroList);
        CompoundTag outlawList = new CompoundTag();
        outlaws.forEach((outlaw, someone) -> outlawList.put(outlaw.id(), someone.save()));
        tag.put("outlaws", outlawList);
        CompoundTag patronList = new CompoundTag();
        patrons.forEach((hero, player) -> patronList.putUUID(hero.id(), player));
        tag.put("patrons", patronList);
        CompoundTag packList = new CompoundTag();
        packs.forEach((hero, pack) -> packList.put(hero.id(), pack.save()));
        tag.put("packs", packList);
        ListTag list = new ListTag();
        news.forEach(each -> list.add(each.save()));
        tag.put("news", list);
        return tag;
    }
}
