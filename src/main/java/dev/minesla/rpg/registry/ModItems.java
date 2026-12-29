package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.ArtifactItem;
import dev.minesla.rpg.artifact.ArtifactSet;
import dev.minesla.rpg.artifact.ArtifactSlot;
import dev.minesla.rpg.backpack.BackpackItem;
import dev.minesla.rpg.backpack.ChipItem;
import dev.minesla.rpg.backpack.ChipTier;
import dev.minesla.rpg.backpack.ChipType;
import dev.minesla.rpg.bestiary.BestiaryItem;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.decor.DecorItem;
import dev.minesla.rpg.decor.TrainingDummy;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.enchant.EnchantBooks;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.gear.ArmorPieceItem;
import dev.minesla.rpg.gear.BossWeaponItem;
import dev.minesla.rpg.gear.CindariaWeaponItem;
import dev.minesla.rpg.gear.GearFocus;
import dev.minesla.rpg.gear.KingdomArmorItem;
import dev.minesla.rpg.gear.KingdomSet;
import dev.minesla.rpg.gear.KingdomWeaponItem;
import dev.minesla.rpg.gear.OreMaterial;
import dev.minesla.rpg.gear.SetArmorItem;
import dev.minesla.rpg.gear.StormWeaponItem;
import dev.minesla.rpg.gear.UmbraliaWeaponItem;
import dev.minesla.rpg.gear.WeaponItem;
import dev.minesla.rpg.gear.WeaponType;
import dev.minesla.rpg.dungeon.quest.SealBreakerItem;
import dev.minesla.rpg.kingdom.festival.Fair;
import dev.minesla.rpg.kingdom.food.KingdomFoodItem;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.atlas.TravelerAtlasItem;
import dev.minesla.rpg.kingdom.crime.HouseKeyItem;
import dev.minesla.rpg.kingdom.crime.PersonalKeyItem;
import dev.minesla.rpg.kingdom.trade.CrownItem;
import dev.minesla.rpg.utility.FeltBootsItem;
import dev.minesla.rpg.fishing.AbyssalBaitItem;
import dev.minesla.rpg.fishing.FishKind;
import dev.minesla.rpg.utility.Gadget;
import dev.minesla.rpg.utility.GadgetItem;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.stats.OblivionOrbItem;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Tier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Minesla.MOD_ID);
    private static final DeferredRegister<ArmorMaterial> ARMOR =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, Minesla.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Minesla.MOD_ID);

    public static final DeferredItem<CrownItem> CROWN = ITEMS.registerItem("crown", properties -> new CrownItem(1, properties));
    public static final DeferredItem<CrownItem> CROWN_BAG = ITEMS.registerItem("crown_bag", properties -> new CrownItem(100, properties));
    public static final DeferredItem<OblivionOrbItem> OBLIVION_ORB = ITEMS.registerItem("oblivion_orb",
            OblivionOrbItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

    public static final DeferredItem<SealBreakerItem> SEAL_BREAKER = ITEMS.registerItem("seal_breaker",
            SealBreakerItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<AbyssalBaitItem> ABYSSAL_BAIT = ITEMS.registerItem("abyssal_bait",
            AbyssalBaitItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE).fireResistant());

    public static final DeferredItem<HouseKeyItem> HOUSE_KEY = ITEMS.registerItem("house_key", HouseKeyItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<PersonalKeyItem> PERSONAL_KEY = ITEMS.registerItem("personal_key", PersonalKeyItem::new, new Item.Properties().stacksTo(16));

    private static final List<ArmorItem.Type> ARMOR_PIECES =
            List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);

    /** Barra de cada metal e o próprio cristal. */
    private static final Map<OreMaterial, DeferredItem<Item>> MATERIALS = new EnumMap<>(OreMaterial.class);

    static {
        ModBlocks.WITH_ITEM.forEach((name, block) -> ITEMS.registerSimpleBlockItem(block));
        for (OreMaterial ore : OreMaterial.values()) {
            if (ore.isMetal()) {
                ITEMS.registerSimpleItem("raw_" + ore.id(), material(ore, false));
            }
            MATERIALS.put(ore, ITEMS.registerSimpleItem(ore.isMetal() ? ore.id() + "_ingot" : ore.id(), material(ore, false)));
        }
        ITEMS.registerSimpleItem("war_core", new Item.Properties().rarity(Rarity.UNCOMMON));
        ITEMS.registerSimpleItem("arcane_core", new Item.Properties().rarity(Rarity.UNCOMMON));
        for (OreMaterial ore : OreMaterial.values()) {
            if (!ore.isMetal()) {
                continue;
            }
            for (WeaponType type : WeaponType.values()) {
                ITEMS.registerItem(ore.id() + "_" + type.id(), properties -> new WeaponItem(ore, type, properties), material(ore, true));
            }
            Tier tier = ore.tier();
            ITEMS.registerItem(ore.id() + "_pickaxe", properties -> new PickaxeItem(tier,
                    properties.attributes(DiggerItem.createAttributes(tier, 1, -2.8F))), material(ore, true));
            ITEMS.registerItem(ore.id() + "_axe", properties -> new AxeItem(tier,
                    properties.attributes(DiggerItem.createAttributes(tier, 5, -3.0F))), material(ore, true));
            ITEMS.registerItem(ore.id() + "_shovel", properties -> new ShovelItem(tier,
                    properties.attributes(DiggerItem.createAttributes(tier, 1.5F, -3.0F))), material(ore, true));
        }
        for (School school : School.values()) {
            for (StaffItem.Tier tier : StaffItem.Tier.values()) {
                ITEMS.registerItem(tier.id() + "_" + school.id() + "_staff", properties -> new StaffItem(school, tier, properties),
                        new Item.Properties().rarity(Rarity.values()[tier.ordinal()]));
            }
        }
        for (OreMaterial ore : OreMaterial.values()) {
            for (GearFocus focus : GearFocus.values()) {
                DeferredHolder<ArmorMaterial, ArmorMaterial> armor =
                        ARMOR.register(ore.id() + "_" + focus.id(), () -> ore.armor(focus));
                for (ArmorItem.Type type : ARMOR_PIECES) {
                    ITEMS.registerItem(ore.id() + "_" + focus.id() + "_" + type.getName(),
                            properties -> new ArmorPieceItem(ore, focus, armor, type, properties), material(ore, true));
                }
            }
        }
    }

    static {
        boss("kings_ruin", OreMaterial.ORICHALCUM, 23, 0.8F, 1.5F, true);
        boss("arcane_blade", OreMaterial.MITHRIL, 14.5F, 1.7F, 0.5F, true);
        boss("forge_heart", OreMaterial.INFERNITE, 30, 0.7F, 0.75F, false);
        boss("ash_reaper", OreMaterial.INFERNITE, 22, 1.1F, 1.25F, true);
        boss("ritual_dagger", OreMaterial.SANGRITE, 11.5F, 2.6F, -0.25F, false);
        boss("horizon_spear", OreMaterial.VOIDITE, 19.5F, 1.35F, 2, false);
        boss("void_fragment", OreMaterial.VOIDITE, 19.5F, 1.4F, 0.5F, true);
        boss("astral_fang", OreMaterial.ASTRALITE, 13, 2.6F, -0.25F, false);
        // Dos bosses das missões, do rank E ao S.
        boss("foremans_pick", OreMaterial.MITHRIL, 18, 1.0F, 0.5F, false);
        boss("royal_club", OreMaterial.MITHRIL, 24, 0.75F, 0.5F, true);
        boss("spore_sickle", OreMaterial.ORICHALCUM, 15.5F, 1.4F, 1, true);
        boss("last_sentence", OreMaterial.ORICHALCUM, 27.5F, 0.8F, 0.75F, true);
        boss("everfrost", OreMaterial.SANGRITE, 18, 1.4F, 1, true);
        boss("widow_fang", OreMaterial.SANGRITE, 11.5F, 2.6F, -0.25F, false);
        boss("warbanner", OreMaterial.INFERNITE, 25, 1.15F, 2, true);
        boss("tide_trident", OreMaterial.ASTRALITE, 22.5F, 1.3F, 1.75F, false);
        boss("skybreaker", OreMaterial.ASTRALITE, 22.5F, 1.45F, 0.5F, true);
        boss("crimson_rapier", OreMaterial.SANGRITE, 16, 2.1F, 0.75F, false);
        boss("minute_hand", OreMaterial.ASTRALITE, 33, 1.1F, 1.75F, true);
        boss("eclipse_blade", OreMaterial.VOIDITE, 26, 1.5F, 1, true);
        // Do boss da pesca.
        boss("wreck_anchor", OreMaterial.ORICHALCUM, 26, 0.9F, 1.25F, true);
        // O prêmio da batalha final.
        boss("dragons_dusk", OreMaterial.VOIDITE, 38, 1.2F, 1.5F, true);
        // Um cajado do Vazio que, além das magias, tem o olhar do Arquimago como habilidade.
        ITEMS.registerItem("archmage_eye", properties -> new StaffItem(School.VOID, StaffItem.Tier.ARCHMAGE, 3.0F, properties),
                new Item.Properties().rarity(Rarity.EPIC).fireResistant());
        ModEntities.BOSSES.forEach((kind, type) -> ITEMS.registerItem(kind.id() + "_spawn_egg",
                properties -> new DeferredSpawnEggItem(type, 0x1A1620, kind.color(), properties)));
        ModEntities.MOBS.forEach((kind, type) -> ITEMS.registerItem(kind.id() + "_spawn_egg",
                properties -> new DeferredSpawnEggItem(type, 0x3A3644, kind.color(), properties)));
        ITEMS.registerItem("traveler_atlas", TravelerAtlasItem::new);
        ITEMS.registerItem("bestiary", BestiaryItem::new);
        ITEMS.registerItem("leather_backpack", properties -> new BackpackItem(2, 3, properties));
        for (ChipType type : ChipType.values()) {
            for (ChipTier tier : type.tiers()) {
                ITEMS.registerItem(type.item(tier), properties -> new ChipItem(type, tier, properties),
                        tier.ordinal() < ChipTier.NETHERITE.ordinal() ? new Item.Properties() : new Item.Properties().fireResistant());
            }
        }
        ITEMS.registerItem("mithril_backpack", properties -> new BackpackItem(4, 8, properties), new Item.Properties().rarity(Rarity.UNCOMMON));
        ITEMS.registerItem("voidite_backpack", properties -> new BackpackItem(6, 20, properties),
                new Item.Properties().rarity(Rarity.RARE).fireResistant());
    }

    static {
        ITEMS.registerItem("frostfang", properties -> new KingdomWeaponItem(Items.BLUE_ICE, 9, 1.6F, 0, true, ModItems::frost, properties));
        ITEMS.registerItem("glacier_halberd", properties ->
                new KingdomWeaponItem(Items.BLUE_ICE, 13.5F, 1.05F, 1.5F, true, ModItems::frost, properties));
        for (KingdomSet set : KingdomSet.values()) {
            DeferredHolder<ArmorMaterial, ArmorMaterial> armor = ARMOR.register(set.id(), set::armor);
            for (ArmorItem.Type type : ARMOR_PIECES) {
                ITEMS.registerItem(set.id() + "_" + type.getName(), properties -> new KingdomArmorItem(set, armor, type, properties),
                        set.fireproof() ? new Item.Properties().rarity(Rarity.RARE).fireResistant() : new Item.Properties().rarity(Rarity.RARE));
            }
        }
        ITEMS.registerItem("northern_stew", KingdomFoodItem::northernStew);
        ITEMS.registerItem("honey_bread", KingdomFoodItem::honeyBread);
        // Presentes dos reis, no fim da história de cada um.
        ITEMS.registerItem("winter_oath", properties -> new KingdomWeaponItem(Items.BLUE_ICE, 16, 1.15F, 0.75F, true, (target, attacker) -> {
            target.addEffect(frost(), attacker);
            attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false, true));
        }, properties), epic());
        ITEMS.registerItem("bastion_hammer", properties -> new StormWeaponItem(Items.COPPER_BLOCK, 18, 0.95F, 0.5F, properties), epic());
        ITEMS.registerItem("noon_saber", properties -> new KingdomWeaponItem(Items.BLAZE_POWDER, 11.5F, 1.8F, 0.25F, true, (target, attacker) -> {
            target.igniteForSeconds(4);
            attacker.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 0, false, false, true));
        }, properties), epic());
        ITEMS.registerItem("last_secret", properties ->
                new UmbraliaWeaponItem(UmbraliaWeaponItem.Edge.BACKSTAB, Items.AMETHYST_BLOCK, 8.75F, 2.6F, 0, false, properties), epic());
        ITEMS.registerItem("masterpiece", properties -> new KingdomWeaponItem(Items.NETHERITE_SCRAP, 18, 1.1F, 0.75F, true, (target, attacker) -> {
            target.igniteForSeconds(5);
            attacker.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, false, false, true));
        }, properties.fireResistant()), epic());
        ITEMS.registerItem("unasked", properties -> new KingdomWeaponItem(Items.AMETHYST_SHARD, 12, 1.9F, 0.75F, true, (target, attacker) -> {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false, true), attacker);
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false, true));
        }, properties), epic());
        // Trovália
        ITEMS.registerItem("stormneedle", properties -> new StormWeaponItem(Items.COPPER_BLOCK, 7.25F, 2, 0.25F, properties));
        ITEMS.registerItem("lightning_spear", properties -> new StormWeaponItem(Items.COPPER_BLOCK, 11, 1.35F, 1.75F, properties));
        ITEMS.registerItem("meat_pie", KingdomFoodItem::meatPie);
        ITEMS.registerItem("silver_cheese", KingdomFoodItem::silverCheese);
        ITEMS.registerItem("fruit_juice", KingdomFoodItem::fruitJuice);

        // Solária
        ITEMS.registerItem("solar_scimitar", properties -> new KingdomWeaponItem(Items.BLAZE_POWDER, 8.25F, 1.8F, 0, true, ModItems::burn, properties));
        ITEMS.registerItem("ember_glaive", properties -> new KingdomWeaponItem(Items.BLAZE_POWDER, 13, 1.1F, 2, true, ModItems::burn, properties));
        ITEMS.registerItem("spiced_skewer", KingdomFoodItem::spicedSkewer);
        ITEMS.registerItem("golden_rice", KingdomFoodItem::goldenRice);
        ITEMS.registerItem("date_sweet", KingdomFoodItem::dateSweet);

        // Umbrália
        ITEMS.registerItem("umbral_scythe", properties ->
                new UmbraliaWeaponItem(UmbraliaWeaponItem.Edge.PULL, Items.AMETHYST_BLOCK, 12, 1.15F, 1, true, properties));
        ITEMS.registerItem("nightfang", properties ->
                new UmbraliaWeaponItem(UmbraliaWeaponItem.Edge.BACKSTAB, Items.AMETHYST_BLOCK, 5.5F, 2.6F, -0.25F, false, properties));
        ITEMS.registerItem("mushroom_soup", KingdomFoodItem::mushroomSoup);
        ITEMS.registerItem("purple_jelly", KingdomFoodItem::purpleJelly);

        // Estelária
        ITEMS.registerItem("astral_rapier", properties -> new KingdomWeaponItem(Items.AMETHYST_SHARD, 10, 2.2F, 0.5F, false, (target, attacker) ->
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, false, false, true)), properties));
        ITEMS.registerItem("eclipse_scythe", properties -> new KingdomWeaponItem(Items.AMETHYST_SHARD, 16, 1.15F, 1, true, () ->
                new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, true, true), properties));
        ITEMS.registerItem("star_fruit", KingdomFoodItem::starFruit);
        ITEMS.registerItem("moon_cake", KingdomFoodItem::moonCake);
        ITEMS.registerItem("nectar", KingdomFoodItem::nectar);
        // Cindária
        ITEMS.registerItem("forge_hammer", properties ->
                new CindariaWeaponItem(CindariaWeaponItem.Edge.EMBERS, 19.5F, 0.8F, 0.25F, false, properties.fireResistant()));
        ITEMS.registerItem("cinder_blade", properties ->
                new CindariaWeaponItem(CindariaWeaponItem.Edge.SEAR, 9.75F, 1.7F, 0, true, properties.fireResistant()));
        ITEMS.registerItem("ember_steak", KingdomFoodItem::emberSteak);
        ITEMS.registerItem("stuffed_pepper", KingdomFoodItem::stuffedPepper);
        ITEMS.registerItem("charcoal_bread", KingdomFoodItem::charcoalBread);
        for (Country country : Country.values()) {
            ITEMS.registerItem(Fair.food(country), properties -> KingdomFoodItem.festive(country, properties));
        }
        for (FishKind fish : FishKind.values()) {
            ITEMS.registerItem(fish.id(), properties -> KingdomFoodItem.fish(fish, properties));
        }
        for (Country country : Country.values()) {
            ITEMS.registerItem("grilled_" + country.id() + "_fish", properties -> KingdomFoodItem.grilledFish(country, properties));
        }
        ModEntities.MOUNTS.forEach((kind, type) -> ITEMS.registerItem(kind.id() + "_spawn_egg",
                properties -> new DeferredSpawnEggItem(type, kind.color, kind.spots, properties)));
        for (WildKind kind : WildKind.values()) {
            ITEMS.registerItem(kind.id() + "_spawn_egg", properties ->
                    new DeferredSpawnEggItem(() -> ModEntities.wild(kind), kind.color(), kind.spots(), properties));
        }
    }

    static {
        for (ArtifactSet set : ArtifactSet.values()) {
            for (ArtifactSlot slot : ArtifactSlot.values()) {
                ITEMS.registerItem(set.id() + "_" + slot.id(), properties -> new ArtifactItem(set, slot, properties));
            }
        }
    }

    static {
        DecorBlocks.ALL.forEach((spec, block) -> ITEMS.register(spec.id(), () -> DecorItem.of(spec, block.get())));
        DungeonChestBlock.ALL.values().forEach(ITEMS::registerSimpleBlockItem);
        for (Gadget gadget : Gadget.values()) {
            ITEMS.registerItem(gadget.id(), gadget::create);
        }
        ITEMS.registerItem("training_dummy", TrainingDummy.Kit::new, new Item.Properties().stacksTo(16));
    }

    public static Item artifact(ArtifactSet set, ArtifactSlot slot) {
        return BuiltInRegistries.ITEM.get(Minesla.id(set.id() + "_" + slot.id()));
    }

    public static Item dragonsDusk() {
        return BuiltInRegistries.ITEM.get(Minesla.id("dragons_dusk"));
    }

    private static Item.Properties epic() {
        return new Item.Properties().fireResistant();
    }

    private static MobEffectInstance frost() {
        return new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true, true);
    }

    private static void burn(LivingEntity target, LivingEntity attacker) {
        target.igniteForSeconds(2);
    }

    private static void boss(String name, OreMaterial repair, float damage, float speed, float reach, boolean sweeps) {
        ITEMS.registerItem(name, properties -> new BossWeaponItem(repair, damage, speed, reach, sweeps, properties));
    }

    /** Uma aba por tipo de item. Um item novo cai na aba da classe dele; o que não tem classe própria é material. */
    private enum Tab {
        MATERIALS("main", "mithril_ingot"),
        WEAPONS("weapons", "mithril_sword"),
        ARMOR("armor", "orichalcum_war_chestplate"),
        MAGIC("magic", "archmage_void_staff"),
        ARTIFACTS("artifacts", "dusk_amulet"),
        UTILITY("utility", "leather_backpack"),
        FURNITURE("furniture", "nevaria_chair"),
        DECOR("decor", "beer"),
        CREATURES("creatures", "tomb_king_spawn_egg");

        private final String id;
        private final String icon;

        Tab(String id, String icon) {
            this.id = id;
            this.icon = icon;
        }

        private static Tab of(Item item) {
            return switch (item) {
                case WeaponItem weapon -> WEAPONS;
                case BossWeaponItem weapon -> WEAPONS;
                case KingdomWeaponItem weapon -> WEAPONS;
                case SetArmorItem piece -> ARMOR;
                case StaffItem staff -> MAGIC;
                case ArtifactItem artifact -> ARTIFACTS;
                case DiggerItem tool -> UTILITY;
                case BackpackItem backpack -> UTILITY;
                case ChipItem chip -> UTILITY;
                case TravelerAtlasItem atlas -> UTILITY;
                case BestiaryItem book -> UTILITY;
                case OblivionOrbItem orb -> UTILITY;
                case CrownItem crown -> UTILITY;
                case BlockItem chest when chest.getBlock() instanceof DungeonChestBlock -> DECOR;
                case DecorItem piece -> piece.spec().tab().equals("furniture") ? FURNITURE : DECOR;
                case TrainingDummy.Kit kit -> DECOR;
                case SealBreakerItem breaker -> UTILITY;
                case GadgetItem gadget -> UTILITY;
                case FeltBootsItem boots -> UTILITY;
                case AbyssalBaitItem bait -> UTILITY;
                case HouseKeyItem key -> UTILITY;
                case PersonalKeyItem key -> UTILITY;
                case SpawnEggItem egg -> CREATURES;
                default -> MATERIALS;
            };
        }
    }

    static {
        ResourceLocation previous = null;
        for (Tab tab : Tab.values()) {
            ResourceLocation before = previous;
            previous = TABS.register(tab.id, () -> {
                CreativeModeTab.Builder builder = CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.minesla." + tab.id))
                        .icon(() -> BuiltInRegistries.ITEM.get(Minesla.id(tab.icon)).getDefaultInstance())
                        .displayItems((parameters, output) -> {
                            ITEMS.getEntries().stream().map(DeferredHolder::get).filter(item -> Tab.of(item) == tab).forEach(output::accept);
                            if (tab == Tab.MAGIC) {
                                for (Enchant enchant : Enchant.values()) {
                                    // O jogo já põe os livros na busca.
                                    output.accept(EnchantBooks.book(parameters.holders(), enchant, enchant.maxLevel),
                                            CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                                }
                            }
                        });
                return (before == null ? builder : builder.withTabsBefore(before)).build();
            }).getId();
        }
    }

    private ModItems() {}

    /** Os minérios do Nether e do End não queimam em lava, como a netherita. */
    private static Item.Properties material(OreMaterial ore, boolean gear) {
        Item.Properties properties = new Item.Properties();
        if (ore.rank() >= 2 && ore != OreMaterial.MANA_CRYSTAL) {
            properties.fireResistant();
        }
        return gear && ore.rank() >= 4 ? properties.rarity(Rarity.RARE) : properties;
    }

    /** O metal como sai da mina. Cristais não têm essa forma. */
    public static Item raw(OreMaterial ore) {
        return BuiltInRegistries.ITEM.get(Minesla.id("raw_" + ore.id()));
    }

    public static Item material(OreMaterial ore) {
        return MATERIALS.get(ore).get();
    }

    public static void register(IEventBus modBus) {
        ARMOR.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
