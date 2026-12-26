package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.world.Hash;
import dev.minesla.rpg.kingdom.world.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * Um morador. Existe só como dados: {@link #where} diz, para qualquer hora, onde ele está, sem que ninguém precise acompanhar o
 * caminho. Vira uma criatura no mundo apenas perto de um jogador, no lugar que esta conta der.
 *
 * @param home ponto de rua em frente à casa
 * @param work onde trabalha; o lugar exato, para quem tem lugar fixo
 * @param shop a loja, ou {@code null}
 * @param stop a parada de carruagem, ou -1
 */
public record Resident(Site site, int id, Job job, int look, String name, BlockPos home, BlockPos work, Direction facing, ShopKind shop,
        int stop) {
    private static final int DAY = 24000;
    /** Blocos por tick de quem anda sem pressa. */
    private static final double PACE = 0.16;
    private static final int ERRAND = 900;

    public String key() {
        return site.key() + ":" + id;
    }

    private int step() {
        return job == Job.GUARD ? 1500 : ERRAND;
    }

    /** Há quanto tempo ele decidiu para onde ir. Cada um decide em um momento diferente, e só então olha as horas. */
    private long since(long time) {
        return Math.floorMod(time + (long) (Hash.unit(site.seed(), id, 5) * step()), (long) step());
    }

    /** O lugar para onde ele quer ir naquela hora, ou {@code null} se é para estar em casa. */
    public BlockPos goal(long time) {
        long clock = Math.floorMod(time, (long) DAY);
        if (job != Job.SHOPKEEPER && job.isFixed() || job == Job.SENTINEL) {
            return work;
        }
        if (job == Job.PATRON) {
            // Um terço do dia sentado, cada um no seu horário, com mais gente à noitinha.
            return Math.floorMod(clock - 5000 - (long) (Hash.unit(site.seed(), id, 7) * 5000), (long) DAY) < 8000 ? work : null;
        }
        if (job == Job.SHOPKEEPER) {
            return clock > 500 && clock < 15000 ? work : null;
        }
        long decided = time - since(time);
        long mine = Math.floorMod(decided, (long) DAY);
        if (job == Job.GUARD) {
            // Metade da guarda de dia e metade de noite, em voltas de quatro pontos.
            boolean night = mine >= 12500 && mine < 23500;
            return night == (id % 2 == 0) ? around(work, 38, decided) : null;
        }
        if (mine < 500 || mine > 15500) {
            return null;
        }
        boolean rest = mine > 6000 && mine < 8000 || mine > 12000;
        BlockPos center = !rest || Hash.unit(site.seed() + 9, id, decided / DAY) < 0.6 ? work : home;
        return around(center, rest ? 30 : 22, decided);
    }

    private BlockPos around(BlockPos center, int spread, long turn) {
        double x = center.getX() + (Hash.unit(site.seed() + 3, id, turn) - 0.5) * 2 * spread;
        double z = center.getZ() + (Hash.unit(site.seed() + 4, id, turn) - 0.5) * 2 * spread;
        return CityPlan.of(site).streetAt(x, z);
    }

    /** Onde ele está agora, no meio do caminho entre o último destino e o próximo; {@code null} dentro de casa. */
    public BlockPos where(long time) {
        BlockPos goal = goal(time);
        if (job.staysPut()) {
            return goal;
        }
        long since = since(time);
        BlockPos before = goal(time - since - 1);
        if (before == null && goal == null) {
            return null;
        }
        BlockPos from = before == null ? home : before;
        BlockPos to = goal == null ? home : goal;
        double distance = Math.sqrt(from.distSqr(to));
        double walked = distance < 1 ? 1 : Math.min(1, since * PACE / distance);
        if (goal == null && walked >= 1) {
            return null;
        }
        if (walked >= 1) {
            return to;
        }
        return CityPlan.of(site).streetAt(Mth.lerp(walked, from.getX(), to.getX()), Mth.lerp(walked, from.getZ(), to.getZ()));
    }
}
