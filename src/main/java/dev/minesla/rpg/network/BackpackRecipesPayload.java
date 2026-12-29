package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** O que a bancada da mochila consegue fazer com o que há por perto. */
public record BackpackRecipesPayload(int menu, List<ResourceLocation> recipes) implements CustomPacketPayload {
    public static final Type<BackpackRecipesPayload> TYPE = new Type<>(Minesla.id("backpack_recipes"));
    public static final StreamCodec<ByteBuf, BackpackRecipesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackRecipesPayload::menu, ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), BackpackRecipesPayload::recipes,
            BackpackRecipesPayload::new);

    @Override
    public Type<BackpackRecipesPayload> type() {
        return TYPE;
    }
}
