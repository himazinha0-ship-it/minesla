package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.Artifact;
import dev.minesla.rpg.artifact.ArtifactItem;
import dev.minesla.rpg.artifact.ArtifactMenu;
import dev.minesla.rpg.artifact.ArtifactQuality;
import dev.minesla.rpg.artifact.ArtifactSet;
import dev.minesla.rpg.artifact.ArtifactSlot;
import dev.minesla.rpg.artifact.ArtifactStat;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.combat.Criticals;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class ArtifactTests {
    private static final String PLATFORM = "platform";
    private static final int HOTBAR = Artifacts.SLOTS + ArtifactMenu.TRAY + 27;

    /** Um artefato sem substatus, para as contas serem exatas. */
    private static ItemStack plain(ArtifactSet set, ArtifactSlot slot, ArtifactStat main, int level) {
        return Artifacts.create(set, slot, new Artifact(ArtifactQuality.LEGENDARY, main, 1, List.of(), level, 0));
    }

    private static List<ItemStack> wearing(ArtifactSet... sets) {
        List<ItemStack> worn = new ArrayList<>(Artifacts.NONE);
        for (int i = 0; i < sets.length; i++) {
            // Energia não entra em nenhuma conta dos testes.
            worn.set(i, plain(sets[i], ArtifactSlot.values()[i], ArtifactStat.ENERGY, 1));
        }
        return worn;
    }

    private static List<ItemStack> four(ArtifactSet set) {
        return wearing(set, set, set, set);
    }

    @GameTest(template = PLATFORM)
    public static void rollsStayInsideTheRules(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7);
        int[] caps = {3, 5, 10, 15};
        for (int i = 0; i < 4000; i++) {
            ArtifactQuality quality = ArtifactQuality.values()[i % 4];
            ArtifactSet set = ArtifactSet.values()[i % 10];
            ArtifactSlot slot = ArtifactSlot.values()[i % 5];
            Artifact fresh = Artifact.roll(set, slot, quality, random);
            helper.assertTrue(fresh.level() == 1 && fresh.subs().size() >= 3 && fresh.subs().size() <= 5, "sorteio fora da regra");
            helper.assertTrue(slot.ordinal() > 1 || !fresh.main().isPercent(), "os dois primeiros lugares sao de valor fixo");
            long distinct = fresh.subs().stream().map(Artifact.Sub::stat).distinct().filter(stat -> stat != fresh.main()).count();
            helper.assertValueEqual((int) distinct, fresh.subs().size(), "substatus repetido");
            Artifact top = fresh.withXp(1_000_000, random);
            helper.assertValueEqual(top.level(), caps[quality.ordinal()], "nivel maximo de " + quality);
            helper.assertValueEqual(top.subs().stream().mapToInt(Artifact.Sub::steps).sum(), top.level() / 3, "um passo a cada 3 niveis");
            helper.assertTrue(!top.main().isPercent() || top.mainValue() <= ArtifactStat.MAX_PERCENT, "principal passou de 65%");
            for (Artifact.Sub sub : top.subs()) {
                helper.assertTrue(!sub.stat().isPercent() || sub.value() <= ArtifactStat.MAX_PERCENT, "substatus passou de 65%");
            }
        }
        Artifact.Sub crit = new Artifact.Sub(ArtifactStat.CRIT_CHANCE, 0.02, 2);
        near(helper, crit.value() * 100, 6, "2% que cresce duas vezes vira 6%");
        near(helper, new Artifact.Sub(ArtifactStat.CRIT_DAMAGE, 0.2, 5).value(), 0.65, "teto do substatus");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void dungeonsGiveByRank(GameTestHelper helper) {
        RandomSource random = RandomSource.create(11);
        for (GuildRank rank : GuildRank.values()) {
            int legendary = 0;
            for (int i = 0; i < 400; i++) {
                List<ItemStack> found = Artifacts.forDungeon(random, rank);
                int best = (int) found.stream().filter(stack -> ArtifactItem.data(stack).quality() == ArtifactQuality.LEGENDARY).count();
                helper.assertTrue(!found.isEmpty() && found.size() <= 5, "quantidade no rank " + rank);
                helper.assertTrue(rank != GuildRank.S || best >= 2 && best <= 4, "o rank S garante de 2 a 4 lendarios, veio " + best);
                legendary += best;
            }
            helper.assertTrue(rank.ordinal() >= GuildRank.A.ordinal() ? legendary > 0 : legendary == 0, "lendarios no rank " + rank + ": " + legendary);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void bonusesAddUp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Artifacts.wear(player, List.of(plain(ArtifactSet.DUSK, ArtifactSlot.BROOCH, ArtifactStat.HEARTS, 15),
                plain(ArtifactSet.DUSK, ArtifactSlot.RING, ArtifactStat.DAMAGE, 15),
                plain(ArtifactSet.MOUNTAIN, ArtifactSlot.AMULET, ArtifactStat.DAMAGE_PERCENT, 15),
                plain(ArtifactSet.MOUNTAIN, ArtifactSlot.BRACELET, ArtifactStat.MANA_REGEN, 1),
                plain(ArtifactSet.EMBER, ArtifactSlot.RELIC, ArtifactStat.CRIT_DAMAGE, 15)));
        near(helper, player.getMaxHealth(), 40.8, "vida: 10 + 24, mais 20% de 2 pecas da Montanha");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), (damage + 3) * 1.8, "dano: 65% e 15% de 2 pecas do Crepusculo");
        near(helper, player.getAttributeValue(ModAttributes.MANA_REGEN), 1.13, "regeneracao no nivel 1");
        near(helper, player.getAttributeValue(ModAttributes.CRIT_DAMAGE), 1.15, "dano critico");
        Artifacts.wear(player, four(ArtifactSet.DUSK));
        near(helper, player.getAttributeValue(ModAttributes.CRIT_CHANCE), 0.1, "chance com 4 pecas");
        near(helper, player.getAttributeValue(ModAttributes.CRIT_DAMAGE), 0.7, "dano critico com 4 pecas");
        Artifacts.wear(player, Artifacts.NONE);
        near(helper, player.getMaxHealth(), 10, "vida sem artefatos");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), damage, "dano sem artefatos");
        finish(helper, player);
    }

    private static float hit(ServerPlayer player, LivingEntity target, float amount, boolean magic) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        if (magic) {
            MagicService.hurt(player, player, target, amount);
        } else {
            target.hurt(player.damageSources().playerAttack(player), amount);
        }
        return target.getMaxHealth() - target.getHealth();
    }

    private static LivingEntity dummy(GameTestHelper helper) {
        // Sem armadura e com vida de sobra, para medir o dano sem descontos.
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        return target;
    }

    @GameTest(template = PLATFORM)
    public static void criticalsFollowTheChance(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        LivingEntity target = dummy(helper);
        near(helper, hit(player, target, 10, false), 10, "sem critico");
        Criticals.forceNext(player);
        near(helper, hit(player, target, 10, false), 15, "critico garantido");
        helper.assertTrue(Criticals.wasCritical(player), "nao avisou do critico");
        near(helper, hit(player, target, 10, false), 10, "o garantido vale uma vez so");
        player.getAttribute(ModAttributes.CRIT_CHANCE).setBaseValue(1);
        player.getAttribute(ModAttributes.CRIT_DAMAGE).setBaseValue(1.2);
        near(helper, hit(player, target, 10, true), 22, "critico de magia");
        player.getAttribute(ModAttributes.CRIT_CHANCE).setBaseValue(0.3);
        long criticals = IntStream.range(0, 2000).filter(i -> hit(player, target, 10, false) > 11).count();
        helper.assertTrue(criticals > 500 && criticals < 700, "30% de chance deu " + criticals + " em 2000");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void jumpingIsNotCritical(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        LivingEntity target = dummy(helper);
        target.setHealth(1000);
        player.attackStrengthTicker = 1000;
        player.setOnGround(false);
        player.fallDistance = 1.5F;
        player.attack(target);
        near(helper, 1000 - target.getHealth(), player.getAttributeValue(Attributes.ATTACK_DAMAGE), "golpe caindo");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void fourPiecePowers(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        // O conjunto do Caçador dá chance de crítico; aqui só valem os garantidos.
        player.getAttribute(ModAttributes.CRIT_CHANCE).addTransientModifier(
                new AttributeModifier(Minesla.id("no_luck"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        LivingEntity target = dummy(helper);
        Artifacts.wear(player, four(ArtifactSet.HUNTER));
        near(helper, hit(player, target, 10, false), 14, "Cacador contra vida cheia");
        Artifacts.wear(player, four(ArtifactSet.MOUNTAIN));
        player.setHealth(1);
        near(helper, hit(player, target, 10, false), 13.5, "Montanha com pouca vida");
        Artifacts.wear(player, four(ArtifactSet.BLOOD_PACT));
        player.setHealth(1);
        hit(player, target, 40, false);
        near(helper, player.getHealth(), 3, "Pacto de Sangue cura 5%");
        hit(player, target, 40, false);
        near(helper, player.getHealth(), 3, "e so uma vez por segundo");
        Artifacts.wear(player, four(ArtifactSet.TIDE));
        near(helper, hit(player, target, 100, true), 106.25, "Mare com 125 de mana");
        Artifacts.wear(player, four(ArtifactSet.EMBER));
        Criticals.forceNext(player);
        hit(player, target, 10, false);
        helper.assertTrue(target.isOnFire(), "a Brasa nao pos fogo");
        near(helper, hit(player, target, 10, false), 13, "Brasa contra quem queima");
        target.clearFire();
        Artifacts.wear(player, four(ArtifactSet.STORM));
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        Criticals.forceNext(player);
        hit(player, target, 10, false);
        near(helper, player.getAttributeValue(Attributes.ATTACK_SPEED), speed / 1.12 * 1.37, "Tempestade depois de um critico");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void survivesDeathAndReload(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<ItemStack> worn = new ArrayList<>(Artifacts.NONE);
        worn.set(0, plain(ArtifactSet.DUSK, ArtifactSlot.BROOCH, ArtifactStat.HEARTS, 15));
        worn.set(4, Artifacts.random(RandomSource.create(3), ArtifactQuality.EPIC));
        Artifacts.wear(player, worn);
        double health = player.getMaxHealth();
        player.setHealth(30);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        ServerPlayer loaded = player(helper);
        loaded.load(saved);
        helper.assertTrue(ItemStack.listMatches(Artifacts.worn(loaded), worn), "artefatos carregados");
        near(helper, loaded.getHealth(), 30, "vida carregada");
        helper.getLevel().getServer().getPlayerList().remove(loaded);
        player.setHealth(0);
        ServerPlayer reborn = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        helper.assertTrue(ItemStack.listMatches(Artifacts.worn(reborn), worn), "artefatos apos a morte");
        near(helper, reborn.getMaxHealth(), health, "vida apos a morte");
        finish(helper, reborn);
    }

    @GameTest(template = PLATFORM)
    public static void menuEquipsAndImproves(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getInventory().setItem(0, plain(ArtifactSet.DUSK, ArtifactSlot.RING, ArtifactStat.DAMAGE, 1));
        player.getInventory().setItem(1, plain(ArtifactSet.DUSK, ArtifactSlot.RING, ArtifactStat.DAMAGE, 1));
        ArtifactMenu menu = new ArtifactMenu(1, player.getInventory());
        player.containerMenu = menu;
        menu.clicked(HOTBAR, 0, ClickType.QUICK_MOVE, player);
        helper.assertFalse(Artifacts.worn(player).get(1).isEmpty(), "nao equipou");
        menu.clicked(HOTBAR + 1, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(player.getInventory().isEmpty() && menu.trayWorth() == 800, "o segundo anel devia ir para a bandeja");

        helper.assertFalse(menu.clickMenuButton(player, ArtifactMenu.FEED), "melhorou um lugar vazio");
        menu.clickMenuButton(player, 1);
        menu.clickMenuButton(player, ArtifactMenu.FEED);
        Artifact ring = Artifacts.worn(player).get(1).get(ModComponents.ARTIFACT);
        helper.assertTrue(ring.level() == 7 && ring.xp() == 140 && menu.trayWorth() == 0, "800 de XP deu nivel " + ring.level() + " e " + ring.xp());

        player.giveExperienceLevels(10);
        int before = ArtifactMenu.experience(player);
        helper.assertValueEqual(before, 160, "XP do jogo no nivel 10");
        menu.clickMenuButton(player, ArtifactMenu.SPEND_XP);
        helper.assertValueEqual(Artifacts.worn(player).get(1).get(ModComponents.ARTIFACT).level(), 8, "nivel com XP do jogo");
        helper.assertValueEqual(ArtifactMenu.experience(player), 120, "XP que sobrou");
        menu.clickMenuButton(player, ArtifactMenu.SPEND_XP);
        Artifact partial = Artifacts.worn(player).get(1).get(ModComponents.ARTIFACT);
        helper.assertTrue(partial.level() == 8 && partial.xp() == 120 && ArtifactMenu.experience(player) == 0, "XP que nao fecha um nivel");
        helper.assertFalse(menu.clickMenuButton(player, ArtifactMenu.SPEND_XP), "melhorou sem XP");

        // Tirar do lugar tira o bônus na hora; sair com algo na bandeja devolve ao inventário.
        menu.clicked(1, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(Artifacts.worn(player).get(1).isEmpty(), "continuou equipado");
        ItemStack back = player.getInventory().items.stream().filter(stack -> !stack.isEmpty()).findFirst().orElseThrow();
        int slot = player.getInventory().findSlotMatchingItem(back);
        menu.clicked(slot < 9 ? HOTBAR + slot : HOTBAR - 27 + slot - 9, 0, ClickType.PICKUP, player);
        menu.clicked(Artifacts.SLOTS, 0, ClickType.PICKUP, player);
        helper.assertTrue(player.getInventory().isEmpty() && menu.trayWorth() > 800, "bandeja");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertFalse(player.getInventory().isEmpty(), "a bandeja se perdeu ao sair do jogo");
        helper.succeed();
    }
}
