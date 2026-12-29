package dev.minesla.rpg.dungeon.quest;

import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.dungeon.quest.QuestDungeon.Part;
import dev.minesla.rpg.dungeon.quest.QuestDungeon.State;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.network.ImpactPayload;
import dev.minesla.rpg.party.Parties;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * As dungeons que existem por causa de uma missão da guilda. Quando o dono da missão chega perto, a dungeon é construída sob a terra, um pedaço
 * por tick; quando o boss cai, ela desmorona, todos fogem ({@link Escape}) e o saque aparece em uma tela ({@link Spoils}).
 */
public final class QuestDungeons extends SavedData {
    /** Abre o saque guardado. Qualquer jogador pode usar. */
    public static final String COMMAND = "saque";
    /** Quanto a sala treme antes da fuga: o corpo do boss some no meio. */
    static final int SHAKE_TICKS = 64;
    /** Distância em que ela começa a surgir. No máximo de velocidade, são uns 9 segundos até a porta. */
    private static final int APPEARS = 192;
    /** Do chão da superfície ao das salas do primeiro andar, que tem teto de 8 blocos. */
    private static final int DEPTH = 22;
    /** Tempo de cada tick que a construção pode usar. Um tick tem 50 ms. */
    private static final long WORK_NANOS = 5_000_000;
    private static final int MAX_RUINS = 100;
    private static final TicketType<BlockPos> TICKET = TicketType.create("minesla_quest_dungeon", Vec3i::compareTo, 200);
    private static final Factory<QuestDungeons> FACTORY = new Factory<>(QuestDungeons::new, QuestDungeons::load);

    private final List<QuestDungeon> all = new ArrayList<>();

