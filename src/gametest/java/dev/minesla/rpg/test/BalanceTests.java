package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.Artifact;
import dev.minesla.rpg.artifact.ArtifactQuality;
import dev.minesla.rpg.artifact.ArtifactSet;
import dev.minesla.rpg.artifact.ArtifactSlot;
import dev.minesla.rpg.artifact.ArtifactStat;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.gear.ArmorSet;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.finale.VoidDragon;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Adventurer;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.adventure.Fighter;
import dev.minesla.rpg.kingdom.adventure.Hero;
import dev.minesla.rpg.kingdom.adventure.Outlaw;
import dev.minesla.rpg.kingdom.fame.Fame;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Lutas de verdade, golpe a golpe, para medir o equilíbrio: o jogador bate sempre que a arma recarrega e nunca desvia, e quem ele enfrenta
 * usa a própria IA. As linhas {@code [balanco]} da saída trazem os números; os limites aqui só pegam mudanças grandes.
 */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class BalanceTests {
    private static final String PLATFORM = "platform";
    private static final int LONGEST = 20 * 240;

    /** Alguém montado para lutar: nível, pontos, rank, armadura e arma. */
    private record Build(String name, int level, Map<Stat, Integer> points, GuildRank rank, String set, String weapon, boolean artifacts,
            boolean enchants) {
        Build(String name, int level, Map<Stat, Integer> points, GuildRank rank, String set, String weapon) {
            this(name, level, points, rank, set, weapon, false, false);
        }

        /** Os mesmos pontos e a mesma armadura, com cinco lendários bons no nível 15. */
        Build withArtifacts() {
            return new Build(name + " com artefatos", level, points, rank, set, weapon, true, enchants);
        }

        /** Com os encantamentos do mod no nível máximo: os de dano na arma ou no cajado, e os de vida e mana na armadura. */
        Build withEnchants() {
            return new Build(name + " e encantamentos", level, points, rank, set, weapon, artifacts, true);
        }

        ServerPlayer ready(GameTestHelper helper) {
            ServerPlayer player = player(helper);
            StatService.set(player, StatService.get(player).withLevel(level).spend(points));
            Journey.change(player, journey -> journey.withRank(rank));
            if (level == 300) {
                Reputation.add(player, Country.NEVARIA, Fame.HIGHEST);
                Reputation.earn(player, Title.DUNGEON_LORD);
                Reputation.wear(player, "nevaria_lord", true);
                Reputation.wear(player, "dungeon_lord", true);
            }
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
            for (int i = 0; i < 4; i++) {
                player.setItemSlot(slots[i], new ItemStack(item(set + "_" + pieces[i])));
            }
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item(weapon)));
            if (enchants) {
                List<Enchant> held = player.getMainHandItem().getItem() instanceof StaffItem
                        ? List.of(Enchant.ARCANE_POWER, Enchant.THRIFT, Enchant.QUICK_CAST, Enchant.ECHO, Enchant.SIPHON, Enchant.AMPLITUDE)
                        : List.of(Enchant.BLEEDING, Enchant.EXECUTIONER, Enchant.FIRST_STRIKE, Enchant.BOSS_HUNTER, Enchant.LIFE_STEAL, Enchant.FURY,
                                Enchant.ARMOR_BREAKER, Enchant.METEOR);
                held.forEach(enchant -> enchant(player, EquipmentSlot.MAINHAND, enchant));
                for (EquipmentSlot slot : slots) {
                    List.of(Enchant.VITALITY, Enchant.RESERVOIR, Enchant.ARCANE_RESISTANCE).forEach(enchant -> enchant(player, slot, enchant));
                }
            }
            for (int i = 0; i < 70; i++) {
                player.tick();
                player.doTick();
            }
            ArmorSet.update(player);
            if (artifacts) {
                Artifacts.wear(player, goodArtifacts(points.containsKey(Stat.MAGIC)));
            }
            player.getAttribute(ModAttributes.CRIT_CHANCE).setBaseValue(0.05);
            player.setHealth(player.getMaxHealth());
            return player;
        }
    }

    private static void enchant(ServerPlayer player, EquipmentSlot slot, Enchant enchant) {
        player.getItemBySlot(slot).enchant(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchant.key()), enchant.maxLevel);
    }

    /** Sorte boa, mas não perfeita: três substatus úteis por peça, valores no meio da faixa e os cinco passos espalhados. */
    private static List<ItemStack> goodArtifacts(boolean magic) {
        ArtifactStat power = magic ? ArtifactStat.SPELL_PERCENT : ArtifactStat.DAMAGE_PERCENT;
        ArtifactSet set = magic ? ArtifactSet.ORACLE : ArtifactSet.DUSK;
        List<ItemStack> worn = new java.util.ArrayList<>();
        for (ArtifactSlot slot : ArtifactSlot.values()) {
            List<ArtifactStat> mains = slot.mains(set);
            ArtifactStat main = mains.contains(ArtifactStat.CRIT_CHANCE) ? ArtifactStat.CRIT_CHANCE : mains.contains(power) ? power
                    : mains.contains(ArtifactStat.HEALTH_PERCENT) ? ArtifactStat.HEALTH_PERCENT : mains.getFirst();
            List<Artifact.Sub> subs = new java.util.ArrayList<>();
            for (ArtifactStat stat : List.of(ArtifactStat.CRIT_CHANCE, ArtifactStat.CRIT_DAMAGE, power, ArtifactStat.HEARTS, ArtifactStat.ENERGY)) {
                if (stat != main) {
                    subs.add(new Artifact.Sub(stat, stat.middle(), 1));
                }
            }
            worn.add(Artifacts.create(slot == ArtifactSlot.BRACELET ? ArtifactSet.EMBER : set, slot,
                    new Artifact(ArtifactQuality.LEGENDARY, main, 0.94, subs, 15, 0)));
        }
        return worn;
    }

    private static final Build EARLY = new Build("nivel 40", 40, Map.of(Stat.STRENGTH, 40, Stat.VITALITY, 20, Stat.DEFENSE, 18), GuildRank.E,
            "mithril_war", "mithril_sword");
    private static final Build MIDDLE = new Build("nivel 100", 100, Map.of(Stat.STRENGTH, 90, Stat.VITALITY, 60, Stat.DEFENSE, 48), GuildRank.C,
            "sangrite_war", "sangrite_sword");
    private static final Build LATE = new Build("nivel 180", 180, Map.of(Stat.STRENGTH, 140, Stat.VITALITY, 110, Stat.DEFENSE, 108), GuildRank.B,
            "astralite_war", "astralite_sword");
    private static final Map<Stat, Integer> MAXED = Map.of(Stat.STRENGTH, 150, Stat.DEXTERITY, 150, Stat.VITALITY, 150, Stat.DEFENSE, 148);
    private static final Build TOP = new Build("nivel 300", 300, MAXED, GuildRank.S, "voidite_war", "void_fragment");
    private static final Build TOP_CRAFTED = new Build("nivel 300, espada feita", 300, MAXED, GuildRank.S, "voidite_war", "voidite_sword");
    private static final Build TOP_TANK = new Build("nivel 300, conjunto de Astralita", 300, MAXED, GuildRank.S, "astralite_war", "void_fragment");
    private static final Build TOP_MAGE = new Build("nivel 300, mago", 300, Map.of(Stat.MAGIC, 150, Stat.DEXTERITY, 148, Stat.VITALITY, 150, Stat.DEFENSE, 150),
            GuildRank.S, "voidite_arcane", "archmage_eye");
    private static final Build GLASS = new Build("nivel 300, sem Defesa", 300, Map.of(Stat.STRENGTH, 150, Stat.DEXTERITY, 150, Stat.VITALITY, 150),
            GuildRank.S, "voidite_war", "void_fragment");

    private record Result(int hits, int ticks, double taken, double health, float left) {}

    private static net.minecraft.world.item.Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Minesla.id(name)).orElseThrow(() -> new IllegalStateException(name));
    }

    private static void report(String fight, Build build, Result result) {
        double seconds = result.ticks / 20.0;
        System.out.printf(Locale.ROOT, "[balanco] %s | %s | %d golpes | %.1f s | dano recebido/s %.1f | vida %.0f | aguenta parado %.0f s | sobrou %.0f%%%n", fight,
                build.name, result.hits, seconds, result.taken / seconds, result.health, result.taken == 0 ? 9999 : result.health / result.taken * seconds, result.left * 100);
    }

    /** Uma luta depois da outra, para uma não atrapalhar a outra. */
    private static void inOrder(GameTestHelper helper, Deque<Consumer<Runnable>> fights) {
        Consumer<Runnable> next = fights.poll();
        if (next == null) {
            helper.succeed();
        } else {
            next.accept(() -> BossTests.later(helper, 3, () -> inOrder(helper, fights)));
        }
    }

    private static void leave(ServerPlayer player) {
        player.getServer().getPlayerList().remove(player);
    }

    /** Fica colado no alvo, de frente, e bate sempre que a arma recarrega; com um cajado, solta a magia mais forte que puder pagar. */
    private static void fight(GameTestHelper helper, ServerPlayer player, LivingEntity foe, Consumer<Result> done) {
        int[] hits = {0};
        double[] taken = {0};
        float[] before = {foe.getHealth()};
        int start = (int) helper.getTick();
        Runnable[] turn = {null};
        turn[0] = () -> {
            int ticks = (int) helper.getTick() - start;
            if (!foe.isAlive() || ticks >= LONGEST || foe instanceof Adventurer && foe.getHealth() < foe.getMaxHealth() * 0.2F) {
                done.accept(new Result(hits[0], ticks, taken[0], player.getMaxHealth(), Math.max(0, foe.getHealth() / foe.getMaxHealth())));
                return;
            }
            taken[0] += player.getMaxHealth() - player.getHealth();
            player.setHealth(player.getMaxHealth());
            player.clearFire();
            player.removeAllEffects();
            stay(player, foe);
            player.tick();
            player.doTick();
            if (foe instanceof ServerPlayer rival) {
                rival.tick();
                rival.doTick();
            }
            if (player.getMainHandItem().getItem() instanceof StaffItem staff) {
                conjure(player, staff);
            } else if (player.getAttackStrengthScale(0.5F) >= 1) {
                player.attack(foe.isMultipartEntity() ? nearest(player, foe) : foe);
            }
            if (foe.getHealth() < before[0]) {
                hits[0]++;
            }
            before[0] = foe.getHealth();
            BossTests.later(helper, 1, turn[0]);
        };
        turn[0].run();
    }

    private static net.minecraft.world.entity.Entity nearest(ServerPlayer player, LivingEntity foe) {
        PartEntity<?>[] parts = foe.getParts();
        net.minecraft.world.entity.Entity best = foe;
        for (PartEntity<?> part : parts == null ? new PartEntity<?>[0] : parts) {
            if (part.distanceToSqr(player) < best.distanceToSqr(player)) {
                best = part;
            }
        }
        return best;
    }

    private static void stay(ServerPlayer player, LivingEntity foe) {
        Vec3 way = player.position().subtract(foe.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? new Vec3(0, 0, -1) : way.normalize();
        Vec3 spot = foe.position().add(way.scale(foe.getBbWidth() / 2 + 1.5));
        float yaw = (float) Math.toDegrees(Math.atan2(-way.z, -way.x)) - 90;
        player.moveTo(spot.x, foe.getY(), spot.z, yaw, 10);
        player.setYHeadRot(yaw);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void conjure(ServerPlayer player, StaffItem staff) {
        for (Spell spell : List.of(Spell.BLACK_HOLE, Spell.RIFT, Spell.LIFE_DRAIN, Spell.VOID_ORB)) {
            if (MagicService.canCast(player, spell)) {
                MagicService.cast(player, spell, staffPower());
                return;
            }
        }
    }

    /** O poder do Olho do Arquimago. */
    private static float staffPower() {
        return ((StaffItem) item("archmage_eye")).power();
    }

    private static Consumer<Runnable> boss(GameTestHelper helper, BossKind kind, Build build, Consumer<Result> check) {
        return next -> {
            ServerPlayer player = build.ready(helper);
            BossEntity boss = ModEntities.BOSSES.get(kind).get().create(helper.getLevel());
            boss.moveTo(helper.absoluteVec(new Vec3(2.5, kind == BossKind.ASTRAL_SERPENT ? 4 : 1, 6.5)));
            player.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
            helper.getLevel().addFreshEntity(boss);
            BossTests.later(helper, BossEntity.INTRO_TICKS + 2, () -> fight(helper, player, boss, result -> {
                report(kind.name(), build, result);
                helper.getLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(60)).forEach(Mob::discard);
                leave(player);
                check.accept(result);
                next.run();
            }));
        };
    }

    /**
     * O limite de cima é largo: com Defesa no máximo, o resultado depende de quantos golpes o boss sorteia.
     * Só apanha por 40 segundos: no nível máximo as lutas acabam cedo demais para medir o que o boss causa.
     */
    private static Consumer<Runnable> punished(GameTestHelper helper, BossKind kind, Build build, Consumer<Double> check) {
        return next -> {
            ServerPlayer player = build.ready(helper);
            BossEntity boss = ModEntities.BOSSES.get(kind).get().create(helper.getLevel());
            boss.moveTo(helper.absoluteVec(new Vec3(2.5, kind == BossKind.ASTRAL_SERPENT ? 4 : 1, 6.5)));
            helper.getLevel().addFreshEntity(boss);
            double[] taken = {0, 0, 0};
            for (int tick = BossEntity.INTRO_TICKS; tick < BossEntity.INTRO_TICKS + 800; tick++) {
                BossTests.later(helper, tick, () -> {
                    double lost = player.getMaxHealth() - player.getHealth();
                    taken[0] += lost;
                    taken[1] = Math.max(taken[1], lost);
                    taken[2] += lost > 0 ? 1 : 0;
                    player.setHealth(player.getMaxHealth());
                    player.clearFire();
                    player.removeAllEffects();
                    player.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
                    player.setDeltaMovement(Vec3.ZERO);
                    player.tick();
                    player.doTick();
                });
            }
            BossTests.later(helper, BossEntity.INTRO_TICKS + 801, () -> {
                double survives = 40 * player.getMaxHealth() / Math.max(0.01, taken[0]);
                System.out.printf(Locale.ROOT, "[balanco] APANHANDO de %s | %s | vida %.0f | maior golpe %.1f | %.0f acertos em 40 s | aguenta %.0f s%n", kind, build.name,
                        player.getMaxHealth(), taken[1], taken[2], survives);
                helper.getLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(60)).forEach(Mob::discard);
                leave(player);
                check.accept(survives);
                next.run();
            });
        };
    }

    private static Consumer<Runnable> duel(GameTestHelper helper, Build one, Build two, Consumer<Result> check) {
        return next -> {
            ServerPlayer player = one.ready(helper);
            ServerPlayer rival = two.ready(helper);
            rival.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 5.5)));
            fight(helper, player, rival, result -> {
                report("JOGADOR contra " + two.name, one, result);
                leave(player);
                leave(rival);
                check.accept(result);
                next.run();
            });
        };
    }

    private static Consumer<Runnable> adventurer(GameTestHelper helper, Hero hero, Build build, int fewest) {
        return person(helper, "AVENTUREIRO " + hero + " nivel " + hero.level, player -> Adventures.call(player, hero), build, fewest);
    }

    private static Consumer<Runnable> outlaw(GameTestHelper helper, Outlaw outlaw, Build build, int fewest) {
        return person(helper, "PROCURADO " + outlaw + " nivel " + outlaw.level, player -> Adventures.call(player, outlaw), build, fewest);
    }

    private static Consumer<Runnable> person(GameTestHelper helper, String name, Function<ServerPlayer, Fighter> call, Build build, int fewest) {
        return next -> {
            ServerPlayer player = build.ready(helper);
            player.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
            Fighter foe = call.apply(player);
            foe.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 5.5)));
            fight(helper, player, foe, result -> {
                report(name, build, result);
                foe.discard();
                leave(player);
                between(helper, name + " em golpes", result.hits, fewest, 240);
                next.run();
            });
        };
    }

    private static void run(GameTestHelper helper, List<Consumer<Runnable>> fights) {
        // O servidor de testes nasce com as lutas entre jogadores desligadas.
        helper.getLevel().getServer().setPvpAllowed(true);
        BossTests.floor(helper, 22);
        BossTests.whenTicking(helper, () -> inOrder(helper, new ArrayDeque<>(fights)));
    }

    private static void between(GameTestHelper helper, String what, double value, double low, double high) {
        helper.assertTrue(value >= low && value <= high, what + ": " + value + ", fora de " + low + " a " + high);
    }

    @GameTest(template = PLATFORM, batch = "balanco1", timeoutTicks = 60000)
    public static void firstBosses(GameTestHelper helper) {
        run(helper, List.of(
                boss(helper, BossKind.TOMB_KING, EARLY, result -> between(helper, "Rei no nivel 40", result.hits, 20, 80)),
                boss(helper, BossKind.CORRUPTED_ARCHMAGE, EARLY, result -> between(helper, "Arquimago no nivel 40", result.hits, 20, 90)),
                boss(helper, BossKind.MAGMA_COLOSSUS, MIDDLE, result -> between(helper, "Colosso no nivel 100", result.hits, 0, 60)),
                boss(helper, BossKind.ASH_PRIESTESS, MIDDLE, result -> between(helper, "Sacerdotisa no nivel 100", result.hits, 0, 60)),
                boss(helper, BossKind.VOID_GUARDIAN, LATE, result -> between(helper, "Guardiao no nivel 180", result.hits, 0, 60)),
                boss(helper, BossKind.ASTRAL_SERPENT, LATE, result -> between(helper, "Serpente no nivel 180", result.hits, 0, 60)),
                boss(helper, BossKind.TOMB_KING, MIDDLE, result -> between(helper, "Rei no nivel 100", result.hits, 0, 60)),
                boss(helper, BossKind.TOMB_KING, LATE, result -> between(helper, "Rei no nivel 180", result.hits, 0, 60)),
                boss(helper, BossKind.TOMB_KING, TOP_CRAFTED, result -> between(helper, "Rei no maximo", result.hits, 0, 60)),
                boss(helper, BossKind.CORRUPTED_ARCHMAGE, MIDDLE, result -> between(helper, "Arquimago no nivel 100", result.hits, 0, 60)),
                boss(helper, BossKind.CORRUPTED_ARCHMAGE, LATE, result -> between(helper, "Arquimago no nivel 180", result.hits, 0, 60))));
    }

    @GameTest(template = PLATFORM, batch = "balanco2", timeoutTicks = 60000)
    public static void bossesAgainstTheBest(GameTestHelper helper) {
        List<Consumer<Runnable>> fights = new java.util.ArrayList<>();
        for (BossKind kind : BossKind.values()) {
            fights.add(boss(helper, kind, TOP.withArtifacts(), result -> {
                if (kind == BossKind.CORRUPTED_ARCHMAGE) {
                    between(helper, "Arquimago no maximo", result.hits, 0, 60);
                }
            }));
        }
        for (Build build : List.of(TOP.withArtifacts().withEnchants(), TOP_MAGE.withArtifacts().withEnchants(), TOP.withEnchants(), TOP, TOP_CRAFTED, TOP_CRAFTED.withArtifacts(), TOP_TANK.withArtifacts(), TOP_MAGE, TOP_MAGE.withArtifacts())) {
            fights.add(boss(helper, BossKind.CORRUPTED_ARCHMAGE, build, result -> between(helper, "Arquimago, " + build.name, result.hits, 0, 60)));
        }
        run(helper, fights);
    }

    @GameTest(template = PLATFORM, batch = "balanco4", timeoutTicks = 60000)
    public static void bossesHurt(GameTestHelper helper) {
        List<Consumer<Runnable>> fights = new java.util.ArrayList<>();
        for (Build build : List.of(EARLY, MIDDLE, LATE, TOP, GLASS)) {
            for (BossKind kind : build == EARLY ? List.of(BossKind.TOMB_KING, BossKind.CORRUPTED_ARCHMAGE)
                    : build == MIDDLE ? List.of(BossKind.MAGMA_COLOSSUS, BossKind.ASH_PRIESTESS)
                    : List.of(BossKind.CORRUPTED_ARCHMAGE, BossKind.VOID_GUARDIAN, BossKind.ASTRAL_SERPENT)) {
                fights.add(punished(helper, kind, build, survives -> between(helper, kind + ", " + build.name, survives, 2, 4000)));
            }
        }
        run(helper, fights);
    }

    @GameTest(template = PLATFORM, batch = "balanco3", timeoutTicks = 60000)
    public static void fightsBetweenEquals(GameTestHelper helper) {
        run(helper, List.of(duel(helper, EARLY, EARLY, result -> between(helper, "duelo no nivel 40", result.hits, 6, 200)),
                duel(helper, TOP.withArtifacts(), TOP.withArtifacts(), result -> between(helper, "duelo no maximo com artefatos", result.hits, 5, 2000)),
                duel(helper, TOP, TOP, result -> between(helper, "duelo no maximo", result.hits, 10, 2000)),
                duel(helper, TOP, GLASS, result -> between(helper, "duelo sem Defesa", result.hits, 4, 200)),
                adventurer(helper, Hero.ORLO, EARLY, 10), adventurer(helper, Hero.VESPER, TOP, 20), adventurer(helper, Hero.VESPER, TOP.withArtifacts(), 10),
                adventurer(helper, Hero.OTTO, TOP, 20), adventurer(helper, Hero.OTTO, TOP.withArtifacts(), 8),
                outlaw(helper, Outlaw.VIUVA, TOP, 12), outlaw(helper, Outlaw.VIUVA, TOP.withArtifacts(), 6),
                outlaw(helper, Outlaw.NINGUEM, TOP, 20), outlaw(helper, Outlaw.NINGUEM, TOP.withArtifacts(), 8),
                adventurer(helper, Hero.OTTO, TOP.withArtifacts().withEnchants(), 6), outlaw(helper, Outlaw.NINGUEM, TOP.withArtifacts().withEnchants(), 6)));
    }

    // Bosses das missões

    @GameTest(template = PLATFORM, batch = "balanco_missao1", timeoutTicks = 60000)
    public static void questBossesOfTheFirstRanks(GameTestHelper helper) {
        run(helper, List.of(
                boss(helper, BossKind.RUSTED_FOREMAN, EARLY, result -> between(helper, "RUSTED_FOREMAN", result.hits, 0, 60)),
                boss(helper, BossKind.GOBLIN_KING, EARLY, result -> between(helper, "GOBLIN_KING", result.hits, 0, 60)),
                boss(helper, BossKind.FUNGAL_MATRON, MIDDLE, result -> between(helper, "FUNGAL_MATRON", result.hits, 0, 60)),
                boss(helper, BossKind.HEADLESS_EXECUTIONER, MIDDLE, result -> between(helper, "HEADLESS_EXECUTIONER", result.hits, 0, 60)),
                boss(helper, BossKind.FROST_KNIGHT, MIDDLE, result -> between(helper, "FROST_KNIGHT", result.hits, 0, 60)),
                boss(helper, BossKind.SILK_WEAVER, MIDDLE, result -> between(helper, "SILK_WEAVER", result.hits, 0, 60))));
    }

    @GameTest(template = PLATFORM, batch = "balanco_missao2", timeoutTicks = 60000)
    public static void questBossesOfTheLastRanks(GameTestHelper helper) {
        run(helper, List.of(
                boss(helper, BossKind.IRON_GENERAL, LATE, result -> between(helper, "IRON_GENERAL", result.hits, 0, 60)),
                boss(helper, BossKind.ABYSSAL_PRIEST, LATE, result -> between(helper, "ABYSSAL_PRIEST", result.hits, 0, 60)),
                boss(helper, BossKind.THUNDER_HERALD, LATE, result -> between(helper, "THUNDER_HERALD", result.hits, 0, 60)),
                boss(helper, BossKind.CRIMSON_COUNT, LATE, result -> between(helper, "CRIMSON_COUNT", result.hits, 0, 60)),
                boss(helper, BossKind.ETERNAL_CLOCKMAKER, TOP, result -> between(helper, "ETERNAL_CLOCKMAKER", result.hits, 0, 60)),
                boss(helper, BossKind.ECLIPSE_SERAPH, TOP, result -> between(helper, "ECLIPSE_SERAPH", result.hits, 0, 60)),
                boss(helper, BossKind.ETERNAL_CLOCKMAKER, TOP.withArtifacts(), result -> between(helper, "ETERNAL_CLOCKMAKER com artefatos", result.hits, 0, 60)),
                boss(helper, BossKind.ECLIPSE_SERAPH, TOP.withArtifacts(), result -> between(helper, "ECLIPSE_SERAPH com artefatos", result.hits, 0, 60)),
                boss(helper, BossKind.ECLIPSE_SERAPH, TOP.withArtifacts().withEnchants(), result -> between(helper, "ECLIPSE_SERAPH com tudo", result.hits, 0, 60)),
                boss(helper, BossKind.THUNDER_HERALD, LATE.withEnchants(), result -> between(helper, "THUNDER_HERALD com encantamentos", result.hits, 0, 60)),
                punished(helper, BossKind.THUNDER_HERALD, LATE, survives -> between(helper, "THUNDER_HERALD contra LATE", survives, 2, 100_000)),
                punished(helper, BossKind.CRIMSON_COUNT, LATE, survives -> between(helper, "CRIMSON_COUNT contra LATE", survives, 2, 100_000)),
                punished(helper, BossKind.ETERNAL_CLOCKMAKER, TOP, survives -> between(helper, "ETERNAL_CLOCKMAKER contra TOP", survives, 3, 100_000)),
                punished(helper, BossKind.ECLIPSE_SERAPH, TOP, survives -> between(helper, "ECLIPSE_SERAPH contra TOP", survives, 3, 100_000)),
                punished(helper, BossKind.ECLIPSE_SERAPH, GLASS, survives -> between(helper, "ECLIPSE_SERAPH contra GLASS", survives, 0.5, 100_000))));
    }

    /**
     * A batalha final, com alguém que alcança o dragão sempre que ele está no chão e bate na parte mais próxima. Não desvia de nada, então o
     * dano recebido é o pior caso, e o tempo é o melhor.
     */
    private static Consumer<Runnable> finale(GameTestHelper helper, Build build, double fastest, double slowest) {
        return next -> {
            ServerPlayer player = build.ready(helper);
            FinaleTests.battle(helper, List.of(player), () -> finaleTurn(helper, build, player, (int) helper.getTick(), new double[3], result -> {
                System.out.printf(Locale.ROOT, "[balanco] soldados que sobraram: %d de 60%n", LastBattle.current().soldiersLeft());
                report("Dragao do Vazio", build, result);
                LastBattle.stop();
                leave(player);
                between(helper, "segundos contra o dragao, " + build.name, result.ticks / 20.0, fastest, slowest);
                next.run();
            }));
        };
    }

    private static void finaleTurn(GameTestHelper helper, Build build, ServerPlayer player, int start, double[] sums, Consumer<Result> done) {
        VoidDragon dragon = LastBattle.current().dragon();
        int ticks = (int) helper.getTick() - start;
        if (!dragon.isAlive() || ticks >= LONGEST * 3) {
            done.accept(new Result((int) sums[1], ticks, sums[0], player.getMaxHealth(), Math.max(0, dragon.getHealth() / dragon.getMaxHealth())));
            return;
        }
        double lost = player.getMaxHealth() - player.getHealth();
        sums[0] += lost;
        sums[2] = Math.max(sums[2], lost);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        net.minecraft.world.entity.Entity part = nearest(player, dragon);
        boolean reach = part.getY() < 70;
        if (reach) {
            Vec3 way = player.position().subtract(part.position()).multiply(1, 0, 1);
            Vec3 spot = part.position().add((way.lengthSqr() < 0.01 ? new Vec3(0, 0, -1) : way.normalize()).scale(part.getBbWidth() / 2 + 1.5));
            player.moveTo(Math.clamp(spot.x, -40, 40), 65, Math.clamp(spot.z, -40, 40), player.getYRot(), 0);
            player.setDeltaMovement(Vec3.ZERO);
        }
        player.tick();
        player.doTick();
        float before = dragon.getHealth();
        if (reach && player.getAttackStrengthScale(0.5F) >= 1) {
            player.attack(part);
        }
        if (dragon.getHealth() < before) {
            sums[1]++;
        }
        if (ticks % 1200 == 1199) {
            System.out.printf(Locale.ROOT, "[balanco] dragao %.0f%%, etapa %d, soldados %d, maior golpe %.0f de %.0f%n", dragon.getHealth() / dragon.getMaxHealth() * 100,
                    dragon.stage(), LastBattle.current().soldiersLeft(), sums[2], player.getMaxHealth());
        }
        BossTests.later(helper, 1, () -> finaleTurn(helper, build, player, start, sums, done));
    }

    @GameTest(template = PLATFORM, batch = "balanco9", timeoutTicks = 60000)
    public static void theLastBattleIsTheHardest(GameTestHelper helper) {
        run(helper, List.of(finale(helper, LATE, 60, 300), finale(helper, TOP.withArtifacts().withEnchants(), 10, 120)));
    }
}
