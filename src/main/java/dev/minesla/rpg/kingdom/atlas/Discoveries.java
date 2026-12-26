package dev.minesla.rpg.kingdom.atlas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.kingdom.city.District;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import io.netty.buffer.ByteBuf;
import java.util.LinkedHashSet;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Os lugares que um jogador já visitou. Imutável: cada descoberta cria um valor novo, que é salvo e enviado só ao dono. */
public record Discoveries(Set<City> cities, Set<Quarter> quarters, Set<Dungeon> dungeons) {
    public static final Discoveries NONE = new Discoveries(Set.of(), Set.of(), Set.of());

    /** @param index o mesmo de {@link Site#index()} */
    public record City(Country country, int index) {
        private static final Codec<City> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                byName(Country.class).fieldOf("country").forGetter(City::country), Codec.INT.fieldOf("index").forGetter(City::index))
                .apply(instance, City::new));
        private static final StreamCodec<ByteBuf, City> STREAM_CODEC = StreamCodec.composite(
                byOrdinal(Country.class), City::country, ByteBufCodecs.VAR_INT, City::index, City::new);

        public static City of(Site site) {
            return new City(Country.at(site.x(), site.z()), site.index());
        }

        public String key() {
            return "city.minesla." + (country == null ? "unknown" : country.id()) + "." + index;
        }
    }

    /** Um bairro da capital daquele país. */
    public record Quarter(Country country, District district) {
        private static final Codec<Quarter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                byName(Country.class).fieldOf("country").forGetter(Quarter::country),
                byName(District.class).fieldOf("district").forGetter(Quarter::district)).apply(instance, Quarter::new));
        private static final StreamCodec<ByteBuf, Quarter> STREAM_CODEC = StreamCodec.composite(
                byOrdinal(Country.class), Quarter::country, byOrdinal(District.class), Quarter::district, Quarter::new);
    }

    /** Posição da entrada. */
    public record Dungeon(DungeonTheme theme, ResourceKey<Level> dimension, int x, int z) {
        private static final Codec<Dungeon> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                DungeonTheme.CODEC.fieldOf("theme").forGetter(Dungeon::theme),
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Dungeon::dimension),
                Codec.INT.fieldOf("x").forGetter(Dungeon::x), Codec.INT.fieldOf("z").forGetter(Dungeon::z)).apply(instance, Dungeon::new));
        private static final StreamCodec<ByteBuf, Dungeon> STREAM_CODEC = StreamCodec.composite(
                byOrdinal(DungeonTheme.class), Dungeon::theme, ResourceKey.streamCodec(Registries.DIMENSION), Dungeon::dimension,
                ByteBufCodecs.INT, Dungeon::x, ByteBufCodecs.INT, Dungeon::z, Dungeon::new);
    }

    public static final Codec<Discoveries> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            set(City.CODEC).optionalFieldOf("cities", Set.of()).forGetter(Discoveries::cities),
            set(Quarter.CODEC).optionalFieldOf("quarters", Set.of()).forGetter(Discoveries::quarters),
            set(Dungeon.CODEC).optionalFieldOf("dungeons", Set.of()).forGetter(Discoveries::dungeons)).apply(instance, Discoveries::new));
    public static final StreamCodec<ByteBuf, Discoveries> STREAM_CODEC = StreamCodec.composite(
            set(City.STREAM_CODEC), Discoveries::cities, set(Quarter.STREAM_CODEC), Discoveries::quarters,
            set(Dungeon.STREAM_CODEC), Discoveries::dungeons, Discoveries::new);

    public Discoveries with(City city) {
        return cities.contains(city) ? this : new Discoveries(plus(cities, city), quarters, dungeons);
    }

    public Discoveries with(Quarter quarter) {
        return quarters.contains(quarter) ? this : new Discoveries(cities, plus(quarters, quarter), dungeons);
    }

    public Discoveries with(Dungeon dungeon) {
        return dungeons.contains(dungeon) ? this : new Discoveries(cities, quarters, plus(dungeons, dungeon));
    }

    private static <T> Set<T> plus(Set<T> set, T value) {
        Set<T> more = new LinkedHashSet<>(set);
        more.add(value);
        return Collections.unmodifiableSet(more);
    }

    private static <T> Codec<Set<T>> set(Codec<T> codec) {
        return codec.listOf().xmap(list -> Collections.unmodifiableSet(new LinkedHashSet<>(list)), List::copyOf);
    }

    private static <T> StreamCodec<ByteBuf, Set<T>> set(StreamCodec<ByteBuf, T> codec) {
        return codec.apply(ByteBufCodecs.list()).map(list -> Collections.unmodifiableSet(new LinkedHashSet<>(list)), List::copyOf);
    }

    private static <E extends Enum<E>> Codec<E> byName(Class<E> type) {
        return Codec.STRING.comapFlatMap(name -> {
            for (E value : type.getEnumConstants()) {
                if (value.name().equalsIgnoreCase(name)) {
                    return DataResult.success(value);
                }
            }
            return DataResult.error(() -> "Valor desconhecido: " + name);
        }, value -> value.name().toLowerCase(Locale.ROOT));
    }

    private static <E extends Enum<E>> StreamCodec<ByteBuf, E> byOrdinal(Class<E> type) {
        return ByteBufCodecs.idMapper(id -> type.getEnumConstants()[id], E::ordinal);
    }
}
