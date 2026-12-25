package dev.minesla.leve.client;

import dev.minesla.leve.Ajustes;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Descobre se algo está escondido atrás de blocos opacos. Traça linhas da câmera até uma grade de pontos na caixa do alvo;
 * se todas batem em blocos, ele não precisa ser desenhado. Na dúvida, responde que está visível.
 *
 * <p>Só pode ser usada pela thread de desenho.
 */
public final class Visao {
    /** Blocos percorridos por quadro. Acima disso, o que falta checar aparece normalmente e fica para o próximo quadro. */
    private static final int ORCAMENTO = 60_000;
    /** Distância máxima entre dois pontos testados. Com 1 bloco, um mob visto de lado por uma porta chegava a sumir. */
    private static final double MALHA = 0.5;
    /** Sem orçamento, um alvo escondido continua escondido por até este tanto de ticks além da hora de checar. */
    private static final int TOLERANCIA = 2;
    private static final double PERTO = 3;
    private static final double MAIOR_LADO = 4;
    private static final float VIDA_DE_CHEFE = 150;

    private static final BlockPos.MutableBlockPos POSICAO = new BlockPos.MutableBlockPos();
    private static int tick;
    private static int restante;
    private static Vec3 camera = Vec3.ZERO;
    private static int cameraParadaDesde;
    private static boolean pronta;
    private static ClientLevel mundo;
    private static ChunkAccess chunk;
    private static int chunkX;
    private static int chunkZ;

    private Visao() {}

    static void novoTick() {
        tick++;
    }

    static void novoQuadro(Vec3 posicao) {
        Minecraft jogo = Minecraft.getInstance();
        if (posicao.distanceToSqr(camera) > 0.0025) {
            camera = posicao;
            cameraParadaDesde = tick;
        }
        mundo = jogo.level;
        chunk = null;
        restante = ORCAMENTO;
        // Com a câmera dentro de um bloco (espectador), tudo pareceria escondido.
        pronta = mundo != null && !opaco(Mth.floor(camera.x), Mth.floor(camera.y), Mth.floor(camera.z));
    }

    public static int tick() {
        return tick;
    }

    public static boolean oculto(Entity entidade) {
        if (!Ajustes.ocultarMobs || !pronta || entidade.level() != mundo) {
            return false;
        }
        Ocultavel alvo = (Ocultavel) entidade;
        if (tick < alvo.leve$proximaChecagem()) {
            return alvo.leve$oculto();
        }
        if (sempreVisivel(entidade)) {
            alvo.leve$guardar(tick + 20, false, 0);
            return false;
        }
        return checar(alvo, entidade.getBoundingBoxForCulling().inflate(0.5));
    }

    public static boolean oculto(BlockEntity bloco, Supplier<AABB> caixa) {
        if (!Ajustes.ocultarBlocos || !pronta || bloco.getLevel() != mundo) {
            return false;
        }
        Ocultavel alvo = (Ocultavel) bloco;
        if (tick < alvo.leve$proximaChecagem()) {
            return alvo.leve$oculto();
        }
        return checar(alvo, caixa.get().inflate(0.5));
    }

    /** Coisas que se desenham para fora da própria caixa, ou que devem aparecer através de paredes. */
    private static boolean sempreVisivel(Entity entidade) {
        Minecraft jogo = Minecraft.getInstance();
        boolean doJogo = entidade.getType().builtInRegistryHolder().key().location().getNamespace().equals("minecraft");
        return entidade instanceof Player
                || entidade instanceof Projectile
                || entidade instanceof Guardian
                || !doJogo && !(entidade instanceof LivingEntity)
                || entidade.noCulling
                || entidade.isCustomNameVisible()
                || entidade.isVehicle()
                || entidade instanceof Leashable preso && preso.isLeashed()
                || entidade instanceof LivingEntity vivo && vivo.getMaxHealth() >= VIDA_DE_CHEFE
                || entidade.getType().is(Tags.EntityTypes.BOSSES)
                || jogo.shouldEntityAppearGlowing(entidade)
                || jogo.getEntityRenderDispatcher().shouldRenderHitBoxes();
    }

