package dev.minesla.rpg.magic;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.kingdom.guild.Challenge;
import dev.minesla.rpg.gear.SetPower;
import dev.minesla.rpg.network.SpellCastPayload;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Regras de conjuração. O servidor decide; o cliente mostra. */
public final class MagicService {
    public static final ResourceKey<DamageType> SPELL_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Minesla.id("spell"));

    /** Ticks entre o fim da magia e a repetição dela, e a força da repetição. */
    private static final int ECHO_DELAY = 4;
    private static final float ECHO_POWER = 0.5F;

    private MagicService() {}

    /** Os dois lados usam este teste: o cliente, para avisar que falta mana. */
    public static boolean canCast(Player player, Spell spell) {
        return CombatService.canAct(player) && ManaStatus.cooldown(player, spell) == 0
                && (player.getAbilities().instabuild || ManaStatus.current(player) >= ManaStatus.cost(player, spell));
    }

    public static void cast(ServerPlayer player, Spell spell, float staffPower) {
        if (!canCast(player, spell)) {
            return;
        }
        float power = staffPower * (float) player.getAttributeValue(ModAttributes.SPELL_POWER);
        ItemStack staff = StaffItem.held(player);
        power *= 1 + Enchant.ARCANE_POWER.share(Enchant.ARCANE_POWER.level(staff));
        float area = 1 + Enchant.AMPLITUDE.share(Enchant.AMPLITUDE.level(staff));
        float combo = SetPower.strength(player, SetPower.Kind.SPELL_COMBO);
        if (combo > 0 && CombatService.state(player).countSpell()) {
            power *= 1 + combo;
        }
        if (!CombatService.begin(player, spell.duration(), new SpellCast(spell, power, area))) {
            return;
        }
        if (!player.getAbilities().instabuild) {
            ManaStatus.spend(player, spell);
        }
        Challenge.onSpell(player);
        if (spell.echoes() && player.getRandom().nextFloat() < Enchant.ECHO.share(Enchant.ECHO.level(staff))) {
            CombatService.echo(player, spell.duration() + ECHO_DELAY, new SpellCast(spell, power * ECHO_POWER, area));
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SpellCastPayload(player.getId(), spell));
        CombatService.sound(player, switch (spell.school()) {
            case FIRE -> SoundEvents.BLAZE_SHOOT;
            case ICE -> SoundEvents.PLAYER_HURT_FREEZE;
            case LIGHTNING -> SoundEvents.TRIDENT_RETURN;
            case VOID -> SoundEvents.ILLUSIONER_CAST_SPELL;
        }, 0.5F, 1.3F);
    }

    /** Dano mágico que não é de escola nenhuma, e por isso não acerta fraquezas. */
    public static boolean hurt(ServerPlayer caster, Entity direct, LivingEntity target, float amount) {
        return hurt(null, caster, direct, target, amount);
    }

    /** Dano mágico: a armadura protege, mas os golpes seguidos não são ignorados. */
    public static boolean hurt(@Nullable School school, ServerPlayer caster, Entity direct, LivingEntity target, float amount) {
        target.invulnerableTime = 0;
        DamageSource source = new SpellDamageSource(caster.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(SPELL_DAMAGE), direct, caster, school);
        if (!target.hurt(source, amount)) {
            return false;
        }
        caster.setLastHurtMob(target);
        return true;
    }

    /** Guarda no cajado a magia escolhida na roda. */
    public static void select(ServerPlayer player, int index) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof StaffItem staff && index >= 0 && index < staff.spells().size()) {
            stack.set(ModComponents.SELECTED_SPELL, index);
        }
    }
}
