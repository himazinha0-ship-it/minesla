package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.stats.StatService;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** O grupo como um jogador o vê, com ele mesmo na lista. Sem grupo, {@code members} vem vazia. Só é enviado quando algo muda. */
public record PartyPayload(UUID leader, boolean friendlyFire, List<Member> members, List<Invite> invites, List<QuestOffer> quests)
        implements CustomPacketPayload {
    public static final Type<PartyPayload> TYPE = new Type<>(Minesla.id("party"));
    public static final StreamCodec<ByteBuf, PartyPayload> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, PartyPayload::leader,
            ByteBufCodecs.BOOL, PartyPayload::friendlyFire, Member.STREAM_CODEC.apply(ByteBufCodecs.list()), PartyPayload::members,
            Invite.STREAM_CODEC.apply(ByteBufCodecs.list()), PartyPayload::invites, QuestOffer.STREAM_CODEC.apply(ByteBufCodecs.list()), PartyPayload::quests,
            PartyPayload::new);

    public static PartyPayload alone(UUID player) {
        return new PartyPayload(player, false, List.of(), List.of(), List.of());
    }

    /** Vida e lugar de alguém do grupo. O lugar é arredondado, para andar não mandar um pacote por passo. */
    public record Place(int health, int maxHealth, int x, int z, ResourceLocation dimension) {
        private static final int GRID = 4;
        static final StreamCodec<ByteBuf, Place> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Place::health, ByteBufCodecs.VAR_INT,
                Place::maxHealth, ByteBufCodecs.VAR_INT, Place::x, ByteBufCodecs.VAR_INT, Place::z, ResourceLocation.STREAM_CODEC, Place::dimension, Place::new);

        static Place of(ServerPlayer player) {
            return new Place(player.isAlive() ? Math.max(1, Mth.ceil(player.getHealth())) : 0, Mth.ceil(player.getMaxHealth()),
                    Math.floorDiv(player.getBlockX(), GRID) * GRID, Math.floorDiv(player.getBlockZ(), GRID) * GRID, player.level().dimension().location());
        }
    }

    /** @param quests as missões que quem recebe faz junto com esta pessoa */
    public record Member(UUID id, String name, boolean online, int level, int rank, Place place, List<String> quests) {
        private static final Place NOWHERE = new Place(0, 1, 0, 0, ResourceLocation.withDefaultNamespace("overworld"));
        /** O codec do jogo para por seis campos. */
        private record Who(UUID id, String name, boolean online, int level, int rank) {
            static final StreamCodec<ByteBuf, Who> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Who::id, ByteBufCodecs.STRING_UTF8, Who::name,
                    ByteBufCodecs.BOOL, Who::online, ByteBufCodecs.VAR_INT, Who::level, ByteBufCodecs.VAR_INT, Who::rank, Who::new);
        }

        static final StreamCodec<ByteBuf, Member> STREAM_CODEC = StreamCodec.composite(Who.STREAM_CODEC,
                member -> new Who(member.id, member.name, member.online, member.level, member.rank), Place.STREAM_CODEC, Member::place,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Member::quests,
                (who, place, quests) -> new Member(who.id, who.name, who.online, who.level, who.rank, place, quests));

        public static Member of(ServerPlayer player, List<String> quests) {
            return new Member(player.getUUID(), player.getGameProfile().getName(), true, StatService.get(player).level(), Journey.get(player).rank(),
                    Place.of(player), quests);
        }

        public static Member away(UUID id, String name) {
            return new Member(id, name, false, 0, 0, NOWHERE, List.of());
        }
    }

    public record Invite(UUID id, String name) {
        static final StreamCodec<ByteBuf, Invite> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Invite::id,
                ByteBufCodecs.STRING_UTF8, Invite::name, Invite::new);
    }

    public record QuestOffer(String from, Quest quest) {
        static final StreamCodec<ByteBuf, QuestOffer> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, QuestOffer::from,
                Quest.STREAM_CODEC, QuestOffer::quest, QuestOffer::new);
    }

    @Override
    public Type<PartyPayload> type() {
        return TYPE;
    }
}
