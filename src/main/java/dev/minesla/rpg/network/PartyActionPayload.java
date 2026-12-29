package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.party.Parties;
import dev.minesla.rpg.party.SharedQuests;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Um botão da tela do grupo ou do diário. {@link Parties} e {@link SharedQuests} conferem tudo.
 *
 * @param target a outra pessoa; {@link #NOBODY} quando não há uma
 * @param quest  id da missão, ou vazio
 */
public record PartyActionPayload(Action action, UUID target, String quest) implements CustomPacketPayload {
    public enum Action { INVITE, ACCEPT, REFUSE, LEAVE, KICK, PROMOTE, FRIENDLY_FIRE, SHARE, JOIN, DECLINE }

    public static final UUID NOBODY = new UUID(0, 0);
    public static final Type<PartyActionPayload> TYPE = new Type<>(Minesla.id("party_action"));
    public static final StreamCodec<ByteBuf, PartyActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(id -> Action.values()[Math.floorMod(id, Action.values().length)], Action::ordinal), PartyActionPayload::action,
            UUIDUtil.STREAM_CODEC, PartyActionPayload::target, ByteBufCodecs.stringUtf8(128), PartyActionPayload::quest, PartyActionPayload::new);

    public void handle(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        switch (action) {
            case INVITE -> Parties.invite(player, player.server.getPlayerList().getPlayer(target));
            case ACCEPT -> Parties.accept(player, target);
            case REFUSE -> Parties.refuse(player, target);
            case LEAVE -> Parties.leave(player);
            case KICK -> Parties.kick(player, target);
            case PROMOTE -> Parties.promote(player, target);
            case FRIENDLY_FIRE -> Parties.toggleFriendlyFire(player);
            case SHARE -> SharedQuests.share(player, quest);
            case JOIN -> SharedQuests.join(player, quest);
            case DECLINE -> SharedQuests.decline(player, quest);
        }
    }

    @Override
    public Type<PartyActionPayload> type() {
        return TYPE;
    }
}
