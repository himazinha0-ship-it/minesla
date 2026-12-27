package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.CombatTests.castTicks;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.CombatTests.zombie;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.CombatStatus;
import dev.minesla.rpg.combat.WeaponSkill;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.enchant.EnchantBooks;
import dev.minesla.rpg.enchant.EnchantCombat;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.entity.SpellZone;
import dev.minesla.rpg.gear.SetPowerEvents;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class EnchantTests {
    private static final String PLATFORM = "platform";

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Minesla.id(name)).orElseThrow(() -> new IllegalStateException(name));
    }

    private static Holder<Enchantment> holder(LivingEntity entity, Enchant enchant) {
        return entity.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchant.key());
    }

    private static void put(LivingEntity entity, ItemStack stack, Enchant enchant, int level) {
        stack.enchant(holder(entity, enchant), level);
    }

    /** Alguém com uma arma ou cajado com um encantamento no nível máximo. */
    private static void with(GameTestHelper helper, Item weapon, Enchant enchant, Consumer<ServerPlayer> test) {
        withFighter(helper, weapon, Items.AIR, player -> {
            put(player, player.getMainHandItem(), enchant, enchant.maxLevel);
            test.accept(player);
        });
    }

    /** Veste uma peça com o encantamento e deixa o jogo perceber a troca. */
    private static void wear(ServerPlayer player, EquipmentSlot slot, Item piece, Enchant enchant, int level) {
        ItemStack stack = new ItemStack(piece);
        put(player, stack, enchant, level);
        player.setItemSlot(slot, stack);
        player.doTick();
    }

    private static double hit(ServerPlayer player, LivingEntity target) {
        float before = target.getHealth();
        SkillCast.hit(player, target, 1);
        return before - target.getHealth();
    }

    private static double magic(ServerPlayer player, LivingEntity target, float amount) {
        float before = target.getHealth();
        MagicService.hurt(player, player, target, amount);
        return before - target.getHealth();
    }

    @GameTest(template = PLATFORM)
    public static void dataMatchesTheCode(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        helper.assertValueEqual((int) registry.listElementIds().filter(key -> key.location().getNamespace().equals(Minesla.MOD_ID)).count(), 30, "encantamentos");
        for (Enchant enchant : Enchant.values()) {
            Holder<Enchantment> holder = registry.getOrThrow(enchant.key());
            helper.assertValueEqual(holder.value().getMaxLevel(), enchant.maxLevel, "nivel maximo de " + enchant);
            helper.assertTrue(holder.value().getSupportedItems().size() > 0, enchant + " nao entra em nada");
            helper.assertTrue(!holder.is(EnchantmentTags.IN_ENCHANTING_TABLE) && !holder.is(EnchantmentTags.TRADEABLE)
                    && !holder.is(EnchantmentTags.ON_RANDOM_LOOT), enchant + " so vem das dungeons e missoes");
        }
        Holder<Enchantment> phoenix = registry.getOrThrow(Enchant.PHOENIX.key());
        Holder<Enchantment> soulmate = registry.getOrThrow(Enchant.SOULMATE.key());
        helper.assertTrue(!Enchantment.areCompatible(phoenix, soulmate), "dois unicos no mesmo item");
        helper.assertTrue(Enchantment.areCompatible(phoenix, registry.getOrThrow(Enchant.VITALITY.key())), "unico com comum");
        // Toda arma, cajado e armadura do mod aceita os do tipo dela.
        for (String weapon : List.of("mithril_sword", "eclipse_blade", "unasked", "voidite_scythe")) {
            helper.assertTrue(registry.getOrThrow(Enchant.FURY.key()).value().canEnchant(new ItemStack(item(weapon))), weapon);
            helper.assertTrue(registry.getOrThrow(Enchant.MASTERY.key()).value().canEnchant(new ItemStack(item(weapon))), weapon);
        }
        helper.assertTrue(registry.getOrThrow(Enchant.ECHO.key()).value().canEnchant(new ItemStack(item("adept_ice_staff"))), "cajado");
        helper.assertTrue(registry.getOrThrow(Enchant.VOID_STEP.key()).value().canEnchant(new ItemStack(item("estelaria_guard_boots"))), "botas");
        helper.assertTrue(registry.getOrThrow(Enchant.PROSPECTOR.key()).value().canEnchant(new ItemStack(item("mithril_pickaxe"))), "picareta");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void anvilAppliesBooksButOnlyOneUnique(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.giveExperienceLevels(100);
            for (Item target : List.of(item("mithril_sword"), item("archmage_void_staff"))) {
                AnvilMenu menu = new AnvilMenu(1, player.getInventory());
                menu.getSlot(0).set(new ItemStack(target));
                menu.getSlot(1).set(EnchantBooks.book(player.registryAccess(), Enchant.SOULMATE, 1));
                ItemStack first = menu.getSlot(2).getItem().copy();
                helper.assertValueEqual(Enchant.SOULMATE.level(first), 1, "Alma Gemea em " + target);
                helper.assertTrue(menu.getCost() < 40, "caro demais: " + menu.getCost());
                menu.getSlot(0).set(first);
                menu.getSlot(1).set(EnchantBooks.book(player.registryAccess(), Enchant.REAPER, 1));
                helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), "aceitou um segundo unico");
                menu.getSlot(0).set(ItemStack.EMPTY);
                menu.getSlot(1).set(ItemStack.EMPTY);
            }
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void weaponBonuses(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            double base = hit(player, zombie(helper, 3));
            helper.assertTrue(base > 1, "golpe sem encantamento: " + base);
            ItemStack plain = player.getMainHandItem().copy();

            put(player, player.getMainHandItem(), Enchant.FIRST_STRIKE, 3);
            Zombie target = zombie(helper, 3);
            near(helper, hit(player, target), base * 1.6, "Primeiro Golpe");
            near(helper, hit(player, target), base, "segundo golpe");

            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, plain.copy());
            put(player, player.getMainHandItem(), Enchant.EXECUTIONER, 5);
            near(helper, hit(player, target), base, "Executor com muita vida");
            target.setHealth(60);
            near(helper, hit(player, target), base * 1.25, "Executor com pouca vida");

            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, plain.copy());
            put(player, player.getMainHandItem(), Enchant.BOSS_HUNTER, 5);
            near(helper, hit(player, target), base, "Cacador em mob comum");
            LivingEntity boss = ModEntities.BOSSES.get(BossKind.TOMB_KING).get().create(helper.getLevel());
            near(helper, EnchantCombat.damage(player, boss, player.damageSources().playerAttack(player)), 1.15, "Cacador em boss");
            near(helper, EnchantCombat.damage(player, boss, new DamageSource(player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(MagicService.SPELL_DAMAGE), player)), 1, "Cacador nao vale para magia");
            boss.discard();

            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, plain.copy());
            player.tickCount += 200;
            put(player, player.getMainHandItem(), Enchant.FURY, 5);
            Zombie bag = zombie(helper, 3);
            near(helper, hit(player, bag), base, "Furia no primeiro golpe");
            near(helper, hit(player, bag), base * 1.02, "Furia no segundo golpe");
            for (int i = 0; i < 12; i++) {
                hit(player, bag);
            }
            near(helper, hit(player, bag), base * 1.2, "Furia cheia");
            player.tickCount += 61;
            near(helper, hit(player, bag), base, "Furia acabou");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void armorBreakerIgnoresArmor(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            Zombie target = zombie(helper, 3);
            target.getAttribute(Attributes.ARMOR).setBaseValue(20);
            target.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(20);
            double before = hit(player, target);
            put(player, player.getMainHandItem(), Enchant.ARMOR_BREAKER, 3);
            double after = hit(player, target);
            helper.assertTrue(after > before * 1.3, "Quebra-Armadura: de " + before + " para " + after);
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, batch = "sangria", timeoutTicks = 200)
    public static void bleedingHurtsOverTimeAndEnds(GameTestHelper helper) {
        BossTests.floor(helper, 3);
        with(helper, Items.IRON_SWORD, Enchant.BLEEDING, player -> {
            Zombie target = zombie(helper, 3);
            hit(player, target);
            float after = target.getHealth();
            double tick = SkillCast.power(player) * 0.3;
            helper.runAfterDelay(30, () -> near(helper, after - target.getHealth(), tick, "um segundo e meio de sangramento"));
            helper.runAfterDelay(120, () -> {
                near(helper, after - target.getHealth(), tick * 4, "sangramento inteiro");
                finish(helper, player);
            });
        });
    }

    @GameTest(template = PLATFORM)
    public static void hitsHealAndGiveEnergy(GameTestHelper helper) {
        with(helper, item("voidite_sword"), Enchant.LIFE_STEAL, player -> {
            put(player, player.getMainHandItem(), Enchant.BREATH, 3);
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(110);
            player.setHealth(50);
            CombatService.roll(player, 0);
            float energy = CombatStatus.energy(player);
            Zombie target = zombie(helper, 3);
            double dealt = hit(player, target);
            near(helper, player.getHealth(), 50 + Math.min(1.5, dealt * 0.06), "cura");
            near(helper, CombatStatus.energy(player) - energy, 3, "energia");
            float health = player.getHealth();
            hit(player, target);
            near(helper, player.getHealth(), health, "cura de novo cedo demais");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void masteryShortensTheSkill(GameTestHelper helper) {
        with(helper, Items.IRON_SWORD, Enchant.MASTERY, player -> {
            CombatService.useSkill(player);
            near(helper, CombatStatus.cooldown(player, WeaponSkill.WHIRLWIND), Math.round(WeaponSkill.WHIRLWIND.cooldown() * 0.76), "recarga");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void staffEnchantmentsChangeCostAndCooldown(GameTestHelper helper) {
        with(helper, item("archmage_void_staff"), Enchant.THRIFT, player -> {
            put(player, player.getMainHandItem(), Enchant.QUICK_CAST, 3);
            float mana = ManaStatus.current(player);
            MagicService.cast(player, Spell.TELEPORT, 1);
            near(helper, mana - ManaStatus.current(player), Spell.TELEPORT.cost() * 0.75, "Economia");
            near(helper, ManaStatus.cooldown(player, Spell.TELEPORT), Math.round(Spell.TELEPORT.cooldown() * 0.79), "Conjuracao Rapida");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void arcanePowerAndSiphon(GameTestHelper helper) {
        with(helper, item("archmage_lightning_staff"), Enchant.ARCANE_POWER, player -> {
            Zombie target = zombie(helper, 4);
            player.setXRot(5);
            MagicService.cast(player, Spell.SPARK, 1);
            castTicks(player, 6);
            near(helper, 200 - target.getHealth(), 8 * 1.2, "Poder Arcano");
            put(player, player.getMainHandItem(), Enchant.SIPHON, 3);
            ManaStatus.drain(player, 60);
            float mana = ManaStatus.current(player);
            target.setHealth(1);
            magic(player, target, 50);
            near(helper, ManaStatus.current(player) - mana, ManaStatus.max(player) * 0.12, "Sifao");
            finish(helper, player);
        });
    }

    /** Em 200 magias, perto de 18% se repetem, e a repetição fere metade. */
    @GameTest(template = PLATFORM)
    public static void echoRepeatsTheSpell(GameTestHelper helper) {
        with(helper, item("archmage_lightning_staff"), Enchant.ECHO, player -> {
            player.getAbilities().instabuild = true;
            Zombie target = zombie(helper, 4);
            player.setXRot(5);
            int echoes = 0;
            for (int i = 0; i < 200; i++) {
                target.setHealth(200);
                player.tickCount += 40;
                MagicService.cast(player, Spell.SPARK, 1);
                castTicks(player, 6);
                near(helper, 200 - target.getHealth(), 8, "a magia em si");
                player.tickCount += 20;
                castTicks(player, 6);
                double total = 200 - target.getHealth();
                helper.assertTrue(Math.abs(total - 8) < 0.01 || Math.abs(total - 12) < 0.01, "repeticao: " + total);
                echoes += total > 9 ? 1 : 0;
            }
            helper.assertTrue(echoes > 12 && echoes < 65, "repeticoes: " + echoes);
            helper.assertTrue(!Spell.TELEPORT.echoes() && !Spell.THUNDER_DASH.echoes() && Spell.METEOR.echoes(), "quais se repetem");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void amplitudeWidensTheArea(GameTestHelper helper) {
        with(helper, item("archmage_lightning_staff"), Enchant.AMPLITUDE, player -> {
            MagicService.cast(player, Spell.STATIC_FIELD, 1);
            castTicks(player, 12);
            List<SpellZone> zones = helper.getLevel().getEntitiesOfClass(SpellZone.class, player.getBoundingBox().inflate(3));
            helper.assertTrue(zones.size() == 1, "areas: " + zones.size());
            near(helper, zones.getFirst().radius(), 5.5 * 1.3, "raio");
            zones.getFirst().discard();
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void armorAddsHealthAndMana(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            float health = player.getMaxHealth();
            float mana = ManaStatus.max(player);
            wear(player, EquipmentSlot.HEAD, Items.IRON_HELMET, Enchant.VITALITY, 5);
            wear(player, EquipmentSlot.FEET, Items.IRON_BOOTS, Enchant.VITALITY, 2);
            wear(player, EquipmentSlot.LEGS, Items.IRON_LEGGINGS, Enchant.RESERVOIR, 5);
            near(helper, player.getMaxHealth(), health + 14, "Vitalidade");
            near(helper, ManaStatus.max(player), mana + 25, "Reservatorio");
            player.setHealth(player.getMaxHealth());
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            player.doTick();
            near(helper, player.getMaxHealth(), health + 4, "sem o elmo");
            near(helper, player.getHealth(), health + 4, "vida que sobrava");
            near(helper, ManaStatus.max(player), mana, "sem as calcas");
            finish(helper, player);
        });
    }

    /** Regra do Ever: a armadura nunca corta mais que a metade. */
    @GameTest(template = PLATFORM)
    public static void arcaneResistanceRespectsTheHalfLimit(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            Map<EquipmentSlot, Item> pieces = Map.of(EquipmentSlot.HEAD, Items.IRON_HELMET, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE,
                    EquipmentSlot.LEGS, Items.IRON_LEGGINGS, EquipmentSlot.FEET, Items.IRON_BOOTS);
            pieces.forEach((slot, piece) -> wear(player, slot, piece, Enchant.ARCANE_RESISTANCE, 5));
            near(helper, SetPowerEvents.damageLeft(player, true), 0.6, "magia");
            near(helper, SetPowerEvents.damageLeft(player, false), 1, "golpe comum");
            player.getAttribute(ModAttributes.DAMAGE_CUT).setBaseValue(0.4);
            near(helper, SetPowerEvents.damageLeft(player, true), 0.5, "limite");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void parryThenCounter(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            wear(player, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, Enchant.COUNTER, 3);
            Zombie target = zombie(helper, 3);
            double base = hit(player, target);
            CombatService.parry(player);
            player.hurt(player.damageSources().mobAttack(target), 4);
            near(helper, hit(player, target), base * 1.3, "depois do parry");
            player.tickCount += 60;
            near(helper, hit(player, target), base, "3 s depois");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void lightStepAndRegeneration(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            wear(player, EquipmentSlot.FEET, Items.IRON_BOOTS, Enchant.LIGHT_STEP, 3);
            CombatService.roll(player, 0);
            near(helper, CombatStatus.energy(player), 100 - 25 * 0.64, "Passo Leve");
            wear(player, EquipmentSlot.HEAD, Items.IRON_HELMET, Enchant.REGENERATION, 3);
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(110);
            player.invulnerableTime = 0;
            player.tickCount += 20;
            player.hurt(player.damageSources().mobAttack(zombie(helper, 3)), 1);
            player.setHealth(50);
            player.tickCount = player.tickCount / 40 * 40 + 80;
            castTicks(player, 1);
            near(helper, player.getHealth(), 50, "ainda em luta");
            player.tickCount += 160;
            castTicks(player, 1);
            near(helper, player.getHealth(), 50 + player.getMaxHealth() * 0.03, "em paz");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void lastBreathShieldsOnceAMinute(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            wear(player, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, Enchant.LAST_BREATH, 3);
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(110);
            player.setHealth(35);
            Zombie foe = zombie(helper, 3);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(foe), 10);
            helper.assertTrue(player.hasEffect(MobEffects.ABSORPTION), "sem escudo");
            near(helper, player.getAbsorptionAmount(), 32, "escudo");
            player.removeAllEffects();
            player.setAbsorptionAmount(0);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(foe), 2);
            helper.assertTrue(!player.hasEffect(MobEffects.ABSORPTION), "escudo de novo cedo demais");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void prospectorDoublesOnlyModOres(GameTestHelper helper) {
        with(helper, item("mithril_pickaxe"), Enchant.PROSPECTOR, player -> {
            Block mithril = BuiltInRegistries.BLOCK.get(Minesla.id("mithril_ore"));
            int[] doubled = {0, 0, 0};
            Block[] blocks = {mithril, Blocks.IRON_ORE, mithril};
            Item[] drops = {item("raw_mithril"), Items.RAW_IRON, mithril.asItem()};
            for (int kind = 0; kind < 3; kind++) {
                for (int i = 0; i < 300; i++) {
                    ItemEntity drop = new ItemEntity(helper.getLevel(), 0, 0, 0, new ItemStack(drops[kind], 2));
                    NeoForge.EVENT_BUS.post(new BlockDropsEvent(helper.getLevel(), BlockPos.ZERO, blocks[kind].defaultBlockState(), null,
                            new ArrayList<>(List.of(drop)), player, player.getMainHandItem()));
                    doubled[kind] += drop.getItem().getCount() == 4 ? 1 : 0;
                }
            }
            helper.assertTrue(doubled[0] > 55 && doubled[0] < 130, "minerio do mod em dobro: " + doubled[0] + " de 300");
            helper.assertValueEqual(doubled[1], 0, "ferro em dobro");
            helper.assertValueEqual(doubled[2], 0, "toque suave em dobro");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void apprenticeAndMercenary(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            Zombie plain = zombie(helper, 3);
            plain.setHealth(1);
            hit(player, plain);
            int base = StatService.get(player).xp();
            int level = StatService.get(player).level();
            StatService.set(player, dev.minesla.rpg.stats.PlayerStats.NEW);
            put(player, player.getMainHandItem(), Enchant.APPRENTICE, 5);
            Zombie taught = zombie(helper, 3);
            taught.setHealth(1);
            hit(player, taught);
            int gained = total(StatService.get(player).level(), StatService.get(player).xp());
            near(helper, gained, Math.round(total(level, base) * 1.25), "Aprendiz");

            put(player, player.getMainHandItem(), Enchant.MERCENARY, 3);
            ItemEntity crowns = new ItemEntity(helper.getLevel(), 0, 0, 0, new ItemStack(ModItems.CROWN.get(), 20));
            ItemEntity bone = new ItemEntity(helper.getLevel(), 0, 0, 0, new ItemStack(Items.BONE, 20));
            NeoForge.EVENT_BUS.post(new LivingDropsEvent(taught, player.damageSources().playerAttack(player), new ArrayList<>(List.of(crowns, bone)), true));
            helper.assertValueEqual(crowns.getItem().getCount(), 26, "Coroas");
            helper.assertValueEqual(bone.getItem().getCount(), 20, "ossos");
            finish(helper, player);
        });
    }

    private static int total(int level, int xp) {
        int sum = xp;
        for (int i = 1; i < level; i++) {
            sum += dev.minesla.rpg.stats.PlayerStats.xpToNext(i);
        }
        return sum;
    }

    @GameTest(template = PLATFORM)
    public static void phoenixSavesOncePerDay(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            wear(player, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, Enchant.PHOENIX, 1);
            Zombie foe = zombie(helper, 3);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(foe), 100);
            helper.assertTrue(player.isAlive(), "a Fenix nao salvou");
            near(helper, player.getHealth(), player.getMaxHealth() * 0.4, "vida depois");
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(foe), 100);
            helper.assertTrue(player.isDeadOrDying(), "salvou duas vezes no dia " + Journey.today(player));
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void soulmateStaysAfterDeath(GameTestHelper helper) {
        withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            put(player, player.getMainHandItem(), Enchant.SOULMATE, 1);
            player.getMainHandItem().set(DataComponents.CUSTOM_NAME, Component.literal("minha"));
            wear(player, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, Enchant.SOULMATE, 1);
            player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
            player.kill();
            helper.assertTrue(player.isDeadOrDying(), "nao morreu");
            ServerPlayer back = player.getServer().getPlayerList().respawn(player, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
            helper.assertValueEqual(back.getInventory().countItem(Items.IRON_SWORD), 1, "espada");
            helper.assertTrue(back.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "peitoral vestido");
            helper.assertValueEqual(back.getInventory().countItem(Items.DIAMOND), 0, "diamantes");
            List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(player.position(), 12, 12, 12));
            helper.assertTrue(dropped.stream().noneMatch(drop -> drop.getItem().is(Items.IRON_SWORD) || drop.getItem().is(Items.IRON_CHESTPLATE)), "duplicou");
            dropped.forEach(ItemEntity::discard);
            finish(helper, back);
        });
    }

    @GameTest(template = PLATFORM)
    public static void reaperHurtsAroundTheVictim(GameTestHelper helper) {
        with(helper, Items.IRON_SWORD, Enchant.REAPER, player -> {
            Zombie victim = zombie(helper, 3);
            Zombie near = zombie(helper, 4.5);
            Zombie other = zombie(helper, 4);
            other.setHealth(1);
            victim.setHealth(1);
            hit(player, victim);
            near(helper, 200 - near.getHealth(), SkillCast.power(player) * 0.6, "a onda, uma vez so");
            helper.assertTrue(other.isDeadOrDying(), "a onda nao venceu o fraco");
            finish(helper, player);
        });
    }

    /** Em lote próprio: o meteoro alcança as plataformas vizinhas. */
    @GameTest(template = PLATFORM, batch = "meteoro", timeoutTicks = 200)
    public static void meteorFallsEveryTenHits(GameTestHelper helper) {
        BossTests.whenTicking(helper, () -> with(helper, Items.IRON_SWORD, Enchant.METEOR, player -> {
            Zombie target = zombie(helper, 3);
            for (int i = 0; i < 9; i++) {
                hit(player, target);
            }
            AABB around = player.getBoundingBox().inflate(6);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(SpellZone.class, around).isEmpty(), "meteoro antes da hora");
            for (int i = 0; i < 12; i++) {
                hit(player, target);
            }
            helper.assertValueEqual(helper.getLevel().getEntitiesOfClass(SpellZone.class, around).size(), 1, "meteoros");
            float before = target.getHealth();
            BlockPos ground = target.blockPosition().below();
            var block = helper.getLevel().getBlockState(ground);
            BossTests.later(helper, SpellZone.METEOR_FALL + 4, () -> {
                helper.assertTrue(target.getHealth() < before - SkillCast.power(player) * 0.6, "o meteoro nao feriu: " + before + " para " + target.getHealth());
                helper.assertTrue(helper.getLevel().getBlockState(ground) == block, "o meteoro quebrou o chao");
                finish(helper, player);
            });
        }));
    }

    @GameTest(template = PLATFORM)
    public static void voidStepTeleportsButNotThroughWalls(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            wear(player, EquipmentSlot.FEET, Items.IRON_BOOTS, Enchant.VOID_STEP, 1);
            CombatTests.reset(helper, player);
            Vec3 from = player.position();
            CombatService.roll(player, 0);
            double open = player.position().distanceTo(from);
            helper.assertTrue(open > 2, "andou so " + open);
            near(helper, CombatStatus.energy(player), 75, "energia");
            for (int x = 0; x < 5; x++) {
                for (int y = 1; y < 5; y++) {
                    helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
                }
            }
            player.tickCount += 40;
            CombatTests.reset(helper, player);
            CombatService.roll(player, 0);
            helper.assertTrue(player.getZ() < helper.absoluteVec(new Vec3(0, 0, 3)).z, "atravessou a parede");
            finish(helper, player);
        });
    }

    // De onde vêm

    private static List<ItemStack> books(ServerLevel level, String table, int times, boolean entity) {
        LootTable loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Minesla.id(table)));
        Zombie someone = new Zombie(level);
        LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO);
        if (entity) {
            params.withParameter(LootContextParams.THIS_ENTITY, someone).withParameter(LootContextParams.DAMAGE_SOURCE, someone.damageSources().generic());
        }
        LootParams ready = params.create(entity ? LootContextParamSets.ENTITY : LootContextParamSets.CHEST);
        List<ItemStack> books = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            loot.getRandomItems(ready).stream().filter(stack -> stack.is(Items.ENCHANTED_BOOK)
                    && stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet().stream()
                    .anyMatch(each -> each.getRegisteredName().startsWith("minesla:"))).forEach(books::add);
        }
        return books;
    }

    private static Enchant kind(ItemStack book) {
        return Enchant.byId(book.get(DataComponents.STORED_ENCHANTMENTS).keySet().iterator().next().getRegisteredName().substring(8));
    }

    private static int level(ItemStack book) {
        return book.get(DataComponents.STORED_ENCHANTMENTS).entrySet().iterator().next().getIntValue();
    }

    @GameTest(template = PLATFORM)
    public static void dungeonsAndBossesGiveBooks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Map<Enchant, Integer> seen = new TreeMap<>();
        for (DungeonTheme theme : DungeonTheme.values()) {
            List<ItemStack> chest = books(level, "chests/" + theme.getSerializedName(), 200, false);
            helper.assertTrue(chest.size() > 12 && chest.size() < 95, theme + ", bau comum: " + chest.size() + " de 200");
            for (ItemStack book : chest) {
                helper.assertTrue(!kind(book).isUnique() && level(book) >= 1 && level(book) <= kind(book).maxLevel, "livro errado: " + kind(book));
                seen.merge(kind(book), 1, Integer::sum);
            }
            if (theme.isDungeon()) {
                int treasure = books(level, "chests/" + theme.getSerializedName() + "_treasure", 200, false).size();
                helper.assertTrue(treasure > 60 && treasure > chest.size(), theme + ", tesouro: " + treasure + " de 200");
                List<ItemStack> boss = books(level, "entities/" + theme.boss().id(), 200, true);
                boolean hard = theme.isQuest() && theme.rank().ordinal() >= 5;
                helper.assertTrue(hard ? boss.size() > 5 && boss.stream().allMatch(book -> kind(book).isUnique()) : boss.isEmpty(), theme + ", boss: " + boss.size());
            }
        }
        helper.assertValueEqual(seen.size(), 25, "tipos de livro nos baus");
        helper.assertTrue(books(level, "chests/rusted_mine", 400, false).stream().allMatch(book -> level(book) == 1), "rank E so da nivel 1");
        helper.assertTrue(books(level, "chests/eclipse_sanctum", 400, false).stream().anyMatch(book -> level(book) == 5), "rank S da nivel 5");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void questsSometimesGiveBooks(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            int[] found = {0, 0};
            for (int side = 0; side < 2; side++) {
                for (int i = 0; i < 300; i++) {
                    EnchantBooks.reward(player, side * 6);
                    found[side] += player.getInventory().countItem(Items.ENCHANTED_BOOK);
                    player.getInventory().clearContent();
                }
            }
            helper.assertTrue(found[0] > 1 && found[0] < 30, "rank F: " + found[0] + " de 300");
            helper.assertTrue(found[1] > 85 && found[1] < 155, "rank S: " + found[1] + " de 300");
            finish(helper, player);
        });
    }
}
