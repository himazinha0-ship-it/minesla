package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.decor.DecorBlock;
import dev.minesla.rpg.decor.StorageBlock;
import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.PlayerBlocks;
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
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import dev.minesla.rpg.utility.Gadget;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * Fechaduras. As das cidades são uma conta sobre o terreno, então valem também para cidades antigas; só o que foi aberto é salvo. As dos
 * jogadores são cadeados e chaves pessoais. O que é trancado com magia não cede à força.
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
        return KingdomData.place(site, lot);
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

    /** O que um jogador pode trancar, pelo bloco principal: o mesmo de {@link #main}, alçapões e porteiras. */
    private static BlockPos lockable(Level level, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof FenceGateBlock ? pos : main(level, pos, state);
    }

    /** Onde está a tranca de jogador que vale para aquele bloco, ou {@code null}. Um baú duplo pode ter sido trancado quando era só uma metade. */
    private static BlockPos lockOf(ServerLevel level, BlockPos pos, BlockState state) {
        CrimeData data = CrimeData.of(level);
        BlockPos at = data.hasLocks() ? lockable(level, pos, state) : null;
        if (at == null || data.padlock(place(level, at)) != null) {
            return at;
        }
        BlockState main = level.getBlockState(at);
        if (main.getBlock() instanceof ChestBlock && main.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos half = at.relative(ChestBlock.getConnectedDirection(main));
            return data.padlock(place(level, half)) != null ? half : null;
        }
        return null;
    }

    /** Se um jogador trancou aquilo, com cadeado ou chave. */
    public static boolean isLocked(Level level, BlockPos pos) {
        return level instanceof ServerLevel server && CrimeData.of(server).hasLocks() && lockOf(server, pos, level.getBlockState(pos)) != null;
    }

    /** O dono de uma tranca, e quem leva uma chave com o id dele. */
    public static boolean opens(ServerPlayer player, UUID owner) {
        if (owner.equals(player.getUUID())) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            OwnerKey key = player.getInventory().getItem(i).get(ModComponents.OWNER_KEY);
            if (key != null && key.owner().equals(owner)) {
                return true;
            }
        }
        return false;
    }

    /** Se o jogador pode pôr uma tranca ali: fora das cidades, na casa dele ou no que um jogador colocou. */
    private static boolean mayLock(ServerPlayer player, BlockPos at) {
        return LordHouses.isOwner(player, at) || PlayerBlocks.canBreak(player, at) || !Arenas.isProtected(player.level(), at);
    }

    private static String nameOf(ServerLevel level, UUID owner) {
        ServerPlayer online = level.getServer().getPlayerList().getPlayer(owner);
        GameProfileCache known = level.getServer().getProfileCache();
        return online != null ? online.getGameProfile().getName() : known == null ? "?" : known.get(owner).map(GameProfile::getName).orElse("?");
    }

    /** Dá a uma chave em branco o id do jogador. De uma pilha, só uma ganha. */
    private static void engrave(ServerPlayer player, ItemStack held) {
        OwnerKey mine = new OwnerKey(player.getUUID(), player.getGameProfile().getName());
        if (held.getCount() == 1) {
            held.set(ModComponents.OWNER_KEY, mine);
        } else {
            ItemStack key = held.split(1);
            key.set(ModComponents.OWNER_KEY, mine);
            player.getInventory().placeItemBackInInventory(key);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator() && event.getHand() == InteractionHand.MAIN_HAND) {
            BlockState state = player.level().getBlockState(event.getPos());
            BlockPos at = lockable(player.level(), event.getPos(), state);
            if (at != null && handle(player, at, player.level().getBlockState(at))) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    /** Se o que há ali é do jogador ou de ninguém: sem cadeado alheio e fora das cidades, salas e casas dos outros. */
    public static boolean isFree(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockPos lock = lockOf(level, pos, level.getBlockState(pos));
        return lock != null ? opens(player, CrimeData.of(level).padlock(place(level, lock))) : mayLock(player, pos);
    }

    /** Devolve verdadeiro quando o clique já foi resolvido aqui. */
    public static boolean handle(ServerPlayer player, BlockPos at, BlockState state) {
        ServerLevel level = player.serverLevel();
        CrimeData data = CrimeData.of(level);
        boolean box = !(state.getBlock() instanceof DoorBlock);
        BlockPos lock = lockOf(level, at, state);
        String own = place(level, lock == null ? at : lock);
        ItemStack held = player.getMainHandItem();
        OwnerKey id = held.get(ModComponents.OWNER_KEY);
        boolean blank = held.is(ModItems.PERSONAL_KEY) && id == null;
        if (lock != null) {
            UUID owner = data.padlock(own);
            boolean keyed = data.isKeyed(own);
            if (opens(player, owner)) {
                boolean mine = owner.equals(player.getUUID());
                if (mine && player.isSecondaryUseActive() && (held.isEmpty() || id != null && id.owner().equals(owner))) {
                    data.unlock(own);
                    if (!keyed) {
                        player.getInventory().placeItemBackInInventory(Gadget.PADLOCK.stack());
                    }
                    sound(level, at, SoundEvents.CHAIN_BREAK);
                    Theft.hint(player, "message.minesla.key.unlocked");
                    return true;
                }
                if (mine && blank) {
                    engrave(player, held);
                    sound(level, at, SoundEvents.CHAIN_PLACE);
                    Theft.hint(player, "message.minesla.key.copied");
                    return true;
                }
                return toggleIron(player, at, state);
            }
            if (player.isCreative()) {
                return false;
            }
            if (keyed) {
                sound(level, at, SoundEvents.CHEST_LOCKED);
                Theft.hint(player, "message.minesla.key.locked", nameOf(level, owner));
                return true;
            }
            if (succeeded(player, at, attempt(player, "", Kind.PLAIN, box), Kind.PLAIN, box)) {
                data.unlock(own);
                open(player, at, state);
            }
            return true;
        }
        boolean lord = LordHouses.isOwner(player, at);
        boolean padlock = Gadget.PADLOCK.is(held);
        if ((padlock || blank) && !mayLock(player, at)) {
            Theft.hint(player, "message.minesla.padlock.not_yours");
            return true;
        }
        if ((blank || id != null) && mayLock(player, at)) {
            if (blank) {
                engrave(player, held);
            }
            data.lock(own, blank ? player.getUUID() : id.owner(), true);
            sound(level, at, SoundEvents.CHAIN_PLACE);
            Theft.hint(player, "message.minesla.key.placed", blank ? player.getGameProfile().getName() : id.name());
            return true;
        }
        if (padlock) {
            data.lock(own, player.getUUID(), false);
            held.consume(1, player);
            sound(level, at, SoundEvents.CHAIN_PLACE);
            Theft.hint(player, "message.minesla.padlock.placed");
            return true;
        }
        if (PlayerBlocks.isPlaced(level, at) || state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof FenceGateBlock) {
            return false;
        }
        Site site = lord || player.isCreative() ? null : KingdomMap.sites(level).stream().filter(each -> each.isIn(level) && each.distance(at.getX(), at.getZ()) == 0)
                .findFirst().orElse(null);
        Lot lot = site == null ? null : CityPlan.of(site).propertyAt(at.getX(), at.getZ());
        if (lot == null || lot.landmark() != null) {
            return false;
        }
        UUID resident = KingdomData.of(level).owner(site, lot.id());
        if (resident != null && opens(player, resident)) {
            // A Chave Pessoal do dono também abre a casa dele.
            return false;
        }
        boolean taken = resident != null;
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

    /** Portas e alçapões de ferro não abrem com a mão, mas abrem para quem tem a chave deles. */
    private static boolean toggleIron(ServerPlayer player, BlockPos at, BlockState state) {
        ServerLevel level = player.serverLevel();
        if (player.isSecondaryUseActive()) {
            return false;
        }
        if (state.getBlock() instanceof DoorBlock door && !door.type().canOpenByHand()) {
            door.setOpen(player, level, state, at, !state.getValue(DoorBlock.OPEN));
            return true;
        }
        if (state.is(Blocks.IRON_TRAPDOOR)) {
            level.setBlock(at, state.cycle(TrapDoorBlock.OPEN), Block.UPDATE_ALL);
            sound(level, at, state.getValue(TrapDoorBlock.OPEN) ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN);
            return true;
        }
        return false;
    }

    private static void open(ServerPlayer player, BlockPos at, BlockState state) {
        ServerLevel level = player.serverLevel();
        if (state.getBlock() instanceof DoorBlock door) {
            door.setOpen(player, level, state, at, true);
        } else if (state.hasProperty(BlockStateProperties.OPEN) && lockable(level, at, state) != null && main(level, at, state) == null) {
            level.setBlock(at, state.setValue(BlockStateProperties.OPEN, true), Block.UPDATE_ALL);
        } else {
            // O baú duplo só abre inteiro pelo bloco; os móveis, pelo que há dentro deles.
            MenuProvider menu = state.getMenuProvider(level, at);
            player.openMenu(menu != null ? menu : level.getBlockEntity(at) instanceof MenuProvider inside ? inside : null);
        }
    }

    private static void sound(ServerLevel level, BlockPos at, SoundEvent sound) {
        level.playSound(null, at, sound, SoundSource.BLOCKS, 0.8F, 1);
    }

    /** Ninguém leva embora o que outro trancou, nem o chão de uma porta trancada. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        CrimeData data = CrimeData.of(level);
        if (!data.hasLocks()) {
            return;
        }
        BlockPos pos = event.getPos();
        boolean floor = lockOf(level, pos, event.getState()) == null && level.getBlockState(pos.above()).getBlock() instanceof DoorBlock;
        BlockPos lock = floor ? lockOf(level, pos.above(), level.getBlockState(pos.above())) : lockOf(level, pos, event.getState());
        if (lock == null) {
            return;
        }
        String place = place(level, lock);
        UUID owner = data.padlock(place);
        if (!owner.equals(player.getUUID()) && !player.isCreative()) {
            Theft.hint(player, "message.minesla.key.locked", nameOf(level, owner));
            event.setCanceled(true);
        } else if (!event.isCanceled()) {
            boolean keyed = data.isKeyed(place);
            data.unlock(place);
            if (event.getState().getBlock() instanceof ChestBlock && event.getState().getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                // A metade que fica continua trancada.
                data.lock(place(level, pos.relative(ChestBlock.getConnectedDirection(event.getState()))), owner, keyed);
            } else if (!keyed) {
                Block.popResource(level, lock, Gadget.PADLOCK.stack());
            }
        }
    }

    /** Encostar um baú em outro trancado juntaria os dois. */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CrimeData.of(player.serverLevel()).hasLocks()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        CrimeData data = CrimeData.of(level);
        BlockState state = event.getPlacedBlock();
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            UUID owner = data.padlock(place(level, event.getPos().relative(ChestBlock.getConnectedDirection(state))));
            if (owner != null && !owner.equals(player.getUUID()) && !player.isCreative()) {
                Theft.hint(player, "message.minesla.key.locked", nameOf(level, owner));
                event.setCanceled(true);
                return;
            }
        }
        // O que havia ali e sumiu sem ninguém quebrar pode ter deixado a tranca para trás.
        PlayerBlocks.changes(event).stream().filter(change -> change.getState().canBeReplaced()).forEach(change -> data.unlock(place(level, change.getPos())));
    }

    /** O que está trancado resiste a explosões, e a porta não fica sem chão. */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> isLocked(event.getLevel(), pos)
                || event.getLevel().getBlockState(pos.above()).getBlock() instanceof DoorBlock && isLocked(event.getLevel(), pos.above()));
    }
}
