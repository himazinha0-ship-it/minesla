package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Uma conversa com respostas. Cada escolha volta ao servidor como um {@link KingdomActionPayload}, que confere tudo de novo. */
public record DialoguePayload(int speaker, Component name, Component role, Component text, List<Choice> choices) implements CustomPacketPayload {
    /** @param detail o que vai junto da ação, por exemplo qual pergunta foi feita */
    public record Choice(String action, String detail, Component label, boolean enabled) {
        static final StreamCodec<RegistryFriendlyByteBuf, Choice> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Choice::action, ByteBufCodecs.STRING_UTF8, Choice::detail,
                ComponentSerialization.STREAM_CODEC, Choice::label, ByteBufCodecs.BOOL, Choice::enabled, Choice::new);
    }

    /** Fecha a conversa aberta. */
    public static final DialoguePayload CLOSE = new DialoguePayload(-1, Component.empty(), Component.empty(), Component.empty(), List.of());
    public static final Type<DialoguePayload> TYPE = new Type<>(Minesla.id("dialogue"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DialoguePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DialoguePayload::speaker, ComponentSerialization.STREAM_CODEC, DialoguePayload::name,
            ComponentSerialization.STREAM_CODEC, DialoguePayload::role, ComponentSerialization.STREAM_CODEC, DialoguePayload::text,
            Choice.STREAM_CODEC.apply(ByteBufCodecs.list()), DialoguePayload::choices, DialoguePayload::new);

    public boolean isClosing() {
        return speaker < 0;
    }

    @Override
    public Type<DialoguePayload> type() {
        return TYPE;
    }
}
