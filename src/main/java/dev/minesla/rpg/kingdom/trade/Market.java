package dev.minesla.rpg.kingdom.trade;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Os preços vivos. Cada país tem o que falta e o que sobra nele, e além disso vender muito de um item derruba o preço dele ali,
 * comprar muito o levanta, e em alguns dias tudo volta ao normal. Vale para todos os jogadores do mundo.
 */
public final class Market extends SavedData {
    /** O preço nunca se afasta mais do que isto do normal. */
    public static final float SWING = 0.3F;
    /** Quanto o preço anda quando um jogador esgota o limite do dia. */
    private static final float STEP = 0.15F;
    private static final float RECOVERY = 0.05F;
    private static final Factory<Market> FACTORY = new Factory<>(Market::new, Market::load);

    private final Map<String, Float> pressure = new HashMap<>();
    /** O humor de um país depois de uma guerra, somado a todos os preços dele. */
    private final Map<Country, Mood> moods = new HashMap<>();
    /** Quem está em festa hoje. */
    private @Nullable Country feast;
    private long day;

    private record Mood(float change, long until) {}

    public static Market of(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        Market market = overworld.getDataStorage().computeIfAbsent(FACTORY, "minesla_market");
        market.settle(overworld.getDayTime() / 24000);
        market.feast = Festival.today(level.getServer());
        return market;
    }

    private static Market load(CompoundTag tag, HolderLookup.Provider registries) {
        Market market = new Market();
        market.day = tag.getLong("day");
        CompoundTag saved = tag.getCompound("pressure");
        saved.getAllKeys().forEach(key -> market.pressure.put(key, saved.getFloat(key)));
        for (Country country : Country.values()) {
            if (tag.contains("mood_" + country.id())) {
                market.moods.put(country, new Mood(tag.getFloat("mood_" + country.id()), tag.getLong("until_" + country.id())));
            }
        }
        return market;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag saved = new CompoundTag();
        pressure.forEach(saved::putFloat);
        tag.put("pressure", saved);
        tag.putLong("day", day);
        moods.forEach((country, mood) -> {
            tag.putFloat("mood_" + country.id(), mood.change);
            tag.putLong("until_" + country.id(), mood.until);
        });
        return tag;
    }

    /** A cada dia, o preço anda um pouco de volta para o normal. */
    public void settle(long today) {
        if (today == day) {
            return;
        }
        float back = RECOVERY * Math.max(0, today - day);
        pressure.replaceAll((key, value) -> Mth.approach(value, 0, back));
        pressure.values().removeIf(value -> value == 0);
        moods.values().removeIf(mood -> mood.until <= today);
        day = today;
        setDirty();
    }

    private static String key(Country country, ResourceLocation item) {
        return country.id() + "/" + item;
    }

    /** Quanto o preço está acima ou abaixo do normal, em %. */
    public int trend(Country country, ResourceLocation item) {
        return Math.round((factor(country, item) - 1) * 100);
    }

    /** O que pode ter preço diferente do normal naquele país. */
    public static List<ResourceLocation> known(Country country) {
        return ShopStock.items(country);
    }

    private float factor(Country country, ResourceLocation item) {
        if (rules.stable.contains(item)) {
            return 1;
        }
        float local = rules.local.getOrDefault(country, Map.of()).getOrDefault(item, 0) / 100F;
        float mood = moods.containsKey(country) ? moods.get(country).change : 0;
        mood += country == feast ? Festival.DISCOUNT : 0;
        return 1 + Mth.clamp(local + mood + pressure.getOrDefault(key(country, item), 0F), -SWING, SWING);
    }

    public int price(Country country, ShopStock.Line line) {
        return at(line, factor(country, line.item()));
    }

    public static int at(ShopStock.Line line, float factor) {
        return Math.max(1, Math.round(line.price() * factor));
    }

    public static boolean isStable(ResourceLocation item) {
        return rules.stable.contains(item);
    }

    /** Deixa tudo mais caro ou mais barato em um país por alguns dias. Como tudo aqui, não passa de {@link #SWING}. */
    public void setMood(Country country, float change, int days) {
        moods.put(country, new Mood(change, day + days));
        setDirty();
    }

    /** Uma carga que chegou, ou que se perdeu, muda o preço daquele item ali. */
    public void shift(Country country, ResourceLocation item, float change) {
        pressure.merge(key(country, item), change, (before, more) -> Mth.clamp(before + more, -SWING * 2, SWING * 2));
        setDirty();
    }

    /** Anota uma troca. */
    void traded(Country country, ShopStock.Line line, boolean sold) {
        float step = STEP / Math.max(1, line.limit()) * (sold ? -1 : 1);
        pressure.merge(key(country, line.item()), step, (before, change) -> Mth.clamp(before + change, -SWING * 2, SWING * 2));
        setDirty();
    }

    /**
     * @param stable itens que servem de câmbio e não mudam de preço
     * @param local  o que falta (acima de 0) ou sobra em cada país, em %
     */
    private record Rules(List<ResourceLocation> stable, Map<Country, Map<ResourceLocation, Integer>> local) {
        private static final Codec<Rules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("stable", List.of()).forGetter(Rules::stable),
                Codec.unboundedMap(Country.CODEC, Codec.unboundedMap(ResourceLocation.CODEC, Codec.intRange(-30, 30)))
                        .optionalFieldOf("local", Map.of()).forGetter(Rules::local)).apply(instance, Rules::new));
    }

    private static final Logger LOG = LoggerFactory.getLogger("minesla");
    private static Rules rules = new Rules(List.of(), Map.of());

    /** Lê {@code data/minesla/market/prices.json}. */
    public static final class Loader extends SimpleJsonResourceReloadListener {
        public Loader() {
            super(new GsonBuilder().create(), "market");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            files.forEach((id, json) -> Rules.CODEC.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> LOG.error("Mercado {} com erro: {}", id, error)).ifPresent(found -> rules = found));
        }
    }
}
