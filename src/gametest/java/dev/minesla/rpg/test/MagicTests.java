package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.castTicks;
import static dev.minesla.rpg.test.CombatTests.reset;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.CombatTests.zombie;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.WeaponSkill;
import dev.minesla.rpg.gear.WeaponType;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.magic.StaffItem;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class MagicTests {
    private static final String PLATFORM = "platform";
    /** Magias que não têm a função de ferir. */
    private static final Set<Spell> HARMLESS = EnumSet.of(Spell.GLACIAL_SHIELD, Spell.TELEPORT);

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(Minesla.id(name));
    }

    @GameTest(template = PLATFORM)
    public static void staffsKnowMoreSpellsEachTier(GameTestHelper helper) {
        int[] counts = {2, 4, 5, 6};
        String[] tiers = {"apprentice", "adept", "master", "archmage"};
        for (int i = 0; i < 4; i++) {
            StaffItem staff = (StaffItem) item(tiers[i] + "_ice_staff");
            near(helper, staff.spells().size(), counts[i], "magias do " + tiers[i]);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void wheelOnlyPicksKnownSpells(GameTestHelper helper) {
        withFighter(helper, item("apprentice_fire_staff"), Items.AIR, player -> {
            ItemStack stack = player.getMainHandItem();
            StaffItem staff = (StaffItem) stack.getItem();
            helper.assertTrue(staff.selected(stack) == Spell.FIREBALL, "magia inicial");
            MagicService.select(player, 1);
            helper.assertTrue(staff.selected(stack) == Spell.FLAME_STEP, "magia escolhida");
            MagicService.select(player, 5);
            MagicService.select(player, -1);
            helper.assertTrue(staff.selected(stack) == Spell.FLAME_STEP, "magia desconhecida foi aceita");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void castingCostsManaAndRecharges(GameTestHelper helper) {
        withFighter(helper, item("apprentice_void_staff"), Items.AIR, player -> {
            float max = ManaStatus.max(player);
            near(helper, ManaStatus.current(player), max, "mana cheia");
            MagicService.cast(player, Spell.TELEPORT, 1);
            near(helper, ManaStatus.current(player), max - Spell.TELEPORT.cost(), "mana depois de conjurar");
            castTicks(player, 10);
            player.tickCount += 20;
            MagicService.cast(player, Spell.TELEPORT, 1);
            near(helper, ManaStatus.current(player), max - Spell.TELEPORT.cost(), "conjurou durante a recarga");
            finish(helper, player);
        });
    }

    /** Uma de cada vez, em lote próprio: as maiores alcançam as plataformas vizinhas. */
    @GameTest(template = PLATFORM, batch = "magias", timeoutTicks = 8000)
    public static void everySpellWorks(GameTestHelper helper) {
        whenTicking(helper, () -> withFighter(helper, item("archmage_fire_staff"), Items.AIR, player -> {
            player.getAbilities().instabuild = true;
            next(helper, player, 0);
        }));
    }

    /** O chão da plataforma fica na altura em que os testes põem o jogador; aqui ele desce um bloco e aumenta. */
    private static void arena(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(-3, 0, -3, 8, 0, 8)) {
            helper.setBlock(pos.above(), Blocks.AIR);
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    private static void next(GameTestHelper helper, ServerPlayer player, int index) {
        if (index == Spell.values().length) {
            finish(helper, player);
            return;
        }
        Spell spell = Spell.values()[index];
        arena(helper);
        reset(helper, player);
        player.tickCount += 100;
        Zombie zombie = zombie(helper, 5);
        zombie.setHealth(200);
        // Para a mira passar no peito do alvo.
        player.setXRot(8);
        MagicService.cast(player, spell, 1);
        helper.assertTrue(!MagicService.canCast(player, spell) || CombatService.canAct(player), spell + " nao comecou");
        double before = player.position().z;
        castTicks(player, spell.duration());
        later(helper, spell == Spell.BLACK_HOLE ? 125 : 60, () -> {
            if (HARMLESS.contains(spell)) {
                helper.assertTrue(spell == Spell.GLACIAL_SHIELD ? player.getAbsorptionAmount() > 0 : player.position().z > before + 1,
                        spell + " nao fez efeito");
            } else {
                helper.assertTrue(zombie.getHealth() < 200, spell + " nao feriu o alvo");
            }
            zombie.discard();
            later(helper, 110, () -> next(helper, player, index + 1));
        });
    }

    @GameTest(template = PLATFORM, batch = "habilidades", timeoutTicks = 2000)
    public static void everyWeaponSkillHurts(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAbilities().instabuild = true;
            for (WeaponType type : WeaponType.values()) {
                arena(helper);
                reset(helper, player);
                player.tickCount += 100;
                CombatTests.equip(player, InteractionHand.MAIN_HAND, item("mithril_" + type.id()));
                WeaponSkill skill = WeaponSkill.of(player.getMainHandItem());
                Zombie zombie = zombie(helper, 3.6);
                zombie.setYRot(180);
                CombatService.useSkill(player);
                Vec3 start = player.position();
                castTicks(player, 40);
                helper.assertTrue(zombie.getHealth() < 200, skill + " nao feriu o alvo");
                helper.assertTrue(type != WeaponType.DAGGER || player.position().z > start.z + 2, "a adaga foi para " + player.position().subtract(start) + ", alvo em " + zombie.position().subtract(start) + " virado para " + zombie.getYRot());
                zombie.discard();
            }
            finish(helper, player);
        });
    }
}
