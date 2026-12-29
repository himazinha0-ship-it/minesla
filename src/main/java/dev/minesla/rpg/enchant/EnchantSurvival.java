package dev.minesla.rpg.enchant;

import dev.minesla.rpg.backpack.BackpackTicker;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModAttributes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Encantamentos de armadura, e o que acontece quando o jogador quase morre ou morre. */
public final class EnchantSurvival {
    /** Tempo sem bater nem apanhar para a Regeneração começar. */
    private static final int PEACE_TICKS = 160;
    private static final int REGEN_TICKS = 40;
    private static final float DANGER = 0.3F;
    private static final int SHIELD_TICKS = 160;
    private static final int SHIELD_COOLDOWN = 1200;
    /** Quanto o jogo dá de vida extra por nível do efeito de Absorção. */
    private static final float ABSORPTION_STEP = 4;

    private EnchantSurvival() {}

    /** Permanentes, como os dos conjuntos, para a vida salva não ser cortada ao entrar no mundo. */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSlot().isArmor()) {
            put(player, Attributes.MAX_HEALTH, "enchant_vitality", 2 * Enchant.VITALITY.value(Enchant.VITALITY.total(player)));
            put(player, ModAttributes.MAX_MANA, "enchant_reservoir", Enchant.RESERVOIR.value(Enchant.RESERVOIR.total(player)));
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    private static void put(ServerPlayer player, Holder<Attribute> attribute, String id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (amount == 0) {
            instance.removeModifier(Minesla.id(id));
        } else {
            instance.addOrReplacePermanentModifier(new AttributeModifier(Minesla.id(id), amount, Operation.ADD_VALUE));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            EnchantCombat.state(attacker).lastFight = attacker.tickCount;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0) {
            return;
        }
        EnchantState state = EnchantCombat.state(player);
        state.lastFight = player.tickCount;
        int level = Enchant.LAST_BREATH.worn(player);
        if (level > 0 && player.isAlive() && player.getHealth() < player.getMaxHealth() * DANGER && player.tickCount >= state.nextShield) {
            state.nextShield = player.tickCount + SHIELD_COOLDOWN;
            int strength = Mth.ceil(player.getMaxHealth() * Enchant.LAST_BREATH.share(level) / ABSORPTION_STEP);
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, SHIELD_TICKS, strength - 1, false, false, true));
            SkillCast.ring(player, ParticleTypes.END_ROD, player.position().add(0, 1, 0), 0.8, 24);
            CombatService.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.6F);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % REGEN_TICKS == 0 && player.isAlive()
                && player.getHealth() < player.getMaxHealth() && player.tickCount - EnchantCombat.state(player).lastFight >= PEACE_TICKS) {
            int level = Enchant.REGENERATION.worn(player);
            if (level > 0) {
                player.heal(player.getMaxHealth() * Enchant.REGENERATION.share(level));
            }
        }
    }

    /** Depois dos duelos, que já poupam a vida, e antes de quem conta a morte. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || Enchant.PHOENIX.worn(player) == 0) {
            return;
        }
        long today = Journey.today(player);
        if (player.getData(ModAttachments.PHOENIX_DAY) == today) {
            return;
        }
        event.setCanceled(true);
        player.setData(ModAttachments.PHOENIX_DAY, today);
        player.setHealth(player.getMaxHealth() * Enchant.PHOENIX.share(1));
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false, true));
        Vec3 at = player.position().add(0, 1, 0);
        SkillCast.particles(player, ParticleTypes.FLAME, at, 90, 0.5, 0.18);
        SkillCast.ring(player, ParticleTypes.SOUL_FIRE_FLAME, at, 0.7, 36);
        CombatService.sound(player, SoundEvents.TOTEM_USE, 0.9F, 1.2F);
        player.displayClientMessage(Component.translatable("message.minesla.phoenix").withStyle(ChatFormatting.GOLD), true);
    }

    /** Alma Gêmea: o que tem o encantamento, ou a mochila com o chip de alma presa, não cai; fica guardado com o jogador até ele renascer, mesmo se ele sair do jogo. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        List<ItemStack> kept = new ArrayList<>(player.getData(ModAttachments.SOULBOUND));
        for (ItemEntity drop : List.copyOf(event.getDrops())) {
            if (Enchant.SOULMATE.level(drop.getItem()) > 0 || BackpackTicker.isSoulbound(player, drop.getItem())) {
                kept.add(drop.getItem().copy());
                event.getDrops().remove(drop);
            }
        }
        if (!kept.isEmpty()) {
            player.setData(ModAttachments.SOULBOUND, List.copyOf(kept));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<ItemStack> kept = player.getData(ModAttachments.SOULBOUND);
            player.setData(ModAttachments.SOULBOUND, List.of());
            for (ItemStack each : kept) {
                ItemStack stack = each.copy();
                EquipmentSlot slot = player.getEquipmentSlotForItem(stack);
                if (slot.isArmor() && player.getItemBySlot(slot).isEmpty()) {
                    player.setItemSlot(slot, stack);
                } else {
                    player.getInventory().placeItemBackInInventory(stack);
                }
            }
        }
    }

    /** A parte do dano mágico que passa pelas peças encantadas. Quem chama ainda aplica o limite de metade da armadura. */
    public static float magicLeft(LivingEntity entity) {
        return 1 - Math.min(1, Enchant.ARCANE_RESISTANCE.share(Enchant.ARCANE_RESISTANCE.total(entity)));
    }
}
