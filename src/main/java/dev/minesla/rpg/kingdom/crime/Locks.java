package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.decor.DecorBlock;
import dev.minesla.rpg.decor.StorageBlock;
import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.court.LordHouses;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.world.Hash;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import dev.minesla.rpg.utility.Gadget;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Fechaduras. As das cidades são uma conta sobre o terreno, então valem também para cidades antigas; só o que foi aberto é salvo. As dos
 * jogadores são cadeados. O que é trancado com magia não cede à força.
 */
public final class Locks {
    public enum Kind { NONE, PLAIN, MAGIC }

    /** O que aconteceu com uma tentativa. */
    public enum Result { KEY, PICKED, FORCED, SPELL, PICK_BROKE, REFUSED }

    /** Força para arrombar uma porta. Baús pedem o máximo. */
    public static final int DOOR_STRENGTH = 100;
    public static final int BOX_STRENGTH = Stat.MAX_POINTS;
    /** Magia e mana para abrir uma tranca com um cajado. */
    public static final int MAGIC_POINTS = 50;
    public static final float MANA = 60;

    private static final float PICK_CHANCE = 0.45F;
    private static final float NIMBLE = 0.45F;
    /** Quando as lojas fecham e abrem; o mesmo horário de quem atende. */
    private static final int CLOSES = 15000;
    private static final int OPENS = 500;

    private Locks() {}

    static String place(String site, int lot) {
        return site + "/" + lot;
    }

    private static String place(Site site, Lot lot, boolean box) {
        return place(site.key(), lot.id()) + (box ? "#" : "");
    }

    private static String place(Level level, BlockPos at) {
        return level.dimension().location() + "@" + at.toShortString();
    }

    /** A tranca de uma casa ou loja, àquela hora do dia. */
    public static Kind kind(Site site, Lot lot, long clock) {
        if (lot.landmark() != null) {
            return Kind.NONE;
        }
        double roll = Hash.unit(site.seed() + 401, lot.id(), 3);
        if (lot.shop() != null) {
            long hour = Math.floorMod(clock, 24000L);
            return hour >= OPENS && hour < CLOSES ? Kind.NONE : lot.shop() == ShopKind.MAGIC || lot.shop() == ShopKind.JEWELS ? Kind.MAGIC : Kind.PLAIN;
        }
        double magic = switch (lot.district().style()) {
            case NOBLE, PALE -> 0.35;
            case ARCANE -> 0.5;
            case POOR -> 0;
            default -> 0.05;
        };
        double plain = switch (lot.district().style()) {
            case NOBLE, PALE -> 0.55;
            case POOR -> 0.25;
            default -> 0.45;
        };
        return roll < magic ? Kind.MAGIC : roll < magic + plain ? Kind.PLAIN : Kind.NONE;
    }

    /** Se aquele lugar fica trancado em algum momento, e portanto alguém tem a chave. */
    static boolean isEverLocked(Site site, Lot lot) {
        return kind(site, lot, CLOSES) != Kind.NONE;
    }

