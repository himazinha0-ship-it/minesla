package dev.minesla.rpg.combat;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.registry.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Duas armas: a mão secundária ataca com o próprio dano, encantamentos e tempo de recarga. */
public final class OffhandCombat {
    /** A mão secundária é mais fraca, para que duas armas não dobrem o dano de uma. */
    private static final AttributeModifier PENALTY =
            new AttributeModifier(Minesla.id("offhand_penalty"), -0.25, Operation.ADD_MULTIPLIED_TOTAL);
    /** Folga para diferenças de um ou dois ticks entre cliente e servidor. */
    private static final float SERVER_TOLERANCE = 2;
    private static final double REACH_TOLERANCE = 3;

    private OffhandCombat() {}

    public static boolean isDualWielding(Player player) {
        return player.getMainHandItem().is(ModTags.ONE_HANDED) && player.getOffhandItem().is(ModTags.ONE_HANDED);
    }

    /** Ticks entre golpes da mão secundária, com a velocidade da arma que está nela. */
    public static float delay(Player player) {
        AttributeInstance current = player.getAttribute(Attributes.ATTACK_SPEED);
        AttributeInstance speed = new AttributeInstance(Attributes.ATTACK_SPEED, changed -> {});
        speed.replaceFrom(current);
        modifiers(player.getMainHandItem()).get(Attributes.ATTACK_SPEED)
                .forEach(modifier -> speed.removeModifier(modifier.id()));
        modifiers(player.getOffhandItem()).get(Attributes.ATTACK_SPEED).forEach(speed::addOrUpdateTransientModifier);
        return (float) (20.0 / speed.getValue());
    }

    private static Multimap<Holder<Attribute>, AttributeModifier> modifiers(ItemStack stack) {
        Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
        stack.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
        return modifiers;
    }

    /** @param target alvo que o cliente apontou, ou {@code null} para um golpe no ar */
    public static void attack(ServerPlayer player, Entity target) {
        CombatState state = CombatService.state(player);
        if (!isDualWielding(player) || player.isSpectator() || !player.isAlive() || state.busy(player)
                || player.tickCount - state.offhandAttackAt < delay(player) - SERVER_TOLERANCE) {
            return;
        }
        state.offhandAttackAt = player.tickCount;
        player.swing(InteractionHand.OFF_HAND, false);
        if (target != null && target != player && target.isAlive()
                && player.canInteractWithEntity(target.getBoundingBox(), REACH_TOLERANCE)) {
            strike(player, target, state);
        } else {
            CombatService.sound(player, SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.5F, 1.2F);
        }
    }

    /**
     * Troca as armas de mão só durante o golpe, para o ataque vanilla (crítico, varredura, encantamentos,
     * desgaste) valer para a arma secundária, e depois devolve tudo.
     */
    private static void strike(ServerPlayer player, Entity target, CombatState state) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        var mainModifiers = modifiers(main);
        var offModifiers = modifiers(off);
        int mainCharge = player.attackStrengthTicker;
        // Cada mão tem a sua recarga, então a invulnerabilidade deixada por uma não bloqueia a outra.
        int invulnerable = target.invulnerableTime;
        target.invulnerableTime = 0;

        hold(player, off, main);
        player.getAttributes().removeAttributeModifiers(mainModifiers);
        player.getAttributes().addTransientAttributeModifiers(offModifiers);
        AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        damage.addOrUpdateTransientModifier(PENALTY);
        player.attackStrengthTicker = 10_000;
        state.offhandAttacking = true;
        try {
            player.attack(target);
        } finally {
            state.offhandAttacking = false;
            // Se a arma quebrou no golpe, a mão principal ficou vazia e é isso que volta para a secundária.
            hold(player, main, player.getMainHandItem());
            damage.removeModifier(PENALTY.id());
            player.getAttributes().removeAttributeModifiers(offModifiers);
            player.getAttributes().addTransientAttributeModifiers(mainModifiers);
            player.attackStrengthTicker = mainCharge;
            if (target instanceof LivingEntity) {
                target.invulnerableTime = invulnerable;
            }
        }
    }

    private static void hold(ServerPlayer player, ItemStack main, ItemStack off) {
        player.getInventory().items.set(player.getInventory().selected, main);
        player.getInventory().offhand.set(0, off);
    }
}
