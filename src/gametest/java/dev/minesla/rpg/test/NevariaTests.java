package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.reset;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttack;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.kingdom.world.KingdomBiome;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModEffects;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class NevariaTests {
    private static final String PLATFORM = "platform";
    /** Golpes que sempre alcançam quem está parado, então dá para apará-los. */
    private static final Set<String> MELEE = Set.of("bite", "swipe", "slash", "butt", "talons", "gore", "hook", "bash", "pinch", "sting", "maul", "claw", "drain");

    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.MOOSE, WildKind.ICE_SPIDER));

    record Turn(WildKind kind, WildAttack attack) {}

    static Item item(String name) {
        return BuiltInRegistries.ITEM.get(Minesla.id(name));
    }

    static Mob spawn(GameTestHelper helper, WildKind kind, double z) {
        Mob mob = ModEntities.wild(kind).create(helper.getLevel());
        Vec3 spot = helper.absoluteVec(new Vec3(2.5, 1, z));
        mob.moveTo(spot.x, spot.y, spot.z, 180, 0);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = PLATFORM, batch = "nevaria1", timeoutTicks = 6000)
    public static void wildAttacksHurtAndCanBeParried(GameTestHelper helper) {
        attacksHurtAndCanBeParried(helper, KINDS);
    }

    static void attacksHurtAndCanBeParried(GameTestHelper helper, List<WildKind> kinds) {
        List<Turn> turns = new ArrayList<>();
        for (WildKind kind : kinds) {
            helper.assertTrue(WildAttacks.of(kind).isEmpty() == (kind.temper() == WildKind.Temper.PEACEFUL), "golpes de " + kind);
            WildAttacks.of(kind).forEach(attack -> turns.add(new Turn(kind, attack)));
        }
        BossTests.floor(helper, 14);
        whenTicking(helper, () -> withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            player.getAbilities().instabuild = true;
            next(helper, player, turns, 0, false);
        }));
    }

    /** Cada golpe contra quem fica parado, que precisa se ferir, e os corpo a corpo também contra quem dá parry. */
    private static void next(GameTestHelper helper, ServerPlayer player, List<Turn> turns, int index, boolean parry) {
        if (index == turns.size()) {
            finish(helper, player);
            return;
        }
        WildKind kind = turns.get(index).kind();
        WildAttack attack = turns.get(index).attack();
        reset(helper, player);
        player.removeAllEffects();
        player.setTicksFrozen(0);
        player.clearFire();
        double distance = Math.min(attack.min() + 1, attack.max()) + kind.width() / 2;
        Mob mob = spawn(helper, kind, 1.5 + distance);
        // Se visse o jogador antes do golpe, a árvore ainda estaria acordando quando ele começasse.
        mob.setNoAi(((Wild) mob).isHidden());
        Vec3 spot = mob.position();
        float[] hurt = {0};
        boolean[] seen = {false, false, false, false};
        int end = attack.length() + 25;
        for (int tick = 3; tick < end; tick++) {
            boolean first = tick == 3;
            boolean over = tick > attack.length() + 4;
            later(helper, tick, () -> {
                if (first) {
                    mob.setNoAi(false);
                    mob.moveTo(spot.x, spot.y, spot.z, 180, 0);
                    mob.setTarget(player);
                    ((Wild) mob).fight().begin(attack);
                }
                seen[0] |= mob.hasEffect(ModEffects.STUNNED);
                seen[1] |= player.isFullyFrozen();
                seen[2] |= player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
                // O jogador de teste não sofre os efeitos, então o veneno conta como ferimento.
                seen[3] |= player.hasEffect(MobEffects.POISON);
                hurt[0] += player.getMaxHealth() - player.getHealth();
                player.setHealth(player.getMaxHealth());
                player.invulnerableTime = 0;
                reset(helper, player);
                if (parry && !over) {
                    Vec3 way = mob.position().subtract(player.position());
                    player.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
                    player.tickCount += 100;
                    CombatService.parry(player);
                }
            });
        }
        later(helper, end, () -> {
            String name = kind + " " + attack.animation();
            helper.assertTrue(mob.isAlive(), name + ": sumiu");
            if (parry) {
                helper.assertTrue(seen[0], name + ": o parry nao atordoou");
            } else {
                // O riso da hiena só chama o bando.
                helper.assertTrue(hurt[0] > 0 || seen[3] || attack.animation().equals("laugh") && mob.hasEffect(MobEffects.MOVEMENT_SPEED), name + " nao feriu o jogador");
                helper.assertTrue(kind != WildKind.FROZEN_ZOMBIE || seen[1], "o zumbi nao congelou");
                helper.assertTrue(!attack.animation().equals("spit") || seen[1] && seen[2], "a aranha nao prendeu");
            }
            mob.discard();
            boolean again = !parry && MELEE.contains(attack.animation());
            later(helper, 30, () -> next(helper, player, turns, again ? index : index + 1, again));
        });
    }

    /** O alce revida, os outros animais não; o urso só ataca quem entra no território; o resto caça. */
    @GameTest(template = PLATFORM, batch = "nevaria2", timeoutTicks = 3000)
    public static void temperDecidesWhoIsAttacked(GameTestHelper helper) {
        temperDecides(helper, KINDS);
    }

    static void temperDecides(GameTestHelper helper, List<WildKind> kinds) {
        BossTests.floor(helper, 18);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            meet(helper, player, kinds, 0);
        }));
    }

    private static void meet(GameTestHelper helper, ServerPlayer player, List<WildKind> kinds, int index) {
        if (index == kinds.size()) {
            finish(helper, player);
            return;
        }
        WildKind kind = kinds.get(index);
        reset(helper, player);
        Mob mob = spawn(helper, kind, 14);
        if (kind.temper().isAnimal()) {
            // No primeiro tick de vida o jogo ainda não guarda quem bateu.
            later(helper, 5, () -> mob.hurt(mob.damageSources().playerAttack(player), 1));
        }
        boolean[] chased = {false};
        for (int tick = 1; tick < 60; tick++) {
            later(helper, tick, () -> {
                chased[0] |= mob.getTarget() == player;
                reset(helper, player);
                if (kind.temper() == WildKind.Temper.TERRITORIAL) {
                    mob.teleportTo(player.getX(), player.getY(), player.getZ() + 12.5);
                }
            });
        }
        later(helper, 60, () -> {
            boolean expected = kind.temper() == WildKind.Temper.HOSTILE || kind.temper() == WildKind.Temper.DEFENSIVE;
            helper.assertTrue(chased[0] == expected, kind + (expected ? " nao foi atras" : " atacou sem motivo"));
            if (kind.temper() == WildKind.Temper.TERRITORIAL) {
                mob.teleportTo(player.getX(), player.getY(), player.getZ() + 5);
            }
        });
        // Um golpe pode empurrar o jogador para fora do território, então vale ter ido atrás em qualquer momento.
        boolean[] defended = {false};
        for (int tick = 61; tick < 130; tick++) {
            later(helper, tick, () -> defended[0] |= mob.getTarget() == player);
        }
        later(helper, 130, () -> {
            helper.assertTrue(kind.temper() != WildKind.Temper.TERRITORIAL || defended[0], kind + " nao defendeu o territorio");
            mob.discard();
            later(helper, 5, () -> meet(helper, player, kinds, index + 1));
        });
    }

    @GameTest(template = PLATFORM, batch = "nevaria3", timeoutTicks = 1200)
    public static void animalsBreedAndEverythingHasLoot(GameTestHelper helper) {
        breedAndLoot(helper, KINDS, Items.WHEAT, Items.COD, Items.CARROT, Items.WHEAT);
    }

    /** @param foods a comida de cada animal, na ordem de {@code kinds} */
    static void breedAndLoot(GameTestHelper helper, List<WildKind> kinds, Item... foods) {
        for (WildKind kind : kinds) {
            var table = ModEntities.wild(kind).getDefaultLootTable();
            helper.assertTrue(helper.getLevel().getServer().reloadableRegistries().getLootTable(table) != LootTable.EMPTY, "sem saque: " + kind);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(Minesla.id(kind.id() + "_spawn_egg")), "sem ovo: " + kind);
        }
        BossTests.floor(helper, 6);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            List<WildKind> animals = kinds.stream().filter(kind -> kind.temper().isAnimal()).toList();
            for (int i = 0; i < animals.size(); i++) {
                Animal first = (Animal) spawn(helper, animals.get(i), 3);
                Animal second = (Animal) spawn(helper, animals.get(i), 4);
                helper.assertTrue(first.isFood(new ItemStack(foods[i])) && !first.isFood(new ItemStack(Items.STONE)), "comida de " + animals.get(i));
                for (Animal each : List.of(first, second)) {
                    if (each instanceof AbstractHorse horse) {
                        horse.setTamed(true);
                    }
                }
                first.setInLove(player);
                second.setInLove(player);
                helper.assertTrue(first.canMate(second), "nao formam par: " + animals.get(i));
                first.spawnChildFromBreeding(helper.getLevel(), second);
                var family = helper.getLevel().getEntities(first.getType(), first.getBoundingBox().inflate(6), entity -> true);
                helper.assertTrue(family.stream().anyMatch(each -> ((Animal) each).isBaby()), "sem filhote: " + animals.get(i));
                family.forEach(Entity::discard);
            }
            finish(helper, player);
        }));
    }

    /** Cada bicho nasce em algum bioma e nenhum em uma cidade. */
    @GameTest(template = PLATFORM, batch = "nevaria4")
    public static void biomesDecideWhereTheySpawn(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Set<WildKind> found = EnumSet.noneOf(WildKind.class);
        // Todos os biomas, porque os bichos do Nether nascem nos do próprio jogo.
        for (Biome biome : biomes) {
            boolean city = Arrays.stream(KingdomBiome.values()).anyMatch(each -> each.isCity() && biomes.get(each.key) == biome);
            for (WildKind kind : WildKind.values()) {
                EntityType<?> type = ModEntities.wild(kind);
                MobCategory category = kind.temper().isAnimal() ? MobCategory.CREATURE : MobCategory.MONSTER;
                helper.assertTrue(type.getCategory() == category, "categoria de " + kind);
                if (biome.getMobSettings().getMobs(category).unwrap().stream().anyMatch(entry -> entry.type == type)) {
                    helper.assertFalse(city, kind + " nasce na cidade");
                    found.add(kind);
                }
            }
        }
        // Os do Nether e do End nascem nos biomas do próprio jogo.
        for (WildKind kind : WildKind.values()) {
            MobCategory category = kind.temper().isAnimal() ? MobCategory.CREATURE : MobCategory.MONSTER;
            if (biomes.stream().filter(biome -> biomes.getKey(biome).getNamespace().equals("minecraft"))
                    .anyMatch(biome -> biome.getMobSettings().getMobs(category).unwrap().stream().anyMatch(entry -> entry.type == ModEntities.wild(kind)))) {
                found.add(kind);
            }
        }
        helper.assertTrue(found.size() == WildKind.values().length, "nascem so " + found);

        BlockPos ground = helper.absolutePos(new BlockPos(2, 3, 2));
        helper.getLevel().setBlockAndUpdate(ground, Blocks.SNOW_BLOCK.defaultBlockState());
        Holder<Biome> before = helper.getLevel().getBiome(ground.above());
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(allowed(helper, WildKind.MOOSE, ground.above()), "o alce nao aceita neve");
            biome(helper, ground, biomes.getHolderOrThrow(KingdomBiome.NEVARIA_CITY.key));
            boolean inTheCity = allowed(helper, WildKind.MOOSE, ground.above());
            biome(helper, ground, before);
            helper.assertFalse(inTheCity, "o alce nasceu na cidade");
            helper.succeed();
        });
    }

    static boolean allowed(GameTestHelper helper, WildKind kind, BlockPos pos) {
        return SpawnPlacements.checkSpawnRules(ModEntities.wild(kind), helper.getLevel(), MobSpawnType.NATURAL, pos, helper.getLevel().random);
    }

    private static void biome(GameTestHelper helper, BlockPos center, Holder<Biome> biome) {
        FillBiomeCommand.fill(helper.getLevel(), center.offset(-6, -6, -6), center.offset(6, 6, 6), biome);
    }

    @GameTest(template = PLATFORM)
    public static void foodsWarmUpToFifteenPercent(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double before = player.getAttributeValue(ModAttributes.RESISTANCE);
        String[] foods = {"honey_bread", "hot_tea", "northern_stew"};
        for (int i = 0; i < foods.length; i++) {
            player.removeAllEffects();
            player.setTicksFrozen(200);
            ItemStack left = new ItemStack(item(foods[i])).finishUsingItem(helper.getLevel(), player);
            near(helper, player.getAttributeValue(ModAttributes.RESISTANCE) - before, 0.05 * (i + 1), foods[i]);
            helper.assertTrue(player.getTicksFrozen() == (foods[i].equals("hot_tea") ? 0 : 200), "congelamento com " + foods[i]);
            helper.assertTrue(foods[i].equals("honey_bread") || left.is(i == 1 ? item("wooden_mug") : Items.BOWL), "sobra de " + foods[i] + ": " + left);
        }
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(ModEffects.WARMTH, 200, 9));
        near(helper, player.getAttributeValue(ModAttributes.RESISTANCE) - before, 0.15, "limite");
        player.removeAllEffects();
        near(helper, player.getAttributeValue(ModAttributes.RESISTANCE), before, "sem o efeito");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM, batch = "nevaria5")
    public static void iceWeaponsSlowTheTarget(GameTestHelper helper) {
        withFighter(helper, item("frostfang"), Items.AIR, player -> {
            for (String weapon : new String[] {"frostfang", "glacier_halberd"}) {
                CombatTests.equip(player, InteractionHand.MAIN_HAND, item(weapon));
                var zombie = CombatTests.zombie(helper, 3.5);
                player.attack(zombie);
                helper.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), weapon + " nao deixou lento");
                helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, weapon + " nao gastou");
                zombie.discard();
            }
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void guardSetProtects(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        // O bônus acompanha a troca de equipamento, que o jogo percebe no tick do jogador.
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("nevaria_guard_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item("nevaria_guard_chestplate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(item("nevaria_guard_leggings")));
        player.doTick();
        near(helper, player.getAttributeValue(ModAttributes.DAMAGE_CUT), 0.116 + 0.08, "peitoral e bonus de duas pecas");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item("nevaria_guard_boots")));
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.ARMOR), 22, "armadura");
        near(helper, player.getAttributeValue(ModAttributes.DAMAGE_CUT), 0.116 + 0.08 + 0.04, "bonus do conjunto");
        helper.assertFalse(player.canFreeze(), "as peles nao protegem do frio");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.doTick();
        near(helper, player.getAttributeValue(ModAttributes.DAMAGE_CUT), 0.116 + 0.08, "bonus depois de tirar");
        finish(helper, player);
    }
}
