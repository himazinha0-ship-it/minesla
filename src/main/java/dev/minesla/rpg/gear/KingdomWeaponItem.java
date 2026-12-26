package dev.minesla.rpg.gear;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jetbrains.annotations.Nullable;

/** Arma típica de um reino, vendida nas lojas dele. Não tem receita e pode deixar um efeito curto em quem acerta. */
public class KingdomWeaponItem extends Item {
    private static final int DURABILITY = 2100;

    private final ItemLike repair;
    private final boolean sweeps;
    private final @Nullable Supplier<MobEffectInstance> mark;

    /**
     * @param speed golpes por segundo
     * @param mark  efeito novo para cada golpe, ou {@code null} se a arma faz outra coisa ao acertar
     */
    public KingdomWeaponItem(ItemLike repair, float damage, float speed, float reach, boolean sweeps, @Nullable Supplier<MobEffectInstance> mark,
            Properties properties) {
        super(properties.durability(DURABILITY).rarity(Rarity.RARE).attributes(WeaponItem.attributes(damage, speed, reach)));
        this.repair = repair;
        this.sweeps = sweeps;
        this.mark = mark;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(repair.asItem());
    }

    @Override
    public int getEnchantmentValue() {
        return 16;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (mark != null) {
            target.addEffect(mark.get(), attacker);
        }
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.SWORD_SWEEP && sweeps;
    }
}
