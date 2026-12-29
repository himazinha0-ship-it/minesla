package dev.minesla.rpg.kingdom.travel;

import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Leva alguém para longe sem parar o servidor. Um teletransporte comum faz o servidor inteiro esperar o terreno novo ser gerado, por dois ou
 * três segundos; aqui o terreno é pedido antes, e o jogador só vai quando ele está pronto.
 */
public final class Arrival {
    private static final int LONGEST = 600;
    private static final int LIFESPAN = 40;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("minesla_arrival", (one, two) -> Long.compare(one.toLong(), two.toLong()), LIFESPAN);
    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    private static final class Trip {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final Vec3 to;
        private final float yaw;
        /** Nas cidades um jogador pode ter construído bem no ponto de chegada. */
        private final boolean safe;
        private int age;

        private Trip(ServerPlayer player, ServerLevel level, Vec3 to, float yaw, boolean safe) {
            this.player = player;
            this.level = level;
            this.to = to;
            this.yaw = yaw;
            this.safe = safe;
        }
    }

    private Arrival() {}

    public static void clear() {
        TRIPS.clear();
    }

    public static boolean isPending(Player player) {
        return TRIPS.containsKey(player.getUUID());
    }

    /** @param site a cidade de destino, para os moradores já estarem prontos, ou {@code null} */
    public static void go(ServerPlayer player, ServerLevel level, Vec3 to, float yaw, @Nullable Site site) {
        if (site != null) {
            Residents.prepare(site);
        }
        TRIPS.put(player.getUUID(), new Trip(player, level, to, yaw, site != null));
        player.displayClientMessage(Component.translatable("message.minesla.arrival"), true);
    }

    /** O lugar livre mais perto, com chão e sem líquido, ou o próprio ponto se não houver nenhum. */
    static Vec3 free(ServerPlayer player, ServerLevel level, Vec3 to) {
        for (int reach = 0; reach <= 8; reach++) {
            for (int up : new int[] {0, 1, -1, 2, 3}) {
                for (int dx = -reach; dx <= reach; dx++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        Vec3 at = to.add(dx, up, dz);
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == reach && fits(player, level, at)) {
                            return at;
                        }
                    }
                }
            }
        }
        return to;
    }

    private static boolean fits(ServerPlayer player, ServerLevel level, Vec3 at) {
        AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(at);
        return level.noCollision(body) && !level.containsAnyLiquid(body) && !level.noCollision(body.move(0, -0.6, 0));
    }

    public static void tick() {
        for (Iterator<Trip> each = TRIPS.values().iterator(); each.hasNext(); ) {
            Trip trip = each.next();
            if (trip.player.isRemoved() || trip.player.hasDisconnected()) {
                each.remove();
                continue;
            }
            ChunkPos center = new ChunkPos(net.minecraft.core.BlockPos.containing(trip.to));
            if (trip.age % (LIFESPAN / 2) == 0) {
                trip.level.getChunkSource().addRegionTicket(TICKET, center, 3, center);
            }
            boolean ready = ChunkPos.rangeClosed(center, 1).allMatch(at -> trip.level.getChunkSource().getChunkNow(at.x, at.z) != null);
            if (++trip.age > 2 && ready || trip.age > LONGEST) {
                each.remove();
                Vec3 to = trip.safe ? free(trip.player, trip.level, trip.to) : trip.to;
                trip.player.teleportTo(trip.level, to.x, to.y, to.z, trip.yaw, 0);
            }
        }
    }
}
