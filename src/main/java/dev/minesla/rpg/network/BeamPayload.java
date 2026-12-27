package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.magic.School;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Um feixe de luz entre dois pontos. */
public record BeamPayload(Vec3 from, Vec3 to, School school, int style) implements CustomPacketPayload {
    /** Reto e contínuo. */
    public static final int RAY = 0;
    /** Em zigue-zague. */
    public static final int BOLT = 1;
    /** Raio grosso, caindo do céu. */
    public static final int STRIKE = 2;
    /** Reto e grosso, renovado enquanto durar. */
    public static final int BREATH = 3;

    public static final Type<BeamPayload> TYPE = new Type<>(Minesla.id("beam"));
    public static final StreamCodec<FriendlyByteBuf, BeamPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, beam) -> {
                buffer.writeVec3(beam.from);
                buffer.writeVec3(beam.to);
                buffer.writeEnum(beam.school);
                buffer.writeByte(beam.style);
            },
            buffer -> new BeamPayload(buffer.readVec3(), buffer.readVec3(), buffer.readEnum(School.class), buffer.readByte()));

    @Override
    public Type<BeamPayload> type() {
        return TYPE;
    }
}
