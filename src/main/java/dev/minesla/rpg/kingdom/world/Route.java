package dev.minesla.rpg.kingdom.world;

import net.minecraft.world.phys.Vec2;

/**
 * O caminho das caravanas entre duas capitais vizinhas: a estrada do primeiro país, o forte da fronteira e a estrada do segundo. É medido
 * em blocos desde a saída da primeira capital.
 */
public final class Route {
    /** As caravanas começam e terminam fora da faixa em que o terreno foi alisado em volta da muralha. */
    private static final int OUTSIDE = Site.MARGIN + 8;

    private static final double CURVE = 12;
    private static final double STRAIGHT = Outpost.DOORSTEP - CURVE;
    private static final double INSIDE = 2 * STRAIGHT + CURVE * Math.PI / 2;

    private final Outpost post;
    private final Road first;
    private final Road second;
    private final double firstStart;
    private final double secondStart;

    Route(Outpost post, Site from, Road first, Site to, Road second) {
        this.post = post;
        this.first = first;
        this.second = second;
        firstStart = start(from, first);
        secondStart = start(to, second);
    }

    private static double start(Site site, Road road) {
        double along = 0;
        while (along < road.length() && inside(site, road.at(along))) {
            along += 4;
        }
        return along;
    }

    private static boolean inside(Site site, Vec2 at) {
        return site.distance((int) at.x, (int) at.y) < OUTSIDE;
    }

    public Outpost post() {
        return post;
    }

    /** Quanto da estrada fica em cada país. */
    private double firstLength() {
        return first.length() - firstStart;
    }

    public double length() {
        return firstLength() + INSIDE + second.length() - secondStart;
    }

    /** Onde o caminho passa pelo meio do forte. */
    public double middle() {
        return firstLength() + INSIDE / 2;
    }

    /** Se aquele ponto do caminho fica dentro do forte, de um portão ao outro. */
    public boolean isInside(double along) {
        return along > firstLength() && along < firstLength() + INSIDE;
    }

    /** O ponto a {@code along} blocos da saída da primeira capital. */
    public Vec2 at(double along) {
        double left = along - firstLength();
        if (left <= 0) {
            return first.at(firstStart + Math.max(0, along));
        }
        if (left >= INSIDE) {
            return second.at(second.length() - (left - INSIDE));
        }
        // No desenho: do portão do norte, uma curva em volta do mastro e o portão do leste.
        double a;
        double b;
        double turn = (left - STRAIGHT) / CURVE;
        if (turn <= 0) {
            a = 0;
            b = -Outpost.DOORSTEP + left;
        } else if (turn >= Math.PI / 2) {
            a = Outpost.DOORSTEP - (INSIDE - left);
            b = 0;
        } else {
            a = CURVE - CURVE * Math.cos(turn);
            b = -CURVE + CURVE * Math.sin(turn);
        }
        return switch (post.index()) {
            case 0 -> spot(a, b);
            case 1 -> spot(-b, a);
            case 2 -> spot(-a, -b);
            default -> spot(b, -a);
        };
    }

    private Vec2 spot(double a, double b) {
        return new Vec2((float) (post.x() + a + 0.5), (float) (post.z() + b + 0.5));
    }
}
