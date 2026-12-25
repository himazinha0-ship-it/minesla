package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.magic.Spell;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Avisa que um jogador começou a conjurar, para os clientes animarem. */
public record SpellCastPayload(int player, Spell spell) implements CustomPacketPayload {
    public static final Type<SpellCastPayload> TYPE = new Type<>(Minesla.id("spell_cast"));
    public static final StreamCodec<ByteBuf, SpellCastPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpellCastPayload::player,
            Spell.STREAM_CODEC, SpellCastPayload::spell,
            SpellCastPayload::new);

    @Override
    public Type<SpellCastPayload> type() {
        return TYPE;
    }
}
