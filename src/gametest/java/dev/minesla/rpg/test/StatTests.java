package dev.minesla.rpg.test;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class StatTests {
    private static final String PLATFORM = "platform";
    private static final PlayerStats LEVEL_100 = PlayerStats.NEW.withLevel(100);

    static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = stranger(helper.getLevel());
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        return player;
    }

    static ServerPlayer stranger(ServerLevel level) {
        // O jogador simulado do Minecraft é sempre criativo e recusa pacotes de mods.
        MinecraftServer server = level.getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "teste"), false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        // Os testes medem dano exato: o crítico só acontece onde ele é o assunto.
        player.getAttribute(ModAttributes.CRIT_CHANCE).setBaseValue(0);
        return player;
    }

    static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < 0.01, what + ": esperado " + expected + ", veio " + actual);
    }

    static void finish(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void startsWithFiveHearts(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        near(helper, player.getMaxHealth(), 10, "vida maxima");
        near(helper, player.getHealth(), 10, "vida atual");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void levelsAndPoints(GameTestHelper helper) {
        PlayerStats stats = PlayerStats.NEW.withXp(PlayerStats.xpToNext(1) + PlayerStats.xpToNext(2) + 4);
        helper.assertValueEqual(stats.level(), 3, "nivel");
        helper.assertValueEqual(stats.xp(), 4, "xp que sobra");
        helper.assertValueEqual(stats.freePoints(), 4, "pontos");
        PlayerStats max = stats.withXp(Integer.MAX_VALUE);
        helper.assertValueEqual(max.level(), PlayerStats.MAX_LEVEL, "nivel maximo");
        helper.assertValueEqual(max.freePoints(), 598, "pontos no nivel maximo");
        helper.assertValueEqual(max.xp(), 0, "xp no nivel maximo");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void rejectsInvalidSpending(GameTestHelper helper) {
        helper.assertTrue(PlayerStats.NEW.spend(Map.of(Stat.MAGIC, 1)) == PlayerStats.NEW, "gastou sem ter pontos");
        helper.assertTrue(LEVEL_100.spend(Map.of(Stat.MAGIC, 151)) == LEVEL_100, "passou do maximo");
        helper.assertTrue(LEVEL_100.spend(Map.of(Stat.MAGIC, -1)) == LEVEL_100, "aceitou valor negativo");
        helper.assertTrue(LEVEL_100.spend(Map.of(Stat.MAGIC, 150, Stat.VIGOR, 49)) == LEVEL_100, "gastou mais do que tinha");
        PlayerStats spent = LEVEL_100.spend(Map.of(Stat.MAGIC, 150, Stat.VIGOR, 48));
        helper.assertValueEqual(spent.freePoints(), 0, "pontos livres");
        helper.assertValueEqual(spent.withLevel(10).spentPoints(), 0, "pontos devolvidos ao baixar o nivel");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void codecRoundTrip(GameTestHelper helper) {
        PlayerStats stats = LEVEL_100.withXp(7).spend(Map.of(Stat.DEXTERITY, 3));
        var json = PlayerStats.CODEC.encodeStart(JsonOps.INSTANCE, stats).getOrThrow();
        helper.assertValueEqual(PlayerStats.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(), stats, "progresso salvo");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void statsChangeAttributes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        PlayerStats all = PlayerStats.NEW.withBonusPoints(900).spend(Map.of(Stat.STRENGTH, 150, Stat.DEFENSE, 150,
                Stat.DEXTERITY, 150, Stat.VITALITY, 150, Stat.MAGIC, 150, Stat.VIGOR, 150));
        StatService.set(player, all);
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), damage * 6, "dano");
        near(helper, player.getAttributeValue(Attributes.ATTACK_SPEED), speed * 6, "velocidade de ataque");
        near(helper, player.getAttributeValue(ModAttributes.RESISTANCE), 5, "resistencia");
        near(helper, player.getMaxHealth(), 250, "vida");
        near(helper, player.getAttributeValue(ModAttributes.MAX_MANA), 600, "mana");
        near(helper, player.getAttributeValue(ModAttributes.SPELL_POWER), 6, "poder magico");
        near(helper, player.getAttributeValue(ModAttributes.MAX_ENERGY), 600, "energia");

        player.setHealth(250);
        StatService.set(player, all.withoutAllocation());
        near(helper, player.getMaxHealth(), 10, "vida sem pontos");
        near(helper, player.getHealth(), 10, "vida atual sem pontos");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void defenseReducesDamage(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        StatService.set(player, LEVEL_100.spend(Map.of(Stat.DEFENSE, 150)));
        // Jogadores recem-chegados ficam invulneraveis por 60 ticks.
        helper.runAfterDelay(65, () -> {
            player.doTick();
            float before = player.getHealth();
            player.invulnerableTime = 0;
            boolean hurt = player.hurt(helper.getLevel().damageSources().magic(), 6);
            if (!hurt) {
                for (int i = 0; i < 60; i++) {
                    player.tick();
                }
                before = player.getHealth();
                player.hurt(helper.getLevel().damageSources().magic(), 6);
            }
            near(helper, before - player.getHealth(), 1, "dano recebido");
            finish(helper, player);
        });
    }

    private static Multimap<Holder<Attribute>, AttributeModifier> attackSpeedOf(Item item) {
        Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
        new ItemStack(item).forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
        return modifiers;
    }

    /** Golpes de 1 de dano, um por tick, durante 20 ticks: conta quantos o alvo sentiu. */
    private static int hitsInOneSecond(GameTestHelper helper, ServerPlayer player) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        int hits = 0;
        for (int tick = 0; tick < 20; tick++) {
            zombie.setHealth(zombie.getMaxHealth());
            if (zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 1)) {
                hits++;
            }
            if (zombie.invulnerableTime > 0) {
                zombie.invulnerableTime--;
            }
        }
        zombie.discard();
        return hits;
    }

    @GameTest(template = PLATFORM)
    public static void dexterityLandsMoreHits(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        player.getAttributes().addTransientAttributeModifiers(attackSpeedOf(Items.DIAMOND_SWORD));
        helper.assertValueEqual(hitsInOneSecond(helper, player), 2, "golpes sem Destreza");
        StatService.set(player, LEVEL_100.spend(Map.of(Stat.DEXTERITY, 150)));
        helper.assertValueEqual(hitsInOneSecond(helper, player), 10, "golpes com Destreza maxima");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void progressSurvivesDeath(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        PlayerStats stats = LEVEL_100.withXp(9).spend(Map.of(Stat.VITALITY, 150));
        StatService.set(player, stats);
        player.setHealth(0);
        ServerPlayer reborn = helper.getLevel().getServer().getPlayerList()
                .respawn(player, false, Entity.RemovalReason.KILLED);
        helper.assertValueEqual(StatService.get(reborn), stats, "progresso apos a morte");
        near(helper, reborn.getMaxHealth(), 250, "vida maxima apos a morte");
        near(helper, reborn.getHealth(), 250, "vida atual apos a morte");
        finish(helper, reborn);
    }

    @GameTest(template = PLATFORM)
    public static void healthSurvivesReload(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        StatService.set(player, LEVEL_100.spend(Map.of(Stat.VITALITY, 150)));
        player.setHealth(45);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        ServerPlayer loaded = player(helper);
        loaded.load(saved);
        StatService.applyModifiers(loaded);
        helper.assertValueEqual(StatService.get(loaded), StatService.get(player), "progresso carregado");
        near(helper, loaded.getHealth(), 45, "vida carregada");
        helper.getLevel().getServer().getPlayerList().remove(player);
        finish(helper, loaded);
    }

    @GameTest(template = PLATFORM)
    public static void killingMobsGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 1000);
        helper.assertValueEqual(StatService.get(player).xp(), 13, "xp do zumbi");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void miningGivesXpOnlyOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos pos = new BlockPos(1, 1, 1);
        ItemStack pickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        helper.setBlock(pos, Blocks.DIAMOND_ORE);
        player.gameMode.destroyBlock(helper.absolutePos(pos));
        helper.assertValueEqual(StatService.get(player).xp(), 20, "xp do diamante");

        pickaxe.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        helper.setBlock(pos, Blocks.DIAMOND_ORE);
        player.gameMode.destroyBlock(helper.absolutePos(pos));
        helper.assertValueEqual(StatService.get(player).xp(), 20, "xp com toque suave");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
        helper.setBlock(pos, Blocks.DIAMOND_ORE);
        player.gameMode.destroyBlock(helper.absolutePos(pos));
        helper.assertValueEqual(StatService.get(player).xp(), 20, "xp com ferramenta errada");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void orbReturnsPoints(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack orbs = ModItems.OBLIVION_ORB.toStack(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, orbs);
        orbs.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(orbs.getCount(), 2, "orbes sem nada para devolver");
        StatService.set(player, LEVEL_100.spend(Map.of(Stat.STRENGTH, 30)));
        orbs.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(StatService.get(player).freePoints(), 198, "pontos devolvidos");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void commandsWork(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withEntity(player);
        server.getCommands().performPrefixedCommand(source, "minesla nivel @s 10");
        server.getCommands().performPrefixedCommand(source, "minesla pontos @s 5");
        server.getCommands().performPrefixedCommand(source, "minesla xp @s 3");
        PlayerStats stats = StatService.get(player);
        helper.assertValueEqual(stats.level(), 10, "nivel");
        helper.assertValueEqual(stats.freePoints(), 23, "pontos");
        helper.assertValueEqual(stats.xp(), 3, "xp");
        server.getCommands().performPrefixedCommand(source, "minesla redefinir @s");
        helper.assertValueEqual(StatService.get(player), PlayerStats.NEW, "redefinido");
        finish(helper, player);
    }
}
