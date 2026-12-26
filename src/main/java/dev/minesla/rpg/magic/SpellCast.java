package dev.minesla.rpg.magic;

import dev.minesla.rpg.combat.skill.SkillCast;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Uma magia sendo conjurada. */
public final class SpellCast extends SkillCast {
    final Spell spell;
    /** Poder total: atributo Magia, armadura e cajado. Multiplica o dano. */
    final float power;
    /** Quanto a Amplitude aumenta a área; 1 é o normal. */
    final float area;
    /** Alvos já atingidos, para as magias que atravessam. */
    final Set<LivingEntity> hit = new HashSet<>();
    Vec3 direction = Vec3.ZERO;

    SpellCast(Spell spell, float power, float area) {
        this.spell = spell;
        this.power = power;
        this.area = area;
    }

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        return spell.effect().tick(player, this, age);
    }
}