    private static boolean checar(Ocultavel alvo, AABB caixa) {
        double lado = Math.max(caixa.getXsize(), Math.max(caixa.getYsize(), caixa.getZsize()));
        // A comparação também descarta as caixas infinitas ou inválidas que alguns blocos usam para aparecer sempre.
        if (!(lado <= MAIOR_LADO) || caixa.distanceToSqr(camera) < PERTO * PERTO) {
            alvo.leve$guardar(tick + 5, false, 0);
            return false;
        }
        if (restante <= 0) {
            return alvo.leve$oculto() && tick - alvo.leve$proximaChecagem() <= TOLERANCIA;
        }
        int ponto = pontoVisivel(caixa, alvo.leve$pontoVisivel());
        boolean oculto = ponto < 0;
        // O visível pode esperar: continuar desenhando à toa não aparece na tela. O escondido precisa voltar logo.
        int intervalo = !oculto ? 8 + (System.identityHashCode(alvo) & 3) : tick - cameraParadaDesde > 1 ? 4 : 1;
        alvo.leve$guardar(tick + intervalo, oculto, Math.max(0, ponto));
        return oculto;
    }

    /** Número do primeiro ponto visível da grade, ou -1. */
    private static int pontoVisivel(AABB caixa, int palpite) {
        int nx = Mth.ceil(caixa.getXsize() / MALHA) + 1;
        int ny = Mth.ceil(caixa.getYsize() / MALHA) + 1;
        int nz = Mth.ceil(caixa.getZsize() / MALHA) + 1;
        int total = nx * ny * nz;
        if (palpite < total && visivel(caixa, palpite, nx, ny, nz)) {
            return palpite;
        }
        for (int i = 0; i < total; i++) {
            if (i != palpite && deFrente(caixa, i % nx, i / nx % ny, i / nx / ny, nx, ny, nz) && visivel(caixa, i, nx, ny, nz)) {
                return i;
            }
        }
        return -1;
    }

    /** Só interessam os pontos nas faces viradas para a câmera; os outros ficam atrás deles. */
    private static boolean deFrente(AABB caixa, int x, int y, int z, int nx, int ny, int nz) {
        return x == 0 && camera.x < caixa.minX || x == nx - 1 && camera.x > caixa.maxX
                || y == 0 && camera.y < caixa.minY || y == ny - 1 && camera.y > caixa.maxY
                || z == 0 && camera.z < caixa.minZ || z == nz - 1 && camera.z > caixa.maxZ;
    }

    private static boolean visivel(AABB caixa, int ponto, int nx, int ny, int nz) {
        return livre(Mth.lerp(ponto % nx / (nx - 1.0), caixa.minX, caixa.maxX),
                Mth.lerp(ponto / nx % ny / (ny - 1.0), caixa.minY, caixa.maxY),
                Mth.lerp(ponto / nx / ny / (nz - 1.0), caixa.minZ, caixa.maxZ));
    }

    /** Percorre, um a um, os blocos entre a câmera e o ponto. */
    private static boolean livre(double fimX, double fimY, double fimZ) {
        int x = Mth.floor(camera.x);
        int y = Mth.floor(camera.y);
        int z = Mth.floor(camera.z);
        int passos = Math.abs(Mth.floor(fimX) - x) + Math.abs(Mth.floor(fimY) - y) + Math.abs(Mth.floor(fimZ) - z);
        double dx = fimX - camera.x;
        double dy = fimY - camera.y;
        double dz = fimZ - camera.z;
        int sx = dx > 0 ? 1 : -1;
        int sy = dy > 0 ? 1 : -1;
        int sz = dz > 0 ? 1 : -1;
        double porX = Math.abs(1 / dx);
        double porY = Math.abs(1 / dy);
        double porZ = Math.abs(1 / dz);
        double proxX = dx == 0 ? Double.POSITIVE_INFINITY : porX * (sx > 0 ? x + 1 - camera.x : camera.x - x);
        double proxY = dy == 0 ? Double.POSITIVE_INFINITY : porY * (sy > 0 ? y + 1 - camera.y : camera.y - y);
        double proxZ = dz == 0 ? Double.POSITIVE_INFINITY : porZ * (sz > 0 ? z + 1 - camera.z : camera.z - z);
        for (int i = 0; i < passos; i++) {
            restante--;
            if (proxX < proxY && proxX < proxZ) {
                x += sx;
                proxX += porX;
            } else if (proxY < proxZ) {
                y += sy;
                proxY += porY;
            } else {
                z += sz;
                proxZ += porZ;
            }
            if (opaco(x, y, z)) {
                return false;
            }
        }
        return true;
    }

    private static boolean opaco(int x, int y, int z) {
        if (chunk == null || chunkX != x >> 4 || chunkZ != z >> 4) {
            chunkX = x >> 4;
            chunkZ = z >> 4;
            // Um chunk que ainda não chegou vira um chunk vazio, ou seja, transparente.
            chunk = mundo.getChunk(chunkX, chunkZ, ChunkStatus.FULL, true);
        }
        BlockState bloco = chunk.getBlockState(POSICAO.set(x, y, z));
        return bloco.canOcclude() && bloco.isSolidRender(chunk, POSICAO);
    }
}
