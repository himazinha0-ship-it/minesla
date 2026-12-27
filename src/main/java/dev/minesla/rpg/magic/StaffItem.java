package dev.minesla.rpg.magic;

import dev.minesla.rpg.gear.WeaponItem;
import dev.minesla.rpg.registry.ModComponents;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Cajado de uma escola. O nível decide quantas magias ele conhece e a força delas. */
public final class StaffItem extends Item {
    public enum Tier {
        APPRENTICE(2, 1.0F), ADEPT(4, 1.45F), MASTER(5, 2.0F), ARCHMAGE(6, 2.6F);

        private final int spells;
        private final float power;

        Tier(int spells, float power) {
            this.spells = spells;
            this.power = power;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final School school;
    private final Tier tier;
    private final float power;

    public StaffItem(School school, Tier tier, Properties properties) {
        this(school, tier, tier.power, properties);
    }

    /** @param power quanto multiplica as magias, no lugar do normal do nível */
    public StaffItem(School school, Tier tier, float power, Properties properties) {
        super(properties.stacksTo(1).attributes(WeaponItem.attributes(2 + tier.ordinal(), 1.4F, 0)));
        this.school = school;
        this.tier = tier;
        this.power = power;
    }

    /** O cajado em uso: o da mão principal ou, sem ele, o da outra. Vazio se não há nenhum. */
    public static ItemStack held(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof StaffItem) {
                return player.getItemInHand(hand);
            }
        }
        return ItemStack.EMPTY;
    }

    public Tier tier() {
        return tier;
    }

    public School school() {
        return school;
    }

    public float power() {
        return power;
    }

    /** Magias que este cajado conhece, na ordem da roda. */
    public List<Spell> spells() {
        return Spell.of(school).subList(0, tier.spells);
    }

    public Spell selected(ItemStack stack) {
        int index = stack.getOrDefault(ModComponents.SELECTED_SPELL, 0);
        return spells().get(Math.clamp(index, 0, tier.spells - 1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Spell spell = selected(stack);
        if (player instanceof ServerPlayer serverPlayer) {
            MagicService.cast(serverPlayer, spell, power());
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.minesla.staff.power", String.format(Locale.ROOT, "%.0f", power * 100))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        Spell selected = selected(stack);
        for (Spell spell : spells()) {
            tooltip.add(Component.literal(spell == selected ? "» " : "  ").append(spell.displayName())
                    .append(Component.translatable("tooltip.minesla.spell.cost", (int) spell.cost()))
                    .withStyle(spell == selected ? ChatFormatting.WHITE : ChatFormatting.GRAY));
        }
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }
}
