package dev.minesla.rpg.kingdom.adventure;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/**
 * Alguém que atravessa o mundo sem existir como criatura: só onde está, o que está fazendo e para onde vai. É tudo o que se salva.
 * Longe dos jogadores, {@link #walk} é a única coisa que o move.
 */
public final class Journeyer {
    /** O que está fazendo. A ordem de um dia comum: vai, enfrenta o que aparece, faz, comemora, volta e às vezes só passeia. */
    public enum Task {
        /** A caminho do objetivo. */
        HEADING,
        /** Alguma coisa apareceu no caminho. */
        OBSTACLE,
        /** Fazendo o objetivo. */
        WORKING,
        /** Terminou agora. */
        DONE,
        /** Voltando para a guilda mais próxima. */
        RETURNING,
        /** Na guilda, entre uma missão e outra. */
        RESTING,
        /** Andando só porque quer. */
        EXPLORING,
        /** Atrás do mesmo alvo que um jogador. */
        HUNTING,
        /** Se recuperando em uma taverna. */
        INJURED,
        /** Acompanhando um jogador. */
        HIRED,
        /** Escondido, no caso dos procurados. */
        HIDING,
        /** Preso. */
        JAILED;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Se está andando para {@link Journeyer#goalX}. */
        boolean isMoving() {
            return this == HEADING || this == RETURNING || this == EXPLORING || this == HUNTING;
        }

        /** Se pode ser visto no mundo. */
        boolean isOutside() {
            return this != JAILED;
        }
    }

    /** Blocos por tick a pé, com as paradas de uma viagem longa. */
    static final double PACE = 0.2;
    /** Ticks de cada trecho da conta. */
    private static final int STRIDE = 100;

    double x;
    double z;
    Task task = Task.RESTING;
    /** Para onde voltar a ir depois de um obstáculo. */
    Task next = Task.RESTING;
    int goalX;
    int goalZ;
    /** Nome do lugar do objetivo. */
    String goal = "";
    /** Ticks que faltam na tarefa atual. Em uma viagem, a paciência para dar voltas: depois dela, atravessa de barco. */
    int left;
    /** A missão disputada com um jogador. */
    String quarry = "";
    /** Fração da vida que sobrou da última luta, para um procurado que fugiu. */
    float health = 1;
    /** Lado por onde está contornando o mar: 1, -1 ou 0. */
    private int around;

    public Task task() {
        return task;
    }

    public double x() {
        return x;
    }

    public double z() {
        return z;
    }

    public void go(Task task, Realm.Place place) {
        this.task = task;
        goalX = place.x();
        goalZ = place.z();
        goal = place.name();
        around = 0;
        left = patience();
    }

    /** Entra na disputa por uma missão. */
    public void chase(String quarry, Realm.Place place) {
        this.quarry = quarry;
        go(Task.HUNTING, place);
    }

    private int patience() {
        return (int) (distance() / PACE * 2.5) + 2000;
    }

    /** Volta ao que fazia antes do obstáculo. */
    void resume() {
        task = next;
        left = patience();
    }

    public void stay(Task task, int ticks) {
        this.task = task;
        left = ticks;
    }

    public double distance() {
        return Math.hypot(goalX - x, goalZ - z);
    }

    /** Dá um passo de até {@code ticks} na direção do objetivo e devolve quantos usou. */
    int walk(int ticks, Realm realm) {
        int used = Math.min(ticks, STRIDE);
        double away = distance();
        double reach = used * PACE;
        if (away <= reach) {
            x = goalX;
            z = goalZ;
            return Math.max(1, Mth.ceil(away / PACE));
        }
        left -= used;
        double[] step = heading(realm, reach);
        x += step[0];
        z += step[1];
        return used;
    }

    /** A direção de um trecho, desviando do mar sempre pelo mesmo lado até a frente ficar livre. */
    double[] heading(Realm realm, double reach) {
        double angle = Math.atan2(goalZ - z, goalX - x);
        if (distance() < 48 || left < 0 || !realm.isSea(x + Math.cos(angle) * 48, z + Math.sin(angle) * 48)) {
            around = 0;
            return new double[] {Math.cos(angle) * reach, Math.sin(angle) * reach};
        }
        for (int i = 1; i <= 6; i++) {
            for (int side : around == 0 ? new int[] {1, -1} : new int[] {around}) {
                double turned = angle + side * i * Math.toRadians(25);
                if (!realm.isSea(x + Math.cos(turned) * 48, z + Math.sin(turned) * 48)) {
                    around = side;
                    return new double[] {Math.cos(turned) * reach, Math.sin(turned) * reach};
                }
            }
        }
        // Cercado de água por todos os lados: vai de barco, em linha reta.
        return new double[] {Math.cos(angle) * reach, Math.sin(angle) * reach};
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", x);
        tag.putDouble("z", z);
        tag.putString("task", task.id());
        tag.putString("next", next.id());
        tag.putInt("goal_x", goalX);
        tag.putInt("goal_z", goalZ);
        tag.putString("goal", goal);
        tag.putInt("left", left);
        tag.putString("quarry", quarry);
        tag.putFloat("health", health);
        return tag;
    }

    static Journeyer load(CompoundTag tag) {
        Journeyer someone = new Journeyer();
        someone.x = tag.getDouble("x");
        someone.z = tag.getDouble("z");
        someone.task = task(tag.getString("task"));
        someone.next = task(tag.getString("next"));
        someone.goalX = tag.getInt("goal_x");
        someone.goalZ = tag.getInt("goal_z");
        someone.goal = tag.getString("goal");
        someone.left = tag.getInt("left");
        someone.quarry = tag.getString("quarry");
        someone.health = tag.getFloat("health");
        return someone;
    }

    private static Task task(String id) {
        for (Task each : Task.values()) {
            if (each.id().equals(id.toLowerCase(Locale.ROOT))) {
                return each;
            }
        }
        return Task.RESTING;
    }
}
