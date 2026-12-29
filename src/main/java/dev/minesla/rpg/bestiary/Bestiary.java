package dev.minesla.rpg.bestiary;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModDataMaps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

/** Quantas criaturas de cada tipo um jogador venceu. Imutável, como {@code PlayerStats}; só {@link Hunting} muda. */
public final class Bestiary {
    public static final Bestiary NEW = new Bestiary(Map.of());

    /** Uma criatura de um mod que saiu do jogo é esquecida, sem estragar o resto. */
    public static final Codec<Bestiary> CODEC = Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).xmap(saved -> {
        Map<EntityType<?>, Integer> kills = new HashMap<>();
        saved.forEach((id, count) -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(type -> kills.put(type, count)));
        return new Bestiary(kills);
    }, bestiary -> {
        Map<ResourceLocation, Integer> saved = new HashMap<>();
        bestiary.kills.forEach((type, count) -> saved.put(BuiltInRegistries.ENTITY_TYPE.getKey(type), count));
        return saved;
    });

    public static final StreamCodec<RegistryFriendlyByteBuf, Bestiary> STREAM_CODEC = ByteBufCodecs.<RegistryFriendlyByteBuf, EntityType<?>, Integer, Map<EntityType<?>, Integer>>map(
            HashMap::new, ByteBufCodecs.registry(Registries.ENTITY_TYPE), ByteBufCodecs.VAR_INT).map(Bestiary::new, bestiary -> bestiary.kills);

    private final Map<EntityType<?>, Integer> kills;
    /** Contado uma vez só, porque os bônus são lidos a cada quadro na tela de status. */
    private int chapters = -1;

    private Bestiary(Map<EntityType<?>, Integer> kills) {
        this.kills = kills;
    }

    public static Bestiary get(Player player) {
        return player.getData(ModAttachments.BESTIARY);
    }

    /** As páginas de cada capítulo, na ordem em que as criaturas são registradas. */
    public static Map<Chapter, List<EntityType<?>>> pages() {
        Map<Chapter, List<EntityType<?>>> pages = new EnumMap<>(Chapter.class);
        for (Chapter chapter : Chapter.values()) {
            pages.put(chapter, new ArrayList<>());
        }
        BuiltInRegistries.ENTITY_TYPE.getDataMap(ModDataMaps.BESTIARY).forEach((key, creature) ->
                pages.get(creature.chapter()).add(BuiltInRegistries.ENTITY_TYPE.get(key)));
        pages.values().forEach(types -> types.sort(Comparator.comparingInt(BuiltInRegistries.ENTITY_TYPE::getId)));
        return pages;
    }

    public int kills(EntityType<?> type) {
        return kills.getOrDefault(type, 0);
    }

    Bestiary with(EntityType<?> type, int count) {
        Map<EntityType<?>, Integer> changed = new HashMap<>(kills);
        changed.put(type, count);
        return new Bestiary(changed);
    }

    public Creature.Stage stage(EntityType<?> type) {
        Creature creature = Creature.of(type);
        return creature == null ? Creature.Stage.UNKNOWN : creature.stage(kills(type));
    }

    public boolean isComplete(EntityType<?> type) {
        return stage(type) == Creature.Stage.COMPLETE;
    }

    public boolean isComplete(List<EntityType<?>> chapter) {
        return !chapter.isEmpty() && chapter.stream().allMatch(this::isComplete);
    }

    /** Quantos capítulos estão completos. */
    public int chapters() {
        if (chapters < 0) {
            chapters = kills.isEmpty() ? 0 : (int) pages().values().stream().filter(this::isComplete).count();
        }
        return chapters;
    }
}
