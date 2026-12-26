package dev.minesla.rpg.combat;

import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.network.DamageDealtPayload;
import dev.minesla.rpg.network.DamageDealtPayload.Hit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Conta a cada jogador o dano que ele causou, já depois das defesas do alvo. Só serve para mostrar na tela: um pacote por tick, no máximo. */
public final class DamageReport {
    private static final Map<UUID, Map<Integer, Hit>> PENDING = new LinkedHashMap<>();
    /** O golpe em andamento, se for crítico: quem bate e em quem. */
    private static int criticalAttacker = -1;
    private static int criticalTarget = -1;

    private DamageReport() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCriticalHit(CriticalHitEvent event) {
        if (!event.getEntity().level().isClientSide) {
            criticalAttacker = event.isCriticalHit() ? event.getEntity().getId() : -1;
            criticalTarget = event.getTarget().getId();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != victim && event.getNewDamage() > 0) {
            Hit hit = new Hit(victim.getId(), event.getNewDamage(), style(event.getSource(), player, victim));
            PENDING.computeIfAbsent(player.getUUID(), id -> new LinkedHashMap<>()).merge(hit.target(), hit,
                    (old, more) -> new Hit(old.target(), old.amount() + more.amount(), Math.max(old.style(), more.style())));
        }
    }

    private static int style(DamageSource source, Player player, LivingEntity victim) {
        if (source.is(MagicService.SPELL_DAMAGE)) {
            return DamageDealtPayload.MAGIC;
        }
        boolean critical = source.is(DamageTypes.PLAYER_ATTACK) && player.getId() == criticalAttacker && victim.getId() == criticalTarget;
        return critical ? DamageDealtPayload.CRITICAL : DamageDealtPayload.NORMAL;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        criticalAttacker = -1;
        PENDING.forEach((id, hits) -> {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                PacketDistributor.sendToPlayer(player, new DamageDealtPayload(new ArrayList<>(hits.values())));
            }
        });
        PENDING.clear();
    }
}
