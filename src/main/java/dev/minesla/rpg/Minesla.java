package dev.minesla.rpg;

import dev.minesla.rpg.backpack.BackpackTicker;
import dev.minesla.rpg.artifact.SetPowers;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.combat.CombatEvents;
import dev.minesla.rpg.combat.Criticals;
import dev.minesla.rpg.combat.DamageReport;
import dev.minesla.rpg.combat.DuelRules;
import dev.minesla.rpg.command.MineslaCommands;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.dungeon.quest.Escape;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.enchant.EnchantBooks;
import dev.minesla.rpg.enchant.EnchantCombat;
import dev.minesla.rpg.enchant.EnchantSurvival;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.fishing.Angling;
import dev.minesla.rpg.gear.GearEvents;
import dev.minesla.rpg.gear.SetPowerEvents;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.kingdom.KingdomEvents;
import dev.minesla.rpg.kingdom.PlayerBlocks;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.atlas.AtlasService;
import dev.minesla.rpg.kingdom.court.RoyalScenes;
import dev.minesla.rpg.kingdom.crime.Locks;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.gateway.GateScenes;
import dev.minesla.rpg.kingdom.gateway.Watch;
import dev.minesla.rpg.kingdom.guild.Challenge;
import dev.minesla.rpg.kingdom.guild.QuestScenes;
import dev.minesla.rpg.kingdom.home.HouseTour;
import dev.minesla.rpg.kingdom.travel.Travel;
import dev.minesla.rpg.mount.MountSpawner;
import dev.minesla.rpg.mount.Stables;
import dev.minesla.rpg.network.ModNetwork;
import dev.minesla.rpg.party.Parties;
import dev.minesla.rpg.party.PartyCommands;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModBlocks;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModDataMaps;
import dev.minesla.rpg.registry.ModEffects;
import dev.minesla.rpg.registry.ModGameRules;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.registry.ModMenus;
import dev.minesla.rpg.registry.ModStructures;
import dev.minesla.rpg.stats.SpeedService;
import dev.minesla.rpg.stats.StatEvents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@Mod(Minesla.MOD_ID)
public final class Minesla {
    public static final String MOD_ID = "minesla";

    public Minesla(IEventBus modBus, ModContainer container) {
        ModAttributes.liftHealthLimit();
        ModAttributes.register(modBus);
        ModAttachments.register(modBus);
        ModComponents.register(modBus);
        ModBlocks.register(modBus);
        DecorBlocks.register(modBus);
        DungeonChestBlock.register(modBus);
        ModItems.register(modBus);
        ModMenus.register(modBus);
        ModEntities.register(modBus);
        ModEffects.register(modBus);
        ModStructures.register(modBus);
        EnchantBooks.register(modBus);
        ModGameRules.register();
        modBus.addListener(ModDataMaps::register);
        modBus.addListener(ModNetwork::register);
        container.registerConfig(ModConfig.Type.SERVER, MineslaConfig.SPEC);

        NeoForge.EVENT_BUS.register(StatEvents.class);
        NeoForge.EVENT_BUS.register(SpeedService.class);
        NeoForge.EVENT_BUS.register(CombatEvents.class);
        NeoForge.EVENT_BUS.register(Criticals.class);
        NeoForge.EVENT_BUS.register(Hunting.class);
        NeoForge.EVENT_BUS.register(SetPowers.class);
        NeoForge.EVENT_BUS.register(GearEvents.class);
        NeoForge.EVENT_BUS.register(SetPowerEvents.class);
        NeoForge.EVENT_BUS.register(EnchantCombat.class);
        NeoForge.EVENT_BUS.register(EnchantSurvival.class);
        NeoForge.EVENT_BUS.register(BackpackTicker.class);
        NeoForge.EVENT_BUS.register(DuelRules.class);
        NeoForge.EVENT_BUS.register(DamageReport.class);
        NeoForge.EVENT_BUS.register(DecorBlocks.class);
        NeoForge.EVENT_BUS.register(Arenas.class);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Arenas.clear());
        NeoForge.EVENT_BUS.register(KingdomEvents.class);
        NeoForge.EVENT_BUS.register(PlayerBlocks.class);
        NeoForge.EVENT_BUS.register(QuestScenes.class);
        NeoForge.EVENT_BUS.register(Challenge.class);
        NeoForge.EVENT_BUS.register(Reputation.class);
        NeoForge.EVENT_BUS.register(Locks.class);
        NeoForge.EVENT_BUS.register(Adventures.class);
        NeoForge.EVENT_BUS.register(RoyalScenes.class);
        NeoForge.EVENT_BUS.register(Watch.class);
        NeoForge.EVENT_BUS.register(GateScenes.class);
        NeoForge.EVENT_BUS.register(Travel.class);
        NeoForge.EVENT_BUS.register(HouseTour.class);
        NeoForge.EVENT_BUS.register(QuestDungeons.class);
        NeoForge.EVENT_BUS.register(Escape.class);
        NeoForge.EVENT_BUS.register(LastBattle.class);
        NeoForge.EVENT_BUS.register(AtlasService.class);
        NeoForge.EVENT_BUS.register(Angling.class);
        NeoForge.EVENT_BUS.register(Stables.class);
        NeoForge.EVENT_BUS.register(MountSpawner.class);
        NeoForge.EVENT_BUS.register(Parties.class);
        NeoForge.EVENT_BUS.addListener(MineslaCommands::register);
        NeoForge.EVENT_BUS.addListener(PartyCommands::register);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
