package dev.minesla.rpg.client.kingdom;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * O que os aventureiros, procurados e caçadores vestem por cima da skin. O corpo é sempre o do jogador; cada acessório é
 * um punhado de caixas presas à cabeça, ao tronco ou a um braço. A forma é uma só para todos e a cor é de cada um.
 */
final class Attire {
    /** Onde a caixa fica presa. A capa e a barra dela balançam com o passo. */
    enum Bone { HEAD, BODY, RIGHT_ARM, LEFT_ARM, CAPE, CAPE_END }

    /** O pedaço de {@code accessories.png} de cada material. */
    private enum Stuff {
        CLOTH(0, 0), METAL(64, 0), LEATHER(0, 64), FUR(64, 64), GLOW(64, 0);

        private final int u;
        private final int v;

        Stuff(int u, int v) {
            this.u = u;
            this.v = v;
        }
    }

    /** Qual das cores da peça pinta a caixa. */
    private enum Ink { MAIN, TRIM }

    record Box(ModelPart part, Bone bone, boolean isTrim, boolean glows) {}

    /** Uma peça vestida, já com as cores de quem a usa. */
    record Worn(Piece piece, int main, int trim) {}

    /** As peças. As medidas são em pixels, com y para baixo e a frente em -z, como nos modelos do jogo. */
    enum Piece {
        HOOD {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.MAIN).box(-5, -9.2, -4.8, 10, 1, 10).box(-5.2, -8.4, -4.8, 1, 9, 10).box(4.2, -8.4, -4.8, 1, 9, 10)
                        .box(-5, -8.4, 4.3, 10, 9, 1).box(-3, -8.6, 5, 6, 5, 2, 18, 0, 0).box(-4, 0, -3.4, 8, 1.4, 8);
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.TRIM).box(-5.4, -9.4, -5.5, 10.8, 1.4, 1).box(-5.4, -8, -5.5, 1.2, 8.4, 1).box(4.2, -8, -5.5, 1.2, 8.4, 1);
            }
        },
        WOLF_EARS {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.FUR, Ink.MAIN).box(-5, -12.6, -2.4, 3.2, 4, 2, 0, 0, -10).box(1.8, -12.6, -2.4, 3.2, 4, 2, 0, 0, 10).box(-4.2, -14, -2.2, 1.6, 2, 1.4, 0, 0, -10)
                        .box(2.6, -14, -2.2, 1.6, 2, 1.4, 0, 0, 10);
                b.of(Bone.HEAD, Stuff.FUR, Ink.TRIM).box(-4.1, -11.2, -2.7, 1.6, 2.4, 1, 0, 0, -10).box(2.5, -11.2, -2.7, 1.6, 2.4, 1, 0, 0, 10);
            }
        },
        CAPE {
            @Override
            void build(Builder b) {
                b.of(Bone.CAPE, Stuff.CLOTH, Ink.MAIN).box(-5, 0, 0, 10, 10, 1);
                b.of(Bone.CAPE_END, Stuff.CLOTH, Ink.MAIN).box(-5.5, 0, 0, 11, 8, 1);
                b.of(Bone.CAPE_END, Stuff.CLOTH, Ink.TRIM).box(-5.6, 8, -0.1, 11.2, 1.2, 1.2);
                b.of(Bone.BODY, Stuff.CLOTH, Ink.MAIN).box(-4.8, -0.7, -2.7, 9.6, 1.8, 5.8);
                b.of(Bone.BODY, Stuff.METAL, Ink.TRIM).box(-1, -0.4, -3.3, 2, 2, 1);
            }
        },
        HALF_CAPE {
            @Override
            void build(Builder b) {
                b.of(Bone.LEFT_ARM, Stuff.CLOTH, Ink.MAIN).box(-1.8, -2.8, -3, 5.6, 1.6, 6).box(2.6, -1.4, -3, 1.1, 8, 6, 0, 0, -6).box(-1.4, -1.4, 2.1, 4.8, 8.6, 1, 6, 0, 0);
                b.of(Bone.LEFT_ARM, Stuff.CLOTH, Ink.TRIM).box(2.55, 6.4, -3.1, 1.2, 1, 6.2, 0, 0, -6).box(-1.5, 7.1, 2, 5, 1, 1.2, 6, 0, 0);
                b.of(Bone.BODY, Stuff.METAL, Ink.TRIM).box(1.4, 0.4, -3, 2, 2, 1);
            }
        },
        WIZARD_HAT {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.MAIN).box(-7, -8.6, -7, 14, 1, 14).box(-4.7, -11.6, -4.7, 9.4, 3, 9.4).box(-3.4, -14.4, -2.8, 6.6, 3.2, 6.6, -8, 0, 0)
                        .box(-2, -17, -0.8, 4, 3.4, 4, -18, 0, 0).box(-1, -18.6, 2, 2, 3, 2, -40, 0, 0);
                b.of(Bone.HEAD, Stuff.LEATHER, Ink.TRIM).box(-4.95, -9.9, -4.95, 9.9, 1.4, 9.9);
                b.of(Bone.HEAD, Stuff.METAL, Ink.TRIM).box(-1.2, -10.4, -5.5, 2.4, 2.4, 1);
            }
        },
        WIDE_HAT {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.LEATHER, Ink.MAIN).box(-7.5, -8, -7, 15, 0.9, 14).box(-4.6, -11.6, -4.6, 9.2, 3.8, 9.2);
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.TRIM).box(-4.8, -9.2, -4.8, 9.6, 1.3, 9.6);
            }
        },
        FEATHER {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.FUR, Ink.MAIN).box(4.6, -14.4, -1, 1, 6, 2, -24, 0, 10).box(4.8, -16.4, 1, 0.8, 4, 2, -48, 0, 10);
                b.of(Bone.HEAD, Stuff.METAL, Ink.TRIM).box(4.5, -9.6, -1.4, 1, 2, 2);
            }
        },
        TURBAN {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.MAIN).box(-5, -8.8, -5, 10, 2.6, 10, 5, 0, 4).box(-5.3, -10.4, -5, 10.6, 2.4, 10.4, 0, 0, -5).box(-3.6, -11.8, -3.4, 7.2, 2, 7.4)
                        .box(-1.8, -7, 4.9, 3.6, 8, 1, 8, 0, 0);
                b.of(Bone.HEAD, Stuff.GLOW, Ink.TRIM).box(-1.1, -10.2, -6, 2.2, 2.6, 1);
            }
        },
        HORNED_HELMET {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.METAL, Ink.MAIN).box(-4.9, -9.2, -4.9, 9.8, 4.6, 9.8).box(-0.8, -5, -5.4, 1.6, 4, 1).box(-5, -5, 0, 1, 4, 5).box(4, -5, 0, 1, 4, 5);
                b.of(Bone.HEAD, Stuff.FUR, Ink.TRIM).box(-5.1, -5.6, -5.1, 10.2, 1.2, 10.2).box(-8.4, -9.2, -1.4, 3.8, 2.8, 2.8).box(4.6, -9.2, -1.4, 3.8, 2.8, 2.8)
                        .box(-9, -13, -1.1, 2.2, 4.6, 2.2, 0, 0, -8).box(6.8, -13, -1.1, 2.2, 4.6, 2.2, 0, 0, 8).box(-8.6, -14.6, -0.7, 1.3, 2.2, 1.3, 0, 0, 14)
                        .box(7.3, -14.6, -0.7, 1.3, 2.2, 1.3, 0, 0, -14);
            }
        },
        VISOR_HELMET {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.METAL, Ink.MAIN).box(-4.9, -9.2, -4.9, 9.8, 4.8, 9.8).box(-5, -4.6, -4.9, 1, 5, 9.8).box(4, -4.6, -4.9, 1, 5, 9.8).box(-4, -4.6, 4, 8, 5, 1);
                b.of(Bone.HEAD, Stuff.METAL, Ink.TRIM).box(-5.1, -5.4, -5.3, 10.2, 1.2, 1).box(-0.8, -10.6, -5, 1.6, 1.6, 10);
            }
        },
        GOGGLES {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.LEATHER, Ink.MAIN).box(-4.8, -7.4, -4.8, 9.6, 1.4, 9.6);
                b.of(Bone.HEAD, Stuff.METAL, Ink.MAIN).box(-3.8, -8.2, -5.9, 3.2, 3, 1.4).box(0.6, -8.2, -5.9, 3.2, 3, 1.4);
                b.of(Bone.HEAD, Stuff.GLOW, Ink.TRIM).box(-3.1, -7.5, -6.2, 1.8, 1.6, 1).box(1.3, -7.5, -6.2, 1.8, 1.6, 1);
            }
        },
        BANDANA {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.MAIN).box(-4.7, -7.6, -4.7, 9.4, 1.8, 9.4).box(-1.2, -7.8, 4.6, 2.4, 2.2, 1.4).box(-2.2, -6.4, 5, 1.6, 6, 0.8, 14, 0, 8)
                        .box(0.6, -6.4, 5, 1.6, 5, 0.8, 20, 0, -8);
                b.of(Bone.HEAD, Stuff.METAL, Ink.TRIM).box(-1, -7.8, -5.2, 2, 2.2, 1).box(-5, -2.4, -0.6, 0.8, 2.4, 1).box(4.2, -2.4, -0.6, 0.8, 2.4, 1);
            }
        },
        MASK {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.MAIN).box(-4.7, -3.1, -4.9, 9.4, 3.4, 5.4).box(-3, 0, -4.6, 6, 1.4, 2);
                b.of(Bone.HEAD, Stuff.CLOTH, Ink.TRIM).box(-4.8, -3.4, -5, 9.6, 0.8, 5.6);
            }
        },
        BONE_MASK {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.METAL, Ink.MAIN).box(-4.2, -8, -5.4, 8.4, 3.4, 1).box(-4.2, -3.2, -5.4, 8.4, 2.2, 1).box(-0.8, -4.7, -5.6, 1.6, 1.6, 1).box(-4.2, -4.7, -5.4, 0.9, 1.6, 1)
                        .box(3.3, -4.7, -5.4, 0.9, 1.6, 1).box(-2.6, -1.2, -5.2, 5.2, 1.2, 0.8);
                b.of(Bone.HEAD, Stuff.GLOW, Ink.TRIM).box(-2.8, -4.4, -5, 1.4, 1, 0.6).box(1.4, -4.4, -5, 1.4, 1, 0.6);
            }
        },
        CROWN {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.METAL, Ink.MAIN).box(-4.8, -8.8, -4.8, 9.6, 1.4, 9.6);
                b.of(Bone.HEAD, Stuff.GLOW, Ink.TRIM).box(-0.8, -12.6, -5, 1.6, 4.6, 1).box(-3, -11, -5, 1.2, 3, 1).box(1.8, -11, -5, 1.2, 3, 1).box(-5, -10.6, -2.4, 1, 2.6, 1.2)
                        .box(4, -10.6, -2.4, 1, 2.6, 1.2).box(-5, -10, 1, 1, 2, 1.2).box(4, -10, 1, 1, 2, 1.2);
            }
        },
        HALO {
            @Override
            void build(Builder b) {
                Builder ring = b.of(Bone.HEAD, Stuff.GLOW, Ink.MAIN);
                for (int i = 0; i < 12; i++) {
                    float angle = i * 30;
                    float x = Mth.sin(angle * Mth.DEG_TO_RAD);
                    float y = Mth.cos(angle * Mth.DEG_TO_RAD);
                    ring.turned(x * 6.6F, -5 - y * 6.6F, 6, -1.8F, -0.5F, -0.4F, 3.6F, 1, 0.8F, 0, 0, angle);
                    if (i % 2 == 0) {
                        ring.turned(x * 6.6F, -5 - y * 6.6F, 6, -0.5F, -3.4F, -0.3F, 1, 3, 0.6F, 0, 0, angle);
                    }
                }
            }
        },
        PAULDRONS {
            @Override
            void build(Builder b) {
                for (int side : new int[] {-1, 1}) {
                    float x = side < 0 ? -4.2F : -1.8F;
                    b.of(side < 0 ? Bone.RIGHT_ARM : Bone.LEFT_ARM, Stuff.METAL, Ink.MAIN).box(x, -3.6, -3.1, 6, 3.4, 6.2, 0, 0, side * 8)
                            .box(side < 0 ? -4 : 0.6, -0.6, -2.8, 3.4, 2.2, 5.6, 0, 0, side * 8);
                    b.of(side < 0 ? Bone.RIGHT_ARM : Bone.LEFT_ARM, Stuff.METAL, Ink.TRIM).box(x - 0.1, -0.7, -3.2, 6.2, 0.9, 6.4, 0, 0, side * 8);
                }
            }
        },
        SPIKES {
            @Override
            void build(Builder b) {
                for (int side : new int[] {-1, 1}) {
                    b.of(side < 0 ? Bone.RIGHT_ARM : Bone.LEFT_ARM, Stuff.METAL, Ink.MAIN).box(side < 0 ? -3 : 1.6, -6.2, -2.2, 1.4, 3, 1.4, 0, 0, side * 14)
                            .box(side < 0 ? -3 : 1.6, -6.2, 0.8, 1.4, 3, 1.4, 0, 0, side * 14);
                }
            }
        },
        FUR_COLLAR {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.FUR, Ink.MAIN).box(-5.4, -1.4, -3.4, 10.8, 2.6, 2).box(-5.4, -1.8, 1.4, 10.8, 3.4, 2.2).box(-6.2, -1.4, -2.4, 2.4, 2.6, 5).box(3.8, -1.4, -2.4, 2.4, 2.6, 5);
            }
        },
        HIGH_COLLAR {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.CLOTH, Ink.MAIN).box(-5, -4.6, 2.2, 10, 5, 1, 10, 0, 0).box(-5.4, -3.4, -1.6, 1, 4, 5, 0, 0, -8).box(4.4, -3.4, -1.6, 1, 4, 5, 0, 0, 8);
                b.of(Bone.BODY, Stuff.CLOTH, Ink.TRIM).box(-5.1, -5.2, 2.1, 10.2, 0.9, 1.2, 10, 0, 0);
            }
        },
        SCARF {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.CLOTH, Ink.MAIN).box(-4.6, -1.3, -3.2, 9.2, 2.4, 6.4).box(1.6, 0.4, 2.8, 2.6, 9, 0.9, 10, 0, -6);
                b.of(Bone.BODY, Stuff.CLOTH, Ink.TRIM).box(1.5, 8.6, 2.7, 2.8, 1.2, 1.1, 10, 0, -6).box(-4.7, -0.4, -3.3, 9.4, 0.7, 6.6);
            }
        },
        BACKPACK {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-3.6, 1.4, 2.3, 7.2, 8, 3.8).box(-2.6, 5.6, 6, 5.2, 3.2, 1.2).box(-3.4, 0, -2.5, 1.2, 9, 0.7).box(2.2, 0, -2.5, 1.2, 9, 0.7);
                b.of(Bone.BODY, Stuff.CLOTH, Ink.TRIM).box(-5, -1.4, 2.6, 10, 2.8, 2.8);
                b.of(Bone.BODY, Stuff.METAL, Ink.TRIM).box(-0.7, 5, 6.6, 1.4, 1.6, 1);
            }
        },
        LANTERN {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.METAL, Ink.MAIN).box(4.2, 9, -1.4, 2.6, 0.8, 2.6).box(4.2, 12.4, -1.4, 2.6, 0.8, 2.6).box(5.1, 8, -0.5, 0.8, 1, 0.8);
                b.of(Bone.BODY, Stuff.GLOW, Ink.TRIM).box(4.5, 9.8, -1.1, 2, 2.6, 2);
            }
        },
        QUIVER {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-2, 0, 2.4, 3.6, 9.6, 3, 0, 0, -26);
                b.of(Bone.BODY, Stuff.FUR, Ink.TRIM).box(-1.6, -3.2, 3, 0.9, 3.4, 0.9, 0, 0, -26).box(-0.4, -3.8, 3.8, 0.9, 4, 0.9, 0, 0, -26).box(0.6, -3, 3, 0.9, 3.2, 0.9, 0, 0, -26);
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-0.6, -1.4, -2.7, 1.2, 14, 0.7, 0, 0, 34);
            }
        },
        SHIELD {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-5, 0.4, 2.4, 10, 10, 1.2).box(-3.6, 10.2, 2.4, 7.2, 1.6, 1.2);
                b.of(Bone.BODY, Stuff.METAL, Ink.TRIM).box(-1.6, 3.6, 3.2, 3.2, 3.2, 1.4).box(-5.3, 0.2, 2.6, 0.9, 10.4, 1.2).box(4.4, 0.2, 2.6, 0.9, 10.4, 1.2).box(-5, 0, 2.6, 10, 0.9, 1.2);
            }
        },
        POUCHES {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-4.5, 9.4, -2.6, 9, 1.4, 5.2).box(-4.4, 10, -3.7, 2.6, 2.8, 1.6).box(4, 10, -1.6, 1.6, 3, 3);
                b.of(Bone.BODY, Stuff.METAL, Ink.TRIM).box(-0.9, 9.2, -3.1, 1.8, 1.8, 0.8).box(-3.5, 11, -4, 0.8, 0.9, 0.6);
            }
        },
        FLASKS {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-0.7, -1.4, -2.8, 1.4, 14.4, 0.8, 0, 0, -34);
                b.of(Bone.BODY, Stuff.GLOW, Ink.TRIM).box(-3.6, 1.4, -3.7, 1.3, 2, 1.3).box(-1.2, 4.4, -3.7, 1.3, 2, 1.3).box(1.2, 7.4, -3.7, 1.3, 2, 1.3);
            }
        },
        BOOK {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-6.2, 8.6, -2, 1.8, 5, 4).box(-4.5, 9.4, -2.6, 9, 1.2, 5.2);
                b.of(Bone.BODY, Stuff.METAL, Ink.TRIM).box(-6.4, 10.4, -0.8, 1, 1.4, 1.6);
            }
        },
        BRAIDS {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.FUR, Ink.MAIN).box(-4.9, -2, -3.6, 1.6, 7.4, 1.6, -14, 0, 4).box(3.3, -2, -3.6, 1.6, 7.4, 1.6, -14, 0, -4);
                b.of(Bone.HEAD, Stuff.METAL, Ink.TRIM).box(-5, 3.6, -3.7, 1.8, 0.9, 1.8, -14, 0, 4).box(3.2, 3.6, -3.7, 1.8, 0.9, 1.8, -14, 0, -4);
            }
        },
        PONYTAIL {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.FUR, Ink.MAIN).box(-1.4, -7, 4.2, 2.8, 2.8, 2.4).box(-1.2, -5.6, 5, 2.4, 9, 2, 16, 0, 0);
                b.of(Bone.HEAD, Stuff.METAL, Ink.TRIM).box(-1.6, -5, 4.8, 3.2, 1, 2.6);
            }
        },
        BEARD {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.FUR, Ink.MAIN).box(-4.1, -2, -5, 8.2, 2.4, 1.6).box(-3, 0.2, -5.1, 6, 2.6, 1.6).box(-1.6, 2.6, -5, 3.2, 2, 1.4);
                b.of(Bone.HEAD, Stuff.METAL, Ink.TRIM).box(-1.8, 2.8, -5.2, 3.6, 0.9, 1.8);
            }
        },
        COILS {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-3.4, 2, 2.3, 6.8, 7.4, 3);
                b.of(Bone.BODY, Stuff.METAL, Ink.MAIN).box(-3.4, -5, 3.2, 1.2, 7.4, 1.2, 0, 0, -8).box(2.2, -5, 3.2, 1.2, 7.4, 1.2, 0, 0, 8).box(-4, -2.4, 2.8, 2, 0.8, 2, 0, 0, -8)
                        .box(2, -2.4, 2.8, 2, 0.8, 2, 0, 0, 8);
                b.of(Bone.BODY, Stuff.GLOW, Ink.TRIM).box(-3.8, -7, 2.8, 2, 2, 2, 0, 0, -8).box(1.8, -7, 2.8, 2, 2, 2, 0, 0, 8).box(-1.2, 4.2, 4.8, 2.4, 2.4, 1);
            }
        },
        CRYSTALS {
            @Override
            void build(Builder b) {
                b.of(Bone.RIGHT_ARM, Stuff.GLOW, Ink.MAIN).box(-3.4, -5.6, -1, 1.6, 4, 1.6, 0, 0, -18).box(-1.4, -5, 0.4, 1.3, 3, 1.3, -14, 0, -4).box(-4.4, -3.6, 0.2, 1.2, 2.6, 1.2, 0, 0, -40);
                b.of(Bone.LEFT_ARM, Stuff.GLOW, Ink.MAIN).box(1.8, -5.6, -1, 1.6, 4, 1.6, 0, 0, 18).box(0.1, -5, 0.4, 1.3, 3, 1.3, -14, 0, 4).box(3.2, -3.6, 0.2, 1.2, 2.6, 1.2, 0, 0, 40);
            }
        },
        SHOVEL {
            @Override
            void build(Builder b) {
                b.of(Bone.BODY, Stuff.LEATHER, Ink.MAIN).box(-0.6, -5, 2.6, 1.2, 15, 1.2, 0, 0, 24).box(-2, -5.6, 2.5, 4, 1.2, 1.4, 0, 0, 24);
                b.of(Bone.BODY, Stuff.METAL, Ink.TRIM).box(-2.2, 9.6, 2.7, 4.4, 5, 0.9, 0, 0, 24);
            }
        },
        STINGER {
            @Override
            void build(Builder b) {
                b.of(Bone.HEAD, Stuff.LEATHER, Ink.MAIN).box(-1.4, -8.4, 4, 2.8, 2.8, 2.4).box(-1.2, -11.4, 5.4, 2.4, 3.6, 2.2, 10, 0, 0).box(-1.1, -13.2, 2.4, 2.2, 2.2, 4, 8, 0, 0);
                b.of(Bone.HEAD, Stuff.GLOW, Ink.TRIM).box(-0.7, -12.4, 0.2, 1.4, 1.4, 2.6, 24, 0, 0);
            }
        };

        private List<Box> boxes;

        abstract void build(Builder builder);

        final List<Box> boxes() {
            if (boxes == null) {
                List<Box> made = new ArrayList<>();
                build(new Builder(made, Bone.BODY, Stuff.CLOTH, Ink.MAIN));
                boxes = List.copyOf(made);
            }
            return boxes;
        }
    }

    /** Junta caixas do mesmo osso, material e cor. Os giros são em graus, em torno do meio da caixa. */
    private record Builder(List<Box> made, Bone bone, Stuff stuff, Ink ink) {
        Builder of(Bone bone, Stuff stuff, Ink ink) {
            return new Builder(made, bone, stuff, ink);
        }

        Builder box(double x, double y, double z, double width, double height, double depth) {
            return box(x, y, z, width, height, depth, 0, 0, 0);
        }

        Builder box(double x, double y, double z, double width, double height, double depth, float turnX, float turnY, float turnZ) {
            float w = (float) width;
            float h = (float) height;
            float d = (float) depth;
            return turned((float) x + w / 2, (float) y + h / 2, (float) z + d / 2, -w / 2, -h / 2, -d / 2, w, h, d, turnX, turnY, turnZ);
        }

        Builder turned(float pivotX, float pivotY, float pivotZ, float x, float y, float z, float w, float h, float d, float turnX, float turnY, float turnZ) {
            ModelPart.Cube cube = new ModelPart.Cube(stuff.u, stuff.v, x, y, z, w, h, d, 0, 0, 0, false, 128, 128, Set.of(Direction.values()));
            ModelPart part = new ModelPart(List.of(cube), Map.of());
            part.setPos(pivotX, pivotY, pivotZ);
            part.setRotation(turnX * Mth.DEG_TO_RAD, turnY * Mth.DEG_TO_RAD, turnZ * Mth.DEG_TO_RAD);
            made.add(new Box(part, bone, ink == Ink.TRIM, stuff == Stuff.GLOW));
            return this;
        }
    }

    private static final Map<String, List<Worn>> WARDROBE = Map.ofEntries(
            // Iniciantes
            who("hero_nilo", on(Piece.BACKPACK, 0x7A5432, 0x6A8A5A), on(Piece.LANTERN, 0x4A4A50, 0xFFE27A), on(Piece.SCARF, 0xC8B878, 0x8A7A48)),
            who("hero_pipa", on(Piece.WIZARD_HAT, 0xD8AC34, 0x4A6AA0), on(Piece.POUCHES, 0x5A4668, 0xFFE27A), on(Piece.SCARF, 0x4A6AA0, 0xFFD84A)),
            who("hero_tomas", on(Piece.HOOD, 0x4A6A84, 0xDCE4EA), on(Piece.QUIVER, 0x5A4230, 0xF0F0F0)),
            who("hero_jade", on(Piece.BANDANA, 0x2AA08A, 0xF0D060), on(Piece.HALF_CAPE, 0x1E7A6A, 0xF0D060), on(Piece.POUCHES, 0x7A4A2A, 0xF0D060)),
            who("hero_orlo", on(Piece.CAPE, 0x5A4A80, 0xE0D8F0), on(Piece.BOOK, 0x3A2E4A, 0xE0C878)),
            // Experientes
            who("hero_bruna", on(Piece.PAULDRONS, 0xB0724A, 0xE0A878), on(Piece.SHIELD, 0x8A5A34, 0xD08A58), on(Piece.PONYTAIL, 0x6A3A20, 0xD08A58)),
            who("hero_kasim", on(Piece.HOOD, 0x8A4022, 0xF0C050), on(Piece.MASK, 0xA0502A, 0xF0C050), on(Piece.POUCHES, 0x5A3018, 0xF0C050)),
            who("hero_helga", on(Piece.HORNED_HELMET, 0x6A7A8A, 0xF0E4C8), on(Piece.BRAIDS, 0xE0A840, 0xC0D0DC), on(Piece.FUR_COLLAR, 0xC8BCA8, 0)),
            who("hero_lena", on(Piece.WIZARD_HAT, 0x3A2E5A, 0xB48CFF), on(Piece.CAPE, 0x3A2E5A, 0xB48CFF)),
            who("hero_dario", on(Piece.WIDE_HAT, 0x7A4A24, 0xE0A030), on(Piece.FEATHER, 0xE8E0C8, 0xE0A030), on(Piece.CAPE, 0xB87824, 0xF0E0B0)),
            who("hero_yrsa", on(Piece.HOOD, 0x5A5E60, 0xA8B0B4), on(Piece.WOLF_EARS, 0x8A9094, 0xE0B8B0), on(Piece.FUR_COLLAR, 0x9AA0A4, 0), on(Piece.QUIVER, 0x3A2E24, 0xC8D0D4)),
            // Veteranos
            who("hero_magnus", on(Piece.PAULDRONS, 0x8A96A4, 0xD8B050), on(Piece.CAPE, 0x3A5478, 0xD8B050), on(Piece.BEARD, 0xD0D0D0, 0xD8B050)),
            who("hero_sibila", on(Piece.HOOD, 0x3E1E3A, 0xC04A8A), on(Piece.HALF_CAPE, 0x5A2450, 0xC04A8A), on(Piece.FLASKS, 0x241624, 0xE05AA0)),
            who("hero_rufo", on(Piece.GOGGLES, 0x8A6038, 0x8CF0FF), on(Piece.COILS, 0xA8683C, 0xFFF07A), on(Piece.POUCHES, 0x5A3A20, 0xF0D040)),
            who("hero_safira", on(Piece.TURBAN, 0xD8502A, 0xFFD070), on(Piece.CAPE, 0xB83A20, 0xFFC050), on(Piece.FLASKS, 0x5A2A18, 0xFF9A30)),
            who("hero_edgar", on(Piece.WIDE_HAT, 0x26242E, 0x8A8AA0), on(Piece.FEATHER, 0x1A1A24, 0x8A8AA0), on(Piece.HIGH_COLLAR, 0x22222C, 0x8A8AA0), on(Piece.CAPE, 0x22222C, 0x8A8AA0)),
            // Lendários
            who("hero_freya", on(Piece.CROWN, 0xD8E8F4, 0x8CE0FF), on(Piece.FUR_COLLAR, 0xF4F8FC, 0), on(Piece.CAPE, 0x8CC4E8, 0xF4F8FC), on(Piece.CRYSTALS, 0x8CE0FF, 0)),
            who("hero_otto", on(Piece.PAULDRONS, 0xB87848, 0xFFE060), on(Piece.SPIKES, 0xFFE060, 0), on(Piece.GOGGLES, 0x6A4426, 0xFFE860), on(Piece.BEARD, 0x7A3A1A, 0xFFE060), on(Piece.FUR_COLLAR, 0x8A6A4A, 0)),
            who("hero_zaira", on(Piece.HALO, 0xFFD860, 0), on(Piece.PAULDRONS, 0xF0C850, 0xFFF4D0), on(Piece.CAPE, 0xF4ECD8, 0xF0B030)),
            who("hero_vesper", on(Piece.HOOD, 0x1A1628, 0xA340F0), on(Piece.HIGH_COLLAR, 0x1A1628, 0xA340F0), on(Piece.CAPE, 0x1A1628, 0xA340F0), on(Piece.CRYSTALS, 0xB45CFF, 0)),
            // Procurados
            who("outlaw_dedoleve", on(Piece.BANDANA, 0x8A8A4A, 0xC8A050), on(Piece.POUCHES, 0x4A3622, 0xC8A050), on(Piece.BACKPACK, 0x6A5030, 0x8A7A50)),
            who("outlaw_cortavento", on(Piece.HALF_CAPE, 0x3A6A8A, 0xD8ECF4), on(Piece.PONYTAIL, 0xD0DCE4, 0x3A6A8A), on(Piece.SCARF, 0xD8ECF4, 0x5AC0F0)),
            who("outlaw_escorpiao", on(Piece.STINGER, 0x3A1C18, 0xFFA040), on(Piece.PAULDRONS, 0x5A2418, 0xF08030), on(Piece.MASK, 0x7A2A1A, 0xF08030)),
            who("outlaw_coveiro", on(Piece.HOOD, 0x34342E, 0x7A8A6A), on(Piece.SHOVEL, 0x5A4632, 0x9AA0A0), on(Piece.LANTERN, 0x3A3A34, 0xB8F090)),
            who("outlaw_curtocircuito", on(Piece.GOGGLES, 0x5A5A78, 0xFFF07A), on(Piece.COILS, 0x5A5A78, 0xFFF07A), on(Piece.SCARF, 0xFFE23C, 0x3A3A5A)),
            who("outlaw_avalanche", on(Piece.HORNED_HELMET, 0x7A8A94, 0xF0F4F8), on(Piece.FUR_COLLAR, 0xE8F0F4, 0), on(Piece.PAULDRONS, 0x7A8A94, 0xE8F0F4)),
            who("outlaw_miragem", on(Piece.TURBAN, 0xE0C488, 0xFF7050), on(Piece.MASK, 0xE0C488, 0xB83A20), on(Piece.HALF_CAPE, 0xB83A20, 0xF0D8A0)),
            who("outlaw_marionete", on(Piece.BONE_MASK, 0xF0E8F4, 0xF060D8), on(Piece.HIGH_COLLAR, 0x4A1E4A, 0xE040C0), on(Piece.CAPE, 0x4A1E4A, 0xE040C0)),
            who("outlaw_martelo", on(Piece.VISOR_HELMET, 0x8A6A58, 0xD07848), on(Piece.PAULDRONS, 0x8A6A58, 0xD07848), on(Piece.SPIKES, 0xC0B0A0, 0)),
            who("outlaw_incendio", on(Piece.CROWN, 0x3A1C14, 0xFF8A2A), on(Piece.HIGH_COLLAR, 0x3A1610, 0xFF7A1E), on(Piece.CAPE, 0x3A1610, 0xFF7A1E), on(Piece.CRYSTALS, 0xFF8A2A, 0)),
            who("outlaw_viuva", on(Piece.CROWN, 0xF0F4F8, 0xA0ECFF), on(Piece.MASK, 0xF4F8FC, 0xB8D8E8), on(Piece.CAPE, 0xF4F8FC, 0x8AB0C8), on(Piece.FUR_COLLAR, 0xF4F8FC, 0)),
            who("outlaw_ninguem", on(Piece.HOOD, 0x121218, 0x2A2A34), on(Piece.CAPE, 0x121218, 0x4A4A54)),
            // Caçadores de recompensa
            who("hunter_0", on(Piece.WIDE_HAT, 0x3A2620, 0x8A8A8A), on(Piece.MASK, 0x6A3028, 0x8A8A8A), on(Piece.POUCHES, 0x241612, 0xA0A0A0)),
            who("hunter_1", on(Piece.HOOD, 0x2E3A2E, 0xA08A50), on(Piece.QUIVER, 0x3A2C1E, 0xC8B070), on(Piece.HALF_CAPE, 0x2E3A2E, 0xA08A50)),
            who("hunter_2", on(Piece.VISOR_HELMET, 0x5A5464, 0xB0482A), on(Piece.PAULDRONS, 0x5A5464, 0xB0482A), on(Piece.SCARF, 0xB0482A, 0x6A2A1A)));

    private Attire() {}

    private static Map.Entry<String, List<Worn>> who(String skin, Worn... worn) {
        return Map.entry(skin, List.of(worn));
    }

    private static Worn on(Piece piece, int main, int trim) {
        return new Worn(piece, main | 0xFF000000, trim | 0xFF000000);
    }

    /** O que aquela aparência veste, ou uma lista vazia para quem só tem a skin. */
    static List<Worn> of(String skin) {
        return WARDROBE.getOrDefault(skin, List.of());
    }
}