    public static QuestDungeons of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_quest_dungeons");
    }

    private static QuestDungeons load(CompoundTag tag, HolderLookup.Provider registries) {
        QuestDungeons data = new QuestDungeons();
        tag.getList("Dungeons", Tag.TAG_COMPOUND).forEach(each -> data.all.add(QuestDungeon.load((CompoundTag) each)));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        all.forEach(dungeon -> list.add(dungeon.save()));
        tag.put("Dungeons", list);
        return tag;
    }

    public List<QuestDungeon> all() {
        return List.copyOf(all);
    }

    /** A dungeon daquela missão que ainda não caiu, ou {@code null}. */
    public QuestDungeon find(UUID owner, String quest) {
        return all.stream().filter(dungeon -> dungeon.owner().equals(owner) && dungeon.quest().equals(quest)
                && dungeon.state().ordinal() < State.COLLAPSING.ordinal()).findFirst().orElse(null);
    }

    public static void tick(ServerLevel level) {
        Escape.tick(level);
        QuestDungeons data = of(level);
        if (level.getGameTime() % 20 == 4) {
            level.players().forEach(player -> data.watch(level, player));
        }
        for (Iterator<QuestDungeon> each = data.all.iterator(); each.hasNext(); ) {
            QuestDungeon dungeon = each.next();
            switch (dungeon.state) {
                case BUILDING -> data.work(dungeon, State.BUILDING, () -> data.build(level, dungeon));
                case OPEN -> data.checkOwner(level, dungeon);
                case FALLING -> data.fall(level, dungeon);
                case COLLAPSING -> data.work(dungeon, State.COLLAPSING, () -> data.collapse(level, dungeon));
                case RUINS -> { }
            }
        }
        while (data.all.size() > MAX_RUINS && data.all.getFirst().state == State.RUINS) {
            data.all.removeFirst();
        }
    }

    // Surgir

    private void watch(ServerLevel level, ServerPlayer player) {
        for (Quest quest : Journey.get(player).quests()) {
            if (quest.type() != QuestType.DUNGEON || quest.isDone()) {
                continue;
            }
            // Alguém venceu por ele enquanto ele estava fora.
            QuestDungeon won = all.stream().filter(dungeon -> dungeon.won && !dungeon.credited && dungeon.owner().equals(player.getUUID())
                    && dungeon.quest().equals(quest.id())).findFirst().orElse(null);
            if (won != null) {
                credit(player, won);
                continue;
            }
            QuestDungeon taken = all.stream().filter(dungeon -> dungeon.quest().equals(quest.id()) && !dungeon.owner().equals(player.getUUID())
                    && dungeon.start().getX() == quest.x() && dungeon.start().getZ() == quest.z()).findFirst().orElse(null);
            if (taken != null) {
                // A de um amigo do grupo é dos dois. A de outra pessoa, ou uma que já caiu sem este jogador, não serve: a dele surge em outro lugar.
                if (taken.state.ordinal() >= State.COLLAPSING.ordinal() || !Parties.areMates(player.server, player.getUUID(), taken.owner())) {
                    Guild.moveElsewhere(player, quest);
                }
            } else if (find(player.getUUID(), quest.id()) == null && player.isAlive() && !player.isSpectator()
                    && Math.hypot(player.getX() - quest.x(), player.getZ() - quest.z()) < APPEARS) {
                appear(level, player, quest);
            }
        }
    }

    private void appear(ServerLevel level, ServerPlayer player, Quest quest) {
        QuestDef def = QuestDef.get(quest.id());
        if (def == null) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("message.minesla.dungeon.peaceful"), true);
            return;
        }
        BlockPos spot = new BlockPos(quest.x(), 0, quest.z());
        hold(level, spot.getX() >> 4, spot.getZ() >> 4);
        if (level.getChunkSource().getChunkNow(spot.getX() >> 4, spot.getZ() >> 4) == null) {
            return;
        }
        int ground = groundAt(level, spot);
        DungeonTheme theme = DungeonTheme.valueOf(def.target().toUpperCase(Locale.ROOT));
        BlockPos start = new BlockPos(spot.getX(), Math.max(ground - DEPTH, level.getMinBuildHeight() + 8 + theme.deepest()), spot.getZ());
        for (int i = 0; i < 12; i++) {
            QuestDungeon dungeon = new QuestDungeon(player.getUUID(), quest.id(), theme, start, ground, level.random.nextLong());
            // Se nenhuma planta couber, fica a última: a missão precisa ter para onde ir.
            if (i == 11 || isClear(level, dungeon.bounds())) {
                place(dungeon);
                return;
            }
        }
    }

    /** Começa a construir a dungeon. Público para os testes, que escolhem o lugar. */
    public void place(QuestDungeon dungeon) {
        all.add(dungeon);
        setDirty();
    }

    /** O chão, sem contar árvores. Sobre a água, é a própria superfície. */
    private static int groundAt(ServerLevel level, BlockPos spot) {
        BlockPos.MutableBlockPos pos = spot.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ()) - 1).mutable();
        while (pos.getY() > level.getSeaLevel() - 1 && !level.getBlockState(pos).isSolidRender(level, pos)
                || level.getBlockState(pos).is(BlockTags.LOGS)) {
            pos.move(0, -1, 0);
        }
        return pos.getY() + 1;
    }

    /** Nenhuma cidade e nenhuma outra dungeon de missão por cima. */
    private boolean isClear(ServerLevel level, BoundingBox box) {
        if (KingdomMap.sites(level).stream().anyMatch(site -> {
            BlockPos center = site.center();
            int reach = site.size() / 2 + 24;
            return center.getX() + reach > box.minX() && center.getX() - reach < box.maxX() && center.getZ() + reach > box.minZ() && center.getZ() - reach < box.maxZ();
        })) {
            return false;
        }
        return all.stream().noneMatch(other -> other.state != State.RUINS && other.bounds().intersects(box));
    }

    private static void hold(ServerLevel level, int x, int z) {
        ChunkPos chunk = new ChunkPos(x, z);
        level.getChunkSource().addRegionTicket(TICKET, chunk, 1, chunk.getWorldPosition());
    }

    /** Mantém carregado tudo que falta fazer e devolve se o próximo pedaço já pode ser feito. */
    private boolean ready(ServerLevel level, QuestDungeon dungeon) {
        if (dungeon.step == 0 || level.getGameTime() % 60 == 0) {
            dungeon.parts().stream().skip(dungeon.step).map(Part::chunk).distinct().forEach(chunk -> hold(level, chunk.x, chunk.z));
        }
        Part next = dungeon.parts().get(dungeon.step);
        return level.getChunkSource().getChunkNow(next.chunk().x, next.chunk().z) != null;
    }

    /** Faz quantos pedaços couberem no tempo deste tick, para uma dungeon de oito andares não demorar nem travar o jogo. */
    private void work(QuestDungeon dungeon, State state, Runnable part) {
        long end = System.nanoTime() + WORK_NANOS;
        int before;
        do {
            before = dungeon.step;
            part.run();
        } while (dungeon.state == state && dungeon.step > before && System.nanoTime() < end);
    }

    private void build(ServerLevel level, QuestDungeon dungeon) {
        if (!ready(level, dungeon)) {
            return;
        }
        Part part = dungeon.parts().get(dungeon.step);
        boolean entrance = part.piece().isEntrance();
        if (!entrance && !inside(level, part.box()).isEmpty()) {
            // Alguém está em uma caverna bem ali: espera sair.
            return;
        }
        dungeon.build(level, part);
        if (entrance) {
            BlockPos center = dungeon.start().atY((int) dungeon.exit().y);
            Vec3 at = center.getCenter();
            level.playSound(null, center, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.AMBIENT, 4.0F, 0.5F);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 1, at.z, 40, 6, 1.5, 6, 0.02);
            PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 96, new ImpactPayload(at, 1.6F, 8, dungeon.theme().boss().color()));
            inside(level, part.box()).forEach(player -> throwOut(player, dungeon));
        }
        setDirty();
        if (++dungeon.step == dungeon.parts().size()) {
            dungeon.state = State.OPEN;
            dungeon.step = 0;
            level.getEntitiesOfClass(ItemEntity.class, AABB.of(dungeon.bounds()), item -> item.tickCount < 200).forEach(ItemEntity::discard);
            partners(level, dungeon).forEach(player ->
                    player.sendSystemMessage(Component.translatable("message.minesla.dungeon.rises", dungeon.theme().displayName()).withStyle(ChatFormatting.GOLD)));
        }
    }

    private static List<ServerPlayer> inside(ServerLevel level, BoundingBox box) {
        AABB area = AABB.of(box);
        return level.getPlayers(player -> !player.isSpectator() && area.intersects(player.getBoundingBox()));
    }

    private static List<ServerPlayer> inside(ServerLevel level, QuestDungeon dungeon) {
        return level.getPlayers(player -> !player.isSpectator() && dungeon.contains(player.blockPosition()));
    }

    private static void throwOut(ServerPlayer player, QuestDungeon dungeon) {
        Vec3 exit = dungeon.exit();
        player.teleportTo(player.serverLevel(), exit.x, exit.y, exit.z, -90, 0);
        player.fallDistance = 0;
    }

    /** O dono e os amigos do grupo que têm a missão desta dungeon e ainda não a venceram, em qualquer lugar do mundo normal. */
    private static List<ServerPlayer> partners(ServerLevel level, QuestDungeon dungeon) {
        return level.getPlayers(player -> (player.getUUID().equals(dungeon.owner()) || Parties.areMates(player.server, player.getUUID(), dungeon.owner()))
                && Guild.find(player, dungeon.quest()).filter(quest -> !quest.isDone() && quest.x() == dungeon.start().getX()
                        && quest.z() == dungeon.start().getZ()).isPresent());
    }

    /** Quem desiste da missão perde a dungeon, mas só depois que todos saírem dela. */
    private void checkOwner(ServerLevel level, QuestDungeon dungeon) {
        if (level.getGameTime() % 20 != 7 || !(level.getPlayerByUUID(dungeon.owner()) instanceof ServerPlayer owner)
                || Guild.find(owner, dungeon.quest()).isPresent() || !inside(level, dungeon).isEmpty()) {
            return;
        }
        List<ServerPlayer> heirs = partners(level, dungeon);
        if (!heirs.isEmpty()) {
            dungeon.owner = heirs.getFirst().getUUID();
            setDirty();
            return;
        }
        owner.displayClientMessage(Component.translatable("message.minesla.dungeon.vanished"), true);
        dungeon.state = State.COLLAPSING;
        setDirty();
    }

    // Quebra-selos

    /** Abre as salas da dungeon em que o jogador está. Falso se não havia o que abrir; ele já foi avisado do motivo. */
    static boolean breakSeals(ServerPlayer player, GuildRank rank) {
        QuestDungeons data = of(player.serverLevel());
        QuestDungeon dungeon = player.level().dimension() != Level.OVERWORLD ? null : data.all.stream()
                .filter(each -> each.state == State.OPEN && each.contains(player.blockPosition())).findFirst().orElse(null);
        String problem = dungeon == null ? "outside" : dungeon.unsealed ? "again" : dungeon.theme().rank().ordinal() > rank.ordinal() ? "weak" : null;
        if (problem != null) {
            player.displayClientMessage(Component.translatable("message.minesla.seal_breaker." + problem), true);
            return false;
        }
        dungeon.unsealed = true;
        data.setDirty();
        for (ServerPlayer each : inside(player.serverLevel(), dungeon)) {
            each.sendSystemMessage(Component.translatable("message.minesla.seal_breaker.used", player.getDisplayName()).withStyle(ChatFormatting.GOLD));
            each.playNotifySound(SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 1, 0.5F);
            each.playNotifySound(SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.5F, 0.6F);
        }
        return true;
    }

    /** Dentro de uma dungeon de missão de pé, contando paredes, salas de passagem e escadas: ninguém cava um atalho até o boss. */
    public static boolean isInside(ServerLevel level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD && of(level).all.stream().anyMatch(each -> each.state == State.OPEN && each.isBuried(pos));
    }

    /** Se o selo deste ponto não tranca mais: alguém usou um quebra-selos, ou a dungeon já está caindo. */
    public static boolean isUnsealed(ServerLevel level, BlockPos seal) {
        return level.dimension() == Level.OVERWORLD
                && of(level).all.stream().anyMatch(each -> (each.unsealed || each.state.ordinal() > State.OPEN.ordinal()) && each.contains(seal));
    }

    // Vitória

    /**
     * Um boss de missão caiu. Sorteia o saque de cada um na mesma hora e o grava antes de qualquer cena.
     *
     * @return falso se a luta não era em uma dungeon de missão
     */
    public static boolean victory(ServerLevel level, BossEntity boss, BlockPos altar, DamageSource source) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        QuestDungeons data = of(level);
        QuestDungeon dungeon = data.all.stream().filter(each -> each.state == State.OPEN && each.altar().equals(altar)).findFirst().orElse(null);
        if (dungeon == null) {
            return false;
        }
        dungeon.state = State.FALLING;
        dungeon.won = true;
        dungeon.shaking = 0;
        data.setDirty();
        DungeonChestBlock.openForVictory(level, altar);
        for (ServerPlayer player : boss.fighters()) {
            Spoils.add(player, roll(level, boss, dungeon, player, source));
            player.giveExperiencePoints(250);
        }
        // Os amigos do grupo só ganham a missão se estavam lá dentro.
        Set<ServerPlayer> present = new LinkedHashSet<>(boss.fighters());
        present.addAll(inside(level, dungeon));
        List<ServerPlayer> partners = partners(level, dungeon);
        if (level.getPlayerByUUID(dungeon.owner()) instanceof ServerPlayer owner) {
            data.credit(owner, dungeon);
        }
        partners.stream().filter(player -> !player.getUUID().equals(dungeon.owner()) && present.contains(player))
                .forEach(player -> Guild.find(player, dungeon.quest()).ifPresent(quest -> Guild.deliver(player, quest)));
        for (ServerPlayer player : inside(level, dungeon)) {
            player.sendSystemMessage(Component.translatable("message.minesla.dungeon.collapse").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            Escape.send(player, Escape.Step.SHAKE, dungeon, player.position(), player.position());
        }
        return true;
    }

    private static List<ItemStack> roll(ServerLevel level, BossEntity boss, QuestDungeon dungeon, ServerPlayer player, DamageSource source) {
        List<ItemStack> items = new ArrayList<>();
        LootTable drops = level.getServer().reloadableRegistries().getLootTable(boss.getLootTable());
        items.addAll(drops.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, boss)
                .withParameter(LootContextParams.ORIGIN, boss.position()).withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck()).create(LootContextParamSets.ENTITY)));
        LootTable chest = level.getServer().reloadableRegistries().getLootTable(dungeon.theme().loot(true));
        items.addAll(chest.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, boss.position())
                .withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST)));
        items.addAll(Artifacts.forDungeon(level.random, dungeon.theme().rank()));
        return items;
    }

    private void credit(ServerPlayer owner, QuestDungeon dungeon) {
        dungeon.credited = true;
        setDirty();
        Guild.find(owner, dungeon.quest()).ifPresent(quest -> Guild.deliver(owner, quest));
    }

    // Desmoronar

    private void fall(ServerLevel level, QuestDungeon dungeon) {
        Vec3 arena = dungeon.arena();
        if (dungeon.shaking < SHAKE_TICKS) {
            if (dungeon.shaking++ % 8 == 0) {
                level.playSound(null, arena.x, arena.y + 4, arena.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.AMBIENT, 4.0F, 0.4F);
                level.playSound(null, arena.x, arena.y + 4, arena.z, SoundEvents.WARDEN_STEP, SoundSource.AMBIENT, 3.0F, 0.5F);
                PacketDistributor.sendToPlayersNear(level, null, arena.x, arena.y, arena.z, 160,
                        new ImpactPayload(arena, 0.5F + dungeon.shaking * 0.012F, 0, dungeon.theme().boss().color()));
            }
            if (dungeon.shaking == SHAKE_TICKS) {
                beginEscape(level, dungeon);
            }
            return;
        }
        if (!Escape.isRunning(dungeon)) {
            // Quem ficou para trás, ou entrou no meio da fuga, sai junto.
            for (ServerPlayer player : inside(level, dungeon)) {
                throwOut(player, dungeon);
            }
            dungeon.state = State.COLLAPSING;
            dungeon.step = 0;
            setDirty();
        }
    }

    private void beginEscape(ServerLevel level, QuestDungeon dungeon) {
        List<ServerPlayer> players = inside(level, dungeon).stream().filter(LivingEntity::isAlive).toList();
        sweep(level, dungeon, players);
        dungeon.parts().stream().filter(part -> part.piece().isEntrance()).forEach(part -> hold(level, part.chunk().x, part.chunk().z));
        level.getEntitiesOfClass(DungeonMob.class, AABB.of(dungeon.bounds()), mob -> dungeon.contains(mob.blockPosition())).forEach(DungeonMob::discard);
        for (ServerPlayer player : players) {
            if (dungeon.isBuried(player.blockPosition())) {
                Escape.start(player, dungeon);
            } else {
                throwOut(player, dungeon);
                Spoils.remind(player);
            }
        }
    }

    /** O que está no chão e nos baús já abertos vai para o saque do dono, ou de quem estiver lá. Baús que ninguém abriu se perdem. */
    private static void sweep(ServerLevel level, QuestDungeon dungeon, List<ServerPlayer> players) {
        ServerPlayer heir = players.stream().filter(player -> player.getUUID().equals(dungeon.owner())).findFirst()
                .orElse(players.isEmpty() ? null : players.getFirst());
        if (heir == null) {
            return;
        }
        List<ItemStack> found = new ArrayList<>();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, AABB.of(dungeon.bounds()), item -> dungeon.contains(item.blockPosition()))) {
            found.add(item.getItem().copy());
            item.discard();
        }
        for (ChunkPos at : dungeon.parts().stream().map(Part::chunk).distinct().toList()) {
            var chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            if (chunk == null) {
                continue;
            }
            for (BlockEntity entity : List.copyOf(chunk.getBlockEntities().values())) {
                boolean opened = !(entity instanceof RandomizableContainerBlockEntity box) || box.getLootTable() == null;
                if (opened && entity instanceof Container container && dungeon.contains(entity.getBlockPos())) {
                    for (int i = 0; i < container.getContainerSize(); i++) {
                        ItemStack stack = container.removeItemNoUpdate(i);
                        if (!stack.isEmpty()) {
                            found.add(stack);
                        }
                    }
                }
            }
        }
        Spoils.add(heir, found);
    }

    /** Enche o próximo pedaço de entulho. */
    private void collapse(ServerLevel level, QuestDungeon dungeon) {
        if (!ready(level, dungeon)) {
            return;
        }
        Part part = dungeon.parts().get(dungeon.step);
        inside(level, part.box()).stream().filter(player -> dungeon.contains(player.blockPosition())).forEach(player -> throwOut(player, dungeon));
        part.piece().collapse(level, part.box());
        setDirty();
        if (++dungeon.step == dungeon.parts().size()) {
            dungeon.state = State.RUINS;
        }
    }

    // Eventos

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.level().dimension() == Level.OVERWORLD) {
                for (QuestDungeon dungeon : of(player.serverLevel()).all) {
                    if (dungeon.state.ordinal() >= State.COLLAPSING.ordinal() && dungeon.isBuried(player.blockPosition())) {
                        throwOut(player, dungeon);
                    }
                }
            }
            Spoils.remind(player);
        }
    }

    /** {@code /saque} para todos e {@code /minesla dungeon <nome>} para testes: a dungeon surge a leste de quem usou o comando. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal(COMMAND).executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            if (!Escape.isRunning(player)) {
                Spoils.open(player, Component.translatable("container.minesla.spoils.any"));
            }
            return 1;
        }));
        LiteralArgumentBuilder<CommandSourceStack> themes = literal("dungeon");
        for (DungeonTheme theme : DungeonTheme.values()) {
            if (theme.isQuest()) {
                themes.then(literal(theme.getSerializedName()).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    Quest quest = Guild.dungeon(player, theme.getSerializedName(), player.getBlockX() + 34, player.getBlockZ());
                    Guild.find(player, quest.id()).ifPresent(old -> Guild.abandon(player, old.id()));
                    Journey.change(player, before -> before.with(quest));
                    return 1;
                }));
            }
        }
        event.getDispatcher().register(literal("minesla").requires(source -> source.hasPermission(2)).then(themes));
    }
}
