package dev.minesla.rpg.finale;

import dev.minesla.rpg.network.FinalePayload;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Uma cena que o grupo inteiro vê ao mesmo tempo. Só é pulada quando todos seguram a tecla. */
public final class GroupScene {
    public enum Kind {
        /** Os cinco reis entram na sala do trono, um por um, cada um com a sua guarda. */
        ARRIVAL(340),
        /** Orin abre o portal, e todos atravessam. */
        PORTAL(230),
        /** O dragão sai da escuridão e ruge. */
        RISE(280),
        /** O dragão cai e se desfaz, e os reis comemoram com o jogador. */
        FALL(380),
        END(0);

        public final int ticks;

        Kind(int ticks) {
            this.ticks = ticks;
        }
    }

    private final Kind kind;
    private final Set<UUID> wantOut = new HashSet<>();
    private int age;

    GroupScene(Kind kind) {
        this.kind = kind;
    }

    static GroupScene start(Kind kind, ServerLevel level, List<ServerPlayer> party, Vec3 origin, float yaw, List<Integer> actors) {
        for (int i = 0; i < party.size(); i++) {
            ServerPlayer player = party.get(i);
            player.stopRiding();
            player.closeContainer();
            Vec3 at = spot(kind, origin, yaw, i, 0);
            player.teleportTo(level, at.x, at.y, at.z, yaw(kind, yaw), 0);
            PacketDistributor.sendToPlayer(player, new FinalePayload(kind, origin, yaw, i, actors));
        }
        return new GroupScene(kind);
    }

    public static Vec3 local(Vec3 origin, float yaw, double ahead, double side, double up) {
        Vec3 way = Vec3.directionFromRotation(0, yaw);
        return origin.add(way.scale(ahead)).add(way.yRot((float) -Math.PI / 2).scale(side)).add(0, up, 0);
    }

    /** O lugar da pessoa de número {@code place} do grupo: 0, 1, -1, 2, -2... */
    private static double row(int place) {
        return (place + 1) / 2 * (place % 2 == 0 ? -1.6 : 1.6);
    }

    /** Onde o jogador fica em cada momento. O servidor usa o começo e o cliente, o resto. */
    public static Vec3 spot(Kind kind, Vec3 origin, float yaw, int place, float age) {
        return switch (kind) {
            case ARRIVAL -> local(origin, yaw, 5.5, 5 + place * 1.4, -1);
            case PORTAL -> {
                float walked = Math.clamp((age - 120) / 90F, 0, 1);
                yield local(origin, yaw, 5.5 + walked * 15.5, (5 + place * 1.4) * (1 - walked), -1);
            }
            case RISE -> local(origin, yaw, -42, row(place), 0);
            case FALL -> local(origin, yaw, -24, row(place), 0);
            case END -> origin;
        };
    }

    /** Para onde o jogador olha. */
    public static float yaw(Kind kind, float yaw) {
        return kind == Kind.ARRIVAL || kind == Kind.PORTAL || kind == Kind.RISE || kind == Kind.FALL ? yaw : 0;
    }

    Kind kind() {
        return kind;
    }

    int age() {
        return age;
    }

    void skip(ServerPlayer player) {
        wantOut.add(player.getUUID());
    }

    /** @return se a cena acabou, no tempo dela ou porque todos quiseram pular */
    boolean tick(List<ServerPlayer> party) {
        age++;
        return age >= kind.ticks || !party.isEmpty() && party.stream().allMatch(player -> wantOut.contains(player.getUUID()));
    }

    static void end(List<ServerPlayer> party) {
        party.forEach(GroupScene::end);
    }

    static void end(ServerPlayer player) {
        if (!player.hasDisconnected()) {
            PacketDistributor.sendToPlayer(player, new FinalePayload(Kind.END, Vec3.ZERO, 0, 0, List.of()));
        }
    }
}
