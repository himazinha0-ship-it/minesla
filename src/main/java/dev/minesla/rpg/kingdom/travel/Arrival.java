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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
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
        private int age;

        private Trip(ServerPlayer player, ServerLevel level, Vec3 to, float yaw) {
            this.player = player;
            this.level = level;
            this.to = to;
            this.yaw = yaw;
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
        TRIPS.put(player.getUUID(), new Trip(player, level, to, yaw));
        player.displayClientMessage(Component.translatable("message.minesla.arrival"), true);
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
                trip.player.teleportTo(trip.level, trip.to.x, trip.to.y, trip.to.z, trip.yaw, 0);
            }
        }
    }
}
