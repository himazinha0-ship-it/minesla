package dev.minesla.rpg.kingdom.guild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.kingdom.world.Country;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Uma missão aceita ou oferecida, com tudo que o jogador precisa ver.
 *
 * @param giver a guilda que ofereceu
 * @param x     lugar do objetivo, quando {@code located}
 * @param place morador que recebe a encomenda, ou nome da cidade do objetivo
 * @param limit instante em que o tempo acaba, em ticks do jogo; 0 se não há limite ou ainda não começou
 */
public record Quest(String id, QuestType type, int rank, String giver, boolean located, int x, int z, String place, int progress, int needed,
        int points, int coins, long limit) {
    private record Where(boolean located, int x, int z, String place) {
        private static final Codec<Where> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.fieldOf("located").forGetter(Where::located), Codec.INT.fieldOf("x").forGetter(Where::x),
                Codec.INT.fieldOf("z").forGetter(Where::z), Codec.STRING.fieldOf("place").forGetter(Where::place)).apply(instance, Where::new));
    }

    public static final Codec<Quest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(Quest::id), QuestType.CODEC.fieldOf("type").forGetter(Quest::type),
            Codec.INT.fieldOf("rank").forGetter(Quest::rank), Codec.STRING.fieldOf("giver").forGetter(Quest::giver),
            Where.CODEC.fieldOf("where").forGetter(quest -> new Where(quest.located, quest.x, quest.z, quest.place)),
            Codec.INT.fieldOf("progress").forGetter(Quest::progress), Codec.INT.fieldOf("needed").forGetter(Quest::needed),
            Codec.INT.fieldOf("points").forGetter(Quest::points), Codec.INT.fieldOf("coins").forGetter(Quest::coins),
            Codec.LONG.optionalFieldOf("limit", 0L).forGetter(Quest::limit)
    ).apply(instance, (id, type, rank, giver, where, progress, needed, points, coins, limit) ->
            new Quest(id, type, rank, giver, where.located, where.x, where.z, where.place, progress, needed, points, coins, limit)));
    public static final StreamCodec<ByteBuf, Quest> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public Quest withProgress(int amount) {
        return new Quest(id, type, rank, giver, located, x, z, place, Math.min(needed, amount), needed, points, coins, limit);
    }

    public Quest at(int newX, int newZ) {
        return new Quest(id, type, rank, giver, true, newX, newZ, place, progress, needed, points, coins, limit);
    }

    public Quest withLimit(long end) {
        return new Quest(id, type, rank, giver, located, x, z, place, progress, needed, points, coins, end);
    }

    /** Em que mundo fica o lugar da missão. Só as encomendas saem do mundo normal: tudo o que tem cenário acontece nele. */
    public ResourceKey<Level> dimension() {
        String country = place.split(":")[0];
        return type != QuestType.PARCEL ? Level.OVERWORLD
                : Arrays.stream(Country.values()).filter(each -> each.id().equals(country)).findFirst().map(each -> each.dimension).orElse(Level.OVERWORLD);
    }

    /** Entregas são conferidas no balcão, então nunca ficam prontas antes. */
    public boolean isDone() {
        return progress >= needed;
    }

    public boolean isTrial() {
        return type == QuestType.TRIAL;
    }

    /** Dada por um rei ou uma rainha: não ocupa vaga entre as da guilda e só é entregue no castelo. */
    public boolean isStory() {
        return id.startsWith("story_");
    }

    public GuildRank guildRank() {
        return GuildRank.values()[rank];
    }

    public Component title() {
        return Component.translatable("quest.minesla." + id);
    }

    public Component description() {
        String text = "quest.minesla." + id + ".desc" + (type == QuestType.LEGEND ? "." + Math.min(needed, progress + 1) : "");
        return Component.translatable(text, needed, placeName());
    }

    public Component placeName() {
        if (place.isEmpty()) {
            return Component.empty();
        }
        String[] parts = place.split(":");
        return Component.translatable("city.minesla." + parts[0] + "." + parts[1]);
    }

    static ResourceLocation idOf(net.minecraft.world.entity.EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type);
    }
}
