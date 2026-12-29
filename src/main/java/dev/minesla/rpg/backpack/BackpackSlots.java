package dev.minesla.rpg.backpack;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import dev.minesla.rpg.utility.Gadget;
import net.neoforged.neoforge.event.EventHooks;

/** Os tipos de espaço da tela da mochila. A posição de cada um é decidida pela tela. */
public final class BackpackSlots {
    private BackpackSlots() {}

    /** Um espaço que aceita várias pilhas do mesmo item. */
    public static class Deep extends Slot {
        private final int multiplier;
        /** A tela esconde os que estão fora da parte visível. O servidor não liga para isto. */
        public boolean shown = true;

        Deep(Container container, int index, int multiplier) {
            super(container, index, 0, 0);
            this.multiplier = multiplier;
        }

        @Override
        public boolean isActive() {
            return shown;
        }

        @Override
        public int getMaxStackSize() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return Backpack.limit(stack, multiplier);
        }

        /** Uma pilha maior que o normal não pode ir inteira para o cursor em uma troca. */
        @Override
        public boolean mayPlace(ItemStack stack) {
            ItemStack here = getItem();
            return accepts(stack) && (here.getCount() <= here.getMaxStackSize() || ItemStack.isSameItemSameComponents(here, stack));
        }

        protected boolean accepts(ItemStack stack) {
            return stack.canFitInsideContainerItems();
        }

        /** Sai no máximo uma pilha normal por vez. */
        @Override
        public ItemStack remove(int count) {
            return super.remove(Math.min(count, getItem().getMaxStackSize()));
        }
    }

    /** Comida, cura ou entrada da fornalha. */
    static final class Input extends Deep {
        private final ChipType type;
        private final Level level;

        Input(Container container, int index, int multiplier, ChipType type, Level level) {
            super(container, index, multiplier);
            this.type = type;
            this.level = level;
        }

        @Override
        protected boolean accepts(ItemStack stack) {
            return super.accepts(stack) && switch (type) {
                case EAT -> stack.has(DataComponents.FOOD);
                case POTION -> heals(stack);
                case FURNACE -> smelts(stack, level);
                default -> false;
            };
        }
    }

    static final class Fuel extends Deep {
        Fuel(Container container, int multiplier) {
            super(container, 0, multiplier);
        }

        @Override
        protected boolean accepts(ItemStack stack) {
            return super.accepts(stack) && stack.getBurnTime(RecipeType.SMELTING) > 0;
        }
    }

    /** Só se tira daqui. */
    static final class Output extends Deep {
        private final Runnable taken;

        Output(Container container, int index, int multiplier, Runnable taken) {
            super(container, index, multiplier);
            this.taken = taken;
        }

        @Override
        protected boolean accepts(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            taken.run();
            // Como na fornalha comum: conta nas estatísticas e avisa os progressos e os outros mods.
            stack.onCraftedBy(player.level(), player, stack.getCount());
            EventHooks.firePlayerSmeltedEvent(player, stack);
            super.onTake(player, stack);
        }
    }

    /** Um lembrete do filtro: mostra o item, mas não guarda nenhum. */
    public static final class Ghost extends Slot {
        Ghost(Container container, int index) {
            super(container, index, 0, 0);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean isFake() {
            return true;
        }
    }

    static boolean smelts(ItemStack stack, Level level) {
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level).isPresent();
    }

    /** Poção de cura ou de regeneração, e a bandagem do mod. */
    static boolean heals(ItemStack stack) {
        if (Gadget.BANDAGE.is(stack)) {
            return true;
        }
        if (!(stack.getItem() instanceof PotionItem) || !stack.is(Items.POTION)) {
            return false;
        }
        for (var effect : stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
            if (effect.is(MobEffects.HEAL) || effect.is(MobEffects.REGENERATION)) {
                return true;
            }
        }
        return false;
    }
}
