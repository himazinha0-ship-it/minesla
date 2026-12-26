package dev.minesla.rpg.gear;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.Criticals;
import dev.minesla.rpg.enchant.EnchantSurvival;
import dev.minesla.rpg.gear.SetPower.Kind;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.registry.ModAttributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

/** Aplica os buffs de conjunto que mudam dano e cura. Os de custo e recarga ficam em quem cobra. */
public final class SetPowerEvents {
    /** Abaixo desta parte da vida, {@link Kind#LAST_STAND} age. */
    private static final float LOW = 0.4F;
    /** O máximo que um golpe cura, como parte da vida total. */
    private static final float LEECH_CAP = 0.03F;

    /** Por mais que se empilhem cortes, a armadura nunca tira mais que a outra metade (pedido do Ever). */
    private static final float ALWAYS_LEFT = 0.5F;

    private SetPowerEvents() {}

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (attacker(source, victim) instanceof LivingEntity attacker) {
            float more = victim.getHealth() < victim.getMaxHealth() / 2 ? SetPower.strength(attacker, Kind.EXECUTE) : 0;
            // Quem é imune ao fogo não queima, mas também não anula o buff.
            if (victim.isOnFire() || victim.fireImmune()) {
                more += SetPower.strength(attacker, Kind.BURN);
            }
            event.setAmount(event.getAmount() * (1 + more));
        }
    }

    /** Depois da Defesa e da armadura: 10 de dano com um corte de 30% viram 7. O resto é dividido com a mana, se houver o buff. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        event.setNewDamage(event.getNewDamage() * damageLeft(victim, isMagic(event.getSource())));
        if (victim instanceof ServerPlayer player) {
            float paid = Math.min(event.getNewDamage() * SetPower.strength(player, Kind.MANA_SHIELD), ManaStatus.current(player));
            if (paid > 0) {
                ManaStatus.drain(player, paid);
                event.setNewDamage(event.getNewDamage() - paid);
            }
        }
    }

    /** A parte do dano que sobra depois dos cortes da armadura; nunca menos que {@link #ALWAYS_LEFT}. */
    public static float damageLeft(LivingEntity entity) {
        return damageLeft(entity, false);
    }

    private static boolean isMagic(DamageSource source) {
        return source.is(MagicService.SPELL_DAMAGE) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC);
    }

    /** @param magic se a Resistência Arcana também conta */
    public static float damageLeft(LivingEntity entity, boolean magic) {
        AttributeInstance cut = entity.getAttribute(ModAttributes.DAMAGE_CUT);
        float left = cut == null ? 1 : 1 - (float) cut.getValue();
        if (entity.getHealth() < entity.getMaxHealth() * LOW) {
            left *= 1 - SetPower.strength(entity, Kind.LAST_STAND);
        }
        if (magic) {
            left *= EnchantSurvival.magicLeft(entity);
        }
        return Math.max(ALWAYS_LEFT, left);
    }

    /** O crítico garantido de {@link Kind#COMBO}; quanto ele causa vem do dano crítico do jogador. */
    @SubscribeEvent
    public static void onCriticalHit(CriticalHitEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof LivingEntity) {
            if (SetPower.strength(player, Kind.COMBO) > 0 && CombatService.state(player).countHit()) {
                Criticals.forceNext(player);
            }
        }
    }

    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (!(attacker(source, victim) instanceof LivingEntity attacker) || victim.level().isClientSide) {
            return;
        }
        if (SetPower.strength(attacker, Kind.BURN) > 0) {
            victim.igniteForSeconds(3);
        }
        float leech = SetPower.strength(attacker, Kind.LEECH);
        if (leech > 0) {
            attacker.heal(Math.min(event.getNewDamage() * leech, attacker.getMaxHealth() * LEECH_CAP));
        }
        float thorns = SetPower.strength(victim, Kind.THORNS);
        if (thorns > 0 && source.getDirectEntity() == attacker && attacker.isAlive()) {
            // Os espinhos não podem gastar a espera do alvo, senão atrapalhariam o próximo golpe de quem os veste.
            int before = attacker.invulnerableTime;
            attacker.invulnerableTime = 0;
            attacker.hurt(victim.damageSources().thorns(victim), event.getOriginalDamage() * thorns);
            attacker.invulnerableTime = before;
        }
    }

    /** Quem causou um golpe ou uma magia. Espinhos ficam de fora, para dois conjuntos não se baterem sem fim. */
    private static LivingEntity attacker(DamageSource source, LivingEntity victim) {
        return source.getEntity() instanceof LivingEntity attacker && attacker != victim && !source.is(DamageTypes.THORNS) ? attacker : null;
    }
}
