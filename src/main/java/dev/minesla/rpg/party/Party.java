package dev.minesla.rpg.party;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Um grupo de amigos. Continua existindo com gente fora do jogo; só {@link Parties} muda. */
public final class Party {
    public static final int MAX_MEMBERS = 6;

    /** Na ordem de entrada, com o último nome conhecido, para mostrar quem está fora do jogo. */
    final Map<UUID, String> members = new LinkedHashMap<>();
    UUID leader;
    boolean friendlyFire;

    Party(UUID leader, String name) {
        this.leader = leader;
        members.put(leader, name);
    }

    static Party load(CompoundTag tag) {
        ListTag list = tag.getList("Members", Tag.TAG_COMPOUND);
        Party party = new Party(tag.getUUID("Leader"), "?");
        party.members.clear();
        list.forEach(each -> party.members.put(((CompoundTag) each).getUUID("Id"), ((CompoundTag) each).getString("Name")));
        party.friendlyFire = tag.getBoolean("FriendlyFire");
        return party;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Leader", leader);
        tag.putBoolean("FriendlyFire", friendlyFire);
        ListTag list = new ListTag();
        members.forEach((id, name) -> {
            CompoundTag each = new CompoundTag();
            each.putUUID("Id", id);
            each.putString("Name", name);
            list.add(each);
        });
        tag.put("Members", list);
        return tag;
    }

    public List<UUID> members() {
        return List.copyOf(members.keySet());
    }

    public UUID leader() {
        return leader;
    }

    public boolean friendlyFire() {
        return friendlyFire;
    }
}
