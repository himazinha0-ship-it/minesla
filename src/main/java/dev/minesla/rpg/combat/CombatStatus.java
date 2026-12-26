package dev.minesla.rpg.combat;

import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModAttributes;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * Energia e recarga das habilidades. A energia é calculada a partir do último gasto, então o valor só
 * precisa ser enviado ao cliente quando muda, e não a cada tick de regeneração.
 *
 * @param energy    energia logo após o último gasto
 * @param spentAt   tick do mundo em que esse gasto aconteceu
 * @param readyAt   tick do mundo em que cada habilidade pode ser usada de novo
 */
public record CombatStatus(float energy, long spentAt, Map<WeaponSkill, Long> readyAt) {
    /** Ticks sem regenerar depois de gastar. */
    private static final int REGEN_DELAY = 20;
    /** Fração da energia máxima recuperada por tick: do zero ao máximo em 6 segundos. */
    private static final float REGEN_PER_TICK = 1.0F / 120.0F;

    public static final CombatStatus FULL = new CombatStatus(Float.MAX_VALUE, 0L, Map.of());

    public static final StreamCodec<ByteBuf, CombatStatus> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, CombatStatus::energy,
            ByteBufCodecs.VAR_LONG, CombatStatus::spentAt,
            ByteBufCodecs.map(size -> new EnumMap<>(WeaponSkill.class), WeaponSkill.STREAM_CODEC, ByteBufCodecs.VAR_LONG),
            CombatStatus::readyAt,
            CombatStatus::new);

    public CombatStatus {
        readyAt = Map.copyOf(readyAt);
    }

    public static CombatStatus get(Player player) {
        return player.getData(ModAttachments.COMBAT_STATUS);
    }

    public static float maxEnergy(Player player) {
        return (float) player.getAttributeValue(ModAttributes.MAX_ENERGY);
    }

    public static float energy(Player player) {
        CombatStatus status = get(player);
        float max = maxEnergy(player);
        long resting = Math.max(0, player.level().getGameTime() - status.spentAt - REGEN_DELAY);
        return Math.min(max, status.energy + resting * max * REGEN_PER_TICK);
    }

    /** Ticks que faltam para a habilidade poder ser usada. */
    public static int cooldown(Player player, WeaponSkill skill) {
        long ready = get(player).readyAt.getOrDefault(skill, 0L);
        return (int) Math.clamp(ready - player.level().getGameTime(), 0L, skill.cooldown());
    }

    static void spend(Player player, float amount) {
        set(player, new CombatStatus(Math.max(0, energy(player) - amount), player.level().getGameTime(),
                get(player).readyAt));
    }

    /** Devolve energia sem reiniciar a espera da regeneração. */
    public static void refund(Player player, float amount) {
        CombatStatus status = get(player);
        set(player, new CombatStatus(Math.min(maxEnergy(player), status.energy + amount), status.spentAt, status.readyAt));
    }

    /** A recarga completa da habilidade, com a Maestria da arma na mão. */
    public static int fullCooldown(Player player, WeaponSkill skill) {
        return Math.round(skill.cooldown() * (1 - Enchant.MASTERY.share(Enchant.MASTERY.level(player.getMainHandItem()))));
    }

    static void startCooldown(Player player, WeaponSkill skill) {
        CombatStatus status = get(player);
        Map<WeaponSkill, Long> ready = new EnumMap<>(WeaponSkill.class);
        ready.putAll(status.readyAt);
        ready.put(skill, player.level().getGameTime() + fullCooldown(player, skill));
        set(player, new CombatStatus(status.energy, status.spentAt, ready));
    }

    private static void set(Player player, CombatStatus status) {
        player.setData(ModAttachments.COMBAT_STATUS, status);
    }
}
