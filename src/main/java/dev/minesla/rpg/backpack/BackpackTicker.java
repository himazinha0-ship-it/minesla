package dev.minesla.rpg.backpack;

import dev.minesla.rpg.backpack.Backpacks.Carried;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** O que os chips fazem sozinhos enquanto a mochila está no inventário de alguém. */
public final class BackpackTicker {
    private static final int FURNACE_STEP = 4;
    /** Abaixo desta parte da vida, a cura automática age. */
    private static final float HURT = 0.4F;
    private static final int ARROWS = 16;

    /** O que cada mão segurava no tick anterior, para notar o que foi gasto. */
    private static final class Hands {
        final ItemStack[] held = {ItemStack.EMPTY, ItemStack.EMPTY};
        final int[] totals = new int[2];
        int selected = -1;
        boolean tossed;
    }

    enum Verdict { TAKE, LEAVE, DESTROY }

    private static final Map<ServerPlayer, Hands> HANDS = new WeakHashMap<>();

    private BackpackTicker() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        if (player.containerMenu instanceof BackpackMenu menu) {
            menu.tick(player);
        }
        List<Carried> carried = Backpacks.carriedBy(player);
        if (carried.isEmpty()) {
            HANDS.remove(player);
            return;
        }
        int time = player.tickCount;
        boolean changed = false;
        for (Carried each : carried) {
            for (Backpack.Module module : each.data().modules) {
                ChipType type = module.type();
                if (type == ChipType.FURNACE && time % FURNACE_STEP == 0) {
                    changed |= smelt(player, each.data(), module);
                } else if (type == ChipType.EAT) {
                    changed |= eat(player, module);
                } else if (type == ChipType.POTION && time % 5 == 0) {
                    changed |= heal(player, module);
                }
            }
            if (time % 20 == 0) {
                Backpacks.summarize(each.stack(), each.data());
            }
        }
        if (time % 2 == 0) {
            pull(player, carried);
        }
        changed |= refill(player, carried.stream().map(Carried::data).filter(data -> data.has(ChipType.REFILL)).toList());
        if (changed) {
            Backpacks.of(player.server).setDirty();
        }
    }

    /** Todas as entradas assam ao mesmo tempo e gastam o mesmo combustível que em uma fornalha comum. */
    private static boolean smelt(ServerPlayer player, Backpack backpack, Backpack.Module module) {
        int lanes = module.level();
        float work = FURNACE_STEP * ChipType.furnaceSpeed(lanes);
        int multiplier = backpack.multiplier();
        boolean changed = false;
        for (int lane = 0; lane < lanes; lane++) {
            ItemStack input = module.items.get(1 + lane);
            if (input.isEmpty()) {
                module.progress[lane] = 0;
                continue;
            }
            SingleRecipeInput single = new SingleRecipeInput(input);
            var recipe = player.level().getRecipeManager().getRecipeFor(RecipeType.SMELTING, single, player.level(), module.lastRecipe.get(lane)).orElse(null);
            if (recipe != module.lastRecipe.get(lane)) {
                module.lastRecipe.set(lane, recipe);
                module.progress[lane] = 0;
            }
            if (recipe == null) {
                continue;
            }
            ItemStack made = recipe.value().assemble(single, player.registryAccess());
            int output = output(module, lanes, made, multiplier);
            if (made.isEmpty() || output < 0 || module.fuel <= 0 && !burn(player, module)) {
                continue;
            }
            changed = true;
            module.fuel -= work;
            module.progress[lane] += work;
            if (module.progress[lane] >= recipe.value().getCookingTime()) {
                module.progress[lane] -= recipe.value().getCookingTime();
                input.shrink(1);
                if (input.isEmpty()) {
                    module.items.set(1 + lane, ItemStack.EMPTY);
                }
                ItemStack there = module.items.get(output);
                if (there.isEmpty()) {
                    module.items.set(output, made);
                } else {
                    there.grow(made.getCount());
                }
                module.experience += recipe.value().getExperience();
            }
        }
        return changed;
    }

    private static int output(Backpack.Module module, int lanes, ItemStack made, int multiplier) {
        int empty = -1;
        for (int i = 1 + ChipType.FURNACE_LANES; i < 1 + ChipType.FURNACE_LANES + lanes; i++) {
            ItemStack there = module.items.get(i);
            if (there.isEmpty()) {
                empty = empty < 0 ? i : empty;
            } else if (ItemStack.isSameItemSameComponents(there, made) && there.getCount() + made.getCount() <= Backpack.limit(made, multiplier)) {
                return i;
            }
        }
        return empty;
    }

    /** Queima mais um combustível. O que faltou do anterior é descontado, então a troca não dá calor de graça. */
    private static boolean burn(ServerPlayer player, Backpack.Module module) {
        ItemStack fuel = module.items.getFirst();
        int ticks = fuel.isEmpty() ? 0 : fuel.getBurnTime(RecipeType.SMELTING);
        if (ticks <= 0) {
            return false;
        }
        ItemStack rest = fuel.getCraftingRemainingItem();
        fuel.shrink(1);
        module.fuel += ticks;
        module.fuelTotal = ticks;
        if (fuel.isEmpty()) {
            module.items.set(0, rest);
        } else if (!rest.isEmpty()) {
            player.getInventory().placeItemBackInInventory(rest);
        }
        return true;
    }

    /**
     * Come assim que a barra de fome baixa, sem esperar (pedido do Ever em 29/12/2026). Entre as comidas do chip, prefere a maior que
     * cabe inteira na fome; se nenhuma couber, a menor, para desperdiçar pouco.
     */
    private static boolean eat(ServerPlayer player, Backpack.Module module) {
        int missing = 20 - player.getFoodData().getFoodLevel();
        if (missing <= 0 || player.hasInfiniteMaterials()) {
            return false;
        }
        int best = -1;
        int bestNutrition = 0;
        for (int i = 0; i < module.items.size(); i++) {
            ItemStack food = module.items.get(i);
            FoodProperties properties = food.getFoodProperties(player);
            if (properties == null || player.getCooldowns().isOnCooldown(food.getItem())) {
                continue;
            }
            int nutrition = properties.nutrition();
            if (best < 0 || (nutrition <= missing ? bestNutrition > missing || nutrition > bestNutrition : nutrition < bestNutrition)) {
                best = i;
                bestNutrition = nutrition;
            }
        }
        if (best < 0) {
            return false;
        }
        use(player, module, best);
        return true;
    }

    private static boolean heal(ServerPlayer player, Backpack.Module module) {
        long now = player.server.overworld().getGameTime();
        if (now < module.readyAt || player.hasInfiniteMaterials() || player.getHealth() >= player.getMaxHealth() * HURT) {
            return false;
        }
        for (int i = 0; i < module.items.size(); i++) {
            ItemStack cure = module.items.get(i);
            if (!cure.isEmpty() && !player.getCooldowns().isOnCooldown(cure.getItem())) {
                use(player, module, i);
                module.readyAt = now + ChipType.potionSeconds(module.level()) * 20L;
                player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.7F, 1.1F);
                return true;
            }
        }
        return false;
    }

    /** Usa um item como se o jogador o tivesse segurado até o fim. A tigela ou o frasco vão para o inventário. */
    private static void use(ServerPlayer player, Backpack.Module module, int slot) {
        ItemStack one = module.items.get(slot).split(1);
        if (module.items.get(slot).isEmpty()) {
            module.items.set(slot, ItemStack.EMPTY);
        }
        ItemStack used = one.copy();
        // O aviso é o que faz a comida e a poção contarem nos contratos que as proíbem.
        ItemStack rest = EventHooks.onItemUseFinish(player, used, 0, one.finishUsingItem(player.level(), player));
        if (!rest.isEmpty()) {
            player.getInventory().placeItemBackInInventory(rest);
        }
    }

    /** Agachar desliga o ímã. O que o próprio jogador jogou fora não volta. */
    private static void pull(ServerPlayer player, List<Carried> carried) {
        int reach = Math.min(ChipType.MAX_REACH, carried.stream().mapToInt(each -> each.data().sum(ChipType.MAGNET, ChipType::reach)).sum());
        if (reach == 0 || player.isShiftKeyDown()) {
            return;
        }
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(reach),
                item -> !item.hasPickUpDelay() && item.getOwner() != player && !item.getPersistentData().getBoolean("PreventRemoteMovement"))) {
            if (judge(carried, item.getItem()) != Verdict.TAKE || !hasRoom(player, carried, item.getItem())) {
                continue;
            }
            Vec3 way = player.position().add(0, 0.4, 0).subtract(item.position());
            double distance = way.length();
            Vec3 motion = way.scale(Math.min(0.6, distance) / Math.max(distance, 0.01));
            // Preso em um degrau, sobe por cima dele.
            item.setDeltaMovement(item.horizontalCollision ? new Vec3(motion.x, 0.35, motion.z) : motion);
            item.hasImpulse = true;
        }
    }

    private static boolean hasRoom(ServerPlayer player, List<Carried> carried, ItemStack stack) {
        return player.getInventory().getFreeSlot() >= 0 || player.getInventory().getSlotWithRemainingSpace(stack) >= 0
                || grabbers(player, carried, stack).stream().anyMatch(backpack -> backpack.hasRoom(stack));
    }

    /** O que os filtros de todas as mochilas dizem sobre um item. */
    static Verdict judge(List<Carried> carried, ItemStack stack) {
        boolean only = false;
        boolean listed = false;
        Verdict verdict = Verdict.TAKE;
        for (Carried each : carried) {
            for (Backpack.Module module : each.data().modules) {
                if (module.type() != ChipType.FILTER) {
                    continue;
                }
                int open = ChipType.open(ChipType.FILTER, module.level());
                boolean matches = false;
                boolean used = false;
                for (int i = 0; i < open; i++) {
                    used |= !module.items.get(i).isEmpty();
                    matches |= !module.items.get(i).isEmpty() && ItemStack.isSameItem(module.items.get(i), stack);
                }
                if (module.mode == 0) {
                    only |= used;
                    listed |= matches;
                } else if (matches && module.mode == 1) {
                    return Verdict.LEAVE;
                } else if (matches && stack.getComponentsPatch().isEmpty()) {
                    // Algo com encantamento, nome ou uso nunca é destruído.
                    verdict = Verdict.DESTROY;
                }
            }
        }
        return verdict == Verdict.TAKE && only && !listed ? Verdict.LEAVE : verdict;
    }

    /** As mochilas que recebem um item do chão, na ordem de preferência. */
    private static List<Backpack> grabbers(ServerPlayer player, List<Carried> carried, ItemStack stack) {
        if (carried.stream().noneMatch(each -> each.data().best(ChipType.GRAB) >= ChipTier.DIAMOND.level())) {
            return carried.stream().map(Carried::data).filter(data -> data.has(ChipType.GRAB)).toList();
        }
        // O de diamante escolhe entre todas: primeiro as que já têm o item, depois as outras, ao acaso.
        List<Backpack> order = new ArrayList<>(carried.stream().map(Carried::data).toList());
        net.minecraft.Util.shuffle(order, player.getRandom());
        order.sort(java.util.Comparator.comparing(data -> !data.contains(stack)));
        return order;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity entity = event.getItemEntity();
        if (!(event.getPlayer() instanceof ServerPlayer player) || event.canPickup() != TriState.DEFAULT || entity.hasPickUpDelay()
                || entity.getTarget() != null && !entity.getTarget().equals(player.getUUID()) || entity.getItem().isEmpty()) {
            return;
        }
        List<Carried> carried = Backpacks.carriedBy(player);
        if (carried.isEmpty()) {
            return;
        }
        ItemStack stack = entity.getItem();
        Verdict verdict = judge(carried, stack);
        if (verdict == Verdict.DESTROY) {
            player.take(entity, stack.getCount());
            entity.discard();
            event.setCanPickup(TriState.FALSE);
            return;
        }
        if (verdict == Verdict.LEAVE) {
            return;
        }
        List<Backpack> into = grabbers(player, carried, stack);
        if (into.isEmpty()) {
            return;
        }
        ItemStack before = stack.copy();
        into.forEach(backpack -> backpack.insert(stack));
        int moved = before.getCount() - stack.getCount();
        if (moved == 0) {
            return;
        }
        Backpacks.of(player.server).setDirty();
        EventHooks.fireItemPickupPost(entity, player, before);
        player.take(entity, moved);
        player.awardStat(Stats.ITEM_PICKED_UP.get(before.getItem()), moved);
        if (stack.isEmpty()) {
            entity.discard();
            // Como no jogo, a entidade ainda precisa do item para os progressos.
            stack.setCount(moved);
            player.onItemPickup(entity);
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && HANDS.containsKey(player)) {
            HANDS.get(player).tossed = true;
        }
    }

    /**
     * Completa a mão quando o item dela acaba. Só vale se ele sumiu mesmo do inventário: jogar fora, trocar de mão ou guardar em um
     * baú não conta.
     */
    private static boolean refill(ServerPlayer player, List<Backpack> backpacks) {
        if (backpacks.isEmpty()) {
            HANDS.remove(player);
            return false;
        }
        Hands hands = HANDS.computeIfAbsent(player, key -> new Hands());
        Inventory inventory = player.getInventory();
        boolean changed = false;
        boolean quiet = hands.tossed || player.containerMenu != player.inventoryMenu || player.hasInfiniteMaterials();
        for (InteractionHand hand : InteractionHand.values()) {
            int i = hand.ordinal();
            ItemStack before = hands.held[i];
            ItemStack now = player.getItemInHand(hand);
            boolean sameSlot = i == 1 || hands.selected == inventory.selected;
            if (!quiet && sameSlot && !before.isEmpty() && (now.isEmpty() || ItemStack.isSameItemSameComponents(now, before))
                    && now.getCount() < before.getCount() && now.getCount() * 4 <= before.getMaxStackSize()
                    && total(player, before) <= hands.totals[i] - (before.getCount() - now.getCount())) {
                Predicate<ItemStack> same = before.isDamageableItem() ? stack -> ItemStack.isSameItem(stack, before)
                        : stack -> ItemStack.isSameItemSameComponents(stack, before);
                for (Backpack backpack : backpacks) {
                    ItemStack more = backpack.take(same, before.getMaxStackSize() - now.getCount());
                    if (!more.isEmpty()) {
                        more.grow(now.getCount());
                        player.setItemInHand(hand, more);
                        changed = true;
                        break;
                    }
                }
            }
            now = player.getItemInHand(hand);
            hands.held[i] = now.copy();
            hands.totals[i] = now.isEmpty() ? 0 : total(player, now);
        }
        hands.selected = inventory.selected;
        hands.tossed = false;
        if (!quiet && player.tickCount % 20 == 0) {
            changed |= quiver(player, backpacks);
        }
        return changed;
    }

    private static int total(ServerPlayer player, ItemStack wanted) {
        int total = ItemStack.isSameItemSameComponents(player.containerMenu.getCarried(), wanted) ? player.containerMenu.getCarried().getCount() : 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            total += ItemStack.isSameItemSameComponents(stack, wanted) ? stack.getCount() : 0;
        }
        return total;
    }

    /** Com um arco ou besta na mão, mantém flechas no inventário. */
    private static boolean quiver(ServerPlayer player, List<Backpack> backpacks) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (!(player.getItemInHand(hand).getItem() instanceof ProjectileWeaponItem weapon)) {
                continue;
            }
            Predicate<ItemStack> arrows = weapon.getAllSupportedProjectiles(player.getItemInHand(hand));
            int left = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                left += arrows.test(stack) ? stack.getCount() : 0;
            }
            if (left >= ARROWS) {
                return false;
            }
            for (Backpack backpack : backpacks) {
                ItemStack more = backpack.take(arrows, 64 - left);
                if (!more.isEmpty()) {
                    player.getInventory().add(more);
                    backpack.insert(more);
                    if (!more.isEmpty()) {
                        player.drop(more, false);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    /** Se a mochila volta com o jogador depois da morte. */
    public static boolean isSoulbound(ServerPlayer player, ItemStack stack) {
        return stack.getItem() instanceof BackpackItem && Backpacks.get(player.server, stack).has(ChipType.SOUL);
    }
}
