package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.NevariaTests.spawn;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.entity.WitchFlask;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModEffects;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class UmbraliaTests {
    private static final String PLATFORM = "platform";
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.VIOLET_DEER, WildKind.MARSH_WITCH));

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(Minesla.id(name));
    }

    @GameTest(template = PLATFORM, batch = "umbralia1", timeoutTicks = 6000)
    public static void attacksHurtAndCanBeParried(GameTestHelper helper) {
        NevariaTests.attacksHurtAndCanBeParried(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "umbralia2", timeoutTicks = 3000)
    public static void temperDecidesWhoIsAttacked(GameTestHelper helper) {
        NevariaTests.temperDecides(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "umbralia3", timeoutTicks = 1200)
    public static void animalsBreedAndEverythingHasLoot(GameTestHelper helper) {
        NevariaTests.breedAndLoot(helper, KINDS, Items.SWEET_BERRIES, Items.RABBIT, Items.SPIDER_EYE, Items.RED_MUSHROOM);
    }

    /** A árvore dorme até alguém chegar perto, o caracol se fecha na casca e a aranha some e volta. */
    @GameTest(template = PLATFORM, batch = "umbralia4", timeoutTicks = 1200)
    public static void someOfThemHide(GameTestHelper helper) {
        BossTests.floor(helper, 18);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            Mob snail = spawn(helper, WildKind.GIANT_SNAIL, 12);
            Mob tree = spawn(helper, WildKind.AWAKENED_TREE, 15);
            later(helper, 40, () -> {
                helper.assertTrue(((Wild) tree).isHidden() && tree.getTarget() == null, "a arvore acordou sozinha");
                snail.hurt(snail.damageSources().playerAttack(player), 5);
                helper.assertTrue(((Wild) snail).isHidden(), "o caracol nao se escondeu");
                snail.invulnerableTime = 0;
                snail.hurt(snail.damageSources().playerAttack(player), 5);
                near(helper, snail.getHealth(), snail.getMaxHealth() - 6, "a casca nao protegeu");
                tree.teleportTo(player.getX(), player.getY(), player.getZ() + 5);
            });
            // O jogo procura alvos por sorteio: com pouco tempo, às vezes a árvore nem chega a procurar.
            later(helper, 140, () -> helper.assertTrue(!((Wild) tree).isHidden() && tree.getTarget() == player, "a arvore nao acordou"));
            later(helper, 145, tree::discard);
            later(helper, 150, () -> {
                helper.assertFalse(((Wild) snail).isHidden(), "o caracol nao saiu da casca");
                snail.discard();
                Mob spider = spawn(helper, WildKind.SHADOW_SPIDER, 6);
                spider.setTarget(player);
                ((Wild) spider).fight().begin(WildAttacks.of(WildKind.SHADOW_SPIDER).get(1));
                later(helper, 14, () -> helper.assertTrue(((Wild) spider).isHidden(), "a aranha nao sumiu"));
                later(helper, 32, () -> {
                    helper.assertFalse(((Wild) spider).isHidden(), "a aranha nao voltou");
                    spider.discard();
                    finish(helper, player);
                });
            });
        }));
    }

    @GameTest(template = PLATFORM, batch = "umbralia5", timeoutTicks = 400)
    public static void eachFlaskHasItsOwnEffect(GameTestHelper helper) {
        BossTests.floor(helper, 10);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            Mob witch = spawn(helper, WildKind.MARSH_WITCH, 6);
            witch.setNoAi(true);
            float before = ManaStatus.current(player);
            for (WitchFlask.Brew brew : WitchFlask.Brew.values()) {
                later(helper, 5 + brew.ordinal() * 25, () -> WitchFlask.toss(witch, brew, player, 1));
            }
            later(helper, 25, () -> helper.assertTrue(player.hasEffect(MobEffects.POISON), "sem veneno"));
            later(helper, 50, () -> helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "sem lama"));
            later(helper, 75, () -> {
                helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "sem nevoa");
                helper.assertTrue(ManaStatus.current(player) < before * 0.9F, "a nevoa nao bebeu mana");
                witch.discard();
                finish(helper, player);
            });
        }));
    }

    @GameTest(template = PLATFORM, batch = "umbralia6")
    public static void animalsAcceptTheGroundOfUmbralia(GameTestHelper helper) {
        BlockPos ground = helper.absolutePos(new BlockPos(2, 3, 2));
        Block[] floors = {Blocks.GRASS_BLOCK, Blocks.MYCELIUM, Blocks.PODZOL, Blocks.MUD, Blocks.MOSS_BLOCK};
        helper.getLevel().setBlockAndUpdate(ground, floors[0].defaultBlockState());
        helper.runAfterDelay(5, () -> {
            for (Block floor : floors) {
                helper.getLevel().setBlockAndUpdate(ground, floor.defaultBlockState());
                for (WildKind kind : KINDS) {
                    helper.assertTrue(!kind.temper().isAnimal() || NevariaTests.allowed(helper, kind, ground.above()), kind + " nao aceita " + floor);
                }
            }
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public static void foodsRaiseManaUpToFifteenPercent(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double before = player.getAttributeValue(ModAttributes.MAX_MANA);
        String[] foods = {"purple_jelly", "berry_wine", "mushroom_soup"};
        for (int i = 0; i < foods.length; i++) {
            player.removeAllEffects();
            player.setTicksFrozen(100);
            ItemStack left = new ItemStack(item(foods[i])).finishUsingItem(helper.getLevel(), player);
            near(helper, player.getAttributeValue(ModAttributes.MAX_MANA) / before - 1, 0.05 * (i + 1), foods[i]);
            helper.assertTrue(player.getActiveEffects().size() == 1 && player.getTicksFrozen() == 100, "outro efeito com " + foods[i]);
            helper.assertTrue(i == 0 || left.is(i == 1 ? item("crystal_goblet") : Items.BOWL), "sobra de " + foods[i] + ": " + left);
        }
        player.addEffect(new MobEffectInstance(ModEffects.LUCIDITY, 200, 9));
        near(helper, player.getAttributeValue(ModAttributes.MAX_MANA) / before, 1.15, "limite");
        player.removeAllEffects();
        near(helper, player.getAttributeValue(ModAttributes.MAX_MANA), before, "sem o efeito");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM, batch = "umbralia7")
    public static void scythePullsAndDaggerHurtsMoreFromBehind(GameTestHelper helper) {
        withFighter(helper, item("umbral_scythe"), Items.AIR, player -> {
            var zombie = CombatTests.zombie(helper, 4.5);
            player.attack(zombie);
            helper.assertTrue(zombie.getDeltaMovement().z < -0.1, "a foice nao puxou: " + zombie.getDeltaMovement());
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "a foice nao gastou");
            zombie.discard();
            float[] damage = new float[2];
            for (int i = 0; i < 2; i++) {
                var target = CombatTests.zombie(helper, 3.5);
                // De frente para quem bate e, depois, de costas.
                target.setYBodyRot(i == 0 ? 180 : 0);
                damage[i] = item("nightfang").getAttackDamageBonus(target, 6, player.damageSources().playerAttack(player));
                target.discard();
            }
            near(helper, damage[0], 0, "bonus pela frente");
            near(helper, damage[1], 3, "bonus pelas costas");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void guardSetFeedsMagic(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double mana = player.getAttributeValue(ModAttributes.MAX_MANA);
        double power = player.getAttributeValue(ModAttributes.SPELL_POWER);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < slots.length; i++) {
            player.setItemSlot(slots[i], new ItemStack(item("umbralia_guard_" + pieces[i])));
        }
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.ARMOR), 18, "armadura");
        near(helper, player.getAttributeValue(ModAttributes.MAX_MANA) - mana, 80 + 48 * 2 + 100, "mana");
        near(helper, player.getAttributeValue(ModAttributes.SPELL_POWER) - power, 0.09 + 0.14, "poder magico");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.doTick();
        near(helper, player.getAttributeValue(ModAttributes.MAX_MANA) - mana, 80 + 48 * 2 + 100, "duas pecas ainda valem");
        near(helper, player.getAttributeValue(ModAttributes.SPELL_POWER) - power, 0, "sem o elmo e o conjunto");
        finish(helper, player);
    }
}
