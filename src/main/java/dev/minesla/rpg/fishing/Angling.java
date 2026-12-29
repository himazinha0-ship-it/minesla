package dev.minesla.rpg.fishing;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.network.FishingEndPayload;
import dev.minesla.rpg.network.FishingStartPayload;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * A pesca no servidor. O que mordeu é sorteado na fisgada; o cliente joga o {@link FishingGame} e manda só quando apertou o botão, e o
 * servidor refaz a partida antes de entregar qualquer coisa.
 */
public final class Angling {
    /** O que o mixin acrescenta à boia do jogo. */
    public interface Bobber {
        int minesla$luck();

        /** Faz algo morder agora, se a boia estiver na água. */
        boolean minesla$bite();
    }

    /** O que está na ponta da linha. {@code fish} é nulo para o que vem do sorteio do jogo e para o boss. */
    private record Catch(Look look, @Nullable FishKind fish, List<ItemStack> items, FishingGame.Rules rules) {}

    /** O desenho que anda na barra. Conta a raridade, não o nome. */
    public enum Look { COMMON, UNCOMMON, RARE, LEGENDARY, TREASURE, BOSS }

    private record Session(int id, FishingHook hook, long seed, Catch prize, FishingGame.Rules rules, long startedAt) {}

    private static final FishingGame.Rules TREASURE = new FishingGame.Rules(0.26F, 0.015F, 40, 0.0065F, 0.0060F);
    private static final FishingGame.Rules BOSS = new FishingGame.Rules(0.255F, 0.024F, 24, 0.0048F, 0.0042F);
    /** Destreza no máximo alarga a barra nesta fração. */
    private static final float DEXTERITY_BONUS = 0.3F;
    private static final float KINGDOM_SHARE = 0.55F;
    private static final int BOSS_LEVEL = 30;
    private static final float BOSS_CHANCE = 0.01F;
    private static final float BOSS_CHANCE_PER_CATCH = 0.0005F;
    private static final String SINCE_BOSS = "fishing:since_boss";
    private static final int CITY_MARGIN = 48;
    private static final long TIMEOUT_MILLIS = 90_000;
    /** O relógio do cliente pode andar um pouco à frente do nosso. */
    private static final double CLOCK_SLACK = 0.85;
    private static final Set<Item> TREASURES = Set.of(Items.NAME_TAG, Items.SADDLE, Items.NAUTILUS_SHELL, Items.ENCHANTED_BOOK, Items.BOW);

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    /** O que a próxima fisgada vai ser, escolhido por um comando. */
    private static final Map<UUID, String> FORCED = new HashMap<>();
    private static int nextId;
    /** Os testes adiantam este relógio. */
    public static LongSupplier clock = System::currentTimeMillis;

    private Angling() {}

    /** No Nether se pesca na lava; no resto, só na água. */
    public static boolean isFishable(FluidState fluid, Level level) {
        return fluid.is(FluidTags.WATER) || level.dimension() == Level.NETHER && fluid.is(FluidTags.LAVA);
    }

    /** O reino de onde vêm os peixes daquele ponto, ou {@code null} fora deles. */
    public static @Nullable Country country(Level level, Vec3 at) {
        if (level.dimension() == Level.OVERWORLD) {
            return Country.at(at.x, at.z);
        }
        for (Country country : Country.values()) {
            if (country.dimension == level.dimension()) {
                return country;
            }
        }
        return null;
    }

    public static boolean isPlaying(FishingHook hook) {
        return hook.getPlayerOwner() instanceof ServerPlayer player && SESSIONS.get(player.getUUID()) instanceof Session session
                && session.hook == hook;
    }

