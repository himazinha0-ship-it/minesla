package dev.minesla.rpg.client.party;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.client.atlas.AtlasIcon;
import dev.minesla.rpg.client.atlas.AtlasMarkers;
import dev.minesla.rpg.network.PartyActionPayload;
import dev.minesla.rpg.network.PartyActionPayload.Action;
import dev.minesla.rpg.network.PartyPayload;
import dev.minesla.rpg.network.PartyPayload.Member;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** O que este jogador sabe do próprio grupo, a tecla e as marcas dos amigos no Atlas. */
public final class PartyClient {
    public static final KeyMapping KEY = new KeyMapping("key.minesla.party", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.minesla");
    private static final PartyPayload NOTHING = PartyPayload.alone(PartyActionPayload.NOBODY);
    private static final int MARK = 0x6FE0FF;

    private static PartyPayload party = NOTHING;

    private PartyClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(KEY));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft minecraft = Minecraft.getInstance();
            while (KEY.consumeClick()) {
                if (minecraft.player != null && minecraft.screen == null) {
                    minecraft.setScreen(new PartyScreen());
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> party = NOTHING);
    }

    public static PartyPayload party() {
        return party;
    }

    public static boolean inParty() {
        return !party.members().isEmpty();
    }

    static boolean isLeader() {
        return inParty() && party.leader().equals(Minecraft.getInstance().player.getUUID());
    }

    /** Todos menos este jogador. */
    static List<Member> mates() {
        UUID me = Minecraft.getInstance().player.getUUID();
        return party.members().stream().filter(member -> !member.id().equals(me)).toList();
    }

    /** Quem faz esta missão junto com este jogador. */
    public static List<String> partners(String quest) {
        return party.members().stream().filter(member -> member.quests().contains(quest)).map(Member::name).toList();
    }

    public static void onParty(PartyPayload payload) {
        party = payload;
        AtlasMarkers.set("party", mates().stream().filter(Member::online).map(mate -> new AtlasMarkers.Marker(Component.literal(mate.name()), mate.place().x(),
                mate.place().z(), MARK, AtlasIcon.PLAYER, ResourceKey.create(Registries.DIMENSION, mate.place().dimension()))).toList());
    }

    static void act(Action action, UUID target) {
        PacketDistributor.sendToServer(new PartyActionPayload(action, target, ""));
    }

    public static void act(Action action, String quest) {
        PacketDistributor.sendToServer(new PartyActionPayload(action, PartyActionPayload.NOBODY, quest));
    }

    static PlayerSkin skin(UUID player) {
        PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(player);
        return info == null ? DefaultPlayerSkin.get(player) : info.getSkin();
    }
}
