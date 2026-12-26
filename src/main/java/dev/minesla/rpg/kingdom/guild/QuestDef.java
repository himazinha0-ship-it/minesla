package dev.minesla.rpg.kingdom.guild;

import com.google.gson.JsonElement;
import com.google.gson.GsonBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Uma missão do mural, lida de {@code data/minesla/guild_quests/<id>.json}.
 *
 * @param target  item ou criatura; com {@code #} na frente, uma tag
 * @param place   para onde vai a encomenda: {@code shop}, {@code guild} ou {@code town}
 * @param foes    quem espera no lugar, nas missões que têm um
 * @param minutes tempo dos testes e da condição {@link Challenge#FAST}
 * @param rule    condição para a vitória contar, nas caçadas
 */
public record QuestDef(GuildRank rank, QuestType type, Optional<Country> country, String target, String place, List<Foe> foes, int count,
        int minutes, Optional<Integer> points, Optional<Integer> coins, Optional<Challenge> rule) {
    public record Foe(ResourceLocation entity, int count) {
        static final Codec<Foe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("entity").forGetter(Foe::entity), Codec.INT.fieldOf("count").forGetter(Foe::count)
        ).apply(instance, Foe::new));
    }

    private static final Logger LOG = LoggerFactory.getLogger("minesla");
    private static final int[] POINTS = {10, 20, 35, 60, 100, 160, 250};
    private static final int[] COINS = {60, 100, 150, 250, 400, 650, 1000};

    static final Codec<QuestDef> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.xmap(GuildRank::valueOf, GuildRank::name).fieldOf("rank").forGetter(QuestDef::rank),
            QuestType.CODEC.fieldOf("type").forGetter(QuestDef::type), Country.CODEC.optionalFieldOf("country").forGetter(QuestDef::country),
            Codec.STRING.optionalFieldOf("target", "").forGetter(QuestDef::target), Codec.STRING.optionalFieldOf("place", "").forGetter(QuestDef::place),
            Foe.CODEC.listOf().optionalFieldOf("foes", List.of()).forGetter(QuestDef::foes), Codec.INT.optionalFieldOf("count", 1).forGetter(QuestDef::count),
            Codec.INT.optionalFieldOf("minutes", 0).forGetter(QuestDef::minutes), Codec.INT.optionalFieldOf("points").forGetter(QuestDef::points),
            Codec.INT.optionalFieldOf("coins").forGetter(QuestDef::coins), Challenge.CODEC.optionalFieldOf("rule").forGetter(QuestDef::rule)
    ).apply(instance, QuestDef::new));

    private static Map<String, QuestDef> all = Map.of();

    public static Map<String, QuestDef> all() {
        return all;
    }

    public static QuestDef get(String id) {
        return all.get(id);
    }

    int needed() {
        return switch (type) {
            case CAMP, TRIAL -> foes.stream().mapToInt(Foe::count).sum();
            case RESCUE, PARCEL, TREASURE -> 1;
            default -> count;
        };
    }

    int basePoints() {
        return type == QuestType.TRIAL ? 0 : points.orElse(POINTS[rank.ordinal()]);
    }

    int baseCoins() {
        return type == QuestType.TRIAL ? 0 : coins.orElse(COINS[rank.ordinal()]);
    }

    boolean matches(ItemStack stack) {
        return target.startsWith("#") ? stack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse(target.substring(1))))
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(target);
    }

    boolean matches(EntityType<?> entity) {
        return target.startsWith("#") ? entity.is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(target.substring(1))))
                : BuiltInRegistries.ENTITY_TYPE.getKey(entity).toString().equals(target);
    }

    /** Relê as missões junto com os outros dados do jogo. */
    public static final class Loader extends SimpleJsonResourceReloadListener {
        public Loader() {
            super(new GsonBuilder().create(), "guild_quests");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            Map<String, QuestDef> found = new TreeMap<>();
            files.forEach((id, json) -> CODEC.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> LOG.error("Missão {} com erro: {}", id, error)).ifPresent(def -> found.put(id.getPath(), def)));
            all = found;
        }
    }

    static List<String> trials() {
        return new ArrayList<>(all.entrySet().stream().filter(entry -> entry.getValue().type == QuestType.TRIAL).map(Map.Entry::getKey).toList());
    }
}
