package dev.minesla.rpg.client.jei;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.backpack.BackpackMenu;
import dev.minesla.rpg.backpack.ChipItem;
import dev.minesla.rpg.backpack.ChipType;
import dev.minesla.rpg.client.backpack.BackpackScreen;
import dev.minesla.rpg.network.BackpackCraftPayload;
import dev.minesla.rpg.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;

/** Ensina a tela da mochila ao JEI. Só o JEI carrega esta classe; o resto do mod não pode citá-la, porque ele é opcional. */
@JeiPlugin
public final class JeiSupport implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Minesla.id("jei");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(BackpackScreen.class, new IGuiContainerHandler<BackpackScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(BackpackScreen screen) {
                return screen.sideAreas();
            }
        });
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        BuiltInRegistries.ITEM.stream().filter(ChipItem.class::isInstance).map(ChipItem.class::cast).forEach(chip -> {
            if (chip.type() == ChipType.CRAFT) {
                registration.addRecipeCatalysts(RecipeTypes.CRAFTING, chip);
            } else if (chip.type() == ChipType.FURNACE) {
                registration.addRecipeCatalysts(RecipeTypes.SMELTING, chip);
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new Bench(registration.getTransferHelper()), RecipeTypes.CRAFTING);
    }

    /** O botão de mover itens usa a bancada da mochila, que também conta a mochila e os baús por perto. */
    private record Bench(IRecipeTransferHandlerHelper helper) implements IRecipeTransferHandler<BackpackMenu, RecipeHolder<CraftingRecipe>> {
        @Override
        public Class<? extends BackpackMenu> getContainerClass() {
            return BackpackMenu.class;
        }

        @Override
        public Optional<MenuType<BackpackMenu>> getMenuType() {
            return Optional.of(ModMenus.BACKPACK.get());
        }

        @Override
        public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Override
        public IRecipeTransferError transferRecipe(BackpackMenu menu, RecipeHolder<CraftingRecipe> recipe, IRecipeSlotsView slots, Player player,
                                                   boolean all, boolean move) {
            if (menu.tab() != ChipType.CRAFT) {
                return helper.createUserErrorWithTooltip(Component.translatable("gui.minesla.jei.open_bench"));
            }
            if (recipe.value().isSpecial()) {
                return helper.createUserErrorWithTooltip(Component.translatable("gui.minesla.jei.special"));
            }
            if (!BackpackScreen.canMake(menu, recipe.id())) {
                Component text = Component.translatable("gui.minesla.jei.missing");
                List<IRecipeSlotView> missing = missing(menu, slots);
                return missing.isEmpty() ? helper.createUserErrorWithTooltip(text) : helper.createUserErrorForMissingSlots(text, missing);
            }
            if (move) {
                PacketDistributor.sendToServer(new BackpackCraftPayload(menu.containerId, recipe.id(), all));
            }
            return null;
        }

        /** Só para pintar o que falta. Quem decide se dá é o servidor, porque o cliente não vê os baús. */
        private static List<IRecipeSlotView> missing(BackpackMenu menu, IRecipeSlotsView slots) {
            List<ItemStack> have = new ArrayList<>();
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.getSlot(i);
                boolean chip = i >= menu.chipsStart() && i < menu.inventoryStart();
                if (!chip && i != menu.tabStart() && slot.hasItem()) {
                    have.add(slot.getItem().copy());
                }
            }
            return slots.getSlotViews(RecipeIngredientRole.INPUT).stream().filter(view -> !view.isEmpty()).filter(view -> {
                List<ItemStack> accepted = view.getItemStacks().toList();
                for (ItemStack there : have) {
                    if (!there.isEmpty() && accepted.stream().anyMatch(stack -> ItemStack.isSameItem(stack, there))) {
                        there.shrink(1);
                        return false;
                    }
                }
                return true;
            }).toList();
        }
    }
}
