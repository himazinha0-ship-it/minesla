package dev.minesla.rpg.kingdom.guild;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.people.Lost;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** O que acontece fora da cidade: prepara o lugar da missão quando o jogador chega e conta as vitórias. */
public final class QuestScenes {
    private static final String TAG = "minesla_quest";
    private static final int NEAR = 44;
    private static final int FAR = 130;
    private static final int CLEARING = 9;

    private static final class Scene {
        private final ServerPlayer owner;
        private final String quest;
        private final BlockPos center;
        private final List<Entity> cast = new ArrayList<>();

        private Scene(ServerPlayer owner, String quest, BlockPos center) {
            this.owner = owner;
            this.quest = quest;
            this.center = center;
        }

        private long foes() {
            return cast.stream().filter(entity -> !(entity instanceof Lost) && entity.isAlive()).count();
        }

        private void close() {
            cast.stream().filter(entity -> !entity.isRemoved()).forEach(Entity::discard);
        }
    }

    private static final Map<String, Scene> SCENES = new HashMap<>();
    /** Criatura de missão e a cena dela. */
    private static final Map<UUID, Scene> CAST = new HashMap<>();

    private QuestScenes() {}

    public static void clear() {
        SCENES.clear();
        CAST.clear();
    }

    private static String key(ServerPlayer player, String quest) {
        return player.getUUID() + "/" + quest;
    }

    public static void cancel(ServerPlayer player, Quest quest) {
        Scene scene = SCENES.remove(key(player, quest.id()));
        if (scene != null) {
            end(scene);
        }
    }

