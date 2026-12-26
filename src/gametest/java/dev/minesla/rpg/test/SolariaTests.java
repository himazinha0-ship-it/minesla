package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.reset;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.NevariaTests.item;
import static dev.minesla.rpg.test.NevariaTests.spawn;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttack;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.registry.ModEffects;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class SolariaTests {
    private static final String PLATFORM = "platform";
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.PACK_CAMEL, WildKind.DUNE_SPIDER));

    @GameTest(template = PLATFORM, batch = "solaria1", timeoutTicks = 8000)
    public static void solariaAttacksHurtAndCanBeParried(GameTestHelper helper) {
        NevariaTests.attacksHurtAndCanBeParried(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "solaria2", timeoutTicks = 3000)
    public static void solariaTempersAreRespected(GameTestHelper helper) {
        NevariaTests.temperDecides(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "solaria3", timeoutTicks = 1200)
    public static void solariaAnimalsBreedAndEverythingHasLoot(GameTestHelper helper) {
        NevariaTests.breedAndLoot(helper, KINDS, Items.CACTUS, Items.WHEAT, Items.SPIDER_EYE, Items.MELON_SLICE);
    }

    /** O que os golpes deixam: fogo no jogador e nunca no chão, fome e cegueira. */
    @GameTest(template = PLATFORM, batch = "solaria4", timeoutTicks = 1200)
    public static void solariaAttacksLeaveTheirMark(GameTestHelper helper) {
        BossTests.floor(helper, 10);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            mark(helper, player, WildKind.EMBER_SCORPION, "sting", () -> {
                helper.assertTrue(player.isOnFire(), "o ferrao nao queimou");
                mark(helper, player, WildKind.FIRE_LION, "roar", () -> {
                    helper.assertTrue(player.isOnFire(), "o rugido nao queimou");
                    for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-7, -2, -7), player.blockPosition().offset(7, 3, 7))) {
                        helper.assertFalse(helper.getLevel().getBlockState(pos).is(Blocks.FIRE), "o rugido pos fogo no chao");
                    }
                    mark(helper, player, WildKind.MUMMIFIED_ZOMBIE, "drain", () -> {
                        player.getFoodData().tick(player);
                        helper.assertTrue(player.hasEffect(MobEffects.HUNGER) && player.getFoodData().getFoodLevel() < 20, "a mumia nao tirou fome");
                        mark(helper, player, WildKind.DUNE_SPIDER, "kick", () -> {
                            helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "a areia nao cegou");
                            finish(helper, player);
                        });
                    });
                });
            });
        }));
    }

    private static void mark(GameTestHelper helper, ServerPlayer player, WildKind kind, String name, Runnable then) {
        reset(helper, player);
        player.removeAllEffects();
        player.clearFire();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(0);
        WildAttack attack = WildAttacks.of(kind).stream().filter(each -> each.animation().equals(name)).findFirst().orElseThrow();
        Mob mob = spawn(helper, kind, 3 + kind.width() / 2);
        later(helper, 3, () -> {
            mob.setTarget(player);
            ((Wild) mob).fight().begin(attack);
        });
        later(helper, attack.length(), () -> {
            mob.discard();
            then.run();
        });
    }

    /** Os animais aceitam o chão de Solária, e os de fogo não se queimam. */
    @GameTest(template = PLATFORM, batch = "solaria5")
    public static void solariaGroundLetsAnimalsSpawn(GameTestHelper helper) {
        BlockPos ground = helper.absolutePos(new BlockPos(2, 3, 2));
        Block[] grounds = {Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.GRASS_BLOCK};
        helper.runAfterDelay(5, () -> {
            for (Block block : grounds) {
                helper.getLevel().setBlockAndUpdate(ground, block.defaultBlockState());
                for (WildKind kind : KINDS) {
                    helper.assertTrue(!kind.temper().isAnimal() || SpawnPlacements.checkSpawnRules(ModEntities.wild(kind), helper.getLevel(),
                            MobSpawnType.NATURAL, ground.above(), helper.getLevel().random), kind + " nao aceita " + block);
                }
            }
            for (WildKind kind : KINDS) {
                helper.assertTrue(ModEntities.wild(kind).fireImmune() == (kind == WildKind.EMBER_SCORPION || kind == WildKind.FIRE_LION),
                        "fogo em " + kind);
            }
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public static void solariaFoodsRaiseMeleeDamage(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double before = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        String[] foods = {"date_sweet", "spiced_skewer", "golden_rice"};
        for (int i = 0; i < foods.length; i++) {
            ItemStack left = new ItemStack(item(foods[i])).finishUsingItem(helper.getLevel(), player);
            // Sem limpar entre elas: vale a mais forte, sem somar.
            near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1 + 0.05 * (i + 1), foods[i]);
            helper.assertTrue(i == 0 || left.is(i == 1 ? Items.STICK : Items.BOWL), "sobra de " + foods[i] + ": " + left);
        }
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(ModEffects.ZEST, 200, 9));
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1.15, "limite");
        player.removeAllEffects();
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), before, "sem o efeito");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM, batch = "solaria6")
    public static void solariaWeaponsBurnTheTarget(GameTestHelper helper) {
        withFighter(helper, item("solar_scimitar"), Items.AIR, player -> {
            for (String weapon : new String[] {"solar_scimitar", "ember_glaive"}) {
                CombatTests.equip(player, InteractionHand.MAIN_HAND, item(weapon));
                var zombie = CombatTests.zombie(helper, 3.5);
                player.attack(zombie);
                helper.assertTrue(zombie.getRemainingFireTicks() > 0 && zombie.getRemainingFireTicks() <= 40, weapon + " nao queimou por pouco tempo");
                helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, weapon + " nao gastou");
                zombie.discard();
            }
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, batch = "solaria7")
    public static void solariaGuardHitsHarderAndResistsFire(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> guard(helper, player));
    }

    private static void guard(GameTestHelper helper, ServerPlayer player) {
        double before = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float bare = burn(player);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("solaria_guard_helmet")));
        player.doTick();
        near(helper, burn(player) / bare, 0.9, "fogo com uma peca");
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item("solaria_guard_chestplate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(item("solaria_guard_leggings")));
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1 + 0.14 + 0.15, "elmo e bonus de duas pecas");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item("solaria_guard_boots")));
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.ARMOR), 21, "armadura");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1 + 0.14 + 0.15 + 0.05, "bonus do conjunto");
        near(helper, burn(player) / bare, 0.6 * (1 - 0.128), "fogo com o conjunto, somado ao corte do peitoral");
        finish(helper, player);
    }

    /** Dano de estar em chamas, que ignora a armadura. */
    private static float burn(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().onFire(), 5);
        return player.getMaxHealth() - player.getHealth();
    }
}
