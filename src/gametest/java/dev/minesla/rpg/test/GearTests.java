package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.ArtifactItem;
import dev.minesla.rpg.combat.OffhandCombat;
import dev.minesla.rpg.combat.WeaponSkill;
import dev.minesla.rpg.decor.Drink;
import dev.minesla.rpg.fishing.FishKind;
import dev.minesla.rpg.gear.ArmorPieceItem;
import dev.minesla.rpg.gear.BossWeaponItem;
import dev.minesla.rpg.gear.KingdomArmorItem;
import dev.minesla.rpg.gear.KingdomWeaponItem;
import dev.minesla.rpg.gear.OreMaterial;
import dev.minesla.rpg.gear.SetPower;
import dev.minesla.rpg.gear.SetPowerEvents;
import dev.minesla.rpg.gear.WeaponItem;
import dev.minesla.rpg.gear.WeaponType;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.registry.ModAttributes;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class GearTests {
    private static final String PLATFORM = "platform";

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Minesla.id(name)).orElseThrow(() -> new IllegalStateException(name));
    }

    private static List<Item> ours() {
        return BuiltInRegistries.ITEM.entrySet().stream()
                .filter(entry -> entry.getKey().location().getNamespace().equals(Minesla.MOD_ID))
                .map(Map.Entry::getValue).toList();
    }

    @GameTest(template = PLATFORM)
    public static void contentHasTheAgreedAmounts(GameTestHelper helper) {
        List<Item> items = ours();
        near(helper, items.stream().filter(WeaponItem.class::isInstance).count(), 48, "armas");
        near(helper, items.stream().filter(ArmorPieceItem.class::isInstance).count(), 72, "pecas de armadura");
        near(helper, items.stream().filter(StaffItem.class::isInstance).count(), 17, "cajados, com o do Arquimago");
        near(helper, items.stream().filter(BossWeaponItem.class::isInstance).count(), 22, "armas de boss, sem o cajado");
        near(helper, items.stream().filter(DiggerItem.class::isInstance).count(), 18, "ferramentas");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void everythingCanBeMade(GameTestHelper helper) {
        Set<Item> made = new HashSet<>();
        helper.getLevel().getRecipeManager().getRecipes().forEach(recipe ->
                made.add(recipe.value().getResultItem(helper.getLevel().registryAccess()).getItem()));
        // As bebidas de barril não têm receita: saem do ingrediente que vai nele.
        for (Item brew : List.of(Items.WHEAT, Items.HONEY_BOTTLE, Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES)) {
            made.add(Drink.brewedFrom(new ItemStack(brew)).item());
        }
        for (Item item : ours()) {
            String name = BuiltInRegistries.ITEM.getKey(item).getPath();
            // Os peixes dos reinos vêm da pesca.
            if (Arrays.stream(FishKind.values()).anyMatch(fish -> fish.id().equals(name))) {
                continue;
            }
            // A comida e o prêmio de cada festival só existem na festa.
            if (name.endsWith("_feast") || name.endsWith("_keepsake")) {
                continue;
            }
            if (!name.endsWith("_ore") && !name.endsWith("_leaves") && !name.startsWith("raw_") && !name.endsWith("_spawn_egg")
                    && !(item instanceof KingdomWeaponItem) && !(item instanceof KingdomArmorItem)
                    && !(item instanceof BossWeaponItem) && !(item instanceof ArtifactItem) && !name.equals("archmage_eye") && !name.startsWith("crown") && !name.equals("seal_breaker") && !name.equals("house_key") && !name.endsWith("_chest") && !name.startsWith("trophy_")) {
                helper.assertTrue(made.contains(item), "sem receita: " + name);
            }
        }
        helper.succeed();
    }

    /** Receitas com a mesma forma se atrapalhariam: cada desenho tem que dar só a arma dele. */
    @GameTest(template = PLATFORM)
    public static void shapesDoNotClash(GameTestHelper helper) {
        ItemStack metal = new ItemStack(item("mithril_ingot"));
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack none = ItemStack.EMPTY;
        check(helper, "mithril_katana", none, none, metal, none, metal, none, stick, none, none);
        check(helper, "mithril_spear", none, none, metal, none, stick, none, stick, none, none);
        check(helper, "mithril_hammer", metal, metal, metal, metal, metal, metal, none, stick, none);
        ItemStack core = new ItemStack(item("war_core"));
        check(helper, "mithril_war_chestplate", metal, core, metal, metal, metal, metal, metal, metal, metal);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, String expected, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(3, 3, List.of(grid));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "nada na bancada para " + expected);
        ItemStack result = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(result.is(item(expected)), "esperava " + expected + ", veio " + result);
    }

    @GameTest(template = PLATFORM)
    public static void swappingFocusKeepsEnchantments(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(item("sangrite_war_helmet"));
        var protection = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.PROTECTION);
        helmet.enchant(protection, 4);
        helmet.setDamageValue(30);
        SmithingRecipeInput input = new SmithingRecipeInput(ItemStack.EMPTY, helmet, new ItemStack(item("arcane_core")));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "a mesa de ferraria nao aceitou a troca");
        ItemStack result = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(result.is(item("sangrite_arcane_helmet")), "peca errada: " + result);
        near(helper, EnchantmentHelper.getItemEnchantmentLevel(protection, result), 4, "encantamento");
        near(helper, result.getDamageValue(), 30, "desgaste");
        helper.succeed();
    }

    private static void wear(ServerPlayer player, String helmet, String chestplate, String leggings, String boots) {
        String[] names = {boots + "_boots", leggings + "_leggings", chestplate + "_chestplate", helmet + "_helmet"};
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int i = 0; i < 4; i++) {
            player.setItemSlot(slots[i], names[i].startsWith("_") ? ItemStack.EMPTY : new ItemStack(item(names[i])));
        }
        player.doTick();
    }

    /** Cada peça vale sozinha, duas do mesmo conjunto dão um bônus e quatro dão outro, com um poder. */
    @GameTest(template = PLATFORM)
    public static void setsGrowWithTwoAndFourPieces(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        wear(player, "voidite_war", "", "", "");
        double piece = player.getAttributeValue(Attributes.ATTACK_DAMAGE) / damage - 1;
        helper.assertTrue(piece > 0.1, "o elmo sozinho nao da forca");
        wear(player, "voidite_war", "voidite_war", "", "");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / damage, 1 + piece + 0.3, "duas pecas");
        near(helper, SetPower.strength(player, SetPower.Kind.COMBO), 0, "o poder pede quatro pecas");
        wear(player, "voidite_war", "voidite_war", "sangrite_war", "sangrite_war");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / damage, 1 + piece + 0.3 + 0.25, "dois pares somam");
        wear(player, "voidite_war", "voidite_war", "voidite_war", "voidite_war");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / damage, 1 + piece + 0.3, "o conjunto completo");
        near(helper, SetPower.strength(player, SetPower.Kind.COMBO), 0.5, "poder do conjunto");
        wear(player, "voidite_war", "voidite_arcane", "sangrite_war", "mithril_war");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / damage, 1 + piece, "focos e minerios misturados");
        wear(player, "", "", "", "");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), damage, "sem nada");
        finish(helper, player);
    }

    /** O peitoral corta o que sobrou depois de tudo, e nenhuma combinação passa da metade. */
    @GameTest(template = PLATFORM)
    public static void armorNeverCutsMoreThanHalf(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player, "", "voidite_war", "", "");
        float cut = (float) player.getAttributeValue(ModAttributes.DAMAGE_CUT);
        helper.assertTrue(cut > 0.15 && cut < 0.3, "corte do peitoral: " + cut);
        near(helper, 10 * SetPowerEvents.damageLeft(player), 10 * (1 - cut), "dano que sobra");
        String[] ores = Arrays.stream(OreMaterial.values()).map(ore -> ore.id() + "_war").toArray(String[]::new);
        for (String one : ores) {
            for (String two : ores) {
                wear(player, one, two, one, two);
                player.setHealth(1);
                helper.assertTrue(SetPowerEvents.damageLeft(player) >= 0.5F, one + " com " + two + " corta demais");
            }
        }
        finish(helper, player);
    }

    /** Todo terceiro golpe do conjunto de Voidita é um crítico. */
    @GameTest(template = PLATFORM)
    public static void everyThirdHitIsCritical(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            wear(player, "voidite_war", "voidite_war", "voidite_war", "voidite_war");
            Zombie zombie = CombatTests.zombie(helper, 3);
            float[] dealt = new float[6];
            for (int i = 0; i < dealt.length; i++) {
                zombie.setHealth(200);
                zombie.invulnerableTime = 0;
                player.attackStrengthTicker = 100;
                player.attack(zombie);
                dealt[i] = 200 - zombie.getHealth();
            }
            near(helper, dealt[1], dealt[0], "segundo golpe");
            near(helper, dealt[2] / dealt[0], 1.5, "terceiro golpe");
            near(helper, dealt[5] / dealt[0], 1.5, "sexto golpe");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void everyWeaponHasItsSkill(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Set<WeaponSkill> skills = new HashSet<>();
        for (Item item : ours()) {
            if (item instanceof WeaponItem weapon) {
                WeaponSkill skill = WeaponSkill.of(item.getDefaultInstance());
                helper.assertTrue(skill != null, "sem habilidade: " + item);
                skills.add(skill);
                player.setItemInHand(InteractionHand.MAIN_HAND, item.getDefaultInstance());
                player.setItemInHand(InteractionHand.OFF_HAND, item.getDefaultInstance());
                helper.assertTrue(OffhandCombat.isDualWielding(player) == weapon.type().oneHanded(), "duas maos: " + item);
            }
        }
        near(helper, skills.size(), WeaponType.values().length, "habilidades diferentes");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void oresNeedTheRightPickaxe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        for (OreMaterial ore : OreMaterial.values()) {
            Block block = BuiltInRegistries.BLOCK.get(Minesla.id(ore.id() + "_ore"));
            helper.setBlock(pos, block);
            boolean easy = ore == OreMaterial.MITHRIL || ore == OreMaterial.MANA_CRYSTAL;
            helper.assertTrue(!Items.STONE_PICKAXE.getDefaultInstance().isCorrectToolForDrops(block.defaultBlockState()), ore + " com pedra");
            helper.assertTrue(Items.IRON_PICKAXE.getDefaultInstance().isCorrectToolForDrops(block.defaultBlockState()) == easy, ore + " com ferro");
            helper.assertTrue(item("mithril_pickaxe").getDefaultInstance().isCorrectToolForDrops(block.defaultBlockState()), ore + " com mithril");
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(pos), null, null,
                    Items.DIAMOND_PICKAXE.getDefaultInstance());
            Item expected = item(ore.isMetal() ? "raw_" + ore.id() : ore.id());
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(expected), ore + " soltou " + drops);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void oresAreInTheirDimensions(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (OreMaterial ore : OreMaterial.values()) {
            String biome = switch (ore) {
                case MITHRIL, ORICHALCUM, MANA_CRYSTAL -> "plains";
                case SANGRITE, INFERNITE, EMBER_CRYSTAL -> "nether_wastes";
                default -> "end_highlands";
            };
            var feature = ResourceKey.create(Registries.PLACED_FEATURE, Minesla.id(ore.id() + "_ore"));
            boolean found = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(biome)))
                    .getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal())
                    .stream().anyMatch(holder -> holder.is(feature));
            helper.assertTrue(found, ore + " nao nasce em " + biome);
        }
        helper.succeed();
    }
}
