package dev.minesla.rpg.gear;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Arma única, tirada de um boss. Não tem receita; conserta com o minério da dimensão dele. */
public final class BossWeaponItem extends Item {
    private static final int DURABILITY = 2600;

    private final OreMaterial repair;
    private final boolean sweeps;

    /** @param speed golpes por segundo */
    public BossWeaponItem(OreMaterial repair, float damage, float speed, float reach, boolean sweeps, Properties properties) {
        super(properties.durability(DURABILITY).rarity(Rarity.EPIC).fireResistant()
                .attributes(WeaponItem.attributes(damage, speed, reach)));
        this.repair = repair;
        this.sweeps = sweeps;
    }

    /** O minério que a conserta, e que diz o quanto ela vale. */
    public OreMaterial material() {
        return repair;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return repair.tier().getRepairIngredient().test(ingredient);
    }

    @Override
    public int getEnchantmentValue() {
        return 18;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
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
