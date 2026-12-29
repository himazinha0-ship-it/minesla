package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.backpack.BackpackMenu;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Organizar a mochila. O cliente manda a ordem dos itens, porque só ele sabe os nomes no idioma do jogador. */
public record BackpackSortPayload(int menu, int mode, List<Item> order) implements CustomPacketPayload {
    /** Mais que os espaços da maior mochila. */
    private static final int LIMIT = 4096;
    public static final Type<BackpackSortPayload> TYPE = new Type<>(Minesla.id("backpack_sort"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackSortPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackSortPayload::menu, ByteBufCodecs.VAR_INT, BackpackSortPayload::mode,
            ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list(LIMIT)), BackpackSortPayload::order, BackpackSortPayload::new);

    void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof BackpackMenu open && open.containerId == menu && !context.player().isSpectator()) {
            open.sort(mode, order);
        }
    }

    @Override
    public Type<BackpackSortPayload> type() {
        return TYPE;
    }
}
