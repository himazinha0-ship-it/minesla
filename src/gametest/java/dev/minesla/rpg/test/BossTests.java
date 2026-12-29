package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.CombatTests.castTicks;
import static dev.minesla.rpg.test.CombatTests.reset;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.CombatTests.zombie;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.boss.BossMoves;
import dev.minesla.rpg.boss.Move;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.WeaponSkill;
import dev.minesla.rpg.dungeon.AltarBlockEntity;
import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.registry.ModBlocks;
import dev.minesla.rpg.registry.ModEffects;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class BossTests {
    private static final String PLATFORM = "platform";
    private static final int FLOOR = 22;
    /** Golpes que sempre alcançam quem fica parado. O giro da Serpente ("coil") pode passar em volta dele. */
    private static final Set<String> MELEE = Set.of("slash", "slash_back", "thrust", "bite", "combo", "flurry", "stomp");

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Minesla.id(name)).orElseThrow(() -> new IllegalStateException(name));
    }

    static void floor(GameTestHelper helper, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(2 - radius, 0, 2 - radius, 2 + radius, 0, 2 + radius)) {
            // O jogo cerca cada teste com barreiras invisíveis, que parariam os disparos.
            for (int up = 1; up <= 9; up++) {
                helper.setBlock(pos.above(up), Blocks.AIR);
            }
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    private static final Map<GameTestHelper, TreeMap<Long, List<Runnable>>> AGENDA = new WeakHashMap<>();

    /** Como {@code runAfterDelay}, que quebra quando muita coisa é agendada de dentro de outro agendamento. */
    static void later(GameTestHelper helper, int ticks, Runnable action) {
        TreeMap<Long, List<Runnable>> agenda = AGENDA.get(helper);
        if (agenda == null) {
            agenda = new TreeMap<>();
            AGENDA.put(helper, agenda);
            TreeMap<Long, List<Runnable>> ours = agenda;
            helper.onEachTick(() -> {
                List<Runnable> now = ours.remove(helper.getTick());
                if (now != null) {
                    now.forEach(Runnable::run);
                }
            });
        }
        agenda.computeIfAbsent(helper.getTick() + ticks, tick -> new ArrayList<>()).add(action);
    }

    /** O servidor de testes não espera o terreno em volta: fora dele os bosses ficariam parados. */
    static void whenTicking(GameTestHelper helper, Runnable test) {
        ServerLevel level = helper.getLevel();
        ChunkPos center = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        ChunkPos.rangeClosed(center, 3).forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        if (ChunkPos.rangeClosed(center, 2).allMatch(chunk -> level.isPositionEntityTicking(chunk.getMiddleBlockPosition(0)))) {
            test.run();
        } else {
            later(helper, 1, () -> whenTicking(helper, test));
        }
    }

    private static BossEntity boss(GameTestHelper helper, BossKind kind, Vec3 at) {
        BossEntity boss = ModEntities.BOSSES.get(kind).get().create(helper.getLevel());
        Vec3 spot = helper.absoluteVec(at);
        boss.moveTo(spot.x, spot.y, spot.z, 180, 0);
        helper.getLevel().addFreshEntity(boss);
        return boss;
    }

    @GameTest(template = PLATFORM, batch = "chefe1", timeoutTicks = 6000)
    public static void tombKingMoves(GameTestHelper helper) {
        everyMove(helper, BossKind.TOMB_KING);
    }

    @GameTest(template = PLATFORM, batch = "chefe2", timeoutTicks = 6000)
    public static void archmageMoves(GameTestHelper helper) {
        everyMove(helper, BossKind.CORRUPTED_ARCHMAGE);
    }

    @GameTest(template = PLATFORM, batch = "chefe3", timeoutTicks = 6000)
    public static void colossusMoves(GameTestHelper helper) {
        everyMove(helper, BossKind.MAGMA_COLOSSUS);
    }

    @GameTest(template = PLATFORM, batch = "chefe4", timeoutTicks = 6000)
    public static void priestessMoves(GameTestHelper helper) {
        everyMove(helper, BossKind.ASH_PRIESTESS);
    }

    @GameTest(template = PLATFORM, batch = "chefe5", timeoutTicks = 6000)
    public static void guardianMoves(GameTestHelper helper) {
        everyMove(helper, BossKind.VOID_GUARDIAN);
    }

    @GameTest(template = PLATFORM, batch = "chefe6", timeoutTicks = 6000)
    public static void serpentMoves(GameTestHelper helper) {
        everyMove(helper, BossKind.ASTRAL_SERPENT);
    }

    @GameTest(template = PLATFORM, batch = "parry1", timeoutTicks = 6000)
    public static void tombKingCanBeParried(GameTestHelper helper) {
        everyParry(helper, BossKind.TOMB_KING);
    }

    @GameTest(template = PLATFORM, batch = "parry2", timeoutTicks = 6000)
    public static void archmageCanBeParried(GameTestHelper helper) {
        everyParry(helper, BossKind.CORRUPTED_ARCHMAGE);
    }

    @GameTest(template = PLATFORM, batch = "parry3", timeoutTicks = 6000)
    public static void colossusCanBeParried(GameTestHelper helper) {
        everyParry(helper, BossKind.MAGMA_COLOSSUS);
    }

    @GameTest(template = PLATFORM, batch = "parry4", timeoutTicks = 6000)
    public static void priestessCanBeParried(GameTestHelper helper) {
        everyParry(helper, BossKind.ASH_PRIESTESS);
    }

    @GameTest(template = PLATFORM, batch = "parry5", timeoutTicks = 6000)
    public static void guardianCanBeParried(GameTestHelper helper) {
        everyParry(helper, BossKind.VOID_GUARDIAN);
    }

    @GameTest(template = PLATFORM, batch = "parry6", timeoutTicks = 6000)
    public static void serpentCanBeParried(GameTestHelper helper) {
        everyParry(helper, BossKind.ASTRAL_SERPENT);
    }

    /** Um parry interrompe o golpe no meio do próprio tick dele. O boss precisa continuar a luta, também depois de salvo. */
    static void everyParry(GameTestHelper helper, BossKind kind) {
        floor(helper, FLOOR);
        whenTicking(helper, () -> withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            player.getAbilities().instabuild = true;
            nextParry(helper, player, kind, 0);
        }));
    }

    private static void nextParry(GameTestHelper helper, ServerPlayer player, BossKind kind, int index) {
        List<Move> moves = BossMoves.of(kind);
        if (index == moves.size()) {
            finish(helper, player);
            return;
        }
        Move move = moves.get(index);
        reset(helper, player);
        double distance = Math.clamp(move.min() + 2.5, 0, 18) + kind.width() / 2;
        BossEntity boss = boss(helper, kind, new Vec3(2.5, kind == BossKind.ASTRAL_SERPENT ? 5 : 1, 1.5 + distance));
        CompoundTag[] stunned = {null};
        int begin = BossEntity.INTRO_TICKS + 2;
        int end = begin + move.length() + 60;
        for (int tick = begin; tick < end; tick++) {
            boolean first = tick == begin;
            later(helper, tick, () -> {
                if (first) {
                    boss.begin(move);
                }
                if (stunned[0] == null && boss.hasEffect(ModEffects.STUNNED)) {
                    stunned[0] = new CompoundTag();
                    boss.save(stunned[0]);
                }
                reset(helper, player);
                Vec3 way = boss.position().subtract(player.position());
                player.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
                player.setHealth(player.getMaxHealth());
                player.invulnerableTime = 0;
                player.tickCount += 100;
                CombatService.parry(player);
            });
        }
        later(helper, end, () -> {
            String name = kind + " " + move.animation();
            helper.assertTrue(boss.isAlive(), name + ": o boss sumiu depois do parry");
            helper.assertTrue(stunned[0] != null || !MELEE.contains(move.animation()), name + ": o parry nao atordoou");
            helper.getLevel().getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(40), BossMoves::isMinion).forEach(Mob::discard);
            boss.discard();
            later(helper, 5, () -> {
                BossEntity loaded = stunned[0] == null ? null
                        : (BossEntity) EntityType.create(stunned[0], helper.getLevel()).orElseThrow();
                if (loaded != null) {
                    helper.assertTrue(helper.getLevel().addFreshEntity(loaded), name + ": o boss salvo nao voltou");
                }
                later(helper, loaded == null ? 1 : 60, () -> {
                    if (loaded != null) {
                        helper.assertTrue(loaded.isAlive(), name + ": o boss salvo sumiu");
                        loaded.discard();
                    }
                    later(helper, 5, () -> nextParry(helper, player, kind, index + 1));
                });
            });
        });
    }

    /** Cada golpe precisa funcionar e ferir quem ficou parado, ou ter o efeito próprio dele. */
    static void everyMove(GameTestHelper helper, BossKind kind) {
        floor(helper, FLOOR);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            // Vida de sobra: aqui só interessa saber se cada golpe acerta.
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            nextMove(helper, player, kind, 0);
        }));
    }

    private static void nextMove(GameTestHelper helper, ServerPlayer player, BossKind kind, int index) {
        List<Move> moves = BossMoves.of(kind);
        if (index == moves.size()) {
            finish(helper, player);
            return;
        }
        Move move = moves.get(index);
        reset(helper, player);
        double distance = Math.clamp(move.min() + 2.5, 0, 18) + kind.width() / 2;
        BossEntity boss = boss(helper, kind, new Vec3(2.5, kind == BossKind.ASTRAL_SERPENT ? 5 : 1, 1.5 + distance));
        float[] hurt = {0};
        Vec3 start = boss.position();
        int begin = BossEntity.INTRO_TICKS + 2;
        int end = begin + move.length() + 75;
        for (int tick = begin; tick < end; tick++) {
            boolean first = tick == begin;
            later(helper, tick, () -> {
                if (first) {
                    boss.begin(move);
                }
                hurt[0] += player.getMaxHealth() - player.getHealth();
                player.setHealth(player.getMaxHealth());
                player.invulnerableTime = 0;
                player.clearFire();
                reset(helper, player);
            });
        }
        later(helper, end, () -> {
            String name = kind + " " + move.animation();
            helper.assertTrue(boss.isAlive(), name + ": o boss sumiu");
            boolean summons = kind != BossKind.CORRUPTED_ARCHMAGE && kind != BossKind.ASTRAL_SERPENT && move.animation().equals("roar");
            boolean escapes = kind == BossKind.CORRUPTED_ARCHMAGE && move.animation().equals("roar");
            List<Mob> minions = helper.getLevel().getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(40), BossMoves::isMinion);
            if (summons) {
                helper.assertTrue(!minions.isEmpty(), name + " nao chamou ninguem");
            } else if (escapes) {
                helper.assertTrue(boss.position().distanceTo(start) > 2, name + " nao saiu do lugar");
            } else {
                helper.assertTrue(hurt[0] > 0, name + " nao feriu o jogador");
            }
            minions.forEach(Mob::discard);
            boss.discard();
            later(helper, 5, () -> nextMove(helper, player, kind, index + 1));
        });
    }

    @GameTest(template = PLATFORM, batch = "chefe7")
    public static void bossScalesWithThePlayer(GameTestHelper helper) {
        floor(helper, 6);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            BossEntity boss = boss(helper, BossKind.MAGMA_COLOSSUS, new Vec3(2.5, 1, 5));
            BossEntity archmage = boss(helper, BossKind.CORRUPTED_ARCHMAGE, new Vec3(0.5, 1, 5));
            boss.hurt(boss.damageSources().playerAttack(player), 10);
            near(helper, boss.getHealth(), boss.getMaxHealth(), "vida durante a entrada");
            later(helper, BossEntity.INTRO_TICKS + 2, () -> {
                float weak = damage(boss, player, 10);
                StatService.set(player, StatService.get(player).withLevel(300));
                float strong = damage(boss, player, 10);
                near(helper, weak, strong, "o nivel do jogador nao muda o dano que o boss recebe");
                // A armadura comum do boss tira um pouco; fora ela, só o Arquimago segura alguma coisa.
                helper.assertTrue(strong > 9 && strong <= 10, "o boss segurou dano demais: " + strong);
                near(helper, damage(archmage, player, 100) / damage(boss, player, 100), 0.8, "o Arquimago segura 20%");
                archmage.discard();
                boss.setHealth(boss.getMaxHealth() * 0.4F);
                later(helper, 2, () -> {
                    near(helper, boss.phase(), 2, "estagio com menos da metade da vida");
                    boss.discard();
                    finish(helper, player);
                });
            });
        }));
    }

    /** O jogo cortaria a vida máxima em 1.024. */
    @GameTest(template = PLATFORM)
    public static void bossesKeepAllTheirHealth(GameTestHelper helper) {
        BossEntity boss = ModEntities.BOSSES.get(BossKind.VOID_GUARDIAN).get().create(helper.getLevel());
        near(helper, boss.getMaxHealth(), 2280, "vida do Guardiao");
        near(helper, boss.getHealth(), 2280, "vida ao nascer");
        helper.succeed();
    }

    private static float damage(BossEntity boss, ServerPlayer player, float amount) {
        boss.setHealth(boss.getMaxHealth());
        boss.invulnerableTime = 0;
        boss.hurt(boss.damageSources().playerAttack(player), amount);
        return boss.getMaxHealth() - boss.getHealth();
    }

    @GameTest(template = PLATFORM, batch = "chefe8", timeoutTicks = 600)
    public static void altarRunsTheFight(GameTestHelper helper) {
        floor(helper, 12);
        ServerLevel level = helper.getLevel();
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            BlockPos center = helper.absolutePos(new BlockPos(2, 0, 2));
            level.setBlockAndUpdate(center, ModBlocks.ALTAR.get().defaultBlockState());
            AltarBlockEntity altar = (AltarBlockEntity) level.getBlockEntity(center);
            altar.configure(BossKind.TOMB_KING, 7, 8);
            BlockPos gap = center.offset(8, 3, 0);
            BlockPos inside = center.offset(5, 1, 5);
            later(helper, 70, () -> {
                helper.assertTrue(altar.isFighting(), "a luta nao comecou");
                helper.assertTrue(level.getBlockState(gap).is(ModBlocks.ARENA_BARRIER.get()), "a sala nao fechou");
                helper.assertTrue(Arenas.isProtected(level, inside), "a sala nao esta protegida");
                level.setBlockAndUpdate(inside, Blocks.DIRT.defaultBlockState());
                player.gameMode.destroyBlock(inside);
                helper.assertTrue(level.getBlockState(inside).is(Blocks.DIRT), "deu para quebrar a sala");
                BossEntity first = level.getEntitiesOfClass(BossEntity.class, altar.arena()).getFirst();
                // Ninguém na sala: a luta recomeça do zero.
                Vec3 home = player.position();
                player.moveTo(home.add(40, 0, 0));
                later(helper, 70, () -> {
                    helper.assertTrue(first.isRemoved() && !altar.isFighting(), "a luta nao foi desfeita");
                    helper.assertTrue(level.getBlockState(gap).isAir(), "a sala nao reabriu");
                    player.moveTo(home);
                    later(helper, 70, () -> win(helper, player, altar, gap, inside));
                });
            });
        }));
    }

    private static void win(GameTestHelper helper, ServerPlayer player, AltarBlockEntity altar, BlockPos gap, BlockPos inside) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(altar.isFighting(), "a segunda luta nao comecou");
        BossEntity boss = level.getEntitiesOfClass(BossEntity.class, altar.arena()).getFirst();
        boss.kill();
        helper.assertTrue(altar.isDefeated(), "o altar nao soube da vitoria");
        helper.assertTrue(level.getBlockState(gap).isAir() && !Arenas.isProtected(level, inside), "a sala nao foi liberada");
        helper.assertTrue(altar.rekindle() && !altar.isDefeated(), "o altar nao reacendeu");
        level.removeBlock(altar.getBlockPos(), false);
        level.getEntitiesOfClass(ItemEntity.class, altar.arena().inflate(4)).forEach(ItemEntity::discard);
        boss.discard();
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void bossesDropTheirWeapons(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BossKind kind : BossKind.values()) {
            BossEntity boss = ModEntities.BOSSES.get(kind).get().create(level);
            LootTable table = level.getServer().reloadableRegistries().getLootTable(boss.getLootTable());
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, boss)
                    .withParameter(LootContextParams.ORIGIN, boss.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, boss.damageSources().generic()).create(LootContextParamSets.ENTITY);
            Set<String> found = new TreeSet<>();
            for (int i = 0; i < 60; i++) {
                List<ItemStack> weapons = table.getRandomItems(params).stream().filter(stack -> WeaponSkill.of(stack) != null).toList();
                helper.assertTrue(weapons.size() == 1 || weapons.size() == 2, kind + " soltou " + weapons);
                weapons.forEach(stack -> found.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()));
            }
            for (boolean main : new boolean[] {true, false}) {
                ItemStack held = kind.weapon(main);
                helper.assertTrue(held.isEmpty() || found.contains(BuiltInRegistries.ITEM.getKey(held.getItem()).getPath()),
                        kind + " nao solta o que segura: " + held + ", so " + found);
            }
            boss.discard();
        }
        helper.succeed();
    }

    /** Cada arma de boss tem uma habilidade só dela, que funciona. */
    @GameTest(template = PLATFORM, batch = "chefe9", timeoutTicks = 6000)
    public static void bossWeaponSkillsWork(GameTestHelper helper) {
        String[] weapons = {"kings_ruin", "archmage_eye", "arcane_blade", "forge_heart", "ash_reaper", "ritual_dagger",
                "horizon_spear", "void_fragment", "astral_fang", "wreck_anchor"};
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAbilities().instabuild = true;
            nextWeapon(helper, player, weapons, 0);
        }));
    }

    private static void nextWeapon(GameTestHelper helper, ServerPlayer player, String[] weapons, int index) {
        if (index == weapons.length) {
            finish(helper, player);
            return;
        }
        floor(helper, 10);
        reset(helper, player);
        player.tickCount += 100;
        CombatTests.equip(player, InteractionHand.MAIN_HAND, item(weapons[index]));
        WeaponSkill skill = WeaponSkill.of(player.getMainHandItem());
        helper.assertTrue(skill != null && skill.ordinal() >= WeaponSkill.KINGS_RUIN.ordinal(), weapons[index] + " sem habilidade propria");
        Zombie zombie = zombie(helper, 5);
        player.setXRot(8);
        Vec3 start = player.position();
        CombatService.useSkill(player);
        castTicks(player, 40);
        boolean paid = player.getHealth() < player.getMaxHealth();
        later(helper, 50, () -> {
            if (skill == WeaponSkill.RITUAL) {
                helper.assertTrue(player.hasEffect(ModEffects.BLOOD_PACT) && paid, "o pacto nao foi feito");
            } else {
                helper.assertTrue(zombie.getHealth() < 200, skill + " nao feriu o alvo");
            }
            helper.assertTrue(skill != WeaponSkill.HORIZON || player.position().distanceTo(start) > 1, "a lanca nao levou o jogador");
            helper.assertTrue(skill != WeaponSkill.ASTRAL_FANGS || zombie.hasEffect(ModEffects.STARLIGHT), "sem veneno estelar");
            zombie.discard();
            later(helper, 60, () -> nextWeapon(helper, player, weapons, index + 1));
        });
    }

    /** Todas as estruturas existem, geram uma planta completa e sobrevivem a salvar e carregar. */
    @GameTest(template = PLATFORM)
    public static void structuresCanBePlanned(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        for (DungeonTheme theme : DungeonTheme.values()) {
            if (theme.isQuest()) {
                // Não nascem com o mundo: QuestDungeonTests cuida delas.
                continue;
            }
            String name = theme.getSerializedName();
            Structure structure = registry.get(Minesla.id(name));
            helper.assertTrue(structure instanceof DungeonStructure, "sem estrutura: " + name);
            helper.assertTrue(sets.containsKey(Minesla.id(name)), "nunca aparece no mundo: " + name);
            helper.assertTrue(structure.biomes().size() > 0, "sem bioma: " + name);
            boolean dungeon = theme.ordinal() < 6;
            for (int i = 0; i < 5; i++) {
                StructureStart start = structure.generate(level.registryAccess(), level.getChunkSource().getGenerator(),
                        level.getChunkSource().getGenerator().getBiomeSource(), level.getChunkSource().randomState(),
                        level.getStructureManager(), i, new ChunkPos(100 + i * 20, 100), 0, level, biome -> true);
                if (!start.isValid()) {
                    // O mundo de testes é quase vazio: sem chão não há estrutura.
                    continue;
                }
                helper.assertTrue(start.getPieces().size() >= (dungeon ? 5 : 1), name + " saiu com " + start.getPieces().size() + " pecas");
                CompoundTag saved = start.createTag(StructurePieceSerializationContext.fromLevel(level), start.getChunkPos());
                StructureStart loaded = StructureStart.loadStaticStart(StructurePieceSerializationContext.fromLevel(level), saved, i);
                near(helper, loaded.getPieces().size(), start.getPieces().size(), name + " depois de carregar");
            }
        }
        helper.succeed();
    }
}
