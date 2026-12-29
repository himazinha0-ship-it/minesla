package dev.minesla.rpg.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.artifact.ArtifactScreen;
import dev.minesla.rpg.client.artifact.ArtifactTooltip;
import dev.minesla.rpg.client.atlas.AtlasRecorder;
import dev.minesla.rpg.client.backpack.BackpackScreen;
import dev.minesla.rpg.client.boss.BossRenderer;
import dev.minesla.rpg.client.boss.BossShotRenderer;
import dev.minesla.rpg.client.boss.HazardRenderer;
import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.client.combat.CombatAnimations;
import dev.minesla.rpg.client.combat.CombatHud;
import dev.minesla.rpg.client.combat.SkillTooltip;
import dev.minesla.rpg.client.combat.SlashEffects;
import dev.minesla.rpg.client.decor.DecorClient;
import dev.minesla.rpg.client.dungeon.ChestRenderer;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.client.enchant.EnchantTooltip;
import dev.minesla.rpg.client.fishing.FishingHud;
import dev.minesla.rpg.client.gear.SetTooltip;
import dev.minesla.rpg.client.gear.TemperTooltip;
import dev.minesla.rpg.client.kingdom.KingdomClient;
import dev.minesla.rpg.client.finale.BoonRenderer;
import dev.minesla.rpg.client.finale.VoidDragonRenderer;
import dev.minesla.rpg.client.magic.ClientMagic;
import dev.minesla.rpg.client.magic.MagicHud;
import dev.minesla.rpg.client.magic.SpellProjectileRenderer;
import dev.minesla.rpg.client.magic.SpellZoneRenderer;
import dev.minesla.rpg.client.mob.DungeonMobRenderer;
import dev.minesla.rpg.client.mob.WildRenderer;
import dev.minesla.rpg.client.mount.ClientMounts;
import dev.minesla.rpg.client.party.PartyClient;
import dev.minesla.rpg.client.party.PartyHud;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.network.OpenBackpackPayload;
import dev.minesla.rpg.registry.ModMenus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Parte do mod que só existe no cliente: teclas, telas e HUD. */
@Mod(value = Minesla.MOD_ID, dist = Dist.CLIENT)
public final class MineslaClient {
    public static final KeyMapping STATUS_KEY = new KeyMapping("key.minesla.status", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.minesla");

    public static final KeyMapping BACKPACK_KEY = new KeyMapping("key.minesla.backpack", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.minesla");

    public MineslaClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        CombatAnimations.register();
        KingdomClient.register(modBus);
        PartyClient.register(modBus);
        DecorClient.register(modBus);
        ClientMounts.register(modBus);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(DungeonChestBlock.BOX.get(), context -> new ChestRenderer()));
        LevelHud hud = new LevelHud();
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(STATUS_KEY);
            event.register(BACKPACK_KEY);
            event.register(SpeedKey.KEY);
            event.register(ClientCombat.ROLL_KEY);
            event.register(ClientCombat.PARRY_KEY);
            event.register(ClientCombat.SKILL_KEY);
            event.register(ClientMagic.WHEEL_KEY);
        });
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModMenus.BACKPACK.get(), BackpackScreen::new);
            event.register(ModMenus.ARTIFACTS.get(), ArtifactScreen::new);
        });
        modBus.addListener((RegisterGuiLayersEvent event) -> {
            event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, Minesla.id("level"), hud);
            event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, Minesla.id("party"), new PartyHud());
            event.registerBelow(VanillaGuiLayers.BOSS_OVERLAY, Minesla.id("boss_health_start"), HealthBars::beginBossBars);
            event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, Minesla.id("boss_health"), HealthBars::drawBossNumbers);
            event.registerAbove(VanillaGuiLayers.EFFECTS, Minesla.id("damage_total"), DamageNumbers::drawTotal);
            event.registerAbove(VanillaGuiLayers.HOTBAR, Minesla.id("combat"), new CombatHud());
            event.registerAbove(VanillaGuiLayers.HOTBAR, Minesla.id("magic"), new MagicHud());
            // Depois das fileiras de vida e fome, para saber a altura delas.
            event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME, Minesla.id("fishing"), new FishingHud());
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ModEntities.SPELL_PROJECTILE.get(), SpellProjectileRenderer::new);
            event.registerEntityRenderer(ModEntities.SPELL_ZONE.get(), SpellZoneRenderer::new);
            event.registerEntityRenderer(ModEntities.VOID_DRAGON.get(), VoidDragonRenderer::new);
            event.registerEntityRenderer(ModEntities.BOON.get(), BoonRenderer::new);
            event.registerEntityRenderer(ModEntities.HAZARD.get(), HazardRenderer::new);
            event.registerEntityRenderer(ModEntities.WITCH_FLASK.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ModEntities.BOSS_SHOT.get(), BossShotRenderer::new);
            ModEntities.BOSSES.forEach((kind, type) ->
                    event.registerEntityRenderer(type.get(), context -> new BossRenderer(context, kind)));
            ModEntities.MOBS.forEach((kind, type) ->
                    event.registerEntityRenderer(type.get(), context -> new DungeonMobRenderer(context, kind)));
            ModEntities.WILD_ANIMALS.forEach((kind, type) ->
                    event.registerEntityRenderer(type.get(), context -> new WildRenderer<>(context, kind)));
            event.registerEntityRenderer(ModEntities.WIND_HORSE.get(), context -> new WildRenderer<>(context, WildKind.WIND_HORSE));
            ModEntities.WILD_MONSTERS.forEach((kind, type) ->
                    event.registerEntityRenderer(type.get(), context -> new WildRenderer<>(context, kind)));
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            hud.tick();
            openRequestedScreens();
            HealthBars.tick();
            DamageNumbers.tick();
            SpeedKey.tick();
            ClientCombat.tick();
            CombatAnimations.tick();
            CombatHud.tick();
            ClientMagic.tick();
            MagicHud.tick();
            AtlasRecorder.tick();
            FishingHud.tick();
        });
        NeoForge.EVENT_BUS.addListener(FishingHud::onClick);
        NeoForge.EVENT_BUS.addListener(CombatAnimations::warmUp);
        NeoForge.EVENT_BUS.addListener(AtlasRecorder::onChunk);
        NeoForge.EVENT_BUS.addListener(AtlasRecorder::onLeave);
        NeoForge.EVENT_BUS.addListener(AtlasRecorder::onShutdown);
        NeoForge.EVENT_BUS.addListener(ClientCombat::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(ClientCombat::onMouseAction);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ClientCombat::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(ClientCombat::onCamera);
        NeoForge.EVENT_BUS.addListener(SlashEffects::render);
        NeoForge.EVENT_BUS.addListener(EnchantTooltip::add);
        NeoForge.EVENT_BUS.addListener(SkillTooltip::add);
        NeoForge.EVENT_BUS.addListener(ArtifactTooltip::add);
        NeoForge.EVENT_BUS.addListener(SetTooltip::add);
        NeoForge.EVENT_BUS.addListener(TemperTooltip::add);
        NeoForge.EVENT_BUS.addListener(HealthBars::draw);
        NeoForge.EVENT_BUS.addListener(DamageNumbers::render);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HealthBars::onBossBar);
        // Antes da troca de magia, que também usa a roda do mouse.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, SpeedKey::onScroll);
        NeoForge.EVENT_BUS.addListener(SpeedKey::onFov);
        NeoForge.EVENT_BUS.addListener(ClientMagic::onScroll);
        NeoForge.EVENT_BUS.addListener(ClientMagic::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(ClientMagic::render);
    }

    private static void openRequestedScreens() {
        Minecraft minecraft = Minecraft.getInstance();
        while (STATUS_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new StatusScreen());
            }
        }
        while (BACKPACK_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                PacketDistributor.sendToServer(new OpenBackpackPayload());
            }
        }
    }
}
