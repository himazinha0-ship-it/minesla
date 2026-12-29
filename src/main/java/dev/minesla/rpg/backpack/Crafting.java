package dev.minesla.rpg.backpack;

import dev.minesla.rpg.decor.StorageBlock;
import dev.minesla.rpg.kingdom.crime.Locks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/** A bancada da mochila: conta o inventário, a mochila e os baús por perto como uma coisa só. */
final class Crafting {
    static final int RADIUS = 10;
    private static final int BATCH = 64;

    private final ServerPlayer player;
    private final Backpack backpack;
    private final CraftingContainer grid;
    private List<Container> chests = List.of();
    private int chestsAt = -100;
    private int known;
    private ResourceLocation last;

    Crafting(ServerPlayer player, Backpack backpack, CraftingContainer grid) {
        this.player = player;
        this.backpack = backpack;
        this.grid = grid;
    }

    /** Baús, barris e móveis que guardam coisas a até 10 blocos, menos os que não são do jogador ou que ninguém abriu ainda. */
    static List<Container> nearby(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        List<Container> found = new ArrayList<>();
        for (int x = center.getX() - RADIUS >> 4; x <= center.getX() + RADIUS >> 4; x++) {
            for (int z = center.getZ() - RADIUS >> 4; z <= center.getZ() + RADIUS >> 4; z++) {
                var chunk = player.serverLevel().getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                    BlockPos at = entry.getKey();
                    if (Math.abs(at.getX() - center.getX()) <= RADIUS && Math.abs(at.getY() - center.getY()) <= RADIUS
                            && Math.abs(at.getZ() - center.getZ()) <= RADIUS && entry.getValue() instanceof BaseContainerBlockEntity chest
                            && isChest(chest.getBlockState().getBlock())
                            && !(chest instanceof RandomizableContainerBlockEntity loot && loot.getLootTable() != null) && Locks.isFree(player, at)) {
                        found.add(chest);
                    }
                }
            }
        }
        return found;
    }

    private static boolean isChest(Block block) {
        return block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock || block instanceof StorageBlock;
    }

    private List<Container> chests() {
        if (player.tickCount - chestsAt >= 10) {
            chestsAt = player.tickCount;
            chests = nearby(player);
        }
        chests = chests.stream().filter(chest -> !((BlockEntity) chest).isRemoved()).toList();
        return chests;
    }

    /** As receitas que dá para fazer agora, ou {@code null} se nada mudou desde a última conta. */
    List<ResourceLocation> possible() {
        StackedContents contents = new StackedContents();
        for (int i = 0; i < 36; i++) {
            contents.accountStack(player.getInventory().getItem(i), Integer.MAX_VALUE);
        }
        backpack.items.forEach(stack -> contents.accountStack(stack, Integer.MAX_VALUE));
        grid.getItems().forEach(stack -> contents.accountStack(stack, Integer.MAX_VALUE));
        for (Container chest : chests()) {
            for (int i = 0; i < chest.getContainerSize(); i++) {
                contents.accountStack(chest.getItem(i), Integer.MAX_VALUE);
            }
        }
        int now = contents.contents.hashCode() | 1;
        if (now == known) {
            return null;
        }
        known = now;
        return player.level().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(recipe -> !recipe.value().isSpecial() && !recipe.value().isIncomplete() && contents.canCraft(recipe.value(), null))
                .sorted(Comparator.comparingInt(recipe -> BuiltInRegistries.ITEM.getId(recipe.value().getResultItem(player.registryAccess()).getItem())))
                .map(RecipeHolder::id).toList();
    }

    /** Tira um item de onde houver: inventário, mochila e, por fim, baús. */
    private ItemStack take(Predicate<ItemStack> wanted) {
        Predicate<ItemStack> usable = stack -> !(stack.getItem() instanceof BackpackItem) && wanted.test(stack);
        for (int i = 0; i < 36; i++) {
            ItemStack there = player.getInventory().getItem(i);
            if (!there.isEmpty() && usable.test(there)) {
                return player.getInventory().removeItem(i, 1);
            }
        }
        ItemStack taken = backpack.take(usable, 1);
        if (!taken.isEmpty()) {
            return taken;
        }
        for (Container chest : chests()) {
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack there = chest.getItem(i);
                if (!there.isEmpty() && usable.test(there)) {
                    ItemStack one = chest.removeItem(i, 1);
                    chest.setChanged();
                    return one;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** Depois de fabricar, repõe o que acabou em cada espaço da grade. */
    void refill(List<ItemStack> before) {
        for (int i = 0; i < before.size(); i++) {
            ItemStack used = before.get(i);
            if (!used.isEmpty() && grid.getItem(i).isEmpty()) {
                ItemStack again = take(stack -> ItemStack.isSameItemSameComponents(stack, used));
                if (!again.isEmpty()) {
                    grid.setItem(i, again);
                }
            }
        }
    }

    private void giveBack(ItemStack stack) {
        backpack.insert(stack);
        if (!stack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(stack);
        }
    }

    /** Põe os ingredientes na grade. Clicar de novo na mesma receita põe mais um de cada. */
    void place(ResourceLocation id, boolean all) {
        RecipeHolder<?> holder = player.level().getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe) || recipe.isSpecial() || !recipe.canCraftInDimensions(3, 3)) {
            return;
        }
        if (!id.equals(last)) {
            for (int i = 0; i < 9; i++) {
                giveBack(grid.removeItemNoUpdate(i));
            }
        }
        last = id;
        List<Ingredient> ingredients = recipe.getIngredients();
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        for (int round = 0; round < (all ? BATCH : 1); round++) {
            ItemStack[] taken = new ItemStack[9];
            boolean complete = true;
            for (int i = 0; i < ingredients.size() && complete; i++) {
                Ingredient ingredient = ingredients.get(i);
                if (ingredient.isEmpty()) {
                    continue;
                }
                int cell = i % width + i / width * 3;
                ItemStack there = grid.getItem(cell);
                if (there.isEmpty()) {
                    taken[cell] = take(ingredient);
                } else if (there.getCount() < there.getMaxStackSize()) {
                    taken[cell] = take(stack -> ItemStack.isSameItemSameComponents(stack, there));
                }
                complete = taken[cell] != null && !taken[cell].isEmpty();
            }
            for (int cell = 0; cell < 9; cell++) {
                if (taken[cell] == null || taken[cell].isEmpty()) {
                    continue;
                }
                if (complete) {
                    grid.setItem(cell, taken[cell].copyWithCount(grid.getItem(cell).getCount() + taken[cell].getCount()));
                } else {
                    giveBack(taken[cell]);
                }
            }
            if (!complete) {
                break;
            }
        }
    }
}
