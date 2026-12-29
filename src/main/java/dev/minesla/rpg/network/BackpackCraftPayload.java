package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.backpack.BackpackMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** O jogador escolheu uma receita na bancada da mochila. {@code all} põe o máximo de ingredientes. */
public record BackpackCraftPayload(int menu, ResourceLocation recipe, boolean all) implements CustomPacketPayload {
    public static final Type<BackpackCraftPayload> TYPE = new Type<>(Minesla.id("backpack_craft"));
    public static final StreamCodec<ByteBuf, BackpackCraftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackCraftPayload::menu, ResourceLocation.STREAM_CODEC, BackpackCraftPayload::recipe,
            ByteBufCodecs.BOOL, BackpackCraftPayload::all, BackpackCraftPayload::new);

    void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof BackpackMenu open && open.containerId == menu && !context.player().isSpectator()) {
            open.placeRecipe(recipe, all);
        }
    }

    @Override
    public Type<BackpackCraftPayload> type() {
        return TYPE;
    }
}
