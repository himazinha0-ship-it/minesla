package dev.minesla.rpg.gear;

import dev.minesla.rpg.kingdom.food.AshenSkinEffect;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class GearEvents {
    /** Parte do dano que o Escudo Glacial deixa passar. */
    private static final float SHIELDED = 0.6F;

    private GearEvents() {}

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSlot().isArmor()) {
            ArmorSet.update(player);
        }
    }

    /** Panos de Solária, por peça, e comidas de Cindária: diminuem o dano de fogo e de lava. */
    @SubscribeEvent
    public static void onFireDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
            event.setAmount(event.getAmount() * KingdomArmorItem.fireLeft(event.getEntity()) * AshenSkinEffect.fireLeft(event.getEntity()));
        }
    }

    /** O Escudo Glacial segura parte do golpe e congela quem bateu de perto. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().hasEffect(ModEffects.GLACIAL_SHIELD)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        event.setAmount(event.getAmount() * SHIELDED);
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker) {
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3, false, false, true));
            attacker.setTicksFrozen(attacker.getTicksRequiredToFreeze() + 80);
        }
    }
}
