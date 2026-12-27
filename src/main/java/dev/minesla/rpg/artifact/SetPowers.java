package dev.minesla.rpg.artifact;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModAttributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Os bônus de 4 peças que dependem da luta. {@link dev.minesla.rpg.combat.Criticals} avisa de cada acerto. */
public final class SetPowers {
    private static final AttributeModifier HASTE = new AttributeModifier(Minesla.id("artifact_haste"), 0.25, Operation.ADD_MULTIPLIED_BASE);
    private static final int HASTE_TICKS = 100;
    private static final int ECHO_TICKS = 120;
    private static final float ECHO = 0.25F;
    private static final float CORNERED = 0.35F;
    private static final float AMBUSH = 0.4F;
    private static final float AMBUSH_HEALTH = 0.7F;
    private static final float BURNING = 0.3F;
    private static final float BURN_SECONDS = 4;
    private static final float MANA_PER_PERCENT = 20;
    private static final float TIDE_MAX = 0.35F;
    private static final float LIFE_STEAL = 0.05F;
    private static final float LIFE_STEAL_MAX = 4;
    private static final int LIFE_STEAL_TICKS = 20;
    private static final float ORACLE_MANA = 12;
    private static final int ORACLE_TICKS = 10;
    private static final int GROVE_TICKS = 40;
    private static final float GROVE_HEAL = 0.02F;

    private SetPowers() {}

    private static ArtifactState state(ServerPlayer player) {
        return player.getData(ModAttachments.ARTIFACT_STATE);
    }

    /** Quanto o conjunto de 4 peças multiplica um acerto. */
    public static float damage(ServerPlayer player, LivingEntity target, boolean magic) {
        float extra = 0;
        if (player.getHealth() < player.getMaxHealth() / 2 && Artifacts.hasFour(player, ArtifactSet.MOUNTAIN)) {
            extra += CORNERED;
        }
        if (target.getHealth() > target.getMaxHealth() * AMBUSH_HEALTH && Artifacts.hasFour(player, ArtifactSet.HUNTER)) {
            extra += AMBUSH;
        }
        if (target.isOnFire() && Artifacts.hasFour(player, ArtifactSet.EMBER)) {
            extra += BURNING;
        }
        if (magic && Artifacts.hasFour(player, ArtifactSet.TIDE)) {
            extra += Math.min(TIDE_MAX, ManaStatus.max(player) / MANA_PER_PERCENT / 100);
        }
        if (player.tickCount < state(player).echoUntil && Artifacts.hasFour(player, ArtifactSet.VOID_ECHO)) {
            extra += ECHO;
        }
        return 1 + extra;
    }

    /** Depois que o acerto feriu de verdade. */
    public static void onHit(ServerPlayer player, LivingEntity target, float damage, boolean magic, boolean critical) {
        ArtifactState state = state(player);
        if (player.tickCount >= state.nextHeal && Artifacts.hasFour(player, ArtifactSet.BLOOD_PACT)) {
            state.nextHeal = player.tickCount + LIFE_STEAL_TICKS;
            player.heal(Math.min(damage * LIFE_STEAL, LIFE_STEAL_MAX));
        }
        if (!critical) {
            return;
        }
        if (Artifacts.hasFour(player, ArtifactSet.STORM)) {
            state.hasteUntil = player.tickCount + HASTE_TICKS;
            AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
            if (!speed.hasModifier(HASTE.id())) {
                speed.addTransientModifier(HASTE);
            }
        }
        if (Artifacts.hasFour(player, ArtifactSet.EMBER)) {
            target.igniteForSeconds(BURN_SECONDS);
        }
        if (magic && player.tickCount >= state.nextMana && Artifacts.hasFour(player, ArtifactSet.ORACLE)) {
            state.nextMana = player.tickCount + ORACLE_TICKS;
            ManaStatus.restore(player, ORACLE_MANA);
        }
    }

    /** Uma habilidade de arma ou uma magia começou. */
    public static void onCast(ServerPlayer player) {
        state(player).echoUntil = player.tickCount + ECHO_TICKS;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        ArtifactState state = state(player);
        if (state.hasteUntil > 0 && player.tickCount >= state.hasteUntil) {
            state.hasteUntil = 0;
            player.getAttribute(Attributes.ATTACK_SPEED).removeModifier(HASTE.id());
        }
        if (player.tickCount % GROVE_TICKS == 0 && player.getHealth() < player.getMaxHealth()
                && Artifacts.hasFour(player, ArtifactSet.SACRED_GROVE)) {
            player.heal(player.getMaxHealth() * GROVE_HEAL);
        }
    }

    /** Antes de o jogador ser salvo, para o que estava na bandeja de melhoria voltar à mochila dele. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.containerMenu instanceof ArtifactMenu) {
            player.doCloseContainer();
        }
    }
}