    /** O jogador puxou a linha. @return o desgaste da vara, ou {@code null} para o jogo cuidar disso */
    public static @Nullable Integer onRetrieve(FishingHook hook, ItemStack rod, int nibble) {
        if (!(hook.getPlayerOwner() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return null;
        }
        if (isPlaying(hook)) {
            return 0;
        }
        if (nibble <= 0 || hook.getHookedIn() != null) {
            return null;
        }
        Catch prize = roll(player, hook, rod);
        if (prize.rules == null) {
            deliver(player, hook, rod, prize, false);
            hook.discard();
            return 1;
        }
        float dexterity = (float) StatService.get(player).points(Stat.DEXTERITY) / Stat.MAX_POINTS;
        FishingGame.Rules rules = prize.rules.wider(1 + DEXTERITY_BONUS * Math.min(1, dexterity));
        Session session = new Session(++nextId, hook, player.getRandom().nextLong(), prize, rules, clock.getAsLong());
        SESSIONS.put(player.getUUID(), session);
        PacketDistributor.sendToPlayer(player, current(player));
        player.playNotifySound(SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.8F, 1.4F);
        if (prize.look == Look.BOSS) {
            player.playNotifySound(SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1, 0.6F);
        }
        return 0;
    }

    /** A partida de um jogador, ou {@code null}. */
    public static @Nullable FishingStartPayload current(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        return session == null ? null : new FishingStartPayload(session.id, session.seed, session.rules, session.prize.look);
    }

    public static void onEnd(ServerPlayer player, FishingEndPayload end) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.id != end.id()) {
            return;
        }
        SESSIONS.remove(player.getUUID());
        if (session.hook.isRemoved()) {
            return;
        }
        FishingGame game = FishingGame.replay(session.seed, session.rules, end.toggles());
        boolean honest = (clock.getAsLong() - session.startedAt) >= game.tick() * 50 * CLOCK_SLACK;
        InteractionHand hand = player.getMainHandItem().canPerformAction(ItemAbilities.FISHING_ROD_CAST) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack rod = player.getItemInHand(hand);
        if (honest && game.state() == FishingGame.State.WON) {
            deliver(player, session.hook, rod, session.prize, game.isPerfect());
        } else {
            player.displayClientMessage(Component.translatable("message.minesla.fishing.escaped").withStyle(ChatFormatting.GRAY), true);
            splash(session.hook, 12);
        }
        session.hook.discard();
        rod.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
    }

    // Sorteio

    private static Catch roll(ServerPlayer player, FishingHook hook, ItemStack rod) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        String forced = FORCED.remove(player.getUUID());
        if (forced != null) {
            Catch chosen = named(player, hook, rod, forced);
            if (chosen != null) {
                return chosen;
            }
        }
        if (canMeetBoss(level, hook)) {
            ItemStack bait = bait(player);
            int since = Reputation.of(player).feat(SINCE_BOSS);
            boolean open = hook.isOpenWaterFishing() && StatService.get(player).level() >= BOSS_LEVEL;
            if (!bait.isEmpty() || open && random.nextFloat() < BOSS_CHANCE + BOSS_CHANCE_PER_CATCH * since) {
                bait.consume(1, player);
                return boss();
            }
        } else if (!bait(player).isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.minesla.fishing.no_boss_here").withStyle(ChatFormatting.GRAY));
        }
        Country country = country(level, hook.position());
        // No Nether e no End só há o que é do reino: sapatos de couro não duram na lava.
        if (country != null && (!country.isLand() || random.nextFloat() < KINGDOM_SHARE)) {
            return kingdomFish(country, ((Bobber) hook).minesla$luck() + player.getLuck(), hook.isOpenWaterFishing(), random);
        }
        return vanilla(player, hook, rod);
    }

    private static @Nullable Catch named(ServerPlayer player, FishingHook hook, ItemStack rod, String name) {
        if (name.equals("boss")) {
            return boss();
        }
        if (name.equals("tesouro")) {
            return new Catch(Look.TREASURE, null, List.of(new ItemStack(Items.NAUTILUS_SHELL)), TREASURE);
        }
        for (FishKind kind : FishKind.values()) {
            if (kind.id().equals(name)) {
                return of(kind);
            }
        }
        return null;
    }

    private static Catch boss() {
        return new Catch(Look.BOSS, null, List.of(), BOSS);
    }

    private static Catch of(FishKind kind) {
        return new Catch(Look.values()[kind.rarity.ordinal()], kind, List.of(new ItemStack(kind.item())), kind.rarity.rules);
    }

    private static Catch kingdomFish(Country country, float luck, boolean open, RandomSource random) {
        return of(choose(country, luck, open, random));
    }

    /** @param open água aberta: em um poço, o lendário não aparece */
    public static FishKind choose(Country country, float luck, boolean open, RandomSource random) {
        List<FishKind> options = FishKind.of(country).stream().filter(kind -> open || kind.rarity != FishRarity.LEGENDARY).toList();
        float total = 0;
        for (FishKind kind : options) {
            total += kind.rarity.weight(Math.max(0, luck));
        }
        float pick = random.nextFloat() * total;
        for (FishKind kind : options) {
            pick -= kind.rarity.weight(Math.max(0, luck));
            if (pick < 0) {
                return kind;
            }
        }
        return options.getFirst();
    }

    /** O sorteio do próprio jogo. Peixe e tesouro lutam; lixo sobe sozinho. */
    private static Catch vanilla(ServerPlayer player, FishingHook hook, ItemStack rod) {
        ServerLevel level = player.serverLevel();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, hook.position())
                .withParameter(LootContextParams.TOOL, rod).withParameter(LootContextParams.THIS_ENTITY, hook)
                .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withLuck(((Bobber) hook).minesla$luck() + player.getLuck()).create(LootContextParamSets.FISHING);
        List<ItemStack> items = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params);
        if (items.stream().anyMatch(stack -> TREASURES.contains(stack.getItem()) || stack.isEnchanted())) {
            return new Catch(Look.TREASURE, null, items, TREASURE);
        }
        boolean fish = items.stream().anyMatch(stack -> stack.is(ItemTags.FISHES));
        return new Catch(Look.COMMON, null, items, fish ? FishRarity.COMMON.rules : null);
    }

    private static ItemStack bait(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(ModItems.ABYSSAL_BAIT)) {
                return player.getItemInHand(hand);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Longe das cidades, fora do Pacífico e um por vez. */
    private static boolean canMeetBoss(ServerLevel level, FishingHook hook) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && KingdomMap.sites(level).stream().noneMatch(site -> site.distance(hook.getBlockX(), hook.getBlockZ()) < CITY_MARGIN)
                && level.getEntitiesOfClass(BossEntity.class, hook.getBoundingBox().inflate(96)).isEmpty();
    }

    // Entrega

    private static void deliver(ServerPlayer player, FishingHook hook, ItemStack rod, Catch prize, boolean perfect) {
        if (prize.look == Look.BOSS) {
            Reputation.feat(player, SINCE_BOSS, 0);
            surface(player, hook.position());
            return;
        }
        ItemFishedEvent event = new ItemFishedEvent(prize.items, hook.onGround() ? 2 : 1, hook);
        NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return;
        }
        CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, rod, hook, prize.items);
        for (ItemStack stack : prize.items) {
            if (stack.is(ItemTags.FISHES)) {
                player.awardStat(Stats.FISH_CAUGHT, 1);
            }
            hand(player, hook, stack);
        }
        int rank = prize.fish == null ? 1 : prize.fish.rarity.ordinal() + 1;
        int orbs = (player.getRandom().nextInt(6) + 1) * rank * (perfect ? 2 : 1);
        player.level().addFreshEntity(new ExperienceOrb(player.level(), player.getX(), player.getY() + 0.5, player.getZ() + 0.5, orbs));
        if (prize.rules == null) {
            return;
        }
        Reputation.feat(player, SINCE_BOSS, Reputation.of(player).feat(SINCE_BOSS) + 1);
        int xp = prize.fish == null ? FishRarity.COMMON.xp : prize.fish.rarity.xp;
        StatService.addXp(player, StatService.scaled(perfect ? xp * 1.5 : xp));
        announce(player, prize, perfect);
    }

    /** Sobre a água, o peixe voa até o jogador, como sempre. Sobre a lava, vai direto para o inventário. */
    private static void hand(ServerPlayer player, FishingHook hook, ItemStack stack) {
        if (player.level().dimension() == Level.NETHER) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            return;
        }
        ItemEntity item = new ItemEntity(player.level(), hook.getX(), hook.getY(), hook.getZ(), stack);
        Vec3 way = player.position().subtract(hook.position());
        item.setDeltaMovement(way.x * 0.1, way.y * 0.1 + Math.sqrt(way.length()) * 0.08, way.z * 0.1);
        player.level().addFreshEntity(item);
    }

    private static void announce(ServerPlayer player, Catch prize, boolean perfect) {
        MutableComponent text;
        if (prize.fish == null) {
            text = Component.empty().append(prize.items.getFirst().getHoverName());
        } else {
            FishRarity rarity = prize.fish.rarity;
            RandomSource random = player.getRandom();
            // A média de dois sorteios deixa os muito pequenos e os muito grandes mais raros.
            double luck = Math.min(1, (random.nextDouble() + random.nextDouble()) / 2 + (perfect ? 0.15 : 0));
            int size = (int) Math.round(rarity.shortest + (rarity.longest - rarity.shortest) * luck);
            text = Component.translatable("message.minesla.fishing.size", prize.items.getFirst().getHoverName().copy().withStyle(rarity.color.getStyleModifier()), size);
            String feat = "fish:" + prize.fish.id();
            if (size > Reputation.of(player).feat(feat)) {
                Reputation.feat(player, feat, size);
                text.append(" ").append(Component.translatable("message.minesla.fishing.record").withStyle(ChatFormatting.AQUA));
            }
            if (rarity == FishRarity.LEGENDARY) {
                player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1);
            }
        }
        if (perfect) {
            text.append(" ").append(Component.translatable("message.minesla.fishing.perfect").withStyle(ChatFormatting.GOLD));
        }
        player.displayClientMessage(text, true);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4F, perfect ? 1.9F : 1.5F);
    }

    /** O Almirante sobe de onde a boia estava. */
    private static void surface(ServerPlayer player, Vec3 at) {
        ServerLevel level = player.serverLevel();
        BossEntity boss = ModEntities.BOSSES.get(BossKind.DROWNED_ADMIRAL).get().create(level);
        if (boss == null) {
            return;
        }
        Vec3 way = player.position().subtract(at).multiply(1, 0, 1);
        // Uma boia colada na parede ou sob um teto: tenta mais perto do jogador, onde há espaço para ele.
        Vec3 spot = at;
        for (int i = 0; i <= 6; i++) {
            Vec3 tried = boss.ground(at.add(way.scale(i / 6.0)).add(0, 0.5, 0));
            boss.moveTo(tried.x, tried.y, tried.z, (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, 0);
            spot = tried;
            if (level.noCollision(boss, boss.getBoundingBox().move(0, 0.1, 0))) {
                break;
            }
        }
        boss.setYHeadRot(boss.getYRot());
        boss.setYBodyRot(boss.getYRot());
        level.addFreshEntity(boss);
        level.sendParticles(ParticleTypes.SPLASH, spot.x, spot.y + 1, spot.z, 300, 1.6, 1.2, 1.6, 0.4);
        level.sendParticles(ParticleTypes.CLOUD, spot.x, spot.y + 1, spot.z, 40, 1.4, 0.8, 1.4, 0.05);
        level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 2.5F, 0.5F);
        level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    private static void splash(FishingHook hook, int count) {
        boolean lava = hook.level().getFluidState(hook.blockPosition()).is(FluidTags.LAVA);
        ((ServerLevel) hook.level()).sendParticles(lava ? ParticleTypes.LAVA : ParticleTypes.SPLASH, hook.getX(), hook.getY() + 0.3, hook.getZ(), count, 0.25, 0, 0.25, 0.1);
    }

    // Vida das partidas

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        SESSIONS.values().removeIf(session -> {
            if (session.hook.isRemoved()) {
                return true;
            }
            if (clock.getAsLong() - session.startedAt > TIMEOUT_MILLIS) {
                session.hook.discard();
                return true;
            }
            if (session.hook.tickCount % 6 == 0) {
                splash(session.hook, session.prize.look == Look.BOSS ? 14 : 4);
            }
            return false;
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
        FORCED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
        FORCED.clear();
    }

    /** Para testar: a próxima fisgada é esta e, com a linha na água, acontece agora. */
    public static boolean force(ServerPlayer player, String name) {
        FORCED.put(player.getUUID(), name);
        return player.fishing instanceof Bobber bobber && bobber.minesla$bite();
    }
}
