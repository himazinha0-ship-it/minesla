package dev.minesla.rpg.client.atlas;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.lwjgl.opengl.GL11;

/** As imagens do mapa na placa de vídeo, só enquanto a tela está aberta. Os menos usados saem primeiro. */
final class AtlasTextures implements AutoCloseable {
    private static final int LIMIT = 200;
    private static final int UPLOADS_PER_FRAME = 6;

    private record Ready(AtlasTiles.Key key, NativeImage image) {}

    private static final class Slot {
        /** 0 enquanto não chegou ou se nada ali foi visto. */
        private int texture;
        private boolean waiting;
    }

    private final LinkedHashMap<AtlasTiles.Key, Slot> slots = new LinkedHashMap<>(64, 0.75F, true);
    private final Queue<Ready> ready = new ConcurrentLinkedQueue<>();
    private volatile boolean closed;

    AtlasTextures() {
        AtlasRecorder.CHANGED.clear();
        AtlasRecorder.watching = true;
    }

    /** Uma vez por quadro: recebe as imagens prontas e pede de novo as que mudaram. */
    void update() {
        for (int i = 0; i < UPLOADS_PER_FRAME && !ready.isEmpty(); i++) {
            Ready next = ready.poll();
            Slot slot = slots.get(next.key);
            if (slot == null) {
                discard(next.image);
                continue;
            }
            slot.waiting = false;
            if (next.image != null) {
                upload(slot, next.image);
            }
        }
        for (Iterator<AtlasTiles.Key> changed = AtlasRecorder.CHANGED.iterator(); changed.hasNext();) {
            AtlasTiles.Key key = changed.next();
            Slot slot = slots.get(key);
            if (slot == null || !slot.waiting) {
                changed.remove();
                if (slot != null) {
                    request(key, slot);
                }
            }
        }
    }

    /** A textura daquele bloco de mapa, ou 0 se ele ainda não chegou ou não existe. */
    int get(AtlasTiles.Key key) {
        Slot slot = slots.get(key);
        if (slot == null) {
            slot = new Slot();
            slots.put(key, slot);
            request(key, slot);
            if (slots.size() > LIMIT) {
                Iterator<Slot> oldest = slots.values().iterator();
                release(oldest.next());
                oldest.remove();
            }
        }
        return slot.texture;
    }

    private void request(AtlasTiles.Key key, Slot slot) {
        slot.waiting = true;
        AtlasRecorder.request(key, image -> {
            ready.add(new Ready(key, image));
            if (closed) {
                drain();
            }
        });
    }

    private static void upload(Slot slot, NativeImage image) {
        if (slot.texture == 0) {
            slot.texture = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(slot.texture, AtlasTiles.SIZE, AtlasTiles.SIZE);
        }
        RenderSystem.bindTexture(slot.texture);
        // Fecha a imagem depois de enviar: a cópia na memória não serve para mais nada.
        image.upload(0, 0, 0, 0, 0, AtlasTiles.SIZE, AtlasTiles.SIZE, false, true, false, true);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
    }

    private static void release(Slot slot) {
        if (slot.texture != 0) {
            TextureUtil.releaseTextureId(slot.texture);
        }
    }

    private static void discard(NativeImage image) {
        if (image != null) {
            image.close();
        }
    }

    private void drain() {
        for (Ready next = ready.poll(); next != null; next = ready.poll()) {
            discard(next.image);
        }
    }

    @Override
    public void close() {
        AtlasRecorder.watching = false;
        AtlasRecorder.CHANGED.clear();
        closed = true;
        drain();
        slots.values().forEach(AtlasTextures::release);
        slots.clear();
    }
}
