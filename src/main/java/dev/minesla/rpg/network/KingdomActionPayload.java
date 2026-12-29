package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.dungeon.quest.Escape;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.kingdom.court.RoyalScenes;
import dev.minesla.rpg.kingdom.gateway.GateScenes;
import dev.minesla.rpg.kingdom.gateway.Gateways;
import dev.minesla.rpg.kingdom.home.HouseTour;
import dev.minesla.rpg.kingdom.people.Talk;
import dev.minesla.rpg.kingdom.travel.Travel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Um botão apertado em uma tela dos reinos. {@link Talk#act} confere tudo. */
public record KingdomActionPayload(int entity, String action, String detail, int amount) implements CustomPacketPayload {
    public static final Type<KingdomActionPayload> TYPE = new Type<>(Minesla.id("kingdom_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KingdomActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KingdomActionPayload::entity, ByteBufCodecs.stringUtf8(32), KingdomActionPayload::action,
            ByteBufCodecs.stringUtf8(128), KingdomActionPayload::detail, ByteBufCodecs.VAR_INT, KingdomActionPayload::amount, KingdomActionPayload::new);

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            if (action.equals("skip")) {
                Travel.skip(player);
                RoyalScenes.skip(player);
                GateScenes.skip(player);
                Escape.skip(player);
                LastBattle.skip(player);
            } else if (!HouseTour.act(player, action, detail) && !Gateways.act(player, action, detail)) {
                Talk.act(player, entity, action, detail, amount);
            }
        }
    }

    @Override
    public Type<KingdomActionPayload> type() {
        return TYPE;
    }
}
