package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.atlas.AtlasIcon;
import dev.minesla.rpg.client.atlas.AtlasMarkers;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.BankPayload;
import dev.minesla.rpg.network.DestinationsPayload;
import dev.minesla.rpg.network.DialoguePayload;
import dev.minesla.rpg.network.GatewayPayload;
import dev.minesla.rpg.network.GuildPayload;
import dev.minesla.rpg.network.KingdomActionPayload;
import dev.minesla.rpg.network.MarkersPayload;
import dev.minesla.rpg.network.NewsPayload;
import dev.minesla.rpg.network.ShopPayload;
import dev.minesla.rpg.network.SpeechPayload;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** A parte dos reinos que só existe no cliente: telas, balões, tempo e a cena da carruagem. */
public final class KingdomClient {
    public static final KeyMapping QUESTS_KEY = new KeyMapping("key.minesla.quests", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, "key.categories.minesla");
    private static final NumberFormat NUMBERS = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));

    private KingdomClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(QUESTS_KEY));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ModEntities.CITIZEN.get(), context -> cast(new PersonRenderer(context)));
            event.registerEntityRenderer(ModEntities.LOST.get(), context -> cast(new PersonRenderer(context)));
            event.registerEntityRenderer(ModEntities.BANDIT.get(), context -> cast(new PersonRenderer(context)));
            event.registerEntityRenderer(ModEntities.ADVENTURER.get(), context -> cast(new PersonRenderer(context)));
            event.registerEntityRenderer(ModEntities.VILLAIN.get(), context -> cast(new PersonRenderer(context)));
            event.registerEntityRenderer(ModEntities.SOLDIER.get(), context -> cast(new PersonRenderer(context)));
            event.registerEntityRenderer(ModEntities.MONARCH.get(), context -> cast(new PersonRenderer(context)));
            event.registerEntityRenderer(ModEntities.CARRIAGE.get(), CarriageRenderer::new);
            event.registerEntityRenderer(ModEntities.WAGON.get(), WagonRenderer::new);
            event.registerEntityRenderer(ModEntities.TOKEN.get(), TokenRenderer::new);
        });
        NeoForge.EVENT_BUS.addListener(KingdomClient::tick);
        NeoForge.EVENT_BUS.addListener(KingdomClient::drawPurse);
        NeoForge.EVENT_BUS.addListener(Climate::fog);
        NeoForge.EVENT_BUS.register(Cinema.class);
        NeoForge.EVENT_BUS.register(EscapeScene.class);
        NeoForge.EVENT_BUS.addListener(TitleTag::draw);
    }

    @SuppressWarnings("unchecked")
    private static <T extends net.minecraft.world.entity.Entity> net.minecraft.client.renderer.entity.EntityRenderer<T> cast(PersonRenderer renderer) {
        return (net.minecraft.client.renderer.entity.EntityRenderer<T>) (Object) renderer;
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (QUESTS_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new QuestLogScreen());
            }
        }
        if (minecraft.level != null && !minecraft.isPaused()) {
            Climate.tick(minecraft);
            if (minecraft.player.tickCount % 20 == 0) {
                AtlasMarkers.set("quests", Journey.get(minecraft.player).quests().stream().filter(quest -> quest.located() && !quest.isDone())
                        .map(quest -> new AtlasMarkers.Marker(quest.title(), quest.x(), quest.z(), Ui.GOLD & 0xFFFFFF, AtlasIcon.QUEST, quest.dimension())).toList());
            }
        }
    }

    public static String coins(int amount) {
        return NUMBERS.format(amount);
    }

    /** Uma moeda desenhada à mão, 9x9. */
    public static void coin(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 2, y, x + 7, y + 9, Ui.GOLD_DARK);
        graphics.fill(x, y + 2, x + 9, y + 7, Ui.GOLD_DARK);
        graphics.fill(x + 1, y + 1, x + 8, y + 8, Ui.GOLD_DARK);
        graphics.fill(x + 2, y + 1, x + 7, y + 8, Ui.GOLD);
        graphics.fill(x + 1, y + 2, x + 8, y + 7, Ui.GOLD);
        graphics.fill(x + 3, y + 2, x + 6, y + 3, 0xFFFFF0B0);
        // Coroa de três pontas.
        graphics.fill(x + 2, y + 3, x + 3, y + 6, 0xFF8A5A14);
        graphics.fill(x + 4, y + 3, x + 5, y + 6, 0xFF8A5A14);
        graphics.fill(x + 6, y + 3, x + 7, y + 6, 0xFF8A5A14);
        graphics.fill(x + 2, y + 5, x + 7, y + 6, 0xFF8A5A14);
    }

    /** Preço com a moeda ao lado, alinhado à direita em {@code right}. */
    static void price(GuiGraphics graphics, int amount, int right, int y, int color) {
        var font = Minecraft.getInstance().font;
        String text = coins(amount);
        coin(graphics, right - 9, y - 1);
        graphics.drawString(font, text, right - 12 - font.width(text), y, color);
    }

    private static void drawPurse(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof EffectRenderingInventoryScreen<?> screen
                && (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) {
            int coins = Journey.get(Minecraft.getInstance().player).coins();
            String text = coins(coins);
            var font = Minecraft.getInstance().font;
            int width = font.width(text) + 22;
            int x = screen.getGuiLeft() + screen.getXSize() - width;
            int y = screen.getGuiTop() - (screen instanceof CreativeModeInventoryScreen ? 48 : 18);
            GuiGraphics graphics = event.getGuiGraphics();
            graphics.fill(x, y, x + width, y + 15, Ui.PANEL);
            graphics.renderOutline(x, y, width, 15, Ui.GOLD_DARK);
            coin(graphics, x + 4, y + 3);
            graphics.drawString(font, text, x + 17, y + 4, Ui.GOLD);
        }
    }

    static void act(int entity, String action, String detail, int amount) {
        PacketDistributor.sendToServer(new KingdomActionPayload(entity, action, detail, amount));
    }

    public static void onSpeech(SpeechPayload payload) {
        if (Cinema.isActive()) {
            Cinema.caption(payload.text());
        } else {
            PersonRenderer.say(payload.entity(), payload.text());
        }
    }

    public static void onGuild(GuildPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof GuildScreen open) {
            open.update(payload);
        } else {
            minecraft.setScreen(new GuildScreen(payload));
        }
    }

    public static void onShop(ShopPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof ShopScreen open) {
            open.update(payload);
        } else {
            minecraft.setScreen(new ShopScreen(payload));
        }
    }

    public static void onBank(BankPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        // Com a tela aberta, os valores já mudam sozinhos.
        if (!(minecraft.screen instanceof BankScreen)) {
            minecraft.setScreen(new BankScreen(payload));
        }
    }

    public static void onDialogue(DialoguePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!payload.isClosing()) {
            minecraft.setScreen(new DialogueScreen(payload));
        } else if (minecraft.screen instanceof DialogueScreen) {
            minecraft.setScreen(null);
        }
    }

    public static void onNews(NewsPayload payload) {
        Minecraft.getInstance().setScreen(new NewsScreen(payload));
    }

    public static void onMarkers(MarkersPayload payload) {
        AtlasMarkers.set("adventures", payload.marks().stream().map(mark -> new AtlasMarkers.Marker(mark.name(), mark.x(), mark.z(), mark.color(),
                switch (mark.icon()) {
                    case TARGET -> AtlasIcon.TARGET;
                    case ADVENTURER -> AtlasIcon.ADVENTURER;
                    case HOME -> AtlasIcon.CITY;
                    case CARAVAN -> AtlasIcon.CARAVAN;
                    case POST -> AtlasIcon.POST;
                    case WAR -> AtlasIcon.WAR;
                    case FESTIVAL -> AtlasIcon.FESTIVAL;
                }, mark.dimension())).toList());
    }

    public static void onDestinations(DestinationsPayload payload) {
        Minecraft.getInstance().setScreen(new DestinationsScreen(payload));
    }

    public static void onGateway(GatewayPayload payload) {
        Minecraft.getInstance().setScreen(new GatewayScreen(payload));
    }

    /** Distância e para que lado, por exemplo "320 blocos, nordeste". */
    static Component direction(int x, int z) {
        var player = Minecraft.getInstance().player;
        double dx = x - player.getX();
        double dz = z - player.getZ();
        int side = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8);
        return Component.translatable("gui.minesla.direction", coins((int) Math.hypot(dx, dz)), Component.translatable("gui.minesla.side." + side));
    }

    static int color(Country country) {
        return 0xFF000000 | country.color;
    }
}
