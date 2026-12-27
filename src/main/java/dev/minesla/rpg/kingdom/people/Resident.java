package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.world.Hash;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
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
 * @param routines as três rotinas, ou nenhuma para quem tem lugar fixo
 */
public record Resident(Site site, int id, Job job, int look, String name, BlockPos home, BlockPos work, Direction facing, ShopKind shop,
        int stop, List<List<Errand>> routines) {
    private static final int DAY = 24000;
    /** Blocos por tick de quem anda sem pressa. */
    private static final double PACE = 0.16;
    /** Quando a guarda da noite rende a do dia. */
    private static final int DUSK = 12000;

    public String key() {
        return site.key() + ":" + id;
    }

    Resident with(List<List<Errand>> days) {
        return new Resident(site, id, job, look, name, home, work, facing, shop, stop, days);
    }

    /** O começo do dia de cada um: ao amanhecer ou, para metade da guarda, ao anoitecer. */
    private long shift() {
        return job == Job.GUARD && id % 2 == 0 ? DUSK : 0;
    }

    private long clock(long time) {
        return Math.floorMod(time - shift(), (long) DAY);
    }

    /** A rotina de hoje, sorteada a cada dia. */
    public List<Errand> routine(long time) {
        long day = Math.floorDiv(time - shift(), (long) DAY);
        return routines.get((int) (Hash.unit(site.seed() + 13, id, day) * routines.size()));
    }

    private static int current(List<Errand> day, long clock) {
        int at = day.size() - 1;
        while (at >= 0 && day.get(at).from() > clock) {
            at--;
        }
        return at;
    }

    /** O que ele está fazendo, ou indo fazer; {@code null} em casa e para quem não tem rotina. */
    public Errand errand(long time) {
        if (routines.isEmpty()) {
            return null;
        }
        List<Errand> day = routine(time);
        int at = current(day, clock(time));
        return at < 0 || day.get(at).doing() == Errand.Doing.HOME ? null : day.get(at);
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
        Errand errand = errand(time);
        return errand == null ? null : errand.at();
    }

    /** Onde ele está agora, no meio do caminho entre o último destino e o próximo; {@code null} dentro de casa. */
    public BlockPos where(long time) {
        if (routines.isEmpty()) {
            return goal(time);
        }
        List<Errand> day = routine(time);
        long clock = clock(time);
        int now = current(day, clock);
        if (now < 0) {
            return null;
        }
        Errand errand = day.get(now);
        BlockPos from = now == 0 ? home : day.get(now - 1).at();
        double distance = Math.sqrt(from.distSqr(errand.at()));
        double walked = distance < 1 ? 1 : Math.min(1, (clock - errand.from()) * PACE / distance);
        if (walked >= 1) {
            return errand.doing() == Errand.Doing.HOME ? null : errand.at();
        }
        double x = Mth.lerp(walked, from.getX(), errand.at().getX());
        double z = Mth.lerp(walked, from.getZ(), errand.at().getZ());
        CityPlan plan = CityPlan.of(site);
        BlockPos here = plan.standing(Mth.floor(x), Mth.floor(z));
        return here == null ? plan.streetAt(x, z) : here;
    }
}
