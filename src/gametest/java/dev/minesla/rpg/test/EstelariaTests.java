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
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModEffects;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class EstelariaTests {
    private static final String PLATFORM = "platform";
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.DRIFTING_JELLYFISH, WildKind.STAR_WHALE));

    @GameTest(template = PLATFORM, batch = "estelaria1", timeoutTicks = 6000)
    public static void estelariaAttacksHurtAndCanBeParried(GameTestHelper helper) {
        NevariaTests.attacksHurtAndCanBeParried(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "estelaria2", timeoutTicks = 3000)
    public static void estelariaTempersAreRespected(GameTestHelper helper) {
        NevariaTests.temperDecides(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "estelaria3", timeoutTicks = 1200)
    public static void estelariaAnimalsBreedAndEverythingHasLoot(GameTestHelper helper) {
        NevariaTests.breedAndLoot(helper, KINDS, Items.CHORUS_FRUIT);
    }

    /** A baleia ignora quem não a fere, revida depois e, no mergulho, fica ao alcance de quem está no chão. */
    @GameTest(template = PLATFORM, batch = "estelaria4", timeoutTicks = 1200)
    public static void whaleFightsBackWithinReach(GameTestHelper helper) {
        BossTests.floor(helper, 18);
        whenTicking(helper, () -> withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            Mob whale = spawn(helper, WildKind.STAR_WHALE, 11);
            later(helper, 5, () -> whale.hurt(whale.damageSources().playerAttack(player), 1));
            later(helper, 12, () -> {
                helper.assertTrue(whale.getTarget() == player, "a baleia nao revidou");
                WildAttack dive = WildAttacks.of(WildKind.STAR_WHALE).stream().filter(each -> each.animation().equals("dive")).findFirst().orElseThrow();
                ((Wild) whale).fight().begin(dive);
            });
            int[] reachable = {0};
            for (int tick = 13; tick < 112; tick++) {
                later(helper, tick, () -> {
                    reset(helper, player);
                    player.setHealth(player.getMaxHealth());
                    // Basta andar até ela: conta a altura, não a distância.
                    if (whale.getY() - player.getY() < 1.5) {
                        reachable[0]++;
                    }
                });
            }
            later(helper, 112, () -> {
                helper.assertTrue(reachable[0] >= 40, "so " + reachable[0] + " ticks ao alcance de quem esta no chao");
                whale.discard();
                finish(helper, player);
            });
        }));
    }

    /** O caçador some, muda de lugar e escurece a vista de quem acerta. */
    @GameTest(template = PLATFORM, batch = "estelaria5", timeoutTicks = 400)
    public static void hunterVanishesAndReappearsNearby(GameTestHelper helper) {
        BossTests.floor(helper, 14);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            Mob hunter = spawn(helper, WildKind.ECLIPSE_HUNTER, 11);
            WildAttack eclipse = WildAttacks.of(WildKind.ECLIPSE_HUNTER).stream().filter(each -> each.animation().equals("eclipse")).findFirst().orElseThrow();
            later(helper, 3, () -> {
                hunter.setTarget(player);
                ((Wild) hunter).fight().begin(eclipse);
            });
            boolean[] hidden = {false};
            for (int tick = 4; tick < 45; tick++) {
                later(helper, tick, () -> {
                    hidden[0] |= ((Wild) hunter).isHidden();
                    reset(helper, player);
                });
            }
            later(helper, 45, () -> {
                helper.assertTrue(hidden[0] && !((Wild) hunter).isHidden(), "nao sumiu ou nao voltou");
                helper.assertTrue(hunter.distanceTo(player) < 5, "voltou longe: " + hunter.distanceTo(player));
                helper.assertTrue(player.hasEffect(MobEffects.DARKNESS), "nao escureceu a vista");
                hunter.discard();
                finish(helper, player);
            });
        }));
    }

    /**
     * No End de verdade: nas ilhas de fora os três têm onde nascer, na central nenhum; e quem voa é erguido de volta quando está sobre o vazio,
     * em vez de cair, mesmo atordoado.
     */
    @GameTest(template = PLATFORM, batch = "estelaria6", timeoutTicks = 1200)
    public static void outerIslandsHoldThem(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null, "sem End");
        int[] allowed = new int[KINDS.size()];
        int land = 0;
        BlockPos.MutableBlockPos edge = new BlockPos.MutableBlockPos();
        BlockPos gap = null;
        for (int chunkX = 70; chunkX < 110; chunkX += 2) {
            for (int chunkZ = 0; chunkZ < 6; chunkZ += 2) {
                end.getChunk(chunkX, chunkZ);
                BlockPos pos = edge.set(chunkX * 16 + 8, 0, chunkZ * 16 + 8).immutable();
                int top = end.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
                if (top <= end.getMinBuildHeight()) {
                    gap = gap == null ? pos : gap;
                    continue;
                }
                land++;
                for (int i = 0; i < allowed.length; i++) {
                    allowed[i] += tries(end, ModEntities.wild(KINDS.get(i)), pos.atY(top));
                }
            }
        }
        System.out.println("[estelaria] colunas com chao: " + land + ", nascimentos possiveis de 60 por coluna: " + Arrays.toString(allowed));
        for (int i = 0; i < allowed.length; i++) {
            helper.assertTrue(allowed[i] > 0, KINDS.get(i) + " nao tem onde nascer");
        }
        for (int x = 0; x < 60; x += 5) {
            end.getChunk(x >> 4, 5);
            BlockPos pos = new BlockPos(x, end.getHeight(Heightmap.Types.MOTION_BLOCKING, x, 80), 80);
            for (WildKind kind : KINDS) {
                helper.assertTrue(tries(end, ModEntities.wild(kind), pos) == 0, kind + " nasceu na ilha do reino");
            }
        }
        helper.assertTrue(gap != null, "nenhum vazio na amostra");
        overTheVoid(helper, end, gap);
    }

    private static void overTheVoid(GameTestHelper helper, ServerLevel end, BlockPos gap) {
        end.setChunkForced(gap.getX() >> 4, gap.getZ() >> 4, true);
        List<Mob> flyers = List.of(ModEntities.wild(WildKind.DRIFTING_JELLYFISH).create(end), ModEntities.wild(WildKind.STAR_WHALE).create(end));
        for (Mob mob : flyers) {
            mob.setPersistenceRequired();
            mob.moveTo(gap.getX() + 0.5, 25, gap.getZ() + 0.5, 0, 0);
            end.addFreshEntity(mob);
            mob.addEffect(new MobEffectInstance(ModEffects.STUNNED, 60));
        }
        // O bloco forçado pode levar alguns ticks para começar a rodar.
        later(helper, 400, () -> {
            for (Mob mob : flyers) {
                helper.assertTrue(mob.isAlive() && mob.tickCount > 100, mob + " nao rodou: " + mob.tickCount);
                helper.assertTrue(mob.getY() > 45, mob + " ficou embaixo das ilhas: " + mob.position());
                mob.discard();
            }
            end.setChunkForced(gap.getX() >> 4, gap.getZ() >> 4, false);
            helper.succeed();
        });
    }

    private static <T extends Mob> int tries(ServerLevel level, EntityType<T> type, BlockPos pos) {
        int allowed = 0;
        for (int i = 0; i < 60; i++) {
            if (SpawnPlacements.isSpawnPositionOk(type, level, pos) && SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, pos, level.random)
                    && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                allowed++;
            }
        }
        return allowed;
    }

    @GameTest(template = PLATFORM)
    public static void estelariaFoodsSlowTheFall(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        String[] foods = {"star_fruit", "nectar", "moon_cake"};
        int[] minutes = {1, 3, 5};
        for (int i = 0; i < foods.length; i++) {
            player.removeAllEffects();
            ItemStack left = new ItemStack(item(foods[i])).finishUsingItem(helper.getLevel(), player);
            helper.assertTrue(player.getActiveEffects().size() == 1 && player.hasEffect(MobEffects.SLOW_FALLING), "efeito de " + foods[i]);
            near(helper, player.getEffect(MobEffects.SLOW_FALLING).getDuration(), minutes[i] * 1200, "duracao de " + foods[i]);
            helper.assertTrue(i != 1 || left.is(Items.GLASS_BOTTLE), "sobra de " + foods[i] + ": " + left);
        }
        player.removeAllEffects();
        finish(helper, player);
    }

    @GameTest(template = PLATFORM, batch = "estelaria7")
    public static void rapierHurriesAndScytheWeakens(GameTestHelper helper) {
        withFighter(helper, item("astral_rapier"), Items.AIR, player -> {
            for (String weapon : new String[] {"astral_rapier", "eclipse_scythe"}) {
                CombatTests.equip(player, InteractionHand.MAIN_HAND, item(weapon));
                var zombie = CombatTests.zombie(helper, 3.5);
                player.attack(zombie);
                boolean marked = weapon.equals("astral_rapier") ? player.hasEffect(MobEffects.MOVEMENT_SPEED) : zombie.hasEffect(MobEffects.WEAKNESS);
                helper.assertTrue(marked, weapon + " nao deixou efeito");
                helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, weapon + " nao gastou");
                zombie.discard();
            }
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void estelariaGuardIsMadeToMove(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double speed = player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        double before = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed;
        double fall = player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("estelaria_guard_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item("estelaria_guard_chestplate")));
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed - before, 0.12, "velocidade com duas pecas");
        near(helper, player.getAttributeValue(ModAttributes.DAMAGE_CUT), 0.152, "corte do peitoral");
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(item("estelaria_guard_leggings")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item("estelaria_guard_boots")));
        player.doTick();
        near(helper, player.getAttributeValue(Attributes.ARMOR), 24, "armadura");
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed - before, 0.12 + 0.08 + 0.1, "velocidade com o conjunto e as botas");
        near(helper, player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) - fall, 10, "queda segura");
        finish(helper, player);
    }
}
