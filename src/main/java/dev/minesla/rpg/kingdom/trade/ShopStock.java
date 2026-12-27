package dev.minesla.rpg.kingdom.trade;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** O que um tipo de loja vende e compra. Vem de {@code data/minesla/shops/<tipo>.json}, feito para ser editado à mão. */
public record ShopStock(List<Line> sells, List<Line> buys) {
    /**
     * @param price Coroas por {@code count} unidades
     * @param limit quantas trocas por dia
     */
    public record Line(ResourceLocation item, int count, int price, int limit, Optional<Country> country) {
        static final Codec<Line> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Line::item), Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Line::count),
                Codec.intRange(1, 1_000_000).fieldOf("price").forGetter(Line::price), Codec.INT.optionalFieldOf("limit", 16).forGetter(Line::limit),
                Country.CODEC.optionalFieldOf("country").forGetter(Line::country)).apply(instance, Line::new));

        public boolean fits(Country here) {
            return country.orElse(here) == here && BuiltInRegistries.ITEM.containsKey(item);
        }
    }

    private static final Codec<ShopStock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Line.CODEC.listOf().optionalFieldOf("sells", List.of()).forGetter(ShopStock::sells),
            Line.CODEC.listOf().optionalFieldOf("buys", List.of()).forGetter(ShopStock::buys)).apply(instance, ShopStock::new));
    private static final Logger LOG = LoggerFactory.getLogger("minesla");
    private static final ShopStock EMPTY = new ShopStock(List.of(), List.of());
    private static Map<String, ShopStock> all = Map.of();

    public static ShopStock of(ShopKind kind) {
        return all.getOrDefault(kind.id(), EMPTY);
    }

    /** Tudo o que as lojas daquele país vendem ou compram. */
    static List<ResourceLocation> items(Country country) {
        return all.values().stream().flatMap(stock -> Stream.concat(stock.sells.stream(), stock.buys.stream())).filter(line -> line.fits(country))
                .map(Line::item).distinct().toList();
    }

    public static final class Loader extends SimpleJsonResourceReloadListener {
        public Loader() {
            super(new GsonBuilder().create(), "shops");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            Map<String, ShopStock> found = new HashMap<>();
            files.forEach((id, json) -> CODEC.parse(JsonOps.INSTANCE, json).resultOrPartial(error -> LOG.error("Loja {} com erro: {}", id, error))
                    .ifPresent(stock -> found.merge(id.getPath(), stock, (one, two) -> {
                        List<Line> sells = new ArrayList<>(one.sells);
                        sells.addAll(two.sells);
                        List<Line> buys = new ArrayList<>(one.buys);
                        buys.addAll(two.buys);
                        return new ShopStock(sells, buys);
                    })));
            all = found;
        }
    }
}
