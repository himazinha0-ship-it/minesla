package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** Quem corre até cada jogador para contar que a guerra começou e perguntar de que lado ele fica. */
final class Messengers {
    /** Quanto tempo ele espera uma resposta, em ticks. */
    private static final int PATIENCE = 1800;

    private static final Set<UUID> WAITING = new HashSet<>();
    private static final Map<UUID, Soldier> SENT = new HashMap<>();

    private Messengers() {}

    static void clear() {
        WAITING.clear();
        SENT.clear();
    }

    static void call(ServerLevel level) {
        level.getServer().getPlayerList().getPlayers().forEach(player -> WAITING.add(player.getUUID()));
    }

    static Soldier of(ServerPlayer player) {
        return SENT.get(player.getUUID());
    }

    /** Uma vez por segundo. */
    static void tick(ServerLevel level, War war) {
        for (UUID id : List.copyOf(WAITING)) {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
                    && level.canSeeSky(BlockPos.containing(player.getEyePosition())) && player.getLastHurtByMob() == null) {
                WAITING.remove(id);
                if (!war.begun && !war.hasChosen(id)) {
                    send(level, war, player);
                }
            }
        }
        SENT.entrySet().removeIf(entry -> {
            Soldier messenger = entry.getValue();
            ServerPlayer player = level.getPlayerByUUID(entry.getKey()) instanceof ServerPlayer found ? found : null;
            if (messenger.isRemoved() || player == null || messenger.tickCount > PATIENCE || war.hasChosen(entry.getKey())) {
                messenger.discard();
                return true;
            }
            double away = messenger.distanceTo(player);
            messenger.stationAt(away > 3 ? player.position() : messenger.position());
            // Quem ficou preso em um telhado ou atrás de um muro também precisa chegar.
            boolean late = messenger.tickCount > 200 && messenger.tickCount % 100 < 20 && away > 6;
            if (away > 40 || late) {
                var spot = Adventures.besides(player);
                if (spot != null) {
                    messenger.teleportTo(spot.x, spot.y, spot.z);
                }
            } else if (away < 6 && messenger.tickCount % 200 < 20) {
                SpeechPayload.say(messenger, Component.translatable("border.minesla.messenger.call"));
            }
            return false;
        });
    }

    private static void send(ServerLevel level, War war, ServerPlayer player) {
        // Vem do país que mais gosta do jogador.
        Country from = Reputation.of(player).in(war.first()) >= Reputation.of(player).in(war.second()) ? war.first() : war.second();
        double angle = Math.toRadians(player.getYRot() - 90) + (level.random.nextDouble() - 0.5);
        BlockPos at = Adventures.ground(level, player.getX() + Math.cos(angle) * 14, player.getZ() + Math.sin(angle) * 14);
        if (Math.abs(at.getY() - player.getY()) > 8) {
            var spot = Adventures.besides(player);
            at = spot == null ? player.blockPosition() : BlockPos.containing(spot);
        }
        Soldier messenger = ModEntities.SOLDIER.get().create(level);
        messenger.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Mth.wrapDegrees(player.getYRot()), 0);
        messenger.become(from, Duty.MESSENGER, war.post(), 20, level.random.nextInt(4));
        level.addFreshEntity(messenger);
        SENT.put(player.getUUID(), messenger);
    }
}