    private static void end(Scene scene) {
        scene.cast.forEach(entity -> CAST.remove(entity.getUUID()));
        scene.close();
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 10) {
            return;
        }
        for (Iterator<Scene> each = SCENES.values().iterator(); each.hasNext(); ) {
            Scene scene = each.next();
            boolean gone = scene.owner.isRemoved() || scene.owner.level() != level || Guild.find(scene.owner, scene.quest).isEmpty();
            if (gone || flat(scene.owner, scene.center) > FAR * FAR) {
                end(scene);
                each.remove();
            }
        }
        for (ServerPlayer player : level.players()) {
            for (Quest quest : Journey.get(player).quests()) {
                if (quest.type() == QuestType.DUNGEON) {
                    // Quem cuida dela é QuestDungeons.
                    continue;
                }
                if (quest.limit() != 0 && !quest.isDone() && level.getGameTime() > quest.limit()) {
                    fail(player, quest, "message.minesla.trial_time");
                } else if (quest.type().isStaged() && !quest.isDone() && player.isAlive() && !player.isSpectator()) {
                    approach(level, player, quest);
                }
            }
        }
    }

    private static double flat(Entity entity, BlockPos pos) {
        double x = entity.getX() - pos.getX();
        double z = entity.getZ() - pos.getZ();
        return x * x + z * z;
    }

    private static void fail(ServerPlayer player, Quest quest, String reason) {
        cancel(player, quest);
        Journey.change(player, before -> before.without(quest));
        player.sendSystemMessage(Component.translatable(reason, quest.title()).withStyle(ChatFormatting.RED));
    }

    private static void approach(ServerLevel level, ServerPlayer player, Quest quest) {
        BlockPos spot = new BlockPos(quest.x(), 0, quest.z());
        Scene scene = SCENES.get(key(player, quest.id()));
        if (scene != null) {
            // Quem sumiu sem ser vencido volta quando o jogador voltar.
            if (quest.type() == QuestType.CAMP || quest.type() == QuestType.TRIAL || quest.type() == QuestType.LEGEND) {
                if (scene.foes() == 0) {
                    SCENES.remove(key(player, quest.id()));
                    end(scene);
                }
            }
            return;
        }
        if (flat(player, spot) > NEAR * NEAR || !level.isPositionEntityTicking(spot)) {
            return;
        }
        QuestDef def = QuestDef.get(quest.id());
        if (def == null) {
            return;
        }
        if (!def.foes().isEmpty() && level.getDifficulty() == Difficulty.PEACEFUL) {
            Guild.note(player, Component.translatable("message.minesla.peaceful_quest"));
            return;
        }
        clearing(level, spot);
        BlockPos ground = ground(level, quest.x(), quest.z());
        Scene opened = new Scene(player, quest.id(), ground);
        SCENES.put(key(player, quest.id()), opened);
        RandomSource random = level.getRandom();
        if (quest.type() == QuestType.TREASURE) {
            bury(level, ground);
            return;
        }
        if (quest.type() == QuestType.CAMP && def.foes().stream().anyMatch(foe -> foe.entity().equals(Quest.idOf(ModEntities.BANDIT.get())))) {
            camp(level, ground);
        }
        if (quest.type() == QuestType.RESCUE) {
            Lost lost = ModEntities.LOST.get().create(level);
            lost.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, random.nextFloat() * 360, 0);
            lost.setSkin(quest.giver().split(":")[0] + "_farmer_" + random.nextInt(4));
            cast(level, opened, lost);
        }
        int left = quest.type() == QuestType.RESCUE || quest.type() == QuestType.LEGEND ? Integer.MAX_VALUE : quest.needed() - quest.progress();
        for (QuestDef.Foe foe : def.foes()) {
            if (quest.type() == QuestType.LEGEND && foe.stage() != quest.progress() + 1) {
                continue;
            }
            for (int i = 0; i < foe.count() && left > 0; i++, left--) {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(foe.entity()).orElse(EntityType.ZOMBIE);
                double angle = random.nextDouble() * Math.PI * 2;
                double reach = 4 + random.nextDouble() * 6;
                BlockPos at = ground(level, ground.getX() + (int) (Math.cos(angle) * reach), ground.getZ() + (int) (Math.sin(angle) * reach));
                if (type.create(level) instanceof Mob mob) {
                    mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
                    mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
                    mob.setPersistenceRequired();
                    if (foe.boost() > 1) {
                        strengthen(mob, foe.boost(), Component.translatable("quest.minesla." + quest.id() + ".foe"));
                    }
                    cast(level, opened, mob);
                }
            }
        }
        if (quest.type() == QuestType.TRIAL) {
            Journey.change(player, before -> before.replace(quest, quest.withLimit(level.getGameTime() + def.minutes() * 1200L)));
            player.sendSystemMessage(Component.translatable("message.minesla.trial_start", def.minutes()).withStyle(ChatFormatting.AQUA));
        }
    }

    /** Um inimigo com nome: mais vida, golpes mais fortes e um pouco maior. */
    private static void strengthen(Mob mob, float boost, Component name) {
        raise(mob, Attributes.MAX_HEALTH, boost - 1);
        raise(mob, Attributes.ATTACK_DAMAGE, Math.min(0.6, (boost - 1) * 0.25));
        raise(mob, Attributes.SCALE, Math.min(0.35, (boost - 1) * 0.15));
        mob.setHealth(mob.getMaxHealth());
        mob.setCustomName(name.copy().withStyle(ChatFormatting.GOLD));
        mob.setCustomNameVisible(true);
    }

    private static void raise(Mob mob, Holder<Attribute> attribute, double amount) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.addPermanentModifier(new AttributeModifier(Minesla.id("legend"), amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Marca uma criatura passageira: ela não conta para missão nenhuma, mas também não fica no mundo se o jogo fechar. */
    public static void passing(Entity entity) {
        entity.addTag(TAG);
    }

    private static void cast(ServerLevel level, Scene scene, Entity entity) {
        entity.addTag(TAG);
        scene.cast.add(entity);
        CAST.put(entity.getUUID(), scene);
        level.addFreshEntity(entity);
    }

    private static BlockPos ground(ServerLevel level, int x, int z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    /** Abre uma clareira: só árvores saem, o chão fica como está. */
    private static void clearing(ServerLevel level, BlockPos center) {
        for (BlockPos column : BlockPos.betweenClosed(center.offset(-CLEARING, 0, -CLEARING), center.offset(CLEARING, 0, CLEARING))) {
            if (column.distSqr(center) > CLEARING * CLEARING) {
                continue;
            }
            BlockPos.MutableBlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).below().mutable();
            for (BlockState state = level.getBlockState(pos); state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.isAir()
                    || state.is(Blocks.SNOW); state = level.getBlockState(pos.move(Direction.DOWN))) {
                if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    /** Duas barracas e uma fogueira. Só ocupa espaço vazio. */
    private static void camp(ServerLevel level, BlockPos center) {
        // Se a cena reabrir, a fogueira de antes está logo abaixo.
        if (level.getBlockState(center).is(Blocks.CAMPFIRE) || level.getBlockState(center.below()).is(Blocks.CAMPFIRE)) {
            return;
        }
        level.setBlock(center, Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
        for (Direction side : new Direction[] {Direction.EAST, Direction.WEST}) {
            BlockPos tent = ground(level, center.getX() + side.getStepX() * 5, center.getZ());
            for (int along = -1; along <= 2; along++) {
                for (int wide = -2; wide <= 2; wide++) {
                    int high = 2 - Math.abs(wide);
                    place(level, tent.offset(along * side.getStepX(), high, wide), (wide == 0 ? Blocks.SPRUCE_PLANKS : Blocks.BROWN_WOOL).defaultBlockState());
                }
            }
            place(level, tent.offset(2 * side.getStepX(), 0, 0), Blocks.HAY_BLOCK.defaultBlockState());
        }
        BlockPos chest = ground(level, center.getX(), center.getZ() + 4);
        if (level.getBlockState(chest).canBeReplaced()) {
            level.setBlock(chest, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL);
            RandomizableContainer.setBlockEntityLootTable(level, level.random, chest, BuiltInLootTables.PILLAGER_OUTPOST);
        }
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos).canBeReplaced()) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
        }
    }

    /** Um X vermelho no chão, com o baú logo embaixo. */
    private static void bury(ServerLevel level, BlockPos ground) {
        BlockPos chest = ground.below(2);
        if (level.getBlockState(chest).is(Blocks.BARREL)) {
            return;
        }
        level.setBlock(chest, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL);
        RandomizableContainer.setBlockEntityLootTable(level, level.random, chest, BuiltInLootTables.BURIED_TREASURE);
        for (int i = -2; i <= 2; i++) {
            for (int j : new int[] {i, -i}) {
                BlockPos mark = ground(level, ground.getX() + i, ground.getZ() + j).below();
                level.setBlock(mark, Blocks.RED_TERRACOTTA.defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockState(mark.above()).is(Blocks.SNOW)) {
                    level.removeBlock(mark.above(), false);
                }
            }
        }
    }

    /** O perdido agradece, se já está seguro. */
    public static Component askLost(ServerPlayer player, Lost lost) {
        Scene scene = CAST.get(lost.getUUID());
        if (scene == null || scene.owner != player) {
            return Component.translatable("talk.minesla.lost.waiting");
        }
        if (scene.foes() > 0) {
            return Component.translatable("talk.minesla.lost.danger");
        }
        Optional<Quest> quest = Guild.find(player, scene.quest);
        quest.filter(open -> !open.isDone()).ifPresent(open -> {
            Guild.advance(player, open, 1);
            lost.goHome();
        });
        return Component.translatable("talk.minesla.lost.saved");
    }

    /** O rastro leva a outro lugar, sempre mais longe da cidade. */
    private static void nextStage(ServerPlayer player, Quest quest) {
        cancel(player, quest);
        Guild.advance(player, quest, 1);
        ServerLevel level = player.server.overworld();
        Guild.find(player, quest.id()).filter(moved -> !moved.isDone()).ifPresent(moved -> KingdomMap.sites(level).stream()
                .filter(site -> moved.place().equals(site.key())).findFirst().ifPresent(site -> {
                    BlockPos next = KingdomMap.of(level).wild(level, site, site.size() / 2 + 300 + 220 * moved.progress(), player.getRandom());
                    Journey.change(player, before -> before.replace(moved, moved.at(next.getX(), next.getZ())));
                }));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        Scene scene = CAST.remove(victim.getUUID());
        if (scene != null) {
            scene.cast.remove(victim);
            Guild.find(scene.owner, scene.quest).filter(quest -> quest.type() == QuestType.CAMP || quest.type() == QuestType.TRIAL)
                    .ifPresent(quest -> Guild.advance(scene.owner, quest, 1));
            Guild.find(scene.owner, scene.quest).filter(quest -> quest.type() == QuestType.LEGEND && scene.foes() == 0)
                    .ifPresent(quest -> nextStage(scene.owner, quest));
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            for (Quest quest : Journey.get(player).quests()) {
                QuestDef def = QuestDef.get(quest.id());
                if (def != null && quest.type() == QuestType.HUNT && !quest.isDone() && def.matches(victim.getType())) {
                    if (def.rule().isPresent() && !def.rule().get().isMet(player, victim, def.minutes())) {
                        player.sendSystemMessage(Component.translatable("message.minesla.challenge_failed", quest.title()).withStyle(ChatFormatting.RED));
                        continue;
                    }
                    Guild.advance(player, quest, 1);
                }
            }
        }
        if (victim instanceof ServerPlayer player) {
            Journey.get(player).quests().stream().filter(quest -> quest.isTrial() && quest.limit() != 0 && !quest.isDone()).findFirst()
                    .ifPresent(quest -> fail(player, quest, "message.minesla.trial_death"));
        }
    }

    /** Teste de rank é sozinho: os adversários só sentem os golpes de quem está sendo testado. */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        Scene scene = CAST.isEmpty() ? null : CAST.get(event.getEntity().getUUID());
        if (scene != null && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != scene.owner
                && Guild.find(scene.owner, scene.quest).filter(Quest::isTrial).isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getLevel().getBlockState(event.getPos()).is(Blocks.BARREL)) {
            for (Quest quest : Journey.get(player).quests()) {
                Scene scene = SCENES.get(key(player, quest.id()));
                if (quest.type() == QuestType.TREASURE && !quest.isDone() && scene != null && event.getPos().distManhattan(scene.center) <= 4) {
                    Guild.advance(player, quest, 1);
                }
            }
        }
    }

    /** Se o jogo fechou no meio de uma missão, as criaturas dela não ficam para trás. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && !event.getLevel().isClientSide() && event.getEntity().getTags().contains(TAG)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SCENES.entrySet().removeIf(entry -> {
            boolean mine = entry.getValue().owner == event.getEntity();
            if (mine) {
                end(entry.getValue());
            }
            return mine;
        });
    }
}
