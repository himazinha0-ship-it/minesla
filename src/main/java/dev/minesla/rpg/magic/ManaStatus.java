package dev.minesla.rpg.magic;

import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.gear.SetPower;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModAttributes;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/** Mana e recarga das magias. Como a energia, é calculada a partir do último gasto. */
public record ManaStatus(float mana, long spentAt, Map<Spell, Long> readyAt) {
    private static final int REGEN_DELAY = 10;
    /** Do zero ao máximo em 30 segundos, sem bônus de regeneração. */
    private static final double REGEN_PER_TICK = 1.0 / 600.0;

    public static final ManaStatus FULL = new ManaStatus(Float.MAX_VALUE, 0L, Map.of());

    public static final StreamCodec<ByteBuf, ManaStatus> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ManaStatus::mana,
            ByteBufCodecs.VAR_LONG, ManaStatus::spentAt,
            ByteBufCodecs.map(size -> new EnumMap<>(Spell.class), Spell.STREAM_CODEC, ByteBufCodecs.VAR_LONG),
            ManaStatus::readyAt,
            ManaStatus::new);

    public ManaStatus {
        readyAt = Map.copyOf(readyAt);
    }

    public static float max(Player player) {
        return (float) player.getAttributeValue(ModAttributes.MAX_MANA);
    }

    public static float current(Player player) {
        ManaStatus status = player.getData(ModAttachments.MANA);
        float max = max(player);
        long resting = Math.max(0, player.level().getGameTime() - status.spentAt - REGEN_DELAY);
        double regen = max * REGEN_PER_TICK * player.getAttributeValue(ModAttributes.MANA_REGEN);
        return (float) Math.min(max, status.mana + resting * regen);
    }

    public static int cooldown(Player player, Spell spell) {
        long ready = player.getData(ModAttachments.MANA).readyAt.getOrDefault(spell, 0L);
        return (int) Math.clamp(ready - player.level().getGameTime(), 0L, spell.cooldown());
    }

    /** Tira mana sem conjurar nada; as recargas continuam como estão. */
    public static void drain(Player player, float amount) {
        player.setData(ModAttachments.MANA, new ManaStatus(Math.max(0, current(player) - amount), player.level().getGameTime(),
                player.getData(ModAttachments.MANA).readyAt));
    }

    /** Devolve mana sem reiniciar a espera da regeneração. */
    public static void restore(Player player, float amount) {
        ManaStatus status = player.getData(ModAttachments.MANA);
        player.setData(ModAttachments.MANA, new ManaStatus(Math.min(max(player), status.mana + amount), status.spentAt, status.readyAt));
    }

    /** O que a magia gasta de verdade, com o buff da armadura e a Economia do cajado. */
    public static float cost(Player player, Spell spell) {
        return spell.cost() * (1 - SetPower.strength(player, SetPower.Kind.THRIFT))
                * (1 - Enchant.THRIFT.share(Enchant.THRIFT.level(StaffItem.held(player))));
    }

    /** A recarga completa da magia, com o buff da armadura e a Conjuração Rápida do cajado. */
    public static int fullCooldown(Player player, Spell spell) {
        return Math.round(spell.cooldown() * (1 - SetPower.strength(player, SetPower.Kind.HASTE))
                * (1 - Enchant.QUICK_CAST.share(Enchant.QUICK_CAST.level(StaffItem.held(player)))));
    }

    static void spend(Player player, Spell spell) {
        long now = player.level().getGameTime();
        Map<Spell, Long> ready = new EnumMap<>(Spell.class);
        player.getData(ModAttachments.MANA).readyAt.forEach((other, tick) -> {
            if (tick > now) {
                ready.put(other, tick);
            }
        });
        ready.put(spell, now + fullCooldown(player, spell));
        player.setData(ModAttachments.MANA, new ManaStatus(Math.max(0, current(player) - cost(player, spell)), now, ready));
    }
}
