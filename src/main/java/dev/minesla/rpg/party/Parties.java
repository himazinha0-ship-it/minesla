package dev.minesla.rpg.party;

import dev.minesla.rpg.network.PartyPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Todos os grupos do mundo e as regras deles: convites, líder, quem está perto e o dano entre amigos. Missões em {@link SharedQuests}. */
public final class Parties extends SavedData {
    /** Até onde o que um faz vale para os outros: XP e missões. Cabe a sala de um boss e um acampamento inteiro. */
    public static final double REACH = 96;
    /** Quanto dura um convite, em ticks. */
    static final int INVITE_TICKS = 2400;
    private static final int SEND_TICKS = 5;
    private static final Factory<Parties> FACTORY = new Factory<>(Parties::new, Parties::load);

    private final List<Party> all = new ArrayList<>();
    private final Map<UUID, Party> byMember = new HashMap<>();

    /** Quem foi convidado, por quem e até quando. Convites não são salvos. */
    private static final Map<UUID, Map<UUID, Integer>> INVITES = new HashMap<>();
    private static final Map<UUID, PartyPayload> SENT = new HashMap<>();

    public static Parties of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_parties");
    }

    private static Parties load(CompoundTag tag, HolderLookup.Provider registries) {
        Parties data = new Parties();
        for (Tag each : tag.getList("Parties", Tag.TAG_COMPOUND)) {
            Party party = Party.load((CompoundTag) each);
            data.all.add(party);
            party.members.keySet().forEach(id -> data.byMember.put(id, party));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        all.forEach(party -> list.add(party.save()));
        tag.put("Parties", list);
        return tag;
    }

    // Consultas

    public static @Nullable Party get(ServerPlayer player) {
        return of(player.server).byMember.get(player.getUUID());
    }

    public static boolean areMates(MinecraftServer server, UUID one, UUID other) {
        Party party = of(server).byMember.get(one);
        return party != null && !one.equals(other) && party.members.containsKey(other);
    }

    /** Os amigos do grupo que estão no jogo, em qualquer lugar. Nunca inclui o próprio jogador. */
    public static List<ServerPlayer> mates(MinecraftServer server, UUID player) {
        Party party = of(server).byMember.get(player);
        List<ServerPlayer> found = new ArrayList<>();
        if (party != null) {
            for (UUID id : party.members.keySet()) {
                ServerPlayer mate = id.equals(player) ? null : server.getPlayerList().getPlayer(id);
                if (mate != null) {
                    found.add(mate);
                }
            }
        }
        return found;
    }

    /** Os amigos perto o bastante para dividir XP e missões. Quem acabou de cair na luta ainda conta. */
    public static List<ServerPlayer> near(ServerPlayer player) {
        return mates(player.server, player.getUUID()).stream()
                .filter(mate -> mate.level() == player.level() && !mate.isSpectator() && mate.distanceToSqr(player) <= REACH * REACH).toList();
    }

    /** Se o grupo protege este alvo dos golpes do jogador: um amigo, ou o animal dele. */
    public static boolean spares(ServerPlayer attacker, Entity target) {
        UUID other = target instanceof ServerPlayer mate ? mate.getUUID() : target instanceof OwnableEntity pet ? pet.getOwnerUUID() : null;
        if (other == null) {
            return false;
        }
        Party party = get(attacker);
        return party != null && !party.friendlyFire && !other.equals(attacker.getUUID()) && party.members.containsKey(other);
    }

    // Convites

    public static void invite(ServerPlayer from, @Nullable ServerPlayer to) {
        if (to == null || to == from) {
            return;
        }
        Party party = get(from);
        if (areMates(from.server, from.getUUID(), to.getUUID())) {
            tell(from, "already", to.getDisplayName());
        } else if (get(to) != null) {
            tell(from, "busy", to.getDisplayName());
        } else if (party != null && party.members.size() >= Party.MAX_MEMBERS) {
            tell(from, "full", Party.MAX_MEMBERS);
        } else {
            int now = from.server.getTickCount();
            Integer before = INVITES.computeIfAbsent(to.getUUID(), key -> new LinkedHashMap<>()).put(from.getUUID(), now + INVITE_TICKS);
            tell(from, "invited", to.getDisplayName());
            if (before == null || before < now) {
                to.sendSystemMessage(text("invite", from.getDisplayName()).withStyle(ChatFormatting.AQUA).append(" ")
                        .append(button("yes", "aceitar " + from.getGameProfile().getName(), ChatFormatting.GREEN)).append(" ")
                        .append(button("no", "recusar " + from.getGameProfile().getName(), ChatFormatting.RED)));
                to.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1, 1.2F);
            }
        }
    }

    /** Quem convidou o jogador e ainda está no jogo. */
    static List<ServerPlayer> invites(ServerPlayer player) {
        Map<UUID, Integer> mine = INVITES.getOrDefault(player.getUUID(), Map.of());
        return mine.entrySet().stream().filter(each -> each.getValue() >= player.server.getTickCount())
                .map(each -> player.server.getPlayerList().getPlayer(each.getKey())).filter(Objects::nonNull).toList();
    }

    public static void accept(ServerPlayer player, UUID from) {
        ServerPlayer host = invites(player).stream().filter(each -> each.getUUID().equals(from)).findFirst().orElse(null);
        if (host == null) {
            tell(player, "no_invite");
            return;
        }
        if (get(player) != null) {
            tell(player, "leave_first");
            return;
        }
        Parties data = of(player.server);
        Party party = get(host);
        if (party != null && party.members.size() >= Party.MAX_MEMBERS) {
            tell(player, "full", Party.MAX_MEMBERS);
            return;
        }
        if (party == null) {
            party = new Party(host.getUUID(), host.getGameProfile().getName());
            data.all.add(party);
            data.byMember.put(host.getUUID(), party);
        }
        party.members.put(player.getUUID(), player.getGameProfile().getName());
        data.byMember.put(player.getUUID(), party);
        data.setDirty();
        INVITES.remove(player.getUUID());
        // Quem entra em um grupo já não aceita o convite que tinha recebido antes.
        INVITES.remove(host.getUUID());
        announce(player.server, party, text("joined", player.getDisplayName()).withStyle(ChatFormatting.GREEN));
    }

    public static void refuse(ServerPlayer player, UUID from) {
        Map<UUID, Integer> mine = INVITES.get(player.getUUID());
        if (mine != null && mine.remove(from) != null && player.server.getPlayerList().getPlayer(from) instanceof ServerPlayer host) {
            tell(host, "refused", player.getDisplayName());
        }
    }

    // Sair e mandar

    public static void leave(ServerPlayer player) {
        Party party = get(player);
        if (party == null) {
            tell(player, "none", Component.keybind("key.minesla.party"));
            return;
        }
        of(player.server).remove(player.server, party, player.getUUID());
        tell(player, "you_left");
        announce(player.server, party, text("left", player.getDisplayName()).withStyle(ChatFormatting.YELLOW));
    }

    private void remove(MinecraftServer server, Party party, UUID member) {
        party.members.remove(member);
        byMember.remove(member);
        SharedQuests.forget(member);
        if (party.members.size() < 2) {
            party.members.keySet().forEach(last -> {
                byMember.remove(last);
                SharedQuests.forget(last);
                if (server.getPlayerList().getPlayer(last) instanceof ServerPlayer alone) {
                    alone.sendSystemMessage(text("over").withStyle(ChatFormatting.YELLOW));
                }
            });
            party.members.clear();
            all.remove(party);
        } else if (party.leader.equals(member)) {
            // O mais antigo que está no jogo; se não há ninguém, o mais antigo.
            party.leader = party.members.keySet().stream().filter(id -> server.getPlayerList().getPlayer(id) != null).findFirst()
                    .orElse(party.members.keySet().iterator().next());
            announce(server, party, text("new_leader", party.members.get(party.leader)).withStyle(ChatFormatting.GOLD));
        }
        setDirty();
    }

    private static @Nullable Party led(ServerPlayer player) {
        Party party = get(player);
        if (party == null || !party.leader.equals(player.getUUID())) {
            tell(player, party == null ? "none" : "only_leader", Component.keybind("key.minesla.party"));
            return null;
        }
        return party;
    }

    public static void kick(ServerPlayer leader, UUID member) {
        Party party = led(leader);
        if (party == null || member.equals(leader.getUUID()) || !party.members.containsKey(member)) {
            return;
        }
        String name = party.members.get(member);
        announce(leader.server, party, text("kicked", name).withStyle(ChatFormatting.YELLOW));
        of(leader.server).remove(leader.server, party, member);
    }

    public static void promote(ServerPlayer leader, UUID member) {
        Party party = led(leader);
        if (party != null && !member.equals(leader.getUUID()) && party.members.containsKey(member)) {
            party.leader = member;
            of(leader.server).setDirty();
            announce(leader.server, party, text("new_leader", party.members.get(member)).withStyle(ChatFormatting.GOLD));
        }
    }

    public static void toggleFriendlyFire(ServerPlayer leader) {
        Party party = led(leader);
        if (party != null) {
            party.friendlyFire = !party.friendlyFire;
            of(leader.server).setDirty();
            announce(leader.server, party, text(party.friendlyFire ? "fire_on" : "fire_off").withStyle(ChatFormatting.GOLD));
        }
    }

    // Avisos

    static MutableComponent text(String key, Object... values) {
        return Component.translatable("message.minesla.party." + key, values);
    }

    static void tell(ServerPlayer player, String key, Object... values) {
        player.sendSystemMessage(text(key, values).withStyle(ChatFormatting.GRAY));
    }

    private static void announce(MinecraftServer server, Party party, Component text) {
        for (UUID id : party.members()) {
            if (server.getPlayerList().getPlayer(id) instanceof ServerPlayer player) {
                player.sendSystemMessage(text);
            }
        }
    }

    static Component button(String key, String command, ChatFormatting color) {
        return text("button." + key).withStyle(style -> style.withColor(color)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + PartyCommands.NAME + " " + command)));
    }

    // O que cada um vê

    static PartyPayload view(ServerPlayer player) {
        Party party = get(player);
        List<PartyPayload.Member> members = new ArrayList<>();
        if (party != null) {
            party.members.forEach((id, name) -> {
                ServerPlayer mate = player.server.getPlayerList().getPlayer(id);
                members.add(mate == null ? PartyPayload.Member.away(id, name) : PartyPayload.Member.of(mate, SharedQuests.inCommon(player, mate)));
            });
        }
        return new PartyPayload(party == null ? player.getUUID() : party.leader, party != null && party.friendlyFire, members,
                invites(player).stream().map(from -> new PartyPayload.Invite(from.getUUID(), from.getGameProfile().getName())).toList(),
                SharedQuests.offers(player));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % SEND_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PartyPayload view = view(player);
            // Quem joga sozinho nunca recebe nada.
            if (!view.equals(SENT.getOrDefault(player.getUUID(), PartyPayload.alone(player.getUUID())))) {
                SENT.put(player.getUUID(), view);
                PacketDistributor.sendToPlayer(player, view);
            }
        }
    }

    // Eventos

    /** Antes de tudo: nem defesa, nem escudo, nem crítico gastam nada com um golpe que não vale. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && spares(attacker, event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SENT.remove(player.getUUID());
            Party party = get(player);
            String name = player.getGameProfile().getName();
            if (party != null && !name.equals(party.members.put(player.getUUID(), name))) {
                of(player.server).setDirty();
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SENT.remove(id);
        INVITES.remove(id);
        SharedQuests.forget(id);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        SENT.clear();
        INVITES.clear();
        SharedQuests.clear();
    }
}
