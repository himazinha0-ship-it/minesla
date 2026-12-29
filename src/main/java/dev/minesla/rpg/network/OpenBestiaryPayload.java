package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.bestiary.Drop;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EntityType;

/** Abre o Bestiário. Leva os drops já descobertos, porque só o servidor conhece as tabelas de saque. */
public record OpenBestiaryPayload(Map<EntityType<?>, List<Drop>> drops) implements CustomPacketPayload {
    public static final Type<OpenBestiaryPayload> TYPE = new Type<>(Minesla.id("open_bestiary"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBestiaryPayload> STREAM_CODEC =
            ByteBufCodecs.<RegistryFriendlyByteBuf, EntityType<?>, List<Drop>, Map<EntityType<?>, List<Drop>>>map(HashMap::new,
                    ByteBufCodecs.registry(Registries.ENTITY_TYPE), Drop.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .map(OpenBestiaryPayload::new, OpenBestiaryPayload::drops);

    @Override
    public Type<OpenBestiaryPayload> type() {
        return TYPE;
    }
}
