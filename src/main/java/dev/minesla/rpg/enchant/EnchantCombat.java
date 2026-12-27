package dev.minesla.rpg.enchant;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.CombatStatus;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.entity.SpellZone;
import dev.minesla.rpg.kingdom.trade.CrownItem;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.network.ImpactPayload;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Encantamentos de armas e cajados. {@link dev.minesla.rpg.combat.Criticals} avisa de cada acerto; custos e recargas ficam em quem cobra. */
public final class EnchantCombat {
    /** Sangramento e onda da Ceifadora. Não conta como golpe, então não chama outros encantamentos nem dá crítico. */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Minesla.id("enchantment"));

    private static final float LOW_HEALTH = 0.35F;
    private static final int BLEED_TICKS = 80;
    private static final int FURY_STACKS = 10;
    private static final int FURY_TICKS = 60;
    private static final int HEAL_TICKS = 10;
    /** O máximo que uma cura do Roubo de Vida dá, como parte da vida total. */
    private static final float HEAL_CAP = 0.015F;
    private static final int BREATH_TICKS = 5;
    private static final int METEOR_HITS = 10;
    private static final int METEOR_TICKS = 60;
    /** O meteoro da magia causa isto com poder 1. */
    private static final float METEOR_DAMAGE = 45;
    private static final float METEOR_SIZE = 0.6F;
    private static final double REAPER_RADIUS = 4.5;

    private static final Map<LivingEntity, Wound> WOUNDS = new HashMap<>();

    private static final class Wound {
        private ServerPlayer owner;
        private float damage;
        private int left;
    }

    private EnchantCombat() {}

    static EnchantState state(ServerPlayer player) {
        return player.getData(ModAttachments.ENCHANT_STATE);
    }

    /** Quanto os encantamentos multiplicam um acerto de arma, flecha ou magia. Eles somam entre si. */
    public static float damage(ServerPlayer player, LivingEntity target, DamageSource source) {
        EnchantState state = state(player);
        float extra = player.tickCount < state.counterUntil ? Enchant.COUNTER.share(Enchant.COUNTER.worn(player)) : 0;
        ItemStack weapon = source.is(MagicService.SPELL_DAMAGE) ? null : source.getWeaponItem();
        if (weapon == null) {
            return 1 + extra;
        }
        if (target.getHealth() < target.getMaxHealth() * LOW_HEALTH) {
            extra += Enchant.EXECUTIONER.share(Enchant.EXECUTIONER.level(weapon));
        }
        if (target.getHealth() >= target.getMaxHealth()) {
            extra += Enchant.FIRST_STRIKE.share(Enchant.FIRST_STRIKE.level(weapon));
        }
        if (target.getType().is(Tags.EntityTypes.BOSSES)) {
            extra += Enchant.BOSS_HUNTER.share(Enchant.BOSS_HUNTER.level(weapon));
        }
        if (player.tickCount - state.lastHit <= FURY_TICKS) {
            extra += Enchant.FURY.share(Enchant.FURY.level(weapon)) * state.fury / FURY_STACKS;
        }
        return 1 + extra;
    }

    /** Depois que um acerto de arma, flecha ou magia feriu de verdade. */
    public static void onHit(ServerPlayer player, LivingEntity target, float dealt, DamageSource source) {
        ItemStack weapon = source.is(MagicService.SPELL_DAMAGE) ? null : source.getWeaponItem();
        if (weapon == null) {
            return;
        }
        EnchantState state = state(player);
        state.fury = player.tickCount - state.lastHit <= FURY_TICKS ? Math.min(FURY_STACKS, state.fury + 1) : 1;
        state.lastHit = player.tickCount;

        int bleeding = Enchant.BLEEDING.level(weapon);
        if (bleeding > 0 && target.isAlive()) {
            Wound wound = WOUNDS.computeIfAbsent(target, each -> new Wound());
            float damage = SkillCast.power(player) * Enchant.BLEEDING.share(bleeding);
            // Um corte mais fraco não apaga um mais forte que ainda sangra.
            if (wound.left <= 0 || damage >= wound.damage) {
                wound.owner = player;
                wound.damage = damage;
            }
            // Mantém o passo de um segundo, senão quem bate rápido nunca deixaria sangrar.
            wound.left = BLEED_TICKS + wound.left % 20;
        }
        int steal = Enchant.LIFE_STEAL.level(weapon);
        if (steal > 0 && player.tickCount >= state.nextHeal) {
            state.nextHeal = player.tickCount + HEAL_TICKS;
            player.heal(Math.min(dealt * Enchant.LIFE_STEAL.share(steal), player.getMaxHealth() * HEAL_CAP));
        }
        int breath = Enchant.BREATH.level(weapon);
        if (breath > 0 && player.tickCount >= state.nextBreath) {
            state.nextBreath = player.tickCount + BREATH_TICKS;
            CombatStatus.refund(player, CombatStatus.maxEnergy(player) * Enchant.BREATH.share(breath));
        }
        if (Enchant.METEOR.level(weapon) > 0 && ++state.meteorHits >= METEOR_HITS && player.tickCount >= state.nextMeteor) {
            state.meteorHits = 0;
            state.nextMeteor = player.tickCount + METEOR_TICKS;
            SpellZone.harmlessMeteor(player, target.position(), SkillCast.power(player) * Enchant.METEOR.share(1) / METEOR_DAMAGE, METEOR_SIZE);
        }
    }

    /** Um parry perfeito acabou de acontecer. */
    public static void onParry(ServerPlayer player) {
        state(player).counterUntil = player.tickCount + 60;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (Map.Entry<LivingEntity, Wound> entry : Map.copyOf(WOUNDS).entrySet()) {
            LivingEntity target = entry.getKey();
            Wound wound = entry.getValue();
            if (wound.left-- <= 0 || !target.isAlive() || target.isRemoved() || wound.owner.isRemoved()) {
                WOUNDS.remove(target);
            } else if (wound.left % 20 == 0) {
                wound.owner.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY(0.6), target.getZ(), 4,
                        target.getBbWidth() * 0.3, target.getBbHeight() * 0.2, target.getBbWidth() * 0.3, 0.05);
                hurt(wound.owner, target, wound.damage);
            }
        }
    }

    /** Vencer com a arma encantada solta a onda; vencer com magia devolve mana. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKill(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();
        if (!(source.getEntity() instanceof ServerPlayer player) || victim == player) {
            return;
        }
        if (source.is(MagicService.SPELL_DAMAGE)) {
            int siphon = Enchant.SIPHON.level(StaffItem.held(player));
            if (siphon > 0) {
                ManaStatus.restore(player, ManaStatus.max(player) * Enchant.SIPHON.share(siphon));
            }
        } else if (!source.is(DAMAGE) && Enchant.REAPER.level(source.getWeaponItem()) > 0) {
            reap(player, victim);
        }
    }

    private static void reap(ServerPlayer player, LivingEntity victim) {
        Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.4, 0);
        SkillCast.ring(player, ParticleTypes.SOUL, at, 0.6, 28);
        SkillCast.particles(player, ParticleTypes.SWEEP_ATTACK, at, 8, 1.6, 0);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new ImpactPayload(victim.position(), 0.35F, (float) REAPER_RADIUS, 0x7A5CD0));
        CombatService.sound(player, SoundEvents.SOUL_ESCAPE.value(), 1.4F, 0.7F);
        for (LivingEntity target : SkillCast.enemies(player, victim.getBoundingBox().inflate(REAPER_RADIUS))) {
            if (target != victim && target.distanceTo(victim) <= REAPER_RADIUS + target.getBbWidth() / 2) {
                hurt(player, target, SkillCast.power(player) * Enchant.REAPER.share(1));
            }
        }
    }

    /** Dano que não é golpe. A espera do alvo fica como estava, para não atrapalhar o próximo golpe de verdade. */
    private static void hurt(ServerPlayer player, LivingEntity target, float amount) {
        int before = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurt(new DamageSource(player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE), player), amount);
        target.invulnerableTime = before;
    }

    /** Mais Coroas de quem as deixa cair. A sobra da conta vira chance de mais uma. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int level = Math.max(Enchant.MERCENARY.level(player.getMainHandItem()), Enchant.MERCENARY.level(player.getOffhandItem()));
        if (level == 0) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.getItem() instanceof CrownItem) {
                float more = stack.getCount() * Enchant.MERCENARY.share(level);
                stack.setCount(Math.min(stack.getMaxStackSize(), stack.getCount() + Mth.floor(more + player.getRandom().nextFloat())));
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        WOUNDS.clear();
    }
}
