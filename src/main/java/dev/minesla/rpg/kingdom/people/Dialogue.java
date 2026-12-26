package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.network.DialoguePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Monta uma conversa com respostas. */
public final class Dialogue {
    private final Entity speaker;
    private final Component role;
    private final Component text;
    private final List<DialoguePayload.Choice> choices = new ArrayList<>();

    public Dialogue(Entity speaker, Component role, Component text) {
        this.speaker = speaker;
        this.role = role;
        this.text = text;
    }

    public Dialogue choice(String action, String detail, Component label) {
        return choice(action, detail, label, true);
    }

    public Dialogue choice(String action, String detail, Component label, boolean enabled) {
        choices.add(new DialoguePayload.Choice(action, detail, label, enabled));
        return this;
    }

    public void open(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new DialoguePayload(speaker.getId(), speaker.getDisplayName(), role, text, choices));
    }
}
