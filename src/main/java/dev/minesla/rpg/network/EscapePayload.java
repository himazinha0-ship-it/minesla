package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.dungeon.quest.Escape;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Um passo da fuga de uma dungeon que desmorona.
 *
 * @param from de onde o jogador corre
 * @param to   até onde ele chega neste passo
 */
public record EscapePayload(Escape.Step step, DungeonTheme theme, Vec3 from, Vec3 to) implements CustomPacketPayload {
    public static final Type<EscapePayload> TYPE = new Type<>(Minesla.id("escape"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EscapePayload> STREAM_CODEC = StreamCodec.of((buffer, escape) -> {
        buffer.writeEnum(escape.step);
        buffer.writeEnum(escape.theme);
        buffer.writeVec3(escape.from);
        buffer.writeVec3(escape.to);
    }, buffer -> new EscapePayload(buffer.readEnum(Escape.Step.class), buffer.readEnum(DungeonTheme.class), buffer.readVec3(), buffer.readVec3()));

    @Override
    public Type<EscapePayload> type() {
        return TYPE;
    }
}
