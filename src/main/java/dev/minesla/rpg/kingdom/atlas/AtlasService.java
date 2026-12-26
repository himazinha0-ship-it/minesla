package dev.minesla.rpg.kingdom.atlas;

import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.District;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.AtlasWorldPayload;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** A parte do servidor no Atlas: diz ao cliente em que mundo ele está e anota os lugares por onde o jogador passa. */
public final class AtlasService {
    private static final int CHECK_TICKS = 40;

    private AtlasService() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, payload(player.server));
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        // O id espalha as conferências, para jogadores diferentes não caírem no mesmo tick.
        if (event.getEntity() instanceof ServerPlayer player && (player.tickCount + player.getId()) % CHECK_TICKS == 0 && player.isAlive()) {
            ServerLevel level = player.serverLevel();
            check(player, level.dimension() == Level.OVERWORLD ? KingdomMap.sites(level) : List.of());
        }
    }

    public static AtlasWorldPayload payload(MinecraftServer server) {
        return new AtlasWorldPayload(WorldId.of(server), withoutSeeds(KingdomMap.sites(server.overworld())));
    }

    /** A conta que faz a semente de uma cidade pode ser desfeita até chegar à do mundo, então ela nunca sai do servidor. */
    public static List<Site> withoutSeeds(List<Site> sites) {
        return sites.stream().map(site -> new Site(site.country(), site.index(), site.x(), site.y(), site.z(), 0)).toList();
    }

    /** Anota a cidade, o bairro e a dungeon em que o jogador está e mostra o nome do que for novo. */
    public static void check(ServerPlayer player, List<Site> sites) {
        Discoveries before = player.getData(ModAttachments.DISCOVERIES);
        Discoveries after = before;
        Component title = null;
        Component subtitle = CommonComponents.EMPTY;
        BlockPos at = player.blockPosition();
        for (Site site : sites) {
            Discoveries.City city = Discoveries.City.of(site);
            if (site.distance(at.getX(), at.getZ()) > 0 || city.country() == null) {
                continue;
            }
            Discoveries known = after;
            after = after.with(city);
            if (after != known) {
                title = Component.translatable(city.key());
                subtitle = city.country().displayName();
            }
            if (site.isCapital()) {
                District district = CityPlan.of(site).districtAt(at.getX() - site.minX(), at.getZ() - site.minZ());
                known = after;
                after = after.with(new Discoveries.Quarter(city.country(), district));
                if (after != known) {
                    subtitle = district.displayName();
                    title = title == null ? CommonComponents.EMPTY : title;
                }
            }
        }
        Discoveries known = after;
        after = dungeons(player.serverLevel(), at, after);
        if (after != known) {
            title = List.copyOf(after.dungeons()).getLast().theme().displayName();
            subtitle = Component.translatable("message.minesla.atlas.discovered");
        }
        if (after != before) {
            player.setData(ModAttachments.DISCOVERIES, after);
            announce(player, title, subtitle);
        }
    }

    private static Discoveries dungeons(ServerLevel level, BlockPos at, Discoveries found) {
        var structures = level.structureManager();
        if (!level.isLoaded(at) || !structures.hasAnyStructureAt(at)) {
            return found;
        }
        for (StructureStart start : structures.startsForStructure(new ChunkPos(at),
                structure -> structure instanceof DungeonStructure dungeon && dungeon.theme().isDungeon())) {
            if (structures.structureHasPieceAt(at, start)) {
                // A primeira peça é sempre a entrada.
                BlockPos entrance = start.getPieces().getFirst().getBoundingBox().getCenter();
                found = found.with(new Discoveries.Dungeon(((DungeonStructure) start.getStructure()).theme(), level.dimension(),
                        entrance.getX(), entrance.getZ()));
            }
        }
        return found;
    }

    private static void announce(ServerPlayer player, Component title, Component subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        player.playNotifySound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8F, 1);
    }

    /** Um nome aleatório do mundo, salvo com ele. O cliente guarda os mapas de cada mundo por este nome. */
    private static final class WorldId extends SavedData {
        private static final Factory<WorldId> FACTORY = new Factory<>(WorldId::new,
                (tag, registries) -> new WorldId(tag.hasUUID("id") ? tag.getUUID("id") : UUID.randomUUID()));

        private final UUID id;

        private WorldId() {
            this(UUID.randomUUID());
        }

        private WorldId(UUID id) {
            this.id = id;
            setDirty();
        }

        private static UUID of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_atlas").id;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putUUID("id", id);
            return tag;
        }
    }
}
