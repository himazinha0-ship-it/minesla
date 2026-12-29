package dev.minesla.rpg.entity;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.AstralSerpent;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.decor.Seat;
import dev.minesla.rpg.decor.TrainingDummy;
import dev.minesla.rpg.kingdom.adventure.Adventurer;
import dev.minesla.rpg.kingdom.adventure.Fighter;
import dev.minesla.rpg.kingdom.adventure.Villain;
import dev.minesla.rpg.finale.Boon;
import dev.minesla.rpg.finale.Monarch;
import dev.minesla.rpg.finale.VoidDragon;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.border.Wagon;
import dev.minesla.rpg.kingdom.festival.Token;
import dev.minesla.rpg.kingdom.people.Bandit;
import dev.minesla.rpg.kingdom.people.Carriage;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Lost;
import dev.minesla.rpg.kingdom.people.Person;
import dev.minesla.rpg.kingdom.wild.WildAnimal;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.kingdom.wild.WildMonster;
import dev.minesla.rpg.kingdom.wild.WildSpawns;
import dev.minesla.rpg.kingdom.wild.WindHorse;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.mount.MountKind;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.mob.MobKind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Minesla.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<SpellProjectile>> SPELL_PROJECTILE =
            TYPES.register("spell_projectile", () -> EntityType.Builder.<SpellProjectile>of(SpellProjectile::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(2)
                    .build("spell_projectile"));

    public static final DeferredHolder<EntityType<?>, EntityType<SpellZone>> SPELL_ZONE =
            TYPES.register("spell_zone", () -> EntityType.Builder.<SpellZone>of(SpellZone::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2)
                    .build("spell_zone"));

    public static final DeferredHolder<EntityType<?>, EntityType<Hazard>> HAZARD =
            TYPES.register("hazard", () -> EntityType.Builder.<Hazard>of(Hazard::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(20)
                    .build("hazard"));

    public static final DeferredHolder<EntityType<?>, EntityType<BossShot>> BOSS_SHOT =
            TYPES.register("boss_shot", () -> EntityType.Builder.<BossShot>of(BossShot::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1)
                    .build("boss_shot"));

    public static final DeferredHolder<EntityType<?>, EntityType<WitchFlask>> WITCH_FLASK =
            TYPES.register("witch_flask", () -> EntityType.Builder.<WitchFlask>of(WitchFlask::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).noSave().noSummon().clientTrackingRange(5).updateInterval(10)
                    .build("witch_flask"));

    public static final Map<BossKind, DeferredHolder<EntityType<?>, EntityType<BossEntity>>> BOSSES = new EnumMap<>(BossKind.class);

    static {
        for (BossKind kind : BossKind.values()) {
            EntityType.EntityFactory<BossEntity> factory = kind == BossKind.ASTRAL_SERPENT
                    ? (type, level) -> new AstralSerpent(type, level, kind) : (type, level) -> new BossEntity(type, level, kind);
            BOSSES.put(kind, TYPES.register(kind.id(), () -> EntityType.Builder.of(factory, MobCategory.MONSTER)
                    .sized(kind.width(), kind.height()).fireImmune().clientTrackingRange(8).updateInterval(1).build(kind.id())));
        }
    }

    public static final Map<MobKind, DeferredHolder<EntityType<?>, EntityType<DungeonMob>>> MOBS = new EnumMap<>(MobKind.class);

    static {
        for (MobKind kind : MobKind.values()) {
            MOBS.put(kind, TYPES.register(kind.id(), () -> {
                EntityType.Builder<DungeonMob> builder = EntityType.Builder.<DungeonMob>of((type, level) -> new DungeonMob(type, level, kind),
                        MobCategory.MONSTER).sized(kind.width(), kind.height()).clientTrackingRange(6);
                return (kind.fireproof() ? builder.fireImmune() : builder).build(kind.id());
            }));
        }
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Citizen>> CITIZEN = TYPES.register("citizen",
            () -> person(Citizen::new, MobCategory.MISC).ridingOffset(-0.6F).noSave().noSummon().build("citizen"));
    public static final DeferredHolder<EntityType<?>, EntityType<Lost>> LOST = TYPES.register("lost",
            () -> person(Lost::new, MobCategory.MISC).noSummon().build("lost"));
    public static final DeferredHolder<EntityType<?>, EntityType<Bandit>> BANDIT = TYPES.register("bandit",
            () -> person(Bandit::new, MobCategory.MONSTER).build("bandit"));
    public static final DeferredHolder<EntityType<?>, EntityType<Adventurer>> ADVENTURER = TYPES.register("adventurer",
            () -> person(Adventurer::new, MobCategory.MISC).noSave().noSummon().build("adventurer"));
    public static final DeferredHolder<EntityType<?>, EntityType<Villain>> VILLAIN = TYPES.register("villain",
            () -> person(Villain::new, MobCategory.MISC).noSave().noSummon().build("villain"));
    public static final DeferredHolder<EntityType<?>, EntityType<Carriage>> CARRIAGE = TYPES.register("carriage",
            () -> EntityType.Builder.<Carriage>of(Carriage::new, MobCategory.MISC).sized(3, 3.2F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(8).updateInterval(20).build("carriage"));

    public static final DeferredHolder<EntityType<?>, EntityType<Soldier>> SOLDIER = TYPES.register("soldier",
            () -> person(Soldier::new, MobCategory.MISC).noSave().noSummon().build("soldier"));
    public static final DeferredHolder<EntityType<?>, EntityType<Monarch>> MONARCH = TYPES.register("monarch",
            () -> person(Monarch::new, MobCategory.MISC).clientTrackingRange(8).fireImmune().noSave().noSummon().build("monarch"));
    public static final DeferredHolder<EntityType<?>, EntityType<VoidDragon>> VOID_DRAGON = TYPES.register("void_dragon",
            () -> EntityType.Builder.<VoidDragon>of(VoidDragon::new, MobCategory.MONSTER).sized(VoidDragon.WIDTH, VoidDragon.HEIGHT).fireImmune().noSave()
                    .clientTrackingRange(16).updateInterval(1).build("void_dragon"));
    /** A ajuda dos reis na arena. */
    public static final DeferredHolder<EntityType<?>, EntityType<Boon>> BOON = TYPES.register("boon",
            () -> EntityType.Builder.<Boon>of(Boon::new, MobCategory.MISC).sized(1, 1).noSave().noSummon().fireImmune()
                    .clientTrackingRange(10).updateInterval(1).build("boon"));
    public static final DeferredHolder<EntityType<?>, EntityType<Wagon>> WAGON = TYPES.register("wagon",
            () -> EntityType.Builder.<Wagon>of(Wagon::new, MobCategory.MISC).sized(2.2F, 2.4F).passengerAttachments(new Vec3(0, 1.05, 1.15)).noSave().noSummon()
                    .fireImmune().clientTrackingRange(7).updateInterval(1).build("wagon"));

    public static final DeferredHolder<EntityType<?>, EntityType<Token>> TOKEN = TYPES.register("token",
            () -> EntityType.Builder.<Token>of(Token::new, MobCategory.MISC).sized(1.3F, 1.3F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(6).updateInterval(1).build("token"));

    public static final DeferredHolder<EntityType<?>, EntityType<Seat>> SEAT = TYPES.register("seat",
            () -> EntityType.Builder.<Seat>of(Seat::new, MobCategory.MISC).sized(0.1F, 0.1F).passengerAttachments(0).noSave().noSummon().fireImmune()
                    .clientTrackingRange(5).updateInterval(20).build("seat"));
    public static final DeferredHolder<EntityType<?>, EntityType<TrainingDummy>> TRAINING_DUMMY = TYPES.register("training_dummy",
            () -> EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC).sized(0.8F, 2).eyeHeight(1.7F).clientTrackingRange(6)
                    .build("training_dummy"));

    private static <T extends Person> EntityType.Builder<T> person(EntityType.EntityFactory<T> factory, MobCategory category) {
        return EntityType.Builder.of(factory, category).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(5);
    }

    public static final Map<WildKind, DeferredHolder<EntityType<?>, EntityType<WildAnimal>>> WILD_ANIMALS = new EnumMap<>(WildKind.class);
    public static final Map<WildKind, DeferredHolder<EntityType<?>, EntityType<WildMonster>>> WILD_MONSTERS = new EnumMap<>(WildKind.class);

    static {
        for (WildKind kind : WildKind.animals()) {
            if (kind == WildKind.WIND_HORSE) {
                continue;
            }
            WILD_ANIMALS.put(kind, TYPES.register(kind.id(), () -> {
                EntityType.Builder<WildAnimal> builder = EntityType.Builder.<WildAnimal>of((type, level) -> new WildAnimal(type, level, kind),
                        MobCategory.CREATURE).sized(kind.width(), kind.height()).clientTrackingRange(10);
                return (kind.fireproof() ? builder.fireImmune() : builder).build(kind.id());
            }));
        }
        for (WildKind kind : WildKind.monsters()) {
            WILD_MONSTERS.put(kind, TYPES.register(kind.id(), () -> {
                EntityType.Builder<WildMonster> builder = EntityType.Builder.<WildMonster>of((type, level) -> new WildMonster(type, level, kind),
                        MobCategory.MONSTER).sized(kind.width(), kind.height()).clientTrackingRange(8);
                return (kind.fireproof() ? builder.fireImmune() : builder).build(kind.id());
            }));
        }
    }

    /** As mesmas medidas do cavalo do jogo, para o cavaleiro sentar no lugar certo. */
    public static final DeferredHolder<EntityType<?>, EntityType<WindHorse>> WIND_HORSE = TYPES.register(WildKind.WIND_HORSE.id(),
            () -> EntityType.Builder.<WindHorse>of(WindHorse::new, MobCategory.CREATURE).sized(WildKind.WIND_HORSE.width(), WildKind.WIND_HORSE.height())
                    .eyeHeight(1.52F).passengerAttachments(1.44375F).clientTrackingRange(10).build(WildKind.WIND_HORSE.id()));

    public static final Map<MountKind, DeferredHolder<EntityType<?>, EntityType<Mount>>> MOUNTS = new EnumMap<>(MountKind.class);

    static {
        for (MountKind kind : MountKind.values()) {
            MOUNTS.put(kind, TYPES.register(kind.id(), () -> {
                EntityType.Builder<Mount> builder = EntityType.Builder.<Mount>of((type, level) -> new Mount(type, level, kind), MobCategory.CREATURE)
                        .sized(kind.width, kind.height).passengerAttachments(kind.seat).clientTrackingRange(10).updateInterval(2);
                return (kind == MountKind.MAGMA_SALAMANDER ? builder.fireImmune() : builder).build(kind.id());
            }));
        }
    }

    public static EntityType<? extends Mob> wild(WildKind kind) {
        if (kind == WildKind.WIND_HORSE) {
            return WIND_HORSE.get();
        }
        return kind.temper().isAnimal() ? WILD_ANIMALS.get(kind).get() : WILD_MONSTERS.get(kind).get();
    }

    private ModEntities() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener(WildSpawns::register);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            BOSSES.forEach((kind, type) -> event.put(type.get(), BossEntity.attributes(kind).build()));
            event.put(CITIZEN.get(), Citizen.attributes().build());
            event.put(TRAINING_DUMMY.get(), TrainingDummy.attributes().build());
            event.put(LOST.get(), Lost.attributes().build());
            event.put(BANDIT.get(), Bandit.attributes().build());
            event.put(ADVENTURER.get(), Fighter.attributes().build());
            event.put(VILLAIN.get(), Fighter.attributes().build());
            event.put(SOLDIER.get(), Fighter.attributes().build());
            event.put(MONARCH.get(), Fighter.attributes().build());
            event.put(VOID_DRAGON.get(), VoidDragon.attributes().build());
            MOBS.forEach((kind, type) -> event.put(type.get(), DungeonMob.attributes(kind).build()));
            WILD_ANIMALS.forEach((kind, type) -> event.put(type.get(), WildAnimal.attributes(kind).build()));
            event.put(WIND_HORSE.get(), WindHorse.attributes().build());
            MOUNTS.forEach((kind, type) -> event.put(type.get(), Mount.attributes(kind).build()));
            WILD_MONSTERS.forEach((kind, type) -> event.put(type.get(), WildMonster.attributes(kind).build()));
        });
    }
}
