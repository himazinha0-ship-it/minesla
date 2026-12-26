package dev.minesla.rpg.kingdom.gateway;

import dev.minesla.rpg.kingdom.court.RoyalScenes;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.travel.Travel;
import dev.minesla.rpg.kingdom.world.Isles;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.GatePayload;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** A primeira entrada em Estelária: a guarda saúda, a grade sobe e o jogador atravessa o portão. Só acontece uma vez. */
public final class GateScenes {
    public static final int TICKS = 200;
    /** De onde e até onde o jogador anda, em blocos contados da muralha. */
    private static final int FROM = 30;
    private static final int TO = -24;
    private static final String SEEN = "star_gate_seen";

    private static final Map<UUID, Integer> RUNNING = new HashMap<>();

    private GateScenes() {}

    public static void clear() {
        RUNNING.clear();
    }

    public static boolean isWatching(ServerPlayer player) {
        return RUNNING.containsKey(player.getUUID());
    }

    private static Vec3 at(Site site, int away) {
        return new Vec3(site.x(), Isles.deck(site) + 1, site.z() + site.size() / 2.0 + away);
    }

    /** Um jogador com direito de entrar está na ilha: se veio pela ponte e é a primeira vez, a cena começa. */
    static void arrive(ServerPlayer player, Site site) {
        BlockPos pos = player.blockPosition();
        if (isWatching(player) || Reputation.of(player).feat(SEEN) > 0 || !Isles.isBridge(pos.getX(), pos.getZ()) || player.isSpectator()
                || Math.abs(pos.getY() - Isles.deck(site) - 1) > 3 || RoyalScenes.isWatching(player) || Travel.isRiding(player)) {
            return;
        }
        Reputation.feat(player, SEEN, 1);
        player.stopRiding();
        Vec3 from = at(site, FROM);
        player.teleportTo(player.serverLevel(), from.x, from.y, from.z, 180, 0);
        RUNNING.put(player.getUUID(), 0);
        PacketDistributor.sendToPlayer(player, new GatePayload(true, from, at(site, TO)));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isWatching(player)) {
            return;
        }
        int age = RUNNING.merge(player.getUUID(), 1, Integer::sum);
        if (age == 20 || age == 150) {
            player.level().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(48), guard -> guard.resident() != null
                    && guard.resident().job().isArmed()).forEach(guard -> guard.setGesture(age == 20 ? Gesture.RAISE : Gesture.NONE));
        }
        if (age >= TICKS || !player.isAlive()) {
            skip(player);
        }
    }

    public static void skip(ServerPlayer player) {
        if (RUNNING.remove(player.getUUID()) == null) {
            return;
        }
        Site site = dev.minesla.rpg.kingdom.world.KingdomMap.lone(player.serverLevel());
        if (site != null && player.isAlive()) {
            Vec3 to = at(site, TO);
            player.teleportTo(player.serverLevel(), to.x, to.y, to.z, 180, 0);
        }
        if (!player.hasDisconnected()) {
            PacketDistributor.sendToPlayer(player, new GatePayload(false, Vec3.ZERO, Vec3.ZERO));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            skip(player);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isWatching(player)) {
            event.setCanceled(true);
        }
    }
}
