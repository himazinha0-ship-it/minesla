package dev.minesla.rpg.test;

import dev.minesla.rpg.client.StatusScreen;
import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.client.magic.SpellWheelScreen;
import dev.minesla.rpg.magic.Spell;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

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
        } else if (script.equals("itens")) {
            gearScript();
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

    private static void studioCamera(ViewportEvent.ComputeCameraAngles event) {
        if (studio == null) {
            return;
        }
        try {
            Method move = Camera.class.getDeclaredMethod("setPosition", Vec3.class);
            move.setAccessible(true);
            move.invoke(event.getCamera(), studio);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
        event.setYaw(studioYaw);
        event.setPitch(12);
    }

    /** Leva o jogador a um lugar limpo e põe a câmera na diagonal da frente dele. */
    private static void scene(double x, String main, String off, String... husks) {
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

    private static void firstPerson() {
        step(1, () -> {
            studio = null;
            Minecraft.getInstance().options.hideGui = false;
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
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

    private static void prepareStudio() {
        NeoForge.EVENT_BUS.addListener(SmokeClient::studioCamera);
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

    private static void click(KeyMapping key) {
        KeyMapping.click(key.getKey());
    }

    private static void burst(String name, int frames, Runnable action) {
        step(25, action);
        for (int frame = 1; frame <= frames; frame++) {
            shot(2, name + "-" + (char) ('a' + frame - 1));
        }
    }

    private static void step(int waitTicks, Runnable action) {
        STEPS.add(new Step(waitTicks, action));
    }

    private static void command(int waitTicks, String command) {
        step(waitTicks, () -> Minecraft.getInstance().player.connection.sendCommand(command));
    }

    private static void shot(int waitTicks, String name) {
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

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!worldRequested) {
            if (minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
                worldRequested = true;
                minecraft.createWorldOpenFlows().createFreshLevel("smoke-" + System.currentTimeMillis(),
                        new LevelSettings("Smoke", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                                new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1234L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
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
