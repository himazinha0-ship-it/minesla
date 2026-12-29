package dev.minesla.rpg.test;

import com.mojang.serialization.JsonOps;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.bestiary.Bestiary;
import dev.minesla.rpg.bestiary.Chapter;
import dev.minesla.rpg.bestiary.Creature;
import dev.minesla.rpg.bestiary.Creature.Stage;
import dev.minesla.rpg.bestiary.Drop;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.bestiary.Weakness;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModTags;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class BestiaryTests {
    private static final String PLATFORM = "platform";
    /** Gente e bonecos, que não são caça. */
    private static final Set<String> NOT_CREATURES = Set.of("citizen", "lost", "adventurer", "villain", "soldier", "monarch", "training_dummy");

    /** Uma criatura nova precisa de uma linha em {@code tools/bestiario.py}. */
    @GameTest(template = PLATFORM)
    public static void everyCreatureHasAPage(GameTestHelper helper) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            Creature page = Creature.of(type);
            boolean living = type.create(helper.getLevel()) instanceof LivingEntity;
            if (id.getNamespace().equals(Minesla.MOD_ID) && living && !NOT_CREATURES.contains(id.getPath())) {
                helper.assertTrue(page != null, id + " não tem página no Bestiário: falta em tools/bestiario.py");
            }
            if (page != null) {
                helper.assertTrue(living, id + " tem página, mas não é uma criatura");
                helper.assertTrue(!page.weaknesses().isEmpty(), id + " sem fraqueza");
            }
        }
        helper.assertTrue(Bestiary.pages().values().stream().noneMatch(List::isEmpty), "capítulo vazio");
        helper.succeed();
    }

    /** Cada arma do mod fere de um jeito só. */
    @GameTest(template = PLATFORM)
    public static void everyWeaponStrikesOneWay(GameTestHelper helper) {
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = item.getDefaultInstance();
            long ways = List.of("slash", "pierce", "crush").stream().filter(way -> stack.is(ModTags.item("strike/" + way))).count();
            boolean staff = item instanceof dev.minesla.rpg.magic.StaffItem;
            if (stack.is(ModTags.item("weapons")) && !staff && !Set.of("archmage_eye", "void_fragment", "unasked").contains(BuiltInRegistries.ITEM.getKey(item).getPath())) {
                helper.assertTrue(ways == 1, item + " fere de " + ways + " jeitos");
            }
            helper.assertTrue(ways <= 1, item + " fere de " + ways + " jeitos");
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void pagesFillInStages(GameTestHelper helper) {
        Creature creature = new Creature(Chapter.NEVARIA, 20, List.of(Weakness.FIRE), List.of());
        helper.assertValueEqual(creature.stage(0), Stage.UNKNOWN, "0");
        helper.assertValueEqual(creature.stage(1), Stage.MET, "1");
        helper.assertValueEqual(creature.stage(5), Stage.WEAKNESSES, "5");
        helper.assertValueEqual(creature.stage(10), Stage.DROPS, "10");
        helper.assertValueEqual(creature.stage(19), Stage.DROPS, "19");
        helper.assertValueEqual(creature.stage(20), Stage.COMPLETE, "20");
        helper.assertValueEqual(new Creature(Chapter.BOSSES, 1, List.of(), List.of()).stage(1), Stage.COMPLETE, "boss único");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void killsAreCountedSavedAndSent(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        EntityType<?> wolf = ModEntities.wild(WildKind.ICE_WOLF);
        for (int i = 0; i < 3; i++) {
            Mob mob = helper.spawnWithNoFreeWill(ModEntities.wild(WildKind.ICE_WOLF), 1, 1, 1);
            mob.hurt(helper.getLevel().damageSources().playerAttack(player), 10_000);
        }
        helper.spawnWithNoFreeWill(EntityType.COW, 1, 1, 1).hurt(helper.getLevel().damageSources().playerAttack(player), 10_000);
        Bestiary bestiary = Bestiary.get(player);
        helper.assertValueEqual(bestiary.kills(wolf), 3, "abates");
        helper.assertValueEqual(bestiary.kills(EntityType.COW), 0, "a vaca não está no livro");
        Bestiary saved = Bestiary.CODEC.parse(JsonOps.INSTANCE, Bestiary.CODEC.encodeStart(JsonOps.INSTANCE, bestiary).getOrThrow()).getOrThrow();
        helper.assertValueEqual(saved.kills(wolf), 3, "salvos");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        Bestiary.STREAM_CODEC.encode(buffer, bestiary);
        helper.assertValueEqual(Bestiary.STREAM_CODEC.decode(buffer).kills(wolf), 3, "enviados");
        StatTests.finish(helper, player);
    }

    /** Mundos que já existem: o que o jogo contou antes do Bestiário vale. */
    @GameTest(template = PLATFORM)
    public static void oldKillsCount(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        player.getStats().setValue(player, Stats.ENTITY_KILLED.get(EntityType.CREEPER), 12);
        Hunting.onLogin(new PlayerEvent.PlayerLoggedInEvent(player));
        helper.assertValueEqual(Bestiary.get(player).kills(EntityType.CREEPER), 12, "das estatísticas");
        for (int i = 0; i < 3; i++) {
            Hunting.record(player, EntityType.CREEPER);
        }
        Hunting.onLogin(new PlayerEvent.PlayerLoggedInEvent(player));
        helper.assertValueEqual(Bestiary.get(player).kills(EntityType.CREEPER), 15, "entrar de novo não apaga");
        StatTests.finish(helper, player);
    }

    private static float strike(GameTestHelper helper, ServerPlayer player, Runnable hit, Mob target) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        float before = target.getHealth();
        hit.run();
        return before - target.getHealth();
    }

    private static Mob dummy(GameTestHelper helper, EntityType<? extends Mob> type) {
        Mob target = helper.spawnWithNoFreeWill(type, 1, 1, 1);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        target.getAttribute(Attributes.ARMOR).setBaseValue(0);
        return target;
    }

    @GameTest(template = PLATFORM)
    public static void weaknessesAndCompletePagesHurtMore(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        Mob wolf = dummy(helper, ModEntities.wild(WildKind.ICE_WOLF));
        var source = helper.getLevel().damageSources().playerAttack(player);
        Runnable blow = () -> wolf.hurt(source, 10);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
        float plain = strike(helper, player, blow, wolf);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        StatTests.near(helper, strike(helper, player, blow, wolf), plain * 1.2, "corte");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        float ice = strike(helper, player, () -> MagicService.hurt(School.ICE, player, player, wolf, 10), wolf);
        StatTests.near(helper, strike(helper, player, () -> MagicService.hurt(School.FIRE, player, player, wolf, 10), wolf), ice * 1.2, "fogo");
        StatTests.near(helper, strike(helper, player, () -> MagicService.hurt(null, player, player, wolf, 10), wolf), ice, "sem escola");
        for (int i = 0; i < 20; i++) {
            Hunting.record(player, wolf.getType());
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
        StatTests.near(helper, strike(helper, player, blow, wolf), plain * 1.1, "página completa");
        StatTests.near(helper, Hunting.xp(player, wolf), 1.1, "XP");
        StatTests.finish(helper, player);
    }

    /** O boss conta para quem está na luta, mesmo que outro dê o último golpe, e não conta com {@code /kill}. */
    @GameTest(template = PLATFORM, batch = "bestiario")
    public static void bossesCountForEveryoneThere(GameTestHelper helper) {
        ServerPlayer killer = StatTests.player(helper);
        ServerPlayer friend = StatTests.player(helper);
        EntityType<?> king = ModEntities.BOSSES.get(BossKind.GOBLIN_KING).get();
        helper.spawnWithNoFreeWill(ModEntities.BOSSES.get(BossKind.GOBLIN_KING).get(), 1, 1, 1).kill();
        helper.assertValueEqual(Bestiary.get(killer).kills(king), 0, "/kill");
        var boss = helper.spawnWithNoFreeWill(ModEntities.BOSSES.get(BossKind.GOBLIN_KING).get(), 1, 1, 1);
        boss.die(helper.getLevel().damageSources().playerAttack(killer));
        helper.assertValueEqual(Bestiary.get(killer).kills(king), 1, "quem matou");
        helper.assertValueEqual(Bestiary.get(friend).kills(king), 1, "quem ajudou");
        boss.discard();
        helper.getLevel().getServer().getPlayerList().remove(friend);
        StatTests.finish(helper, killer);
    }

    @GameTest(template = PLATFORM)
    public static void completeChaptersRaiseStats(GameTestHelper helper) {
        ServerPlayer player = StatTests.player(helper);
        double health = player.getMaxHealth();
        Hunting.complete(player);
        int chapters = Chapter.values().length;
        helper.assertValueEqual(Bestiary.get(player).chapters(), chapters, "capítulos");
        StatTests.near(helper, StatService.honor(player, Stat.STRENGTH), chapters / 100.0, "força");
        StatTests.near(helper, StatService.honor(player, Stat.DEFENSE), 0, "defesa");
        StatTests.near(helper, player.getMaxHealth(), health * (1 + chapters / 100.0), "vida");
        player.setData(ModAttachments.BESTIARY, Bestiary.NEW);
        StatService.applyModifiers(player);
        StatTests.near(helper, player.getMaxHealth(), health, "vida sem capítulos");
        StatTests.finish(helper, player);
    }

    /** O livro lê as mesmas tabelas que soltam os itens. */
    @GameTest(template = PLATFORM)
    public static void dropsComeFromTheLootTables(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Bestiary.pages().forEach((chapter, types) -> types.forEach(type -> {
            List<Drop> drops = Drop.of(server, type);
            System.out.println("[drops] " + chapter + " " + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + " " + drops.stream()
                    .map(drop -> drop.item() + " " + drop.min() + "-" + drop.max() + " " + Math.round(drop.chance() * 1000) / 10.0 + "%").toList());
            helper.assertTrue(drops.stream().allMatch(drop -> drop.chance() > 0 && drop.chance() <= 1 && drop.min() <= drop.max()), type + ": " + drops);
        }));
        List<Drop> troll = Drop.of(server, ModEntities.wild(WildKind.SNOW_TROLL));
        Drop sangrite = troll.stream().filter(drop -> BuiltInRegistries.ITEM.getKey(drop.item()).getPath().equals("sangrite_ingot")).findFirst().orElseThrow();
        StatTests.near(helper, sangrite.chance(), 0.3, "chance de sangrita");
        helper.assertTrue(Drop.of(server, EntityType.WITHER).contains(new Drop(Items.NETHER_STAR, 1, 1, 1)), "estrela do Nether");
        helper.assertTrue(troll.contains(new Drop(Items.LEATHER, 2, 4, 1)), "couro do troll: " + troll);
        helper.succeed();
    }
}
