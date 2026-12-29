package dev.minesla.rpg.mount;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/** As montarias de um jogador e a que a tecla chama. Imutável; só {@link Stables} muda. */
public record Stable(List<Steed> steeds, Optional<UUID> chosen) {
    public static final int CAPACITY = 12;
    public static final Stable EMPTY = new Stable(List.of(), Optional.empty());

    public static final Codec<Stable> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Steed.CODEC.listOf().fieldOf("steeds").forGetter(Stable::steeds),
            UUIDUtil.CODEC.optionalFieldOf("chosen").forGetter(Stable::chosen)
    ).apply(instance, Stable::new));
    public static final StreamCodec<ByteBuf, Stable> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public Stable {
        steeds = List.copyOf(steeds);
    }

    public @Nullable Steed find(UUID id) {
        return steeds.stream().filter(each -> each.id().equals(id)).findFirst().orElse(null);
    }

    /** A escolhida ou, se ela não existir mais, a primeira. */
    public @Nullable Steed active() {
        Steed steed = chosen.map(this::find).orElse(null);
        return steed != null || steeds.isEmpty() ? steed : steeds.getFirst();
    }

    public boolean isFull() {
        return steeds.size() >= CAPACITY;
    }

    public Stable with(Steed steed) {
        List<Steed> list = new ArrayList<>(steeds);
        list.replaceAll(each -> each.id().equals(steed.id()) ? steed : each);
        if (!list.contains(steed)) {
            list.add(steed);
        }
        return new Stable(list, chosen);
    }

    public Stable without(UUID id) {
        return new Stable(steeds.stream().filter(each -> !each.id().equals(id)).toList(), chosen.filter(each -> !each.equals(id)));
    }

    public Stable choosing(UUID id) {
        return find(id) == null ? this : new Stable(steeds, Optional.of(id));
    }
}
