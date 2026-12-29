package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.CombatStatus;
import dev.minesla.rpg.combat.OffhandCombat;
import dev.minesla.rpg.combat.WeaponSkill;
import dev.minesla.rpg.registry.ModEffects;
import dev.minesla.rpg.registry.ModGameRules;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class CombatTests {
    private static final String PLATFORM = "platform";
    /** Jogadores recém-chegados ficam invulneráveis por 60 ticks. */
    private static final int SPAWN_PROTECTION = 65;

    /** Jogador olhando para o sul (+Z), com as armas dadas, já sem a proteção de entrada. */
    static void withFighter(GameTestHelper helper, Item main, Item off,
            Consumer<ServerPlayer> test) {
        ServerPlayer player = player(helper);
        equip(player, InteractionHand.MAIN_HAND, main);
        equip(player, InteractionHand.OFF_HAND, off);
        for (int i = 0; i < SPAWN_PROTECTION; i++) {
            player.tick();
        }
        reset(helper, player);
        test.accept(player);
    }

    static void reset(GameTestHelper helper, ServerPlayer player) {
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 1.5)));
        player.setYRot(0);
        player.setXRot(0);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
    }

    static void equip(ServerPlayer player, InteractionHand hand, Item item) {
        player.setItemInHand(hand, new ItemStack(item));
        if (hand == InteractionHand.MAIN_HAND) {
            player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) ->
                    player.getAttribute(attribute).addOrUpdateTransientModifier(modifier));
        }
    }

    static Zombie zombie(GameTestHelper helper, double z) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1, z));
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        zombie.setHealth(200);
        return zombie;
    }

    private static float hurtBy(LivingEntity attacker, ServerPlayer player, float amount) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().mobAttack(attacker), amount);
        return player.getMaxHealth() - player.getHealth();
    }

    /** Avança as habilidades em andamento sem mover o jogador simulado. */
    static void castTicks(ServerPlayer player, int count) {
        for (int i = 0; i < count; i++) {
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        }
    }

    @GameTest(template = PLATFORM)
    public static void rollAvoidsHitsForAnInstant(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            Zombie zombie = zombie(helper, 3);
            near(helper, hurtBy(zombie, player, 4), 4, "dano sem roll");
            CombatService.roll(player, 90);
            near(helper, CombatStatus.energy(player), 75, "energia apos o roll");
            near(helper, hurtBy(zombie, player, 4), 0, "dano durante o roll");
            CombatService.roll(player, 90);
            near(helper, CombatStatus.energy(player), 75, "roll no meio de outro nao gasta");
            player.tickCount += 8;
            near(helper, hurtBy(zombie, player, 4), 4, "dano no fim do roll");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void rollNeedsEnergy(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            for (int i = 0; i < 6; i++) {
                CombatService.roll(player, Float.NaN);
                CombatService.roll(player, 0);
                player.tickCount += 20;
            }
            near(helper, CombatStatus.energy(player), 0, "energia depois de quatro rolls");
            near(helper, hurtBy(zombie(helper, 3), player, 4), 4, "dano sem energia para rolar");
            helper.runAfterDelay(80, () -> {
                near(helper, CombatStatus.energy(player), 50, "energia 3 segundos depois da pausa");
                finish(helper, player);
            });
        });
    }

    @GameTest(template = PLATFORM)
    public static void parryStunsTheAttacker(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            Zombie zombie = zombie(helper, 3);
            CombatService.parry(player);
            near(helper, CombatStatus.energy(player), 85, "energia do parry");
            near(helper, hurtBy(zombie, player, 6), 0, "dano no parry perfeito");
            near(helper, CombatStatus.energy(player), 100, "energia devolvida");
            helper.assertTrue(zombie.hasEffect(ModEffects.STUNNED), "zumbi deveria ficar atordoado");
            player.tickCount += 40;
            near(helper, hurtBy(zombie, player, 6), 0, "zumbi atordoado nao machuca");
            zombie.removeAllEffects();

            CombatService.parry(player);
            player.tickCount += 8;
            near(helper, hurtBy(zombie, player, 6), 3, "parry atrasado reduz metade");
            helper.assertFalse(zombie.hasEffect(ModEffects.STUNNED), "parry atrasado nao atordoa");

            player.tickCount += 40;
            player.setYRot(180);
            CombatService.parry(player);
            near(helper, hurtBy(zombie, player, 6), 6, "parry de costas nao defende");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void oneParryStopsEveryAttacker(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            CombatService.roll(player, 0);
            player.tickCount += 40;
            reset(helper, player);
            CombatService.parry(player);
            near(helper, CombatStatus.energy(player), 60, "energia depois do roll e do parry");
            for (int i = 0; i < 4; i++) {
                Zombie zombie = zombie(helper, 3);
                near(helper, hurtBy(zombie, player, 6), 0, "dano do atacante " + i);
                helper.assertTrue(zombie.hasEffect(ModEffects.STUNNED), "atacante " + i + " sem atordoar");
                zombie.discard();
            }
            near(helper, CombatStatus.energy(player), 75, "energia devolvida uma vez so");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void stunnedMobsStandStill(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.addEffect(new MobEffectInstance(ModEffects.STUNNED, 200));
        helper.runAfterDelay(10, () -> {
            Vec3 start = zombie.position();
            zombie.getNavigation().moveTo(start.x + 2, start.y, start.z + 2, 1.5);
            helper.runAfterDelay(20, () -> {
                near(helper, zombie.position().distanceTo(start), 0, "distancia andada atordoado");
                helper.succeed();
            });
        });
    }

    @GameTest(template = PLATFORM)
    public static void offhandHitsWithItsOwnWeapon(GameTestHelper helper) {
        withFighter(helper, Items.WOODEN_SWORD, Items.DIAMOND_AXE, player -> {
            Zombie zombie = zombie(helper, 3);
            double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
            near(helper, OffhandCombat.delay(player), 20, "recarga do machado de diamante");
            // Machado de diamante: 9 de dano, menos 25% por estar na mao secundaria, mais 20% porque zumbis sao fracos a corte.
            zombie.invulnerableTime = 20;
            OffhandCombat.attack(player, zombie);
            near(helper, 200 - zombie.getHealth(), 6.75 * 1.2, "dano da mao secundaria");
            helper.assertValueEqual(zombie.invulnerableTime, 20, "invulnerabilidade da outra mao");
            OffhandCombat.attack(player, zombie);
            near(helper, 200 - zombie.getHealth(), 6.75 * 1.2, "golpe antes da recarga");

            helper.assertTrue(player.getMainHandItem().is(Items.WOODEN_SWORD), "arma principal trocou de mao");
            helper.assertTrue(player.getOffhandItem().is(Items.DIAMOND_AXE), "arma secundaria trocou de mao");
            helper.assertValueEqual(player.getOffhandItem().getDamageValue(), 2, "desgaste do machado");
            helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 0, "desgaste da espada");
            near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), 4, "dano da mao principal depois");
            near(helper, player.getAttributeValue(Attributes.ATTACK_SPEED), speed, "velocidade depois");

            player.getOffhandItem().setDamageValue(player.getOffhandItem().getMaxDamage() - 1);
            player.tickCount += 30;
            OffhandCombat.attack(player, zombie);
            helper.assertTrue(player.getOffhandItem().isEmpty(), "machado gasto deveria quebrar");
            helper.assertTrue(player.getMainHandItem().is(Items.WOODEN_SWORD), "a espada deveria continuar na mao");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void offhandNeedsReachAndTwoWeapons(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.SHIELD, player -> {
            Zombie zombie = zombie(helper, 3);
            OffhandCombat.attack(player, zombie);
            near(helper, zombie.getHealth(), 200, "escudo nao ataca");
            equip(player, InteractionHand.OFF_HAND, Items.IRON_SWORD);
            zombie.moveTo(player.position().add(0, 0, 12));
            OffhandCombat.attack(player, zombie);
            near(helper, zombie.getHealth(), 200, "alvo fora do alcance");
            finish(helper, player);
        });
    }

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static int stoneLeft(GameTestHelper helper) {
        int count = 0;
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                count += helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.STONE) ? 1 : 0;
            }
        }
        return count;
    }

    private static void slam(GameTestHelper helper, ServerPlayer player) {
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 2, 0.6)));
        CombatService.useSkill(player);
        for (int i = 0; i < 14; i++) {
            player.moveTo(helper.absoluteVec(new Vec3(2.5, 2, 0.6)));
            player.setOnGround(true);
            castTicks(player, 1);
        }
        player.tickCount += 40;
    }

    @GameTest(template = PLATFORM)
    public static void groundSlamBreaksTerrainButNotProtectedBlocks(GameTestHelper helper) {
        withFighter(helper, Items.IRON_AXE, Items.AIR, player -> {
            floor(helper);
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.CHEST);
            helper.setBlock(new BlockPos(1, 1, 2), Blocks.BEDROCK);
            helper.setBlock(new BlockPos(3, 1, 2), Blocks.DIAMOND_ORE);
            Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 2, 2.8));
            zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
            slam(helper, player);
            helper.assertTrue(stoneLeft(helper) < 20, "o chao deveria quebrar, sobraram " + stoneLeft(helper));
            helper.assertBlockPresent(Blocks.CHEST, new BlockPos(2, 1, 3));
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(1, 1, 2));
            helper.assertBlockPresent(Blocks.DIAMOND_ORE, new BlockPos(3, 1, 2));
            helper.assertTrue(zombie.getHealth() < 10, "zumbi com vida " + zombie.getHealth());
            near(helper, CombatStatus.energy(player), 50, "energia da habilidade");
            helper.assertTrue(CombatStatus.cooldown(player, WeaponSkill.GROUND_SLAM) > 0, "deveria estar em recarga");
            helper.assertTrue(CombatService.usableSkill(player) == null, "habilidade em recarga");
            helper.killAllEntities();
            finish(helper, player);
        });
    }

    /** Em um lote próprio, porque a regra vale para o mundo inteiro. */
    @GameTest(template = PLATFORM, batch = "gamerule")
    public static void gameRuleStopsBlockBreaking(GameTestHelper helper) {
        var rule = helper.getLevel().getGameRules().getRule(ModGameRules.SKILLS_BREAK_BLOCKS);
        var server = helper.getLevel().getServer();
        withFighter(helper, Items.IRON_AXE, Items.AIR, player -> {
            floor(helper);
            rule.set(false, server);
            try {
                slam(helper, player);
                helper.assertValueEqual(stoneLeft(helper), 25, "blocos com a regra desligada");
            } finally {
                rule.set(true, server);
            }
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void whirlwindHitsAroundAndScalesWithStrength(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            StatService.set(player, PlayerStats.NEW.withLevel(100).spend(Map.of(Stat.STRENGTH, 150)));
            Zombie front = zombie(helper, 3);
            Zombie back = zombie(helper, 0.3);
            CombatService.useSkill(player);
            castTicks(player, 14);
            // Espada de ferro 6, vezes 6 pela Forca maxima, vezes 0,7 por giro, tres giros, mais 20% da fraqueza a corte.
            near(helper, 200 - front.getHealth(), 6 * 6 * 0.7 * 3 * 1.2, "dano na frente");
            near(helper, 200 - back.getHealth(), 6 * 6 * 0.7 * 3 * 1.2, "dano atras");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void stormDashPiercesOnce(GameTestHelper helper) {
        withFighter(helper, Items.TRIDENT, Items.AIR, player -> {
            Zombie zombie = zombie(helper, 3);
            CombatService.useSkill(player);
            castTicks(player, 10);
            near(helper, 200 - zombie.getHealth(), 9 * 1.2, "dano da perfuracao");
            helper.assertTrue(player.getDeltaMovement().z > 0.8, "deveria avancar para o sul");
            finish(helper, player);
        });
    }
}
