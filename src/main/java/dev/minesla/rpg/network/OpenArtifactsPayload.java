package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.ArtifactMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** O jogador abriu os artefatos pela tela de status. */
public record OpenArtifactsPayload() implements CustomPacketPayload {
    public static final Type<OpenArtifactsPayload> TYPE = new Type<>(Minesla.id("open_artifacts"));
    public static final StreamCodec<ByteBuf, OpenArtifactsPayload> STREAM_CODEC = StreamCodec.unit(new OpenArtifactsPayload());

    void handle(IPayloadContext context) {
        Player player = context.player();
        if (player.isAlive() && !player.isSpectator()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new ArtifactMenu(id, inventory),
                    Component.translatable("gui.minesla.artifacts")));
        }
    }

    @Override
    public Type<OpenArtifactsPayload> type() {
        return TYPE;
    }
}