    /** Porta ou móvel que guarda coisas: o bloco principal dele, ou {@code null} se não for nenhum dos dois. */
    private static BlockPos main(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof DoorBlock) {
            return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        }
        BlockPos at = state.getBlock() instanceof DecorBlock piece ? piece.main(state, pos) : pos;
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) == ChestType.RIGHT) {
            // Um baú duplo é um só: vale a metade esquerda.
            at = pos.relative(ChestBlock.getConnectedDirection(state));
        }
        return level.getBlockEntity(at) instanceof BaseContainerBlockEntity ? at : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator() && event.getHand() == InteractionHand.MAIN_HAND) {
            BlockState state = player.level().getBlockState(event.getPos());
            BlockPos at = main(player.level(), event.getPos(), state);
            if (at != null && handle(player, at, player.level().getBlockState(at))) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    /** Se o que há ali é do jogador ou de ninguém: sem cadeado alheio e fora das cidades, salas e casas dos outros. */
    public static boolean isFree(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockPos at = main(level, pos, level.getBlockState(pos));
        UUID owner = at == null ? null : CrimeData.of(level).padlock(place(level, at));
        return owner != null ? owner.equals(player.getUUID()) : LordHouses.isOwner(player, pos) || !Arenas.isProtected(level, pos);
    }

    /** Devolve verdadeiro quando o clique já foi resolvido aqui. */
    public static boolean handle(ServerPlayer player, BlockPos at, BlockState state) {
        ServerLevel level = player.serverLevel();
        CrimeData data = CrimeData.of(level);
        boolean box = !(state.getBlock() instanceof DoorBlock);
        String own = place(level, at);
        UUID owner = data.padlock(own);
        if (owner != null) {
            if (owner.equals(player.getUUID())) {
                if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()) {
                    data.unlock(own);
                    player.getInventory().placeItemBackInInventory(Gadget.PADLOCK.stack());
                    sound(level, at, SoundEvents.CHAIN_BREAK);
                    return true;
                }
                return false;
            }
            if (player.isCreative()) {
                return false;
            }
            if (succeeded(player, at, attempt(player, "", Kind.PLAIN, box), Kind.PLAIN, box)) {
                data.unlock(own);
                open(player, at, state);
            }
            return true;
        }
        boolean lord = LordHouses.isOwner(player, at);
        if (Gadget.PADLOCK.is(player.getMainHandItem())) {
            if (!lord && Arenas.isProtected(level, at)) {
                Theft.hint(player, "message.minesla.padlock.not_yours");
                return true;
            }
            data.lock(own, player.getUUID());
            player.getMainHandItem().consume(1, player);
            sound(level, at, SoundEvents.CHAIN_PLACE);
            Theft.hint(player, "message.minesla.padlock.placed");
            return true;
        }
        Site site = lord || player.isCreative() ? null : KingdomMap.sites(level).stream().filter(each -> each.isIn(level) && each.distance(at.getX(), at.getZ()) == 0)
                .findFirst().orElse(null);
        Lot lot = site == null ? null : CityPlan.of(site).lotAt(at.getX(), at.getZ());
        if (lot == null || lot.landmark() != null) {
            return false;
        }
        boolean taken = site.isCapital() && KingdomData.of(level).isTaken(site.country(), lot.id());
        long today = CrimeData.today(level);
        Kind kind = taken ? Kind.PLAIN : kind(site, lot, level.getDayTime());
        String place = place(site, lot, box);
        boolean locked = kind != Kind.NONE && !data.isOpen(place, today) && (box ? taken || isStrongbox(state) : !state.getValue(DoorBlock.OPEN));
        if (locked) {
            if (!succeeded(player, at, attempt(player, place(site.key(), lot.id()), kind, box), kind, box)) {
                return true;
            }
            data.unlock(place, today);
        }
        if (!box) {
            if (locked) {
                open(player, at, state);
            }
            return locked;
        }
        if (!taken) {
            // Mexer no que é dos outros à vista de alguém é roubo, com a porta aberta ou não.
            Citizen witness = Theft.witness(player, null);
            if (witness != null) {
                Theft.caught(player, witness);
                return true;
            }
            if (level.getBlockEntity(at) instanceof BaseContainerBlockEntity container && data.search(place(level, at), today) && container.isEmpty()) {
                Stash.fill(container, site, lot, isStrongbox(state), player.getRandom());
            }
        }
        if (locked) {
            open(player, at, state);
        }
        return locked;
    }

    /** Baús e guarda-roupas têm a mesma fechadura da casa. */
    private static boolean isStrongbox(BlockState state) {
        return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof StorageBlock piece && piece.spec().id().endsWith("wardrobe");
    }

    /** Tenta abrir com o que o jogador tem, na ordem: chave, gazua, chave arcana, cajado e força. Gasta o que for gasto. */
    public static Result attempt(ServerPlayer player, String place, Kind kind, boolean box) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            HouseKey key = player.getInventory().getItem(i).get(ModComponents.HOUSE_KEY);
            if (key != null && key.opens(place)) {
                return Result.KEY;
            }
        }
        ItemStack held = player.getMainHandItem();
        if (Gadget.LOCKPICK.is(held) && kind == Kind.PLAIN) {
            if (player.getRandom().nextFloat() < pickChance(player)) {
                return Result.PICKED;
            }
            held.consume(1, player);
            return Result.PICK_BROKE;
        }
        if (Gadget.ARCANE_KEY.is(held)) {
            held.consume(1, player);
            return Result.SPELL;
        }
        if (held.getItem() instanceof StaffItem && StatService.get(player).points(Stat.MAGIC) >= MAGIC_POINTS && ManaStatus.current(player) >= MANA) {
            ManaStatus.drain(player, MANA);
            return Result.SPELL;
        }
        boolean strong = StatService.get(player).points(Stat.STRENGTH) >= (box ? BOX_STRENGTH : DOOR_STRENGTH);
        return kind == Kind.PLAIN && player.isSecondaryUseActive() && strong ? Result.FORCED : Result.REFUSED;
    }

    public static float pickChance(Player player) {
        return PICK_CHANCE + NIMBLE * StatService.get(player).points(Stat.DEXTERITY) / Stat.MAX_POINTS;
    }

    /** Sons, avisos e testemunhas de uma tentativa. Devolve se abriu. */
    private static boolean succeeded(ServerPlayer player, BlockPos at, Result result, Kind kind, boolean box) {
        ServerLevel level = player.serverLevel();
        switch (result) {
            case KEY -> sound(level, at, SoundEvents.IRON_TRAPDOOR_OPEN);
            case PICKED, SPELL, FORCED -> {
                sound(level, at, result == Result.PICKED ? SoundEvents.IRON_TRAPDOOR_OPEN : result == Result.SPELL ? SoundEvents.ENCHANTMENT_TABLE_USE
                        : SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR);
                level.sendParticles(result == Result.SPELL ? ParticleTypes.WITCH : ParticleTypes.CRIT, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5,
                        16, 0.3, 0.5, 0.3, 0.1);
                // Fora das cidades não há a quem prestar contas.
                Citizen witness = result == Result.FORCED ? Theft.listener(player) : Theft.witness(player, null);
                if (witness != null && Arenas.isProtected(level, at)) {
                    Theft.caught(player, witness);
                }
            }
            case PICK_BROKE -> {
                sound(level, at, SoundEvents.ITEM_BREAK);
                Theft.hint(player, "message.minesla.lock.pick_broke");
            }
            case REFUSED -> {
                sound(level, at, SoundEvents.CHEST_LOCKED);
                if (kind == Kind.MAGIC) {
                    Theft.hint(player, "message.minesla.lock.magic", MAGIC_POINTS);
                } else if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()) {
                    Theft.hint(player, "message.minesla.lock.weak", StatService.get(player).points(Stat.STRENGTH), box ? BOX_STRENGTH : DOOR_STRENGTH);
                } else {
                    Theft.hint(player, "message.minesla.lock.plain", box ? BOX_STRENGTH : DOOR_STRENGTH);
                }
            }
        }
        return result != Result.PICK_BROKE && result != Result.REFUSED;
    }

    private static void open(ServerPlayer player, BlockPos at, BlockState state) {
        ServerLevel level = player.serverLevel();
        if (state.getBlock() instanceof DoorBlock door) {
            door.setOpen(player, level, state, at, true);
        } else {
            // O baú duplo só abre inteiro pelo bloco; os móveis, pelo que há dentro deles.
            MenuProvider menu = state.getMenuProvider(level, at);
            player.openMenu(menu != null ? menu : level.getBlockEntity(at) instanceof MenuProvider inside ? inside : null);
        }
    }

    private static void sound(ServerLevel level, BlockPos at, SoundEvent sound) {
        level.playSound(null, at, sound, SoundSource.BLOCKS, 0.8F, 1);
    }

    /** Ninguém leva embora um baú com o cadeado de outro. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos at = main(player.level(), event.getPos(), event.getState());
        CrimeData data = CrimeData.of(player.serverLevel());
        UUID owner = at == null ? null : data.padlock(place(player.level(), at));
        if (owner == null) {
            return;
        }
        if (!owner.equals(player.getUUID()) && !player.isCreative()) {
            Theft.hint(player, "message.minesla.padlock.not_yours");
            event.setCanceled(true);
        } else if (!event.isCanceled()) {
            data.unlock(place(player.level(), at));
            Block.popResource(player.level(), at, Gadget.PADLOCK.stack());
        }
    }
}
