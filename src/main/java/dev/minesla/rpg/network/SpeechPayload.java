package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Uma fala curta, em um balão sobre a cabeça. */
public record SpeechPayload(int entity, Component text) implements CustomPacketPayload {
    public static final Type<SpeechPayload> TYPE = new Type<>(Minesla.id("speech"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeechPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpeechPayload::entity, ComponentSerialization.STREAM_CODEC, SpeechPayload::text, SpeechPayload::new);

    public static void say(Entity speaker, Component text) {
        PacketDistributor.sendToPlayersTrackingEntity(speaker, new SpeechPayload(speaker.getId(), text));
    }

    @Override
    public Type<SpeechPayload> type() {
        return TYPE;
    }
}
