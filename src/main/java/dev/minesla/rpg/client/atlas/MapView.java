package dev.minesla.rpg.client.atlas;

/** O pedaço do mundo que aparece na janela do mapa: onde fica o meio e quantos blocos cabem em cada unidade da tela. */
public final class MapView {
    public static final double CLOSEST = 0.5;

    final int left;
    final int top;
    final int width;
    final int height;
    private final double world;
    private double centerX;
    private double centerZ;
    private double scale;

    /** @param world lado do mundo, em blocos */
    public MapView(int left, int top, int width, int height, double world, double centerX, double centerZ, double scale) {
        this.left = left;
        this.top = top;
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.world = world;
        show(centerX, centerZ, scale);
    }

    public void show(double x, double z, double newScale) {
        scale = Math.clamp(newScale, CLOSEST, farthest());
        // Se o mundo inteiro cabe na janela, ele fica no meio.
        double slackX = Math.max(0, (world - width * scale) / 2);
        double slackZ = Math.max(0, (world - height * scale) / 2);
        centerX = Math.clamp(x, -slackX, slackX);
        centerZ = Math.clamp(z, -slackZ, slackZ);
    }

    /** Deixa o mundo inteiro na tela, com uma folga. */
    public double farthest() {
        return Math.max(CLOSEST, world / Math.min(width, height) * 1.04);
    }

    public double centerX() {
        return centerX;
    }

    public double centerZ() {
        return centerZ;
    }

    public double scale() {
        return scale;
    }

    public double screenX(double worldX) {
        return left + width / 2.0 + (worldX - centerX) / scale;
    }

    public double screenY(double worldZ) {
        return top + height / 2.0 + (worldZ - centerZ) / scale;
    }

    public double worldX(double screenX) {
        return centerX + (screenX - left - width / 2.0) * scale;
    }

    public double worldZ(double screenY) {
        return centerZ + (screenY - top - height / 2.0) * scale;
    }

    public boolean contains(double screenX, double screenY) {
        return screenX >= left && screenX < left + width && screenY >= top && screenY < top + height;
    }

    /** O ponto do mundo embaixo do mouse continua embaixo dele. */
    public void zoom(double screenX, double screenY, double factor) {
        double x = worldX(screenX);
        double z = worldZ(screenY);
        double after = Math.clamp(scale * factor, CLOSEST, farthest());
        show(x - (screenX - left - width / 2.0) * after, z - (screenY - top - height / 2.0) * after, after);
    }

    public void drag(double screenDx, double screenDy) {
        show(centerX - screenDx * scale, centerZ - screenDy * scale, scale);
    }

    /** O tamanho mais detalhado em que um pixel do mapa ainda ocupa meio pixel da tela. */
    public int level(double guiScale) {
        int level = 0;
        while (level < AtlasTiles.LEVELS - 1 && AtlasTiles.blocksPerPixel(level) * guiScale / scale < 0.5) {
            level++;
        }
        return level;
    }
}
