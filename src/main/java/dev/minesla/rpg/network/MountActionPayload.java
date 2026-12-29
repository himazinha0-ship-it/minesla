package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.mount.Stables;
import dev.minesla.rpg.mount.Steed;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** O que o jogador pede às montarias, pelas teclas ou pela tela do estábulo. {@code id} e {@code name} só valem para a tela. */
public record MountActionPayload(Action action, UUID id, String name) implements CustomPacketPayload {
    public enum Action {
        TOGGLE, ATTACK, CHOOSE, RENAME, RELEASE
    }

    private static final UUID NOBODY = new UUID(0, 0);
    private static final StreamCodec<ByteBuf, Action> ACTION = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Action::ordinal, Action.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Action::ordinal);

    public static final Type<MountActionPayload> TYPE = new Type<>(Minesla.id("mount_action"));
    public static final StreamCodec<ByteBuf, MountActionPayload> STREAM_CODEC = StreamCodec.composite(ACTION, MountActionPayload::action,
            UUIDUtil.STREAM_CODEC, MountActionPayload::id, ByteBufCodecs.stringUtf8(Steed.MAX_NAME), MountActionPayload::name, MountActionPayload::new);

    public MountActionPayload(Action action) {
        this(action, NOBODY, "");
    }

    public MountActionPayload(Action action, UUID id) {
        this(action, id, "");
    }

    void handle(IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        switch (action) {
            case TOGGLE -> Stables.toggle(player);
            case ATTACK -> {
                if (player.getVehicle() instanceof Mount mount) {
                    mount.attack(player);
                }
            }
            case CHOOSE -> Stables.choose(player, id);
            case RENAME -> Stables.rename(player, id, name);
            case RELEASE -> Stables.release(player, id);
        }
    }

    @Override
    public Type<MountActionPayload> type() {
        return TYPE;
    }
}
