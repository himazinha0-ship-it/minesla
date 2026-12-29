package dev.minesla.rpg.test;

import dev.minesla.rpg.kingdom.travel.Arrival;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.boss.BossMoves;
import dev.minesla.rpg.boss.Move;
import dev.minesla.rpg.client.kingdom.Cinema;
import dev.minesla.rpg.client.MineslaClient;
import dev.minesla.rpg.client.SpeedKey;
import dev.minesla.rpg.client.StatusScreen;
import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.client.magic.SpellWheelScreen;
import dev.minesla.rpg.dungeon.DungeonPiece;
import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.dungeon.SealBlockEntity;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.mob.MobAttack;
import dev.minesla.rpg.mob.MobAttacks;
import dev.minesla.rpg.mob.MobKind;
import dev.minesla.rpg.network.SpeedInputPayload;
import dev.minesla.rpg.network.SpendPointsPayload;
import dev.minesla.rpg.stats.SpeedService;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.stats.Stat;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.gui.CreativeTabsScreenPage;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Roteiro automático: cria um mundo, passa pelas telas do mod, salva imagens e fecha o jogo. */
final class SmokeClient {
    private record Step(int waitTicks, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean worldRequested;
    private static int wait = 100;

    private SmokeClient() {}

    static void start(String script) {
        if (script.equals("combate")) {
            combatScript();
        } else if (script.startsWith("golpes")) {
            swingScript(script.endsWith(":eu"));
        } else if (script.equals("itens")) {
            gearScript();
        } else if (script.startsWith("bosses")) {
            bossScript();
        } else if (script.equals("parry")) {
            parryScript();
        } else if (script.startsWith("dungeons")) {
            dungeonScript();
        } else if (script.startsWith("mobs")) {
            mobScript();
        } else if (script.startsWith("velocidade")) {
            speedScript();
        } else if (script.equals("barras")) {
            barScript();
        } else if (script.equals("dano")) {
            damageScript();
        } else if (script.equals("salas")) {
            roomScript();
        } else if (script.equals("artefatos")) {
            artifactScript();
        } else if (script.equals("encantamentos")) {
            enchantScript();
        } else if (script.equals("mochilas:chips")) {
            backpackChipScript();
        } else if (script.equals("mochilas:setas")) {
            backpackArrowScript();
        } else if (script.equals("jei")) {
            JeiSmoke.script();
        } else if (script.equals("mochilas")) {
            backpackScript();
        } else if (script.startsWith("pesca")) {
            FishingSmoke.script();
        } else if (script.startsWith("bestiario")) {
            BestiarySmoke.script(script);
        } else if (script.startsWith("montarias")) {
            MountSmoke.script(script);
        } else if (script.startsWith("grupo")) {
            PartySmoke.script(script);
        } else if (script.startsWith("missao")) {
            DungeonSmoke.script(script);
        } else if (script.startsWith("reino")) {
            KingdomSmoke.script(script);
        } else if (script.startsWith("batalha")) {
            FinaleSmoke.script(script);
        } else if (script.startsWith("nevaria")) {
            NevariaSmoke.script(script);
        } else if (script.startsWith("trovalia")) {
            TrovaliaSmoke.script(script);
        } else if (script.startsWith("solaria")) {
            SolariaSmoke.script(script);
        } else if (script.startsWith("decoracao")) {
            DecorSmoke.script(script);
        } else if (script.startsWith("umbralia")) {
            UmbraliaSmoke.script(script);
        } else if (script.startsWith("estelaria")) {
            EstelariaSmoke.script(script);
        } else if (script.startsWith("cindaria")) {
            CindariaSmoke.script(script);
        } else if (script.equals("atlas")) {
            AtlasSmoke.script();
        } else if (script.equals("magias")) {
            magicScript();
        } else {
            statusScript();
        }
        step(5, () -> Minecraft.getInstance().stop());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void statusScript() {
        command(0, "time set noon");
        shot(20, "1-hud-inicial");
        command(5, "minesla xp @s 200");
        shot(20, "2-subiu-de-nivel");
        command(60, "minesla nivel @s 300");
        command(5, "give @s minesla:oblivion_orb 3");
        command(5, "give @s diamond_sword");
        step(80, () -> Minecraft.getInstance().setScreen(new StatusScreen()));
        shot(20, "3-tela-de-status");
        // Botoes na ordem: menos e mais de cada atributo, depois confirmar e desfazer.
        step(5, () -> press(1, 150));
        step(5, () -> { press(3, 148); press(5, 150); press(7, 150); });
        shot(10, "4-pontos-pendentes");
        step(5, () -> press(12, 1));
        shot(20, "5-pontos-confirmados");
        step(5, () -> Minecraft.getInstance().setScreen(null));
        command(5, "give @s minecraft:diamond_chestplate");
        command(5, "effect give @s instant_health 1 10");
        shot(30, "6-hud-com-vida");
    }

    /** Câmera parada no mundo, para ver as animações de lado; {@code null} usa a câmera normal. */
    private static Vec3 studio;
    private static float studioYaw;
    private static boolean followBoss;

    /** Câmera parada do estúdio, para os roteiros em outros arquivos. */
    static void camera(double x, double y, double z, float yaw) {
        step(1, () -> {
            studio = new Vec3(x, y, z);
            studioYaw = yaw;
        });
    }

    private static Cinema.View studioCamera(float partialTick) {
        if (studio == null) {
            return null;
        }
        if (followBoss) {
            Minecraft minecraft = Minecraft.getInstance();
            for (BossEntity boss : minecraft.level.getEntitiesOfClass(BossEntity.class, minecraft.player.getBoundingBox().inflate(60))) {
                Vec3 middle = boss.getPosition(partialTick).add(0, boss.getBbHeight() / 2, 0);
                double distance = boss.kind() == BossKind.ASTRAL_SERPENT ? 15 : 8.5;
                studio = new Vec3(middle.x - distance * 0.75, Math.max(-58.5, middle.y + 1.5), middle.z - distance * 0.66);
                return new Cinema.View(studio, middle);
            }
        }
        return new Cinema.View(studio, studio.add(Vec3.directionFromRotation(12, studioYaw)));
    }

    /** Leva o jogador a um lugar limpo e põe a câmera na diagonal da frente dele. */
    static void scene(double x, String main, String off, String... husks) {
        command(1, "kill @e[type=!player]");
        command(1, "item replace entity @s weapon.mainhand with " + main);
        command(1, "item replace entity @s weapon.offhand with " + off);
        command(1, "tp @s " + x + " -60 0.5 0 5");
        for (String at : husks) {
            command(1, "execute at @s run summon husk " + at + " {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
        }
        step(1, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            minecraft.options.hideGui = true;
            studio = new Vec3(x + 4.2, -57.6, 3.4);
            studioYaw = 118;
        });
    }

    static void firstPerson() {
        step(1, SmokeClient::firstPersonNow);
    }

    static void firstPersonNow() {
        studio = null;
        Minecraft.getInstance().options.hideGui = false;
        Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
    }

    /** Leva o jogador a um ponto do mundo sem prender o servidor. */
    static void arrive(int x, int z) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var level = player.serverLevel();
            level.getChunk(x >> 4, z >> 4);
            player.teleportTo(x + 0.5, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) + 0.1, z + 0.5);
        });
    }

    private static void combatScript() {
        prepareStudio();
        command(1, "minesla nivel @s 5");
        command(1, "fill -20 -61 -12 100 -61 14 stone");
        KeyMapping attack = Minecraft.getInstance().options.keyAttack;
        KeyMapping use = Minecraft.getInstance().options.keyUse;

        scene(0.5, "diamond_sword", "iron_sword");
        burst("02-corte", 5, () -> click(attack));
        burst("03-volta", 5, () -> click(attack));
        burst("04-secundaria", 5, () -> click(use));
        burst("05-parry", 5, () -> click(ClientCombat.PARRY_KEY));
        burst("07-roll", 7, () -> click(ClientCombat.ROLL_KEY));
        scene(10.5, "diamond_sword", "air", "~2 ~ ~1.6", "~-2 ~ ~1", "~ ~ ~-2.2");
        burst("06-redemoinho", 9, () -> click(ClientCombat.SKILL_KEY));
        scene(20.5, "diamond_axe", "air");
        burst("08-machado", 5, () -> click(attack));
        scene(20.5, "diamond_axe", "air", "~-1.6 ~ ~3", "~0.4 ~ ~4.4");
        burst("09-quebra-terra", 12, () -> click(ClientCombat.SKILL_KEY));
        scene(35.5, "trident", "air");
        burst("10-tridente", 5, () -> click(attack));
        scene(35.5, "trident", "air", "~0.3 ~ ~3");
        burst("11-investida", 12, () -> click(ClientCombat.SKILL_KEY));

        scene(50.5, "diamond_sword", "diamond_sword", "~ ~ ~2.4");
        firstPerson();
        shot(20, "01-hud-duas-armas");
        burst("12-primeira-pessoa", 5, () -> click(attack));
        burst("13-primeira-secundaria", 5, () -> click(use));
        burst("14-primeira-parry", 5, () -> click(ClientCombat.PARRY_KEY));
        burst("15-primeira-redemoinho", 8, () -> click(ClientCombat.SKILL_KEY));
        command(1, "effect give @e[type=husk] minesla:stunned 10");
        scene(65.5, "diamond_axe", "air", "~ ~ ~2.6");
        command(1, "effect give @e[type=husk] minesla:stunned 20");
        firstPerson();
        shot(20, "16-atordoado");
        burst("18-primeira-quebra-terra", 9, () -> click(ClientCombat.SKILL_KEY));
        command(1, "give @s trident");
        shot(20, "19-hud-recarga");
        step(5, () -> {
            InventoryScreen inventory = new InventoryScreen(Minecraft.getInstance().player);
            Minecraft.getInstance().setScreen(inventory);
        });
        shot(5, "17-inventario");
    }

    /** Cada arma na sequência de golpes, de lado; depois andando, mirando para baixo e em primeira pessoa. */
    private static void swingScript(boolean onlyFirstPerson) {
        prepareStudio();
        command(1, "fill -20 -61 -12 100 -61 60 stone");
        KeyMapping attack = Minecraft.getInstance().options.keyAttack;
        String[] weapons = {"diamond_sword", "diamond_axe", "minesla:astralite_dagger", "minesla:astralite_hammer",
                "minesla:astralite_greatsword", "minesla:astralite_spear", "minesla:astralite_scythe"};
        for (int i = 0; i < weapons.length && !onlyFirstPerson; i++) {
            String name = weapons[i].substring(weapons[i].lastIndexOf('_') + 1);
            scene(0.5 + i * 10, weapons[i], "air");
            step(20, () -> { });
            for (int hit = 1; hit <= 3; hit++) {
                step(4, () -> click(attack));
                for (int frame = 0; frame < 6; frame++) {
                    shot(frame == 0 ? 1 : 2, name + "-" + hit + (char) ('a' + frame));
                }
            }
        }
        if (!onlyFirstPerson) {
            scene(0.5, "diamond_sword", "air");
            step(5, () -> {
                studio = new Vec3(6, -57.8, 6);
                studioYaw = 90;
                Minecraft.getInstance().options.keyUp.setDown(true);
            });
            step(3, () -> click(attack));
            for (int frame = 0; frame < 6; frame++) {
                shot(2, "andando-" + (char) ('a' + frame));
            }
            step(1, () -> Minecraft.getInstance().options.keyUp.setDown(false));
            for (String pitch : new String[] {"50", "-50"}) {
                scene(0.5, "diamond_sword", "air");
                command(1, "tp @s 0.5 -60 0.5 0 " + pitch);
                step(20, () -> click(attack));
                for (int frame = 0; frame < 4; frame++) {
                    shot(2, "mira" + pitch + "-" + (char) ('a' + frame));
                }
            }
        }
        // Como com a Destreza alta: a animação acelera para caber entre um golpe e outro.
        scene(0.5, "diamond_sword", "air");
        command(1, "attribute @s minecraft:generic.attack_speed base set 9");
        for (int frame = 0; frame < 18; frame++) {
            int hit = frame;
            step(1, () -> {
                if (hit % 3 == 0) {
                    click(attack);
                }
            });
            shot(0, "rapido-" + (char) ('a' + frame));
        }
        command(1, "attribute @s minecraft:generic.attack_speed base set 4");
        for (int i = 0; i < weapons.length; i++) {
            String name = "eu-" + weapons[i].substring(weapons[i].lastIndexOf('_') + 1);
            scene(0.5 + i * 10, weapons[i], "air", "~ ~ ~3");
            firstPerson();
            step(20, () -> { });
            for (int hit = 1; hit <= 3; hit++) {
                step(4, () -> click(attack));
                for (int frame = 0; frame < 10; frame++) {
                    shot(1, name + "-" + hit + (char) ('a' + frame));
                }
            }
        }
    }

    /** Mede o tempo de cada quadro e de cada tick enquanto o parry é usado muitas vezes. */
    private static void parryScript() {
        prepareStudio();
        FrameTimes.start();
        command(1, "gamemode survival");
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "effect give @s regeneration infinite 4 true");
        for (String weapon : new String[] {"diamond_sword", "minesla:voidite_greatsword", "minesla:kings_ruin"}) {
            scene(0.5, weapon, "air");
            firstPerson();
            step(60, () -> FrameTimes.phase("parado"));
            step(100, () -> FrameTimes.phase(weapon + ", primeiro parry"));
            parries(1);
            step(16, () -> FrameTimes.phase(weapon + ", parry sem mobs"));
            parries(12);
            step(1, () -> FrameTimes.phase("preparo"));
            for (int i = 0; i < 6; i++) {
                command(1, "summon husk ~" + (i - 2.5) + " ~ ~4");
            }
            step(1, () -> FrameTimes.phase(weapon + ", parry contra 6 mobs"));
            parries(20);
        }
        for (BossKind kind : BossKind.values()) {
            command(1, "kill @e[type=!player]");
            command(1, "summon minesla:" + kind.id() + " ~ ~ ~5");
            step(BossEntity.INTRO_TICKS + 5, () -> FrameTimes.phase(kind.id() + ", parry"));
            parries(20);
            step(1, () -> FrameTimes.phase("preparo"));
        }
        step(5, FrameTimes::report);
    }

    private static void parries(int times) {
        for (int i = 0; i < times; i++) {
            step(16, () -> {
                Minecraft minecraft = Minecraft.getInstance();
                minecraft.level.getEntitiesOfClass(Mob.class, minecraft.player.getBoundingBox().inflate(12)).stream()
                        .min(Comparator.comparingDouble(minecraft.player::distanceToSqr))
                        .ifPresent(mob -> minecraft.player.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getEyePosition()));
                click(ClientCombat.PARRY_KEY);
            });
        }
    }

    static void prepareStudio() {
        Cinema.film(SmokeClient::studioCamera);
        step(0, () -> Minecraft.getInstance().getTutorial().setStep(TutorialSteps.NONE));
        command(0, "gamerule sendCommandFeedback false");
        command(1, "gamerule doMobSpawning false");
        command(1, "gamerule announceAdvancements false");
        command(1, "time set 1000");
        command(1, "difficulty normal");
    }

    /** Conjuntos vestidos, armas na mão, golpes e habilidades de cada tipo. */
    private static void gearScript() {
        prepareStudio();
        command(1, "fill -20 -61 -12 100 -61 14 stone");
        KeyMapping attack = Minecraft.getInstance().options.keyAttack;
        String[] ores = {"mithril", "orichalcum", "mana_crystal", "sangrite", "infernite", "ember_crystal", "astralite", "voidite", "star_crystal"};
        scene(0.5, "minesla:voidite_greatsword", "air");
        for (String focus : new String[] {"war", "arcane"}) {
            command(1, "kill @e[type=!player]");
            for (int i = 0; i < ores.length; i++) {
                String set = "minesla:" + ores[i] + "_" + focus;
                command(1, "summon armor_stand " + (i * 1.5 - 5.5) + " -60 6 {Rotation:[180f,0f],ShowArms:1b,NoBasePlate:1b,ArmorItems:["
                        + "{id:\"" + set + "_boots\",count:1},{id:\"" + set + "_leggings\",count:1},{id:\"" + set + "_chestplate\",count:1},{id:\""
                        + set + "_helmet\",count:1}]}");
            }
            step(1, () -> {
                studio = new Vec3(0.5, -58.2, -0.5);
                studioYaw = 0;
            });
            command(1, "tp @s 0.5 -60 -8 0 5");
            shot(30, "01-conjuntos-" + focus);
        }
        String[] types = {"sword", "dagger", "katana", "battle_axe", "hammer", "greatsword", "spear", "scythe"};
        String[] metals = {"mithril", "orichalcum", "sangrite", "infernite", "astralite", "voidite", "mithril", "sangrite"};
        for (int i = 0; i < types.length; i++) {
            String weapon = "minesla:" + metals[i] + "_" + types[i];
            double x = 5.5 + i * 11;
            scene(x, weapon, "air", "~ ~ ~3.4", "~1.4 ~ ~3.8");
            for (String[] piece : new String[][] {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) {
                command(1, "item replace entity @s armor." + piece[0] + " with minesla:" + metals[i] + "_war_" + piece[1]);
            }
            String name = String.format("%02d-%s", i + 2, types[i]);
            shot(15, name + "-parado");
            burst(name + "-golpe", 4, () -> click(attack));
            burst(name + "-habilidade", 11, () -> click(ClientCombat.SKILL_KEY));
        }
        scene(0.5, "minesla:astralite_katana", "minesla:sangrite_dagger");
        firstPerson();
        command(1, "give @s minesla:mithril_ore");
        shot(20, "20-primeira-pessoa");
        command(1, "gamemode creative");
        step(10, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "21-inventario");
    }

    /** As 24 magias, uma por cena, e a roda de escolha. */
    private static void magicScript() {
        prepareStudio();
        command(1, "gamemode creative");
        command(1, "fill -20 -61 -12 100 -61 20 grass_block");
        command(1, "fill 100 -61 -12 230 -61 20 grass_block");
        int index = 0;
        for (Spell spell : Spell.values()) {
            double x = 0.5 + 9 * index;
            String staff = "minesla:archmage_" + spell.school().id() + "_staff[minesla:selected_spell=" + spell.order() + "]";
            scene(x, staff, "air", "~ ~ ~6", "~2 ~ ~7", "~-2 ~ ~7");
            command(1, "time set " + (index % 2 == 0 ? "13500" : "1000"));
            step(1, () -> {
                studio = new Vec3(x + 9, -55.5, 0);
                studioYaw = 62;
            });
            String name = String.format("%02d-%s", ++index, spell.name().toLowerCase(Locale.ROOT));
            step(20, () -> click(Minecraft.getInstance().options.keyUse));
            int[] waits = {4, 5, 7, 12, 18, 40};
            for (int i = 0; i < waits.length; i++) {
                shot(waits[i], name + "-" + (char) ('a' + i));
            }
        }
        command(1, "gamemode survival");
        scene(0.5, "minesla:archmage_void_staff", "air", "~ ~ ~5");
        firstPerson();
        shot(20, "30-hud-mana");
        step(5, () -> Minecraft.getInstance().setScreen(new SpellWheelScreen()));
        shot(10, "31-roda");
    }

    /** Cada boss parado e em todos os golpes; depois, as armas deles nas mãos do jogador. */
    private static void bossScript() {
        prepareStudio();
        command(1, "gamemode creative");
        int index = 0;
        String only = System.getProperty("minesla.smoke").replaceFirst("bosses:?", "");
        for (BossKind kind : BossKind.values()) {
            if (only.equals("missao") ? !kind.isQuest() : !only.isEmpty() && !List.of(only.split(",")).contains(kind.id())) {
                continue;
            }
            double x = 0.5 + 45 * index++;
            command(1, "kill @e[type=!player]");
            command(1, "gamemode creative");
            command(1, "tp @s " + x + " -60 -9 0 0");
            command(1, "summon minesla:" + kind.id() + " " + x + (kind == BossKind.ASTRAL_SERPENT ? " -54 4" : " -60 4") + " {Rotation:[180f,0f]}");
            step(1, () -> {
                Minecraft.getInstance().options.hideGui = true;
                Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
                studio = Vec3.ZERO;
                followBoss = true;
            });
            shot(30, kind.id() + "-00-entrada");
            shot(50, kind.id() + "-01-parado");
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            for (Move move : BossMoves.of(kind)) {
                command(4, "execute as @e[type=minesla:" + kind.id() + "] at @s run tp @s " + x + " ~ 4 180 0");
                step(1, () -> onBoss(boss -> boss.begin(move)));
                int frames = Math.min(8, move.length() / 7 + 2);
                for (int frame = 0; frame < frames; frame++) {
                    shot(7, kind.id() + "-" + move.animation() + "-" + (char) ('a' + frame));
                }
                command(1, "tp @s " + x + " -60 -2 0 0");
            }
        }
        step(1, () -> followBoss = false);
        if (!only.isEmpty() && !only.equals("missao") && !only.equals("armas")) {
            return;
        }
        command(1, "gamemode creative");
        String[] weapons = only.isEmpty()
                ? new String[] {"kings_ruin", "archmage_eye", "arcane_blade", "forge_heart", "ash_reaper", "ritual_dagger", "horizon_spear",
                        "void_fragment", "astral_fang"}
                : new String[] {"foremans_pick", "royal_club", "spore_sickle", "last_sentence", "everfrost", "widow_fang", "warbanner",
                        "tide_trident", "skybreaker", "crimson_rapier", "minute_hand", "eclipse_blade"};
        for (int i = 0; i < weapons.length; i++) {
            double x = 0.5 + 14 * i;
            scene(x, "minesla:" + weapons[i], weapons[i].endsWith("_fang") ? "minesla:" + weapons[i] : "air", "~ ~ ~5", "~1.6 ~ ~6");
            step(1, () -> {
                studio = new Vec3(x + 6, -57, 2);
                studioYaw = 85;
            });
            shot(15, "arma-" + weapons[i] + "-parado");
            burst("arma-" + weapons[i] + "-habilidade", 14, () -> click(ClientCombat.SKILL_KEY));
        }
        scene(0.5, "minesla:kings_ruin", "air", "~ ~ ~6");
        firstPerson();
        for (String weapon : weapons) {
            command(1, "item replace entity @s weapon.mainhand with minesla:" + weapon);
            shot(15, "primeira-pessoa-" + weapon);
        }
        step(5, () -> Minecraft.getInstance().setScreen(new SpellWheelScreen()));
        shot(10, "roda");
    }

    /** Os mobs de cada dungeon lado a lado e, depois, cada um nos próprios golpes. */
    private static void mobScript() {
        prepareStudio();
        command(1, "fill -20 -61 -20 100 -61 20 stone");
        String only = System.getProperty("minesla.smoke").replaceFirst("mobs:?", "");
        for (DungeonTheme theme : DungeonTheme.values()) {
            List<MobKind> kinds = MobKind.of(theme);
            if (kinds.isEmpty() || !only.isEmpty() && !only.equals(theme.name().toLowerCase(Locale.ROOT))) {
                continue;
            }
            command(1, "gamemode creative");
            scene(0.5, "air", "air");
            command(1, "tp @s 0.5 -60 -9 0 5");
            for (int i = 0; i < kinds.size(); i++) {
                command(1, "summon minesla:" + kinds.get(i).id() + " " + (i * 2.4 - 3.1) + " -60 4 {Rotation:[180f,0f]}");
            }
            step(1, () -> {
                studio = new Vec3(0.5, -58, -1.6);
                studioYaw = 0;
            });
            step(40, () -> System.out.println("[smoke] camera " + studio + " jogador " + Minecraft.getInstance().player.position() + " mobs "
                    + Minecraft.getInstance().level.getEntitiesOfClass(DungeonMob.class, Minecraft.getInstance().player.getBoundingBox().inflate(40))));
            shot(5, theme.name().toLowerCase(Locale.ROOT) + "-0-todos");
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            for (MobKind kind : kinds) {
                for (MobAttack attack : MobAttacks.of(kind)) {
                    int number = MobAttacks.of(kind).indexOf(attack);
                    scene(0.5, "air", "air");
                    double away = Math.min(attack.min() + 1.2, attack.max()) + kind.width() / 2;
                    command(1, "summon minesla:" + kind.id() + " 0.5 -60 " + (0.5 + away) + " {Rotation:[180f,0f]}");
                    step(1, () -> {
                        studio = new Vec3(5.5, -57.8, 0.5 + away / 2 - 0.8);
                        studioYaw = 82;
                    });
                    step(DungeonMob.SPAWN_TICKS + 3, () -> onMob(mob -> {
                        mob.setTarget(mob.level().getNearestPlayer(mob, 20));
                        mob.begin(attack);
                    }));
                    int[] waits = {6, 4, 3, 8};
                    for (int i = 0; i < waits.length; i++) {
                        shot(waits[i], theme.name().toLowerCase(Locale.ROOT) + "-" + kind.id() + "-" + number + "-" + (char) ('a' + i));
                    }
                }
            }
        }
    }

    private static void onMob(Consumer<DungeonMob> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().getFirst().serverLevel().getAllEntities().forEach(entity -> {
            if (entity instanceof DungeonMob mob) {
                action.accept(mob);
            }
        }));
    }

    /** Entra em uma sala de cada formato, em dungeons que o mundo gerou, vê a luta e vence. */
    private static void roomScript() {
        prepareStudio();
        String[][] places = {{"overworld", "forgotten_crypt"}, {"overworld", "arcane_tower"}, {"the_nether", "infernal_forge"},
                {"the_nether", "cathedral_of_ashes"}, {"the_end", "void_sanctuary"}, {"the_end", "broken_observatory"}};
        for (String[] place : places) {
            command(1, "gamemode spectator");
            command(5, "execute in " + place[0] + " run tp @s 3000 100 1200");
            step(5, () -> locate(place[1]));
            command(150, "effect give @s night_vision infinite 0 true");
            step(60, () -> enterRoom());
            command(20, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            command(1, "effect give @s regeneration infinite 4 true");
            command(1, "item replace entity @s weapon.mainhand with minesla:voidite_greatsword");
            step(1, () -> Minecraft.getInstance().options.hideGui = false);
            for (int i = 0; i < 3; i++) {
                shot(45, place[1] + "-luta-" + i);
            }
            step(1, () -> Minecraft.getInstance().player.setYRot(Minecraft.getInstance().player.getYRot() + 180));
            shot(3, place[1] + "-portao");
            for (int i = 0; i < 4; i++) {
                command(35, "kill @e[type=!player,distance=..16]");
            }
            shot(20, place[1] + "-aberta");
        }
    }

    /** Corre em linha reta e escreve blocos por segundo; {@code velocidade:mundo} corre em terreno que ainda não existe. */
    /** A fileira de corações em cada camada e a vida dos mobs em números. */
    private static void barScript() {
        step(1, () -> Minecraft.getInstance().getWindow().setWindowed(1280, 720));
        prepareStudio();
        command(1, "gamemode survival");
        command(1, "gamerule naturalRegeneration false");
        command(1, "item replace entity @s armor.chest with diamond_chestplate");
        int[][] lives = {{10, 10, 0}, {10, 5, 8}, {20, 20, 0}, {26, 23, 0}, {26, 23, 8}, {60, 47, 0}, {130, 130, 0}, {130, 101, 0}, {130, 101, 30}, {180, 180, 0}, {250, 187, 0}, {625, 480, 0}};
        for (int[] life : lives) {
            hearts(life[0], life[1], life[2]);
            shot(30, "vida-" + life[1] + "-de-" + life[0] + (life[2] > 0 ? "-mais-" + life[2] : ""));
        }
        hearts(60, 47, 0);
        for (String effect : List.of("poison", "wither", "regeneration")) {
            command(5, "effect give @s " + effect + " 30");
            shot(12, "vida-" + effect);
            command(1, "effect clear @s");
        }
        hearts(60, 44, 0);
        // O golpe atravessa uma camada, e o que saiu pisca.
        command(60, "damage @s 7");
        for (int i = 0; i < 6; i++) {
            shot(2, "vida-golpe-" + i);
        }
        hearts(60, 60, 0);
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "time set noon");
        command(1, "item replace entity @s weapon.mainhand with minesla:mithril_sword");
        command(1, "tp @s 0.5 -60 -3 0 12");
        List<String> mobs = List.of("husk", "minecraft:creeper", "cow", "minesla:cave_bear", "minesla:bandit");
        for (int i = 0; i < mobs.size(); i++) {
            command(1, "summon " + mobs.get(i) + " " + (4.5 - i * 2) + " -60 " + (i == 2 ? 1.5 : 2.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]"
                    + (i == 0 ? ",CustomName:'\"Bandido\"',CustomNameVisible:1b}" : "}"));
        }
        shot(20, "mobs-inteiros");
        command(1, "execute as @e[type=!player] run damage @s 7");
        shot(30, "mobs-feridos");
        command(1, "kill @e[type=!player]");
        command(1, "kill @e[type=item]");
        command(30, "summon minesla:corrupted_archmage 0.5 -60 5 {NoAI:1b,Rotation:[180f,0f]}");
        command(1, "summon wither 5.5 -60 8 {NoAI:1b}");
        command(20, "data merge entity @e[type=minesla:corrupted_archmage,limit=1] {Health:187.4f}");
        shot(20, "bosses");
    }

    /** Os números de dano, a soma no canto e o texto das armaduras com 1, 2 e 4 peças. */
    private static void damageScript() {
        step(1, () -> Minecraft.getInstance().getWindow().setWindowed(1280, 720));
        prepareStudio();
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 100");
        step(5, () -> PacketDistributor.sendToServer(new SpendPointsPayload(Map.of(Stat.STRENGTH, 90, Stat.DEXTERITY, 60))));
        command(1, "item replace entity @s weapon.mainhand with minesla:voidite_sword");
        command(1, "item replace entity @s armor.head with minesla:voidite_war_helmet");
        tooltip("armadura-1-peca");
        command(1, "item replace entity @s armor.chest with minesla:voidite_war_chestplate");
        tooltip("armadura-2-pecas");
        command(1, "item replace entity @s armor.legs with minesla:voidite_war_leggings");
        command(1, "item replace entity @s armor.feet with minesla:voidite_war_boots");
        tooltip("armadura-4-pecas");
        command(1, "tp @s 0.5 -60 0.5 0 5");
        command(1, "effect give @s minecraft:regeneration infinite 1 true");
        for (int i = -1; i <= 1; i++) {
            command(1, "summon husk " + (0.5 + i * 1.4) + " -60 3 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],Health:900f,attributes:[{id:\"minecraft:generic.max_health\",base:900}]}");
        }
        for (int i = 0; i < 7; i++) {
            strike(14);
            shot(3, "dano-golpe-" + i);
        }
        command(1, "effect give @s minecraft:strength 60 0");
        command(1, "effect give @s minecraft:slowness 60 0");
        strike(14);
        shot(3, "dano-com-efeitos");
        shot(30, "dano-parado");
        shot(40, "dano-sumiu");
        command(1, "item replace entity @s weapon.mainhand with minesla:archmage_fire_staff");
        command(1, "effect clear @s");
        step(30, () -> onServer(player -> MagicService.cast(player, Spell.FIREBALL, 2.6F)));
        for (int i = 0; i < 5; i++) {
            shot(4, "dano-magia-" + i);
        }
    }

    /** O texto dos livros e das peças, o meteoro caindo e a onda do Ceifador. */
    private static void enchantScript() {
        step(1, () -> Minecraft.getInstance().getWindow().setWindowed(1280, 720));
        prepareStudio();
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 100");
        for (String[] book : new String[][] {{"arcane_resistance", "5"}, {"echo", "3"}, {"meteor", "1"}}) {
            command(1, "item replace entity @s armor.head with enchanted_book[stored_enchantments={levels:{\"minesla:" + book[0] + "\":" + book[1] + "}}]");
            tooltip("livro-" + book[0]);
        }
        command(1, "item replace entity @s armor.head with minesla:voidite_war_helmet[enchantments={levels:{\"minesla:vitality\":5,"
                + "\"minesla:regeneration\":3,\"minesla:soulmate\":1}}]");
        tooltip("elmo-encantado");
        command(1, "clear @s");
        command(1, "minesla livros @s");
        step(10, () -> Minecraft.getInstance().setScreen(
                new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "todos-os-livros");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        for (String unique : List.of("meteor", "reaper")) {
            boolean reaper = unique.equals("reaper");
            command(1, "kill @e[type=husk]");
            command(1, "item replace entity @s weapon.mainhand with minesla:voidite_sword[enchantments={levels:{\"minesla:" + unique + "\":1}}]");
            command(1, "tp @s 0.5 -60 0.5 0 5");
            command(1, "effect give @s minecraft:regeneration infinite 1 true");
            for (int i = -1; i <= 1; i++) {
                command(1, "summon husk " + (0.5 + i * 1.4) + " -60 3 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],Health:"
                        + (reaper && i == 0 ? 1 : 900) + "f,attributes:[{id:\"minecraft:generic.max_health\",base:900}]}");
            }
            for (int i = 0; i < (reaper ? 1 : 10); i++) {
                strike(16);
            }
            for (int i = 0; i < 12; i++) {
                shot(reaper ? 1 : 3, unique + "-" + (char) ('a' + i));
            }
        }
    }

    static void onServer(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    /** Um golpe em quem está na frente, pelo mesmo caminho do clique. */
    private static void strike(int waitTicks) {
        step(waitTicks, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, minecraft.player.getBoundingBox().inflate(4)).stream()
                    .min(java.util.Comparator.comparingDouble(husk -> Math.abs(husk.getX() - 0.5)))
                    .ifPresent(husk -> minecraft.gameMode.attack(minecraft.player, husk));
        });
    }

    /** O inventário aberto com o mouse sobre o elmo. */
    private static void tooltip(String name) {
        step(10, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player));
            double scale = minecraft.getWindow().getGuiScale();
            double x = (minecraft.getWindow().getGuiScaledWidth() - 176) / 2 + 16;
            double y = (minecraft.getWindow().getGuiScaledHeight() - 166) / 2 + 16;
            try {
                for (Map.Entry<String, Double> at : Map.of("xpos", x * scale, "ypos", y * scale).entrySet()) {
                    Field field = MouseHandler.class.getDeclaredField(at.getKey());
                    field.setAccessible(true);
                    field.set(minecraft.mouseHandler, at.getValue());
                }
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        });
        shot(6, name);
        step(1, () -> Minecraft.getInstance().setScreen(null));
    }

    private static void hearts(int max, int health, int absorption) {
        step(1, () -> Minecraft.getInstance().getSingleplayerServer().execute(() -> {
            var player = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            var attribute = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            attribute.setBaseValue(attribute.getBaseValue() + max - player.getMaxHealth());
            player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_ABSORPTION).setBaseValue(100);
            player.setHealth(health);
            player.setAbsorptionAmount(absorption);
        }));
    }

    private static void speedScript() {
        prepareStudio();
        command(1, "difficulty peaceful");
        command(1, "minesla nivel @s 300");
        if (naturalWorld()) {
            // Mar aberto coberto de gelo por onde passa: terreno novo, sem morros nem árvores no caminho.
            command(1, "item replace entity @s armor.feet with diamond_boots[enchantments={levels:{\"minecraft:frost_walker\":2}}]");
            step(5, () -> locateBiome("deep_ocean"));
            step(200, () -> { });
        }
        run("sem-destreza", 60);
        step(1, () -> PacketDistributor.sendToServer(new SpendPointsPayload(Map.of(Stat.DEXTERITY, 150))));
        step(5, () -> Minecraft.getInstance().setScreen(new StatusScreen()));
        // Com o mouse parado no meio, a descrição cobriria a linha da Destreza.
        step(3, () -> {
            try {
                Field x = MouseHandler.class.getDeclaredField("xpos");
                x.setAccessible(true);
                x.set(Minecraft.getInstance().mouseHandler, 5.0);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        });
        shot(10, "velocidade-status");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        run("4x", naturalWorld() ? 600 : 160);
        if (naturalWorld()) {
            return;
        }
        step(1, () -> click(SpeedKey.KEY));
        shot(10, "velocidade-desligada");
        run("desligada", 80);
        step(1, () -> click(SpeedKey.KEY));
        // Segurar e girar a roda ajusta, e soltar depois disso não pode desligar.
        step(5, () -> {
            SpeedKey.KEY.setDown(true);
            click(SpeedKey.KEY);
        });
        for (int i = 0; i < 6; i++) {
            step(2, () -> NeoForge.EVENT_BUS.post(new InputEvent.MouseScrollingEvent(0, -1, false, false, false, 0, 0)));
        }
        step(2, () -> SpeedKey.KEY.setDown(false));
        shot(5, "velocidade-ajustada");
        run("limite 2,5x", 80);
        step(1, () -> PacketDistributor.sendToServer(new SpeedInputPayload(6)));
        command(1, "difficulty normal");
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "execute at @s run summon minesla:tomb_king ~ ~ ~20");
        run("com boss", 60);
    }

    private static void run(String name, int ticks) {
        double[] last = new double[2];
        step(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.player.setYRot(-90);
            minecraft.player.setXRot(5);
            minecraft.options.keyUp.setDown(true);
            minecraft.options.keySprint.setDown(true);
            last[0] = minecraft.player.getX();
        });
        for (int tick = 20; tick <= ticks; tick += 20) {
            int now = tick;
            step(20, () -> {
                var player = Minecraft.getInstance().player;
                System.out.printf(Locale.ROOT, "[velocidade] %s %ds: %.1f blocos/s, extra %.2f, visao %.2f%n", name, now / 20,
                        player.getX() - last[0], SpeedService.extra(player), player.getFieldOfViewModifier());
                last[0] = player.getX();
            });
        }
        shot(1, "velocidade-" + name.replace(' ', '-').replace(',', '-'));
        step(1, () -> {
            Minecraft.getInstance().options.keyUp.setDown(false);
            Minecraft.getInstance().options.keySprint.setDown(false);
        });
    }

    private static void locateBiome(String name) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var level = player.serverLevel();
            var found = level.findClosestBiome3d(biome -> biome.is(ResourceLocation.withDefaultNamespace(name)), player.blockPosition(), 6400, 64, 64);
            BlockPos at = found.getFirst();
            level.setBlockAndUpdate(new BlockPos(at.getX(), 62, at.getZ()), Blocks.PACKED_ICE.defaultBlockState());
            player.teleportTo(at.getX() + 0.5, 63, at.getZ() + 0.5);
        });
    }

    private static void enterRoom() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var level = player.serverLevel();
            BoundingBox box = built.getBoundingBox();
            ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4))
                    .flatMap(chunk -> level.getChunk(chunk.x, chunk.z).getBlockEntities().values().stream())
                    .filter(SealBlockEntity.class::isInstance).findFirst().ifPresentOrElse(seal -> {
                        BlockPos at = seal.getBlockPos();
                        System.out.println("[smoke] selo em " + at);
                        player.teleportTo(level, at.getX() - 3.5, at.getY() + 1, at.getZ() - 0.5, -90, 8);
                    }, () -> System.out.println("[smoke] nenhum selo"));
        });
    }

    /** As três mochilas, a tela delas e as abas do criativo. */
    /** Sorteia, equipa, melhora e mostra os artefatos pela tela de verdade. */
    private static void artifactScript() {
        prepareStudio();
        command(5, "clear @s");
        command(1, "xp set @s 60 levels");
        step(5, () -> Minecraft.getInstance().setScreen(new StatusScreen()));
        shot(15, "1-status-sem-artefatos");
        step(2, () -> press(15, 1));
        shot(15, "2-menu-vazio");
        step(2, () -> Minecraft.getInstance().player.closeContainer());
        for (String slot : List.of("brooch", "ring", "amulet", "bracelet")) {
            command(1, "give @s minesla:dusk_" + slot);
        }
        command(1, "give @s minesla:storm_relic");
        command(1, "minesla artefatos @s 2");
        command(1, "minesla artefatos @s 4");
        command(1, "minesla artefatos @s 6");
        step(15, () -> click(MineslaClient.STATUS_KEY));
        step(10, () -> press(15, 1));
        for (int i = 0; i < 5; i++) {
            int slot = i;
            // Os cinco primeiros do inventário ficam na barra de itens, que vem depois das outras 27 casas.
            step(10, () -> shiftClick(5 + 5 + 27 + slot));
        }
        shot(15, "3-equipados");
        for (int i = 0; i < 5; i++) {
            int slot = i;
            step(5, () -> menuButton(slot));
            for (int j = 0; j < 15; j++) {
                step(2, () -> menuButton(6));
            }
        }
        for (int i = 0; i < 3; i++) {
            int slot = i;
            step(10, () -> shiftClick(5 + 5 + 27 + 5 + slot));
        }
        step(2, () -> menuButton(4));
        shot(15, "4-melhorados-e-bandeja");
        step(2, () -> pointAt(122, 62));
        shot(5, "4b-texto-do-artefato");
        step(2, () -> pointAt(200, 270));
        shot(5, "4c-texto-do-conjunto");
        step(2, () -> menuButton(5));
        shot(15, "5-gastou-a-bandeja");
        step(2, () -> Minecraft.getInstance().player.closeContainer());
        step(5, () -> Minecraft.getInstance().setScreen(new StatusScreen()));
        shot(15, "6-status-com-artefatos");
    }

    /** Põe o ponteiro em um pixel da janela, para os textos que só aparecem com o mouse em cima. */
    static void pointAt(double x, double y) {
        try {
            for (var entry : Map.of("xpos", x, "ypos", y).entrySet()) {
                Field field = MouseHandler.class.getDeclaredField(entry.getKey());
                field.setAccessible(true);
                field.setDouble(Minecraft.getInstance().mouseHandler, entry.getValue());
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void menuButton(int button) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameMode.handleInventoryButtonClick(minecraft.player.containerMenu.containerId, button);
    }

    static void shiftClick(int slot) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameMode.handleInventoryMouseClick(minecraft.player.containerMenu.containerId, slot, 0, ClickType.QUICK_MOVE, minecraft.player);
    }

    /** Troca de mochila com o mouse e com o teclado, inclusive com um item no cursor. */
    private static void backpackArrowScript() {
        prepareStudio();
        command(1, "clear @s");
        command(1, "item replace entity @s hotbar.0 with minesla:leather_backpack[container=[{slot:0,item:{id:\"diamond\",count:12}}]]");
        command(1, "item replace entity @s hotbar.1 with minesla:mithril_backpack[container=[{slot:5,item:{id:\"bread\",count:64}}]]");
        command(1, "item replace entity @s hotbar.2 with minesla:voidite_backpack[container=[{slot:9,item:{id:\"emerald\",count:7}}]]");
        step(10, () -> click(MineslaClient.BACKPACK_KEY));
        shot(15, "setas-1-couro");
        step(2, () -> Minecraft.getInstance().gameMode.handleInventoryMouseClick(
                Minecraft.getInstance().player.containerMenu.containerId, 0, 0, ClickType.PICKUP, Minecraft.getInstance().player));
        step(5, () -> clickArrow(1, 0));
        step(10, () -> checkBackpack("seta direita com item", 1, 12));
        shot(5, "setas-2-mithril-com-diamantes");
        step(2, () -> clickArrow(1, 1));
        step(10, () -> checkBackpack("botao direito nao faz nada", 1, 12));
        step(2, () -> Minecraft.getInstance().gameMode.handleInventoryMouseClick(
                Minecraft.getInstance().player.containerMenu.containerId, 0, 0, ClickType.PICKUP, Minecraft.getInstance().player));
        step(5, () -> Minecraft.getInstance().screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0));
        step(10, () -> checkBackpack("tecla direita", 2, 0));
        shot(5, "setas-3-vazio");
        step(2, () -> clickArrow(1, 0));
        step(10, () -> checkBackpack("da a volta", 0, 0));
        step(2, () -> clickArrow(0, 0));
        step(10, () -> checkBackpack("seta esquerda", 2, 0));
        step(2, () -> Minecraft.getInstance().player.closeContainer());
    }

    /** Clica em um espaço, como o jogador faria. */
    static void pick(int slot, int button, ClickType type) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameMode.handleInventoryMouseClick(minecraft.player.containerMenu.containerId, slot, button, type, minecraft.player);
    }

    static dev.minesla.rpg.backpack.BackpackMenu bag() {
        return (dev.minesla.rpg.backpack.BackpackMenu) Minecraft.getInstance().player.containerMenu;
    }

    static void bagButton(int button) {
        Minecraft.getInstance().gameMode.handleInventoryButtonClick(bag().containerId, button);
    }

    /** Os chips, as abas, a busca e a rolagem pela tela de verdade. */
    private static void backpackChipScript() {
        prepareStudio();
        command(1, "clear @s");
        command(1, "item replace entity @s hotbar.0 with minesla:voidite_backpack[container=[{slot:0,item:{id:\"cobblestone\",count:64}},"
                + "{slot:1,item:{id:\"cobblestone\",count:64}},{slot:9,item:{id:\"emerald\",count:7}},{slot:12,item:{id:\"golden_apple\",count:9}},"
                + "{slot:20,item:{id:\"minesla:voidite_greatsword\",count:1}},{slot:30,item:{id:\"oak_log\",count:32}},{slot:31,item:{id:\"redstone\",count:60}}]]");
        command(1, "item replace entity @s hotbar.1 with minesla:leather_backpack");
        String[] chips = {"voidite_stack", "iron_slots", "astralite_slots", "craft", "iron_furnace", "voidite_furnace", "eat", "stone_potion", "diamond_filter",
                "sort", "diamond_grab", "mithril_magnet", "refill", "soul", "sangrite_stack"};
        for (int i = 0; i < chips.length; i++) {
            command(1, "item replace entity @s inventory." + i + " with minesla:" + chips[i] + "_chip");
        }
        command(1, "item replace entity @s inventory.20 with raw_iron 30");
        command(1, "item replace entity @s inventory.21 with raw_gold 30");
        command(1, "item replace entity @s inventory.22 with coal 20");
        command(1, "item replace entity @s inventory.23 with bread 20");
        command(1, "setblock 3 -60 3 chest{Items:[{Slot:0b,id:\"iron_ingot\",count:40},{Slot:1b,id:\"stick\",count:40},{Slot:2b,id:\"diamond\",count:20}]}");
        step(10, () -> click(MineslaClient.BACKPACK_KEY));
        shot(20, "chips-1-vazia");
        for (int i = 0; i < chips.length; i++) {
            int slot = i;
            step(3, () -> pick(bag().inventoryStart() + slot, 0, ClickType.QUICK_MOVE));
        }
        shot(15, "chips-2-cheia");
        step(2, () -> bagButton(13));
        shot(40, "chips-3-bancada");
        step(2, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new dev.minesla.rpg.network.BackpackCraftPayload(
                bag().containerId, net.minecraft.resources.ResourceLocation.withDefaultNamespace("diamond_pickaxe"), false)));
        shot(15, "chips-4-picareta");
        step(2, () -> bagButton(14));
        for (int i = 20; i < 23; i++) {
            int slot = i;
            step(8, () -> pick(bag().inventoryStart() + slot, 0, ClickType.QUICK_MOVE));
        }
        shot(80, "chips-5-fornalha-ferro");
        step(2, () -> bagButton(15));
        shot(15, "chips-6-fornalha-vazionita");
        step(2, () -> bagButton(16));
        step(8, () -> pick(bag().inventoryStart() + 23, 0, ClickType.QUICK_MOVE));
        shot(15, "chips-7-comida");
        step(2, () -> bagButton(18));
        step(8, () -> pick(bag().inventoryStart() + 27, 0, ClickType.PICKUP));
        step(4, () -> pick(0, 0, ClickType.PICKUP));
        step(4, () -> pick(bag().tabStart(), 0, ClickType.PICKUP));
        step(4, () -> pick(0, 0, ClickType.PICKUP));
        shot(10, "chips-8-filtro");
        step(2, () -> Minecraft.getInstance().screen.mouseScrolled(300, 150, 0, -3));
        shot(10, "chips-9-rolada");
        step(2, () -> Minecraft.getInstance().screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .forEach(box -> {
                    Minecraft.getInstance().screen.setFocused(box);
                    box.setValue("pedreg");
                }));
        step(4, () -> Minecraft.getInstance().screen.keyPressed(GLFW.GLFW_KEY_E, 0, 0));
        shot(10, "chips-10-busca");
        step(2, () -> Minecraft.getInstance().player.closeContainer());
        step(10, () -> click(MineslaClient.BACKPACK_KEY));
        step(10, () -> ((AbstractButton) Minecraft.getInstance().screen.children().stream().filter(AbstractButton.class::isInstance).toList().get(3)).onPress());
        shot(15, "chips-11-organizada");
        step(2, () -> Minecraft.getInstance().player.closeContainer());
    }

    /** Clica e solta de verdade em cima da seta, porque soltar fora da janela é o que joga o item no chão. */
    private static void clickArrow(int index, int button) {
        var arrow = (AbstractButton) Minecraft.getInstance().screen.children().get(index);
        double x = arrow.getX() + 10;
        double y = arrow.getY() + 10;
        Minecraft.getInstance().screen.mouseClicked(x, y, button);
        Minecraft.getInstance().screen.mouseReleased(x, y, button);
    }

    private static void checkBackpack(String what, int slot, int carried) {
        var menu = (dev.minesla.rpg.backpack.BackpackMenu) Minecraft.getInstance().player.containerMenu;
        boolean ok = menu.backpackSlot() == slot && menu.getCarried().getCount() == carried;
        System.out.println("[setas] " + (ok ? "ok: " : "ERRO: ") + what + ", espaco " + menu.backpackSlot() + ", cursor " + menu.getCarried());
    }

    private static void backpackScript() {
        prepareStudio();
        String[] names = {"leather", "mithril", "voidite"};
        for (String name : names) {
            command(1, "clear @s");
            command(1, "item replace entity @s weapon.mainhand with minesla:" + name + "_backpack[container=[{slot:0,item:{id:\"diamond\",count:12}},"
                    + "{slot:3,item:{id:\"minesla:voidite_greatsword\",count:1}},{slot:10,item:{id:\"bread\",count:64}}]]");
            command(1, "give @s oak_log 40");
            shot(15, "1-mao-" + name);
            step(5, () -> click(MineslaClient.BACKPACK_KEY));
            shot(15, "2-tela-" + name);
            step(2, () -> Minecraft.getInstance().player.closeContainer());
        }
        command(1, "clear @s");
        for (String name : names) {
            command(1, "give @s minesla:" + name + "_backpack");
        }
        command(1, "summon item_frame 0 -58 5 {Facing:2b,Fixed:1b,Item:{id:\"minesla:leather_backpack\",count:1}}");
        command(1, "gamemode creative");
        step(20, () -> Minecraft.getInstance().setScreen(new CreativeModeInventoryScreen(Minecraft.getInstance().player,
                Minecraft.getInstance().player.connection.enabledFeatures(), true)));
        for (int i = 0; i < 7; i++) {
            int index = i;
            step(10, () -> {
                // Só aqui os itens e as abas já estão registrados.
                CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.stream()
                        .filter(entry -> BuiltInRegistries.CREATIVE_MODE_TAB.getKey(entry).getNamespace().equals(Minesla.MOD_ID)).toList().get(index);
                try {
                    var screen = (CreativeModeInventoryScreen) Minecraft.getInstance().screen;
                    Field pages = CreativeModeInventoryScreen.class.getDeclaredField("pages");
                    pages.setAccessible(true);
                    for (Object page : (List<?>) pages.get(screen)) {
                        if (((CreativeTabsScreenPage) page).getVisibleTabs().contains(tab)) {
                            screen.setCurrentPage((CreativeTabsScreenPage) page);
                        }
                    }
                    Method select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
                    select.setAccessible(true);
                    select.invoke(screen, tab);
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            shot(10, "3-aba-" + i);
        }
    }

    private static void onBoss(Consumer<BossEntity> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().getFirst().serverLevel().getAllEntities().forEach(entity -> {
            if (entity instanceof BossEntity boss) {
                action.accept(boss);
            }
        }));
    }

    /** Constrói cada estrutura no mundo normal, no Nether e no End e fotografa por fora e por dentro. */
    private static void dungeonScript() {
        String only = System.getProperty("minesla.smoke").replaceFirst("dungeons:?", "");
        prepareStudio();
        command(1, "gamemode spectator");
        command(1, "difficulty peaceful");
        String[][] places = {{"overworld", "forgotten_crypt", "arcane_tower", "ruined_shrine", "lost_camp"},
                {"the_nether", "infernal_forge", "cathedral_of_ashes", "cracked_obelisk", "ash_outpost"},
                {"the_end", "void_sanctuary", "broken_observatory", "broken_gate", "crystal_garden"}};
        for (String[] place : places) {
            for (int i = 1; i < place.length; i++) {
                String name = place[i];
                if (!only.isEmpty() && !only.equals(name)) {
                    continue;
                }
                int x = 3000 * i;
                command(5, "execute in " + place[0] + " run tp @s " + x + " 100 1200");
                step(5, () -> locate(name));
                step(100, SmokeClient::lookOutside);
                command(1, "effect give @s night_vision infinite 0 true");
                shot(260, name + "-fora");
                step(2, () -> lookInside(0));
                shot(25, name + "-entrada");
                for (int room = 1; i <= 2 && room <= 7; room++) {
                    int index = room;
                    step(2, () -> lookInside(index));
                    shot(room == 7 ? 120 : 25, name + "-sala-" + room);
                }
            }
        }
    }

    private static StructureStart built;

    /** Usa a mesma busca de {@code /locate}: só acha o que o mundo gera sozinho. */
    private static void locate(String name) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var level = player.serverLevel();
            var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, Minesla.id(name)));
            var found = level.getChunkSource().getGenerator()
                    .findNearestMapStructure(level, HolderSet.direct(holder), player.blockPosition(), 100, false);
            built = found == null ? StructureStart.INVALID_START
                    : level.getChunk(new ChunkPos(found.getFirst()).x, new ChunkPos(found.getFirst()).z, ChunkStatus.STRUCTURE_STARTS)
                            .getStartForStructure(holder.value());
            System.out.println("[smoke] " + name + ": " + (found == null ? "sem lugar" : built.getPieces().size() + " pecas em "
                    + built.getBoundingBox() + ", a " + (int) Math.sqrt(player.blockPosition().distSqr(found.getFirst())) + " blocos"));
            if (found != null) {
                BlockPos center = built.getBoundingBox().getCenter();
                player.teleportTo(center.getX(), center.getY() + 20, center.getZ());
            }
        });
    }

    private static void lookOutside() {
        if (built.isValid()) {
            BlockPos door = DungeonStructure.entrance(new PiecesContainer(built.getPieces()));
            BoundingBox box = new BoundingBox(door).inflatedBy(7);
            BoundingBox all = built.getBoundingBox();
            boolean tall = all.getYSpan() > 40;
            view(new Vec3(all.minX() - (tall ? 26 : 14), all.maxY() + (tall ? 0 : 5), box.minZ() - (tall ? 26 : 14)), all.getCenter().above(tall ? 4 : all.getYSpan() / 3));
        }
    }

    /** Fica em um canto da peça, olhando para o canto oposto. A última é sempre a sala do boss ou a escada. */
    private static void lookInside(int index) {
        if (!built.isValid()) {
            return;
        }
        // Primeiro a entrada, depois as escadas, as salas e, por último, a do boss.
        BlockPos door = DungeonStructure.entrance(new PiecesContainer(built.getPieces()));
        var pieces = new ArrayList<>(built.getPieces());
        pieces.sort(Comparator.comparing(piece -> piece.getBoundingBox().getCenter().equals(door) ? 0 : piece instanceof DungeonPiece dungeon
                && dungeon.isStairs() ? 1 : piece.getBoundingBox().getXSpan() > 30 && built.getPieces().size() > 10 ? 3 : 2));
        BoundingBox box = pieces.get(index == 7 ? pieces.size() - 1 : Math.min(index, pieces.size() - 1)).getBoundingBox();
        BlockPos center = box.getCenter();
        double reach = box.getXSpan() / 2.0 - (box.getXSpan() > 36 ? 10 : box.getXSpan() > 20 ? 6 : 2.5);
        view(new Vec3(center.getX() - reach, box.minY() + 8, center.getZ() - reach * 0.8), new BlockPos(center.getX(), box.minY() + 5, center.getZ()));
    }

    static void show(boolean interfaceVisible) {
        Minecraft.getInstance().options.hideGui = !interfaceVisible;
    }

    static void view(Vec3 from, BlockPos to) {
        Minecraft.getInstance().options.hideGui = true;
        Vec3 way = Vec3.atCenterOf(to).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
        double pitch = -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
        Minecraft.getInstance().player.connection.sendCommand(String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f %.1f %.1f",
                from.x, from.y - 1.6, from.z, yaw, pitch));
    }

    static void click(KeyMapping key) {
        KeyMapping.click(key.getKey());
    }

    static void burst(String name, int frames, Runnable action) {
        step(25, action);
        for (int frame = 1; frame <= frames; frame++) {
            shot(2, name + "-" + (char) ('a' + frame - 1));
        }
    }

    static void step(int waitTicks, Runnable action) {
        STEPS.add(new Step(waitTicks, action));
    }

    /** Só segue quando a condição valer, conferida a cada meio segundo por até um minuto. */
    static void until(BooleanSupplier ready) {
        step(10, () -> until(ready, 120));
    }

    static void until(BooleanSupplier ready, int left) {
        if (!ready.getAsBoolean() && left > 0) {
            STEPS.addFirst(new Step(10, () -> until(ready, left - 1)));
        } else if (left == 0) {
            System.out.println("[smoke] desisti de esperar");
        }
    }

    /** Espera o mundo em volta carregar e ser desenhado, até um minuto. */
    static void settle() {
        until(() -> !Arrival.isPending(Minecraft.getInstance().player));
        step(20, () -> settle(System.nanoTime(), 0));
    }

    private static void settle(long since, int tries) {
        Minecraft minecraft = Minecraft.getInstance();
        int reach = Math.min(minecraft.options.getEffectiveRenderDistance() - 1, 10);
        ChunkPos here = minecraft.player.chunkPosition();
        long missing = ChunkPos.rangeClosed(here, reach).filter(at -> !minecraft.level.getChunkSource().hasChunk(at.x, at.z)
                && Math.hypot(at.x - here.x, at.z - here.z) < reach).count();
        if (tries < 120 && (missing > 0 || !minecraft.levelRenderer.hasRenderedAllSections())) {
            STEPS.addFirst(new Step(10, () -> settle(since, tries + 1)));
        } else {
            System.out.printf(Locale.ROOT, "[smoke] mundo pronto em %.1f s, %d pedacos%n", (System.nanoTime() - since) / 1e9,
                    minecraft.level.getChunkSource().getLoadedChunksCount());
        }
    }

    static void command(int waitTicks, String command) {
        step(waitTicks, () -> Minecraft.getInstance().player.connection.sendCommand(command));
    }

    static void shot(int waitTicks, String name) {
        step(waitTicks, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(),
                    message -> System.out.println("[smoke] " + message.getString()));
        });
    }

    private static void press(int button, int times) {
        var widget = (AbstractButton)
                Minecraft.getInstance().screen.children().get(button);
        for (int i = 0; i < times; i++) {
            widget.onPress();
        }
    }

    private static boolean naturalWorld() {
        return System.getProperty("minesla.smoke").matches("dungeons.*|salas|velocidade:mundo|montarias:mundo|reino.*|batalha(?!:arma).*|atlas|missao.*|grupo:anfitriao");
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!worldRequested && PartySmoke.isGuest()) {
            worldRequested = PartySmoke.connect();
            return;
        }
        if (!worldRequested) {
            if (minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
                worldRequested = true;
                minecraft.createWorldOpenFlows().createFreshLevel("smoke-" + System.currentTimeMillis(),
                        new LevelSettings("Smoke", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                                new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1234L, naturalWorld(), false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(naturalWorld() ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(),
                        minecraft.screen);
            }
            return;
        }
        if (minecraft.player == null || minecraft.getOverlay() != null || wait-- > 0 || STEPS.isEmpty()) {
            return;
        }
        STEPS.poll().action().run();
        wait = STEPS.isEmpty() ? 0 : STEPS.peek().waitTicks();
    }
}
