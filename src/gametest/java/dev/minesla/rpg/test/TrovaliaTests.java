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
import dev.minesla.rpg.gear.StormWeaponItem;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttack;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.kingdom.wild.WindHorse;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModEffects;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class TrovaliaTests {
    private static final String PLATFORM = "platform";
    static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.SHOCK_RAM, WildKind.STORM_CREEPER));

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(Minesla.id(name));
    }

    private static void sturdy(ServerPlayer player) {
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        player.setHealth(player.getMaxHealth());
        player.getAbilities().instabuild = true;
    }

    /** O creeper some ao explodir, então tem um teste só dele. */
    @GameTest(template = PLATFORM, batch = "trovalia1", timeoutTicks = 6000)
    public static void wildAttacksHurtAndCanBeParried(GameTestHelper helper) {
        NevariaTests.attacksHurtAndCanBeParried(helper, KINDS.stream().filter(kind -> kind != WildKind.STORM_CREEPER).toList());
    }

    @GameTest(template = PLATFORM, batch = "trovalia2", timeoutTicks = 3000)
    public static void temperDecidesWhoIsAttacked(GameTestHelper helper) {
        NevariaTests.temperDecides(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "trovalia3", timeoutTicks = 1200)
    public static void animalsBreedAndEverythingHasLoot(GameTestHelper helper) {
        TagKey<EntityType<?>> monsters = TagKey.create(Registries.ENTITY_TYPE, Minesla.id("trovalia_monsters"));
        for (WildKind kind : WildKind.values()) {
            boolean ours = KINDS.contains(kind) && !kind.temper().isAnimal();
            helper.assertTrue(ModEntities.wild(kind).is(monsters) == ours, "tag dos monstros: " + kind);
        }
        NevariaTests.breedAndLoot(helper, KINDS, Items.WHEAT, Items.COD, Items.GOLDEN_CARROT, Items.SPIDER_EYE);
    }

    @GameTest(template = PLATFORM)
    public static void animalsAcceptTheGroundOfTheCountry(GameTestHelper helper) {
        BlockPos ground = helper.absolutePos(new BlockPos(2, 3, 2));
        for (var block : List.of(Blocks.GRASS_BLOCK, Blocks.STONE, Blocks.DIRT, Blocks.OAK_PLANKS)) {
            helper.getLevel().setBlockAndUpdate(ground, block.defaultBlockState());
            for (WildKind kind : KINDS) {
                if (kind.temper().isAnimal()) {
                    helper.assertTrue(NevariaTests.allowed(helper, kind, ground.above()) == (block != Blocks.OAK_PLANKS), kind + " em " + block);
                }
            }
        }
        helper.succeed();
    }

    /** Explode perto de quem fica, com menos blocos que um creeper comum; aparado, não explode; e desiste de quem foge. */
    @GameTest(template = PLATFORM, batch = "trovalia4", timeoutTicks = 600)
    public static void stormCreeperBursts(GameTestHelper helper) {
        BossTests.floor(helper, 14);
        WildAttack burst = WildAttacks.of(WildKind.STORM_CREEPER).getFirst();
        whenTicking(helper, () -> withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            sturdy(player);
            Mob parried = creeper(helper, player, burst);
            for (int tick = 26; tick < 34; tick++) {
                later(helper, tick, () -> {
                    player.tickCount += 100;
                    CombatService.parry(player);
                });
            }
            later(helper, 40, () -> {
                helper.assertTrue(parried.isAlive() && parried.hasEffect(ModEffects.STUNNED), "explodiu mesmo aparado");
                parried.discard();
                Mob ignored = creeper(helper, player, burst);
                later(helper, 10, () -> player.moveTo(player.getX(), player.getY(), player.getZ() - 9));
                later(helper, 40, () -> {
                    helper.assertTrue(ignored.isAlive(), "explodiu longe do alvo");
                    ignored.discard();
                    reset(helper, player);
                    player.setHealth(player.getMaxHealth());
                    for (BlockPos pos : BlockPos.betweenClosed(-2, 0, -1, 7, 0, 8)) {
                        helper.setBlock(pos, Blocks.DIRT);
                    }
                    Mob bursting = creeper(helper, player, burst);
                    later(helper, 42, () -> {
                        helper.assertTrue(bursting.isRemoved(), "nao explodiu");
                        helper.assertTrue(player.getHealth() < player.getMaxHealth(), "nao feriu");
                        int broken = 0;
                        for (BlockPos pos : BlockPos.betweenClosed(-2, 0, -1, 7, 0, 8)) {
                            broken += helper.getBlockState(pos).isAir() ? 1 : 0;
                        }
                        helper.assertTrue(broken > 0 && broken <= 25, "blocos quebrados: " + broken);
                        finish(helper, player);
                    });
                });
            });
        }));
    }

    private static Mob creeper(GameTestHelper helper, ServerPlayer player, WildAttack burst) {
        reset(helper, player);
        Mob mob = NevariaTests.spawn(helper, WildKind.STORM_CREEPER, 3.2);
        later(helper, 3, () -> {
            mob.setTarget(player);
            ((Wild) mob).fight().begin(burst);
        });
        return mob;
    }

    @GameTest(template = PLATFORM, batch = "trovalia5", timeoutTicks = 400)
    public static void boarCrashesIntoWalls(GameTestHelper helper) {
        BossTests.floor(helper, 14);
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 3, 5, 3, 3)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            sturdy(player);
            Mob boar = NevariaTests.spawn(helper, WildKind.ELECTRIC_BOAR, 9);
            later(helper, 3, () -> {
                boar.setTarget(player);
                ((Wild) boar).fight().begin(WildAttacks.of(WildKind.ELECTRIC_BOAR).get(1));
            });
            boolean[] dizzy = {false};
            for (int tick = 4; tick < 50; tick++) {
                later(helper, tick, () -> dizzy[0] |= boar.hasEffect(ModEffects.STUNNED));
            }
            later(helper, 50, () -> {
                helper.assertTrue(dizzy[0], "nao ficou tonto");
                boar.discard();
                finish(helper, player);
            });
        }));
    }

    @GameTest(template = PLATFORM, batch = "trovalia6")
    public static void ramShocksWhoHitsIt(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            sturdy(player);
            Mob ram = NevariaTests.spawn(helper, WildKind.SHOCK_RAM, 3);
            helper.assertFalse(ram.hurt(ram.damageSources().lightningBolt(), 5), "raio feriu o carneiro");
            player.attack(ram);
            float after = player.getHealth();
            helper.assertTrue(after < player.getMaxHealth(), "nao deu choque");
            ram.invulnerableTime = 0;
            player.invulnerableTime = 0;
            ram.hurt(ram.damageSources().playerAttack(player), 1);
            near(helper, player.getHealth(), after, "choque sem recarregar");
            ram.discard();
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, batch = "trovalia7")
    public static void windHorseIsTamedSaddledAndRidden(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        WindHorse horse = (WindHorse) NevariaTests.spawn(helper, WildKind.WIND_HORSE, 3);
        horse.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getVehicle() == horse && horse.getControllingPassenger() == null, "montou, mas ainda nao manda nele");
        player.stopRiding();
        horse.tameWithName(player);
        horse.equipSaddle(new ItemStack(Items.SADDLE), SoundSource.NEUTRAL);
        player.startRiding(horse, true);
        helper.assertTrue(horse.isSaddled() && horse.getControllingPassenger() == player, "nao obedece com sela");
        helper.assertTrue(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.3375, "nao e mais rapido que o cavalo do jogo");
        player.stopRiding();
        horse.discard();
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void foodsRaiseEnergyUpToFifteenPercent(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double before = player.getAttributeValue(ModAttributes.MAX_ENERGY);
        String[] foods = {"silver_cheese", "fruit_juice", "meat_pie"};
        for (int i = 0; i < foods.length; i++) {
            player.removeAllEffects();
            player.setTicksFrozen(200);
            ItemStack left = new ItemStack(item(foods[i])).finishUsingItem(helper.getLevel(), player);
            near(helper, player.getAttributeValue(ModAttributes.MAX_ENERGY) / before - 1, 0.05 * (i + 1), foods[i]);
            helper.assertTrue(player.getTicksFrozen() == 200, foods[i] + " tirou o congelamento");
            helper.assertTrue(i != 1 || left.is(Items.GLASS_BOTTLE), "sobra do suco: " + left);
        }
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(ModEffects.SECOND_WIND, 200, 9));
        near(helper, player.getAttributeValue(ModAttributes.MAX_ENERGY) / before - 1, 0.15, "limite");
        player.removeAllEffects();
        near(helper, player.getAttributeValue(ModAttributes.MAX_ENERGY), before, "sem o efeito");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM, batch = "trovalia8")
    public static void sparkJumpsToAnotherEnemy(GameTestHelper helper) {
        withFighter(helper, item("stormneedle"), Items.AIR, player -> {
            for (String weapon : new String[] {"stormneedle", "lightning_spear"}) {
                CombatTests.equip(player, InteractionHand.MAIN_HAND, item(weapon));
                var first = CombatTests.zombie(helper, 3.5);
                helper.assertFalse(StormWeaponItem.spark(player, first), "faisca sem outro inimigo");
                var second = CombatTests.zombie(helper, 4.4);
                player.attack(first);
                helper.assertTrue(first.getHealth() < 200, weapon + " nao feriu");
                helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, weapon + " nao gastou");
                float before = first.getHealth();
                float other = second.getHealth();
                helper.assertTrue(StormWeaponItem.spark(player, first), "a faisca nao achou o outro");
                near(helper, first.getHealth(), before, "a faisca voltou para o mesmo");
                near(helper, other - second.getHealth(), player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.4, "dano da faisca");
                first.discard();
                second.discard();
            }
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void guardSetIsFast(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        double energy = player.getAttributeValue(ModAttributes.MAX_ENERGY);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("trovalia_guard_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item("trovalia_guard_chestplate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(item("trovalia_guard_leggings")));
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.ATTACK_SPEED) / speed, 1 + 0.07 + 0.12, "calcas e bonus de duas pecas");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item("trovalia_guard_boots")));
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.ARMOR), 19, "armadura");
        near(helper, player.getAttributeValue(Attributes.ATTACK_SPEED) / speed, 1 + 0.07 + 0.12, "velocidade de ataque");
        near(helper, player.getAttributeValue(ModAttributes.MAX_ENERGY) - energy, 60 + 80, "energia");
        // Trocar por outro conjunto não deixa resto.
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item("nevaria_guard_boots")));
        player.doTick();
        near(helper, player.getAttributeValue(ModAttributes.MAX_ENERGY) - energy, 60, "energia com conjuntos misturados");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void heronAndFalconDoNotFallHard(GameTestHelper helper) {
        for (WildKind kind : List.of(WildKind.SILVER_HERON, WildKind.STORM_FALCON)) {
            Mob mob = NevariaTests.spawn(helper, kind, 2.5);
            mob.causeFallDamage(40, 1, mob.damageSources().fall());
            near(helper, mob.getHealth(), mob.getMaxHealth(), kind + " se feriu na queda");
            mob.discard();
        }
        helper.succeed();
    }
}
