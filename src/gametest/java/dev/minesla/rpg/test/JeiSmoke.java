package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.MineslaClient;
import dev.minesla.rpg.client.backpack.BackpackScreen;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** {@code -Pjei -Proteiro=jei}: confere se o JEI mostra todas as receitas do mod e se o botão de mover itens funciona nas telas. */
final class JeiSmoke {
    private static IJeiRuntime runtime;

    @JeiPlugin
    public static final class Plugin implements IModPlugin {
        @Override
        public ResourceLocation getPluginUid() {
            return ResourceLocation.fromNamespaceAndPath("minesla_tests", "jei");
        }

        @Override
        public void onRuntimeAvailable(IJeiRuntime available) {
            runtime = available;
        }
    }

    private JeiSmoke() {}

    private static void check(String what, boolean ok, Object detail) {
        System.out.println("[jei] " + (ok ? "ok: " : "ERRO: ") + what + " " + detail);
    }

    static void script() {
        SmokeClient.prepareStudio();
        SmokeClient.until(() -> runtime != null);
        step(20, JeiSmoke::checkRecipes);
        command(1, "clear @s");
        command(1, "setblock 2 -60 0 crafting_table");
        command(1, "setblock -2 -60 0 smithing_table");
        command(1, "setblock 0 -60 3 furnace");
        command(1, "tp @s 0 -60 0");

        // Mesa de trabalho: um e depois o máximo.
        command(1, "give @s string 20");
        command(1, "give @s leather 40");
        command(1, "give @s chest 3");
        step(10, () -> use(2, 0));
        step(10, () -> runtime.getIngredientFilter().setFilterText("@minesla mochila"));
        shot(10, "jei-1-mesa-e-busca");
        step(2, () -> show(RecipeTypes.CRAFTING, "leather_backpack"));
        shot(10, "jei-2-receita-mochila");
        step(2, () -> transfer(RecipeTypes.CRAFTING, "leather_backpack", true));
        step(15, () -> check("mesa, o maximo", slot(1).getItem().getCount() == 3 && slot(0).hasItem(), slot(1).getItem()));
        step(2, () -> Minecraft.getInstance().player.closeContainer());

        // Ferraria sem molde e com um cristal no lugar dele.
        command(1, "clear @s");
        command(1, "give @s minesla:astralite_war_boots");
        command(1, "give @s minesla:arcane_core 3");
        command(1, "give @s minesla:leather_backpack");
        command(1, "give @s minesla:mana_crystal 4");
        command(1, "give @s minesla:mithril_ingot 4");
        for (String name : List.of("astralite_arcane_boots_swap", "mithril_backpack")) {
            step(10, () -> use(-2, 0));
            step(10, () -> show(RecipeTypes.SMITHING, name));
            shot(10, "jei-3-" + name);
            step(2, () -> transfer(RecipeTypes.SMITHING, name, false));
            step(15, () -> check("ferraria " + name, slot(3).hasItem(), slot(3).getItem()));
            shot(1, "jei-4-" + name);
            step(2, () -> Minecraft.getInstance().player.closeContainer());
        }
        command(1, "give @s minesla:raw_mithril 40");
        step(10, () -> use(0, 3));
        step(10, () -> show(RecipeTypes.SMELTING, "mithril_ingot_from_smelting"));
        step(5, () -> transfer(RecipeTypes.SMELTING, "mithril_ingot_from_smelting", true));
        step(15, () -> check("fornalha", slot(0).getItem().getCount() == 40, slot(0).getItem()));
        step(2, () -> Minecraft.getInstance().player.closeContainer());

        // Mochila: sem a aba, com a aba, uma vez e o máximo, com itens no inventário, na mochila e em um baú.
        command(1, "clear @s");
        command(1, "item replace entity @s hotbar.0 with minesla:voidite_backpack[container=[{slot:0,item:{id:\"diamond\",count:64}}]]");
        command(1, "item replace entity @s inventory.0 with minesla:craft_chip");
        command(1, "item replace entity @s inventory.1 with minesla:iron_furnace_chip");
        command(1, "item replace entity @s inventory.2 with stick 30");
        command(1, "setblock 0 -60 -3 chest{Items:[{Slot:0b,id:\"iron_ingot\",count:40}]}");
        step(10, () -> SmokeClient.click(MineslaClient.BACKPACK_KEY));
        step(15, () -> SmokeClient.pick(SmokeClient.bag().inventoryStart(), 0, ClickType.QUICK_MOVE));
        step(5, () -> SmokeClient.pick(SmokeClient.bag().inventoryStart() + 1, 0, ClickType.QUICK_MOVE));
        step(10, () -> runtime.getIngredientFilter().setFilterText(""));
        shot(5, "jei-5-mochila-sem-aba");
        step(2, () -> show(RecipeTypes.CRAFTING, "minecraft:diamond_pickaxe"));
        shot(10, "jei-6-receita-sem-aba");
        step(2, () -> Minecraft.getInstance().screen.onClose());
        step(5, () -> SmokeClient.bagButton(10));
        shot(30, "jei-7-mochila-bancada");
        for (String name : List.of("minecraft:diamond_pickaxe", "minecraft:iron_sword", "minecraft:golden_sword")) {
            step(5, () -> show(RecipeTypes.CRAFTING, name));
            shot(10, "jei-8-" + name.substring(10));
            if (name.contains("golden")) {
                step(2, () -> Minecraft.getInstance().screen.onClose());
            } else {
                boolean all = name.contains("iron");
                step(2, () -> transfer(RecipeTypes.CRAFTING, name, all));
                step(15, () -> check("bancada da mochila " + name, SmokeClient.bag().getSlot(SmokeClient.bag().tabStart()).hasItem(), contents()));
                shot(1, "jei-9-" + name.substring(10));
            }
        }
        // As letras do JEI não podem agir enquanto se escreve na busca da mochila.
        step(5, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            Screen open = minecraft.screen;
            open.setFocused(open.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow());
            Slot stick = SmokeClient.bag().getSlot(SmokeClient.bag().inventoryStart() + 2);
            var bag = (BackpackScreen) open;
            double scale = minecraft.getWindow().getGuiScale();
            SmokeClient.pointAt((bag.getGuiLeft() + stick.x + 8) * scale, (bag.getGuiTop() + stick.y + 8) * scale);
        });
        step(5, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            for (int key : new int[] {GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_U}) {
                minecraft.keyboardHandler.keyPress(minecraft.getWindow().getWindow(), key, 0, GLFW.GLFW_PRESS, 0);
            }
            check("R e U na busca da mochila", minecraft.screen instanceof BackpackScreen, minecraft.screen.getClass().getSimpleName());
            minecraft.screen.setFocused(null);
        });
        step(5, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.keyboardHandler.keyPress(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_U, 0, GLFW.GLFW_PRESS, 0);
            check("U sobre um item da mochila", !(minecraft.screen instanceof BackpackScreen), minecraft.screen.getClass().getSimpleName());
        });
        step(5, () -> Minecraft.getInstance().player.closeContainer());
    }

    private static String contents() {
        var bag = SmokeClient.bag();
        return bag.slots.subList(bag.tabStart(), bag.slots.size()).stream().map(slot -> slot.getItem().toString()).toList().toString();
    }

    private static Slot slot(int index) {
        return Minecraft.getInstance().player.containerMenu.getSlot(index);
    }

    private static void use(int x, int z) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockPos at = new BlockPos(x, -60, z);
        minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static void checkRecipes() {
        Set<ResourceLocation> shown = new HashSet<>();
        for (RecipeType<? extends RecipeHolder<?>> type : List.of(RecipeTypes.CRAFTING, RecipeTypes.SMITHING, RecipeTypes.SMELTING, RecipeTypes.BLASTING,
                RecipeTypes.SMOKING, RecipeTypes.CAMPFIRE_COOKING, RecipeTypes.STONECUTTING)) {
            runtime.getRecipeManager().createRecipeLookup(type).get().forEach(recipe -> shown.add(recipe.id()));
        }
        var all = Minecraft.getInstance().level.getRecipeManager().getRecipes().stream().map(RecipeHolder::id)
                .filter(id -> id.getNamespace().equals(Minesla.MOD_ID)).toList();
        var hidden = new TreeSet<>(all);
        hidden.removeAll(shown);
        check("receitas do mod: " + all.size() + ", fora do JEI:", hidden.isEmpty(), hidden);

        Set<ResourceLocation> listed = new HashSet<>();
        runtime.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK).forEach(stack -> listed.add(BuiltInRegistries.ITEM.getKey(stack.getItem())));
        var items = new TreeSet<>(BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(Minesla.MOD_ID)).toList());
        int count = items.size();
        items.removeAll(listed);
        check("itens do mod: " + count + ", fora do JEI:", items.isEmpty(), items);
    }

    private static <T extends RecipeHolder<?>> T find(RecipeType<T> type, String name) {
        ResourceLocation id = name.contains(":") ? ResourceLocation.parse(name) : Minesla.id(name);
        return runtime.getRecipeManager().createRecipeLookup(type).get().filter(recipe -> recipe.id().equals(id)).findFirst().orElseThrow(() -> new IllegalStateException(name));
    }

    private static <T extends RecipeHolder<?>> void show(RecipeType<T> type, String name) {
        IRecipeCategory<T> category = runtime.getRecipeManager().getRecipeCategory(type);
        runtime.getRecipesGui().showRecipes(category, List.of(find(type, name)), List.of());
    }

    /** O mesmo que o botão faz, pelo gerenciador do próprio JEI. */
    private static <T extends RecipeHolder<?>> void transfer(RecipeType<T> type, String name, boolean all) {
        T recipe = find(type, name);
        Screen shown = Minecraft.getInstance().screen;
        var layout = runtime.getRecipeManager().createRecipeLayoutDrawable(runtime.getRecipeManager().getRecipeCategory(type), recipe,
                runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        shown.onClose();
        var menu = Minecraft.getInstance().player.containerMenu;
        var handler = runtime.getRecipeTransferManager().getRecipeTransferHandler(menu, runtime.getRecipeManager().getRecipeCategory(type));
        if (handler.isEmpty()) {
            check("mover " + name, false, "sem apoio nesta tela");
            return;
        }
        var error = handler.get().transferRecipe(menu, recipe, layout.getRecipeSlotsView(), Minecraft.getInstance().player, all, true);
        check("mover " + name, error == null, error == null ? "" : error.getType());
    }
}
